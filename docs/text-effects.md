# 图枝文字衬托的范围和取舍

在设置首页的「界面与性能」中，直接切换「文字衬托」的阴影或描边及强度。卡片用同一句话对照明暗照片，选择即时保存，两种方式分别记住强度。资源管理器的「全局文字衬托」会定位到设置首页的同一位置。已有的资源管理器衬托设置会转到全局偏好。 [全局设置实现](../app/src/main/java/dev/picbranch/TextEffectSettings.java) · [偏好与迁移](../app/src/main/java/dev/picbranch/TextEffect.java) · [设置实拍](media/l10n/zh/text-effects.webp?v=2.21.9)

## 1. 照片上的文字

| 位置 | 范围与理由 |
| --- | --- |
| 首页的系统相册和自定义相册 | 相册缩略图上的标题、位置、张数等可见文字，以及设置里相同的缩略图示意。照片亮暗经常变化，白字配深色阴影或描边能够突出字形边界。没有封面的相册使用占位底色与主题字色。 [首页实拍](media/text-effects-home.webp) |
| 二级资源管理器 | 文件名、大小、日期、路径等在真实照片缩略图上的叠字和顶部示意采用同一效果。列表模式及放在图片下方的说明按各自实际底色处理。 [资源管理器实拍](media/explorer-caption-outline-grid.webp) |
| 看图页面 | 沉浸文字直接叠在照片上，使用白字和所选的阴影或描边，长文件夹名、文件名和路径可在一行内缩短。 [看图实拍](media/l10n/zh/reader.webp?v=2.22.2) |

照片文字使用选定档位的标称强度。末行渐隐沿用已有的可见范围，轮廓和字面一起淡出。标题、元数据和位置的排序或行数由原有设置决定。 [相册缩略图](../app/src/main/java/dev/picbranch/ShelfAlbums.java) · [首页设置示意](../app/src/main/java/dev/picbranch/HomeDisplayOptions.java) · [资源管理器叠字](../app/src/main/java/dev/picbranch/ExplorerCaption.java) · [末行绘制](../app/src/main/java/dev/picbranch/ThumbnailTitle.java)

## 2. 玻璃上的标题、导航和看图信息

| 位置 | 范围与理由 |
| --- | --- |
| 首页、设置、资源管理器 | 首页和设置的玻璃标题、首页底栏的可见栏目文字、资源管理器状态行和可点的面包屑。窗口背景变化时，按原字色选择黑或白的衬托。 |
| 看图页面 | 展开控制栏后的标题、副标题和底部页码。文字衬托加强字形对比。 [展开控制栏实拍](media/l10n/zh/reader-tools.webp?v=2.22.2) |

玻璃文字使用比照片文字更轻的边缘，避免细字周围积累过重的光晕。位置、尺寸及读屏标签仍由对应控件负责。 [共享绘制](../app/src/main/java/dev/picbranch/EffectText.java) · [首页与设置标题](../app/src/main/java/dev/picbranch/LibraryFrame.java) · [首页底栏](../app/src/main/java/dev/picbranch/HomeNavigation.java) · [路径与状态](../app/src/main/java/dev/picbranch/ExplorerChrome.java) · [看图文字](../app/src/main/java/dev/picbranch/ui/GalleryActivity.java)

## 3. 自定义背景上的列表与实色表面

| 位置 | 范围与理由 |
| --- | --- |
| 首页相册列表、二级资源管理器列表、看图历史和设置分组标题 | 设置自定义背景图时，半透明表面上的标题、路径、时间和设置分组名也使用较轻的衬托。同一路径在固定底色上依靠主题文字色维持清晰。 |
| 视频工具和实色控件 | 视频的标题、时间和速度位于画面之外。重试、错误反馈与实色卡片依靠各自的底色和前景色。媒体画布负责画面，信息由独立的界面控件呈现。 |
| 应用输入框与 Android 系统界面 | 搜索框、重命名输入框和密码框使用原生编辑样式，光标与选区由原生控件绘制。系统相册选择器、权限窗口和键盘的字色由 Android 或输入法负责。 |

玻璃和图片背景会改变文字周围的亮度。边缘衬托帮助识别字形，玻璃底和既有前景色继续提供对比。 [相册列表](../app/src/main/java/dev/picbranch/ShelfAlbums.java) · [资源管理器列表](../app/src/main/java/dev/picbranch/ExplorerRows.java) · [看图历史](../app/src/main/java/dev/picbranch/HistoryPane.java) · [视频工具](../app/src/main/java/dev/picbranch/ui/VideoActivity.java) · [Android 沉浸式界面](https://developer.android.com/design/ui/mobile/guides/layout-and-content/immersive-content) · [W3C 文字对比指引](https://www.w3.org/WAI/WCAG22/Techniques/general/G18)

## 可比较的强度

| 档位 | 照片文字阴影半径 | 描边向字形外侧延伸 |
| --- | ---: | ---: |
| 细 | 0.75 dp | 0.35 dp |
| 标准 | 1.25 dp | 0.55 dp |
| 明显 | 1.65 dp | 0.75 dp |
| 强 | 2.10 dp | 0.95 dp |

默认是 1.25 dp 标准阴影。描边较小的字时，外沿按字号同比收细。表里的外沿宽度是从字形边缘向外伸出的部分，与 Android 画笔跨越轮廓两侧的整笔宽相区分。 [效果档位](../app/src/main/java/dev/picbranch/TextEffect.java) · [Android Paint](https://developer.android.com/reference/android/graphics/Paint#setStrokeWidth(float))
