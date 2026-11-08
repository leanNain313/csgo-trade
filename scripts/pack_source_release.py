# -*- coding: utf-8 -*-
"""打包项目源码为 zip，排除构建产物，并对配置文件脱敏。"""
from __future__ import annotations

import fnmatch
import os
import re
import shutil
import tempfile
import zipfile
from datetime import datetime
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT_DIR = ROOT / "dist"
ZIP_NAME = f"item-record-source-{datetime.now().strftime('%Y%m%d')}.zip"

# 相对路径匹配（目录用 / 结尾或单独目录名）
EXCLUDE_DIR_NAMES = {
    ".git",
    ".idea",
    ".cursor",
    ".serena",
    ".spec-workflow",
    "node_modules",
    "target",
    "dist",
    "logs",
    "__pycache__",
    ".pytest_cache",
    "agent-tools",
    "report-figures",
    "terminals",
}

EXCLUDE_GLOBS = [
    "*.log",
    "*.class",
    "*.jar",
    "*.war",
    "*.dumpstream",
    "*.tgz",
    "package-lock.json",
    "request.txt",
    "verify_token.txt",
    "csgo_trading_backup*.sql",
    "20230502126*.docx",
    "*-模板备份.docx",
    "*-完成稿.docx",
    "_gen_report.py",
    "pack_source_release.py",
    "frontend/1.txt",
    "饰品id*.txt",
    "import_all_data_navicat.sql",
    "03_market_item_part*.sql",
    "shot_*.png",
]

# scripts/data 下大体积采集数据不算源码
EXCLUDE_PATH_PREFIXES = [
    "scripts/data/",
    "sql/csgo_trading_backup",
]

SANITIZE_APPLICATION_YML = """spring:
  application:
    name: csgo-item-trading
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://${MYSQL_HOST:localhost}:${MYSQL_PORT:3306}/${MYSQL_DATABASE:csgo_trading}?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: ${MYSQL_USERNAME:root}
    password: ${MYSQL_PASSWORD:change_me}
  jackson:
    date-format: yyyy-MM-dd HH:mm:ss
    time-zone: GMT+8
    serialization:
      write-dates-as-timestamps: false
    deserialization:
      fail-on-unknown-properties: false
  mail:
    host: ${MAIL_HOST:smtp.example.com}
    port: ${MAIL_PORT:587}
    username: ${MAIL_USERNAME:your_email@example.com}
    password: ${MAIL_PASSWORD:your_mail_password}
    default-encoding: UTF-8
    properties:
      mail:
        smtp:
          auth: true
          starttls:
            enable: true
            required: true
          connectiontimeout: 5000
          timeout: 5000
          writetimeout: 5000
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD:change_me}
      timeout: 20s

mybatis-plus:
  mapper-locations: classpath:mapper/*.xml
  type-aliases-package: com.csgo.trading.entity
  configuration:
    map-underscore-to-camel-case: true
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl

server:
  port: 8080
  forward-headers-strategy: native
  tomcat:
    max-http-form-post-size: 32MB
    max-swallow-size: 32MB

ip-location:
  pconline:
    enabled: true
    base-url: https://whois.pconline.com.cn
    timeout-ms: 5000
    user-agent: csgo-item-trading/1.0
  ip-api:
    enabled: true
    base-url: http://ip-api.com
    timeout-ms: 5000

csqaq:
  api-token: ${CSQAQ_API_TOKEN:your_csqaq_api_token}
  base-url: https://api.csqaq.com
  broad-index-id: ${CSQAQ_BROAD_INDEX_ID:1}
  broad-kline-periods: [1hour, 4hour, 1day, 7day]
  request-timeout-ms: ${CSQAQ_REQUEST_TIMEOUT_MS:10000}
  rate-limit-per-second: ${CSQAQ_RATE_LIMIT_PER_SECOND:1}
  queue-key: ${CSQAQ_QUEUE_KEY:csqaq:api:queue}
  queue-consumer-enabled: ${CSQAQ_QUEUE_CONSUMER_ENABLED:true}
  queue-brpop-timeout-seconds: ${CSQAQ_QUEUE_BRPOP_TIMEOUT_SECONDS:5}
  consumer-lock-ttl-seconds: ${CSQAQ_CONSUMER_LOCK_TTL_SECONDS:30}
  enqueue-dedup-seconds: ${CSQAQ_ENQUEUE_DEDUP_SECONDS:10}

steamdt-web:
  enabled: ${STEAMDT_WEB_ENABLED:true}
  base-url: ${STEAMDT_WEB_BASE_URL:https://www.steamdt.com}
  summary-path: /api/index/statistics/v1/summary
  kline-path: /api/user/item/block/v1/kline
  access-token: ${STEAMDT_WEB_ACCESS_TOKEN:your_steamdt_access_token}
  device-id: ${STEAMDT_WEB_DEVICE_ID:your-steamdt-device-id}
  language: zh_CN
  currency: CNY
  app-version: 1.0.0
  device: "1"
  origin: https://www.steamdt.com
  referer: https://www.steamdt.com/section?type=BROAD
  kline-page-size: 70
  kline-page-interval-ms: 300
  kline-max-pages: 400
  request-timeout-ms: ${STEAMDT_WEB_REQUEST_TIMEOUT_MS:10000}
  user-agent: csgo-item-trading/1.0

steamdt-open:
  enabled: ${STEAMDT_OPEN_ENABLED:true}
  base-url: ${STEAMDT_OPEN_BASE_URL:https://open.steamdt.com}
  index-path: /open/cs2/broad/v1/index
  api-key: ${STEAMDT_API_KEY:}
  user-agent: csgo-item-trading/1.0

csqaq-crawl:
  base-url: ${CSQAQ_CRAWL_BASE_URL:http://localhost:8091}
  request-timeout-ms: ${CSQAQ_CRAWL_REQUEST_TIMEOUT_MS:120000}
  rate-limit-interval-seconds: ${CSQAQ_CRAWL_RATE_LIMIT_INTERVAL_SECONDS:2}
  queue-key: ${CSQAQ_CRAWL_QUEUE_KEY:csqaq:crawl:queue}
  queue-consumer-enabled: ${CSQAQ_CRAWL_QUEUE_CONSUMER_ENABLED:true}
  queue-brpop-timeout-seconds: ${CSQAQ_CRAWL_QUEUE_BRPOP_TIMEOUT_SECONDS:5}
  consumer-lock-ttl-seconds: ${CSQAQ_CRAWL_CONSUMER_LOCK_TTL_SECONDS:30}
  enqueue-dedup-seconds: ${CSQAQ_CRAWL_ENQUEUE_DEDUP_SECONDS:10}
  kline-max-pages: ${CSQAQ_CRAWL_KLINE_MAX_PAGES:74}
  routes:
    health: /health
    kline: /api/csqaq/kline
    kline-delta: /api/csqaq/kline/delta

broad-market:
  raw-payload-retention-days: ${BROAD_MARKET_RAW_PAYLOAD_RETENTION_DAYS:180}
  kline-window-size: ${BROAD_MARKET_KLINE_WINDOW_SIZE:300}
  kline-window-max-size: ${BROAD_MARKET_KLINE_WINDOW_MAX_SIZE:1000}

catalog:
  import-path: ../饰品id_20260423（后缀更新为json）.txt
  auto-import-on-startup: true

cache:
  category-ttl-hours: 24
  market-item-ttl-hours: 24
  suggest-ttl-minutes: 30

jwt:
  secret: ${JWT_SECRET:change-me-to-a-long-random-secret}
  expiration-ms: ${JWT_EXPIRATION_MS:604800000}

open-api:
  header-name: X-Open-Token
  rate-limit-per-minute: 60
  max-points: 2000
  param-max-length: 2000

springdoc:
  swagger-ui:
    path: /swagger-ui.html
    tags-sorter: alpha
    operations-sorter: alpha
  api-docs:
    path: /v3/api-docs
  group-configs:
    - group: default
      display-name: 全部接口
      paths-to-match: /**
      packages-to-scan: com.csgo.trading.controller
knife4j:
  enable: true
  setting:
    language: zh_cn
"""

PACK_README = """# 源码包说明（脱敏版）

本压缩包仅包含项目源码与脚本，已排除 `node_modules`、`target`、日志、数据库备份及大体量采集数据。

## 配置

敏感信息已从 `backend/src/main/resources/application.yml` 中移除，请通过环境变量或本地未提交的 `application-local.yml` 配置：

- `MYSQL_*`：数据库
- `REDIS_*`：Redis
- `MAIL_*`：邮件
- `CSQAQ_API_TOKEN`：CSQAQ 接口
- `STEAMDT_WEB_ACCESS_TOKEN`、`STEAMDT_WEB_DEVICE_ID`：SteamDT
- `CSQAQ_CRAWL_BASE_URL`：本地爬取服务地址
- `JWT_SECRET`：JWT 密钥

可参考仓库内 `README.md`、`快速启动指南.md`、`部署文档.md` 启动前后端。

## 未包含内容

- 前端 `npm install` 依赖（需自行安装）
- Maven 构建产物
- `scripts/data/` 下外部平台原始 JSON
- 课程设计 Word 报告与个人调试文件
"""


def rel_posix(path: Path) -> str:
    return path.relative_to(ROOT).as_posix()


def should_exclude(rel: str, is_dir: bool) -> bool:
    parts = rel.split("/")
    for part in parts:
        if part in EXCLUDE_DIR_NAMES:
            return True
    for prefix in EXCLUDE_PATH_PREFIXES:
        if rel.startswith(prefix):
            return True
    name = parts[-1] if parts else rel
    for pattern in EXCLUDE_GLOBS:
        if fnmatch.fnmatch(name, pattern) or fnmatch.fnmatch(rel, pattern):
            return True
    if is_dir and name in EXCLUDE_DIR_NAMES:
        return True
    return False


def copy_tree_filtered(src: Path, dst: Path) -> tuple[int, int]:
    files = 0
    skipped = 0
    for dirpath, dirnames, filenames in os.walk(src):
        dir_path = Path(dirpath)
        rel_dir = rel_posix(dir_path)
        if rel_dir == ".":
            rel_dir = ""
        # 原地过滤子目录，避免走进排除目录
        kept_dirs = []
        for name in dirnames:
            rel = f"{rel_dir}/{name}" if rel_dir else name
            if should_exclude(rel, True):
                skipped += 1
            else:
                kept_dirs.append(name)
        dirnames[:] = kept_dirs

        for name in filenames:
            rel = f"{rel_dir}/{name}" if rel_dir else name
            if should_exclude(rel, False):
                skipped += 1
                continue
            src_file = dir_path / name
            out_file = dst / rel
            out_file.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(src_file, out_file)
            files += 1
    return files, skipped


def sanitize_file(rel: str, path: Path) -> None:
    key = rel.replace("\\", "/")
    if key == "backend/src/main/resources/application.yml":
        path.write_text(SANITIZE_APPLICATION_YML, encoding="utf-8", newline="\n")
        return
    if key == "email.md":
        text = path.read_text(encoding="utf-8", errors="replace")
        text = re.sub(r"password:\s*\S+", "password: ${MAIL_PASSWORD:your_mail_password}", text)
        path.write_text(text, encoding="utf-8", newline="\n")
        return
    if key == "scripts/csqaq_api/verify_gate.py":
        text = path.read_text(encoding="utf-8", errors="replace")
        text = re.sub(
            r'VERIFY_URL = "http://[^"]+/verify\?token=" \+ VERIFY_TOKEN',
            'VERIFY_BASE = os.environ.get("CSQAQ_VERIFY_BASE_URL", "http://localhost:8091").rstrip("/")\n'
            'VERIFY_URL = VERIFY_BASE + "/verify?token=" + VERIFY_TOKEN',
            text,
        )
        path.write_text(text, encoding="utf-8", newline="\n")
        return
    if key == "scripts/migrate_nginx_frontend.py":
        text = path.read_text(encoding="utf-8", errors="replace")
        text = re.sub(r"175\.24\.138\.204|122\.51\.49\.208", "your.server.host", text)
        text = re.sub(r'"host":\s*"[\d.]+"', '"host": "your.server.host"', text)
        path.write_text(text, encoding="utf-8", newline="\n")
        return
    if key in {"scripts/apply_image_url_migration.py", "scripts/sync_remote_schema.py"}:
        text = path.read_text(encoding="utf-8", errors="replace")
        text = re.sub(
            r'HOST = "[\d.]+"',
            'HOST = os.environ.get("SSH_HOST", "your.server.host")',
            text,
        )
        path.write_text(text, encoding="utf-8", newline="\n")


def sanitize_hosts_in_file(path: Path) -> None:
    if path.suffix.lower() not in {
        ".yml",
        ".yaml",
        ".sql",
        ".py",
        ".md",
        ".sh",
        ".txt",
        ".java",
        ".ts",
        ".vue",
        ".json",
        ".xml",
        ".properties",
    }:
        return
    text = path.read_text(encoding="utf-8", errors="replace")
    new = text
    new = re.sub(r"175\.24\.138\.204", "your.db.host", new)
    new = re.sub(r"122\.51\.49\.208", "localhost", new)
    if new != text:
        path.write_text(new, encoding="utf-8", newline="\n")


def scan_secrets(staging: Path) -> list[str]:
    patterns = [
        r"mysql_f[A-Za-z0-9]+",
        r"redis_b[A-Za-z0-9]+",
        r"ADUD8157O6M1I18749K302B0",
        r"2807b7bf-20bb-4700-bf75-b31017d4fec1",
        r"hzfqhxisiwfudfeb",
        r"yefucur@qq\.com",
        r"175\.24\.138\.204",
        r"122\.51\.49\.208",
    ]
    skip_names = {"pack_source_release.py", "SOURCE_PACK_README.md"}
    hits: list[str] = []
    for path in staging.rglob("*"):
        if not path.is_file():
            continue
        if path.name in skip_names:
            continue
        if path.suffix.lower() in {".png", ".jpg", ".jpeg", ".gif", ".zip", ".jar", ".class"}:
            continue
        try:
            content = path.read_text(encoding="utf-8", errors="ignore")
        except OSError:
            continue
        rel = path.relative_to(staging).as_posix()
        for pat in patterns:
            if re.search(pat, content):
                hits.append(f"{rel} -> {pat}")
                break
    return hits


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    zip_path = OUT_DIR / ZIP_NAME
    with tempfile.TemporaryDirectory(prefix="item-record-pack-") as tmp:
        staging = Path(tmp) / "item-record"
        staging.mkdir()
        files, skipped = copy_tree_filtered(ROOT, staging)
        (staging / "SOURCE_PACK_README.md").write_text(PACK_README, encoding="utf-8", newline="\n")
        for path in staging.rglob("*"):
            if not path.is_file():
                continue
            rel = path.relative_to(staging).as_posix()
            if rel == "SOURCE_PACK_README.md":
                continue
            sanitize_file(rel, path)
            sanitize_hosts_in_file(path)

        hits = scan_secrets(staging)
        if hits:
            report = staging.parent / "secret-scan.txt"
            report.write_text("\n".join(hits), encoding="utf-8")
            raise SystemExit(
                "脱敏后仍检测到疑似密钥，已中止打包。详情见临时目录 secret-scan.txt\n" + "\n".join(hits[:20])
            )

        with zipfile.ZipFile(zip_path, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as zf:
            for path in sorted(staging.rglob("*")):
                if path.is_file():
                    arc = path.relative_to(staging.parent).as_posix()
                    zf.write(path, arc)

    size_mb = zip_path.stat().st_size / (1024 * 1024)
    print(f"已生成: {zip_path}")
    print(f"包含文件数: {files}，跳过: {skipped}，大小: {size_mb:.2f} MB")


if __name__ == "__main__":
    main()
