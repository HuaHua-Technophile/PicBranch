"""uv run --with playwright python tests/site_feedback.py <site/build.py output> (Chrome)."""
from pathlib import Path
import sys
from playwright.sync_api import sync_playwright, expect

root = Path(sys.argv[1])
with sync_playwright() as engine:
    browser = engine.chromium.launch(channel="chrome")
    page = browser.new_page(viewport={"width": 320, "height": 720})
    requests = []

    def handle(route):
        url = route.request.url
        if url == "https://pc.hua31.com/api/feedback":
            requests.append(route)
        elif url.startswith("https://local.test/"):
            path = root / url.split("?", 1)[0].removeprefix("https://local.test/")
            route.fulfill(path=path) if path.is_file() else route.abort()
        else:
            route.abort()

    page.route("**/*", handle)
    launch = page.locator("[data-message]").first
    field = page.locator("#message textarea")
    send = page.locator("#message [type=submit]")
    clear = page.locator("[data-clear]")
    receipt = page.locator("#message-result")
    for locale in ("", "en/", "es/", "fr/", "pt/", "ru/", "ja/"):
        page.goto("https://local.test/" + locale + "index.html")
        launch.click()
        field.fill("\u3000\xa0")
        expect(send).to_be_disabled()
        grip = page.locator("#message .size-grip")
        grip.press("ArrowUp")
        assert field.evaluate("e => !!e.style.height")
        grip.press("Enter")
        assert field.evaluate("e => !e.style.height")
        clear.click()
        expect(field).to_have_value("")
        expect(clear).to_be_disabled()
        expect(clear).to_be_in_viewport()
        assert page.locator("#message").evaluate("d => d.scrollWidth <= d.clientWidth")

    for code, key in [(429, "limit"), (409, "duplicate"), (500, "error"),
                      (200, "error"), (0, "error"), (201, "sent")]:
        field.fill(" test ")
        with page.expect_request("**/api/feedback"):
            send.click()
        expect(clear).to_be_disabled()
        page.keyboard.press("Escape")
        expect(receipt).to_be_visible()
        launch.click()
        expect(send).to_be_disabled()
        page.locator("[data-close]").click()
        assert len(requests) == 1
        route = requests.pop()
        assert route.request.post_data_json["content"] == "test"
        if code:
            route.fulfill(status=code, json={"ok": code == 201},
                          headers={"Access-Control-Allow-Origin": "*"})
        else:
            route.abort("timedout")
        expected = page.locator("#message form").get_attribute("data-" + key)
        expect(receipt).to_have_text(expected)
        launch.click()
        expect(receipt).to_be_empty()
        expect(field).to_have_value("" if code == 201 else " test ")

    page.keyboard.press("Escape")
    expect(receipt).to_be_empty()
    browser.close()
