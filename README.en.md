# PicBranch

<p align="center">
  <a href="https://huahua-technophile.github.io/PicBranch/"><img src="docs/media/hero.jpg" alt="PicBranch banner showing two light-theme Android screens for the recursive gallery and image viewer" width="1200"></a>
</p>

**An Android image viewer for nested folders, local albums, and SMB shares.** Open a folder to find a picture by location, or use **All images** to go from one subfolder to the next in a single gallery. Your folder structure stays where you put it.

<p align="center">
  <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/tag/v2.1">⬇️ 2.1 APK</a> · <a href="#device-preview">🖼️ Preview</a><br>
  <a href="https://huahua-technophile.github.io/PicBranch/">Project site</a> · <a href="README.md">简体中文</a>
</p>

<a name="android-device-screenshots"></a>

## Device preview

[![PicBranch 2.1 on a Redmi K80 Pro showing the album grid, all-images gallery, and the viewer with its filmstrip](docs/showcase/device-preview.jpg)](docs/showcase/device-preview.jpg)

Tap the image to enlarge it, or open the [album grid](https://github.com/HuaHua-Technophile/PicBranch/blob/v2.1/docs/media/home.webp), [gallery](https://github.com/HuaHua-Technophile/PicBranch/blob/v2.1/docs/media/gallery.webp), and [viewer](https://github.com/HuaHua-Technophile/PicBranch/blob/v2.1/docs/media/reader.webp) separately. The photographs are from the [NASA Image and Video Library](https://images.nasa.gov/).

### Current development branch

[![Three light-theme screens from the current PicBranch development branch: system albums, custom albums, and viewing history](docs/showcase/current-branch-preview.jpg)](docs/showcase/current-branch-preview.jpg)

Open the [system albums](docs/media/system.webp), [custom albums](docs/media/home.webp), and [viewing history](docs/media/history.webp) captures separately.

- The system and custom album views remember separate sort preferences. Pictures are sorted newest first by capture time by default, with file modification time as a fallback. The reader follows the selected order.
- The Custom albums tab has the add-source control. Long-press an album to manage its title, cover, or visibility. An empty folder shows a notice after scanning.
- Viewing history offers photo and album views, and lets you choose a range of dates to clear. The app also supports custom covers, a system accent or custom background, and animated changes in the top and bottom bars.

<details>
<summary>🔎 See the rest of the light-theme screenshots</summary>

- **On the home screens:** [system albums](docs/media/system.webp), [custom albums](docs/media/home.webp), [album actions](docs/media/album-menu.webp), and [hidden albums](docs/media/hidden.webp).
- **In the reader:** [all-images grid](docs/media/gallery.webp), [full-screen reader](docs/media/reader.webp), and [no-images message](docs/media/folder-empty.webp).
- **In viewing history:** [photo timeline](docs/media/history.webp), [history by album](docs/media/history-albums.webp), and [choose a date range to clear](docs/media/history-clear.webp).
- **Appearance and order:** [settings](docs/media/settings.webp), [sort a gallery](docs/media/sort.webp), [sort system albums](docs/media/home-album-sort.webp), and [sort custom albums](docs/media/home-custom-sort.webp).
- **Custom backgrounds:** [floating bars on wallpaper](docs/media/glass-wallpaper.webp) and [glass dialog on wallpaper](docs/media/glass-dialog.webp).

</details>

## One folder, two ways to read it

1. Add a folder that contains a couple of subfolders. Use Android's file picker, grant access to a system album, or add an SMB 2 or SMB 3 share you can access.
2. Open one subfolder to browse by location. Back in the album, choose **All images** to view the same collection across subfolders. The app can switch between thumbnail and list views.
3. In the viewer, try paged, vertical or horizontal reading, or turn on the filmstrip. After viewing a picture, long-press the album cover to resume when progress tracking is enabled.

🔎 Read the [2.1 user guide](https://github.com/HuaHua-Technophile/PicBranch/blob/v2.1/docs/usage.md) for cover views, slideshows, EXIF orientation and file actions. Deleting a file can remove the original when the source allows it.

## Install or build

- **Install 2.1.** The debug-signed APK supports Android 8.0 and later. Download the APK and its SHA-256 file together from the [2.1 release](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/v2.1). See the [release verification notes](https://github.com/HuaHua-Technophile/PicBranch/blob/v2.1/docs/release-2.1.md).
- **Build the current source.** Use JDK 17, Android SDK Platform 35, and Build Tools 35.0.0. Run `./gradlew assembleDebug testDebugUnitTest lintDebug` on Linux or macOS, or `.\build.ps1 -Tasks @('assembleDebug','testDebugUnitTest','lintDebug')` on Windows.

🧰 [Android build and test runs](https://github.com/HuaHua-Technophile/PicBranch/actions/workflows/android.yml?query=branch%3Amain) · [Architecture](docs/architecture.md) · [Project website](https://huahua-technophile.github.io/PicBranch/) · [Report an issue](https://github.com/HuaHua-Technophile/PicBranch/issues)
