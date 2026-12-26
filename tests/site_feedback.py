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
            if route.request.post_data_json["content"] == "retry":
                route.fulfill(status=429, headers={"Access-Control-Allow-Origin": "*"})
            else:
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
        field.fill("\u200b\u200d\ufeff\u0085")
        expect(send).to_be_disabled()
        field.fill("🚀" * 2000)
        expect(send).to_be_enabled()
        expect(page.locator(".message-state small")).to_have_text("2000 / 2000")
        field.fill("🚀" * 2001)
        expect(field).to_have_value("🚀" * 2001)
        expect(send).to_be_disabled()
        field.evaluate("el => {el.value='abc\\0';el.dispatchEvent(new Event('input'))}")
        expect(send).to_be_disabled()
        field.fill("a" * 2001)
        expect(send).to_be_disabled()
        field.fill("https://example.org " * 4)
        expect(send).to_be_disabled()
        expect(page.locator("#message [role=status]")).not_to_be_empty()
        field.fill("https://example.org " * 3)
        expect(send).to_be_enabled()
        field.fill("https://www.example.org/a HTTPS://WWW.example.org/b www.example.org")
        expect(send).to_be_enabled()
        field.fill("https://www.example.org " * 4)
        expect(send).to_be_disabled()
        field.fill("https://example.org " * 3)
        grip = page.locator("#message .size-grip")
        grip.press("ArrowUp")
        assert field.evaluate("e => !!e.style.height")
        grip.press("Enter")
        assert field.evaluate("e => !e.style.height")
        clear.click()
        expect(field).to_have_value("")
        expect(clear).to_be_disabled()
        expect(clear).to_be_in_viewport()
        # The decorative viewport canvas extends beyond the dialog by design.
        # Check the interactive form and the actual scrolling fields.
        assert page.locator("#message").evaluate("""d =>
            getComputedStyle(d).overflowX === 'clip' &&
            [...d.querySelectorAll('form, .message-fields, .actions, .el-scrollbar__wrap')]
              .every(e => e.scrollWidth <= e.clientWidth && e.offsetWidth <= d.clientWidth)
        """)

        page.set_viewport_size({"width": 320, "height": 375})
        status = page.locator("#message [role=status]")
        # A long failure message must remain visible without closing the dialog.
        field.fill("retry")
        with page.expect_request("**/api/feedback"):
            send.click()
        expect(status).to_have_text(page.locator("#message form").get_attribute("data-limit"))
        expect(status).to_be_in_viewport(ratio=0.99)
        expect(field).to_have_value("retry")

        unknown = "unknown" if page.locator("#message form").get_attribute("data-unknown") else "error"
        for code, key in [(429, "limit"), (409, "duplicate"), (500, unknown),
                          (200, "error"), (0, unknown), (200, "sent"), (201, "sent")]:
            # Distinct drafts exercise each response even if an earlier one was a duplicate.
            draft = f" test {code} {key} "
            field.fill(draft)
            with page.expect_request("**/api/feedback"):
                send.click()
            expect(clear).to_be_disabled()
            expect(status).to_be_in_viewport(ratio=0.99)
            page.keyboard.press("Escape")
            expect(receipt).to_be_visible()
            launch.click()
            expect(send).to_be_disabled()
            page.locator("[data-close]").click()
            assert len(requests) == 1
            route = requests.pop()
            assert route.request.post_data_json["content"] == draft.strip()
            if code:
                route.fulfill(status=code, json={"ok": key == "sent"},
                              headers={"Access-Control-Allow-Origin": "*"})
            else:
                route.abort("timedout")
            expected = page.locator("#message form").get_attribute("data-" + key)
            expect(receipt).to_have_text(expected)
            launch.click()
            expect(receipt).to_be_empty()
            expect(status).to_have_text(expected)
            expect(status).to_be_in_viewport(ratio=0.99)
            expect(field).to_have_value("" if key == "sent" else draft)

        page.keyboard.press("Escape")
        expect(receipt).to_be_empty()
        print(locale or "zh", "validation and receipts OK")
        page.set_viewport_size({"width": 320, "height": 720})
    browser.close()
