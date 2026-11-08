import sys
sys.path.insert(0, "/my_project/python/csqaq_api")
sys.path.insert(0, "/my_project/python")
from playwright.sync_api import sync_playwright, TimeoutError as PwTimeout
from fetch_csqaq_playwright import (
    CSQAQ_ORIGIN, DEFAULT_TIMEOUT_MS, chart_all_response_matcher,
    new_browser_context, trigger_chart_all_ui,
)

CANDS = sys.argv[1:] or ["1hour", "4hour", "1day", "1week"]
with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    try:
        ctx = new_browser_context(browser, storage_state=None, jwt=None)
        for per in CANDS:
            page = ctx.new_page()
            match = chart_all_response_matcher(58, per)
            try:
                with page.expect_response(match, timeout=25000) as ri:
                    page.goto(f"{CSQAQ_ORIGIN}/goods/58", wait_until="domcontentloaded",
                              timeout=DEFAULT_TIMEOUT_MS)
                    page.wait_for_timeout(2000)
                    trigger_chart_all_ui(page, per)
                r = ri.value
                print(f"PERIODS={per} HTTP={r.status} url={r.url}", flush=True)
                try:
                    body = r.json()
                    print(f"  code={body.get('code')} n={(body.get('data') or [])[:0] or len(body.get('data') or [])}", flush=True)
                except Exception as e:
                    print(f"  json-err={e}", flush=True)
            except PwTimeout:
                print(f"PERIODS={per} TIMEOUT-no-chartAll-fired", flush=True)
            except Exception as e:
                print(f"PERIODS={per} ERR={e}", flush=True)
            finally:
                page.close()
    finally:
        browser.close()
