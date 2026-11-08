#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
拉取 CSQAQ 饰品详情：GET /proxies/api/v1/info/good?id={id}

网页抓取，使用浏览器 authorization（非 api.csqaq.com 的 ApiToken）。

环境变量：CSQAQ_AUTHORIZATION、CSQAQ_COOKIE（可选）

示例：
  set CSQAQ_AUTHORIZATION=...
  python scripts/fetch_csqaq_good_info.py --good-id 58 --pretty
"""

from __future__ import annotations

import argparse
import json
import os
import sys
from pathlib import Path
from urllib.parse import urlencode

_SCRIPTS_DIR = Path(__file__).resolve().parent
if str(_SCRIPTS_DIR) not in sys.path:
    sys.path.insert(0, str(_SCRIPTS_DIR))

from csqaq_web_common import (
    http_get,
    parse_csqaq_response,
    proxy_headers,
    read_secret_file,
)

GOOD_URL = "https://csqaq.com/proxies/api/v1/info/good"
DEFAULT_TIMEOUT_SEC = 30


def resolve_authorization(args: argparse.Namespace) -> str:
    if args.authorization_file:
        return read_secret_file(args.authorization_file)
    if args.authorization:
        return args.authorization.strip()
    return (os.environ.get("CSQAQ_AUTHORIZATION") or "").strip()


def resolve_cookie(args: argparse.Namespace) -> str | None:
    if args.cookie_file:
        return read_secret_file(args.cookie_file)
    if args.cookie:
        return args.cookie
    env = (os.environ.get("CSQAQ_COOKIE") or "").strip()
    return env or None


def main() -> int:
    parser = argparse.ArgumentParser(description="CSQAQ 饰品详情 info/good")
    parser.add_argument("--good-id", type=int, default=58)
    parser.add_argument("--authorization")
    parser.add_argument("--authorization-file", type=Path)
    parser.add_argument("--cookie")
    parser.add_argument("--cookie-file", type=Path)
    parser.add_argument("--timeout", type=int, default=DEFAULT_TIMEOUT_SEC)
    parser.add_argument("--out", type=Path)
    parser.add_argument("--pretty", action="store_true")
    args = parser.parse_args()

    auth = resolve_authorization(args)
    if not auth:
        print("需要 CSQAQ_AUTHORIZATION 或 --authorization", file=sys.stderr)
        return 2

    url = f"{GOOD_URL}?{urlencode({'id': args.good_id})}"
    headers = proxy_headers(
        authorization=auth,
        good_id=args.good_id,
        cookie=resolve_cookie(args),
        accept="*/*",
    )

    status, body = http_get(url, headers, args.timeout)
    if status != 200:
        print(f"HTTP {status}\n{body}", file=sys.stderr)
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
        print(f"已写入 {args.out}", file=sys.stderr)
    else:
        print(text if indent else json.dumps(data, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
