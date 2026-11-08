import sys
sys.path.insert(0, "/my_project/python/csqaq_api")
sys.path.insert(0, "/my_project/python")
from playwright.sync_api import sync_playwright
from fetch_csqaq_playwright import (
    CSQAQ_ORIGIN, DEFAULT_TIMEOUT_MS, chart_all_response_matcher,
    new_browser_context, trigger_chart_all_ui,
)

PERIODS = sys.argv[1] if len(sys.argv) > 1 else "1hour"
with sync_playwright() as p:
    browser = p.chromium.launch(headless=True, args=["--disable-dev-shm-usage", "--no-sandbox"])
    ctx = new_browser_context(browser, storage_state=None, jwt=None)
    page = ctx.new_page()
    match = chart_all_response_matcher(58, "1day")
    with page.expect_response(match, timeout=DEFAULT_TIMEOUT_MS) as ri:
        page.goto(f"{CSQAQ_ORIGIN}/goods/58", wait_until="domcontentloaded",
                  timeout=DEFAULT_TIMEOUT_MS)
        page.wait_for_timeout(2500)
        trigger_chart_all_ui(page, "1day")
    first = ri.value
    req = first.request
    headers = {k: v for k, v in dict(req.headers).items()
               if k.lower() not in ("content-length", "host", "connection")}
    try:
        payload = dict(req.post_data_json or {})
    except Exception:
        payload = {}
    print("ORIG-PAYLOAD-KEYS:", sorted(payload.keys()), flush=True)
    payload["periods"] = PERIODS
    out = page.evaluate("""async ({url, headers, payload}) => {
      const r = await fetch(url, {method: "POST", headers, body: JSON.stringify(payload)});
      return {status: r.status, text: (await r.text()).slice(0, 600)};
    }""", {"url": req.url, "headers": headers, "payload": payload})
    print(f"REPLAY periods={PERIODS} HTTP={out['status']}", flush=True)
    print("BODY:", out["text"][:600], flush=True)
    browser.close()
print("REPLAY-DONE", flush=True)
