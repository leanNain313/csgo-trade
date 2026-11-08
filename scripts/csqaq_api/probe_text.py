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
    texts = page.evaluate("""() => {
      const els = Array.from(document.querySelectorAll('button, span, div'));
      const out = [];
      for (const el of els) {
        const t = (el.innerText || '').trim();
        if (t && t.length <= 8 && /[天时分周月年K线小时分钟]/.test(t)) out.push(t);
      }
      return Array.from(new Set(out));
    }""")
    print("LABELS:", texts, flush=True)
    browser.close()
print("TEXT-DONE", flush=True)
