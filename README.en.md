<p align="center"><img src="docs/media/hero.jpg" alt="PicBranch on Android, flattening nested folders into a gallery and keeping the reader moving across subfolders" width="1280"></p>

# PicBranch

**A recursive photo viewer for Android, local folders, system albums, and NAS shares over SMB 2/3.**

Open an imported folder and tap **All images** to see photos from every level of its folder tree in one gallery. Start anywhere and keep reading across subfolders. You can also browse the original directory tree.

[Download Android APK](https://github.com/HuaHua-Technophile/PicBranch/releases) · [Light-theme device screenshots](#android-device-screenshots) · [Project home](https://huahua-technophile.github.io/PicBranch/) · [简体中文](README.md)

| Feature | What you can do |
| --- | --- |
| **Recursive All images view** | Flatten an imported folder or share into one thumbnail grid, then read across subfolders in sequence. |
| **Local folders and NAS** | Tap the plus icon in the Custom albums top bar to add a local folder or SMB 2/3 share. Browse system albums through their own tab. After scanning, the browser shows a notice if the current folder and its subfolders contain no images. |
| **Home album ordering** | Albums with the most recently taken photos appear first by default. Change the field and direction using the sort button in the top bar. System albums and Custom albums remember their own choices. |
| **Sorting and album management** | Photos appear newest first by default, using file modification time when a capture timestamp is missing. Ascending time order means oldest first. The reader follows the selected order. Long-press an album to edit its title, choose a cover, hide a system album, or remove a custom album from the app. |
| **Immersive reading** | Switch between pages and horizontal or vertical scrolling. Tap the image to reveal the tools. Long-press an album to resume. |
| **Viewing history** | Use the photo and folder icons in the top bar to switch between the timeline and album groups. The trash icon clears records for a preset or custom date range. Tap a record to reopen the photo. |
| **Custom covers and themes** | Set cover columns, shape, and visible information. Use a theme, the system accent color, or a custom background. The floating bars sample the page and wallpaper as you scroll. Top-bar actions and bottom-bar icons animate individually as you switch tabs. In-app glass dialogs share fade and scale transitions. |

## Android device screenshots

<table>
  <thead><tr><th>System albums</th><th>Custom albums</th><th>Recursive gallery</th></tr></thead>
  <tbody><tr>
    <td><a href="docs/media/system.webp"><img src="docs/media/system.webp" width="260" alt="System albums in the Android light theme"></a></td>
    <td><a href="docs/media/home.webp"><img src="docs/media/home.webp" width="260" alt="Custom albums with the add-source icon in the top bar"></a></td>
    <td><a href="docs/media/gallery.webp"><img src="docs/media/gallery.webp" width="260" alt="A recursive grid showing photos from nested folders"></a></td>
  </tr></tbody>
</table>

<table>
  <thead><tr><th>Reader</th><th>Viewing history</th><th>Settings</th></tr></thead>
  <tbody><tr>
    <td><a href="docs/media/reader.webp"><img src="docs/media/reader.webp" width="260" alt="An Earth photograph in the reader with filmstrip and progress controls"></a></td>
    <td><a href="docs/media/history.webp"><img src="docs/media/history.webp" width="260" alt="Viewing history with controls to switch between photos and albums or clear records"></a></td>
    <td><a href="docs/media/settings.webp"><img src="docs/media/settings.webp" width="260" alt="Settings using the same header and bottom navigation as the library"></a></td>
  </tr></tbody>
</table>

<table>
  <thead><tr><th>Album actions</th><th>Hidden albums</th><th>Sorting</th></tr></thead>
  <tbody><tr>
    <td><a href="docs/media/album-menu.webp"><img src="docs/media/album-menu.webp" width="260" alt="The long-press menu for a system album"></a></td>
    <td><a href="docs/media/hidden.webp"><img src="docs/media/hidden.webp" width="260" alt="Hidden system albums available to restore"></a></td>
    <td><a href="docs/media/sort.webp"><img src="docs/media/sort.webp" width="260" alt="Sort field and ascending or descending controls"></a></td>
  </tr></tbody>
</table>

[Viewing history by album](docs/media/history-albums.webp) · [Choose a date range to clear](docs/media/history-clear.webp) · [No-images notice in the folder browser](docs/media/folder-empty.webp)

[Floating glass bars over a custom background](docs/media/glass-wallpaper.webp) · [Glass dialog over a custom background](docs/media/glass-dialog.webp)

[System album sorting](docs/media/home-album-sort.webp) · [Custom album sorting](docs/media/home-custom-sort.webp)

These light-theme captures show the current source build running on a Redmi K80 Pro. Demo photos are from the [NASA Image and Video Library](https://images.nasa.gov/).

PicBranch supports Android 8.0 and later. The APK uses a debug signature. Build with JDK 17, Android SDK Platform 35, and Build Tools 35.0.0. On Windows, run `.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')`. On Linux and macOS, run `./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug`. Follow the [capture guidelines](AGENTS.md) after changing Android screens.

[2.1 release notes](docs/release-2.1.md) · [Report an issue](https://github.com/HuaHua-Technophile/PicBranch/issues)
