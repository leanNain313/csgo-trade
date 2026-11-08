import sys
sys.path.insert(0, "/my_project/python/csqaq_api")
sys.path.insert(0, "/my_project/python")
from playwright.sync_api import sync_playwright
from fetch_csqaq_playwright import CSQAQ_ORIGIN, DEFAULT_TIMEOUT_MS, new_browser_context

seen = []
with sync_playwright() as p:
    browser = p.chromium.launch(headless=True, args=["--disable-dev-shm-usage", "--no-sandbox"])
    ctx = new_browser_context(browser, storage_state=None, jwt=None)
    page = ctx.new_page()

    def _on(resp):
        try:
            if "chartAll" in resp.url:
                seen.append((resp.status, (resp.request.post_data or "")[:200]))
        except Exception:
            pass

    page.on("response", _on)
    page.goto(f"{CSQAQ_ORIGIN}/goods/58", wait_until="domcontentloaded", timeout=DEFAULT_TIMEOUT_MS)
    page.wait_for_timeout(2500)
    page.get_by_text("K线图", exact=True).scroll_into_view_if_needed(timeout=30000)
    page.wait_for_timeout(6000)
    print("SEEN-after-scroll:", seen, flush=True)
    for label in ["1小时", "4小时", "周K", "日K", "K线图"]:
        print(f"LABEL {label} count={page.get_by_text(label, exact=False).count()}", flush=True)
    loc = page.get_by_text("1小时", exact=False)
    if loc.count():
        loc.first.click(timeout=5000)
        print("CLICKED 1小时", flush=True)
        page.wait_for_timeout(8000)
    print("SEEN-final:", seen, flush=True)
    browser.close()
print("DBG2-DONE", flush=True)
