"""FastAPI：单个饰品 K 线，全量 + 差量，供 Java 主项目调用。"""
from __future__ import annotations

import logging
import threading
import time

from fastapi import Body, FastAPI, Query, Request
from fastapi.responses import HTMLResponse, JSONResponse, Response

from kline_service import CUTOFF_2023_08_01_MS, fetch_full_kline, open_slider_page
from verify_gate import (
    VERIFY_HTML,
    VERIFY_URL,
    failed_good_id,
    mark_abandoned,
    mark_done,
    push_input,
    shot,
    status,
    token_ok,
)

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
log = logging.getLogger("csqaq-kline")
log.warning("滑块验证页 %s", VERIFY_URL)

app = FastAPI(title="csqaq-kline")
_lock = threading.Lock()

DAY_MS = 24 * 3600 * 1000
# 差量窗口：日K近3天，周K近3周，1/4小时K近2天
DELTA_WINDOW_MS: dict[str, int] = {
    "1day": 3 * DAY_MS,
    "1week": 21 * DAY_MS,
    "1hour": 2 * DAY_MS,
    "4hour": 2 * DAY_MS,
}
# 每次调用最多重抓次数（浏览器闪断/拦截超时可恢复）
MAX_ATTEMPTS = 3
# 全量翻页间隔：每翻一页前随机等待，减轻对方接口压力
SLIDE_WAIT_MIN_MS = 700
SLIDE_WAIT_MAX_MS = 1100


def _ok(data):
    return {"code": 200, "message": "success", "data": data}


def _err(msg: str):
    return {"code": 500, "message": msg, "data": None}


def _verify_pending_body():
    """校验还没完成。message 和 data.verifyUrl 都带验证链接。"""
    message = "获取失败，滑块验证未完成，请打开验证页：" + VERIFY_URL
    return {"code": 500, "message": message, "data": {"verifyUrl": VERIFY_URL}}


def _fail_body(message: str):
    if "滑块" in message:
        text = message if VERIFY_URL in message else message + "：" + VERIFY_URL
        return {"code": 500, "message": text, "data": {"verifyUrl": VERIFY_URL}}
    return _err(message)


def _elapsed_ms(started: float) -> int:
    return int((time.perf_counter() - started) * 1000)


def _fetch_with_retry(*, good_id: int, plat: int, periods: str, max_time,
                        since_ms, max_pages: int, slide_min_ms: int = 0, slide_max_ms: int = 0):
    """带重试抓取：每次用全新浏览器，3次都失败才抛异常。成功返回 (data, meta)。"""
    last_err: Exception | None = None
    for attempt in range(1, MAX_ATTEMPTS + 1):
        attempt_started = time.perf_counter()
        try:
            data, meta = fetch_full_kline(
                good_id=good_id, plat=plat, periods=periods, max_time=max_time,
                since_ms=since_ms, max_pages=max_pages,
                slide_min_ms=slide_min_ms, slide_max_ms=slide_max_ms,
            )
            attempt_ms = _elapsed_ms(attempt_started)
            if data:
                meta = dict(meta)
                meta["attempts"] = attempt
                timing = dict(meta.get("timing") or {})
                timing["attemptMs"] = attempt_ms
                meta["timing"] = timing
                log.info(
                    "ok goodId=%s periods=%s pages=%s returned=%s points=%s oldest=%s newest=%s reachedSince=%s attempts=%s elapsedMs=%s",
                    good_id, periods, meta.get("pages"), meta.get("returned"), len(data), meta.get("oldest"),
                    meta.get("newest"), meta.get("reachedSince"), attempt, attempt_ms,
                )
                return data, meta
            last_err = RuntimeError("抓到0条数据")
            log.warning(
                "empty goodId=%s periods=%s attempt=%s/%s elapsedMs=%s returned=0",
                good_id, periods, attempt, MAX_ATTEMPTS, attempt_ms,
            )
        except Exception as e:  # noqa: BLE001
            last_err = e
            log.warning(
                "fail goodId=%s periods=%s attempt=%s/%s elapsedMs=%s err=%s",
                good_id, periods, attempt, MAX_ATTEMPTS, _elapsed_ms(attempt_started), str(e)[:300],
            )
            if "滑块验证" in str(e):
                break
        if attempt < MAX_ATTEMPTS:
            log.info("retry sleep goodId=%s periods=%s attempt=%s sleepMs=3000", good_id, periods, attempt)
            time.sleep(3)
    raise last_err if last_err else RuntimeError("未知抓取失败")


def _serve(*, mode: str, good_id: int, plat: int, periods: str, max_time, since_ms, max_pages: int,
           extra: dict | None = None, slide_min_ms: int = 0, slide_max_ms: int = 0):
    """记一次接口的排队时间和总耗时。业务失败仍返回 code=500 的 JSON。
    滑块未完成时，后来的获取请求立刻失败并返回验证链接，不再排队抓取。"""
    started = time.perf_counter()
    log.info(
        "api begin mode=%s goodId=%s plat=%s periods=%s since=%s maxTime=%s maxPages=%s",
        mode, good_id, plat, periods, since_ms, max_time, max_pages,
    )
    if status().get("active"):
        log.warning(
            "api reject verify-pending mode=%s goodId=%s periods=%s verifyUrl=%s",
            mode, good_id, periods, VERIFY_URL,
        )
        return JSONResponse(status_code=200, content=_verify_pending_body())
    box: dict = {}

    def run():
        lock_started = time.perf_counter()
        with _lock:
            if box.get("drop"):
                box["done"] = True
                return
            box["lockMs"] = _elapsed_ms(lock_started)
            box["holding"] = True
            if box["lockMs"] >= 20:
                log.info(
                    "api lock mode=%s goodId=%s periods=%s lockWaitMs=%s",
                    mode, good_id, periods, box["lockMs"],
                )
            try:
                box["value"] = _fetch_with_retry(
                    good_id=good_id, plat=plat, periods=periods, max_time=max_time,
                    since_ms=since_ms, max_pages=max_pages,
                    slide_min_ms=slide_min_ms, slide_max_ms=slide_max_ms,
                )
            except Exception as e:  # noqa: BLE001
                box["err"] = e
            finally:
                box["holding"] = False
                box["done"] = True

    threading.Thread(target=run, name="csqaq-kline-fetch", daemon=True).start()
    while not box.get("done"):
        if status().get("active"):
            total_ms = _elapsed_ms(started)
            if box.get("holding"):
                mark_abandoned()
                log.warning(
                    "api verify return mode=%s goodId=%s periods=%s elapsedMs=%s verifyUrl=%s",
                    mode, good_id, periods, total_ms, VERIFY_URL,
                )
            else:
                box["drop"] = True
                log.warning(
                    "api reject queued-verify mode=%s goodId=%s periods=%s elapsedMs=%s verifyUrl=%s",
                    mode, good_id, periods, total_ms, VERIFY_URL,
                )
            return JSONResponse(status_code=200, content=_verify_pending_body())
        time.sleep(0.05)
    lock_ms = int(box.get("lockMs") or 0)
    if "err" in box:
        total_ms = _elapsed_ms(started)
        err = box["err"]
        log.error(
            "api fail mode=%s goodId=%s periods=%s elapsedMs=%s lockWaitMs=%s err=%s",
            mode, good_id, periods, total_ms, lock_ms, str(err)[:500],
        )
        return JSONResponse(status_code=200, content=_fail_body(str(err)))
    data, meta = box["value"]
    total_ms = _elapsed_ms(started)
    meta = dict(meta)
    timing = dict(meta.get("timing") or {})
    timing["apiMs"] = total_ms
    timing["lockWaitMs"] = lock_ms
    meta["timing"] = timing
    if extra:
        meta.update(extra)
    log.info(
        "api done mode=%s goodId=%s periods=%s elapsedMs=%s lockWaitMs=%s pages=%s returned=%s points=%s attempts=%s reachedSince=%s",
        mode, good_id, periods, total_ms, lock_ms, meta.get("pages"), meta.get("returned"), len(data),
        meta.get("attempts"), meta.get("reachedSince"),
    )
    return JSONResponse(status_code=200, content=_ok({"points": data, "meta": meta}))


@app.get("/api/csqaq/kline")
def kline(
    goodId: int = Query(..., description="饰品ID"),
    plat: int = Query(2),
    periods: str = Query("1day"),
    maxTime: int | None = Query(None),
    since: int | None = Query(CUTOFF_2023_08_01_MS, description="起始时间戳ms，默认2023-08-01"),
    maxPages: int = Query(74, ge=1, le=100),
    full: bool = Query(True, description="true滑动到since，false只取最新一页"),
):
    if goodId <= 0:
        log.warning("api reject mode=full goodId=%s reason=goodId 必须大于 0", goodId)
        return JSONResponse(status_code=200, content=_err("goodId 必须大于 0"))
    return _serve(
        mode="full" if full else "latest",
        good_id=goodId, plat=plat, periods=periods, max_time=maxTime,
        since_ms=since if full else None, max_pages=1 if not full else maxPages,
        slide_min_ms=SLIDE_WAIT_MIN_MS if full else 0,
        slide_max_ms=SLIDE_WAIT_MAX_MS if full else 0,
    )


@app.get("/api/csqaq/kline/delta")
def kline_delta(
    goodId: int = Query(..., description="饰品ID"),
    plat: int = Query(2),
    periods: str = Query("1day", description="1day近3天，1week近3周，1hour/4hour近2天"),
):
    """差量同步：只取最新一页并按周期窗口过滤。"""
    if goodId <= 0:
        log.warning("api reject mode=delta goodId=%s reason=goodId 必须大于 0", goodId)
        return JSONResponse(status_code=200, content=_err("goodId 必须大于 0"))
    window = DELTA_WINDOW_MS.get(periods, 3 * DAY_MS)
    since_ms = int(time.time() * 1000) - window
    return _serve(
        mode="delta",
        good_id=goodId, plat=plat, periods=periods, max_time=None,
        since_ms=since_ms, max_pages=1, extra={"deltaSince": since_ms, "deltaWindowMs": window},
    )


def _verify_denied(request: Request, token: str):
    if not token_ok(token):
        host = request.client.host if request.client else ""
        log.warning("verify reject host=%s", host)
        return JSONResponse(status_code=403, content=_err("验证口令不正确"))
    return None


@app.get("/health")
def health():
    return _ok("ok")


@app.get("/verify", response_class=HTMLResponse)
def verify_page(request: Request, token: str = Query("")):
    """滑块页。带正确口令即可从自己的浏览器打开，画面仍是服务器上的浏览器。"""
    denied = _verify_denied(request, token)
    if denied:
        return denied
    return HTMLResponse(VERIFY_HTML, headers={"Cache-Control": "no-store"})


@app.get("/verify/status")
def verify_status(request: Request, token: str = Query("")):
    denied = _verify_denied(request, token)
    if denied:
        return denied
    return status()


@app.get("/verify/frame")
def verify_frame(request: Request, token: str = Query("")):
    denied = _verify_denied(request, token)
    if denied:
        return denied
    data = shot()
    if not data:
        return JSONResponse(status_code=404, content={"active": status()["active"]})
    return Response(content=data, media_type="image/jpeg", headers={"Cache-Control": "no-store"})


@app.post("/verify/input")
def verify_input(request: Request, payload: dict = Body(...), token: str = Query("")):
    denied = _verify_denied(request, token)
    if denied:
        return denied
    if status()["active"]:
        push_input(payload)
    return {"ok": True}


@app.post("/verify/done")
def verify_done(request: Request, token: str = Query("")):
    denied = _verify_denied(request, token)
    if denied:
        return denied
    mark_done()
    return {"ok": True}


@app.post("/verify/open")
def verify_open(request: Request, token: str = Query("")):
    """只打开最近一次获取失败的饰品页。没有失败记录时不打开其它页面。"""
    denied = _verify_denied(request, token)
    if denied:
        return denied
    good_id = failed_good_id()
    if good_id <= 0:
        return JSONResponse(status_code=200, content=_err("还没有获取失败的饰品，不会打开其它页面"))
    with _lock:
        current = status()
        if current["active"]:
            return {"ok": True, "goodId": good_id, "message": f"饰品 {good_id} 的验证页已经打开"}
        message = open_slider_page(good_id)
    return {"ok": True, "goodId": good_id, "message": message}
