# 图枝 2.38.0 逐项复审和验收

## 范围和取舍

以 [2.37.0 审计](audit-2.37.0.md) 和提交 `3602583` 为基线。三名子智能体分组审查索引、界面和文件来源，再互相复核改法。主审负责性能、缓存、构建和实机验收，另由子智能体反查。下表保留 55 个原编号，区分实现、补测与保留设计。文件名默认相对 `app/src/main/java/dev/picbranch/`，各阶段行号可能不同，以方法名为准。

[713 个文件的静态核对清单](audit-2.38.0-files.tsv)覆盖 Java、Android 资源、设计原型、站点和构建脚本。清单按 Git 中的文件内容计算摘要。重点路径另行人工复核和实测，未逐行人工验证所有文件。

- 名称继续按文本排列。更改数字排序会改变既有阅读位置。媒体类型冲突时，系统相册采用可信媒体记录，其他来源保留扩展名兼容。
- 移除画册保留历史、收藏和进度。重新导入时刷新预览身份，不擅自删除用户记录。旧缓存字节仍可能留在应用私有空间。
- 普通选择仅在整组身份和授权均可确认时恢复。播放队列按会话恢复，播放前仍检查权限。待执行的删除动作不会随普通选择自动恢复。
- 正常保存 EXIF 仍直接写原图。若写入结果不明，允许用户确认后取回之前的图像。恢复不会自动覆盖当前路径中的文件。

## 测试记录

设备为 Redmi K80 Pro、Android 17。用 Escrcpy 4.1 虚拟屏和隔离包，1440 × 3200、600 dpi、系统字号 1.0。样片来自自建随机目录、隔离索引、Earth Atlas 公开图片和无音轨短视频。网络使用本机回环测试共享。没有在用户画册执行改名、删除和恢复测试。

|测试组|计划|实际执行|通过|失败|跳过|
|---|---:|---:|---:|---:|---:|
|JVM，含临时 SMB 服务|128|128|128|0|0|
|[实机用例按方法去重](verification-2.38.0.md)|109|109|109|0|0|
|宿主 Python 测试|5|5|5|0|0|
|七语反馈模拟脚本|1|1|1|0|0|
|七语整屏截图|21|21|21|0|0|

同一方法只按最后一次有效验收计数。实机用例跨多批次构建，有 218 次成功方法记录，含基线对照及重复运行。另有 7 次失败或被中止的运行，未计入成功。分别为 SMB3 服务端与 Python 版本不兼容 1 次、主屏焦点超时 2 次、字体重建偏差 1 次，以及第二段视频未播放 3 次。修复后重跑了对应场景。测试包被守卫停止时的 Process crashed 不属于已证实的产品崩溃。一次中止留下的两段测试视频经核对所属包、目录、内容摘要和时间后已清理。没有执行全部历史设备套件。

## 实测数据

- 同机开首页，首轮 314 ms 单列为预跑。随后基线 207、211、205 ms，最终版 173、177、183 ms。计时从测试调用 DeviceUi.foreground 到启动命令返回，包含启动准备，不含应用进程创建。另用系统 `am start -W` 测三次确认 COLD 的启动，TotalTime 分别为 266、265、260 ms。两种口径不混算。
- 中间版本纯按需加载，打开首页后三次立即点设置的主线程耗时中位数 45.2 ms。最终版停留 900 ms 后再点设置，三次中位数 3.8 ms。立即点击仍需现场加载。三轮预热窗口采到的最长帧分别为 11.848、33.987、8.553 ms，不能推断预热没有代价。
- 192 张回环 SMB 样片。冷开首张缩略图 232 ms，扫描完成 2600 ms。另一进程保留持久索引和磁盘缓存重开，首图 108 ms，扫描完成 295 ms。核对清单、顺序、按名称排序和同名 ID，温开另核验原图完成及返回锚点。计时始于 Activity 创建回调，不是整机或进程冷启动。帧耗时来自 [FrameMetrics](https://developer.android.com/reference/android/view/FrameMetrics)。
- 一万条索引样本的末页对照和 4096 条增量写入对照见 #23、#24。合成库迁移不等于用户的所有历史库都已验收。
- 仍需真实环境验证 DAVx⁵、生产 NAS 身份及 ACL、跨系统选片器换选、突然掉电、低内存退出、连续长时视频和 TalkBack 朗读。对存在个人数据的外部来源未实施破坏性故障注入。

## 构建复核

Gradle Wrapper 9.9.4 和 JDK 17。调试包和 Android 测试包构建成功，滚动版和正式版也已编译。Lint 为 0 错误、141 警告。两个独立目录构建的未签名 Release SHA-256 均为 `4645c5d5e0ff19f675004e993681cd43f9726b2edf3771d45f313eecdd88abf7`。Debug 解包后 254 项一致，条目顺序有差异。正式签名与实机安装在提交后由发布流程核对。

参考 [Gradle 依赖锁定](https://docs.gradle.org/current/userguide/dependency_locking.html)、[OSV 批量查询](https://google.github.io/osv.dev/post-v1-querybatch/) 和 [Android 进程退出记录](https://developer.android.com/reference/android/app/ApplicationExitInfo)。只对公开依赖名和版本进行公告查询。没有发送项目源码、设备信息或用户内容。

## 逐项裁定

|编号|审计项目|审计意见|反审计意见|最终决定|是否直接修复／优化|验证证据|
|---:|---|---|---|---|---|---|
|1|媒体统计|部分扫描的 roots.total 含隐藏行。|总槽位不能当可见数，也不能改写成可见数。|保留槽位。目录 5 项，直属图片 1，递归图片 4、视频 2，首页与搜索、相册封面分别核对。|补测|AuditIndexDeviceTest.countSortSearchScopeCoverAndPartialRefresh，日志 b18279f5。|
|2|排序与定位|IMG_10 先于 IMG_2，易与自然序混淆。|现有名称排序按文本，调整数字序会改变历史定位。同名按 ID 破同值。|明确保留文本顺序。正反向名称、修改时间、大小按独立结果逐页验算，含同名、跨页、反查。|补测|core/BrowseOrder.java，index/Index.java:rootNamePageSql，AuditIndexDeviceTest 首项。|
|3|边界与精度|异常正秒数乘千后可能溢出，日期显示与 TAKEN 降级查询不一致。|直接 MODIFIED/ADDED 排序仅传原列，避免强制 SQL 表达式影响兼容。|超出 Long.MAX_VALUE/1000 的秒值归未知。拍摄时间 SQL 和按列回退均验证，按原始列排序极端值仍可能排前。|是|source/MediaAlbumSource.java:VALID_MODIFIED、timestamp、visitInCaptureOrder，MediaAuditDeviceTest extremeDates，5dbeac3b。|
|4|增量更新|元数据指纹完全不变时自动扫描无法发现外部编辑。|逐项重读会影响普通打开。|显式单源刷新后台重验，仅新值有效且原值、token 未变化时提交，自动扫描保留复用。|是|Catalog.refreshOriginals，Index.enrichCaptureTimes，FolderNavigationTest.manualRefreshRechecksOnlyOneAlbumAndPreservesUnreadableDates，9a97bd77。|
|5|来源追踪|封面漏带变更时间；相同共享的另一层导入仍能保留旧 EXIF。|只按相同共享与完整前缀失效，不跨账户写文件。读取头部仍限 256 KiB。|补齐自动、候选、指定封面 changed；按来源相对路径映射 SMB 别名，保留 SAF 授权边界。|是|Index.explorerFolderPreviews，Catalog.captureAliases，ViewingHistoryTest.captureInvalidationUsesShareAndExactImportPrefix。7f2c38df，真实网络多重挂载未测。|
|6|媒体对账|系统相册筛选信任 MIME，旧条目却按后缀重新分类。|普通文档源仍需依赖扩展名，保留文本 ts 的保护。|限定可信 MediaStore 行按图片和视频 MIME 分类。独立查询本轮两张 PNG 比较卷、URI、字节数和逐字节原件，再用模拟提供者测冲突扩展。|是|MediaAuditDeviceTest 两项通过，5dbeac3b。MediaProjectionDeviceTest 11 项通过，16dbb5b2。|
|7|多入口一致性|聚合阅读进度含来源和文件 ID，旧改名只迁移单源进度。|不能按文件名跨来源替换。|按 HomePhotoId 更新匹配的首页和收藏进度，目录首页与相册分页结果核对。|是|ReadingProgress.renameFeedMarks，ViewingHistoryTest.folderRenameUsesPathBoundariesAndKeepsFeedIdentity，7f2c38df。|
|8|视图复杂度|原首页在显示相册前构建设置树，启动时有 256 个视图。|按需构建将成本转移到首次打开设置，且不能证明监听器无泄漏。|先加载首页，低内存设备仅按需构建。普通设备在空闲时预热。|是|MainActivity.settingsPage、HomeCostDeviceTest。最终首页 82，打开设置 256，搜索 272，重复同一搜索 272，清空 256。|
|9|帧时间|设备需要真实框架帧数据，仅观察动画中间高度不够。|回环服务器排除了真实网络波动。滚动采样不能代替滤镜、所有动画和持续负载。|补充 FrameMetrics 及回调丢失数，实测见下。|补测|GalleryPerfTest.pass，缓存重开滚动 166 帧，P50 4.364 ms、P95 5.466 ms，遗漏报告 0。|
|10|首屏|2.37 在 onCreate 同时构建相册、历史、设置。|纯延迟方案第一次立即打开设置的主线程调用中位约 45 ms。|延迟 650 ms 后在空闲队列准备。触摸、滚动、暂停时撤销预热。恢复布局前应用自定义字体。|是|MainActivity.warmIdle、SettingsPanel.onAttachedToWindow，字体切换重建偏移由 493→488 修为 493→493 px。|
|11|更新开销|相册重新排序会使现有位置失效。|强制局部更新可能导致错位。视图快照不能代表累计创建数。|保留整体重排。对照目录顺序、同名项、真实原图加载和返回锚点。|补测|GalleryPerfTest.verifyManifest 和 pass。192 项，滚动前后网格子树 64/73 个视图，返回位置 84 和像素偏移均匹配。|
|12|组件复用|单独实现触摸与方向键会使比例约束、四边形凸性检查和撤销结果不一致。|复用约束即可，固定比例下方向键应允许单轴步进，不必复用触摸两轴取大值。|共用角点约束、预览和撤销。|是|ui/CropTools.java:80–91、468–512，EditorDeviceTest.cropCornersSupportKeysAndAccessibility 实机通过。|
|13|矮窗口|工具可分配高度不足 60dp 时会挤掉预览。|原 280/320dp 有覆盖，更低窗口仍需单测。|剩余高度有限时给工具和图片各一半。若系统栏与固定栏已耗尽高度，仍无显示空间。|是|ui/EditorActivity.java:80–97，EditorDeviceTest.cropPreviewSurvivesShortWindow 增加 176dp，已复测通过，日志 d89258b9。|
|14|键盘与读屏|裁切框和自由变形以往仅可触摸。|拦截所有方向键会困住遥控器焦点，硬边界应交还系统。|方向键每步移动 1%，点击切换角点，四向无障碍操作和坐标提示覆盖七种语言。实机复测通过（1516ff65），未独立验证遥控器焦点。|是|ui/CropTools.java:32–91、427–432，crop_access_strings.xml，设备日志 018f3e56。未用 TalkBack 真机朗读。|
|15|架构分层|解码类持有 MediaStore 发布事务，像素处理与副本创建耦合。|原发布已有失败清理，保留原逻辑与接口语义。|迁入 EditorExport，仅负责渲染后图像副本，EXIF 仍原件写回。|是|ui/EditorExport.java:13–46，ui/EditorSource.java:20–87，EditorDeviceTest.exportedCopiesReopenAndMatchTheSelectedFormat。|
|16|共享状态|活动队列只存在进程内存，快照淘汰或进程重建后阅读器可能退出。|静态快照仍优先，避免恢复已被删除的旧项。不能把待播放列表整体持久化。|活动队列按 token 提供有限保存状态，最多 128 项、24000 字符，重开仍须通过来源访问检查。超限不保存。|是|SelectionPlayback.java:208–266，SelectionPlaybackDeviceTest.boundedQueueRestoreSurvivesProcessCacheLoss 通过，日志 a9a0aed9。模拟快照淘汰，未真正杀进程。|
|17|职责划分|阅读器在两处重复释放行、预读和页面状态。|队列仍须独立判断可读性和当前快照，不宜重写全部页面。|提取统一的权限复核前清理流程，保留各来源加载逻辑。|是|ui/GalleryActivity.resetReaderForAccessCheck，ReaderPlaybackLifecycleTest 恢复系统相册时缩放和平移不变。|
|18|重复规则|选择恢复与播放队列都要检查来源，恢复上限和重验方法不同。|选择可进入写操作，整组必须全匹配；队列只读，允许过滤不可用项目。|保留不同策略，共用系统媒体的类型校正入口和原有来源判定。|是|ExplorerSelectionState.java:47–84，SelectionPlayback.java:240–298，core/Entry.asSystemMedia。|
|19|异步状态|队列线程晚到时可能使用另一批正在修改的列表，旧选择恢复也可能覆盖用户刚做的选择。|已有队列版本号，仍需捕获同一批列表，在暂停时废弃旧回调；选择应对照目录读取版本。|捕获快照，暂停后旧回调失效。用户开始选择、切目录或清空选择时取消待恢复数据。|是|ui/GalleryActivity.java:341–353、418，ExplorerActivity.java:447–465、621–688，未逐项注入乱序。 ReaderLoadDeviceTest 过期页重试及队列可用性回归通过。|
|20|媒体数据模型|系统相册条目经过首页索引或历史重开后可能退回通用类型推断。|业务层不能把所有来源的 MIME 当作可信字段。|只为来自系统相册的记录重新应用媒体种类，未知时间与旧历史兼容。|是|Entry.asSystemMedia，Index.homePhotos，ViewingHistory 构造，MediaAuditDeviceTest。|
|21|旧偏好|旧 viewer、tapTurn 与新阅读选项优先级可能受分面板重置影响。|旧键回退逻辑合理，避免直接删除；sleep 存储值与常亮开关相反。|保留读取逻辑，补覆盖旧值、覆盖值、重开和分面板重置。|是，补测试|ui/ReaderOptions.java:18–54，ReadingToolsTest.legacyReaderOptionsOverrideAndResetStayScoped 通过，日志 dc77df6d。|
|22|来源接口契约|第三方 SAF 返回部分结果并附错误时，不应将其当作完整空目录。新增非路径 ID、缺少大小和异常响应回归。|旧代码已区分空游标和加载中状态，新用例补充错误标记及禁止跨路径操作。|补测试，真实提供方尚待验证|是|source/LocalSource.java 50–81、202–215，SourceDeviceTest.opaqueWebDavIdsDoNotBecomeFilesystemPathsAndFailureIsNotEmpty|
|23|算法效率|大相册名称分页需要对整源临时排序。|非默认筛选不能直接用 slot 代替页偏移。|单来源根照片名称升序，1 万条，偏移 9936，每页 64，先核全页 ID、顺序与末项位置。交替 11 轮热 SQL 中位数，强制旧目录索引 6524 μs，名称索引 1233 μs。|是|AuditIndexDeviceTest.compareRealNameQueryPlanAndLastPage，b18279f5。首次建库扫描 174 ms、刷新 99 ms。查询计时从发起到读完 ID，不含 UI、打开原图或返回。|
|24|SQL 与索引|原有目录槽位索引无法流式给出跨目录名称顺序。|新索引有写入和存储成本，降序同名仍可能局部排序。|v12 加 source、name COLLATE NOCASE、id 复合索引。Android EXPLAIN QUERY PLAN 证实升序去除临时 B 树。|是|Index.createNameIndex、rootNamePageSql；日志 b18279f5。对照基线强制 image_folder_slots，非旧 APK 全链路比较。另以 4096 条原数据交替切换索引，5 轮无变化增量扫描中位数无索引 48234 μs、有索引 47961 μs。未测大批新增时写放大。|
|25|数据库约束|缺少父记录外键，部分扫描保留旧行。|缺父不必然损坏，v1 旧照片可能未知父目录。|核对快照内有效父子、来源、连续槽位、PRAGMA integrity_check，未增加强制级联。|补测|AuditIndexDeviceTest.checkIntegrity，b18279f5。|
|26|事务与并发|源已删除但首次枚举还未提交行时，原主来源不会更新 token。|已入库删除和别名路径已有保护。|补主源无行时部分扫描令牌失效，阻止旧写入复活。|是|Index.invalidatePartialListing，AuditIndexDeviceTest.confirmedDeletionSupersedesUnflushedListingAndAliases，b18279f5。|
|27|图片缓存|完全同指纹替换不会触发自动失效。|普通回前台无需清空所有来源。|明确单源手动刷新边界，补齐目录封面 changed。未宣称能自动识别同指纹替换。|是|ReplacementCacheTest.manualRefreshReplacesPixelsWithIdenticalFingerprint，72eb95f4，Index.coverEntry。 ReplacementCacheTest.manualRefreshReplacesPixelsWithIdenticalFingerprint 读回新像素。|
|28|容量和恢复|同时分享许多图片可占满文件缓存，零进展读取可能空转。|提前删除仍在使用的分享文件会中断接收方。单点 PSS 不是泄漏证明。|保留一小时过期机制，串行检查存量 1 GiB 和 256 个文件，单个 512 MiB，拒绝无进展读取。|是|ReaderShareProvider.remaining、transfer、ReaderFilesTest。画册冷开和重开的采样峰值分别为 216222、214589 KiB。|
|29|外部存储兼容|给 SMB 3.0.2 和 3.1.1 已知三图夹具增加目录枚举次数、打开次数和解码计时。给断线测试补充重连到清单回读时间。|应用层调用次数不能当网络指令数。新增父层检查也会增加 SMB 额外往返。|修复 Python 3.15 兼容性。回环两项重测通过，每个协议一轮，未测真实 DAVx⁵ 与生产 NAS|是|Smb3DeviceTest 37–79，SmbIntegrationTest.manifestCancellationAndTransportLoss，实机日志 ccd22821。3.1.1 / 3.0.2 各列 4 目录、开 3 图，打开读取解码合计 61 / 68 ms，总耗时 157 / 143 ms。每连接记录 32 条 SMB 命令，其中 READ 6 次。首次 Scapy 调用已移除的 Path.is_reserved 导致两项失败，改用 os.path.isreserved 后通过 JVM 断线到重连并核对 3 图清单为 34 ms。|
|30|画册导入|持久授权请求成功后再查实际模式，缺失请求位时不写入登记，仅释放本次新增位。无效 SMB 路径和重复导入补回归。|原来只在写入登记失败时回滚，无法证明系统持久化了所有请求位。|已改，真实 SAF 权限降级仍需验证|是|source/Sources.java 76–121，SourceRetentionDeviceTest.invalidImportsDoNotPersistAndReimportCannotReuseOldPixels，实机通过|
|31|去重与幂等|重叠视频别名的旧名称曾误排搜索命中。|上轮已修，保留同名非同 ID。|复测去重后计数、定位与时间轴。|复测|FileExplorerIndexTest 共 18 项，096801e7。|
|32|扫描恢复|删除与在途首次枚举交叠，恢复后可能重复提交。|旧任务需主动让位，不能无限重试。|旧令牌拒绝写入，重新完整枚举后验证源与别名各自计数。|是|AuditIndexDeviceTest.confirmedDeletionSupersedesUnflushedListingAndAliases，b18279f5。|
|33|故障隔离|并行首目录不出结果会阻塞健康兄弟。|先提交后到条目会破坏 BFS 顺序；提供者不响应中断仍可占用线程。|并行限制两波预取，消费时连续无结果 45 秒取消该项并标部分。所有工人阻塞时终止本轮，不承诺根目录、单线程或所有提供者有同一超时。|是|ImageWalker.Listing.drain，AuditIndexDeviceTest.stalledFirstDirectoryPreservesOrderAndAllowsHealthySiblings 注入 350 ms 空闲预算，b18279f5。|
|34|完整性与时效|部分失败后若执行删旧，会漏掉不可达目录。|不删旧也不等于来源当前可访问。|子目录失败标未完成，旧照片仍在；恢复完整枚举后检查父子与槽位。|补测|AuditIndexDeviceTest 首项，VisiblePhotoIndexTest 7 项通过，0f417a3b。|
|35|文件与数据库一致性|按路径标识的目录重命名后阅读范围与子项 ID 过期。|不透明 ID 不可拼接，授权根在目标目录内部时不能推断新授权。|在路径来源按完整目录边界迁移历史、收藏、阅读进度，系统媒体单条改名成功后回读提供者名称。|是|Catalog.carryFolderRecords、renameMedia，ReadingProgress.renamedFolder，ViewingHistory.renamedFolder。真实远端改名、目标写回失败未全测。|
|36|SMB 认证与会话|保留会话创建后命名账号拒绝降级。恢复导出前和发布前新建连接复核共享读权限。|正常浏览会复用连接，配置记录相同也会命中进程缓存。新建连接仅在恢复路径使用。|已改，真实服务器修改密码或账号过期后切换未测|是|source/SmbSource.java 82–135，source/Sources.java 240–264，ui/PhotoExifRecovery.java 77–85|
|37|文件权限|SAF 查询只接受一条匹配文档 ID 的记录，再核对名称、大小和时间及操作能力，未知提供方拒绝依赖路径的移动和复制。|持久授权和 flags 不能代表最终可写，服务器 ACL 仍由实际操作判定。|补强身份核对，远端 ACL 未测|是|source/LocalSource.java 202–215、321–349，SourceDeviceTest 非路径提供方用例|
|38|媒体授权范围|恢复文件发现和导出时复核来源，原始媒体读取仍走未脱敏入口。无授权时不导出，私有备份保留。|不能将自有样片恢复通过外推到部分授权、换选、失效及跨账号。|已加检查，完整撤权矩阵未测|是|ui/PhotoExif.java 60–77，ui/PhotoExifRecovery.java 67–99、119–154 实测未授权卡片、部分访问下的自建样片、撤回模拟树授权后隐藏历史及恢复；未调出个人选片器。|
|39|输入安全|流式复制拒绝零进展、超出预期长度、不完整或取消的输入。恢复哈希对单文件限 64 MiB。|限额只约束此处流式读写，不能代替所有格式高峰内存测量。|已改，异常提供方未穷举|是|source/LocalSource.java 285–313，ui/PhotoExifRecovery.java 104–116|
|40|凭据与组件|SMB 记录不能解封时从可读来源集合排除，恢复时不依赖已有连接的密钥状态。未新增导出组件。|相同密文可命中上次已解密的显示缓存，不能保证密钥失效瞬间同步隐藏。|加强可见性校验，系统密钥失效未实测|是|source/Sources.java 240–264、315–326，CredentialVault.java，AndroidManifest.xml|
|41|隐私残留|移除画册后递增来源代次，重加相同路径不能直接沿用旧预览。确认框说明保留历史、收藏和阅读进度。|版本隔离无法证明磁盘字节物理清除，用户记录不应擅自删除。|已隔离缓存身份，保留个人记录|是|PhotoEpochs.java get 和 retireSource，LibraryShelf.java 483–506，SourceRetentionDeviceTest 两项由实机通过|
|42|操作结果|系统释放授权后回读，仍存在或持久写入失败则保留登记供重试。部分移除报告成功数与总数。|授权本已撤销也会异常，回读为零时允许成功。登记写入失败时此前释放的授权不会自动恢复。|已改，操作系统真实拒绝路径未注入|是|source/Sources.java 424–465，SourceRetentionDeviceTest.aReleaseMustBeVerifiedEvenAfterAnException，实机通过|
|43|回归质量|进度上报用了成功状态 0，易导致按用例计数出错。|编译成功和套件成功均不能覆盖被过滤的场景。|指标改用状态 2。补 index-audit、source-audit、media-audit、home-cost 入口及独立方法清单。|是|tests/run-device.ps1、HomeCostDeviceTest、GalleryPerfTest、ScanThreadsDeviceTest 等，详见实机记录。|
|44|依赖和供应链|原有固定直接版本未锁定传递依赖。|锁文件约束版本，不校验二进制来源。公告库无匹配不等于没有风险。|锁住三个应用变体的编译与运行类路径，查询 78 个公开 Maven 坐标。未锁定 JUnit、AndroidTest、构建插件及主机工具。|是|app/build.gradle、app/gradle.lockfile。按包名和精确版本批量查询 OSV，78 条响应，0 条匹配。|
|45|构建复现|上轮只对比 Debug，整包摘要有差异。|未签名包一致不能代表 CI 签名包必然可重复。|本轮两个独立输出目录构建的未签名 Release 逐字节相同；Debug 仍有打包差异。|补测|见构建记录，Debug 254 个条目的路径和解压后字节一致，条目顺序不同。|
|46|旧版升级|新增名称索引需保留旧槽位与时间信息。|合成旧库不等于所有用户历史库。|人工构建 v1 至 v11 的历史列与约束，各自升级 v12，核对稳定身份、大小、时间、后续扫描和完整性。另取两来源、含未完成与类型冲突记录的 v11 等价库，升级 v12 后 roots、folders、images、files、folder_conflicts 五表全列逐值一致。|是|Index.onUpgrade，AuditIndexDeviceTest.migrateEveryPreviousSchemaWithStableIds，b18279f5。|
|47|升级和渠道|版本码与签名及覆盖渠道必须同时核验。|构建期只能证明产物自身，不能提前证明用户手机完成覆盖。|83→84，继续使用已安装滚动渠道。正式包和滚动包均独立核验，交付结果在发布后回读。|补测|app/build.gradle、AndroidManifest.xml。隔离包从基线覆盖升级，生产客户端未作为测试夹具。|
|48|异常诊断|原有进程内异常处理器不能记录系统终止原因。|系统历史记录有数量和设备限制，不能推断 ANR 总数。|Android 11 及以上后台读取本包最近 8 次退出，只记 ANR 或低内存类别与时间，去重并保留 24 小时。|是|Diagnostics.install 和 Journal.priorExit，DiagnosticsTest.previousAnrPreservesNewLaunchAndIsNotDuplicated。未人为制造系统 ANR 或内存耗尽。|
|49|数据恢复|写入原件前原子登记恢复标记，异常后仅由用户确认恢复为独立图片，发布前核对原备份及目标的 SHA-256，不回写原路径。|不能打开原件或来源已撤权时拒绝导出。旧版本无标记备份不会被认领。模拟中断不能证明突然掉电的耐久性。|正常编辑仍原地写入。中断恢复已实现，真实断电未测|是|PhotoExifRecoveryTest。备份损坏时拒绝导出，修复后逐字节核验。分两个进程建立和重读标记，撤销来源后隐藏入口。未在写入中切断电源。|
|50|实机隔离|长用例期间主屏曾持续超过 4 秒无焦点。|正常切换应用不能作为停测条件。焦点超时必须停止，不能靠放宽阈值通过。|停止两次受影响会话，清理后在新虚拟屏复测。未向主屏输入。|补测|IsolatedRunner、DisplayPrefsRule、tests/run-device.ps1。非零虚拟屏 52、53、54。|
|51|原始文件变更|SMB 变更核对已知创建及变更时间，递归操作在枚举和删除前核对目录创建时间、父目录链接状态及子文件快照，取消打开时立即删除。|目录子项删除会改变目录的修改时间，不能用该时间比较目录。无可靠时间字段或所有字段均相同的替换仍不能识别。|加强现有核验，接受增加查询开销，远端并发替换未完整实测|是|source/SmbSource.java 146–155、430–450、473–496，SmbDeleteResultTest.preservedLengthAndModificationTimeDoNotHideChangedIdentity 一次性 SMB 目录先拒绝错误大小，再核对目标后删除，服务端回读为空。|
|52|解码与异常|需要区分输入损坏、解码色域和导出能力。|静态图片编辑仍输出 sRGB；原生解码通过不意味着所有编辑导出保留 HDR。|新增空输入、残缺 JPEG/PNG 和读失败断言。方向、广色域、增益图三个原生解码用例均通过。|是，补测试|EditorDeviceTest.damagedInputIsRejectedBeforeExport，NativeDecodeDeviceTest，设备日志 82e927b7、557771d9。|
|53|选择与定位|资源管理器重建丢失多选，视频队列前项移除可能改变当前序号。|按位置盲目重建有误操作风险，需比对目录、范围、查询、ID、名称、类型、长度及日期，并排除部分媒体授权与未完成操作。|多选最多 64 项、16000 字符，任一不符整组放弃。视频优先按原来的来源与文件 ID 恢复。|是|ExplorerActivity.java:313–315、436–443、569–571、663–687，ExplorerSelectionState.java，ui/VideoActivity.java:97–111、250–256。ExplorerNavigationTest.selectionRestoresByIdentityAndRejectsReplacements 通过（14c1ed9b），新增创建时间及重复 ID 校验已复测。|
|54|手势与视频|快速切换视频时，上一播放器释放晚于下一播放器连接，第二段偶发播放失败。|保留失败提示、重试、倍速，真实弱网及长时播放另测。|用同一播放窗口的异步释放结果串接下一次打开。保留手势取消及失败重试，授权成功后才显示标题。|是|ui/VideoActivity.java:132–140、235–244、268–273、328–335，VideoControlsDeviceTest.failedVideoShowsOneReachableRetryAndKeepsSpeedAvailable 及 ImmersiveTapDeviceTest.aCancelledSideTapDoesNotTurnThePage 通过，日志 c7e207cb、0fe9b858。 设备日志出现 BufferQueueProducer already connected，调整后连续 6 轮两段视频播放通过。未做长时间弱网播放。|
|55|国际化和展示|新增裁切提示、授权处理和恢复对话框。|模拟数据只证明界面，不能证明断电行为。|检查七语资源，重拍裁切、移除画册和中断恢复三个场景。未重录所有旧场景或旧设计原型。|是|七语 README、site/locales、docs/media/l10n，每语 3 张共 21 张，含演示标注。|
