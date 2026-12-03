<p align="center">
  <a href="https://huahua-technophile.github.io/PicBranch/">
    <img src="docs/media/hero.jpg" alt="图枝 PicBranch · Android 本地文件夹与 SMB 递归看图" width="1280">
  </a>
</p>

# 图枝 PicBranch

图枝是一个 Android 图片浏览器。它能打开系统相册、手机上的文件夹，也能连接 NAS 的 SMB 2/3 共享。

比如，旅行照片按「年份／地点」分了好几层。你可以逐层找到布拉格那一册，也可以打开上一级目录，点「全部图片」，从这一站接着翻到下一站。照片继续留在原来的目录里。

[下载 Android APK 2.1](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/v2.1) · [项目主页](https://huahua-technophile.github.io/PicBranch/) · [实机截图](#android-实机截图) · [English](README.en.md)

## Android 实机截图

<p align="center">
  <a href="docs/media/home.webp"><img src="docs/media/home.webp" width="230" alt="画册首页，分别展示系统相册与自己导入的相册"></a>
  <a href="docs/media/gallery.webp"><img src="docs/media/gallery.webp" width="230" alt="资源管理器中的全部图片，把子目录中的图片汇总到同一组缩略图"></a>
  <a href="docs/media/reader.webp"><img src="docs/media/reader.webp" width="230" alt="全屏查看器底部显示胶片带和进度条"></a>
</p>

依次为画册首页、「全部图片」和看图工具。点击图片可放大。截图来自红米 K80 Pro 上运行的 PicBranch 2.1，样片来自 [NASA 影像档案](https://images.nasa.gov/)。

## 从画册到下一张

1. **选画册。** 按 Android 提示授权，即可打开系统相册。添加文件夹或 SMB 共享时，在首页点右上角的 **＋**。
2. **找图或翻全册。** 资源管理器可以切换缩略图和列表，逐层打开文件夹。对导入的文件夹或共享，点「全部图片」可把子目录汇总成一册。
3. **接着看。** 查看器支持分页、横向与纵向连续浏览。轻点画面中央可唤出工具，胶片带和进度条可以分别显示。有阅读记录后，长按画册，从菜单选择「继续上次阅读」。

默认点开画册会回到目录入口。如果常从上次的位置开始，用画册菜单续读即可。手势缩放、EXIF 方向、幻灯片和图像显示设置见 [2.1 使用指南](https://github.com/HuaHua-Technophile/PicBranch/blob/v2.1/docs/usage.md)。

## 安装与校验

需要 **Android 8.0 或更高版本**。在 [GitHub Releases](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/v2.1) 下载 PicBranch 2.1 的开发签名 APK 和同名的 SHA-256 校验文件。Windows 下可运行以下命令，将输出与校验文件比对。

~~~powershell
Get-FileHash -Algorithm SHA256 .\PicBranch-2.1-debug.apk
~~~

如果系统提示签名冲突，请先确认当前安装的设置和阅读记录如何保留，再决定是否安装。[2.1 发布与实机验收](https://github.com/HuaHua-Technophile/PicBranch/blob/v2.1/docs/release-2.1.md)

> 「删除这张图片」会删除来源中的原文件。操作前请核对文件名和所在目录。

## 从当前源码构建

准备 JDK 17、Android SDK Platform 35 和 Build Tools 35.0.0。配置 `JAVA_HOME` 和 `ANDROID_HOME`，在项目根目录运行以下命令，Gradle Wrapper 会使用 Gradle 8.11.1。

~~~powershell
.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')
~~~

Linux 或 macOS 使用 `./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug`。Windows 脚本把安装包放到 `dist/`，Gradle 默认 APK 路径为 `app/build/outputs/apk/debug/`。

[架构说明](docs/architecture.md) · [测试与 SMB 夹具](docs/verification.md) · [反馈问题](https://github.com/HuaHua-Technophile/PicBranch/issues)
