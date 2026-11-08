#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
拉取 CSQAQ 网站 K 线：POST /proxies/api/v1/info/simple/chartAll

Reqable 抓包要点（常见脚本失败原因）：
  1. 必须是 POST，参数在 JSON body，不能挂在 URL 上
  2. 字段名：good_id、plat、periods、max_time（蛇形，非 camelCase）
  3. 请求头 authorization 为浏览器会话值（Network 里复制），会过期，与 ApiToken 无关
  4. 需要 origin、referer（https://csqaq.com/goods/{good_id}）、Content-Type application/json;charset=UTF-8
  5. 不要手写 Content-Length；body 用紧凑 JSON：separators=(',', ':')

环境变量：
  CSQAQ_AUTHORIZATION — authorization 请求头（从浏览器/Reqable 复制）
  CSQAQ_COOKIE        — 可选，整行 Cookie

示例：
  set CSQAQ_AUTHORIZATION=0f8c71511a1t-9b7bfa-...
  python scripts/fetch_csqaq_chart_all.py --good-id 58 --plat 2 --periods 1day

  python scripts/fetch_csqaq_chart_all.py --authorization-file scripts/.csqaq_authorization --pretty
"""

from __future__ import annotations

import argparse
import json
import os
import sys
from pathlib import Path

_SCRIPTS_DIR = Path(__file__).resolve().parent
if str(_SCRIPTS_DIR) not in sys.path:
    sys.path.insert(0, str(_SCRIPTS_DIR))

from csqaq_web_common import (
    default_max_time_ms,
    http_post_json,
    parse_csqaq_response,
    proxy_headers,
    read_secret_file,
)

CHART_ALL_URL = "https://csqaq.com/proxies/api/v1/info/simple/chartAll"
DEFAULT_TIMEOUT_SEC = 30

# 抓包中 plat=2 对应悠悠有品侧图表（按站点前端枚举）
PLAT_CHOICES = (1, 2, 3, 4)


def resolve_authorization(args: argparse.Namespace) -> str:
    if args.authorization_file:
        return read_secret_file(args.authorization_file)
    if args.authorization:
        return args.authorization.strip()
    env = (os.environ.get("CSQAQ_AUTHORIZATION") or "").strip()
    if env:
        return env
    return ""


def resolve_cookie(args: argparse.Namespace) -> str | None:
    if args.cookie_file:
        return read_secret_file(args.cookie_file)
    if args.cookie:
        return args.cookie
    env = (os.environ.get("CSQAQ_COOKIE") or "").strip()
    return env or None


def main() -> int:
    parser = argparse.ArgumentParser(description="CSQAQ chartAll 网页代理接口")
    parser.add_argument("--good-id", type=int, default=58, help="饰品 ID")
    parser.add_argument("--plat", type=int, default=2, choices=PLAT_CHOICES, help="平台枚举，抓包为 2")
    parser.add_argument(
        "--periods",
        default="1day",
        help='周期，如 1day、1hour（与网页选项一致）',
    )
    parser.add_argument(
        "--max-time",
        type=int,
        default=None,
        help="毫秒时间戳，默认中国区次日 0 点（与浏览器一致）",
    )
    parser.add_argument("--authorization", help="authorization 头")
    parser.add_argument("--authorization-file", type=Path, help="authorization 单行文件")
    parser.add_argument("--cookie", help="Cookie 整行")
    parser.add_argument("--cookie-file", type=Path, help="Cookie 文件")
    parser.add_argument("--timeout", type=int, default=DEFAULT_TIMEOUT_SEC)
    parser.add_argument("--out", type=Path, help="输出 JSON 文件")
    parser.add_argument("--pretty", action="store_true", help="格式化打印")
    args = parser.parse_args()

    auth = resolve_authorization(args)
    if not auth:
        print(
            "缺少 authorization：在浏览器打开 csqaq.com 商品页，F12 → Network → chartAll → "
            "复制 Request Headers 里的 authorization，或设置 CSQAQ_AUTHORIZATION / --authorization-file",
            file=sys.stderr,
        )
        return 2

    payload = {
        "good_id": args.good_id,
        "plat": args.plat,
        "periods": args.periods,
        "max_time": args.max_time if args.max_time is not None else default_max_time_ms(),
    }
    headers = proxy_headers(
        authorization=auth,
        good_id=args.good_id,
        cookie=resolve_cookie(args),
    )

    status, body = http_post_json(CHART_ALL_URL, headers, payload, args.timeout)
    if status != 200:
        print(f"HTTP {status}\n{body}", file=sys.stderr)
        if status == 500 and "Service Unavailable" in body:
            print(
                "\n提示：authorization 可能已过期，或请求环境被风控。"
                "请在本机用 Reqable/浏览器刚抓到的 authorization 重试。",
                file=sys.stderr,
            )
        return 1

    try:
        data = parse_csqaq_response(body)
    except (json.JSONDecodeError, ValueError, RuntimeError) as e:
        print(f"解析失败: {e}\n{body[:2000]}", file=sys.stderr)
        return 1

    indent = 2 if args.pretty or args.out else None
    text = json.dumps(data, ensure_ascii=False, indent=indent)
    if args.out:
        args.out.parent.mkdir(parents=True, exist_ok=True)
        args.out.write_text(text + ("\n" if indent else ""), encoding="utf-8")
        print(f"已写入 {args.out}（K 线 {len(data.get('data') or [])} 条）", file=sys.stderr)
    else:
        print(text if indent else json.dumps(data, ensure_ascii=False))

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
