from playwright.sync_api import sync_playwright

with sync_playwright() as p:
    b = p.chromium.launch()
    page = b.new_page()
    page.goto("http://localhost:3001/login", wait_until="networkidle")
    page.wait_for_timeout(1500)
    print("inputs:", page.eval_on_selector_all("input", "els => els.map(e => ({name: e.name, type: e.type, ac: e.getAttribute('autocomplete'), ph: e.placeholder}))"))
    print("buttons:", page.eval_on_selector_all("button", "els => els.map(e => e.className)"))
    b.close()
