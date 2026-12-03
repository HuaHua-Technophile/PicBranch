# 图枝 PicBranch

<p align="center">
  <a href="https://huahua-technophile.github.io/PicBranch/">
    <img src="docs/media/hero.jpg" width="1200" alt="图枝 PicBranch，深绿色封面上叠放三张山林照片。">
  </a>
</p>

图枝是一个 Android 图片浏览器。可以沿文件夹逐级找图，也可以把子目录里的照片放在同一个浏览视图里，接着上一次的进度看。

[下载 2.1](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/v2.1) · [截图](#android-实机截图) · [校验](#安装与校验) · [English](README.en.md)

## Android 实机截图

<p align="center">
  <a href="docs/showcase/device-preview.jpg">
    <img src="docs/showcase/device-preview.jpg" width="1100" alt="图枝 2.1 的三张安卓实机截图，依次为画册首页、全部图片和带胶片带的查看器。">
  </a>
</p>

截图取自红米 K80 Pro 上的 PicBranch 2.1，样片来自 [NASA 影像档案](https://images.nasa.gov/)。

查看原图：[画册首页](docs/media/home.webp) · [全部图片](docs/media/gallery.webp) · [查看器](docs/media/reader.webp)

## 从画册到下一张

| 照片在哪里 | 怎么打开 |
| --- | --- |
| 手机系统相册 | 按 Android 提示授予照片访问权限，就能看到授权范围内的照片。 |
| 手机文件夹 | 在首页点右上角 **＋**，添加要看的目录。 |
| NAS 的 SMB 2/3 共享 | 同样从 **＋** 进入，添加有权访问的共享。 |

旅行照片按「年份／地点」分了好几层时，有两种看法。逐层打开目录适合直接找某一站。想把整趟照片连续看完，就在导入的目录或共享中进入「全部图片」。它改变的是浏览方式，照片仍留在原来的文件夹里。

打开图片后，可以分页、横向连续看或纵向连续看。点画面中央唤出工具，胶片带与进度条可以分别显示。有阅读记录后，长按画册，选择「继续上次阅读」。手势缩放、留白、EXIF 方向和幻灯片见 [2.1 使用指南](https://github.com/HuaHua-Technophile/PicBranch/blob/v2.1/docs/usage.md)。

## 用一个目录试试两种看法

例如 NAS 上有这样一个「山野旅行」画册：

~~~text
山野旅行/
├── 冬季/
│   ├── 雪线.webp
│   └── 湖上晨雾.webp
└── 秋季/
    └── 山谷日落.webp
~~~

- 只找某张图时，从「冬季」或「秋季」逐级进去。文件列表方便辨认目录名，缩略图方便找画面。
- 想从冬天一路翻到秋天，在画册里打开「全部图片」。三个文件仍留在原文件夹，改变的是查看顺序和入口。
- 想下次接着看，先打开过图片，再回到首页长按同一个画册，选「继续上次阅读」。点开画册本身则从目录入口进入。

如果没有给系统相册权限，可以先用手机目录或测试 SMB 共享来走这条流程。[2.1 的照片来源、工具与权限说明](https://github.com/HuaHua-Technophile/PicBranch/blob/v2.1/docs/usage.md)列出了更多操作。

## 安装与校验

需要 **Android 8.0 或更高版本**。从 [2.1 发布页](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/v2.1) 下载开发签名 APK 和对应的 SHA-256 文件。在 Windows 中，可运行以下命令，再把输出与校验文件比对：

~~~powershell
Get-FileHash -Algorithm SHA256 .\PicBranch-2.1-debug.apk
~~~

如果 Android 提示签名冲突，请先确认怎样保留已有设置和阅读记录。[2.1 发布与实机验收](https://github.com/HuaHua-Technophile/PicBranch/blob/v2.1/docs/release-2.1.md)记录了该版本的检查范围。

> 确认删除且来源允许写入时，「删除这张图片」会删除原文件。操作前请核对文件名和所在目录。

## 从当前源码构建

当前分支适合读源码和本地构建。使用已发布的 2.1 时，以[该版本的说明](https://github.com/HuaHua-Technophile/PicBranch/blob/v2.1/docs/usage.md)为准。

准备 JDK 17、Android SDK Platform 35 和 Build Tools 35.0.0，配置 JAVA_HOME 和 ANDROID_HOME。Gradle Wrapper 会使用 Gradle 8.11.1。

~~~powershell
.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')
~~~

Linux 或 macOS 执行 ./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug。Windows 脚本将 APK 放到 dist/，Gradle 的默认 APK 目录为 app/build/outputs/apk/debug/。

| 如果你想了解 | 入口 |
| --- | --- |
| 看图、目录和数据来源怎么组织 | [架构说明](docs/architecture.md) |
| 哪些行为有回归记录，如何准备 SMB 测试 | [验证记录与夹具](docs/verification.md) |
| 先看项目怎么用 | [项目主页](https://huahua-technophile.github.io/PicBranch/) |
| 报告问题 | [GitHub Issues](https://github.com/HuaHua-Technophile/PicBranch/issues) |

