<p align="center">
  <a href="https://huahua-technophile.github.io/PicBranch/">
    <img src="docs/media/hero.jpg" alt="图枝 PicBranch · Android 本地文件夹与 SMB 递归看图" width="1280">
  </a>
</p>

<h1 align="center">图枝 PicBranch</h1>

<p align="center"><strong>一款为多层文件夹而做的 Android 图片浏览器。</strong></p>
<p align="center">浏览手机相册、本地文件夹和 NAS 的 SMB 2/3 共享。按目录找图，也能把各级子目录里的图片铺在一起，接着看下去。</p>
<p align="center">
  <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/tag/v2.1">下载 2.1</a> ·
  <a href="https://huahua-technophile.github.io/PicBranch/">项目主页</a> ·
  <a href="#android-实机截图">实机截图</a> ·
  <a href="README.en.md">English</a>
</p>
<p align="center"><code>Android 8.0+</code> · <code>手机与平板</code> · <code>本地 / SMB 2 / SMB 3</code></p>

## 为什么用图枝

手机里的一组照片、硬盘里按年份整理的作品、NAS 上按主题分好的画册，都可以继续沿用原来的目录。想找某张图时逐级浏览，想从头看完整个画册时点「全部图片」，打开一张就能跨目录继续翻页。

| 功能 | 可以怎么用 |
| --- | --- |
| **系统相册、本地文件夹、SMB** | 浏览 Android 授权可见的相册，或添加本地目录与 NAS 共享。 |
| **目录浏览与递归平铺** | 缩略图和列表都能逐级进入子目录。对导入的文件夹或共享，点「全部图片」展开整棵目录树。 |
| **沉浸阅读** | 支持分页、横向与纵向连续浏览、随机看图、幻灯片。胶片带和进度条可分别显示，唤出工具时图像保持原位。 |
| **画册与阅读进度** | 首页可切换封面网格和位置索引。保留阅读进度后，可从画册菜单选择「继续上次阅读」。 |
| **画面显示** | 支持手势缩放、EXIF 方向、自定义留白和基础调色。宽色域与 Ultra HDR 效果取决于图片和设备。 |

## Android 实机截图

<table>
  <thead><tr><th>画册首页</th><th>递归「全部图片」</th><th>查看器与胶片带</th></tr></thead>
  <tbody><tr>
    <td><a href="docs/media/home.webp"><img src="docs/media/home.webp" width="280" alt="图枝 Android 画册首页，展示系统相册和导入的本地画册"></a></td>
    <td><a href="docs/media/gallery.webp"><img src="docs/media/gallery.webp" width="280" alt="图枝将各级子目录图片汇总到全部图片缩略图网格"></a></td>
    <td><a href="docs/media/reader.webp"><img src="docs/media/reader.webp" width="280" alt="图枝沉浸式查看器，展示图片、底部胶片带和进度条"></a></td>
  </tr></tbody>
</table>

截图采集自红米 K80 Pro 上运行的 PicBranch 2.1，样片来自 [NASA 影像档案](https://images.nasa.gov/)。

> **图枝正高速迭代中。** 界面、性能和操作体验会越来越好，这组实机图记录的是 2.1 的当前状态。

## 下载与开始使用

1. 打开 [GitHub Releases](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/v2.1)，下载并安装 **PicBranch-2.1-debug.apk**。需要 Android 8.0 或更高版本。
2. 打开图枝，授予照片访问权限即可浏览系统相册。也可以按右上角的 **＋** 添加本地文件夹或 SMB 共享。
3. 进入画册，从目录找图，或点 **全部图片** 平铺整个目录。点开一张图片开始浏览，轻点画面中央可唤出工具。

2.1 APK 使用开发签名。若系统提示签名冲突，请先确认是否需要保留已安装版本的设置和阅读记录。

> 「删除这张图片」会删除来源中的原文件。使用删除功能前，请核对文件名和来源。

## 从源码构建

安装 JDK 17、Android SDK Platform 35 和 Build Tools 35.0.0，配置 `JAVA_HOME` 与 `ANDROID_HOME`。Gradle Wrapper 会使用 Gradle 8.11.1。

```powershell
.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')
```

在 Linux 或 macOS 上，使用 `./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug`。Windows 安装包位于 `dist/`，Gradle 默认 APK 路径为 `app/build/outputs/apk/debug/`。

[详细使用指南](docs/usage.md) · [2.1 功能与验收](docs/release-2.1.md) · [架构](docs/architecture.md) · [测试与 SMB 夹具](docs/verification.md) · [反馈问题](https://github.com/HuaHua-Technophile/PicBranch/issues)
