# 图枝 2.42.0 看图交互评审

[打开 14 款应用交互对照页](gallery-study.html) · [合并请求 #60](https://github.com/HuaHua-Technophile/PicBranch/pull/60) · [本轮代码](https://github.com/HuaHua-Technophile/PicBranch/commit/cdb645667a7e323e222e5a98f8557c71cb570196)

先试第 6 款和第 13 款。前者演示从一张拖到另一张时选区怎样变化，后者演示看完拍摄信息后怎样留在原图。对照页中的 14 款都可点击，显示的是我们用模拟样片重做的操作，细节与原版有差异。“查看依据”可打开各自的参考资料。

## 交互取舍

**挑一排连拍照片。** 以前进入多选后还要逐张点。现在从未选照片横拖，经过的连续照片和视频会预先打勾。手指往回拖，超出范围的项目恢复原状。松手后提交整段选择，顶栏只更新一次。从已选项起拖则反向取消。先横拖再换行，直接上下滑仍滚动列表。

**放大看细节和查看照片信息。** 两个动作都可能从向上滑开始。使用分页阅读时，等照片加载完并完整显示，再从画面中间上滑。放大后仍可拖动画面。长按、双击和底边手势不打开详情。原信息按钮保留，触摸不便时仍有入口。

**辨认能选的画册。** 以前“收藏”旁有空圆圈，点了却没反应。现在普通画册的勾选标记点亮时会在 140 毫秒内从 78% 放大到原尺寸，重新绑定不重播。多选时“收藏”隐藏圆圈，键盘跳过它，读屏也不再宣告可勾选。退出多选后能打开它，里面的照片仍可选。

## 竞品证据和下一步

按用户截图从左至右、从上至下编号。安装版本来自手机包管理器，按包名读取应用图标并逐张核对。下表写明各条参考的具体用途。上游源码会变化，帮助文档也未必对应本机版本。公开资料能说明设计意图，安装包内的资源只能证明包含相关界面元素。

| 顺序与应用 | 值得保留的操作 | 在图枝里的处理 |
|---|---|---|
| 1 [Fossify Gallery](https://github.com/FossifyOrg/Gallery/blob/main/app/src/main/kotlin/org/fossify/gallery/adapters/DirectoryAdapter.kt#L264-L268) 1.14.3 | 文件夹置顶。选择一张画册卡，再点置顶。常用目录回到首行，取消后按原顺序排列。 | 保留候选。在按名称或时间排序的画册前另排置顶区。先确定隐藏画册、失效授权、同名 NAS 目录的优先级。 |
| 2 [Gallery Go · Googol](https://apt.izzysoft.de/fdroid/index/apk/com.zs.android.apps.photos) 1.2.1-foss | 选中后分享。点两张照片，观察顶栏数量和分享入口。只预览待分享清单，不发送文件。 | 暂缓。现有阅读器只分享单张。批量分享要先解决远程文件临时授权、部分失败和取消时的清理，避免把半套照片发出去。 |
| 3 [Lavender Photos](https://github.com/kaii-lb/LavenderPhotos/blob/main/app/src/main/java/com/kaii/photos/compose/grids/media/SectionItem.kt#L33-L60) v2.1.4 | 按日期选组。单选一张，再点日期栏补齐整组，再点清空。选中范围跟随标题所在分组。 | 保留候选。时间线适合整理旅行照片。目录分页还未加载完整时，得先核对分组边界，防止只选中眼前几张。 |
| 4 [Right Gallery](https://github.com/Goodwy/Gallery/blob/main/app/src/main/kotlin/com/goodwy/gallery/adapters/MediaAdapter.kt#L654-L680) 8.3.0 | 格式角标。切换格式标记，比较 GIF、RAW 和 SVG 提示对看图的影响。点击日期可选整组。 | 保留候选。角标只标可靠的文件格式。GIF 不一定会动，读取 SMB 上每个文件判定动画还会拖慢首屏。 |
| 5 [Aves Libre](https://github.com/deckerst/aves/issues/592) 1.15.14 | 从筛选定位相册。选择筛选标签，点在相册中显示。目标卡片出现描边后可置顶。 | 保留候选。遍历后定位原目录很实用。要同时保存搜索词、排序和返回位置，避免返回时又从头找。 |
| 6 [Ente Photos](https://help-content.ente.io/help/photos/features/utilities/swipe-to-select) 1.3.72 | 横拖连续选择。先选一张，从未选的照片向旁边拖动，再折返。比较手指经过和最终提交的范围。拼图仅供观察。 | 已落地。图枝在多选网格里横拖，起点决定选中或取消。只预览屏内已加载的连续媒体，抬手更新总数。遇到目录或数据刷新就取消，不自动滚屏。 |
| 7 [ReFra](https://github.com/IacobIonut01/Gallery/blob/main/app/core/ui/src/commonMain/kotlin/com/dot/gallery/core/presentation/components/GridPinchZoomState.kt#L65-L119) 6.0.0 | 调整网格密度。用列数按钮模拟捏合缩放，再点日期选组。观察同一屏能容纳多少张照片。 | 保留候选。图枝已有列数设置。手势调列数需要锁定指下照片，还要处理误触、重排和保存时机。 |
| 8 [Camera Roll](https://github.com/kollerlukas/Camera-Roll-Android-App/releases) v1.0.6 | 相册视图切换。在卡片和列表间切换，再打开相册。对照封面、名称和数量的位置。 | 复用现有。图枝已有列表、缩略图和视频显隐。保留返回上级目录的习惯，避免把返回键改成滚到顶部。 |
| 9 [LeafPic](https://github.com/HoraApps/LeafPic/blob/dev/app/src/main/java/org/horaapps/leafpic/adapters/AlbumsAdapter.java#L291-L305) v0.6-beta-1 | 画册数量层级。切换计数，再选择画册。数量用强调色，名称保持正文色。 | 部分采用。图枝继续区分图片、视频和阅读进度。把强调色用在可选状态上，点选时勾选标记从小变大，收藏画册不显示空圈。 |
| 10 [QuickPic](https://github.com/WSTxda/QP-Gallery-Releases) 9.7 | 目录排序。切换按名称、大小或拍摄时间排列，观察相同目录的首张照片。 | 复用现有。手机安装包有日期、拍摄日期、路径、名称和大小排序资源。图枝已有排序入口，保留拍摄和修改时间的区别。链接只作同类版本参考。 |
| 11 [Google 相册](https://support.google.com/photos/answer/6220402?co=GENIE.Platform%3DAndroid&hl=zh-Hans) 8.4.0.1038368332 | 连续选择。按住样片向后拖，观察连续选区。也可点日期选组。 | 部分采用。连续选择减少逐张点按。图枝先进入多选，再横拖启动，给纵向滚动和首页切页留出明确边界。 |
| 12 [Google Gallery](https://play.google.com/store/apps/details?id=com.google.android.apps.photosgo) 1.9.5.1039681925 release | 本地分类。切换照片与文件夹，点分类收窄范围。这里用预设的分类演示。 | 暂缓。可先做文件类型筛选。自动识别人像或文档要考虑设备负担和相册隐私，本轮不在后台扫描原图。 |
| 13 [Piktures](https://piktures.app/help/viewer/viewing-a-photo-or-video) 2.27 | 上滑查看详情。先翻一张，再从图片中部向上滑。关闭详情后检查是否仍是刚才那张。 | 已落地。图枝复用照片信息窗口，保留原按钮。仅在分页、整图已加载且未放大时识别，避开底边、双击、长按和多指缩放。 |
| 14 [F-Stop](https://www.fstopapp.com/) 5.5.518 | 书签与智能相册。打开侧栏，选择五星书签，改一张照片的评分，观察结果数量。 | 暂缓。目录快捷入口可借鉴。跨系统媒体、SAF 和 SMB 写回评分的权限不同，暂不改原文件，也不建立第二套收藏。 |

**下一轮优先验证从搜索结果定位原目录。** 例如在整册遍历中搜到两张同名照片，选中其中一张后应能直接看它所在的目录，返回时仍保留搜索词、排序和选中位置。先用不同来源、同名文件和授权失效三种场景验证。目录置顶可接在定位之后，按来源和目录身份保存。批量分享和整日全选都要先解决“操作范围是否完整”，应排在后面。

F-Stop 包内的功能介绍图还展示了多选时从缩略图右下角打开大图的操作，文件为 `assets/whatsnew/image_viewer_while_selecting.jpg`。图枝现有多选把整格留给选中和取消。增加角落小按钮会挤占缩略图，也要处理返回时的选择状态。建议先验证多选期间临时查看大图的需求。包内自定义底栏和目录手排示意标有 Pro，不能据此认定免费版具备这些能力。

## 独立审计与验收

两组分别研究画册和阅读器，第三组对照图枝现有功能提出反例，另外四款由主执行者核对，汇总后确定实施范围。实现后两组互查代码和用例，第三组复核测试日志和演示页。基线为 `d10fadc`，项目原有的 AGENTS.md 工作区修改保留。

| 编号 | 审计项目 | 审计意见 | 反审计意见 | 最终决定 | 直接修复或优化 | 验证证据 |
|---|---|---|---|---|---|---|
| #7、#12 | 首页与资源管理器 | 两处都需要连选 | 首页先由父容器截走横滑，会清空选择 | 已进入多选且按下有效媒体时才保留手势 | 是 | ExplorerRows.java:257，首页测试从 Activity 分发首帧大于 64 dp 的横移 |
| #14 | 收藏画册，P2 | 圆圈与实际可选状态不符 | 只改图标仍会留下键盘焦点和勾选语义 | 同步修复显示、点击、焦点和读屏状态 | 是 | ShelfAlbums.java:434，BrowseSelectionDeviceTest.java:318 |
| #19、#53 | 选择范围与取消 | 借鉴连续拖选 | 自动滚屏会跨入未加载页，刷新后位置不再可靠 | 限屏内已加载的连续媒体，提交前复核身份，取消不提交 | 是 | MediaRange.java:11，MediaRangeTest，资源管理器及首页的拖动、折返和取消用例 |
| #54 | 上滑查看照片信息 | 减少调出工具栏再找按钮的操作 | 只检测水平位移会把长图纵向拖动判成上滑 | 复验整图尺寸、缩放、绑定身份和焦点 | 是 | GalleryActivity.java:1938，ReaderNavigationTest.java:178，取消或放大时不弹窗，关闭后保留原页 |
| #43、#50 | 隔离测试 | 只看构建结果可能遗漏手势失败 | 只测列表控件无法发现首页切页冲突 | 逐项核对用例结果，同时确认显示器和焦点 | 是 | 下表及隔离测试方法 |
| #55 | 展示真实性 | 公开图要对应实际选择状态 | 静态图不能证明手势过程 | 七语演示只显示选中结果，另用触摸测试验收 | 是 | 七种语言各一张原生整屏，逐张验证同语种页面链接、字节及底栏 |

源码路径相对 `app/src/main/java/dev/picbranch/`，阅读器在 `ui/`。实机测试位于 `app/src/androidTest/java/dev/picbranch/`。相关源码见 [PR 文件差异](https://github.com/HuaHua-Technophile/PicBranch/pull/60/files)。

| 测试 | 计划 | 实际执行 | 通过 | 失败 | 跳过 |
|---|---:|---:|---:|---:|---:|
| JVM 初次构建 | 142 | 139 | 139 | 0 | 3 |
| JVM 补齐本机 SMB 测试共享后最终复跑 | 142 | 142 | 142 | 0 | 0 |
| Android 17 隔离场景 | 8 | 8 | 8 | 0 | 0 |
| 七语首页选中状态演示 | 7 | 7 | 7 | 0 | 0 |

Gradle Wrapper 的 assembleDebug、assembleDebugAndroidTest、testDebugUnitTest、lintDebug 均完成。Lint 为 0 错误、155 警告。初次缺少 SMB 共享，补跑中两项复制和移动测试因 Windows 共享服务占用文件而失败。临时测试服务在改名时关闭并重新打开句柄，未修改应用的 SMB 逻辑。最终 142 项均通过，未验证实际 NAS 断网表现。

手机为 Redmi 24122RKC7C，Android 17，隔离包 dev.picbranch.audit，虚拟屏 1440 × 3200、600 dpi、字体缩放 1.0。实机运行的是同源隔离构建，另一次本机构建独立跑完检查。两份调试 APK 的字节有差异。测试覆盖以下场景。

| 入口 | 已验证的行为 |
|---|---|
| 资源管理器 | 拖动中预览，折返缩小范围，取消后恢复。退出选择保留搜索，再点目录可以打开。 |
| 画册 | “收藏”可打开和返回。长按普通画册可选中，切页清空选择。 |
| 首页照片 | 横拖不切页，退出后保留搜索，点照片能进阅读器。 |
| 工具栏 | 窄屏排布和快速反向切换。 |
| 阅读器 | 整图上滑查看详情，放大或取消时不触发，关闭后仍在原图。 |

没有覆盖所有输入设备和缩放比例，平板布局及大规模相册性能也未全面验证。

竞品实测与图枝验收分开记录。Fossify 在独立虚拟屏启动后，手机主屏焦点持续为空，超过 4 秒，已停止该轮并清理会话，主屏恢复到桌面。未向主屏发输入或截取主屏。其余竞品没有逐款完成手机实操。独立模拟器未能正常开机，未使用其中的画面作证。

## 构建与交付核验

[正式版 2.42.0](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/v2.42.0) 和[滚动测试版](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev) 的版本码都是 92，对应同一提交 `cdb645667a7e323e222e5a98f8557c71cb570196`。两份下载包的签名均验证通过，证书与手机原测试版相同。手机保留原渠道，未另装正式版。安装前后回读的持久目录授权一致。当前用户仅有一个图枝包和一个启动入口。

| 产物 | SHA-256 |
|---|---|
| [正式版构建](https://github.com/HuaHua-Technophile/PicBranch/actions/runs/52000892399) · dev.picbranch | `e90b72f1a777904d2b5e6870d6da4bc078c443bf728cd8a9dc9903e628e982a1` |
| [滚动版构建](https://github.com/HuaHua-Technophile/PicBranch/actions/runs/52000423628) · dev.picbranch.preview · 2.42.0-test.cdb64566，已与手机回读包逐字节核对 | `6b30eff4380713c65b9254e8dce0cd5720dbf8decea6bc2d789642f73ca90ae0` |

本机对照页和这份评审保存在项目的 design 目录，没有放进公开发版附件。竞品安装包和私人照片没有加入仓库。
