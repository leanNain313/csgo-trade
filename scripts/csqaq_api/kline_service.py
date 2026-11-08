"""单个饰品 K 线抓取：打开商品页后，用站点自己的 chartAll 按 max_time 翻页。"""
from __future__ import annotations

import json
import logging
import os
import sys
import time
from pathlib import Path
from typing import Any

_SCRIPTS_DIR = Path(__file__).resolve().parent.parent
if str(_SCRIPTS_DIR) not in sys.path:
    sys.path.insert(0, str(_SCRIPTS_DIR))

from fetch_csqaq_playwright import (  # noqa: E402
    CSQAQ_ORIGIN,
    DEFAULT_TIMEOUT_MS,
    new_browser_context,
)
from verify_gate import STATE_PATH, VERIFY_URL, abandoned, hold_slider, note_failed  # noqa: E402

log = logging.getLogger("csqaq-kline")
if not logging.getLogger().handlers:
    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")


CUTOFF_2023_08_01_MS = 1690828800000  # 2023-08-01 00:00 +08:00


def _reap_child_zombies() -> None:
    """回收挂在本进程上的僵尸子进程。

    Chromium 退出后会留下 chrome-headless 僵尸，父进程是 uvicorn，Playwright 不收尸。
    这些僵尸仍占 cgroup PID。systemd 默认 TasksMax=15% 把容器卡在约 3942，
    占满后连线程都创建不了，接口变成 can't start new thread。
    """
    reaped = 0
    idle = 0
    while idle < 4:
        try:
            pid, _status = os.waitpid(-1, os.WNOHANG)
        except ChildProcessError:
            break
        if pid == 0:
            idle += 1
            time.sleep(0.05)
            continue
        reaped += 1
        idle = 0
    if reaped:
        log.info("reap zombies count=%s", reaped)

# 在页面里找到会签发 authorization 的 chartAll，再按 max_time 往前翻。
# 直接重放上一次请求头会被站点拒绝，必须走这个导出函数。
_FETCH_JS = r"""
async (args) => {
  const chunks = window.webpackChunkant_design_pro;
  if (!chunks) return {err: "页面脚本未就绪"};
  let req;
  chunks.push([[Math.random().toString(36).slice(2)], {}, (r) => { req = r; }]);
  let chartAll = null;
  for (const id of Object.keys(req.m || {})) {
    let src = "";
    try { src = String(req.m[id]); } catch (e) { continue; }
    const mark = src.indexOf("/proxies/api/v1/info/simple/chartAll");
    if (mark < 0) continue;
    let exp;
    try { exp = req(id); } catch (e) { continue; }
    const names = [...src.slice(0, mark).matchAll(/function ([A-Za-z0-9_$]+)\(\)\{return \1=/g)];
    if (!names.length) continue;
    const inner = names[names.length - 1][1];
    const wrap = src.match(new RegExp(
      "function ([A-Za-z0-9_$]+)\\([^)]*\\)\\{return " + inner + "\\.apply\\(this,arguments\\)\\}"
    ));
    if (!wrap) continue;
    const exported = src.match(new RegExp(
      "([A-Za-z0-9_$]+):function\\(\\)\\{return " + wrap[1] + "\\}"
    ));
    if (!exported || typeof exp[exported[1]] !== "function") continue;
    chartAll = exp[exported[1]];
    break;
  }
  if (!chartAll) return {err: "未找到 chartAll 请求函数"};
  const callPage = async (body) => {
    let last = null;
    let tries = 0;
    for (let n = 0; n < 3; n++) {
      tries = n + 1;
      try {
        last = await chartAll(body);
      } catch (e) {
        last = {code: 500, msg: String(e)};
      }
      if (last && last.code === 200) return {res: last, tries};
      const trace = window.__chartAllTrace;
      if (trace && String(trace.body || "").includes('"code":405')) {
        return {res: last, tries, blocked: true};
      }
      if (n < 2) await new Promise((r) => setTimeout(r, 500));
    }
    return {res: last, tries};
  };
  const batches = [];
  const steps = [];
  const chartStarted = performance.now();
  let cursor = args.maxTime;
  let reached = false;
  for (let i = 0; i < args.maxPages; i++) {
    const pageStarted = performance.now();
    const called = await callPage({
      good_id: args.goodId,
      plat: args.plat,
      periods: args.periods,
      max_time: cursor,
    });
    const res = called.res;
    const trace = window.__chartAllTrace || null;
    const step = {
      page: i + 1,
      ms: Math.round(performance.now() - pageStarted),
      tries: called.tries,
      code: res && res.code,
      msg: (res && (res.msg || res.message)) || "",
      n: 0,
      oldest: null,
      newest: null,
      cursor,
    };
    if (!res || res.code !== 200) {
      steps.push(step);
      const blocked = !!called.blocked || (document.body && (document.body.innerText || "").includes("安全验证"));
      const traceBody = trace && trace.body ? String(trace.body).slice(0, 300) : "";
      let err = step.msg || "chartAll 无响应";
      if (blocked || traceBody.includes('"code":405')) {
        err = "站点拒绝 chartAll：code=405 Service Unavailable，页面要求完成滑块验证";
      }
      return {
        err,
        blocked,
        trace,
        batches,
        reached,
        steps,
        chartMs: Math.round(performance.now() - chartStarted),
      };
    }
    const batch = res.data || [];
    const times = batch
      .map((row) => Number(row && (row.t || row.timestamp || row.time)))
      .filter((n) => Number.isFinite(n));
    step.n = batch.length;
    step.oldest = times.length ? Math.min(...times) : null;
    step.newest = times.length ? Math.max(...times) : null;
    steps.push(step);
    if (!batch.length) break;
    batches.push(batch);
    if (step.oldest == null || step.oldest === cursor) break;
    if (args.since != null && step.oldest <= args.since) {
      reached = true;
      break;
    }
    cursor = step.oldest;
    if (i + 1 < args.maxPages) {
      const min = Number(args.slideMinMs) || 0;
      const max = Number(args.slideMaxMs) || min;
      if (max > 0) {
        const wait = Math.round(min + Math.random() * Math.max(0, max - min));
        await new Promise((r) => setTimeout(r, wait));
      }
    }
  }
  return {batches, reached, steps, chartMs: Math.round(performance.now() - chartStarted)};
}
"""


def _point_time(item: Any) -> int | None:
    if isinstance(item, (list, tuple)) and item:
        try:
            return int(item[0])
        except (ValueError, TypeError):
            return None
    if isinstance(item, dict):
        for k in ("time", "t", "timestamp", "max_time", "date"):
            if k in item:
                try:
                    return int(item[k])
                except (ValueError, TypeError):
                    continue
    return None


def fetch_single_kline(
    *, good_id: int, plat: int = 2, periods: str = "1day", max_time: int | None = None
) -> list[Any]:
    """兼容旧入口：只拉一批（最新一页）。"""
    return fetch_full_kline(
        good_id=good_id, plat=plat, periods=periods, max_time=max_time, max_pages=1
    )[0]


def _write_checkpoint(pages: int, oldest: int | None, points: list[Any]) -> None:
    path = os.environ.get("KLINE_CKPT")
    if not path:
        return
    try:
        with open(path, "w", encoding="utf-8") as f:
            json.dump({"pages": pages, "oldest": oldest, "points": points}, f, ensure_ascii=False)
    except Exception:
        pass


def fetch_full_kline(
    *,
    good_id: int,
    plat: int = 2,
    periods: str = "1day",
    max_time: int | None = None,
    since_ms: int | None = CUTOFF_2023_08_01_MS,
    max_pages: int = 74,
    slide_min_ms: int = 0,
    slide_max_ms: int = 0,
) -> tuple[list[Any], dict[str, Any]]:
    from playwright.sync_api import sync_playwright

    from csqaq_web_common import default_max_time_ms

    goods_url = f"{CSQAQ_ORIGIN}/goods/{good_id}"
    cursor = max_time if max_time is not None else default_max_time_ms()
    started = time.perf_counter()
    log.info(
        "fetch begin goodId=%s plat=%s periods=%s maxTime=%s since=%s maxPages=%s slideMs=%s-%s",
        good_id, plat, periods, cursor, since_ms, max_pages, slide_min_ms, slide_max_ms,
    )
    merged: dict[int, Any] = {}
    pages = 0
    reached_since = False
    browser_ms = 0
    page_ms = 0
    try:
        with sync_playwright() as p:
            browser_started = time.perf_counter()
            browser = p.chromium.launch(headless=True, args=["--disable-dev-shm-usage", "--no-sandbox"])
            browser_ms = _elapsed_ms(browser_started)
            try:
                context = new_browser_context(
                    browser, storage_state=STATE_PATH if STATE_PATH.is_file() else None, jwt=None
                )
                page = context.new_page()
                page.add_init_script(
                    """
                    window.__chartAllTrace = null;
                    const origFetch = window.fetch;
                    window.fetch = async function(input, init) {
                      const res = await origFetch.apply(this, arguments);
                      const url = typeof input === "string" ? input : (input && input.url) || "";
                      if (String(url).includes("chartAll")) {
                        const text = await res.clone().text();
                        window.__chartAllTrace = {status: res.status, body: text.slice(0, 300)};
                      }
                      return res;
                    };
                    const origOpen = XMLHttpRequest.prototype.open;
                    const origSend = XMLHttpRequest.prototype.send;
                    XMLHttpRequest.prototype.open = function(method, url) {
                      this.__chartUrl = url;
                      return origOpen.apply(this, arguments);
                    };
                    XMLHttpRequest.prototype.send = function() {
                      this.addEventListener("load", function() {
                        if (String(this.__chartUrl || "").includes("chartAll")) {
                          window.__chartAllTrace = {status: this.status, body: String(this.responseText || "").slice(0, 300)};
                        }
                      });
                      return origSend.apply(this, arguments);
                    };
                    """
                )
                page.route(
                    "**/*",
                    lambda route: route.abort()
                    if route.request.resource_type == "media"
                    else route.continue_(),
                )
                page_started = time.perf_counter()
                page.goto(goods_url, wait_until="domcontentloaded", timeout=DEFAULT_TIMEOUT_MS)
                try:
                    page.wait_for_load_state("load", timeout=15_000)
                except Exception as load_err:
                    log.warning(
                        "fetch page-load-timeout goodId=%s periods=%s elapsedMs=%s err=%s",
                        good_id, periods, _elapsed_ms(page_started), str(load_err)[:200],
                    )
                page.wait_for_function("() => !!window.webpackChunkant_design_pro", timeout=30_000)
                page_ms = _elapsed_ms(page_started)
                log.info(
                    "fetch page-ready goodId=%s periods=%s browserMs=%s pageMs=%s",
                    good_id, periods, browser_ms, page_ms,
                )
                fetch_args = {
                    "goodId": good_id,
                    "plat": plat,
                    "periods": periods,
                    "maxTime": cursor,
                    "maxPages": max_pages,
                    "since": since_ms,
                    "slideMinMs": slide_min_ms,
                    "slideMaxMs": slide_max_ms,
                }
                result = page.evaluate(_FETCH_JS, fetch_args)
                if isinstance(result, dict) and _needs_slider(result):
                    log.warning("fetch slider goodId=%s periods=%s", good_id, periods)
                    note_failed(good_id, page.url)
                    slider_err = str(result.get("err") or "滑块验证超时")
                    if hold_slider(page, context, page.url, timeout_s=600, good_id=good_id) and not abandoned():
                        result = page.evaluate(_FETCH_JS, fetch_args)
                    else:
                        raise RuntimeError(_slider_hint(slider_err if "滑块" in slider_err else "滑块验证超时"))
            finally:
                browser.close()
    except Exception as e:
        log.warning(
            "fetch error goodId=%s periods=%s elapsedMs=%s browserMs=%s pageMs=%s err=%s",
            good_id, periods, _elapsed_ms(started), browser_ms, page_ms, str(e)[:300],
        )
        raise
    finally:
        _reap_child_zombies()
    if not isinstance(result, dict):
        log.warning(
            "fetch error goodId=%s periods=%s elapsedMs=%s err=chartAll 返回异常",
            good_id, periods, _elapsed_ms(started),
        )
        raise RuntimeError("chartAll 返回异常")
    steps = result.get("steps") or []
    for step in steps:
        log.info(
            "fetch chartAll goodId=%s periods=%s page=%s elapsedMs=%s tries=%s code=%s returned=%s oldest=%s newest=%s cursor=%s msg=%s",
            good_id, periods, step.get("page"), step.get("ms"), step.get("tries"), step.get("code"),
            step.get("n"), step.get("oldest"), step.get("newest"), step.get("cursor"),
            str(step.get("msg") or "")[:120],
        )
    returned = sum(int(step.get("n") or 0) for step in steps)
    err = result.get("err")
    batches = result.get("batches") or []
    if err and not batches:
        log.warning(
            "fetch fail goodId=%s periods=%s elapsedMs=%s browserMs=%s pageMs=%s chartMs=%s returned=%s err=%s",
            good_id, periods, _elapsed_ms(started), browser_ms, page_ms, result.get("chartMs"),
            returned, str(err)[:300],
        )
        raise RuntimeError(_slider_hint(str(err)))
    for batch in batches:
        for item in batch:
            t = _point_time(item)
            if t is not None:
                merged[t] = item
        pages += 1
    reached_since = bool(result.get("reached"))
    if err and not reached_since:
        log.warning(
            "fetch fail goodId=%s periods=%s pages=%s elapsedMs=%s chartMs=%s returned=%s err=%s",
            good_id, periods, pages, _elapsed_ms(started), result.get("chartMs"), returned, str(err)[:300],
        )
        raise RuntimeError(_slider_hint(str(err)))
    data = [merged[k] for k in sorted(merged)]
    if since_ms is not None:
        data = [x for x in data if (_point_time(x) or 0) >= since_ms]
    oldest = _point_time(data[0]) if data else None
    newest = _point_time(data[-1]) if data else None
    _write_checkpoint(pages, oldest, data)
    total_ms = _elapsed_ms(started)
    chart_ms = int(result.get("chartMs") or 0)
    meta = {
        "pages": pages,
        "returned": returned,
        "points": len(data),
        "oldest": oldest,
        "newest": newest,
        "reachedSince": reached_since,
        "timing": {
            "totalMs": total_ms,
            "browserMs": browser_ms,
            "pageLoadMs": page_ms,
            "chartMs": chart_ms,
        },
    }
    log.info(
        "fetch done goodId=%s periods=%s pages=%s returned=%s points=%s oldest=%s newest=%s reachedSince=%s elapsedMs=%s browserMs=%s pageMs=%s chartMs=%s",
        good_id, periods, pages, returned, len(data), oldest, newest, reached_since,
        total_ms, browser_ms, page_ms, chart_ms,
    )
    return data, meta


def _slider_hint(message: str) -> str:
    if "滑块" not in message:
        return message
    if VERIFY_URL in message:
        return message
    return message + "：" + VERIFY_URL


def _needs_slider(result: dict[str, Any]) -> bool:
    if result.get("blocked"):
        return True
    return "滑块" in str(result.get("err") or "")


def _body_has_slider(page) -> bool:
    try:
        text = page.locator("body").inner_text(timeout=3_000)
    except Exception:
        return False
    return "安全验证" in text


def _raise_slider(page, good_id: int) -> None:
    """商品页本身不一定带弹窗。只请求一页，让站点把滑块弹出来，不继续翻页。"""
    if _body_has_slider(page):
        log.info("verify slider already visible goodId=%s", good_id)
        return
    from csqaq_web_common import default_max_time_ms

    try:
        page.wait_for_function("() => !!window.webpackChunkant_design_pro", timeout=20_000)
    except Exception as e:
        log.warning("verify slider script not ready goodId=%s err=%s", good_id, str(e)[:200])
        return
    result = page.evaluate(
        _FETCH_JS,
        {
            "goodId": good_id,
            "plat": 2,
            "periods": "1hour",
            "maxTime": default_max_time_ms(),
            "maxPages": 1,
            "since": None,
            "slideMinMs": 0,
            "slideMaxMs": 0,
        },
    )
    err = ""
    blocked = False
    if isinstance(result, dict):
        err = str(result.get("err") or "")[:180]
        blocked = bool(result.get("blocked"))
    log.info("verify slider trigger goodId=%s blocked=%s err=%s", good_id, blocked, err)
    for _ in range(12):
        if _body_has_slider(page):
            log.info("verify slider visible goodId=%s", good_id)
            return
        page.wait_for_timeout(500)
    log.warning("verify slider not visible after trigger goodId=%s", good_id)


def open_slider_page(good_id: int, timeout_s: int = 900) -> str:
    """打开获取失败的那一页并挂起，直到本机滑完或超时。不翻页抓取。"""
    if good_id <= 0:
        raise RuntimeError("没有获取失败的饰品，不会打开其它页面")
    from playwright.sync_api import sync_playwright

    goods_url = f"{CSQAQ_ORIGIN}/goods/{good_id}"
    log.info("verify open goodId=%s url=%s", good_id, goods_url)
    try:
        with sync_playwright() as p:
            browser = p.chromium.launch(headless=True, args=["--disable-dev-shm-usage", "--no-sandbox"])
            try:
                context = new_browser_context(
                    browser, storage_state=STATE_PATH if STATE_PATH.is_file() else None, jwt=None
                )
                page = context.new_page()
                page.route(
                    "**/*",
                    lambda route: route.abort() if route.request.resource_type == "media" else route.continue_(),
                )
                page.goto(goods_url, wait_until="domcontentloaded", timeout=DEFAULT_TIMEOUT_MS)
                try:
                    page.wait_for_load_state("load", timeout=15_000)
                except Exception:
                    pass
                _raise_slider(page, good_id)
                hint = None
                if not _body_has_slider(page):
                    hint = "站点这次没有弹出安全验证，当前画面是商品页。抓取被拦住时，弹窗会停在这里。"
                saved = hold_slider(page, context, page.url, timeout_s=timeout_s, message=hint, good_id=good_id)
                return "已保存浏览器状态" if saved else "等待结束，尚未确认滑完"
            finally:
                browser.close()
    finally:
        _reap_child_zombies()


def _elapsed_ms(started: float) -> int:
    return int((time.perf_counter() - started) * 1000)
