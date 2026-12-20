# 图枝 2.37.0 全项目代码审计

## 结果与范围

阅读页顶部信息栏的展开、收回和中途反向已在 Redmi K80 Pro 上复测。本轮优先处理误操作原件、看错图和无法操作的问题。下表逐项区分修复、保留、未验证和产品取舍。同一处修改可能对应多个编号，不能把编号数量当成独立缺陷数。

- 审计基线为 `83a3049`，Android 2.36.0（82）。从干净分支开始，复测版本为 2.37.0（83）。审计与之前保留本地改动的主目录隔离。
- [逐文件清单](audit-2.37.0-files.tsv) 记录交付工作树中 690 个源代码、资源和构建文件的路径、行数、Git 文件内容的 SHA-256 前 12 位与扫描方式。包括 329 个 Java 文件、302 个 XML 文件，以及设计原型、站点、脚本和工作流。静态扫描覆盖全部这些文件。人工复核集中在实际执行路径、数据流与异常处理，没有逐行人工复读全部源码。二进制库、图片、字体和历史文档未作为源代码计数。
- 数据组审查 19 项，界面组审查 16 项，来源组审查 13 项，主审负责测试、构建、发布与展示 7 项。三组分别复核另一组的结论，来源组另行反查主审的 7 项。主审复跑关键路径，裁定修改范围。源码位置默认相对 `app/src/main/java/dev/picbranch/`，行号以基线为主，新用例和修复以方法名定位。
- 设备为 Android 17、1440 × 3200、600 dpi、系统字号 1.0。Escrcpy 4.1 虚拟屏先后使用 49、50、51，每次重新核对。隔离包为 `dev.picbranch.audit`。使用应用私有生成图、Earth Atlas 公开样片和仅监听本机的临时 SMB 目录。未对个人画册执行写入或删除。

## 复现和验收

同一个看图页打开工具栏，从短文件名切换到多行长文件名，然后切回。在系统动画倍率 1.0 下，修复前 ReaderHeader 的布局高度仅为 180 → 380 → 180 px。修复后展开中途测得 200、246、303、348、375 px，收回中途测得 364、309、248、206、183 px。再次翻页 95 ms 后折返，最终回到 180 px，阅读画布高度不变。以上为真实布局采样，不能推算绘制帧率。动画实现采用 [Android ValueAnimator](https://developer.android.com/reference/android/animation/ValueAnimator)，默认展开 310 ms、收回 265 ms。

| 测试组 | 计划 | 实际执行 | 通过 | 失败 | 跳过 |
|---|---:|---:|---:|---:|---:|
| JVM 首次 | 125 | 122 | 122 | 0 | 3 |
| JVM 启用本机临时 SMB 后整套重跑 | 125 | 125 | 125 | 0 | 0 |
| Android 关键用例，按最终有效结果去重 | 14 | 14 | 14 | 0 | 0 |
| Python 设备绑定测试 | 5 | 5 | 5 | 0 | 0 |
| 站点反馈脚本，模拟响应 | 1 | 1 | 1 | 0 | 0 |
| 七语截图采集 | 14 | 14 | 14 | 0 | 0 |

首次 JVM 缺少 SMB 测试服务，跳过断线、移动、复制。补齐只读共享和两个可写的隔离目录后复跑。Android 首轮捕获顶栏跳变、窄高窗口预览为零、测试 JPEG 被扩长和舞台使用旧高度等失败。JPEG 对照改为只替换等长时间字段。两次主屏焦点超时均停止当次会话并清理，主屏恢复到原图枝预览版。未把运行器被终止产生的 Process crashed 算作应用崩溃或测试通过。重建虚拟屏后逐项执行。未跑全部 Android 测试类。

### 实机通过的方法

- `ViewingHistoryTest.renameKeepsTimeScopeAndOtherSourcesAfterReload`
- `index.DirectoryMigrationTest.preservesOldSlotsAndLearnsOpaqueParentsWithoutGuessingPaths`
- `index.FileExplorerIndexTest.favoriteVideoSearchFiltersBeforeExcludingOverlappingAliases`
- `index.FolderNavigationTest.changeStampInvalidatesCaptureTimeWithoutChangingSizeOrMtime`
- `source.DeleteFixtureDeviceTest.providerCapabilityRejectsFolderOrReadOnlyDocumentBeforeDelete`
- `source.DeleteFixtureDeviceTest.realLoopbackSmbDeletesVerifiedDisposableAndRemovesIndex`
- `ui.EditorDeviceTest.cropPreviewSurvivesShortWindow`
- `ui.EditorDeviceTest.editCancelUndoAndReopenPanels`
- `ui.PhotoExifDeviceTest.privateRoundTripPreservesImageAndRejectsUnsafeTags`
- `ui.ReaderLoadDeviceTest.staleNonemptyPageCanRetryWithoutCatalogChange`
- `ui.ReadingToolsTest.readerActionsKeepFullLabelsAndTouchTargetsAcrossLocales`
- `ui.ReplacementCacheTest.externalEditWithNewChangeStampReplacesSameSizeCachedImage`
- `ui.ViewerOverlayTest.nativePhotoActionTogglesToolsWhenTapGesturesDisabled`
- `ui.ViewerOverlayTest.readerHeaderInterpolatesBothDirectionsWithoutResizingPhoto`

### 构建与站点

使用仓库 Gradle 9.9.4 Wrapper 和 JDK 17。执行 `:app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug`，Lint 为 0 个错误、142 个警告。独立目录构建的 Debug APK 摘要分别以 `3b2904615638` 和 `9490ef99171c` 开头，解包后 254 个路径与逐项 SHA-256 一致。未验证正式签名包可重复构建。[Gradle Wrapper 校验说明](https://docs.gradle.org/current/userguide/gradle_wrapper.html)及 [AndroidX EXIF 发布记录](https://developer.android.com/jetpack/androidx/releases/exifinterface)供复查。

执行 Node 语法检查、Python 和 PowerShell 语法树解析、XML 与站点 JSON 解析。七语各 1008 个可翻译字符串，另有一个不可翻译的 Lanczos 3 名称。编号格式参数抽查未发现差异。使用 `site/build.py` 生成站点，`tests/site_feedback.py` 在本地模拟接口上执行，没有发送真实反馈。阅读工具栏的静态终态与旧版一致，重新采集的七张图经压缩后字节未变。

## 逐项审计与裁定

|编号|审计项目|审计意见|反审计意见|最终决定|是否直接修复／优化|验证证据|
|---:|---|---|---|---|---|---|
|1|媒体统计|部分刷新时 roots.total 可含旧照片，若用于可见数会偏大。|首页与浏览均扣隐藏冲突，total 还分配下一槽位，直接扣除会碰撞。|区分缓存总行数与可见数，未实测跨入口。|否|index/Index.java:192,197–211,958–971，Catalog.java:239,495。|
|2|排序与定位|名称 NOCASE 按文本，IMG_10.jpg 早于 IMG_2.jpg。|既有文本排序无自然序承诺，改动会牵连锚点和查询计划。|P3 待产品约定，未改排序。|否|core/BrowseOrder.java:indexSql，index/Index.java:1001–1051，主机 SQLite 两行对照。|
|3|边界与精度|系统媒体 date_modified 直接乘 1000，异常秒值可溢出。|正常时间不受影响，若改需同步 PHOTO_TIME SQL。索引总字节数拆高低位求和避免浮点舍入。|P2 极端时间未修。调整还会改变按列排序降级查询的筛选表达式，须先验证 OEM 提供方兼容性。|否|source/MediaAlbumSource.java:51,154,179,443,457；主机验算秒值 9223372036854776 的 SQLite 毫秒为正，Java 语义回绕为 -9223372036854775616；index/Index.java:213，主机验算 9007201402224643 及 Long.MAX_VALUE 饱和。|
|4|增量更新|相同长度、修改时间但 changed 已变时沿用旧拍摄时间。|touch 虽比较 changed，update 的 CASE 仍忽略。|P1 已修。等长 JPEG 保持原修改时间，仅更新变更时间，实机重新读取拍摄日期。|是|index/Index.java:Writer.flush；主机复现 changed 300→301，旧 SQL 保留 700，新 SQL 返回 -2。新增 FolderNavigationTest.changeStampInvalidatesCaptureTimeWithoutChangingSizeOrMtime。|
|5|来源追踪|EXIF 修改只失效单一索引，重叠 SAF 目录中可有同一文件。|256 KiB 是读取预算，SMB 不同共享无法安全凭同名判定。SAF 的同 authority、同 ID 和来源授权可复用。|补 SAF 别名失效及目录摘要版本更新，未测实体重叠目录。|是|Catalog.java:exifChanged，source/Sources.java:262，index/Index.java:invalidateCapture，index/CaptureTime.java:19–50 限读 256 KiB。|
|6|原始媒体对账|扩展名与 MIME 冲突时系统媒体查询和 Entry.kind 可能分歧。|仅 MediaStore 可考虑信任媒体类型，通用后缀规则须保留 .ts 文本保护。|未做真实卷对账。|否|core/Entry.java:kind，source/MediaAlbumSource.java:52,150–156。|
|7|多入口一致性|单条与批量文件改名的历史和进度迁移不同。|ReaderFiles 在可移动源已走批量，ExplorerMutation 单条未走。|随 #35 修复索引文件。|是|ReaderFiles.java:143–149，ExplorerMutation.java:240，Catalog.java:727,772。|
|8|视图复杂度|媒体窗口按 64 项分块，最多 12 个已完成页。搜索结果逐条创建视图，命中数大时需查控件增长。|窗口上限是数据页上限，不能推断屏幕 View 总量。|未测增长|否|ui/PageWindow.java:22–29,128–139，SettingsPanel.java:314–322|
|9|帧耗时|切换滤镜在工作线程生成图标，删除自定义滤镜仍在点击回调同步操作文件。|单个私有小文件删除不能证明卡顿，需实测 P50、P95。|已验证高度变化，未测帧时间分位数。|否|ui/ToneTools.java:798–815，GalleryPerfTest:91|
|10|首屏|P2：首页同时实例化画册、历史、设置，即使未打开设置也会构造主题、字号、阅读等控件。|同时构建有助首次切页。惰性构建要考虑恢复搜索、导航手势和状态，不可据此声称首屏慢。|冷启动、前台恢复、画册冷开、缓存重开和刷新均未测|否|MainActivity.java:119–142，SettingsPanel.java:169–244|
|11|更新效率|重排刷新所有阅读适配器，增量和页加载已局部通知。|重排可改变任意位置，盲目换成局部通知会错图。|保留重排实现，渲染量未测|否|ui/GalleryActivity.java:1388–1424,1653–1660，ShelfAlbums.java:124–145|
|12|组件复用|阅读栏直接采用新内容高度，长短文件名之间跳变。|按文本宽度试测会产生伪目标。只跟踪最终宽度的测量，并从当前高度反向。|已修。隐藏、脱离窗口和关闭系统动画时停止插值。|是|ui/ReaderHeader.java:27–106，ViewerOverlayTest.readerHeaderInterpolatesBothDirectionsWithoutResizingPhoto。|
|13|显示兼容|P1：默认裁切的固定栏挤占矮窗口，预览高度变为零。实机在内容高 320 dp 时 preview=0px，stage=850px。|仅旋转免重建不能解决空间不足。初修后预览 360px、舞台仍 850px，已改同轮测量。扣除上下固定栏后不足 60dp 时仍不能保证可用。|P1 已修，矮窗口预览已恢复，另测取消、撤销和重开工具均通过。|是|ui/EditorActivity.java:77–107,361–365，ui/CropTools.java:35,46,66，新增 EditorDeviceTest.cropPreviewSurvivesShortWindow，720×480 PNG，测 320/280/640dp 内容高。EditorDeviceTest.editCancelUndoAndReopenPanels。|
|14|无障碍|滑轨提供状态说明、跟踪取消和旧值同档处理，画面裁切四角只由触摸移动，缺少等效键盘操作。|固定比例选择可通过按钮完成，无法覆盖自由四角调节。|P2，未修自由裁切辅助操作|否|SettingsSlider.java:94–130,261–296，SettingsControlsRegressionTest:108–124,167–224，ui/CropTools.java:398–437|
|15|分层|阅读定位和翻页已分离，系统图库导出仍在图像解码类内，增加独立测写入的成本。|只读解码与导出可分测，未发现因此导致原件覆盖。|结构建议，暂缓|否|ui/ReaderLocator.java:25–57，ui/EditorSource.java:57–115|
|16|耦合|播放队列以静态快照共享，编辑器工具类和宿主双向依赖。|按会话设计且保留数有限，进程重建无法恢复内存队列，恢复需要重新核验权限。|P3，待明确是否要求跨进程保留|否|SelectionPlayback.java:25–63，ui/VideoActivity.java:93–108，ui/EditorActivity.java:263–299|
|17|内聚|GalleryActivity 同时协调分页、菜单、定位、系统确认和生命周期，修改互相牵连。|已有独立页窗、定位和播放类，单看行数不能判定业务错误。|暂不重构|否|ui/GalleryActivity.java:219–250,365–423,1358–1480,1718–1771|
|18|重复逻辑|多选和队列均要还原来源与条目身份，媒体层和图片编辑器另有访问校验。|身份拆包与每次真实读写前重新验权职责不同，不建议移除后者。|差异有依据，撤权中途未实测|否|SelectionPlayback.java:75–89，ui/GalleryActivity.java:311–315,1200–1235，ui/EditorActivity.java:52–59,124–145|
|19|异步状态|P2：定位和实际取页之间若顺序变化且行非空、ID 不符，openRequestedRow 不打开且不设失败；无后续版本更新时会停留加载。|新 revision 会重查，正常索引通知可恢复。若稳定版本不再变化，失败分支只检查查询失败或缺行，错行不能重试。建议清缓存页并允许手动重定位，避免无限重试。|P2 已修，注入错行重试通过。旧版因焦点保护中止，不能据此证明旧版崩溃。|是|ui/GalleryActivity.java:1446–1478,1598–1604,1638–1640,1659；ui/PageWindow.java:99–108；新增 ReaderLoadDeviceTest.staleNonemptyPageCanRetryWithoutCatalogChange，在真实索引稳定后注入过期非空页，验证重试前未显示邻项、手动重试后读回原 ID 且 revision 不变。|
|20|媒体数据模型|历史序列化丢失 changed，新版缓存键重开会缺少此维度。|长度前缀可隔离含分隔符的 ID。optLong(9,-1) 兼容旧行。|新增尾部可选字段，旧记录回退 -1。|是|ViewingHistory.java:59,135，core/HomePhotoId.java:4–13 用长度前缀隔离来源。|
|21|旧入口|旧首页字段分模式迁移，用锁和标记防止重复写入，扫描线程有旧名别名。|测试覆盖部分别名，未逐语言穷举旧名。|保留兼容逻辑|否|Prefs.java:161–175，SettingsPanel.java:242，SettingsSearchDeviceTest:85,164,205|
|22|数据源接口契约|对 MediaStore 未声明 OFFSET、SAF 游标为空或未加载完、SMB 枚举中含链接等情况逐一核查。各来源都有拒绝或回退分支。|首页 offset 为零，调用方仍限制行数。其他页若未声明支持偏移会重新查询后定位，未发现直接漏页证据。|保留，提供方兼容性未实测|否|source/MediaAlbumSource.java 304–340、473–493、605–641，source/LocalSource.java 50–79，source/SmbSource.java 142–177|
|23|算法效率|大偏移翻页需跳过大量行。|默认根目录可用槽位优化，过滤或隐藏项时不可机械替换。|未对真实设备做速度结论。|否|tests/index/bench_page.py 10 万行，窗口 128，先验逐行相等，交替 30 轮主机热查询，偏移 99840 中位 2.748 ms 对 0.111 ms。|
|24|SQL 与索引|跨目录名称排序在简化表用临时 B 树。|新增索引增加写成本，现有父目录与槽位查询均命中索引。|P2 暂缓，需 Android 查询计划。|否|主机 1 万行 EXPLAIN QUERY PLAN，image_children 与 sqlite_autoindex_images_2，index/Index.java:99,145–175,657–699。|
|25|数据库约束|多表无父子外键，部分扫描可暂留旧记录。|复合主键和槽位唯一约束已保障单源身份；不完整时保留旧项符合要求。|未实测孤立记录。|否|index/Index.java:81–103,161–178,1596–1627。|
|26|事务与并发|旧扫描和文件操作可能交叠。|写批次与 finish 各自校验令牌和事务，已提交的旧批次仍可见。|新增元数据失效与 revision 同事务，锁等待和实际竞态未测。|是|index/Index.java:1153–1179,1184–1242,1397,Writer.flush。|
|27|图片缓存|同 ID、长度、正修改时间即使 changed 已变仍重用像素。|原 ReplacementCacheTest 主动调用 removed，外换无事件时逐项哈希会拖慢首屏。|P1 已补内存、磁盘、旧预览版本键。所有指纹全相同且无删除事件仍不可识别。 实机回读新像素通过。|是|ui/PhotoRequests.java:70–94,176,231；新增 PhotoRequestsTest.changedStampVersionsContentButAccessTimeDoesNot、ReplacementCacheTest.externalEditWithNewChangeStampReplacesSameSizeCachedImage。|
|28|容量与资源|预览版本数据库限 2048 条，写队列限 256 个任务。分享单文件最大 512 MiB，缓存保留一小时。快速连续分享仍会占用多份空间。|版本记录上限不能约束 Glide 缓存与在途解码，也没有峰值 PSS 数据证明实际超限。|P2，容量分布和回收未测|否|ui/PreviewVersions.java 17–19、47–65，ReaderShareProvider.java 19–65，SourceReaderPool.java 56–130|
|29|外部存储|本地 SAF 使用持久授权，第三方提供方不假定文档 ID 是路径。SMB 请求超时设置为 12 秒。|模拟服务不能证明 DAVx⁵ 和真实 NAS 在延迟、断线情况下的表现。|提供方延迟、请求次数、掉线恢复均未测|否|source/SmbSource.java 58–76、82–123，source/LocalSource.java 50–79，source/Sources.java 250–289、581–605|
|30|画册导入|本机 SAF 先持久化，目录内容可读性依赖后续枚举。|保存失败有授权回退，addSmb(false) 为测试入口，正常入口会探测并校验并发。|未实测无效授权和残留。|否|source/Sources.java:75–97,127–152；SourceImportTest。|
|31|去重与幂等|收藏视频别名排除子查询未带名称筛选，别名旧名称不一致时可能漏结果。|两个别名已同步时不触发，照片分支有同条件过滤。|P2 已补视频别名名称筛选。|是|index/Index.java:homeFeed；主机 SQLite 对照， 旧名与新名双索引，新名查询结果由 0 到 1。新增 FileExplorerIndexTest.favoriteVideoSearchFiltersBeforeExcludingOverlappingAliases。|
|32|扫描恢复|刷新可能覆盖前一轮。|旧 run 取消并退役读取器，重试一次可控，持续写冲突需再刷新。|未做断线复测。|否|Catalog.java:160–209,325–332；SourceReaderPool.java:40–83。|
|33|故障隔离|并行扫描按提交顺序 drain，慢目录可阻塞后续发布。|保持确定顺序，子目录 IOException 标不完整并继续，根目录或运行时异常仍可中止。|P2 队首等待未实测。|否|index/ImageWalker.java:failed, Listing.drain, scanParallel；ParallelWalkerTest。|
|34|完整性与时效|部分扫描会同时展示新旧记录。|异常路径仅刷新已收条目，不执行成功 finish 的删旧操作。|保持原有保守策略，未实测撤权恢复。|否|index/Index.java:1167–1182,1596–1627；VisiblePhotoIndexTest.summaryTree。|
|35|文件与数据库一致性|索引单条改名未转进度、历史；批量仅换历史 ID 且可能改写阅读范围。|carryCover 与播放队列不迁移历史。重名目标旧记录应保留最新时间。|P1 已按来源和旧 ID 同步名称、进度，保留原范围。系统媒体和目录改名不在本修复内。|是|Catalog.java:updateRenamedIdentity，ReadingProgress.java:renamed，ViewingHistory.java:relocate；新增 ViewingHistoryTest.renameKeepsTimeScopeAndOtherSourcesAfterReload。|
|36|SMB 身份与会话|P1，命名账号导入时拒绝访客映射，之后重新连接共享时只认证，未再次检查降级。服务器改为访客映射后，读取或写入可能使用错误身份。|初次探测只验证当次连接，不能覆盖会话重建。来源池按键和代次淘汰旧连接，无法替代服务端身份检查。|已将检查移至每次认证后、连接共享前。保留原有空用户名和 guest 例外。真实访客映射未测|是|source/SmbSource.java 82–101、124–136，source/Sources.java 132–165，新增 SmbSessionIdentityTest 两项|
|37|文件权限|持久授权、提供方 flags 及最终调用的错误均有检查。只读目录不能仅靠界面判定。|授权和 flags 只表示有资格尝试，仍可能被 ACL 或临时撤权拒绝。|保留写前复核，实际只读 ACL 未测|否|source/LocalSource.java 125–159、318–344，source/Sources.java 544–562、630–636，source/ExifTarget.java 85–107|
|38|授权范围|按图片和视频分别检查授权。部分授权不复用系统画册缓存。EXIF 无原件权限时先请求权限再重读，防止把脱敏内容写回。|按次检查与读取前验证不能证明后台撤权后所有已绘制图片已清空。|部分授权、换选、前后台切换及撤权重授未实测|否|source/Sources.java 459–531，LibraryShelf.java 621–647，ui/PhotoExifDialog.java 72–78、137–145、223–232|
|39|不可信输入|SMB 层按目录组件校验，拒绝链接。字体导入限 32 MiB，编辑器输入限 64 MiB。|上限只约束输入，不能证明所有解码峰值可控。单条变更遗漏的父级检查并入 #51。|保留已有上限，损坏样本与异常路径未穷举|否|source/SmbEndpoint.java validName、normalize，source/SmbSource.java 147–175、321–336，UiFonts.java 26、54–64，ui/EditorSource.java 31–60|
|40|凭据及组件|凭据使用 Keystore 和来源绑定的认证数据。应用禁止备份，分享提供方未导出，未见明文凭据写入该路径。|临时 URI 授权仍然可读，应结合共享对象和清理时限判断。|未发现需改的明文落盘路径，签名核验由 #45 记录|否|source/CredentialVault.java 22–71，AndroidManifest.xml 11–21，ReaderShareProvider.java 60–80|
|41|隐私残留|移除画册会移除登记记录并尝试释放目录授权，未见同步删除历史、索引、预览物理文件的逻辑。诊断事件最多 64 条。|残留数据和当前界面可访问范围不同。重新添加来源时可能需要原历史，不能擅自清除。|P3，需明确移除是否同时抹除本地记录|否|LibraryShelf.java 480–504，source/Sources.java 413–428，Catalog.java 170–182，Diagnostics.java 46–74|
|42|关键操作结果|SMB 删除区分明确拒绝和提交后响应丢失。移除画册遇到 SecurityException 后继续移除登记，未回读授权。|先前已撤权也可能触发异常，不能直接判为授权残留。|P2，建议单独回读授权并在仍存在时提示。失败注入未测|否|source/SmbSource.java 267–283、478–491，source/Sources.java 413–428，LibraryShelf.java 490–502|
|43|测试质量|已有退出码、非零完成数、跳过及失败文本检查。若日志有一次成功状态和 OK (2 tests)，旧逻辑也能返回成功。|同意核对状态、numtests 和最终 OK 数。三者一致仍无法证明预期用例未被过滤，还需比对请求的类和方法与实际成功用例。参数缺失导致的 Assume 跳过不能算通过。|已修。设备脚本交叉核对请求类或方法、成功状态、numtests 与最终 OK 数。仍需逐项核实各测试内部断言。|是|tests/run-device.ps1 82–118、146–155，IsolatedRunner.java 32–45 本轮实机单项执行及状态回读，见下表。|
|44|依赖与供应链|Wrapper 指定 9.9.4 及 SHA-256，工作流固定 action 提交，构建文件也列明直接依赖版本。|这些设置不能锁定传递依赖。基线文件树未找到 gradle.lockfile 和 verification-metadata.xml。未逐个检查安全公告，不能声明全部依赖安全或最新。|P2。离线解析发布运行时依赖成功，未改版本。未覆盖全部传递依赖的公告及校验元数据。|否|gradle/wrapper/gradle-wrapper.properties 3–8，app/build.gradle 35–47，.github/workflows/android.yml 30–45 settings.gradle，:app:dependencies --configuration releaseRuntimeClasspath，AndroidX ExifInterface 官方发布记录。|
|45|构建与追踪|签名证书、包名、标签版本名、预览短提交和 SHA-256 都有检查。|同意校验 APK versionCode 与仓库的十进制值。仅校验相等不能拦截两边同时回退，正式发版仍需与前一正式版比递增。哈希只能验证归档字节，不能代替同提交重复构建。|P2。版本码由 82 增至 83。两次 Debug 整包字节不同，解包内容相同。没有宣称可逐字节复现。|否|.github/workflows/android.yml 74–95、117–124、156–171，app/build.gradle 11–15 同一工作树、JDK 17，两个独立输出目录，见构建记录。CI 尚不自动比较前一正式版版本码。|
|46|索引迁移|DirectoryMigrationTest 在旧库上检查已有条目、非路径 ID、父级及页内定位。|主执行者报告 v1 样例通过，不能外推其他版本到当前版，也未覆盖授权、阅读记录、用户偏好及封面。|旧版 v1 样本通过，其余版本和用户数据库未逐库实测。|否|app/src/androidTest/java/dev/picbranch/index/DirectoryMigrationTest.java 15–58，index/Index.java 110–140 DirectoryMigrationTest.preservesOldSlotsAndLearnsOpaqueParentsWithoutGuessingPaths|
|47|升级与渠道|预览、正式和测试包名不同，独立安装符合渠道设计。|分离包名也允许重复安装。交付时要核对用户、同签名覆盖、持久授权、安装 APK 哈希及唯一桌面入口。不要为消除重复而无保护卸载。|保留原有滚动版渠道，安装时核对包名、签名、授权、SHA-256 和唯一入口。此报告在发布前生成，不将后续安装记作已测。|否|app/build.gradle 10–29，AGENTS.md 实机交付规则 基线 dev.picbranch.preview，82，2.36.0-test.83a30494。|
|48|故障诊断|Diagnostics 仅持久化枚举和时间，限制记录长度与留存时间。|现有崩溃入口不等价于 ANR 检测，也没有区分原图回滚成功与恢复不确定的专门事件。建议增加独立枚举，保留脱敏边界，不记录路径或异常原文。|已补原图写入回滚成功和恢复不确定的独立事件。ANR、实际进程被杀与恢复链路未验证。|是|Diagnostics.java 11–43、58–88、111–119，source/ExifTarget.java 117–134 source/ExifTarget.update，ui/PhotoExif.saveOriginal，Diagnostics.Event。|
|49|恢复与数据保护|写 EXIF 前在应用私有目录同步原件。写入失败尝试同一句柄回滚。不能确认时保留文件。|保留私有备份只能辅助人工恢复，普通用户没有直接恢复入口。|P2，掉电、中断和人工恢复未实测|否|ui/PhotoExif.java 151–183，source/ExifTarget.java 117–161，ui/PhotoExifDialog.java 237–246|
|50|实机隔离|脚本和运行器检查隔离包与非零虚拟屏，监测主屏测试窗口及焦点超时。|最新项目规则允许用户正常切换应用，不能要求始终停留在原窗口。脚本存在不能替代设备窗口回读。|保留并行使用规则。两次超时触发隔离保护，清理后在新建虚拟屏分项复测。|否|AGENTS.md 主屏并行操作规则，tests/run-device.ps1 14–79、120–152，IsolatedRunner.java 32–89，tests/fixture_device.py 23–61|
|51|原始文件变更|P1，看图确认删除、资源管理器单条操作及非路径 SAF 改名在确认期间被同路径新文件替换时，旧 ID 仍可命中。旧入口没有比对大小或修改时间。|索引 contains 只能证明旧 ID 存在。多选有元数据校验，看图页可移动来源改名已走批量保护，不能覆盖其余单条入口。|已将单条删除及改名传入原 Entry，复用来源检查，非路径 SAF 不解析父路径。相同名称、大小和修改时间的替换仍无法识别，目录子项竞争未消除。|是|ui/GalleryActivity.java 1260–1301，ui/PendingDelete.java 29–41，Catalog.java 727–734、902–922、985–1004，ReaderFiles.java 143–147，source/LocalSource.java 318–331，source/SmbSource.java 252–275、294–312、427–434。DeleteFixtureDeviceTest 增补大小不符拒绝及原件回读 一次性 SMB 样片先拒绝错误大小，回读原件后再正常删除。未实测本机 SAF 授权目录。|
|52|图像保真|原生静态解码限制长边和像素量，支持八方向，图片编辑导出固定 sRGB，不能保证动画和 HDR 原样导出。|另存静态图与原件 EXIF 写入是独立路径，不能把导出限制归为原件受损。|已知限制，未完成全样本对照|否|ui/NativePictureDecoder.java:53–98，ui/EditorSource.java:45–65,89–115，ui/PhotoRequests.java:274–315|
|53|定位与选择|资源管理器保存路径、搜索、锚点和待授权请求，普通多选集合未存，旋转重建会清空。|重建后盲目恢复删除目标有风险，是否保留普通选择需产品决定。|P3，权限变化时仍须清除|否|ExplorerActivity.java:60,192–222,501,548–566,1125–1138，ui/ReaderLocator.java:39–55|
|54|播放与手势|已按令牌取消旧翻页请求，读图失败停止幻灯片。视频播完后重新连接清除 ended，从头暂停。|VideoPositionTest 明确要求断开清除结束态，不当作进度丢失。|保留，未实测长时播放及跨屏恢复|否|ui/ReaderPlayback.java:71–113,273–282，ui/GalleryActivity.java:1620–1622，ui/VideoActivity.java:227–242,519–527，VideoPositionTest:49–53|
|55|国际化与展示|站点对每个语种检查资源存在并计算图片内容摘要。|文件名和摘要不能验证 UI 语言、版本和真实操作。受影响的场景需逐语整图核对，点击原图还要检查实际落地资源。历史横幅和设计草图不得算作该轮实拍。|已更新 7 种语言的阅读工具栏和编辑器，共 14 张。未逐个重录历史场景、设计原型和所有运行时对话框。|是|site/build.py 20–36、159–181，site/index.html，docs/media/l10n ReaderHeader 与 EditorActivity，七语 README、site/build.py，14 张原尺寸整屏图。|
