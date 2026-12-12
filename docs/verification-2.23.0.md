# 图枝 2.23.0 可视化验收

## 集成基线

- 以 2.22.3 的主线 `df704b8` 开发。对应的阅读信息和随机转场分支已按 Git 树比对。
- 集成 [多选顶栏动效 #5](https://github.com/HuaHua-Technophile/PicBranch/pull/5) 的 `03d072d` 和展示资料 `295139b`，再对齐正式合并提交 `cba8337`。保留首页排序反馈、目录扫描提示和遍历示意。实际启动验证发现首页排序按钮的构造顺序冲突，已使排序按钮先于画册面板就绪。
- 独立工作树保留原工作区未提交的内容。2.23.0 使用版本码 62，给 2.22.4 的版本码 61 留出递增顺序。

## 实现与复查范围

| 编号 | 改动 | 实现位置 |
|---|---|---|
| 01 | 七语引导和操作示意改为目标条目旁的「⋮」，使用来源真名，注明 SMB 共享根的限制 | `LibraryShelf`、`BrowseVisual` |
| 02 | 展示扫描中、未完成、取消、补读拍摄时间及复合状态，保留已读内容 | `BrowseVisual`、`HomePhotoFeed`、`ExplorerChrome` |
| 03 | 授权失效时显示锁和检查授权提示，独立于可选字段 | `ShelfAlbums` |
| 04 | 首页和二级顶栏按已应用的排序显示方向 | `MainActivity`、`LibraryShelf`、`ExplorerChrome` |
| 05 | 用图标区分编辑标题、重命名、取消添加和删除。删除确认展示目标和已知路径 | `AlbumPresentation`、`ExplorerActivity`、`GalleryActivity` |
| 06 | 已识别的 PDF、文本、音频和压缩包显示各自图标 | `ExplorerRows` |
| 07 | 看图菜单用图文标明旋转、播放或暂停、打开来源和删除 | `GalleryActivity` |
| 08 | 视频显示播放、暂停和重播三态，窄屏保留时间和读屏名称 | `VideoActivity` |
| 09 | 搜索依赖隐藏的路径字段时说明位置匹配 | `SearchQuery`、`ShelfAlbums` |
| 10 | 按原因区分空目录、未添加、没有匹配和需要重试 | `ShelfAlbums`、`HomePhotoFeed`、`ExplorerActivity` |
| 11 | 以演示目录树说明本层与遍历范围，长按范围按钮可再开 | `BrowseVisual`、`ExplorerChrome` |
| 12 | SMB 表单解释服务器、共享和起始目录，等待验证时显示状态 | `MainActivity` |
| 13 | 系统相册分别说明图片、视频的授权状态 | `LibraryShelf`、`BrowseVisual` |
| 14 | 视频开关实时联动样项，实际遍历和系统相册示例只呈现媒体 | `ExplorerDisplayOptions`、`DisplaySample` |
| 15 | 用示意区分首尾四种翻页方式 | `ReaderSettings`、`SettingsIllustrations` |
| 16 | 随机开启时画出两种后退路径 | `ReaderSettings`、`SettingsIllustrations` |
| 17 | 分页时可单次预览转场，尊重关闭动画设置 | `ReaderTransitionPreview` |
| 18 | 缩放设置显示取景范围，阅读器拖动时短显视口 | `PictureFit`、`ZoomViewportPreview`、`ZoomImage` |
| 19 | 沉浸文字用图片样例预览，复用实际单行字幕与截断 | `ReaderSettings`、`ReaderCaptionView` |
| 20 | 阅读排版图联动独立的胶片带与翻页进度开关 | `ReaderSettings`、`SettingsIllustrations` |
| 21 | 相同字样和相同内容的两行分别示意字号、间距 | `InterfaceChoicePreview` |
| 22 | 清除历史前显示日期和变更数量，确认时核对原记录快照 | `ViewingHistory`、`HistoryClearDialog` |
| 23 | 恢复默认值分成重置项与保留项，区分首页相册、全部图片和每册排序 | `SettingsPanel` |
| 24 | 看图工具内显示当前窗口色彩模式请求 | `GalleryActivity` |
| D1 | 补首页和目录的仪器回归断言，核对多选和搜索同属一行且相邻 | `BrowseSelectionDeviceTest`、`docs/media/l10n` |

三组实现交叉复检。复检后的修改包括扫描状态并存、查找实体目录时使用来源真名、删除路径提示、目录范围与视频预览的适用模式，以及保留项中的首页「全部图片」排序。SMB 表单继续使用 Android 的截图保护。

## 展示复核

D1 的首页与子目录用红米 K80 Pro 实拍。七种语言各两张，共 14 张。隔离包版本 2.23.0，非零虚拟屏为 1440 × 3200、600 dpi，系统字体缩放为 1.0。画册仅包含 Earth Atlas 公开样片。逐张核对了整图、多选按钮的位置和所用语种，README 链接指向对应原尺寸文件。

本轮还更新了目录、整册遍历、阅读器、看图工具、阅读设置、界面与性能、缩略图设置、视频条目预览与视频播放。与 D1 合计 77 张，重新合成七语横幅。逐语言比对文件校验值、可解码性、原图尺寸和 README、站点的链接。

项目规则和验收脚本允许已核实的虚拟屏测试期间，主屏焦点短暂报告为空。原窗口须在四秒内恢复。出现新主屏窗口、测试启动确认或权限提示会结束本轮操作。

## 验证结果

| 验证 | 实际执行 | 通过 | 失败 | 跳过 |
|---|---:|---:|---:|---:|
| JVM 全量 | 63 | 63 | 0 | 1 |
| SMB 独立重跑 | 1 | 1 | 0 | 0 |
| K80 Pro 专项实机 | 8 | 8 | 0 | 0 |

Gradle Wrapper 通过调试 APK、Android 测试 APK、单元测试和 Lint 检查。JVM 全量的 1 项跳过为专用 SMB 共享用例，随后在本机只读回环样本中重跑通过。实机回归覆盖视频预览草稿、阅读示意联动、首页和目录多选、字号及间距、重置影响范围和历史清除日期与快照。计划执行的专项场景均已回读结果。

完整权限组合、真实存储提供方的断线与写入、读屏和多个屏幕尺寸仍有独立回归空间。公开删除进度图继续标注为隔离演示。
