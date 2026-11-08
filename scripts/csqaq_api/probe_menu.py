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
    page.wait_for_timeout(4000)
    loc = page.get_by_text("近1个月", exact=False)
    print("NEAR1M-COUNT:", loc.count(), flush=True)
    if loc.count():
        loc.first.click(timeout=5000)
        page.wait_for_timeout(1500)
    out = page.evaluate("""() => {
      const btns = Array.from(document.querySelectorAll('button')).map(e => (e.innerText||'').trim()).filter(Boolean);
      const lis = Array.from(document.querySelectorAll('li')).map(e => (e.innerText||'').trim()).filter(t => t && t.length <= 12);
      return {btns: Array.from(new Set(btns)).slice(0, 80),
              lis: Array.from(new Set(lis)).slice(0, 80)};
    }""")
    print("BTNS:", out["btns"], flush=True)
    print("LIS:", out["lis"], flush=True)
    browser.close()
print("MENU-DONE", flush=True)
