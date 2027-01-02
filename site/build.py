from argparse import ArgumentParser
from collections import Counter
from hashlib import sha256
from html import escape
from html.parser import HTMLParser
import json
import os
from pathlib import Path
import re
import shutil
from string import Template
from urllib.parse import urljoin
from xml.etree import ElementTree


SITE_DIR = Path(__file__).resolve().parent
PROJECT_DIR = SITE_DIR.parent
# Each deployment must publish usable canonical, preview and sitemap URLs.
SITE_URL = os.environ.get("PICBRANCH_SITE_URL", "https://huahua-technophile.github.io/PicBranch/").rstrip("/") + "/"
REPOSITORY = "https://github.com/HuaHua-Technophile/PicBranch"
PREVIEW_URL = f"{REPOSITORY}/releases/tag/dev"
STABLE_URL = f"{REPOSITORY}/releases/latest"

LOCALES = {
    "zh": ("zh-Hans", "zh_CN", "简体中文"),
    "en": ("en", "en_US", "English"),
    "es": ("es", "es_ES", "Español"),
    "pt": ("pt", "pt_BR", "Português"),
    "fr": ("fr", "fr_FR", "Français"),
    "ja": ("ja", "ja_JP", "日本語"),
    "ru": ("ru", "ru_RU", "Русский"),
}
TRAVERSAL_SCREENS = ("folders", "explorer", "subtree")
INTERFACE_SCREENS = ("library", "reader", "settings")
SCREENS = TRAVERSAL_SCREENS + INTERFACE_SCREENS
SUPPLEMENTAL_SCREENS = ("custom-dates", "scroll-date", "favorites", "explorer-details", "deep-path", "history-groups", "text-effects", "delete-progress",
                        "appearance-choices", "interface-choices", "language", "feedback", "home-traversal", "system-list", "system-traversal",
                        "home-settings", "sort-choices", "home-selection", "home-photo-selection", "selected-actions", "selected-preview", "date-filter", "recent-privacy", "playlists", "playlist-detail", "explorer-selection", "transfer-picker", "reader-tools", "reader-exif", "reader-exif-edit", "reader-effects", "reader-settings", "editor", "editor-light", "editor-mask", "editor-copy", "tap-grid", "viewer-settings", "reader-flow", "pixel-filter", "screen-options", "immersive-strip", "recovery", "remove-import", "reader-shuffle", "shuffle-history", "empty-album", "video-shadow", "video-example")
COVER = "media/cover.jpg"
COVER_WIDTH = 1084
COVER_HEIGHT = 887
DIRECTORY_ART = "media/earth-atlas-tree.webp"


def locale_path(locale):
    return "" if locale == "zh" else f"{locale}/"


def screenshot_path(locale, screen):
    return f"media/l10n/{locale}/{screen}.webp"


def language_nav(locale):
    base = "./" if locale == "zh" else "../"
    items = []
    for other, (lang, _, name) in LOCALES.items():
        is_current = other == locale
        path = "./" if is_current else base + locale_path(other)
        current = ' aria-current="page"' if is_current else ""
        items.append(f'        <li><a href="{path}" lang="{lang}" hreflang="{lang}"{current}>{name}</a></li>')
    return "\n".join(items)


def alternate_links():
    lines = [
        f'  <link rel="alternate" hreflang="{lang}" href="{SITE_URL}{locale_path(locale)}">'
        for locale, (lang, _, _) in LOCALES.items()
    ]
    lines.append(f'  <link rel="alternate" hreflang="x-default" href="{SITE_URL}">')
    return "\n".join(lines)


def figure(image, labels):
    name, caption, alt = map(escape, labels)
    return f"""          <figure>
            <a class="phone" href="{image}">
              <img src="{image}" width="1440" height="3200" loading="lazy" decoding="async" alt="{alt}">
            </a>
            <figcaption><strong>{name}</strong><span>{caption}</span></figcaption>
          </figure>"""


def render_page(template, locale, copy, version, style_revision, directory_art, images):
    lang, open_graph_locale, _ = LOCALES[locale]
    canonical = SITE_URL + locale_path(locale)
    cover_url = SITE_URL + COVER
    readme = "README.md" if locale == "zh" else f"README.{locale}.md"
    base = "" if locale == "zh" else "../"
    labels = copy["figures"]

    extra = {
        "lang": lang,
        "base": base,
        "version": escape(version),
        "style_revision": style_revision,
        "canonical": canonical,
        "alternates": alternate_links(),
        "locale_options": language_nav(locale),
        "open_graph_locale": open_graph_locale,
        "cover_src": base + COVER,
        "cover_url": cover_url,
        "cover_width": COVER_WIDTH,
        "cover_height": COVER_HEIGHT,
        "directory_src": base + directory_art,
        "repository": REPOSITORY,
        "readme_url": f"{REPOSITORY}/blob/main/{readme}",
        "preview_url": PREVIEW_URL,
        "stable_url": STABLE_URL,
        "brand": ('<span class="title-cn">图枝</span> ' if locale == "zh" else "") + '<span lang="en">PicBranch</span>',
        "capture_info": escape(copy["capture_info"]),
        "traversal_figures": "\n".join(figure(base + images[screen], labels[screen]) for screen in TRAVERSAL_SCREENS),
        "interface_figures": "\n".join(figure(base + images[screen], labels[screen]) for screen in INTERFACE_SCREENS),
        "folder_details_src": base + images["explorer-details"],
        "nested_path_src": base + images["deep-path"],
        "history_groups_src": base + images["history-groups"],
        "text_effects_src": base + images["text-effects"],
        "delete_progress_src": base + images["delete-progress"],
        "appearance_choices_src": base + images["appearance-choices"],
        "interface_choices_src": base + images["interface-choices"],
        "feedback_log_src": base + images["feedback"],
        "language_choices_src": base + images["language"],
        "system_list_src": base + images["system-list"],
        "home_traversal_src": base + images["home-traversal"],
        "system_traversal_src": base + images["system-traversal"],
        "custom_dates_src": base + images["custom-dates"],
        "scroll_date_src": base + images["scroll-date"],
        "favorites_src": base + images["favorites"],
        "home_selection_src": base + images["home-selection"],
        "selected_actions_src": base + images["selected-actions"],
        "selected_preview_src": base + images["selected-preview"],
        "date_filter_src": base + images["date-filter"],
        "recent_privacy_src": base + images["recent-privacy"],
        "home_photo_selection_src": base + images["home-photo-selection"],
        "playlists_src": base + images["playlists"],
        "playlist_detail_src": base + images["playlist-detail"],
        "explorer_selection_src": base + images["explorer-selection"],
        "transfer_picker_src": base + images["transfer-picker"],
        "home_settings_src": base + images["home-settings"],
        "sort_choices_src": base + images["sort-choices"],
        "reader_exif_edit_src": base + images["reader-exif-edit"],
        "reader_exif_src": base + images["reader-exif"],
        "reader_tools_src": base + images["reader-tools"],
        "reader_effects_src": base + images["reader-effects"],
        "reader_settings_src": base + images["reader-settings"],
        "recovery_src": base + images["recovery"],
        "remove_import_src": base + images["remove-import"],
        "editor_light_src": base + images["editor-light"],
        "editor_mask_src": base + images["editor-mask"],
        "editor_copy_src": base + images["editor-copy"],
        "viewer_settings_src": base + images["viewer-settings"],
        "reader_flow_src": base + images["reader-flow"],
        "pixel_filter_src": base + images["pixel-filter"],
        "screen_options_src": base + images["screen-options"],
        "immersive_strip_src": base + images["immersive-strip"],
        "tap_grid_src": base + images["tap-grid"],
        "editor_src": base + images["editor"],
        "reader_shuffle_src": base + images["reader-shuffle"],
        "shuffle_history_src": base + images["shuffle-history"],
        "empty_album_src": base + images["empty-album"],
        "video_shadow_src": base + images["video-shadow"],
        "video_example_src": base + images["video-example"],
        "structured_data": json.dumps({
            "@context": "https://schema.org",
            "@type": "SoftwareApplication",
            "name": "PicBranch",
            "alternateName": "图枝",
            "description": copy["description"],
            "applicationCategory": "MultimediaApplication",
            "operatingSystem": "Android 8.0+",
            "softwareVersion": version,
            "inLanguage": [tag for tag, _, _ in LOCALES.values()],
            "url": canonical,
            "image": cover_url,
            "screenshot": [SITE_URL + images[screen] for screen in SCREENS],
            "downloadUrl": PREVIEW_URL,
            "offers": {"@type": "Offer", "price": 0, "priceCurrency": "USD"},
        }, ensure_ascii=False, indent=2).replace("<", "\\u003c"),
    }
    return template.substitute({key: escape(value) for key, value in copy.items() if key not in ("figures", "capture_info")}, **extra)


def sitemap():
    locations = "\n".join(f"  <url><loc>{SITE_URL}{locale_path(locale)}</loc></url>" for locale in LOCALES)
    return f'<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n{locations}\n</urlset>\n'


def validate_copy(locale, copy, reference):
    def check(key, value):
        if not isinstance(value, str) or not value.strip():
            raise ValueError(f"{locale}: missing translation for {key}")

    for key in reference.keys() - {"figures"}:
        check(key, copy.get(key))
    for screen in SCREENS:
        labels = copy.get("figures", {}).get(screen)
        if not isinstance(labels, list) or len(labels) != 3:
            raise ValueError(f"{locale}: expected title, caption and alt for {screen}")
        for label in labels:
            check(screen, label)


class PageCheck(HTMLParser):
    """Check the rendered HTML, including relative links on nested language pages."""

    def __init__(self, locale):
        super().__init__()
        self.locale = locale
        self.base = SITE_URL + locale_path(locale)
        self.languages = []
        self.downloads = []
        self.screens = []
        self.thumbnails = []
        self.ids = set()
        self.targets = set()
        self.anchor = None

    def require(self, condition, message):
        if not condition:
            raise ValueError(f"{self.locale}: {message}")

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if "id" in attrs:
            self.require(attrs["id"] not in self.ids, f"duplicate id {attrs['id']}")
            self.ids.add(attrs["id"])
        if tag == "html":
            self.require(attrs.get("lang") == LOCALES[self.locale][0], "wrong document language")
        if tag == "a":
            href = attrs["href"]
            self.anchor = urljoin(self.base, href)
            if href.startswith("#"):
                self.targets.add(href[1:])
            if "lang" in attrs:
                self.languages.append((attrs["lang"], attrs.get("hreflang"), self.anchor, attrs.get("aria-current")))
            if "button" in attrs.get("class", "").split():
                self.downloads.append(self.anchor)
            if "/l10n/" in href:
                self.screens.append(self.anchor)
        if tag == "img" and "/l10n/" in attrs["src"]:
            self.require(self.anchor == urljoin(self.base, attrs["src"]), "screenshot and original differ")
            self.require(attrs.get("alt", "").strip(), "missing screenshot alt")
            self.thumbnails.append(self.anchor)

    def handle_endtag(self, tag):
        if tag == "a":
            self.anchor = None

    def verify(self, page, images):
        self.feed(page)
        self.close()
        expected = [(lang, lang, SITE_URL + locale_path(code), "page" if code == self.locale else None)
                    for code, (lang, _, _) in LOCALES.items()]
        self.require(self.languages == expected, "incorrect language menu")
        self.require(self.downloads == [PREVIEW_URL, STABLE_URL] * 2, "incorrect download links")
        self.require(self.targets <= self.ids, f"missing anchor targets {self.targets - self.ids}")
        thumbnails = ["home-traversal", *SCREENS, "reader-tools", "editor"]
        self.require(self.thumbnails == [SITE_URL + images[name] for name in thumbnails],
                     "missing or misplaced screenshot thumbnails")
        # The hero also links to the home traversal image listed in the gallery.
        expected_links = [SITE_URL + images[name] for name in [*images, "home-traversal"]]
        self.require(Counter(self.screens) == Counter(expected_links),
                     "missing or incorrect localized screenshot links")


def build(output):
    media = PROJECT_DIR / "docs/media"
    screenshots = {}
    for locale in LOCALES:
        screenshots[locale] = {}
        for screen in SCREENS + SUPPLEMENTAL_SCREENS:
            path = screenshot_path(locale, screen)
            file = PROJECT_DIR / "docs" / path
            if not file.is_file():
                raise SystemExit(f"Missing localized screenshot: {file.relative_to(PROJECT_DIR)}")
            revision = sha256(file.read_bytes()).hexdigest()[:10]
            screenshots[locale][screen] = f"{path}?v={revision}"
    if not (PROJECT_DIR / "docs" / COVER).is_file():
        raise SystemExit(f"Missing project cover: docs/{COVER}")
    directory_file = PROJECT_DIR / "docs" / DIRECTORY_ART
    if not directory_file.is_file():
        raise SystemExit(f"Missing album directory illustration: docs/{DIRECTORY_ART}")
    directory_art = f"{DIRECTORY_ART}?v={sha256(directory_file.read_bytes()).hexdigest()[:10]}"

    app_locales = ElementTree.parse(PROJECT_DIR / "app/src/main/res/xml/locales_config.xml")
    app_tags = {locale.attrib["{http://schemas.android.com/apk/res/android}name"] for locale in app_locales.findall("locale")}
    if app_tags != {lang for lang, _, _ in LOCALES.values()}:
        raise SystemExit("Website language versions must match the Android app.")

    gradle = (PROJECT_DIR / "app/build.gradle").read_text(encoding="utf-8")
    version_match = re.search(r"^\s*versionName\s+['\"]([^'\"]+)", gradle, re.MULTILINE)
    if not version_match:
        raise SystemExit("Could not read the app version from app/build.gradle.")

    template = Template((SITE_DIR / "index.html").read_text(encoding="utf-8"))
    stylesheet = SITE_DIR / "style.css"
    assets = SITE_DIR / "assets"
    manifest = json.loads((assets / "huahua-ui.json").read_text(encoding="utf-8"))
    for name, expected in manifest["sha256"].items():
        if sha256((assets / name).read_bytes()).hexdigest() != expected:
            raise SystemExit(f"Shared UI asset differs from manifest: {name}")
    digest = sha256(stylesheet.read_bytes())
    for path in sorted(assets.rglob("*")):
        if path.is_file():
            digest.update(path.relative_to(assets).as_posix().encode())
            digest.update(sha256(path.read_bytes()).digest())
    style_revision = digest.hexdigest()[:10]
    reference = json.loads((SITE_DIR / "locales/en.json").read_text(encoding="utf-8"))
    for locale in LOCALES:
        copy = json.loads((SITE_DIR / "locales" / f"{locale}.json").read_text(encoding="utf-8"))
        validate_copy(locale, copy, reference)
        html = render_page(template, locale, copy, version_match[1], style_revision, directory_art, screenshots[locale])
        PageCheck(locale).verify(html, screenshots[locale])
        page = output / locale_path(locale) / "index.html"
        page.parent.mkdir(parents=True, exist_ok=True)
        page.write_text(html, encoding="utf-8")

    shutil.copy2(stylesheet, output / "style.css")
    shutil.copytree(assets, output / "assets", dirs_exist_ok=True)
    shutil.copytree(media, output / "media", dirs_exist_ok=True)
    (output / "sitemap.xml").write_text(sitemap(), encoding="utf-8")
    if SITE_URL == "https://picbranch.hua31.com/":
        (output / "robots.txt").write_bytes(f"User-agent: *\nAllow: /\nSitemap: {SITE_URL}sitemap.xml\n".encode())
    (output / ".nojekyll").touch()


if __name__ == "__main__":
    parser = ArgumentParser(description="Build the static PicBranch project site.")
    parser.add_argument("--output", type=Path, required=True, help="Directory for the generated website.")
    build(parser.parse_args().output)
