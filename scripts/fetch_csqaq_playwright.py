#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
在真实浏览器上下文中拉取 CSQAQ /proxies/api/...（由站点 JS 自动计算 authorization）。

依赖：
  pip install playwright
  playwright install chromium

公开接口（chartAll / info/good）未登录即可访问：只需由页面 JS 为每次请求生成的 authorization，
不需要 JWT_TOKEN。JWT 仅用于登录态接口（收藏、个人中心等），可选。

JWT 注入（仅登录功能需要，任选其一）：
  --jwt-token / 环境变量 CSQAQ_JWT_TOKEN
  --jwt-file  单行 JWT 文件（勿提交 git）
  --storage-state  已保存的 Playwright 登录态（见 --save-storage）

示例（游客，无头即可）：
  python scripts/fetch_csqaq_playwright.py chart-all --good-id 58
  python scripts/fetch_csqaq_playwright.py good-info --good-id 58

登录态示例：
  python scripts/fetch_csqaq_playwright.py chart-all --headed --save-storage scripts/.csqaq_storage.json
"""

from __future__ import annotations

import argparse
import json
import os
import sys
from pathlib import Path
from typing import Any

_SCRIPTS_DIR = Path(__file__).resolve().parent
if str(_SCRIPTS_DIR) not in sys.path:
    sys.path.insert(0, str(_SCRIPTS_DIR))

from csqaq_web_common import BROWSER_UA, default_max_time_ms, read_secret_file

CSQAQ_ORIGIN = "https://csqaq.com"
CHART_ALL_PATH = "/proxies/api/v1/info/simple/chartAll"
GOOD_INFO_PATH = "/proxies/api/v1/info/good"
DEFAULT_TIMEOUT_MS = 90_000
# 商品页默认 POST /info/chart；K 线 OHLC 需切周期后才 POST chartAll
PERIOD_UI_LABELS: dict[str, str] = {
    "1hour": "1小时",
    "4hour": "4小时",
    "1day": "日K",
    "1week": "周K",
    "7day": "7天",
    "30day": "30天",
    "3month": "3月",
    "1year": "1年",
}


def resolve_jwt(args: argparse.Namespace) -> str | None:
    if args.jwt_file:
        return read_secret_file(str(args.jwt_file))
    if args.jwt_token:
        return args.jwt_token.strip()
    env = (os.environ.get("CSQAQ_JWT_TOKEN") or "").strip()
    return env or None


def inject_jwt_script(jwt: str) -> str:
    # 在任意 csqaq.com 页面脚本执行前写入 localStorage
    token_json = json.dumps(jwt)
    return f"""
(() => {{
  try {{
    localStorage.setItem("JWT_TOKEN", {token_json});
  }} catch (e) {{}}
}})();
"""


def parse_csqaq_json(data: dict[str, Any]) -> dict[str, Any]:
    if data.get("code") != 200:
        msg = data.get("msg", "未知错误")
        raise RuntimeError(f"业务失败 code={data.get('code')} msg={msg}")
    return data


def new_browser_context(context, *, storage_state: Path | None, jwt: str | None) -> Any:
    context_kwargs: dict[str, Any] = {
        "locale": "zh-CN",
        "viewport": {"width": 1280, "height": 800},
        "user_agent": BROWSER_UA,
    }
    if storage_state and storage_state.is_file():
        context_kwargs["storage_state"] = str(storage_state)
    ctx = context.new_context(**context_kwargs)
    if jwt:
        ctx.add_init_script(inject_jwt_script(jwt))
    return ctx


def trigger_chart_all_ui(page, periods: str) -> None:
    """滚动到 K 线区域，点亮图表后再点周期，触发带 authorization 的 chartAll。"""
    page.get_by_text("K线图", exact=True).scroll_into_view_if_needed(timeout=30_000)
    page.wait_for_timeout(800)
    try:
        has_period_btns = page.get_by_text("1小时", exact=False).count() > 0
    except Exception:
        has_period_btns = False
    if not has_period_btns:
        for fb in ("K线图", "K线"):
            loc = page.get_by_text(fb, exact=(fb == "K线图"))
            if loc.count() == 0:
                continue
            try:
                loc.first.click(timeout=5_000)
                page.wait_for_timeout(2500)
                break
            except Exception:
                continue
    label = PERIOD_UI_LABELS.get(periods)
    if label:
        loc = page.get_by_text(label, exact=False)
        if loc.count():
            try:
                loc.first.click(timeout=5_000)
                page.wait_for_timeout(600)
            except Exception:
                pass


def chart_all_response_matcher(good_id: int, periods: str):
    def _match(resp) -> bool:
        if CHART_ALL_PATH not in resp.url or resp.request.method != "POST":
            return False
        raw = resp.request.post_data or ""
        return str(good_id) in raw and periods in raw

    return _match


def run_chart_all(
    *,
    good_id: int,
    plat: int,
    periods: str,
    max_time: int | None,
    jwt: str | None,
    headed: bool,
    storage_state: Path | None,
    save_storage: Path | None,
    login_wait_sec: int,
    out: Path | None,
    pretty: bool,
) -> int:
    from playwright.sync_api import sync_playwright

    goods_url = f"{CSQAQ_ORIGIN}/goods/{good_id}"

    with sync_playwright() as p:
        browser = p.chromium.launch(headless=not headed)
        context = new_browser_context(
            browser, storage_state=storage_state, jwt=jwt
        )
        page = context.new_page()

        if headed and not jwt and not (storage_state and storage_state.is_file()):
            page.goto(CSQAQ_ORIGIN, wait_until="domcontentloaded", timeout=DEFAULT_TIMEOUT_MS)
            print(
                f"可选：在浏览器中登录；{login_wait_sec} 秒后继续（公开 K 线可不登录）…",
                file=sys.stderr,
            )
            page.wait_for_timeout(login_wait_sec * 1000)

        match = chart_all_response_matcher(good_id, periods)
        with page.expect_response(match, timeout=DEFAULT_TIMEOUT_MS) as resp_info:
            page.goto(goods_url, wait_until="domcontentloaded", timeout=DEFAULT_TIMEOUT_MS)
            page.wait_for_timeout(2_000)
            trigger_chart_all_ui(page, periods)
        response = resp_info.value
        if response.status != 200:
            raise RuntimeError(f"chartAll HTTP {response.status}")

        body = response.json()
        data = parse_csqaq_json(body)

        if save_storage:
            save_storage.parent.mkdir(parents=True, exist_ok=True)
            context.storage_state(path=str(save_storage))
            print(f"已保存登录态到 {save_storage}", file=sys.stderr)

        browser.close()

    indent = 2 if pretty or out else None
    text = json.dumps(data, ensure_ascii=False, indent=indent)
    if out:
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(text + ("\n" if indent else ""), encoding="utf-8")
        print(f"已写入 {out}（K 线 {len(data.get('data') or [])} 条）", file=sys.stderr)
    else:
        print(text if indent else json.dumps(data, ensure_ascii=False))
    return 0


def run_good_info(
    *,
    good_id: int,
    jwt: str | None,
    headed: bool,
    storage_state: Path | None,
    save_storage: Path | None,
    login_wait_sec: int,
    out: Path | None,
    pretty: bool,
) -> int:
    from playwright.sync_api import sync_playwright

    goods_url = f"{CSQAQ_ORIGIN}/goods/{good_id}"

    with sync_playwright() as p:
        browser = p.chromium.launch(headless=not headed)
        context = new_browser_context(
            browser, storage_state=storage_state, jwt=jwt
        )
        page = context.new_page()
        if headed and not jwt and not (storage_state and storage_state.is_file()):
            page.goto(CSQAQ_ORIGIN, wait_until="domcontentloaded", timeout=DEFAULT_TIMEOUT_MS)
            print(f"可选登录，等待 {login_wait_sec} 秒…", file=sys.stderr)
            page.wait_for_timeout(login_wait_sec * 1000)

        def is_good_info(resp) -> bool:
            return GOOD_INFO_PATH in resp.url and f"id={good_id}" in resp.url

        with page.expect_response(is_good_info, timeout=DEFAULT_TIMEOUT_MS) as resp_info:
            page.goto(goods_url, wait_until="domcontentloaded", timeout=DEFAULT_TIMEOUT_MS)
        response = resp_info.value
        data = parse_csqaq_json(response.json())

        if save_storage:
            save_storage.parent.mkdir(parents=True, exist_ok=True)
            context.storage_state(path=str(save_storage))
            print(f"已保存登录态到 {save_storage}", file=sys.stderr)
        browser.close()

    indent = 2 if pretty or out else None
    text = json.dumps(data, ensure_ascii=False, indent=indent)
    if out:
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(text + ("\n" if indent else ""), encoding="utf-8")
        print(f"已写入 {out}", file=sys.stderr)
    else:
        print(text if indent else json.dumps(data, ensure_ascii=False))
    return 0


def add_common_args(parser: argparse.ArgumentParser) -> None:
    parser.add_argument("--jwt-token", help="JWT（与 localStorage JWT_TOKEN 相同）")
    parser.add_argument("--jwt-file", type=Path, help="JWT 单行文件")
    parser.add_argument("--storage-state", type=Path, help="Playwright storage_state JSON")
    parser.add_argument("--save-storage", type=Path, help="成功后保存 storage_state")
    parser.add_argument("--headed", action="store_true", help="显示浏览器（手动登录）")
    parser.add_argument("--login-wait", type=int, default=90, help="手动登录等待秒数")
    parser.add_argument("--out", type=Path)
    parser.add_argument("--pretty", action="store_true")


def main() -> int:
    parser = argparse.ArgumentParser(description="CSQAQ Playwright 网页上下文抓取")
    sub = parser.add_subparsers(dest="command", required=True)

    p_chart = sub.add_parser("chart-all", help="K 线 chartAll")
    add_common_args(p_chart)
    p_chart.add_argument("--good-id", type=int, default=58)
    p_chart.add_argument("--plat", type=int, default=2)
    p_chart.add_argument("--periods", default="1day")
    p_chart.add_argument("--max-time", type=int, default=None)

    p_good = sub.add_parser("good-info", help="饰品详情 info/good")
    add_common_args(p_good)
    p_good.add_argument("--good-id", type=int, default=58)

    args = parser.parse_args()
    jwt = resolve_jwt(args)

    common = {
        "jwt": jwt,
        "headed": args.headed,
        "storage_state": args.storage_state,
        "save_storage": args.save_storage,
        "login_wait_sec": args.login_wait,
        "out": args.out,
        "pretty": args.pretty,
    }

    if args.command == "chart-all":
        return run_chart_all(
            good_id=args.good_id,
            plat=args.plat,
            periods=args.periods,
            max_time=args.max_time,
            **common,
        )
    if args.command == "good-info":
        return run_good_info(good_id=args.good_id, **common)
    return 2


if __name__ == "__main__":
    raise SystemExit(main())
