<a name="picbranch"></a>

# 🖼️ PicBranch

**An Android photo viewer for nested folders, local albums, and SMB shares.** Browse by folder or page through photos from a folder and its descendants in one view. Pick up where you left off in the same album.

<p align="center">
  <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev"><strong>Download the latest build (preview)</strong></a> · <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/latest">Download the stable release</a><br>
  <a href="#device-preview">Device screenshots</a> · <a href="#browse-across-folders">Browse across folders</a> · <a href="#app-language">App language</a><br>
  <a href="https://huahua-technophile.github.io/PicBranch/">Project site</a> · <a href="README.md">简体中文</a>
</p>

<a name="android-device-screenshots"></a>

<a name="device-preview"></a>

## 📱 Device preview

These light-theme screenshots were taken on a Redmi K80 Pro. The Earth Atlas album uses nine different NASA images grouped by lakes, dunes, mountains, and views from orbit. Open any screenshot for the original resolution. [Sample folder tree and image credits](docs/demo-album.md)

| Folder view | Browse from the root | Browse a subtree |
| --- | --- | --- |
| [<img src="docs/media/atlas-folders.webp" width="245" alt="The Earth Atlas root contains folders for lakes, dunes, mountains, and views from orbit">](docs/media/atlas-folders.webp) | [<img src="docs/media/atlas-traverse.webp" width="245" alt="Recursive browsing from Earth Atlas shows nine different photographs in a single grid">](docs/media/atlas-traverse.webp) | [<img src="docs/media/atlas-subtree.webp" width="245" alt="Browsing the Mountains subtree shows the Himalayas and the photographs in Glaciers">](docs/media/atlas-subtree.webp) |

<a name="one-folder-two-ways-to-read-it"></a>
<a name="browse-across-folders"></a>

## 🧭 Browse across folders

Use the plus button in Custom albums to add Earth Atlas or your own photo folder. To reproduce these sequences, sort by **Name** in ascending order.

### Browse through subfolders

Tap the stacked photos beside Back at the root to see all nine images in one grid. To narrow the view, open `03 Mountains` first and tap the same icon. That view includes photos in both `03 Mountains` and its `Glaciers` folder. [Browse the entire album](docs/media/atlas-traverse.webp) · [Browse the Mountains subtree](docs/media/atlas-subtree.webp)

### Page between sibling folders

In the root’s recursive view, open Lake Baikal in `01 Lakes` and go to the next image. Namib Dunes is in the sibling folder `02 Dunes`.

| 01 Lakes · Lake Baikal | 02 Dunes · Namib Dunes |
| --- | --- |
| [<img src="docs/media/atlas-sibling-lake.webp" width="245" alt="The viewer shows Lake Baikal from 01 Lakes">](docs/media/atlas-sibling-lake.webp) | [<img src="docs/media/atlas-sibling-dunes.webp" width="245" alt="The next photograph shows Namib Dunes from the sibling folder 02 Dunes">](docs/media/atlas-sibling-dunes.webp) |

### Page into a deeper folder

In the recursive view for `03 Mountains`, open Himalayas and go to the next image. Malaspina Glacier is one level deeper in `Glaciers`. The path along the bottom of each screenshot shows the change.

| 03 Mountains · Himalayas | 03 Mountains / Glaciers · Malaspina Glacier |
| --- | --- |
| [<img src="docs/media/atlas-depth-mountains.webp" width="245" alt="The viewer shows Himalayas from 03 Mountains">](docs/media/atlas-depth-mountains.webp) | [<img src="docs/media/atlas-depth-glacier.webp" width="245" alt="The next photograph shows Malaspina Glacier from Glaciers, a subfolder of 03 Mountains">](docs/media/atlas-depth-glacier.webp) |

To resume a session, long-press the album and choose **Resume reading**. [User guide](docs/usage.md)

<a name="app-language"></a>

## 🌐 App language

Open **Settings → App language**. Choose **Follow system** or select 简体中文, English, Español, Português, Français, 日本語, or Русский. The choice applies to the interface, prompts, and in-app error messages. On Android 13 and later, you can also change the language from the app’s Android system settings.

| English | 日本語 |
| --- | --- |
| [<img src="docs/media/language-en.webp" width="245" alt="The PicBranch app language settings in English">](docs/media/language-en.webp) | [<img src="docs/media/language-ja.webp" width="245" alt="The PicBranch app language settings in Japanese">](docs/media/language-ja.webp) |

<details>
<summary>More controls and earlier reference screenshots</summary>

### File explorer controls

Text breadcrumbs appear in subfolders. Tap any parent folder in the path to jump to it. In a custom album, tap the stacked photos beside Back to browse the current folder and its subfolders. Tap the highlighted folder to switch back. Folder view shows all files available in the imported location. You can choose the displayed metadata and set separate text sizes for names and details. Videos play at 0.5× to 2×. Enable **Show videos in albums** to include videos in recursive browsing.

[Explorer grid](docs/media/explorer.webp) · [Details list](docs/media/explorer-details.webp) · [Recursive media](docs/media/explorer-media.webp) · [Live thumbnail preview](docs/media/explorer-field-order.webp) · [Video player](docs/media/video.webp)

Dates use two-digit years. The thumbnail preview stays visible as you change the field order, visibility, or text placement. [Custom history date range](docs/media/history-date-picker.webp)

The Home tabs, Settings, and Explorer include toolbar search. Album tabs look up names and locations, history looks up photos and albums, and Settings looks up available controls. Explorer search finds filenames in the current folder or recursive media view. The album home and explorer use the same illustrated controls for two, three, or four columns and 1:1, 3:4, or 2:3 thumbnails. Each view remembers its own choices.

[Album home display options](docs/media/thumbnail-options-home.webp) · [2:3 explorer thumbnails](docs/media/explorer-portrait.webp) · [Density comparison](docs/media/display-density.webp)

Thumbnail names default to one line. Select one, two, or three lines directly in the draggable name field. Home and Explorer remember their choices independently. Long names fade out at the end of the last visible line. [Home fields](docs/media/home-list-fields.webp) · [Explorer fields](docs/media/explorer-field-order.webp)

Switch between thumbnails and details using the icons at the top of either display settings panel. The live preview reflects the thumbnail columns, aspect ratio, and spacing, or the list density. Home and Explorer each remember separate name and detail sizes for thumbnails and lists. Drag the filename and extension together to reorder them with the other fields. Video thumbnails carry a badge in the upper-right corner. [System albums / Custom albums](docs/media/thumbnail-options-home.webp) · [Second-level file browser](docs/media/explorer-settings.webp) · [Explorer list settings](docs/media/explorer-font-presets.webp)

When a home cover shows the whole photo, the empty areas use an automatically sampled color by default. Manual fill choices are remembered. The transparent option reveals the current theme background or custom wallpaper. [Fill choices](docs/media/home-fill-options.webp) · [Transparent cover](docs/media/home-transparent-fill.webp)

When photo access is off, the System Albums tab shows a centered access button. [Photo access prompt](docs/media/system-album-permission.webp)

Explorer thumbnails default to three columns, with shadowed names and details over the image at 13 sp and 10 sp. A live preview shows the text over or below the image. Thumbnail spacing also controls the page edges. The 1 px option leaves a pixel between tiles and extends the outer columns to the safe screen edges. Standard is the home default. File and photo indexes scroll beneath their floating glass toolbars. [Spacing comparison](docs/media/thumbnail-spacing.webp) · [Floating explorer](docs/media/explorer-floating.webp) · [Floating photo index](docs/media/gallery-floating.webp) · [Text preview](docs/media/explorer-text-preview.webp)

Settings panels reset their own options, and the application-wide reset keeps imported albums, files, and reading history. [Application reset](docs/media/settings-reset.webp) · [Reading settings](docs/media/reader-settings.webp) · [Rendering settings](docs/media/render-settings.webp)

Reading settings illustrates the active zones for single and double taps. Image adjustments previews your changes next to the original. Rendering settings shows color swatches for transparent areas and a nine-position grid for the initial zoom anchor. [Tap zones](docs/media/reader-tap-zones.webp) · [Image adjustments](docs/media/image-adjustments.webp)

Page transitions, random back, transparency, filters, and sampling each fit on a single row. Swipe horizontally to reach all choices on narrow screens.

Switch between System, Light, Dark, and Black in a single row. Choose a system accent or one of seven fixed colors. Settings also offers four interface spacing presets, three text sizes, and a single row for choosing or importing fonts. Reading layout, page turns, filters, and sampling are available in their respective panels. The color input appears when you select a custom fill. [Theme and background](docs/media/settings-appearance.webp) · [Interface settings](docs/media/settings-interface-profiles.webp) · [Custom color](docs/media/render-custom-color.webp)

In Browsing, the house icon marks System albums / Custom albums, and the folder icon marks Second-level file browser. Tap either heading for its display options, or switch views directly below it. The illustrations reflect the selected column count and list density. System, Landscape, and Portrait remain together in the reading orientation row. [Device screenshot](docs/media/settings.webp)

[Album search](docs/media/search-system.webp) · [History search](docs/media/search-history.webp) · [Settings search](docs/media/search-settings.webp) · [Explorer search](docs/media/search-explorer.webp)

Change the filter or sampling directly in Settings search. Slideshow timing, path separators, custom templates, and RGB values can be submitted with the Apply button or Done on the keyboard. [Search with direct controls](docs/media/search-settings-render.webp) · [Reader editing rows](docs/media/reader-editors.webp)

### Album views and viewing history reference

Open the [system albums](docs/media/system.webp), [custom albums](docs/media/home.webp), and [viewing history](docs/media/history.webp) captures separately.

- The system and custom album views remember separate sort preferences. Pictures are sorted newest first by capture time by default, with file modification time as a fallback. The reader follows the selected order.
- Album lists put the cover at the start of each row and offer Compact, Standard, and Spacious layouts. Album name and item count are visible by default. Folder location, latest media date, modification date, and reading progress are optional. Source is available only in the custom album list and identifies local folders, SMB shares, and DAVx⁵ WebDAV mounts selected through Android's file picker. [System album list](docs/media/home-list-system.webp) · [Custom album list](docs/media/home-list-custom.webp) · [Field settings](docs/media/home-list-fields.webp)
- Drag fields in System albums / Custom albums to set the order used by album lists and thumbnail cards. The album name can also be moved.
- The Custom albums tab has the add-source control. Long-press an album to manage its title, cover, or visibility. An empty folder shows a notice after scanning.
- Viewing history offers photo and album views, and lets you choose a range of dates to clear. The app also supports custom covers, a system accent or custom background, and animated changes in the top and bottom bars.

<details>
<summary>Earlier light-theme screenshots</summary>

- **On the home screens:** [system albums](docs/media/system.webp), [custom albums](docs/media/home.webp), [album actions](docs/media/album-menu.webp), and [hidden albums](docs/media/hidden.webp).
- **In the reader:** [recursive photos](docs/media/gallery.webp), [full-screen reader](docs/media/reader.webp), [image retry](docs/media/reader-retry.webp), and [empty media view](docs/media/folder-empty.webp).
- **In viewing history:** [photo timeline](docs/media/history.webp), [history by album](docs/media/history-albums.webp), and [choose a date range to clear](docs/media/history-clear.webp).
- **Appearance and order:** [settings](docs/media/settings.webp), [sort a gallery](docs/media/sort.webp), [sort system albums](docs/media/home-album-sort.webp), and [sort custom albums](docs/media/home-custom-sort.webp).
- **Custom backgrounds:** [floating bars on wallpaper](docs/media/glass-wallpaper.webp) and [glass dialog on wallpaper](docs/media/glass-dialog.webp).

</details>

</details>

<a name="install-or-build"></a>

## 📦 Install or build

- **Install on Android 8.0 or later.** Download the APK and its matching `.sha256` file from the same release page and compare the checksum before installing. Stable 2.9 uses the existing signing certificate for in-place updates. The preview installs alongside the stable app and keeps its own settings and history. [2.9 release notes](docs/release-2.9.md)
- **Build the current source.** Use JDK 17, Android SDK Platform 35, and Build Tools 35.0.0. Run `./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug` on Linux or macOS, or `.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')` on Windows.

<a name="try-the-development-build"></a>

## 🧪 Try the development build

Each push to `main` updates the rolling preview after the build, unit tests, and Lint pass. Use the short commit ID in the preview version to find its build record. A `v` version tag publishes a stable release. [Android CI](https://github.com/HuaHua-Technophile/PicBranch/actions/workflows/android.yml?query=branch%3Amain)

[Explorer design and verification](docs/explorer-redesign.md) · [December audit and test results](docs/audit-20261203.md) · [Architecture](docs/architecture.md) · [Project website](https://huahua-technophile.github.io/PicBranch/) · [Report an issue](https://github.com/HuaHua-Technophile/PicBranch/issues)
