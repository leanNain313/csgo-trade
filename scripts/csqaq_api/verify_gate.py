"""把服务器上的 Playwright 页面镜像到本机，供人工完成滑块。不自动识别、不代滑。"""
from __future__ import annotations

import logging
import os
import queue
import secrets
import threading
import time
from pathlib import Path
from typing import Any

log = logging.getLogger("csqaq-kline")

_DIR = Path(__file__).resolve().parent
STATE_PATH = _DIR / "browser_state.json"
_TOKEN_PATH = _DIR / "verify_token.txt"


def _load_token() -> str:
    """口令优先读环境变量，其次读文件，避免重启后浏览器里的地址失效。"""
    env = os.environ.get("CSQAQ_VERIFY_TOKEN", "").strip()
    if env:
        return env
    if _TOKEN_PATH.is_file():
        saved = _TOKEN_PATH.read_text(encoding="utf-8").strip()
        if saved:
            return saved
    token = secrets.token_urlsafe(18)
    _TOKEN_PATH.write_text(token, encoding="utf-8")
    return token


VERIFY_TOKEN = _load_token()
VERIFY_URL = "http://122.51.49.208:8091/verify?token=" + VERIFY_TOKEN

_lock = threading.Lock()
_events: queue.Queue[dict[str, Any]] = queue.Queue()
_done = threading.Event()
_active = False
_url = ""
_message = "还没有获取失败的饰品。抓取被滑块拦住后，这里只会打开那一页。"
_good_id = 0
_shot = b""
_last_input_at = 0.0
_abandoned = False
_button_down = False
_pointer = {"type": "", "x": 0.0, "y": 0.0, "applied": 0, "error": ""}


def token_ok(token: str) -> bool:
    if not token or len(token) != len(VERIFY_TOKEN):
        return False
    return secrets.compare_digest(token, VERIFY_TOKEN)


def status() -> dict[str, Any]:
    with _lock:
        return {
            "active": _active,
            "url": _url,
            "message": _message,
            "hasFrame": bool(_shot),
            "queued": _events.qsize(),
            "goodId": _good_id,
            "pointer": dict(_pointer),
        }


def note_failed(good_id: int, url: str = "") -> None:
    """记下这次获取失败的饰品。验证页只打开这一页。"""
    global _good_id, _url, _message
    if good_id <= 0:
        return
    with _lock:
        _good_id = int(good_id)
        if url:
            _url = url
        if not _active:
            _message = f"饰品 {_good_id} 获取失败。点「打开饰品 {_good_id}」只会打开这一页。"


def failed_good_id() -> int:
    with _lock:
        return _good_id


def shot() -> bytes:
    with _lock:
        return _shot


def _set_shot(data: bytes) -> None:
    global _shot
    with _lock:
        _shot = data


def push_input(event: dict[str, Any]) -> None:
    event = dict(event)
    event["ts"] = time.time()
    global _last_input_at
    _last_input_at = event["ts"]
    _events.put(event)


def mark_done() -> None:
    _done.set()


def mark_abandoned() -> None:
    """接口已把验证链接返回给调用方，滑完后不要再自动翻页抓取。"""
    global _abandoned
    with _lock:
        _abandoned = True


def abandoned() -> bool:
    with _lock:
        return _abandoned


def _remember(kind: str, x: float, y: float, error: str = "") -> None:
    with _lock:
        applied = int(_pointer.get("applied") or 0)
        if not error:
            applied += 1
        _pointer["type"] = kind
        _pointer["x"] = round(x, 1)
        _pointer["y"] = round(y, 1)
        _pointer["applied"] = applied
        _pointer["error"] = error


def _begin(url: str, message: str | None = None, good_id: int = 0) -> None:
    global _active, _url, _message, _shot, _abandoned, _button_down, _good_id
    with _lock:
        _active = True
        _url = url
        if good_id > 0:
            _good_id = int(good_id)
        _abandoned = False
        _button_down = False
        _pointer.update(type="", x=0.0, y=0.0, applied=0, error="")
        prefix = f"当前是饰品 {_good_id}。" if _good_id > 0 else ""
        _message = prefix + (message or "红点是你的指针。按住底部「拖动左侧滑块」往右拖，不要拖中间的圆图。红点跟着动就说明服务器收到了。完成后点「我已滑完」。")
        _shot = b""
    _done.clear()
    while True:
        try:
            _events.get_nowait()
        except queue.Empty:
            break
    log.warning("滑块验证已挂起，在浏览器打开 %s", VERIFY_URL)


def _finish(message: str) -> None:
    global _active, _message
    with _lock:
        _active = False
        _message = message


_CURSOR_JS = """
(pos) => {
  const x = Number(pos.x) || 0;
  const y = Number(pos.y) || 0;
  let dot = document.getElementById("__vr_cursor");
  if (!dot) {
    dot = document.createElement("div");
    dot.id = "__vr_cursor";
    dot.style.cssText = "position:fixed;left:0;top:0;width:22px;height:22px;margin:-11px 0 0 -11px;border-radius:50%;border:3px solid #fff;z-index:2147483647;pointer-events:none;box-sizing:border-box;";
    (document.body || document.documentElement).appendChild(dot);
  }
  dot.style.transform = "translate(" + x + "px," + y + "px)";
  dot.style.background = pos.down ? "rgba(255,42,42,.92)" : "rgba(255,180,0,.85)";
}
"""


def _apply(page: Any, event: dict[str, Any]) -> None:
    global _button_down
    kind = str(event.get("type") or "")
    x = min(1280, max(0, float(event.get("x") or 0)))
    y = min(800, max(0, float(event.get("y") or 0)))
    if kind == "move":
        page.mouse.move(x, y)
    elif kind == "down":
        _button_down = True
        page.mouse.move(x, y)
        page.mouse.down()
    elif kind == "up":
        page.mouse.move(x, y)
        page.mouse.up()
        _button_down = False
    elif kind == "wheel":
        page.mouse.wheel(float(event.get("dx") or 0), float(event.get("dy") or 0))
    else:
        return
    try:
        page.evaluate(_CURSOR_JS, {"x": x, "y": y, "down": _button_down})
    except Exception:  # noqa: BLE001
        pass
    _remember(kind, x, y)


def _drain(page: Any, budget: int = 8) -> int:
    """每轮只处理一小批，连续移动合并成最新点，避免回放堵死截图。"""
    pending: list[dict[str, Any]] = []
    while len(pending) < budget:
        try:
            pending.append(_events.get_nowait())
        except queue.Empty:
            break
    if not pending:
        return 0
    compact: list[dict[str, Any]] = []
    for event in pending:
        if compact and str(compact[-1].get("type") or "") == "move" and str(event.get("type") or "") == "move":
            compact[-1] = event
        else:
            compact.append(event)
    applied = 0
    for event in compact:
        try:
            _apply(page, event)
            applied += 1
        except Exception as e:  # noqa: BLE001
            _remember(str(event.get("type") or ""), float(event.get("x") or 0), float(event.get("y") or 0), str(e)[:180])
            log.warning("verify input err=%s", str(e)[:200])
    return applied


def hold_slider(page: Any, context: Any, url: str, timeout_s: int = 900, message: str | None = None, good_id: int = 0) -> bool:
    """停在当前页面，直到本机点「我已滑完」或超时。确认后保存浏览器状态。"""
    if good_id > 0:
        note_failed(good_id, url)
    _begin(url, message, good_id)
    deadline = time.time() + timeout_s
    saved = False
    try:
        next_shot = 0.0
        while time.time() < deadline:
            applied = _drain(page)
            now = time.time()
            if applied or now >= next_shot:
                try:
                    _set_shot(page.screenshot(type="jpeg", quality=55))
                    next_shot = time.time() + (0.12 if applied else 0.25)
                except Exception as e:  # noqa: BLE001
                    log.warning("verify shot err=%s", str(e)[:200])
                    break
            if _done.wait(0.02):
                _drain(page)
                context.storage_state(path=str(STATE_PATH))
                saved = True
                log.info("滑块验证已确认，浏览器状态已保存 path=%s", STATE_PATH)
                break
        if not saved:
            log.warning("滑块验证等待结束 saved=0")
        return saved
    finally:
        item = f"饰品 {failed_good_id()} " if failed_good_id() > 0 else ""
        if saved:
            _finish(item + "验证页已关闭。若已滑完，下一次抓取会带上保存的浏览器状态。")
        else:
            _finish(item + "验证等待已结束，尚未确认滑完。再次打开仍是这个饰品。")


VERIFY_HTML = """<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width, initial-scale=1"/>
<title>滑块验证</title>
<style>
body { margin: 0; font-family: sans-serif; background: #111; color: #eee; }
header { display: flex; gap: 12px; align-items: center; padding: 12px 16px; background: #1c1c1c; }
button { background: #1677ff; color: #fff; border: 0; border-radius: 4px; padding: 8px 14px; cursor: pointer; }
button.ghost { background: #333; }
#msg { color: #bbb; font-size: 13px; line-height: 1.5; }
#live { color: #ffb020; font-size: 13px; line-height: 1.5; min-width: 280px; }
#stage { padding: 12px 16px 24px; }
#board { position: relative; display: inline-block; }
#shot { display: block; background: #000; touch-action: none; user-select: none; cursor: crosshair; }
#hud { position: absolute; left: 0; top: 0; width: 100%; height: 100%; pointer-events: none; }
</style>
</head>
<body>
<header>
  <button id="open" type="button" disabled>等待失败饰品</button>
  <button id="done" class="ghost" type="button">我已滑完</button>
  <div id="live">按住后这里会立刻显示坐标</div>
  <div id="msg"></div>
</header>
<div id="stage"><div id="board"><canvas id="shot" width="1280" height="800"></canvas><canvas id="hud" width="1280" height="800"></canvas></div></div>
<script>
const token = new URLSearchParams(location.search).get("token") || "";
const msg = document.getElementById("msg");
const live = document.getElementById("live");
const canvas = document.getElementById("shot");
const hud = document.getElementById("hud");
const ctx = canvas.getContext("2d");
const hudCtx = hud.getContext("2d");
const q = "token=" + encodeURIComponent(token);
let dragging = false;
let chain = Promise.resolve();
let lastLocal = "";
let lastPoint = null;
let pendingMove = null;
let moveTimer = 0;
let lastMoveSent = 0;
function point(ev) {
  const rect = canvas.getBoundingClientRect();
  const width = rect.width || 1;
  const height = rect.height || 1;
  return {
    x: (ev.clientX - rect.left) * (canvas.width / width),
    y: (ev.clientY - rect.top) * (canvas.height / height)
  };
}
function syncHud() {
  if (hud.width !== canvas.width || hud.height !== canvas.height) {
    hud.width = canvas.width;
    hud.height = canvas.height;
  }
}
function drawCursor(p, down) {
  if (!p) return;
  syncHud();
  hudCtx.clearRect(0, 0, hud.width, hud.height);
  hudCtx.beginPath();
  hudCtx.arc(p.x, p.y, down ? 16 : 11, 0, Math.PI * 2);
  hudCtx.fillStyle = down ? "rgba(255,42,42,0.9)" : "rgba(255,180,0,0.85)";
  hudCtx.fill();
  hudCtx.lineWidth = 3;
  hudCtx.strokeStyle = "#fff";
  hudCtx.stroke();
}
function send(type, extra) {
  const body = JSON.stringify(Object.assign({type: type}, extra || {}));
  chain = chain.then(() => fetch("/verify/input?" + q, {
    method: "POST",
    headers: {"Content-Type": "application/json"},
    body: body
  })).catch(() => {});
}
function flushMove() {
  if (moveTimer) {
    clearTimeout(moveTimer);
    moveTimer = 0;
  }
  if (!pendingMove) return;
  const current = pendingMove;
  pendingMove = null;
  lastMoveSent = Date.now();
  send("move", current);
}
function sendMove(p) {
  pendingMove = p;
  const wait = 40 - (Date.now() - lastMoveSent);
  if (wait <= 0) {
    flushMove();
    return;
  }
  if (!moveTimer) moveTimer = setTimeout(flushMove, wait);
}
function noteLocal(label, p) {
  lastPoint = p;
  lastLocal = label + " (" + Math.round(p.x) + "," + Math.round(p.y) + ")";
  live.textContent = lastLocal + " · 等待服务器回放";
}
function endDrag(ev) {
  if (!dragging) return;
  dragging = false;
  const p = point(ev);
  drawCursor(p, false);
  noteLocal("已松开", p);
  flushMove();
  send("up", p);
}
canvas.addEventListener("dragstart", (ev) => ev.preventDefault());
canvas.addEventListener("pointerdown", (ev) => {
  ev.preventDefault();
  dragging = true;
  canvas.setPointerCapture(ev.pointerId);
  const p = point(ev);
  drawCursor(p, true);
  noteLocal("已按住", p);
  send("down", p);
});
canvas.addEventListener("pointermove", (ev) => {
  if (!dragging) return;
  ev.preventDefault();
  const p = point(ev);
  drawCursor(p, true);
  noteLocal("拖动中", p);
  sendMove(p);
});
canvas.addEventListener("pointerup", endDrag);
canvas.addEventListener("pointercancel", endDrag);
canvas.addEventListener("wheel", (ev) => {
  ev.preventDefault();
  send("wheel", {dx: ev.deltaX, dy: ev.deltaY});
}, {passive: false});
document.getElementById("done").onclick = () => fetch("/verify/done?" + q, {method: "POST"});
const openBtn = document.getElementById("open");
openBtn.onclick = () => {
  if (!openBtn.dataset.goodId) {
    msg.textContent = "还没有获取失败的饰品，不会打开其它页面。";
    return;
  }
  msg.textContent = "正在打开饰品 " + openBtn.dataset.goodId + "，请稍等画面出现。";
  fetch("/verify/open?" + q, {method: "POST"}).then((res) => res.json()).then((data) => {
    msg.textContent = (data && (data.message || (data.detail))) || "已结束";
  }).catch(() => { msg.textContent = "打开验证页失败"; });
};
async function tickStatus() {
  try {
    const data = await (await fetch("/verify/status?" + q)).json();
    const goodId = Number(data.goodId) || 0;
    openBtn.dataset.goodId = goodId > 0 ? String(goodId) : "";
    openBtn.disabled = goodId <= 0 || !!data.active;
    openBtn.textContent = goodId > 0 ? ("打开饰品 " + goodId) : "等待失败饰品";
    if (!dragging) msg.textContent = data.message || "";
    const pointer = data.pointer || {};
    const server = pointer.type
      ? ("服务器" + pointer.type + " (" + pointer.x + "," + pointer.y + ") 已执行 " + pointer.applied + " 次" + (pointer.error ? " 失败:" + pointer.error : ""))
      : "服务器还没收到";
    live.textContent = (lastLocal ? lastLocal + " · " : "") + server + " · 排队 " + (data.queued || 0);
    if (data.active) pollFrame();
  } catch (e) {}
  setTimeout(tickStatus, dragging ? 300 : 1000);
}
let frameBusy = false;
async function pollFrame() {
  if (frameBusy) return;
  frameBusy = true;
  try {
    const res = await fetch("/verify/frame?" + q + "&t=" + Date.now());
    if (res.ok) {
      const bmp = await createImageBitmap(await res.blob());
      if (canvas.width !== bmp.width || canvas.height !== bmp.height) {
        canvas.width = bmp.width;
        canvas.height = bmp.height;
      }
      ctx.drawImage(bmp, 0, 0);
      const maxWidth = Math.min(canvas.width, document.getElementById("stage").clientWidth - 8);
      const scale = maxWidth / canvas.width;
      canvas.style.width = Math.round(canvas.width * scale) + "px";
      canvas.style.height = Math.round(canvas.height * scale) + "px";
      bmp.close();
    }
  } catch (e) {}
  frameBusy = false;
  setTimeout(pollFrame, 200);
}
tickStatus();
</script>
</body>
</html>
"""
