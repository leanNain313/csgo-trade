# -*- coding: utf-8 -*-
"""CSQAQ 网站同源代理请求公共逻辑（非 api.csqaq.com ApiToken 开放平台）。"""

from __future__ import annotations

import gzip
import json
import urllib.error
import urllib.request
from datetime import datetime, timedelta, timezone
from typing import Any

BROWSER_UA = (
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/154.0.0.0 Safari/537.36"
)
CSQAQ_ORIGIN = "https://csqaq.com"
TZ_CN = timezone(timedelta(hours=8))


def default_max_time_ms(now: datetime | None = None) -> int:
    """与浏览器一致：中国区次日 0 点的毫秒时间戳（抓包 max_time 即此逻辑）。"""
    cur = now or datetime.now(TZ_CN)
    next_midnight = (cur + timedelta(days=1)).replace(
        hour=0, minute=0, second=0, microsecond=0
    )
    return int(next_midnight.timestamp() * 1000)


def merge_cookie_header(cookie: str | None) -> str | None:
    if not cookie:
        return None
    return "; ".join(part.strip() for part in cookie.replace("\n", ";").split(";") if part.strip())


def proxy_headers(
    *,
    authorization: str,
    good_id: int,
    cookie: str | None = None,
    accept: str = "application/json",
) -> dict[str, str]:
    headers = {
        "authorization": authorization.strip(),
        "user-agent": BROWSER_UA,
        "accept": accept,
        "content-type": "application/json;charset=UTF-8",
        "origin": CSQAQ_ORIGIN,
        "referer": f"{CSQAQ_ORIGIN}/goods/{good_id}",
        "accept-language": "zh-CN,zh;q=0.9",
        "sec-ch-ua": '"Chromium";v="154", "Google Chrome";v="154", "Not A(Brand";v="99"',
        "sec-ch-ua-mobile": "?0",
        "sec-ch-ua-platform": '"Windows"',
        "sec-fetch-site": "same-origin",
        "sec-fetch-mode": "cors",
        "sec-fetch-dest": "empty",
    }
    merged = merge_cookie_header(cookie)
    if merged:
        headers["cookie"] = merged
    return headers


def read_secret_file(path: str) -> str:
    with open(path, encoding="utf-8") as f:
        return f.read().strip()


def http_post_json(
    url: str,
    headers: dict[str, str],
    payload: dict[str, Any],
    timeout_sec: int,
) -> tuple[int, str]:
    body = json.dumps(payload, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    req = urllib.request.Request(url, data=body, method="POST", headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=timeout_sec) as resp:
            raw = resp.read()
            if resp.headers.get("Content-Encoding", "").lower() == "gzip":
                raw = gzip.decompress(raw)
            charset = resp.headers.get_content_charset() or "utf-8"
            return resp.status, raw.decode(charset, errors="replace")
    except urllib.error.HTTPError as e:
        raw = e.read()
        if e.headers.get("Content-Encoding", "").lower() == "gzip":
            try:
                raw = gzip.decompress(raw)
            except OSError:
                pass
        return e.code, raw.decode("utf-8", errors="replace")


def http_get(
    url: str,
    headers: dict[str, str],
    timeout_sec: int,
) -> tuple[int, str]:
    req = urllib.request.Request(url, method="GET", headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=timeout_sec) as resp:
            raw = resp.read()
            if resp.headers.get("Content-Encoding", "").lower() == "gzip":
                raw = gzip.decompress(raw)
            charset = resp.headers.get_content_charset() or "utf-8"
            return resp.status, raw.decode(charset, errors="replace")
    except urllib.error.HTTPError as e:
        raw = e.read()
        if e.headers.get("Content-Encoding", "").lower() == "gzip":
            try:
                raw = gzip.decompress(raw)
            except OSError:
                pass
        return e.code, raw.decode("utf-8", errors="replace")


def parse_csqaq_response(body: str) -> dict[str, Any]:
    data = json.loads(body)
    if not isinstance(data, dict):
        raise ValueError("响应不是 JSON 对象")
    if data.get("code") != 200:
        msg = data.get("msg", data.get("message", "未知错误"))
        raise RuntimeError(f"业务失败 code={data.get('code')} msg={msg}")
    return data
