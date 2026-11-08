import sys
sys.path.insert(0, "/my_project/python/csqaq_api")
sys.path.insert(0, "/my_project/python")
from playwright.sync_api import sync_playwright
from fetch_csqaq_playwright import CSQAQ_ORIGIN, DEFAULT_TIMEOUT_MS, new_browser_context

seen = []
labels = {}
with sync_playwright() as p:
    browser = p.chromium.launch(headless=True, args=["--disable-dev-shm-usage", "--no-sandbox"])
    ctx = new_browser_context(browser, storage_state=None, jwt=None)
    page = ctx.new_page()

    def _on(resp):
        try:
            if "chartAll" in resp.url:
                seen.append((resp.status, (resp.request.post_data or "")[:160]))
        except Exception:
            pass

    page.on("response", _on)
    page.goto(f"{CSQAQ_ORIGIN}/goods/58", wait_until="domcontentloaded", timeout=DEFAULT_TIMEOUT_MS)
    page.wait_for_timeout(2500)
    page.get_by_text("K线图", exact=True).scroll_into_view_if_needed(timeout=30000)
    page.wait_for_timeout(800)
    page.get_by_text("K线图", exact=True).first.click(timeout=5000)
    page.wait_for_timeout(4000)
    labels["t0-chart-zone"] = page.evaluate("""() => {
      const els = Array.from(document.querySelectorAll('span, button, div'))
        .map(e => (e.innerText||'').trim())
        .filter(t => t && t.length <= 6 && /[小?时K周日分】]/.test(t));
      return Array.from(new Set(els)).slice(0, 40);
    }""")
    for cand in ["1小时", "4小时", "周K", "日K"]:
        loc = page.get_by_text(cand, exact=False)
        c = loc.count()
        labels[cand] = c
        if c:
            loc.first.click(timeout=5000)
            page.wait_for_timeout(5000)
    print("LABELS:", labels, flush=True)
    print("SEEN chartAll:", seen, flush=True)
    browser.close()
print("WK-DONE", flush=True)
