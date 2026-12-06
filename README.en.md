<a name="picbranch"></a>

# 🖼️ PicBranch

<p align="center">
  <a href="https://huahua-technophile.github.io/PicBranch/"><img src="docs/media/hero.jpg" alt="PicBranch banner showing two light-theme Android screens for the recursive gallery and image viewer" width="1200"></a>
</p>

**An Android image viewer for nested folders, local albums, and SMB shares.** Open a folder to find a picture by location, or browse its subfolders in a single gallery. Your folder structure stays where you put it.

<p align="center">
  <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev"><strong>Download the latest build (preview)</strong></a> · <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/latest">Download the stable release</a><br>
  <a href="#device-preview">Device preview</a> · <a href="#one-folder-two-ways-to-read-it">Two ways to browse</a><br>
  <a href="https://huahua-technophile.github.io/PicBranch/">Project site</a> · <a href="README.md">简体中文</a>
</p>

<a name="android-device-screenshots"></a>

<a name="device-preview"></a>

## 📱 Device preview

[![The development build on a Redmi K80 Pro showing the file explorer, recursive gallery, and viewer with its filmstrip](docs/showcase/device-preview.jpg)](docs/showcase/device-preview.jpg)

The preview uses photographs from the [NASA Image and Video Library](https://images.nasa.gov/). Screenshots of the 2.1 release are available separately for the [album grid](https://github.com/HuaHua-Technophile/PicBranch/blob/v2.1/docs/media/home.webp), [gallery](https://github.com/HuaHua-Technophile/PicBranch/blob/v2.1/docs/media/gallery.webp), and [viewer](https://github.com/HuaHua-Technophile/PicBranch/blob/v2.1/docs/media/reader.webp).

### File explorer

Text breadcrumbs appear in subfolders. Tap any parent folder in the path to jump to it. In a custom album, tap the stacked photos beside Back to browse the current folder and its subfolders. Tap the highlighted folder to switch back. Folder view shows all files available in the imported location. You can choose the displayed metadata and set separate text sizes for names and details. Videos play at 0.5× to 2×. Enable **Show videos in albums** to include videos in recursive browsing.

[Explorer grid](docs/media/explorer.webp) · [Details list](docs/media/explorer-details.webp) · [Recursive media](docs/media/explorer-media.webp) · [Live thumbnail preview](docs/media/explorer-field-order.webp) · [Video player](docs/media/video.webp)

Dates use two-digit years. The thumbnail preview stays visible as you change the field order, visibility, or text placement. [Custom history date range](docs/media/history-date-picker.webp)

The Home tabs, Settings, and Explorer include toolbar search. Album tabs look up names and locations, history looks up photos and albums, and Settings looks up available controls. Explorer search finds filenames in the current folder or recursive media view. The album home and explorer use the same illustrated controls for two, three, or four columns and 1:1, 3:4, or 2:3 thumbnails. Each view remembers its own choices.

[Home display options](docs/media/thumbnail-options-home.webp) · [2:3 explorer thumbnails](docs/media/explorer-portrait.webp) · [Density comparison](docs/media/display-density.webp)

Thumbnail names default to one line. Select one, two, or three lines directly in the draggable name field. Home and Explorer remember their choices independently. Long names fade out at the end of the last visible line. [Home fields](docs/media/home-list-fields.webp) · [Explorer fields](docs/media/explorer-field-order.webp)

Switch between thumbnails and details using the icons at the top of either display settings panel. The live preview reflects the thumbnail columns, aspect ratio, and spacing, or the list density. Home and Explorer each remember separate name and detail sizes for thumbnails and lists. Drag the filename and extension together to reorder them with the other fields. Video thumbnails carry a badge in the upper-right corner. [Home display settings](docs/media/thumbnail-options-home.webp) · [Explorer display settings](docs/media/explorer-settings.webp) · [Explorer list settings](docs/media/explorer-font-presets.webp)

When a home cover shows the whole photo, the empty areas use an automatically sampled color by default. Manual fill choices are remembered. The transparent option reveals the current theme background or custom wallpaper. [Fill choices](docs/media/home-fill-options.webp) · [Transparent cover](docs/media/home-transparent-fill.webp)

When photo access is off, the System Albums tab shows a centered access button. [Photo access prompt](docs/media/system-album-permission.webp)

Explorer thumbnails default to three columns, with shadowed names and details over the image at 13 sp and 10 sp. A live preview shows the text over or below the image. Thumbnail spacing also controls the page edges. The 1 px option leaves a pixel between tiles and extends the outer columns to the safe screen edges. Standard is the home default. File and photo indexes scroll beneath their floating glass toolbars. [Spacing comparison](docs/media/thumbnail-spacing.webp) · [Floating explorer](docs/media/explorer-floating.webp) · [Floating photo index](docs/media/gallery-floating.webp) · [Text preview](docs/media/explorer-text-preview.webp)

Settings panels reset their own options, and the application-wide reset keeps imported albums, files, and reading history. [Application reset](docs/media/settings-reset.webp) · [Reading settings](docs/media/reader-settings.webp) · [Rendering settings](docs/media/render-settings.webp)

Page transitions, random back, transparency, filters, and sampling each fit on a single row. Swipe horizontally to reach all choices on narrow screens.

Switch between System, Light, Dark, and Black in a single row. Choose a system accent or one of seven fixed colors. Settings also offers four interface spacing presets, three text sizes, and a single row for choosing or importing fonts. Reading layout, page turns, filters, and sampling are available in their respective panels. The color input appears when you select a custom fill. [Theme and background](docs/media/settings-appearance.webp) · [Interface settings](docs/media/settings-interface-profiles.webp) · [Custom color](docs/media/render-custom-color.webp)

The Home and Explorer settings cards each place their view choices under a sliders button for display options. The illustrations reflect the selected column count and list density. System, Landscape, and Portrait remain together in the reading orientation row. [Device screenshot](docs/media/settings.webp)

[Album search](docs/media/search-system.webp) · [History search](docs/media/search-history.webp) · [Settings search](docs/media/search-settings.webp) · [Explorer search](docs/media/search-explorer.webp)

Change the filter or sampling directly in Settings search. Slideshow timing, path separators, custom templates, and RGB values can be submitted with the Apply button or Done on the keyboard. [Search with direct controls](docs/media/search-settings-render.webp) · [Reader editing rows](docs/media/reader-editors.webp)

### Album views and viewing history

[![Three light-theme screens from the current PicBranch development branch: system albums, custom albums, and viewing history](docs/showcase/current-branch-preview.jpg)](docs/showcase/current-branch-preview.jpg)

Open the [system albums](docs/media/system.webp), [custom albums](docs/media/home.webp), and [viewing history](docs/media/history.webp) captures separately.

- The system and custom album views remember separate sort preferences. Pictures are sorted newest first by capture time by default, with file modification time as a fallback. The reader follows the selected order.
- Album lists put the cover at the start of each row and offer Compact, Standard, and Spacious layouts. Album name and item count are visible by default. Folder location, latest media date, modification date, and reading progress are optional. Source is available only in the custom album list and identifies local folders, SMB shares, and DAVx⁵ WebDAV mounts selected through Android's file picker. [System album list](docs/media/home-list-system.webp) · [Custom album list](docs/media/home-list-custom.webp) · [Field settings](docs/media/home-list-fields.webp)
- Drag fields in Home Display to set the order used by album lists and thumbnail cards. The album name can also be moved.
- The Custom albums tab has the add-source control. Long-press an album to manage its title, cover, or visibility. An empty folder shows a notice after scanning.
- Viewing history offers photo and album views, and lets you choose a range of dates to clear. The app also supports custom covers, a system accent or custom background, and animated changes in the top and bottom bars.

<details>
<summary>More light-theme screenshots</summary>

- **On the home screens:** [system albums](docs/media/system.webp), [custom albums](docs/media/home.webp), [album actions](docs/media/album-menu.webp), and [hidden albums](docs/media/hidden.webp).
- **In the reader:** [recursive photos](docs/media/gallery.webp), [full-screen reader](docs/media/reader.webp), [image retry](docs/media/reader-retry.webp), and [empty media view](docs/media/folder-empty.webp).
- **In viewing history:** [photo timeline](docs/media/history.webp), [history by album](docs/media/history-albums.webp), and [choose a date range to clear](docs/media/history-clear.webp).
- **Appearance and order:** [settings](docs/media/settings.webp), [sort a gallery](docs/media/sort.webp), [sort system albums](docs/media/home-album-sort.webp), and [sort custom albums](docs/media/home-custom-sort.webp).
- **Custom backgrounds:** [floating bars on wallpaper](docs/media/glass-wallpaper.webp) and [glass dialog on wallpaper](docs/media/glass-dialog.webp).

</details>

<a name="one-folder-two-ways-to-read-it"></a>

## 🧭 One folder, two ways to read it

[![In the same mountain-trip album, browse the Winter or Autumn folder on its own, or browse both recursively without moving any photographs.](docs/showcase/browse-two-ways-en.jpg)](docs/showcase/browse-two-ways-en.jpg)

1. Add a folder that contains a couple of subfolders. Use Android's file picker, grant access to a system album, or add an SMB 2 or SMB 3 share you can access.
2. Open a subfolder to browse by location. Tap the stacked photos in the toolbar to browse images across the current folder and its subfolders.
3. In the viewer, try paged, vertical or horizontal reading, or turn on the filmstrip. After viewing a picture, long-press its album and choose Resume reading.

The [user guide](docs/usage.md) covers cover views, slideshows, EXIF orientation, and file actions. Deleting a file can remove the original when the source allows it.

<a name="install-or-build"></a>

## 📦 Install or build

- **Install on Android 8.0 or later.** Download the APK and its matching `.sha256` file from the same release page and compare the checksum before installing. Stable 2.7.1 uses the existing signing certificate for in-place updates. The preview installs alongside the stable app and keeps its own settings and history. [2.7.1 release notes](docs/release-2.7.1.md)
- **Build the current source.** Use JDK 17, Android SDK Platform 35, and Build Tools 35.0.0. Run `./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug` on Linux or macOS, or `.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')` on Windows.

<a name="try-the-development-build"></a>

## 🧪 Try the development build

Each push to `main` updates the rolling preview after the build, unit tests, and Lint pass. Use the short commit ID in the preview version to find its build record. A `v` version tag publishes a stable release. [Android CI](https://github.com/HuaHua-Technophile/PicBranch/actions/workflows/android.yml?query=branch%3Amain)

[Explorer design and verification](docs/explorer-redesign.md) · [December audit and test results](docs/audit-20261203.md) · [Architecture](docs/architecture.md) · [Project website](https://huahua-technophile.github.io/PicBranch/) · [Report an issue](https://github.com/HuaHua-Technophile/PicBranch/issues)
