# 行情补数程序

点「同步数据」时，Java 仍到 `/tmp` 找程序，不读这个目录。

| 文件 | `/tmp` 上的名字 | 补什么 |
|---|---|---|
| `sync_financial_reports.py` | `/tmp/sync_financial_reports.py` | 财报 |
| `sync_tencent_profile.py` | `/tmp/sync_tencent_profile.py` | 总市值和行业 |
| `sync_tencent_daily.py` | `/tmp/sync_tencent_daily.py` | 日线。这次同步不拉起它 |

口令不写在脚本里。运行前要有 `QUANT_PASSWORD`、`QUANT_GRANT_TOKEN`、`PGPASSWORD`。巨潮访问键和访问密钥由 Java 放进 `CNINFO_KEY`、`CNINFO_SECRET`。

这台机器 `/tmp` 里正在用的副本没有被这次提交换掉。
