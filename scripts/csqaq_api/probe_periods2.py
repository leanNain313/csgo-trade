import sys
sys.path.insert(0, "/my_project/python/csqaq_api")
sys.path.insert(0, "/my_project/python")
import time
from playwright.sync_api import sync_playwright, TimeoutError as PwTimeout
from fetch_csqaq_playwright import (
    CSQAQ_ORIGIN, DEFAULT_TIMEOUT_MS, chart_all_response_matcher,
    new_browser_context, trigger_chart_all_ui,
)

CANDS = sys.argv[1:] or ["1hour"]
for per in CANDS:
    with sync_playwright() as p:
        browser = p.chromium.launch(headless=True,
                                    args=["--disable-dev-shm-usage", "--no-sandbox"])
        try:
            ctx = new_browser_context(browser, storage_state=None, jwt=None)
            page = ctx.new_page()
            match = chart_all_response_matcher(58, per)
            try:
                with page.expect_response(match, timeout=30000) as ri:
                    page.goto(f"{CSQAQ_ORIGIN}/goods/58", wait_until="domcontentloaded",
                              timeout=DEFAULT_TIMEOUT_MS)
                    page.wait_for_timeout(2500)
                    trigger_chart_all_ui(page, per)
                r = ri.value
                print(f"PERIODS={per} HTTP={r.status}", flush=True)
                body = r.json()
                data = body.get("data") or []
                print(f"  code={body.get('code')} n={len(data)} first={str(data[0])[:120]}", flush=True)
            except PwTimeout:
                print(f"PERIODS={per} TIMEOUT", flush=True)
                try:
                    page.screenshot(path=f"/tmp/shot_{per}.png")
                    print(f"  shot saved /tmp/shot_{per}.png title={page.title()!r}", flush=True)
                except Exception as e:
                    print(f"  shot-err={e}", flush=True)
            except Exception as e:
                print(f"PERIODS={per} ERR={type(e).__name__}:{str(e)[:200]}", flush=True)
            finally:
                try:
                    page.close()
                except Exception:
                    pass
        finally:
            browser.close()
    time.sleep(5)
print("PROBE-DONE", flush=True)
