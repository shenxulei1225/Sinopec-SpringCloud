#!/usr/bin/env python3
"""按巨潮定期报告补财报，公告日用东方财富。

口令从环境变量读：QUANT_PASSWORD、QUANT_GRANT_TOKEN、PGPASSWORD。脚本里不保存口令。

净利润写归母净利润。净资产写归母权益。
巨潮没有的报告期，只用东方财富的营业收入、归母净利润和公告日，其余科目留空。
两处都有金额时写巨潮。没有公告日的新报告期不新建。
不写日线，不用腾讯简况里的利润和收入覆盖这里。打开页面不跑这个脚本。
"""
import json
import os
import subprocess
import threading
import time
import urllib.error
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor, as_completed


def env_value(name):
    value = os.environ.get(name, "").strip()
    if not value:
        raise SystemExit(name + " 没有设置")
    return value



API = "http://127.0.0.1:15080/admin-api"
DONE_PATH = "/tmp/financial_report_done.txt"
PID_PATH = "/tmp/quant-financial-sync.pid"
CURRENT_PATH = "/tmp/quant-financial-sync.json"
WORKERS = 1
SEC_CODE = "F-53876939d737439893212ec87e0cd954"
PERIOD_CODE = "F-4433e973beb547158d81d97f6818f7b9"
NOTICE_CODE = "F-f4413dafdeaf4331b1e5f34400a474aa"
INCOME_CODE = "F-3a7dfdd8fec24e2fbc5e4b3bf1050231"
PROFIT_CODE = "F-a2cc3a37b7974825a11325f970465de5"

# 巨潮字段码 -> 目录里的科目。百分数按接口原值保存，单位是 %。
LINES = [
    ("F089N", "营业收入", INCOME_CODE),
    ("F102N", "净利润", PROFIT_CODE),
    ("F129N", "净资产", None),
    ("F101N", "合并净利润", None),
    ("F103N", "扣非净利润", None),
    ("F090N", "营业成本", None),
    ("F097N", "营业利润", None),
    ("F118N", "资产总计", None),
    ("F121N", "负债合计", None),
    ("F105N", "经营现金流", None),
    ("F078N", "毛利率", None),
    ("F011N", "营业利润率", None),
    ("F017N", "净利润率", None),
    ("F014N", "净资产收益率", None),
    ("F041N", "资产负债率", None),
    ("F052N", "营业收入增长率", None),
    ("F053N", "净利润增长率", None),
    ("F042N", "流动比率", None),
    ("F043N", "速动比率", None),
]
NEW_SPECS = {
    "净资产": ("元", "归属于母公司所有者权益。来源是巨潮定期报告财务指标。"),
    "合并净利润": ("元", "合并利润表的净利润，含少数股东损益。来源是巨潮定期报告财务指标。"),
    "扣非净利润": ("元", "扣除非经常性损益后的归母净利润。来源是巨潮定期报告财务指标。"),
    "营业成本": ("元", "营业成本。来源是巨潮定期报告财务指标。"),
    "营业利润": ("元", "营业利润。来源是巨潮定期报告财务指标。"),
    "资产总计": ("元", "资产总计。来源是巨潮定期报告财务指标。"),
    "负债合计": ("元", "负债合计。来源是巨潮定期报告财务指标。"),
    "经营现金流": ("元", "经营活动现金流量净额。来源是巨潮定期报告财务指标。"),
    "毛利率": ("%", "毛利率，接口给出的百分数。来源是巨潮定期报告财务指标。"),
    "营业利润率": ("%", "营业利润率，接口给出的百分数。来源是巨潮定期报告财务指标。"),
    "净利润率": ("%", "净利润率，接口给出的百分数。来源是巨潮定期报告财务指标。"),
    "净资产收益率": ("%", "净资产收益率，接口给出的百分数。来源是巨潮定期报告财务指标。"),
    "资产负债率": ("%", "资产负债率，接口给出的百分数。来源是巨潮定期报告财务指标。"),
    "营业收入增长率": ("%", "营业收入增长率，接口给出的百分数。来源是巨潮定期报告财务指标。"),
    "净利润增长率": ("%", "净利润增长率，接口给出的百分数。来源是巨潮定期报告财务指标。"),
    "流动比率": ("倍", "流动比率。来源是巨潮定期报告财务指标。"),
    "速动比率": ("倍", "速动比率。来源是巨潮定期报告财务指标。"),
}

TOKEN = ""
CNINFO_TOKEN = ""
CNINFO_UNTIL = 0.0
LOCK = threading.Lock()
TOKEN_LOCK = threading.Lock()
STATS = {"stocks": 0, "created": 0, "updated": 0, "skipped": 0, "failed": 0}
FIELD_CODES = {}


def request(method, path, body=None, headers=None, timeout=60):
    data = None if body is None else json.dumps(body).encode()
    req = urllib.request.Request(API + path, data=data, headers=headers, method=method)
    with urllib.request.urlopen(req, timeout=timeout) as res:
        payload = json.load(res)
    if payload.get("code") not in (0, 200):
        raise RuntimeError(payload.get("msg") or str(payload.get("code")))
    return payload.get("data")


def field_headers():
    return {
        "Authorization": "Bearer " + env_value("QUANT_GRANT_TOKEN"),
        "tenant-id": "126",
        "Content-Type": "application/json",
    }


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


def login():
    global TOKEN
    data = request(
        "POST",
        "/system/auth/login",
        {"username": "quantadmin", "password": env_value("QUANT_PASSWORD"), "captchaVerification": "0000"},
        {"tenant-id": "126", "Content-Type": "application/json", "x-skip-authorization": "1"},
    )
    TOKEN = data["accessToken"]


def psql(sql):
    result = subprocess.run(
        ["psql", "-h", "127.0.0.1", "-U", "postgres", "-d", "sinopec", "-At", "-F", "\t", "-c", sql],
        check=True,
        capture_output=True,
        text=True,
        env={**os.environ, "PGPASSWORD": env_value("PGPASSWORD")},
    )
    return [line.split("\t") for line in result.stdout.splitlines() if line]


def set_financial_write(enabled):
    req = urllib.request.Request(
        API + "/dynamicbusiness/catalog-role-grant/list?roleId=278",
        headers=grant_headers(),
    )
    with urllib.request.urlopen(req, timeout=30) as res:
        items = json.load(res)["data"]
    for item in items:
        if item.get("registryCode") == "quant_financial_report" and item.get("subject") == "entity":
            ops = set(item.get("operations") or [])
            if enabled:
                ops.update(["create", "update"])
            else:
                ops.discard("create")
                ops.discard("update")
            item["operations"] = sorted(ops)
    request(
        "PUT",
        "/dynamicbusiness/catalog-role-grant/save",
        {
            "roleId": 278,
            "items": [
                {
                    "registryCode": item["registryCode"],
                    "subject": item["subject"],
                    "operations": item.get("operations") or [],
                }
                for item in items
            ],
        },
        grant_headers(),
    )


def prepare_fields():
    existing = {row[0]: row[1] for row in psql(
        "SELECT name, code FROM dynamicbusiness.dynamic_field WHERE tenant_id=126 AND deleted=false"
    )}
    for name, (unit, description) in NEW_SPECS.items():
        code = existing.get(name)
        if not code:
            field_id = request(
                "POST",
                "/dynamicbusiness/field/create",
                {
                    "name": name,
                    "type": "NUMBER",
                    "unit": unit,
                    "description": description,
                    "source": "USER",
                    "status": 1,
                    "isSearchable": False,
                    "isSortable": False,
                },
                field_headers(),
            )
            request(
                "POST",
                "/dynamicbusiness/business/models/fields/assign",
                {
                    "modelId": 3470,
                    "fieldId": field_id,
                    "required": False,
                    "isSearchable": False,
                    "isFilterable": False,
                    "isSortable": False,
                },
                field_headers(),
            )
            code = psql(f"SELECT code FROM dynamicbusiness.dynamic_field WHERE id={int(field_id)}")[0][0]
        FIELD_CODES[name] = code
    FIELD_CODES["营业收入"] = INCOME_CODE
    FIELD_CODES["净利润"] = PROFIT_CODE
    request(
        "PUT",
        "/dynamicbusiness/field/update",
        {
            "id": 14039,
            "name": "净利润",
            "type": "NUMBER",
            "unit": "元",
            "description": "归属于母公司股东的净利润。来源是巨潮定期报告财务指标。",
            "source": "USER",
            "status": 1,
        },
        field_headers(),
    )


def cninfo_token(force=False):
    """巨潮访问令牌会过期。缓存按接口给的有效期提前两分钟换掉。force 时丢掉旧令牌再申请。"""
    global CNINFO_TOKEN, CNINFO_UNTIL
    with TOKEN_LOCK:
        if not force and CNINFO_TOKEN and time.time() < CNINFO_UNTIL:
            return CNINFO_TOKEN
        body = urllib.parse.urlencode({
            "grant_type": "client_credentials",
            "client_id": os.environ["CNINFO_KEY"],
            "client_secret": os.environ["CNINFO_SECRET"],
        }).encode()
        req = urllib.request.Request(
            "http://webapi.cninfo.com.cn/api-cloud-platform/oauth2/token",
            data=body,
            headers={"Content-Type": "application/x-www-form-urlencoded", "User-Agent": "Mozilla/5.0"},
        )
        payload = json.load(urllib.request.urlopen(req, timeout=30))
        CNINFO_TOKEN = payload["access_token"]
        try:
            seconds = int(payload.get("expires_in") or 1500)
        except (TypeError, ValueError):
            seconds = 1500
        CNINFO_UNTIL = time.time() + max(60, seconds - 120)
        return CNINFO_TOKEN


def number_of(value):
    if value is None or value == "":
        return None
    try:
        return float(value)
    except (TypeError, ValueError):
        return None


def token_expired(exc):
    text = str(exc)
    return "405" in text or "token过期" in text


def cninfo_periods(code):
    delay = 3
    last_error = None
    token_retries = 0
    for attempt in range(8):
        try:
            return cninfo_periods_once(code)
        except (urllib.error.HTTPError, RuntimeError, TimeoutError) as exc:
            last_error = exc
            text = str(exc)
            if token_expired(exc) and token_retries < 2:
                token_retries += 1
                cninfo_token(force=True)
                continue
            if "429" not in text and "RateLimit" not in text:
                raise
            time.sleep(delay)
            delay = min(delay * 2, 90)
    raise last_error


def cninfo_periods_once(code):
    token = cninfo_token()
    url = "http://webapi.cninfo.com.cn/api/stock/p_stock2303?" + urllib.parse.urlencode({
        "scode": code,
        "access_token": token,
    })
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0", "Referer": "http://webapi.cninfo.com.cn/"})
    try:
        with urllib.request.urlopen(req, timeout=40) as res:
            payload = json.load(res)
    except urllib.error.HTTPError as exc:
        if exc.code == 429:
            raise RuntimeError("cninfo 429") from exc
        raise
    if str(payload.get("resultcode")) not in ("200", "0", "None") and payload.get("resultcode") not in (None, 200):
        raise RuntimeError("cninfo " + str(payload.get("resultcode")) + " " + str(payload.get("resultmsg") or "")[:80])
    chosen = {}
    for row in payload.get("records") or []:
        date = str(row.get("F069D") or "")[:10]
        kind = str(row.get("F071V") or "")
        report = str(row.get("F002V") or "")
        if len(date) != 10 or "合并" not in kind:
            continue
        if report and "定期" not in report:
            continue
        current = chosen.get(date)
        if current is None or ("本期" in kind and "本期" not in str(current.get("F071V") or "")):
            chosen[date] = row
    return chosen


def eastmoney_periods(code):
    found = {}
    page = 1
    while page <= 8:
        query = urllib.parse.urlencode({
            "reportName": "RPT_F10_FINANCE_GINCOME",
            "columns": "SECURITY_CODE,REPORT_DATE,NOTICE_DATE,OPERATE_INCOME,PARENT_NETPROFIT",
            "pageSize": 200,
            "pageNumber": page,
            "filter": f'(SECURITY_CODE="{code}")',
            "sortColumns": "REPORT_DATE",
            "sortTypes": "-1",
        })
        req = urllib.request.Request(
            "https://datacenter-web.eastmoney.com/api/data/v1/get?" + query,
            headers={"User-Agent": "Mozilla/5.0"},
        )
        payload = json.load(urllib.request.urlopen(req, timeout=30))
        rows = ((payload.get("result") or {}).get("data")) or []
        for row in rows:
            date = str(row.get("REPORT_DATE") or "")[:10]
            notice = str(row.get("NOTICE_DATE") or "")[:10]
            if len(date) != 10:
                continue
            found[date] = {
                "notice": notice if len(notice) == 10 else None,
                "income": number_of(row.get("OPERATE_INCOME")),
                "profit": number_of(row.get("PARENT_NETPROFIT")),
            }
        if len(rows) < 200:
            break
        page += 1
    return found


def values_from(cn_row, east_row):
    values = {}
    if cn_row:
        for source, name, _fixed in LINES:
            amount = number_of(cn_row.get(source))
            if amount is not None:
                values[name] = amount
    elif east_row:
        if east_row["income"] is not None:
            values["营业收入"] = east_row["income"]
        if east_row["profit"] is not None:
            values["净利润"] = east_row["profit"]
    return values


def save_period(stock, date, notice, values, existing):
    custom = {
        SEC_CODE: stock["id"],
        PERIOD_CODE: date,
    }
    for name, amount in values.items():
        custom[FIELD_CODES[name]] = amount
    found = existing.get((stock["id"], date))
    if found:
        custom[NOTICE_CODE] = found["notice"] or notice
        if not custom.get(NOTICE_CODE):
            return "skip"
        request(
            "PUT",
            "/dynamicbusiness/business/entities/update",
            {
                "id": found["id"],
                "registryCode": "quant_financial_report",
                "baseFields": {
                    "entityTypeCode": "quant_financial_report",
                    "modelId": 3470,
                    "name": found["name"],
                    "status": 1,
                },
                "customFields": custom,
            },
            quant_headers(),
        )
        return "updated"
    if not notice or not values:
        return "skip"
    request(
        "POST",
        "/dynamicbusiness/business/entities/create",
        {
            "registryCode": "quant_financial_report",
            "baseFields": {
                "entityTypeCode": "quant_financial_report",
                "modelId": 3470,
                "name": f"{stock['code']} {stock['name']} {date}",
                "status": 1,
            },
            "customFields": {**custom, NOTICE_CODE: notice},
        },
        quant_headers(),
    )
    return "created"


def mark_running():
    with open(PID_PATH, "w", encoding="utf-8") as handle:
        handle.write(str(os.getpid()))


def mark_current(stock):
    with open(CURRENT_PATH, "w", encoding="utf-8") as handle:
        json.dump({"code": stock["code"], "name": stock["name"]}, handle, ensure_ascii=False)


def mark_stopped():
    for path in (PID_PATH, CURRENT_PATH):
        try:
            os.remove(path)
        except FileNotFoundError:
            pass


def one(stock, existing):
    mark_current(stock)
    try:
        cn_rows = cninfo_periods(stock["code"])
        east_rows = eastmoney_periods(stock["code"])
    except Exception as exc:  # noqa: BLE001
        return stock["code"] + " " + type(exc).__name__ + " " + str(exc)[:140]
    dates = set(cn_rows) | set(east_rows)
    created = updated = skipped = 0
    try:
        for date in sorted(dates):
            east_row = east_rows.get(date)
            values = values_from(cn_rows.get(date), east_row)
            notice = east_row["notice"] if east_row else None
            result = save_period(stock, date, notice, values, existing)
            if result == "created":
                created += 1
            elif result == "updated":
                updated += 1
            else:
                skipped += 1
    except Exception as exc:  # noqa: BLE001
        return stock["code"] + " write " + type(exc).__name__ + " " + str(exc)[:140]
    with LOCK:
        STATS["stocks"] += 1
        STATS["created"] += created
        STATS["updated"] += updated
        STATS["skipped"] += skipped
        with open(DONE_PATH, "a", encoding="utf-8") as handle:
            handle.write(str(stock["id"]) + "\n")
        time.sleep(1.2)
        if STATS["stocks"] % 20 == 0:
            print(
                f"progress stocks={STATS['stocks']} created={STATS['created']} updated={STATS['updated']} skipped={STATS['skipped']}",
                flush=True,
            )
    return None


def main():
    mark_running()
    print("--- resume from button ---", flush=True)
    granted = False
    try:
        login()
        prepare_fields()
        print("fields ready", len(FIELD_CODES), flush=True)
        stocks = []
        for row in psql(
            """
            SELECT id, f_c61468614b0641bea0ee1f5107794355, f_225ae57edd96491bb6d1136fddd9977c,
                   COALESCE(custom_fields->>'F-d6f51dc95b9c4ad7a3a9cf06e745299a', '')
            FROM dynamicbusiness.ent_quant_security_t126
            WHERE deleted = false
            """
        ):
            if len(row) < 4 or row[3] == "index":
                continue
            code = "".join(ch for ch in row[1] if ch.isdigit())[-6:]
            if len(code) != 6:
                continue
            stocks.append({"id": int(row[0]), "code": code, "name": row[2] or code})
        done = set()
        if os.path.exists(DONE_PATH):
            done = {int(line) for line in open(DONE_PATH, encoding="utf-8") if line.strip().isdigit()}
        stocks = [stock for stock in stocks if stock["id"] not in done]
        print(f"stocks={len(stocks)}", flush=True)
        if not stocks:
            return
        set_financial_write(True)
        granted = True
        existing = {}
        for row in psql(
            """
            SELECT id, f_53876939d737439893212ec87e0cd954, f_4433e973beb547158d81d97f6818f7b9::text,
                   COALESCE(f_f4413dafdeaf4331b1e5f34400a474aa::text, ''), name
            FROM dynamicbusiness.ent_quant_financial_report_t126
            WHERE deleted = false
            """
        ):
            existing[(int(row[1]), row[2][:10])] = {"id": int(row[0]), "notice": row[3][:10], "name": row[4]}
        print(f"existing={len(existing)}", flush=True)
        with ThreadPoolExecutor(max_workers=WORKERS) as pool:
            futures = [pool.submit(one, stock, existing) for stock in stocks]
            for future in as_completed(futures):
                message = future.result()
                if message:
                    with LOCK:
                        STATS["failed"] += 1
                    print("fail", message, flush=True)
    finally:
        print(
            f"done stocks={STATS['stocks']} created={STATS['created']} updated={STATS['updated']} skipped={STATS['skipped']} failed={STATS['failed']}",
            flush=True,
        )
        if granted:
            try:
                set_financial_write(False)
                print("financial write revoked", flush=True)
            except Exception as exc:  # noqa: BLE001
                print("revoke", type(exc).__name__, str(exc)[:80], flush=True)
        mark_stopped()


if __name__ == "__main__":
    main()
