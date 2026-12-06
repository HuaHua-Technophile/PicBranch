<p align="center">
  <a href="README.md" lang="zh-Hans">简体中文</a> · <strong>English</strong> · <a href="README.es.md" lang="es">Español</a> · <a href="README.pt.md" lang="pt">Português</a> · <a href="README.fr.md" lang="fr">Français</a> · <a href="README.ja.md" lang="ja">日本語</a> · <a href="README.ru.md" lang="ru">Русский</a>
</p>

<h1 align="center">
  <a name="picbranch"></a><a href="https://huahua-technophile.github.io/PicBranch/en/"><img src="docs/media/readme-banner.webp" width="1200" alt="PicBranch"></a>
</h1>

<p align="center">
  <strong>An Android photo viewer for folders and NAS shares.</strong><br>
  Browse one folder at a time or keep swiping through a whole folder tree.
</p>

<p align="center">
  <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev"><strong>Download the latest preview</strong></a> · <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/latest">Download the stable release</a><br>
  <a href="https://huahua-technophile.github.io/PicBranch/en/">Project site</a> · <a href="docs/release-2.9.md">2.9 release notes</a>
</p>

## Device screenshots <a name="android-device-screenshots"></a><a name="device-preview"></a>

<p align="center">
  <a href="docs/media/l10n/en/library.webp"><img src="docs/media/l10n/en/library.webp" width="31%" alt="A sample album on the Custom albums screen"></a>
  <a href="docs/media/l10n/en/explorer.webp"><img src="docs/media/l10n/en/explorer.webp" width="31%" alt="The file browser shows nine Earth Atlas photos from the folder tree, each labeled with its source folder"></a>
  <a href="docs/media/l10n/en/reader.webp"><img src="docs/media/l10n/en/reader.webp" width="31%" alt="A sample photograph open in the viewer"></a>
</p>

Captured on a Redmi K80 Pro in light mode. Open any image for the full-resolution capture. [Settings screenshot](docs/media/l10n/en/settings.webp) · [Language settings screenshot](docs/media/l10n/en/language.webp)

## From your album to the next photo <a name="browse-across-folders"></a><a name="one-folder-two-ways-to-read-it"></a>

- **Open your existing albums** — Browse system albums, folders on your phone, or SMB 2/3 shares on a NAS.
- **Keep browsing across folders** — Open one folder in the file browser or bring its photos and those in its subfolders into a single viewing sequence.
- **View photos your way** — Choose paging or continuous horizontal or vertical scrolling, tune tap zones and image adjustments, and pick up where you left off.

## App language

In **Settings → App language**, choose one of seven interface languages or select **Follow system**. The interface and in-app messages follow your selection.

## Install and verify <a name="try-the-development-build"></a> <a name="install-or-build"></a>

Requires Android 8.0 or later. Download the APK and its matching `.sha256` file, compare the SHA‑256 checksum, then install. The stable release supports in-place updates. The preview keeps separate settings and viewing history.

```powershell
Get-FileHash -Algorithm SHA256 .\PicBranch-2.9.apk
```

## More about PicBranch

[User guide (Chinese)](docs/usage.md) · [Sample album and NASA image credits](docs/demo-album.md) · [Report an issue](https://github.com/HuaHua-Technophile/PicBranch/issues)

<details>
<summary>Build from source</summary>

Use JDK 17, Android SDK Platform 35, and Build Tools 35.0.0.

```bash
./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug
```

```powershell
.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')
```

[Architecture (Chinese)](docs/architecture.md) · [Verification guide (Chinese)](docs/verification.md) · [Android CI](https://github.com/HuaHua-Technophile/PicBranch/actions/workflows/android.yml?query=branch%3Amain)

</details>
