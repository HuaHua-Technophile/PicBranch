# 图枝与四款 Android 图库、文件浏览器的对照

**优先试「目录索引」和「满幅画廊」。** 图枝 1.0 已能把不同文件夹的两张「同名.jpg」放进同一网格，也能横滑从一张切到另一张。两张图的标题和网格标签都是「同名.jpg」。目录索引直接解决辨认来源的问题，满幅画廊则可用现有翻页与缩放能力，让照片占据更多屏幕。平板上单独验证「双栏工作台」最有价值。[图枝验收记录](verification.md) · [图库界面源码](../app/src/main/java/dev/picbranch/ui/GalleryActivity.java)

## 竞品各解决了什么

核对日期为 2026-11-30。以下依据项目维护者的文档、资源文件和 Google 官方帮助。竞品没有在图枝的测试设备、SMB 共享上运行，表格只比较可查证的功能。

| 产品 | 能核实的设计 | 对图枝的启发 |
| --- | --- | --- |
| Aves | 可用双指调整缩略图大小，根据筛选条件生成动态相册。其 FAQ 专门区分 EXIF 日期、文件创建日期和修改日期。 | 浏览数千张图时可先调密度，知道文件名时再搜索。日期筛选应向用户说明字段含义。[Aves 官方 FAQ](https://github.com/deckerst/aves/wiki/FAQ) |
| Fossify Gallery | 设置包含方形裁剪、缩略图间距、全屏黑底、自动隐藏系统栏、扩展详情。媒体可按文件夹、修改日期或拍摄日期分组。 | 沉浸看图、紧凑网格和显示详情可以独立控制。按拍摄日期与按修改日期是两种不同的浏览方式。[官方设置与分组资源](https://github.com/FossifyOrg/Gallery/blob/main/app/src/main/res/values/strings.xml) |
| Google 相册 | Android 端从「合集 → 在此设备上」查找设备文件夹。网格可显示日期，在照片详情中可查来源。 | 平铺网格保留全部文件，详情提供所属目录。源目录和日期可以帮助定位，用户无需先建相册。[设备文件夹帮助](https://support.google.com/photos/answer/9343965?hl=zh-Hans) · [照片视图与来源帮助](https://support.google.com/photos/answer/14169846?co=GENIE.Platform%3DAndroid&hl=zh-Hans) |
| Material Files | 支持访问 SMB 等 NAS 服务，路径栏可点选上级目录。发布记录列出网格、配合排序的快滚提示及横屏平板列数修复。 | 想核对 NAS 上的文件时，路径是重要线索。在递归网格内显示相对路径，仍可沿当前结果继续翻页。[项目中文说明](https://github.com/zhanghai/MaterialFiles/blob/master/README_zh-CN.md) · [官方发布记录](https://github.com/zhanghai/MaterialFiles/releases) |

## 图枝 1.0 的功能差距

| 状态 | 用户任务 | 当前实现与下一步 |
| --- | --- | --- |
| 已具备 | 打开本地或 SMB 目录，连续看完各层图片 | 持久只读目录授权、SMB 起始目录、递归发现、独立文件身份、同序翻页均已实现。本地和 SMB 各逐路径核对过同一份 192 图清单。五款设计共用这条浏览路径。[数据源](../app/src/main/java/dev/picbranch/source/Sources.java) · [验收记录](verification.md) |
| 已具备 | 边扫描边看，取消后重开 | 首批图片可先显示。整源失联或撤销授权时保留旧索引和已缓存预览，显示扫描不完整。重新取得访问条件后可刷新。五款设计均需保留可见的状态和重试入口。[扫描状态](../app/src/main/java/dev/picbranch/Catalog.java) · [离线测试](../app/src/androidTest/java/dev/picbranch/ui/OfflineAlbumTest.java) |
| 部分具备 | 辨认同名文件并查看详情 | 能区分文件 ID，索引保存名称、MIME、大小与修改时间。当前查看器显示文件名、来源标题和页码，缺少每张图片的所属目录与详情面板。优先补相对目录。SMB ID 可提供相对路径，通用 SAF 目录需在遍历时累计显示名并保存，系统文档 ID 应视作不透明标识。[条目模型](../app/src/main/java/dev/picbranch/core/Entry.java) · [Android 文档 ID 定义](https://developer.android.com/reference/android/provider/DocumentsContract.Document#COLUMN_DOCUMENT_ID) |
| 部分具备 | 沉浸看图、选择网格密度 | 查看器已有深色背景、双指与双击缩放、横滑、上下张按钮和旋转恢复。顶部和底部控件常驻。网格会随宽度调列，缺少手动密度切换。优先试轻点收起控件，密度开关可在选片场景试用。[图库界面](../app/src/main/java/dev/picbranch/ui/GalleryActivity.java) · [手势实现](../app/src/main/java/dev/picbranch/ui/ZoomImage.java) |
| 部分具备 | 在平板持续选片 | 当前宽屏增加网格列数，有选中项和位置恢复。缺少网格与所选大图并排的界面。宽窗适合同时展示，窗口变窄后可按选中 ID 回到单栏。[宽屏验收](verification.md) · [Android 列表与详情布局](https://developer.android.com/develop/ui/views/layout/canonical-layouts) |
| 缺失 | 按名称检索，按目录、日期筛选或排序 | 当前按索引中的发现顺序显示，未提供检索、分组和排序入口。建议先做文件名检索，沿用同一结果顺序进入查看器。按日期浏览另需确定未知日期分组、稳定次序与页码恢复。[索引与分页](../app/src/main/java/dev/picbranch/index/Index.java) |
| 缺失 | 按真实拍摄时间回顾照片 | 当前仅记录文件修改时间。临时复制、导出或 NAS 迁移均可能让修改日期偏离拍摄日期。时间轴若使用现有字段应清楚标为「修改日期」。拍摄日期与可选相机参数须待只读元数据提取后提供。[字段模型](../app/src/main/java/dev/picbranch/core/Entry.java) · [Aves 对日期来源的说明](https://github.com/deckerst/aves/wiki/FAQ#whats-in-a-date) |
| 缺失 | 标记收藏、幻灯播放 | 两项都可在应用本地实现，适合验证选片和展示需求后再排期。收藏应以来源与文件 ID 标记，避免同名文件互相影响。原图编辑、删除、云备份及 WebDAV 均在本轮范围之外。[Fossify 的收藏与幻灯设置](https://github.com/FossifyOrg/Gallery/blob/main/app/src/main/res/values/strings.xml) |

## 五个方案分别怎么选

| 方案 | 适合谁、为什么 | 评审时实际完成的任务 |
| --- | --- | --- |
| **目录索引 · 优先** | 适合从 NAS 多层项目目录找图。把所属目录放在文件名附近，同名时仍能辨认。 | 在含 `a/同名.jpg` 和 `b/同名.jpg` 的网格里先选中指定来源，再横滑到另一张，核对路径随翻页更新。 |
| **满幅画廊 · 优先** | 适合顺序欣赏照片。参考 Fossify 的全屏控件，用按需显示的导航腾出画面。断线或有图读不出时仍需能恢复操作。 | 单手翻三张、双指放大、收起并唤回控件，再返回网格，核对返回位置。 |
| **双栏工作台 · 宽窗优先** | 适合平板横屏或折叠屏展开后连续选片。左侧保留可选列表，右侧查看大图与文件信息，可以减少往返。 | 连续选三张，在所选图片上缩放，再缩窄窗口，核对当前图片与左侧选中项一致。 |
| **接触印样 · 大图库候选** | 适合从多张相近照片里挑一张。Aves 的密度调节和 Fossify 的间距设置都有直接依据。图上编号是本方案对选片任务的设计推断。 | 在高密度网格定位指定序号，打开后核对同一张图。刷新删图后序号可变化，应按文件 ID 恢复选择。 |
| **拍摄手记 · 待拍摄日期可读** | 适合已经记得拍摄日、忘记文件名的人。Google 相册的网格日期和 Aves 的日期区分提供了参考。样稿可用明确标注的示例日期。 | 混入一张曾被复制的旧照片和一张无日期照片，检查分组标题能否解释它们出现的位置。切换日期后横滑应与网格一致。 |

下一轮若只安排两项实现，建议选**每张图的相对目录与基本详情**、**查看器控件的收起与唤回**。前者消除递归平铺后的来源歧义，后者直接改善现有浏览流程。文件名检索、可调密度和宽屏双栏再用同一份大目录样本比较找图时间及误选次数。上述优先级属于产品判断，仍需用实际任务验证。
