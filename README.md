<p align="center">
  <strong>简体中文</strong> · <a href="README.en.md" lang="en">English</a> · <a href="README.es.md" lang="es">Español</a> · <a href="README.pt.md" lang="pt">Português</a> · <a href="README.fr.md" lang="fr">Français</a> · <a href="README.ja.md" lang="ja">日本語</a> · <a href="README.ru.md" lang="ru">Русский</a>
</p>

<h1 align="center">
  <a name="图枝-picbranch"></a><a href="https://huahua-technophile.github.io/PicBranch/"><img src="docs/media/readme-banner.webp" width="1200" alt="图枝 PicBranch"></a>
</h1>

<p align="center">
  <strong>图枝是一款为文件夹与 NAS 而做的 Android 图片浏览器。</strong><br>
  按目录找图，也可以连着翻看整个文件夹及其子目录。
</p>

<p align="center">
  <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev"><strong>下载最新版（测试版）</strong></a> · <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/latest">下载稳定版</a><br>
  <a href="https://huahua-technophile.github.io/PicBranch/">项目主页</a> · <a href="docs/release-2.9.md">2.9 更新日志</a>
</p>

## 实机截图 <a name="android-实机截图"></a><a name="-android-实机截图"></a>

<p align="center">
  <a href="docs/media/l10n/zh/library.webp"><img src="docs/media/l10n/zh/library.webp" width="31%" alt="自定义相册中的样片画册"></a>
  <a href="docs/media/l10n/zh/explorer.webp"><img src="docs/media/l10n/zh/explorer.webp" width="31%" alt="资源管理器递归展示 Earth Atlas 的九张照片，每张标有来源目录"></a>
  <a href="docs/media/l10n/zh/reader.webp"><img src="docs/media/l10n/zh/reader.webp" width="31%" alt="打开样片的看图界面"></a>
</p>

红米 K80 Pro 浅色实拍。点图查看原尺寸。 [设置页实拍](docs/media/l10n/zh/settings.webp) · [应用语言页实拍](docs/media/l10n/zh/language.webp)

## 从相册到下一张 <a name="从画册到下一张"></a><a name="用一个目录试试两种看法"></a><a name="跨文件夹看图"></a>

- **从现有来源打开** — 浏览系统相册、手机文件夹或 NAS 的 SMB 2/3 共享文件夹。
- **跨文件夹翻页** — 从资源管理器查看当前文件夹，也可让当前目录和所有子目录中的照片进入同一浏览序列。
- **按自己的方式看图** — 在分页、横向连续与纵向连续之间切换，调整触控区域与图像效果，回到相册继续上次阅读。

## 应用语言

在 **设置 → 应用语言** 中选择七种界面语言之一，或选择 **跟随系统**。界面和应用内提示随所选语言切换。

## 安装与校验 <a name="试用开发版"></a>

需要 Android 8.0 或更新版本。下载 APK 与同名的 `.sha256` 文件，比较 SHA‑256 后安装。稳定版可覆盖安装，测试版有独立的设置与阅读记录。

```powershell
Get-FileHash -Algorithm SHA256 .\PicBranch-2.9.apk
```

## 进一步了解 <a name="看图时卡在哪里"></a>

[使用指南](docs/usage.md) · [样片与 NASA 影像出处](docs/demo-album.md) · [提交问题](https://github.com/HuaHua-Technophile/PicBranch/issues)

<a name="从当前源码构建"></a>
<details>
<summary>从源码构建</summary>

准备 JDK 17、Android SDK Platform 35 和 Build Tools 35.0.0。

```bash
./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug
```

```powershell
.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')
```

[架构说明](docs/architecture.md) · [验证说明](docs/verification.md) · [Android CI](https://github.com/HuaHua-Technophile/PicBranch/actions/workflows/android.yml?query=branch%3Amain)

</details>
