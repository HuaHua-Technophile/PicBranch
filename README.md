<p align="center">
  <a href="https://huahua-technophile.github.io/PicBranch/"><img src="docs/media/hero-2.9.webp" width="1200" alt="图枝 PicBranch 宽幅横幅，右侧为 2.9 遍历结果和带胶片带的看图实拍"></a>
</p>

<p align="center">
  <strong>简体中文</strong> · <a href="README.en.md" lang="en">English</a> · <a href="README.es.md" lang="es">Español</a> · <a href="README.pt.md" lang="pt">Português</a> · <a href="README.fr.md" lang="fr">Français</a> · <a href="README.ja.md" lang="ja">日本語</a> · <a href="README.ru.md" lang="ru">Русский</a>
</p>

<h1 align="center"><a name="图枝-picbranch"></a>🖼️ 图枝 PicBranch</h1>

<p align="center">
  <strong>遍历文件夹，跨目录连续翻看照片。</strong><br>
  图枝是一款 Android 图片浏览器，可把当前文件夹和所有子文件夹中的照片汇入同一视图。
</p>

<p align="center">
  <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev"><strong>下载最新版（测试版）</strong></a> · <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/latest">下载稳定版</a><br>
  <a href="#跨文件夹看图">跨文件夹看图</a> · <a href="#android-实机截图">实机截图</a> · <a href="#应用语言">应用语言</a> · <a href="#浏览与设置参考">浏览与设置参考</a> · <a href="#安装与校验">安装与校验</a><br>
  <a href="https://huahua-technophile.github.io/PicBranch/">项目主页</a> · <a href="docs/release-2.12.md">2.12 更新日志</a>
</p>

**图枝是一款 Android 图片浏览器。** 从手机文件夹或 NAS 的 SMB 共享打开照片，既可按文件夹逐层找图，也可把当前目录及其子目录连起来翻看。浏览系统相册时也可继续上次阅读。

<a name="用一个目录试试两种看法"></a>
<a name="跨文件夹看图"></a>

## 🧭 跨文件夹看图 <a name="从相册到下一张"></a>

从「自定义相册」顶栏的加号导入 Earth Atlas 或自己的图片目录。为复现实拍顺序，在资源管理器中按「名称」升序排列。

### 遍历子文件夹

在画册根目录点返回按钮旁的叠图图标，九张图会进入同一遍历列表。先打开 `03 Mountains` 再点遍历，范围就是该目录和它下面的 `Glaciers`，共三张照片。 [当前中文版的根目录遍历实拍](docs/media/l10n/zh/explorer.webp) · [早期根目录遍历](docs/media/atlas-traverse.webp) · [山脉子树遍历](docs/media/atlas-subtree.webp)

### 同一层的不同文件夹

在根目录遍历中打开 `01 Lakes` 里的贝加尔湖照片，往下一张翻，即可看到 `02 Dunes` 里的纳米布沙丘。

| 01 Lakes · 贝加尔湖 | 02 Dunes · 纳米布沙丘 |
| --- | --- |
| [<img src="docs/media/atlas-sibling-lake.webp" width="245" alt="查看器显示 01 Lakes 文件夹里的 Lake Baikal">](docs/media/atlas-sibling-lake.webp) | [<img src="docs/media/atlas-sibling-dunes.webp" width="245" alt="下一张来自同层的 02 Dunes 文件夹，画面是纳米布沙丘">](docs/media/atlas-sibling-dunes.webp) |

### 不同层的文件夹

在 `03 Mountains` 的遍历列表中打开喜马拉雅照片，往下一张翻，即可看到下一级 `Glaciers` 里的马拉斯皮纳冰川。两张实拍的底部路径显示了层级变化。

| 03 Mountains · 喜马拉雅 | 03 Mountains / Glaciers · 马拉斯皮纳冰川 |
| --- | --- |
| [<img src="docs/media/atlas-depth-mountains.webp" width="245" alt="查看器显示 03 Mountains 文件夹里的 Himalayas">](docs/media/atlas-depth-mountains.webp) | [<img src="docs/media/atlas-depth-glacier.webp" width="245" alt="下一张来自 03 Mountains 下一级的 Glaciers 文件夹，画面是马拉斯皮纳冰川">](docs/media/atlas-depth-glacier.webp) |

下次打开同一画册时，长按画册可选择「继续上次阅读」。 [使用指南](docs/usage.md)

<a name="android-实机截图"></a>
<a name="-android-实机截图"></a>

## 📱 实机截图 <a name="实机截图"></a>

<p align="center">
  <a href="docs/media/l10n/zh/explorer.webp"><img src="docs/media/l10n/zh/explorer.webp" width="480" alt="图枝 2.9 从 Earth Atlas 根目录遍历九张照片，每张缩略图都标有来源目录"></a>
</p>

<p align="center">
  <strong>遍历结果</strong> · 图枝 2.9 · <a href="docs/media/l10n/zh/explorer.webp">查看原图（1440 × 3200）</a><br>
  从 Earth Atlas 根目录遍历的九张照片，每张缩略图都标有来源目录。
</p>

<p align="center">
  <a href="docs/media/l10n/zh/library.webp"><img src="docs/media/l10n/zh/library.webp" width="31%" alt="自定义相册中的样片画册"></a>
  <a href="docs/media/l10n/zh/reader.webp"><img src="docs/media/l10n/zh/reader.webp" width="31%" alt="打开样片的看图界面"></a>
</p>

以下是红米 K80 Pro 的浅色实拍。「Earth Atlas」画册包含九张不同的 NASA 影像，分布在湖泊、沙丘、山脉和轨道观测目录。点开截图可查看原尺寸。 [样片目录和出处](docs/demo-album.md) · [设置页实拍](docs/media/l10n/zh/settings.webp) · [应用语言页实拍](docs/media/l10n/zh/language.webp)

<details>
<summary>Earth Atlas 的三种浏览范围（早期实拍）</summary>

| 按文件夹 | 从根目录遍历 | 在子文件夹内遍历 |
| --- | --- | --- |
| [<img src="docs/media/atlas-folders.webp" width="245" alt="Earth Atlas 根目录中的湖泊、沙丘、山脉与轨道观测文件夹">](docs/media/atlas-folders.webp) | [<img src="docs/media/atlas-traverse.webp" width="245" alt="从 Earth Atlas 根目录遍历，九张不同的照片出现在同一视图">](docs/media/atlas-traverse.webp) | [<img src="docs/media/atlas-subtree.webp" width="245" alt="遍历 Mountains 子树，包含喜马拉雅和冰川文件夹中的照片">](docs/media/atlas-subtree.webp) |

</details>

<a name="从画册到下一张"></a>

## 🗂️ 从画册到下一张

| 照片在哪里 | 怎么打开 |
| --- | --- |
| 手机系统相册 | 未授权时，点页面中央的「允许读取系统相册」。按 Android 提示授权后，即可浏览允许访问的照片。[授权入口](docs/media/system-album-permission.webp) |
| 手机文件夹 | 在「自定义相册」顶栏点 **＋**，添加要看的目录。 |
| NAS 的 SMB 2/3 共享 | 同样从「自定义相册」的 **＋** 进入，添加有权访问的共享。 |

按文件夹打开图片时，查看器使用当前文件夹和排序。想在多个文件夹之间翻页，在它们共同的上级点「遍历图片」，再打开其中一张。

打开图片后，可以分页、横向连续看或纵向连续看。点「工具」唤出工具栏，再用顶栏箭头收起，胶片带和进度条可分别显示。读取失败可在画面中央重试。手动选图后，幻灯片等画面稳定再开始本张的完整间隔。有阅读记录后，长按画册，选择「继续上次阅读」。[使用指南](docs/usage.md) · [看图工具](docs/media/reader.webp) · [失败重试](docs/media/reader-retry.webp)

<a name="应用语言"></a>

## 🌐 应用语言

滚动到「设置」底部的 **应用语言**，点选 **系统**，或直接选择简体中文、English、Español、Português、Français、日本語或 Русский。界面、操作提示和应用内错误信息会使用所选语言。Android 13 及以上也支持在系统中打开图枝的应用详情并选择语言。

早期语言设置示例：[英语界面](docs/media/language-en.webp) · [日语界面](docs/media/language-ja.webp)

## 🎛️ 浏览与设置参考 <a name="浏览与设置参考"></a>

<details>
<summary>首页、资源管理器和其他设置的参考截图</summary>

### 首页和看图历史参考

[系统相册](docs/media/system.webp) · [自定义相册](docs/media/home.webp) · [看图历史](docs/media/history.webp)

- 首页画册和画册内图片默认按拍摄时间从新到旧排列。缺少拍摄时间时使用文件修改时间。系统相册和自定义相册分别记住排序。
- 系统相册和自定义相册的列表把封面放在每行开头。紧凑、标准、宽松调整列表的字号、行高和图文间距。网格间距由单独的选项控制。默认显示相册名称和数量，位置、最新影像时间、最近修改及阅读进度可按需勾选。「来源」仅用于自定义相册列表，可识别本地文件夹、SMB 共享和从系统文件选择器导入的 DAVx⁵ WebDAV 挂载。
- 在「系统相册 / 自定义相册」中，列表和缩略图卡片分别记住勾选的字段和拖拽后的顺序，名称也可移动。
- 首页和资源管理器在显示设置顶部用图标切换「缩略图」和「详细信息」。缩略图示意跟随网格列数、比例与间距，列表示意跟随显示密度。两级各自保存缩略图与列表的名称、详情字号，共四套。[系统相册 / 自定义相册](docs/media/thumbnail-options-home.webp) · [二级资源管理器](docs/media/explorer-settings.webp) · [资源管理器列表设置](docs/media/explorer-font-presets.webp)
- 在可拖拽的名称字段内直接点「1 行」「2 行」或「3 行」。两级分别保存，默认 1 行。超长名称在最后一行末尾渐隐。[首页字段](docs/media/home-list-fields.webp) · [资源管理器字段](docs/media/explorer-field-order.webp)
- 首页封面切到「等比完整显示」时，留白默认使用「自动取色」。手动选择的填充方式会保留。「透出背景」可让留白显示应用主题背景或自定义壁纸。[留白选项](docs/media/home-fill-options.webp) · [透明留白实拍](docs/media/home-transparent-fill.webp)
- 在自定义相册顶栏点加号可添加本地文件夹或 SMB 共享。长按画册可编辑标题、更换封面或管理显示。
- 看图历史支持按图查看、按相册分组和按时段清除记录。点按或横滑切换页面时，顶栏和底栏各自过渡，应用内玻璃弹窗共用进退场动效。
- 设置面板可恢复自己的默认视图。二级资源管理器的显示草稿在旋转后继续编辑，点击「应用」才保存。应用级恢复保留已导入相册、逐册排序、封面和阅读记录。[全局恢复确认](docs/media/settings-reset.webp) · [阅读与导航](docs/media/reader-settings.webp) · [渲染设置](docs/media/render-settings.webp) · [图像调整](docs/media/image-adjustments.webp)
- 阅读单击、双击选项显示实际触控范围。图像调整并排预览原图与当前效果，渲染设置提供透明区色样和初始位置九宫格。[触控示意实机图](docs/media/reader-tap-zones.webp)
- 分页转场、随机后退、透明区域、基础滤镜和缩放采样的标题与选项在同一行。界面较窄时可横向滑动。
- 主题在同一横排切换「跟随系统」「亮色」「暗色」「黑色」。主题色提供七种固定色及系统动态色，软件字体可在同一行切换和导入。「界面与性能」可选择全局间距及软件字号。阅读排版、翻页行为、滤镜和采样可在各自面板直接点选。选择「自定义」留白后显示颜色输入。[主题与背景](docs/media/settings-appearance.webp) · [全局间距与字号](docs/media/settings-interface-profiles.webp) · [自定义颜色](docs/media/render-custom-color.webp)

[系统相册排序](docs/media/home-album-sort.webp) · [自定义相册排序](docs/media/home-custom-sort.webp) · [选择清除历史时段](docs/media/history-clear.webp) · [设置](docs/media/settings.webp) · [自定义背景与玻璃栏](docs/media/glass-wallpaper.webp)

应用日期使用两位年份。[历史自定义日期范围实机图](docs/media/history-date-picker.webp)

「浏览」中，房子图标对应「系统相册 / 自定义相册」，文件夹图标对应「二级资源管理器」。点标题打开显示设置，下方可直接切换视图。图示随网格列数与列表密度更新。「跟随」「横屏」「竖屏」仍在屏幕方向的一行内。 [浏览设置实机图](docs/media/settings.webp)

[系统相册列表](docs/media/home-list-system.webp) · [自定义相册列表](docs/media/home-list-custom.webp) · [列表字段](docs/media/home-list-fields.webp) · [三档密度实机对比](docs/media/display-density.webp)

系统相册、自定义相册、看图历史、设置都可从顶栏搜索。设置搜索可查面板、分组、具体选项及其预设值。结果显示路径和当前值，独立开关可直接调整，预览、排序和调色会定位到原控件。

[系统相册搜索](docs/media/search-system.webp) · [自定义相册搜索](docs/media/search-custom.webp) · [看图历史搜索](docs/media/search-history.webp) · [设置搜索](docs/media/search-settings.webp)

基础滤镜和缩放采样可在搜索结果直接切换。幻灯片间隔、分隔符、自定义模板和 RGB 颜色的编辑行支持直接应用与键盘提交。 [搜索直选](docs/media/search-settings-render.webp) · [阅读编辑行](docs/media/reader-editors.webp)

### 资源管理器选项参考

| 文件夹缩略图 | 详情列表 | 遍历媒体 |
| --- | --- | --- |
| [<img src="docs/media/explorer.webp" width="250" alt="画册根目录展示文件夹、视频和文档">](docs/media/explorer.webp) | [<img src="docs/media/explorer-details.webp" width="250" alt="根目录的文件详情列表">](docs/media/explorer-details.webp) | [<img src="docs/media/explorer-media.webp" width="250" alt="遍历媒体结果示例，已显示来源目录">](docs/media/explorer-media.webp) |

画册根目录收起路径栏。进入子目录后，可点纯文字路径中的上级目录直接跳转。自定义相册里，点顶栏返回按钮旁的叠图图标可遍历当前文件夹和子目录。再点高亮的文件夹图标即可回切。文件夹页显示已获授权的各类文件，详情和缩略图都可选择显示字段，文件名与详情字号独立可调。资源管理器默认三列，名称 13 sp、详情 10 sp，图内文字只加阴影。在「二级资源管理器」的缩略图模式关闭「文字叠在缩略图上」，文字即显示在图下。普通文件可点开详情，视频可直接播放并切换 0.5× 到 2×。在「二级资源管理器」开启「画册显示视频」后，遍历也会列出视频。

资源管理器顶栏可按文件名查找。文件夹视图搜当前层，遍历视图搜当前子树中正在展示的媒体。两级显示设置共用「网格列数」「缩略图宽高比」和「网格间距与边距」。间距有无（1 px）、极窄（2 dp）、较窄（4 dp）和标准（8 dp），首页默认标准，资源管理器默认无。手动选择间距后会保留该选择。

两级展示字段共用勾选和排序控件。资源管理器的「文件名」和「扩展名」可以整组拖拽，默认排在详情末尾。扩展名默认关闭，开启后接在文件名后面。视频缩略图右上角有「视频」标签。设置面板固定显示缩略图示意和当前字段顺序，勾选、拖拽或切换叠字位置时即时更新。点「应用」后，列表和网格各自采用对应模式的字段设置。[资源管理器字段实机图](docs/media/explorer-field-order.webp)

间距同时控制缩略图之间的缝和页面两侧留白。「无」让最外列贴住屏幕安全区，图与图之间保留 1 px。资源管理器和看图索引采用悬浮玻璃顶栏，内容滚动时从栏下经过。资源管理器的搜索按钮与其他操作等距，按压有缩放与波纹反馈。[首页无边距](docs/media/home-edge-to-edge.webp) · [资源管理器浮层](docs/media/explorer-floating.webp) · [搜索态](docs/media/floating-search.webp) · [看图索引浮层](docs/media/gallery-floating.webp)

[子目录](docs/media/explorer-folder.webp) · [资源管理器搜索](docs/media/search-explorer.webp) · [相册首页显示示例](docs/media/thumbnail-options-home.webp) · [2:3 缩略图](docs/media/explorer-portrait.webp) · [视频播放](docs/media/video.webp) · [改版说明与验收](docs/explorer-redesign.md)

[四档间距实机对比](docs/media/thumbnail-spacing.webp) · [缩略图文字预览](docs/media/explorer-settings.webp) · [网格和列表图示](docs/media/settings.webp) · [默认缩放图示](docs/media/settings-zoom.webp) · [阅读排版图示](docs/media/settings-reader-flow.webp)

[相近页面共用组件走查](docs/explorer-redesign.md#相近页面走查)

</details>

<a name="安装与校验"></a>

## 📦 安装与校验

需要 **Android 8.0 或更高版本**。在所选版本的发布页下载 APK 和同名的 `.sha256` 文件。Windows 可用 `Get-FileHash` 校验。以下示例使用稳定版 2.12 的文件名，校验测试版时请换成下载的 APK 文件名。

~~~powershell
Get-FileHash -Algorithm SHA256 .\PicBranch-2.12.apk
~~~

稳定版 2.12 沿用既有的发布签名，可覆盖安装。测试版以「图枝测试版」独立安装，使用独立的设置和记录。[2.12 更新说明](docs/release-2.12.md) · [样片目录与出处](docs/demo-album.md)

> 「删除这张图片」删除来源中的原文件。系统相册在 Android 11 及以上由系统确认一次。本地文件夹或 SMB 由图枝确认一次。操作前请核对文件名和所在目录。

<a name="看图时卡在哪里"></a>

## 🔎 看图时卡在哪里

| 遇到的情况 | 从哪里查起 |
| --- | --- |
| 系统相册只看到一部分照片 | 检查 Android 授予图枝的相册权限。也可以先添加有权访问的文件夹。 |
| 从目录打开只能看当前层 | 打开画册根目录，选择「遍历图片」。 |
| 想接着上一次看 | 先打开过画册里的图片，再长按画册，选择「继续上次阅读」。 |
| 界面文字和截图不同 | 在「设置 → 应用语言」选择截图中的语言。反馈问题时请附上版本号、来源类型和复现步骤。 |

<a name="试用开发版"></a>

## 🧪 试用开发版

每次推送到 `main` 并通过编译、单元测试和 Lint 后，会更新「滚动测试版」。版本名带有提交短编号，可在构建记录中核对。稳定版通过 `v` 版本标签发布。[Android CI](https://github.com/HuaHua-Technophile/PicBranch/actions/workflows/android.yml?query=branch%3Amain)

<a name="从当前源码构建"></a>

## 🛠️ 从当前源码构建

准备 JDK 17、Android SDK Platform 35 和 Build Tools 35.0.0，配置 JAVA_HOME 和 ANDROID_HOME。Gradle Wrapper 会使用 Gradle 8.11.1。

~~~powershell
.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')
~~~

Linux 或 macOS 执行 `./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug`。Windows 脚本将 APK 放到 `dist/`，Gradle 使用 `PICBRANCH_BUILD_DIR` 指定的输出目录，默认位于系统临时目录。


| 如果你想了解 | 入口 |
| --- | --- |
| 看图、目录和数据来源怎么组织 | [架构说明](docs/architecture.md) |
| 哪些行为有回归记录，如何准备 SMB 测试 | [验证记录与夹具](docs/verification.md) |
| 2026 年 12 月的视觉、性能与缺陷修正 | [两轮审计与验收](docs/audit-20261203.md) |
| 二级资源管理器、文件详情和视频 | [参考拆解、实现与验收](docs/explorer-redesign.md) |
| 先看项目怎么用 | [项目主页](https://huahua-technophile.github.io/PicBranch/) |
| 报告问题 | [GitHub Issues](https://github.com/HuaHua-Technophile/PicBranch/issues) |
