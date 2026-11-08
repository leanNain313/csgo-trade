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
    page.wait_for_timeout(5000)
    out = page.evaluate("""() => {
      const btns = Array.from(document.querySelectorAll('button')).map(e => (e.innerText||'').trim()).filter(Boolean);
      const html = document.documentElement.innerHTML;
      const hasHour = html.includes('小时');
      const idx = html.indexOf('K线图');
      return {btns: Array.from(new Set(btns)).slice(0, 60), hasHour,
              nearK: idx >= 0 ? html.slice(Math.max(0,idx-200), idx+1500) : 'NO-KLINE-TEXT'};
    }""")
    print("BTNS:", out["btns"], flush=True)
    print("HASHOUR:", out["hasHour"], flush=True)
    print("NEARK:", out["nearK"][:1500], flush=True)
    browser.close()
print("TEXT2-DONE", flush=True)
