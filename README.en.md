<p align="center"><img src="docs/media/hero.jpg" alt="PicBranch, an Android gallery for local folders and SMB shares" width="1280"></p>

# PicBranch

**An Android image viewer for nested folders, local albums, and SMB shares.**

Keep the folders you already use to organize your pictures. Browse them one level at a time, or open **All images** to flatten an imported folder tree into a single gallery and continue viewing across subfolders.

[Download for Android](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/v2.1) · [Device screenshots](README.md#android-实机截图) · [Project home](https://huahua-technophile.github.io/PicBranch/) · [简体中文](README.md)

| Feature | What you can do |
| --- | --- |
| **Local and network sources** | Browse system albums, pick folders through Android’s file picker, or connect to an SMB 2 or SMB 3 share on your NAS. |
| **Recursive gallery** | Keep the original folder structure, switch between thumbnails and a list, or see all images in nested subfolders together. |
| **Immersive navigation** | View in paged, vertical, or horizontal reading modes. Switch on the filmstrip or progress bar, shuffle photos, or start a slideshow. |
| **Cover views and resume** | Choose a cover grid or a location index. Use the album menu to resume where you left off if progress tracking is enabled. |

PicBranch supports Android 8.0 and later. The 2.1 APK is a debug-signed preview. The project is iterating quickly, and the device screenshots show the current interface running on a Redmi K80 Pro. Demo photos are from the [NASA Image and Video Library](https://images.nasa.gov/).

Use JDK 17, Android SDK Platform 35, and Build Tools 35.0.0 to build. Run `./gradlew assembleDebug testDebugUnitTest lintDebug` on Linux or macOS. On Windows, run `.\build.ps1 -Tasks @('assembleDebug','testDebugUnitTest','lintDebug')`.

[2.1 release notes](docs/release-2.1.md) · [Report an issue](https://github.com/HuaHua-Technophile/PicBranch/issues)
