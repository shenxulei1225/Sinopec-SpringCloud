#!/usr/bin/env python3
"""把腾讯不复权日线和复权因子写入日线目录。同一证券同一天盖掉旧价格。不写新浪行情中心。

口令从环境变量读：QUANT_PASSWORD、QUANT_GRANT_TOKEN、PGPASSWORD。脚本里不保存口令。
"""
import json
import os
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


from datetime import datetime, timedelta

API = "http://127.0.0.1:15080/admin-api"
WORKERS = 2
DONE_PATH = "/tmp/tencent_daily_done.txt"
BAR_FIELDS = {
    "security": "F-03d383a8f8564c7c90e8f0fc9bf09d6a",
    "date": "F-9347272d06e5496992d24a36c350d511",
    "open": "F-8f7d491954a643ea975bc316c9af3289",
    "high": "F-35c0ce947e0e4a419a2f98219c1ef695",
    "low": "F-e64d939cba81404997248050630933b8",
    "close": "F-043fcef160b847638f598d73e2a5d642",
    "volume": "F-cc8e309870734d259eb3c1e5065dc582",
    "factor": "F-0efa8c921819425583bd85ed0b56d69e",
}
LOCK = threading.Lock()
STATS = {"stocks": 0, "created": 0, "updated": 0, "failed": 0, "skipped": 0}
TOKEN = ""


def request(method, path, body=None, headers=None, timeout=120):
    data = None if body is None else json.dumps(body).encode()
    req = urllib.request.Request(API + path, data=data, headers=headers, method=method)
    with urllib.request.urlopen(req, timeout=timeout) as res:
        payload = json.load(res)
    if payload.get("code") not in (0, 200):
        raise RuntimeError(payload.get("msg") or str(payload.get("code")))
    return payload.get("data")


def quant_headers():
    return {
        "Authorization": "Bearer " + TOKEN,
        "tenant-id": "126",
        "Content-Type": "application/json",
        "User-Agent": "Mozilla/5.0",
    }


def login():
    global TOKEN
    data = request(
        "POST",
        "/system/auth/login",
        {"username": "quantadmin", "password": env_value("QUANT_PASSWORD"), "captchaVerification": "0000"},
        {"tenant-id": "126", "Content-Type": "application/json", "x-skip-authorization": "1"},
    )
    TOKEN = data["accessToken"]
    with open("/tmp/quant_token.txt", "w", encoding="utf-8") as handle:
        handle.write(TOKEN)


def grant_headers():
    return {
        "Authorization": "Bearer " + env_value("QUANT_GRANT_TOKEN"),
        "tenant-id": "125",
        "visit-tenant-id": "126",
        "Content-Type": "application/json",
    }


def load_grants():
    req = urllib.request.Request(
        API + "/dynamicbusiness/catalog-role-grant/list?roleId=278",
        headers=grant_headers(),
    )
    with urllib.request.urlopen(req, timeout=30) as res:
        return json.load(res)["data"]


def save_grants(items):
    body = {
        "roleId": 278,
        "items": [
            {"registryCode": item["registryCode"], "subject": item["subject"], "operations": item.get("operations") or []}
            for item in items
        ],
    }
    request("PUT", "/dynamicbusiness/catalog-role-grant/save", body, grant_headers())


def set_daily_ops(extra):
    items = load_grants()
    for item in items:
        if item.get("registryCode") == "quant_daily_bar" and item.get("subject") == "entity":
            ops = set(item.get("operations") or [])
            if extra:
                ops.update(["create", "update"])
            else:
                ops.discard("create")
                ops.discard("update")
            item["operations"] = sorted(ops)
    save_grants(items)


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


def tencent_page(symbol, end, adjusted):
    suffix = ",hfq" if adjusted else ","
    url = (
        "https://proxy.finance.qq.com/ifzqgtimg/appstock/app/newfqkline/get?param="
        f"{symbol},day,1990-01-01,{end},2000{suffix}"
    )
    last = None
    for attempt in range(4):
        req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0", "Referer": "https://gu.qq.com"})
        try:
            with urllib.request.urlopen(req, timeout=20) as res:
                payload = json.load(res)
            break
        except urllib.error.HTTPError as exc:
            last = exc
            exc.close()
            if exc.code not in (429, 501, 503):
                raise
            time.sleep(1.5 * (attempt + 1))
    else:
        raise last
    node = (payload.get("data") or {}).get(symbol) or {}
    rows = node.get("hfqday" if adjusted else "day") or []
    return rows if isinstance(rows, list) else []


def collect(symbol, adjusted):
    end = "2026-12-31"
    found = {}
    for _ in range(8):
        rows = tencent_page(symbol, end, adjusted)
        if not rows:
            break
        for row in rows:
            if isinstance(row, list) and row:
                found[str(row[0])] = row
        earliest = str(rows[0][0])
        if earliest <= "1990-01-02":
            break
        previous = datetime.strptime(earliest, "%Y-%m-%d") - timedelta(days=1)
        nxt = previous.strftime("%Y-%m-%d")
        if nxt >= end:
            break
        end = nxt
    return found


def bars_of(symbol):
    raw = collect(symbol, False)
    hfq = collect(symbol, True)
    merged = []
    for day, row in sorted(raw.items()):
        other = hfq.get(day)
        if not other:
            continue
        try:
            open_ = float(row[1])
            close = float(row[2])
            high = float(row[3])
            low = float(row[4])
            hands = float(row[5])
            hfq_close = float(other[2])
        except (IndexError, TypeError, ValueError):
            continue
        if close <= 0 or hfq_close <= 0:
            continue
        merged.append({
            "date": day,
            "open": open_,
            "close": close,
            "high": high,
            "low": low,
            "volume": hands * 100,
            "factor": hfq_close / close,
        })
    return merged


def fields_of(security_id, code, row):
    return {
        BAR_FIELDS["security"]: security_id,
        BAR_FIELDS["date"]: row["date"],
        BAR_FIELDS["open"]: row["open"],
        BAR_FIELDS["high"]: row["high"],
        BAR_FIELDS["low"]: row["low"],
        BAR_FIELDS["close"]: row["close"],
        BAR_FIELDS["volume"]: row["volume"],
        BAR_FIELDS["factor"]: row["factor"],
    }


def create_bars(security_id, code, rows):
    items = [{
        "name": f"{code} {row['date']}",
        "customFields": fields_of(security_id, code, row),
    } for row in rows]
    for start in range(0, len(items), 200):
        request("POST", "/dynamicbusiness/business/entities/batch-create", {
            "registryCode": "quant_daily_bar",
            "base": {"baseFields": {"entityTypeCode": "quant_daily_bar", "modelId": 3469, "name": "日线", "status": 1}},
            "items": items[start:start + 200],
        }, quant_headers())


def update_bar(security_id, code, row, bar_id):
    request("PUT", "/dynamicbusiness/business/entities/update", {
        "id": bar_id,
        "registryCode": "quant_daily_bar",
        "baseFields": {
            "entityTypeCode": "quant_daily_bar",
            "modelId": 3469,
            "name": f"{code} {row['date']}",
            "status": 1,
        },
        "customFields": fields_of(security_id, code, row),
    }, quant_headers())


def same(existing, row):
    return (
        abs(existing["close"] - row["close"]) < 0.0001
        and abs(existing["factor"] - row["factor"]) < 0.0001
        and abs(existing["volume"] - row["volume"]) < 1
    )


def one_stock(stock, existing):
    symbol = symbol_of(stock["code"], stock["exchange"])
    if not symbol:
        with LOCK:
            STATS["failed"] += 1
        return stock["code"] + " no-symbol"
    try:
        rows = bars_of(symbol)
        if not rows:
            with LOCK:
                STATS["skipped"] += 1
            return None
        creating = []
        updated = 0
        for row in rows:
            current = existing.get((stock["id"], row["date"]))
            if current and same(current, row):
                continue
            if current:
                update_bar(stock["id"], stock["code"], row, current["id"])
                updated += 1
            else:
                creating.append(row)
        if creating:
            create_bars(stock["id"], stock["code"], creating)
    except Exception as exc:  # noqa: BLE001
        with LOCK:
            STATS["failed"] += 1
        return stock["code"] + " " + type(exc).__name__ + " " + str(exc)[:120]
    with LOCK:
        STATS["stocks"] += 1
        STATS["created"] += len(creating)
        STATS["updated"] += updated
        with open(DONE_PATH, "a", encoding="utf-8") as handle:
            handle.write(str(stock["id"]) + "\n")
        if STATS["stocks"] % 5 == 0:
            print(
                f"progress stocks={STATS['stocks']} created={STATS['created']} updated={STATS['updated']} failed={STATS['failed']}",
                flush=True,
            )
    return None


def main():
    only = os.environ.get("ONLY_CODE", "").strip()
    login()
    set_daily_ops(True)
    stock_rows = psql(
        """
        SELECT id, f_c61468614b0641bea0ee1f5107794355, f_df31ea114ada4bbbaff87165c0cce521
        FROM dynamicbusiness.ent_quant_security_t126
        WHERE deleted = false
        """
    )
    stocks = [
        {"id": int(row[0]), "code": row[1] if len(row) > 1 else "", "exchange": row[2] if len(row) > 2 else ""}
        for row in stock_rows
    ]
    if only:
        stocks = [stock for stock in stocks if stock["code"].lower().endswith(only.lower()) or stock["code"].lower() == only.lower()]
    done = set()
    if os.path.exists(DONE_PATH) and not only:
        done = {int(line) for line in open(DONE_PATH, encoding="utf-8") if line.strip().isdigit()}
        stocks = [stock for stock in stocks if stock["id"] not in done]
    pair_rows = psql(
        """
        SELECT id, f_03d383a8f8564c7c90e8f0fc9bf09d6a, f_9347272d06e5496992d24a36c350d511::text,
               f_043fcef160b847638f598d73e2a5d642, f_cc8e309870734d259eb3c1e5065dc582, f_0efa8c921819425583bd85ed0b56d69e
        FROM dynamicbusiness.ent_quant_daily_bar_t126
        WHERE deleted = false
        """
    )
    existing = {}
    for row in pair_rows:
        if len(row) < 6:
            continue
        existing[(int(row[1]), row[2])] = {
            "id": int(row[0]),
            "close": float(row[3] or 0),
            "volume": float(row[4] or 0),
            "factor": float(row[5] or 0),
        }
    print(f"stocks={len(stocks)} existing_pairs={len(existing)}", flush=True)
    started = time.time()
    failed = False
    with ThreadPoolExecutor(max_workers=1 if only else WORKERS) as pool:
        futures = [pool.submit(one_stock, stock, existing) for stock in stocks]
        for future in as_completed(futures):
            message = future.result()
            if message:
                failed = True
                print("fail", message, flush=True)
    print(
        f"done stocks={STATS['stocks']} created={STATS['created']} updated={STATS['updated']} skipped={STATS['skipped']} failed={STATS['failed']} seconds={round(time.time()-started)}",
        flush=True,
    )
    if not only and not failed and STATS["failed"] == 0:
        set_daily_ops(False)
        print("grants restored", flush=True)


if __name__ == "__main__":
    main()
