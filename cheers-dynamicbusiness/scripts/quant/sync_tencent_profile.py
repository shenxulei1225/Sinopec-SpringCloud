#!/usr/bin/env python3
"""把还缺的腾讯总市值或行业写入证券。

口令从环境变量读：QUANT_PASSWORD、QUANT_GRANT_TOKEN、PGPASSWORD。脚本里不保存口令。

只补空着的那一项。已有的总市值、行业和股票上的其他数字保持不动。
打开页面不调用这个脚本。点「同步数据」且这一项停住时才跑。
"""
import json
import os
import re
import subprocess
import threading
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor, as_completed


def env_value(name):
    value = os.environ.get(name, "").strip()
    if not value:
        raise SystemExit(name + " 没有设置")
    return value



API = "http://127.0.0.1:15080/admin-api"
CAP_CODE = "F-15fdd6ebf55b4037b5c1f118d352adff"
INDUSTRY_CODE = "F-fea4860698df46a89cd5e3c933030a98"
CODE_CODE = "F-c61468614b0641bea0ee1f5107794355"
NAME_CODE = "F-225ae57edd96491bb6d1136fddd9977c"
EXCHANGE_CODE = "F-df31ea114ada4bbbaff87165c0cce521"
PID_PATH = "/tmp/quant-profile-sync.pid"
CURRENT_PATH = "/tmp/quant-profile-sync.json"
WORKERS = 2
TOKEN = ""
LOCK = threading.RLock()
THS_LOCK = threading.Lock()
THS_GAP_SECONDS = 1.2
LAST_THS_AT = 0.0
STATS = {"done": 0, "failed": 0}


def request(method, path, body=None, headers=None, timeout=60):
    data = None if body is None else json.dumps(body).encode()
    req = urllib.request.Request(API + path, data=data, headers=headers, method=method)
    with urllib.request.urlopen(req, timeout=timeout) as res:
        payload = json.load(res)
    if payload.get("code") not in (0, 200):
        raise RuntimeError(payload.get("msg") or str(payload.get("code")))
    return payload.get("data")


def login():
    global TOKEN
    data = request(
        "POST",
        "/system/auth/login",
        {"username": "quantadmin", "password": env_value("QUANT_PASSWORD"), "captchaVerification": "0000"},
        {"tenant-id": "126", "Content-Type": "application/json", "x-skip-authorization": "1"},
    )
    TOKEN = data["accessToken"]


def grant_headers():
    return {
        "Authorization": "Bearer " + env_value("QUANT_GRANT_TOKEN"),
        "tenant-id": "125",
        "visit-tenant-id": "126",
        "Content-Type": "application/json",
    }


def quant_headers():
    return {
        "Authorization": "Bearer " + TOKEN,
        "tenant-id": "126",
        "Content-Type": "application/json",
    }


def set_security_update(enabled):
    last_error = None
    for _ in range(3):
        try:
            apply_security_update(enabled)
            return
        except RuntimeError as exc:
            last_error = exc
            time.sleep(0.5)
    raise last_error


def apply_security_update(enabled):
    req = urllib.request.Request(
        API + "/dynamicbusiness/catalog-role-grant/list?roleId=278",
        headers=grant_headers(),
    )
    with urllib.request.urlopen(req, timeout=30) as res:
        items = json.load(res)["data"]
    for item in items:
        if item.get("registryCode") == "quant_security" and item.get("subject") == "entity":
            ops = set(item.get("operations") or [])
            if enabled:
                ops.add("update")
            else:
                ops.discard("update")
            item["operations"] = sorted(ops)
    request(
        "PUT",
        "/dynamicbusiness/catalog-role-grant/save",
        {
            "roleId": 278,
            "items": [
                {"registryCode": item["registryCode"], "subject": item["subject"], "operations": item.get("operations") or []}
                for item in items
            ],
        },
        grant_headers(),
    )


def psql(sql):
    result = subprocess.run(
        ["psql", "-h", "127.0.0.1", "-U", "postgres", "-d", "sinopec", "-At", "-F", "\t", "-c", sql],
        check=True,
        capture_output=True,
        text=True,
        env={**os.environ, "PGPASSWORD": env_value("PGPASSWORD")},
    )
    return [line.split("\t") for line in result.stdout.splitlines() if line]


def symbol_of(code, exchange):
    text = str(code or "").strip().lower()
    if len(text) == 8 and text[:2] in ("sh", "sz", "bj"):
        return text
    digits = text.zfill(6)[-6:]
    if exchange == "上交所":
        return "sh" + digits
    if exchange == "深交所":
        return "sz" + digits
    if exchange == "北交所":
        return "bj" + digits
    return None


def quote_caps(symbols):
    url = "https://qt.gtimg.cn/q=" + ",".join(symbols)
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0", "Referer": "https://gu.qq.com"})
    with urllib.request.urlopen(req, timeout=20) as res:
        raw = res.read().decode("gbk", errors="replace")
    found = {}
    for line in raw.split(";"):
        parts = line.split("~")
        if len(parts) < 46:
            continue
        code = parts[2].strip()
        try:
            yi = float(parts[45])
        except ValueError:
            continue
        if yi <= 0:
            continue
        found[code] = round(yi * 100_000_000, 2)
    return found


def industry_of(symbol):
    url = "https://proxy.finance.qq.com/ifzqgtimg/appstock/app/stockinfo/jiankuang?code=" + symbol
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0", "Referer": "https://gu.qq.com"})
    try:
        with urllib.request.urlopen(req, timeout=20) as res:
            payload = json.load(res)
    except urllib.error.HTTPError as exc:
        exc.close()
        if exc.code == 501:
            return ""
        raise
    data = payload.get("data") or {}
    named = ((data.get("hydb") or {}).get("hyname"))
    if isinstance(named, str) and named.strip():
        return named.strip()
    # 简况有时只给板块列表。有二级名称就用二级，否则用一级。和已经写入的行业是同一处。
    chosen = ""
    chosen_level = -1
    for item in ((data.get("gsjj") or {}).get("plate") or []):
        if not isinstance(item, dict):
            continue
        text = item.get("name")
        if not isinstance(text, str) or not text.strip():
            continue
        try:
            level = int(item.get("level") or 0)
        except (TypeError, ValueError):
            level = 0
        if level >= chosen_level:
            chosen = text.strip()
            chosen_level = level
    return chosen


def ths_industry(code):
    """腾讯简况没有行业时，读同花顺公开公司资料页的所属申万行业。不登录。页面没有这一项就返回空。"""
    global LAST_THS_AT
    digits = "".join(ch for ch in str(code) if ch.isdigit())[-6:]
    if len(digits) != 6:
        return ""
    with THS_LOCK:
        wait = THS_GAP_SECONDS - (time.time() - LAST_THS_AT)
        if wait > 0:
            time.sleep(wait)
        LAST_THS_AT = time.time()
        url = "https://basic.10jqka.com.cn/" + digits + "/company.html"
        req = urllib.request.Request(
            url,
            headers={"User-Agent": "Mozilla/5.0", "Referer": "https://basic.10jqka.com.cn/"},
        )
        with urllib.request.urlopen(req, timeout=20) as res:
            raw = res.read()
    text = raw.decode("gbk", errors="replace")
    if "所属申万行业" not in text:
        text = raw.decode("utf-8", errors="replace")
    if "所属申万行业" not in text:
        raise RuntimeError("tonghuashun page has no industry label")
    match = re.search(r"所属申万行业：</strong>\s*<span>([^<]+)</span>", text)
    if not match:
        return ""
    return re.sub(r"\s+", " ", match.group(1)).strip()


def save(stock, market_cap, industry):
    fields = dict(stock["custom"])
    # 修改时这三项是必填。值用这只股票已经保存的代码、名称和交易所，不改内容。
    fields[CODE_CODE] = stock["code"]
    fields[NAME_CODE] = stock["name"] or stock["code"]
    fields[EXCHANGE_CODE] = stock["exchange"]
    changed = False
    if not stock["has_cap"] and market_cap is not None:
        fields[CAP_CODE] = market_cap
        changed = True
    if not stock["has_industry"] and industry:
        fields[INDUSTRY_CODE] = industry
        changed = True
    if not changed:
        return False
    request(
        "PUT",
        "/dynamicbusiness/business/entities/update",
        {
            "id": stock["id"],
            "registryCode": "quant_security",
            "baseFields": {
                "entityTypeCode": "quant_security",
                "modelId": 3467,
                "name": stock["name"] or stock["code"],
                "status": 1,
            },
            "customFields": fields,
        },
        quant_headers(),
    )
    return True


def mark_running():
    with open(PID_PATH, "w", encoding="utf-8") as handle:
        handle.write(str(os.getpid()))


def write_progress(code, name, done, total):
    with LOCK:
        with open(CURRENT_PATH, "w", encoding="utf-8") as handle:
            json.dump({"code": code, "name": name, "done": done, "total": total}, handle, ensure_ascii=False)


def mark_stopped():
    for path in (PID_PATH, CURRENT_PATH):
        try:
            os.remove(path)
        except FileNotFoundError:
            pass


def one(stock, caps, total):
    write_progress(stock["code"], stock["name"], STATS["done"], total)
    symbol = symbol_of(stock["code"], stock["exchange"])
    if not symbol:
        return stock["code"] + " no-symbol"
    try:
        industry = industry_of(symbol) if not stock["has_industry"] else ""
        if not stock["has_industry"] and not industry:
            industry = ths_industry(stock["code"])
        wrote = save(stock, caps.get(stock["code"]), industry)
    except Exception as exc:  # noqa: BLE001
        return stock["code"] + " " + type(exc).__name__ + " " + str(exc)[:120]
    if not wrote:
        return None
    with LOCK:
        STATS["done"] += 1
        write_progress(stock["code"], stock["name"], STATS["done"], total)
        if STATS["done"] % 50 == 0:
            print(f"progress done={STATS['done']} failed={STATS['failed']}", flush=True)
    return None


def load_missing():
    rows = psql_units(
        f"""
        SELECT id::text, f_c61468614b0641bea0ee1f5107794355, f_df31ea114ada4bbbaff87165c0cce521,
               f_225ae57edd96491bb6d1136fddd9977c,
               COALESCE(custom_fields->>'{CAP_CODE}', ''),
               COALESCE(custom_fields->>'{INDUSTRY_CODE}', ''),
               COALESCE(custom_fields::text, '{{}}')
        FROM dynamicbusiness.ent_quant_security_t126
        WHERE deleted = false
          AND COALESCE(custom_fields->>'F-d6f51dc95b9c4ad7a3a9cf06e745299a', '') <> 'index'
          AND (
            COALESCE(custom_fields->>'{CAP_CODE}', '') = ''
            OR COALESCE(custom_fields->>'{INDUSTRY_CODE}', '') = ''
          )
        """
    )
    stocks = []
    for row in rows:
        if len(row) < 7:
            continue
        try:
            custom = json.loads(row[6]) if row[6] else {}
        except json.JSONDecodeError:
            custom = {}
        if not isinstance(custom, dict):
            custom = {}
        stocks.append({
            "id": int(row[0]),
            "code": row[1],
            "exchange": row[2],
            "name": row[3],
            "has_cap": bool(row[4]),
            "has_industry": bool(row[5]),
            "custom": custom,
        })
    return stocks


def psql_units(sql):
    result = subprocess.run(
        ["psql", "-h", "127.0.0.1", "-U", "postgres", "-d", "sinopec", "-At", "-F", "\x1f", "-c", sql],
        check=True,
        capture_output=True,
        text=True,
        env={**os.environ, "PGPASSWORD": env_value("PGPASSWORD")},
    )
    return [line.split("\x1f") for line in result.stdout.splitlines() if line]


def main():
    mark_running()
    print("--- profile from button ---", flush=True)
    granted = False
    try:
        login()
        stocks = load_missing()
        total = len(stocks)
        write_progress("", "", 0, total)
        print(f"stocks={total}", flush=True)
        if total == 0:
            return
        set_security_update(True)
        granted = True
        caps = {}
        by_code = {}
        for stock in stocks:
            if stock["has_cap"]:
                continue
            symbol = symbol_of(stock["code"], stock["exchange"])
            if symbol:
                by_code.setdefault(stock["code"], symbol)
        for start in range(0, len(by_code), 40):
            batch = list(by_code)[start:start + 40]
            try:
                caps.update(quote_caps([by_code[code] for code in batch]))
            except Exception as exc:  # noqa: BLE001
                print("cap-batch", type(exc).__name__, str(exc)[:80], flush=True)
            time.sleep(0.2)
        print(f"caps={len(caps)}", flush=True)
        with ThreadPoolExecutor(max_workers=WORKERS) as pool:
            futures = [pool.submit(one, stock, caps, total) for stock in stocks]
            for future in as_completed(futures):
                message = future.result()
                if message:
                    with LOCK:
                        STATS["failed"] += 1
                    print("fail", message, flush=True)
        print(f"done written={STATS['done']} failed={STATS['failed']}", flush=True)
    finally:
        if granted:
            try:
                set_security_update(False)
                print("security update revoked", flush=True)
            except Exception as exc:  # noqa: BLE001
                print("revoke", type(exc).__name__, str(exc)[:80], flush=True)
        mark_stopped()


if __name__ == "__main__":
    main()
