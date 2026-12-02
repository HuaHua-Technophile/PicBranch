# C 的交叉审计

## A · 目录授权、共享连接与读取

| 代码与测试 | 触发条件及影响 | 修复、复核与复测方法 |
| --- | --- | --- |
| `source/LocalSource.java` 的 `list`，`source/SourceDeviceTest.java` 的 `partialProviderStillPublishesLaterSiblingsAndHonorsCancel` | 原实现遇到一条缺少名称、ID 或 MIME 的记录即退出当前 Cursor。若合法图片排在后面，即使能读取也不会进入网格。 | A 修改后，无法识别的条目会标记为部分结果并跳过，缺 MIME 的有名条目交给索引层按文件名识别。C 复读了遍历和测试。用例将坏行置于合法行之前，断言后续两项均发布、目录以未完成退出，再在首项后取消。 |
| `source/SmbSource.java` 的 `list/open/close`、`source/SmbEndpoint.java`、`source/CredentialVault.java` | 嵌套目录的同名文件需要独立身份。连接断开、密码错误和共享权限错误都可能发生在读取期间。 | C 检查了相对路径的构造、只读打开标志、认证后会话和流句柄的释放，以及对外错误字符串。凭据存储经 Android Keystore 和 AES-GCM，记录密钥绑定到关联数据。复测入口为 `SmbIntegrationTest.manifestCancellationAndTransportLoss` 和 `SourceDeviceTest.vaultPersistsWithoutPlaintextAndRejectsTamper`。 |
| `source/Sources.java` 的 `label`、`MainActivity.gallery`、`ui/GalleryActivity.onCreate` | 提取已保存 SMB 位置名会解密连接记录。图库在主线程重复执行此步骤会拖慢首屏。 | C 已复用首页随 Intent 传递的显示名，直接进入图库时转到后台解密。复测时分别从首页和仅带 key 的测试入口打开离线共享。 |
| `source/SmbSource.config` 的 SMBJ 接收回调 | A 在兼容性试验中发现库内响应处理可能抛未检查异常。Android 后台接收线程的未处理异常会结束整个看图进程。 | C 复读了新的接收回调及其到 Catalog 和 Glide 的错误链。回调内的运行时解析异常转为固定文本的传输异常，无原始异常信息。目录继续显示未完成状态和旧索引，原图失败可以重试。 |

## B · 递归、索引与刷新

| 代码与测试 | 触发条件及影响 | 修复、复核与复测方法 |
| --- | --- | --- |
| `index/ImageWalker.java` 的 `isImage`、`index/ImageWalkerTest.java` | 原筛选器接受任意 `image/*`。同一份带 MIME 的 SAF 清单和仅有扩展名的 SMB 清单对 TIFF、SVG 产生不同结果，默认图像解码器也无法显示这些文件。 | B 统一了有后缀文件的选择规则，仅无后缀条目回退到明确支持的 MIME。C 复读了方法和三个 JVM 用例。复测覆盖正反例、错误 MIME、无后缀图、重复子目录和超过 8000 层的循环目录树。HEIC、AVIF 的解码依赖运行设备。 |
| `index/Index.java` 的 `scan/finish/compact`、`index/IndexTest.java` | 启动前已被取消的队列任务可能把旧的完整索引标记为扫描中。在删除失效项后，分页和同一图片的下标需要一致。 | C 检查了初始化写事务内的取消检查、事务内完成删除和按原序紧缩的窗口循环。复测入口为 `anAlreadyCancelledRefreshCannotInvalidatePreviousGeneration` 与 `pruningCompactsMultipleWindowsAndKeepsStableRelativeOrder`。 |
| `index/Index.java` 的 `Writer.flush` 与 `page/position` | 对已存在的大批图片反复尝试新增或按偏移跳过记录，会放大刷新及看图代价。 | C 复读了最终按主键更新、仅在未命中时新增的事务，以及按唯一序号范围取页的 SQL。跨目录顺序由网格和看图共同读取。完整性用例按分页拼接结果、已知 ID、索引数量和元数据共同核对。 |

## A/B 对 C 的复核

- A 发现 Glide 请求在连接前或连接中被取消后可能没有完成回调，且持锁关闭 SMB 流可能阻塞 UI。C 在 `PhotoRequests.Read` 中补齐取消回调，慢关闭移到锁外。A 已复读修复。
- B 发现查找锚点期间再次旋转或完成刷新会丢失原图位置，完成扫描后也可能重置缩放。C 在 `GalleryActivity.resolve`、`onSaveInstanceState` 和 `saveCurrentZoom` 中保留待恢复 ID、网格偏移和缩放，用户开始滑动时撤销旧的恢复操作。B 已复读修复。
- B 发现文件缺少修改时间时，开始新一代扫描会使旧 Glide 资源缓存键失效，断线重开时已看过的图也会空白。C 在 `PhotoRequests` 和 `PreviewVersions` 中为此类文件保存最近成功解码的版本。文件大小、源 ID、文件 ID 和缩略图/看图规格共同标识预览；新请求并行读取历史磁盘预览并获取当前内容，成功后更新版本。后台队列和数据库设有上限，带修改时间的文件仍走原缓存路径。设备回归 `PreviewVersionTest.offlineUnversionedPreviewSurvivesNewGenerationAndNewBytesReplaceIt` 检查清除内存后断线、同尺寸图片替换、再次断线的画面颜色及持久版本。
- `GalleryDeviceTest` 覆盖跨目录同名图片的触摸翻页、重建、返回，以及同一台设备上 360dp 和 840dp 网格尺寸。尺寸测试在 Activity 内调整 RecyclerView 并核对第 211 张图片在重建后的可见性。整机平板布局和图像读取时延需要独立设备记录。
- 总工程 Agent 用真实图片单指滑动发现原图适配屏幕时短横滑偶尔仍停在第 1 张，亲自修改了 `ZoomImage.onTouchEvent`。C 复核了事件顺序。默认倍率时父分页容器可以看到第一段横向位移，第二指落下时图片立即阻止父容器拦截，放大后单指仍先平移。专用设备用例 `PinchAlbumTest` 注入两指张开和合拢事件，以倍率变化和原页位置同时作断言。
- C 审阅 Glide 4.16 源码，发现默认 centerCrop 可能因狭长全景图的短边而解码数千像素长的中间位图。总工程 Agent 亲自为缩略图限制中间解码比例，并为原图改用 centerInside，避免小图在解码阶段被放大。C 复核了在线请求和历史预览使用一致的变换，新增全景图两种方向的采样系数、8192×96 位图的方形输出和 640×480 原图冷读/断线重开像素尺寸测试。[Glide 4.16 的变换实现](https://github.com/bumptech/glide/blob/v4.16.0/library/src/main/java/com/bumptech/glide/request/BaseRequestOptions.java)

C 使用 JDK 17 和 JUnit 4.13.2 独立编译、执行了 `ImageWalkerTest` 和 `SmbEndpointTest`，得到 `OK (4 tests)`。C 也复读了总工程 Agent 运行产生的设备日志，其中 `GalleryDeviceTest` 两项及 `PreviewVersionTest` 的四阶段像素回归均通过。设备型号、离线共享验收和整机性能见测试报告。

`OfflineAlbumTest` 的四次显式设备运行均通过。本地撤销测试目录只读授权及 SMB 断线后，网格加载了真实缓存缩略图，完整的 192 项已知清单仍在，页面显示扫描未完成。通过系统目录选择器恢复本地授权、恢复共享连接后，两个目录重新扫描完成并再次核对了 192 项清单。离线用例的计时包含 `ActivityScenario` 等待，仅代表测试观察到图片的时间上界。

C 复读了 `PinchAlbumTest` 的本地、SMB 两次独立运行日志，均为 `OK (1 test)`。最终通用设备套件中，扩充后的 `PreviewVersionTest` 两项均通过，覆盖全景采样及小图无放大解码和缓存回退。

整页平板宽度验收使用红米 K80 Pro 的默认显示器。系统拒绝在应用私有虚拟副屏启动图库后，总工程 Agent 临时调整默认显示参数，运行 `TabletWindowTest` 的 `tablet=primary` 模式。整页实测宽度为 1024 dp，1280 px 的网格按视口显示 9 列，打开后的原图为 640×480。原图中心像素、返回网格均通过断言。总工程 Agent 已将系统显示恢复为 1440×3200、600 dpi 并读回核对。物理平板的触控和厂商窗口行为仍待实测。

生产代码文件位于 `app/src/main/java/dev/picbranch/`。测试分别位于 `app/src/test/java/dev/picbranch/` 和 `app/src/androidTest/java/dev/picbranch/`。

## 1.2 增量复审

- B 的设置和色彩矩阵经 C 独立审阅，C 在临时目录重新编译并运行 `ToneMatrixTest`，3 项通过。B 复查图库后指出，原始尺寸读取失败和排队请求被淘汰都可能留下失效标记。C 将已完成、待处理和失败状态分开，校验异步请求身份，允许显式重试和刷新后重测。B 已复读修订。
- 总工程 Agent 的真机测试发现，从看图返回后立即切列表可能丢失刚查看的照片。C 修改 `GalleryActivity`，在用户主动滚动前保留该图的 ID 和位置作为切换锚点。重跑 `ReadingToolsTest` 的直接定位、轻触、胶片带、进度条、列表锚点以及四种渲染矩阵，2 项通过。
- C 复核首页的窗口版本检查和单条目录分页 SQL。首次审阅发现夹在多条查询之间的扫描提交可能混合两个快照，快速切换也会积压已失效的来源查询。总工程 Agent 将一页目录和文件放进同一条有界查询，并在后台开始及逐来源读取前检查请求版本。C 提取生产 SQL，用重复中文名称、两个父级及空目录的已知清单，对 1470 组偏移、页大小组合逐一比对，结果一致。
- C 用独立 Chrome 上下文运行 1.2 单文件原型，五种完整路径和十组手机/平板暗色离线检查均通过。C 发现旧概览未拍到校片台的右侧检查区。A 改用宽视口重拍后，C 确认总览同时显示左侧候选与右侧原图，并新增五种设置路径的实拍。

## 2.0 阅读器增量复审

- C 用 JDK 17 独立编译运行 `ReaderLogicTest`，3 项通过。测试核对了七套模板、文件名含美元符号时的替换、未知元数据占位、907 张随机抽取一轮无重复，以及按真实图片身份前后回退。
- `ReaderNavigationTest` 使用后来追加文件的两个真实索引分组。设备验证追加至平铺末尾的 A16 仍是 A15 在本目录内的下一张，随后进入 B0，反向回到 A16。两项设备用例也覆盖了底部胶片与进度条并存、幻灯片遵循设置的播放顺序和暂停、两轴自由滚动、回看进度和重建。首轮长卷试验暴露了动态修改行高时替换 RecyclerView 内部布局参数的问题。C 保留原参数对象再修改尺寸，复测通过。
- B 独立审查发现，失焦后异步文件夹定位仍可能回写；切换阅读器还会让隐藏的完整图片区保留位图。C 为前后台和窗口焦点切换增加失效标记，分页、横卷、纵卷切换时只挂载当前阅读器的完整图片适配器。进入网格会释放两种阅读器对完整位图的引用，清掉视图采样缓存和回收池；Glide 自身的内存缓存仍按预算管理。EXIF 解码设置变化时可见缩略图也会重新加载。
- A 审阅删除回调和索引分组，指出同进程重建后可能沿用系统相册旧计数。C 让系统相册在重建和后台恢复时重新查询可见范围，并在已选图片不再可见时返回网格。删除确认始终绑定来源和文件 ID，取消不会触发写入。跨系统相册使用受当前授权限制的相册顺序。
