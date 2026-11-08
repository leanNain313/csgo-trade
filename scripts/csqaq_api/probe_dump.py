import sys
sys.path.insert(0, "/my_project/python/csqaq_api")
sys.path.insert(0, "/my_project/python")
from playwright.sync_api import sync_playwright
from fetch_csqaq_playwright import CSQAQ_ORIGIN, DEFAULT_TIMEOUT_MS, new_browser_context

with sync_playwright() as p:
    browser = p.chromium.launch(headless=True, args=["--disable-dev-shm-usage", "--no-sandbox"])
    ctx = new_browser_context(browser, storage_state=None, jwt=None)
    page = ctx.new_page()
    page.goto(f"{CSQAQ_ORIGIN}/goods/58", wait_until="domcontentloaded", timeout=DEFAULT_TIMEOUT_MS)
    page.wait_for_timeout(2500)
    page.get_by_text("K线图", exact=True).scroll_into_view_if_needed(timeout=30000)
    page.wait_for_timeout(800)
    page.get_by_text("K线图", exact=True).first.click(timeout=5000)
    page.wait_for_timeout(6000)
    out = page.evaluate("""() => {
      const btns = Array.from(document.querySelectorAll('button')).map(e => (e.innerText||'').trim()).filter(Boolean);
      return Array.from(new Set(btns));
    }""")
    print("BTNS-AFTER-LOAD:", out, flush=True)
    browser.close()
print("DUMP-DONE", flush=True)
