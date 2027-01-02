# 图枝 2.46.1 全项目审计

审计基线为 68e421a，应用源码与 2.46.0 相同。图枝在单台 Android 设备上浏览本地目录、系统媒体与网络共享。本轮重点检查长列表刷新和跨来源操作失败后的恢复。遍历 1455 个跟踪文件，按入口与风险深入核查，未逐行审读所有源码，也未逐张复核公开图片。

## 处理结果

- 未发现已证实的 P0 或 P1。优先复核 #51。确认操作期间，MediaStore 同一 URI 的内容可能变化。单项删改和批量删除的校验范围不同，尚未用可丢弃媒体复现。
- 修复 #13、#19、#37、#53。移除重复权限判断、列表重载和编辑器转发方法。复用裁剪、曲线及设置按钮测量对象。生产 Java 删除 94 行、新增 88 行，设备测试新增 57 行，无新增依赖。
- #14 手柄的独立无障碍定位、#33 单线程慢来源超时和 #55 七语展示更新仍待验证或处理。未把静态检查等同于实机通过。

## 验证记录

|范围|计划|执行|通过|失败|跳过或中止|
|---|---:|---:|---:|---:|---|
|JVM 常规任务|156|152|152|0|缺少共享时跳过 4 项|
|补跑上述 SMB 用例|4|4|4|0|0|
|Python 隔离检查|5|5|5|0|0|
|23013RK75C 基线核心、索引、来源、解码|135|135|135|0|0|
|K80 Pro SQL 微基准|1|1|1|0|0|
|K80 Pro 修复后专项和复检，含重复|45|45|45|0|0|

两次中止的设置整组测试单列。每次计划 9 项，Android 15 设备通过 3 项后中止第 4 项，Android 17 设备通过 4 项后中止第 5 项。主屏焦点超过 4 秒未恢复，隔离脚本停止进程，日志中的进程中断不作为应用崩溃证据。K80 Pro 随后单项执行 9 项均通过，计入上表 45 次。测试用 Escrcpy 非零虚拟屏和 dev.picbranch.audit。未采集主屏画面。

Gradle Wrapper 执行 assembleDebug、assembleDebugAndroidTest、testDebugUnitTest、lintDebug。Lint 0 错误，138 条警告，较基线减少 7 条。主机使用 JDK 17、SDK 37。SMB2 在 127.0.0.1 使用独立可丢弃共享，测试服务器适配 Windows 文件句柄，复制、冲突、移动、删除、断线和重开均有断言。未测试真实 NAS 的服务端权限变化。

K80 Pro 上 IndexBenchmarkTest 使用 8192 行、每批 96 行、同库热缓存。7 轮刷新两种算法的中位数分别为 203.855 和 76.704 毫秒。末页从 8096 开始，31 轮 OFFSET 与槽位查询的中位数分别为 0.258 和 0.085 毫秒。仅比较测试内两种算法，不能据此推断本次更新提速。未测进程冷启动、画册缓存重开及完整后台扫描的端到端耗时。

重点回归包括 ExplorerStartupTest 的只读单选与多选、删除取消及失败恢复，SourceRetentionDeviceTest 的授权缺失与 SMB 登记状态，BrowseSelectionDeviceTest 的拖动，SettingsDialogSpacingDeviceTest 的不同宽度，以及 ReadingToolsTest 的七语控件。合成目录不具备真实写授权。已有删除确认用例通过测试反射模拟先显示操作、再失去授权，未给应用授予额外写权限。

## 逐项结果

生产 Java 路径默认相对 app/src/main/java/dev/picbranch，设备测试相对 app/src/androidTest/java/dev/picbranch。行号以基线为主，新增用例按方法名定位。表中保留原审计意见，最终决定列记录交叉检查后的处理。

|编号|审计项目|审计意见|反审计意见|最终决定|是否直接修复／优化|验证证据|
|---|---|---|---|---|---|---|
|1|统计口径|画册架分开统计图片与视频，普通文件另算。|直接目录和递归结果不能直接相减来判断漏项。|保留，未做四类实机对账|否|index/Index.java:206–217、889–914，core/AlbumStats.java:3–15|
|2|排序定位|名称按 NOCASE 和 ID，数字按字符排序。|没有自然排序约定，改动会破坏历史锚点顺序。|保留，跨页及随机定位未实测|否|core/BrowseOrder.java:29–34，index/Index.java:692–695。SQLite 的 IMG10 排在两条 img2 之前，后两条按 ID|
|3|边界精度|拆分高低位避免直接浮点汇总丢精度。|总和超长整型需饱和，不能简化成直接 SUM。|最小表达式通过，其他边界未验证|否|index/Index.java:220–234。SQLite 样本 2^53+1、7、9 合计 2^53+17，加 Long.MAX_VALUE 后饱和|
|4|历史增量|新扫描换令牌，成功结束后才删除未见项。|部分扫描保留旧项符合断线恢复要求，不能提前清空。|静查保留，未做重建比对|否|index/Index.java:1244–1272、1712–1740|
|5|来源追踪|封面优先选中项并回退首张，媒体时间按列换算。|媒体日期可能缺失，不能把回退时间当原始 EXIF。|保留，真实缺字段源未测|否|index/Index.java:206–216，source/MediaAlbumSource.java:153–159、182–189|
|6|原件对账|目录遍历按来源条目 ID 判重。|索引自身不能证明原件无漏项。|独立原件清单未核对|否|index/ImageWalker.java:81–91，index/Index.java:83–86|
|7|多入口一致性|列表、计数和定位均路由到对应来源。|历史与继续阅读可能跨查询时点，静查不足以认定一致。|跨入口结果未验证|否|Catalog.java:567–615、743–756|
|8|视图复杂度|快速滑块直接绘制，不为每个条目创建附加控件|网格与列表仍有各自布局成本，不能从源码推断峰值视图数|保留复用，实测未验证|否|MediaRecyclerView.java:87–105，ExplorerRows.java:202–229|
|9|渲染性能|滚动时重排淡出回调，毛玻璃使用独立场景|仅在最后 180ms 请求逐帧淡出，未证明卡顿|未验证，缺帧耗时和卡顿率|减少绘制与测量分配，未量化帧耗时|MediaRecyclerView.java:68–78、87–95，GlassPane.java:161–174、344–356|
|10|首屏加载|首屏初始化数据源和索引对象，设置预热在稍后执行|对象构造不能等同于完整扫描，首页分页由后台读取|未验证冷开、重开、扫描首批和完整刷新耗时|否|App.java:16–26，MainActivity.java:85、432，HomePhotoFeed.java:402–441|
|11|更新效率|窗口数据变化时整表刷新|日期头、代际和首块一致时只通知相邻区间，盲改局部刷新可能显示过期封面|无需无条件替代全量刷新，性能未测|否|ExplorerRows.java:133–162|
|12|组件复用|首页和画册共用状态标签，画册标签层与顶栏同级|收藏页还复用返回按钮，保留顶部高度只适用于该按钮|结构符合，收藏切换与大字号未实测|否|BrowseVisual.java:22–35，ExplorerActivity.java:334–335，HomePhotoFeed.java:488–508、552–566|
|13|显示兼容|P2 短列表没有手柄时日期仍向左额外缩进 40dp，窄屏优先压缩日期|48dp 能避让长列表手柄，短列表不需要额外保留|仅在列表支持快速拖动时避让手柄。|已修，短列表窄屏未逐像素验证|ScrollDate.java:116–129，MediaRecyclerView.java:63–65|
|14|无障碍|P2 滑块使用画布、手势，无独立可聚焦节点或快速定位动作|列表原生滚动和状态标签礼貌播报仍可用，读屏能否按比例跳转未经证实|需验证读屏及键盘的等价操作，不宣称已覆盖|待验证|MediaRecyclerView.java:23–53、87–105，BrowseVisual.java:29，SettingsSlider.java:94–117、286–309，render/AdjustmentSlider.java:39–59|
|15|架构分层|界面通过 Catalog、PageWindow 加载，阅读器另有定位执行器|各自生命周期不同，合并执行器可能影响取消隔离|保留现有职责，未验证所有跨层依赖|否|App.java:21–26，HomePhotoFeed.java:415–433，ui/PageWindow.java:18–31，ui/GalleryActivity.java:93–95|
|16|代码耦合|滑块的抓取回调和各列表的恢复状态存在交互约束|不同入口分别管理锚点、恢复序号，统一业务状态会扩大改动范围|让列表统一暴露能否恢复锚点，见 #19|已修|ExplorerActivity.java:300、322–325，HomePhotoFeed.java:260、282–286，ui/GalleryActivity.java:656、673|
|17|模块内聚和复杂度|ExplorerRows 三参 replace 只在清空时使用，单纯补默认参数|四参方法已有时间轴语义，删重载需显式传空时间轴|删除三参重载，清空时明确传入空时间轴|已精简|ExplorerRows.java:129–131、140，ExplorerActivity.java:754、805，HomePhotoFeed.java:441|
|18|重复业务逻辑|P3 设置搜索写死两套字号数字，预设已有相同值|当前数值一致，静态搜索并未出错|保留当前搜索别名，避免调整预设后旧字号失去匹配。|本轮未改|DisplayTextSize.java:11–12、30–40，SettingsSearchCatalog.java:189–190|
|19|状态和异步竞态|P2 快速拖动直接定位，抓取后启动的异步刷新可能把用户带回拖动中途位置|按下会递增手势版本，可挡住此前请求，但首页忽略零位移布局通知，快速拖动期间列表状态可能仍是空闲|读取前与恢复前都检查手柄状态，避免后台刷新覆盖拖动。|已修。按住、释放和取消状态通过，未注入乱序回调|MediaRecyclerView.java:30–46，HomePhotoFeed.java:260、286、411–412、446–448，ExplorerActivity.java:651–652、775–776|
|20|媒体数据模型|条目区分 ID、父级、媒体类型和毫秒时间。|系统修改时间以秒读取，拍摄时间为毫秒，不能直接合并取值。|保留，静查|否|core/Entry.java:6–25，source/MediaAlbumSource.java:153–159|
|21|兼容层|保留搜索别名和旧版中间字号|直接替换为最近档会写坏原选择，不能靠删除兼容逻辑精简|保留，旧版首开及逐项搜索未实测|否|SettingsSearchCatalog.java:16–30、93–105、177–195，DisplayTextSize.java:30–40|
|22|来源契约|MediaStore 对不支持偏移量的提供方重新查询后手动定位。|支持分页时可减少查询，删除回退会返回错误页。|保留，未测全部提供方|否|source/MediaAlbumSource.java:318–355，source/LocalSource.java:51–86|
|23|算法效率|深目录以队列枚举，日期排序不一定走名称索引。|不能用小样耗时推断大库表现。|未做分规模跑分|否|index/ImageWalker.java:57–69、95–103，index/Index.java:983–1007|
|24|SQL 与索引|名称顺序可用 image_name_order。|冲突排除、倒序和筛选都可能改变计划。|补测 8192 行热缓存，未覆盖全部查询计划|否|index/Index.java:99–101、692–695。SQLite 上 SELECT id FROM images WHERE source=?1 ORDER BY name COLLATE NOCASE,id LIMIT ?2 OFFSET ?3 命中 COVERING INDEX image_name_order|
|25|数据库约束|按来源隔离主键和槽位。|父子引用依赖应用维护，主键不能排除孤立项。|唯一性小样通过，孤立项未实测|否|index/Index.java:80–108。SQLite 同源重复 ID 和槽位均报 IntegrityError，跨源同 ID 可写入|
|26|事务并发|令牌保护过期写入，最终清理在事务内。|事务不能覆盖外部文件系统，须保留失败修复路径。|保留，并发压力未测|否|index/Index.java:1244–1272、1525–1535、1712–1740，Catalog.java:1146–1164|
|27|图片失效|删除按文件、重新导入按来源切换缓存版本。|外部静默替换且所有元数据相同，仍要依赖显式刷新。|保留，像素级对照未测|否|PhotoEpochs.java:28–56，Catalog.java:188–192|
|28|容量与资源开销|页窗口每块 64 项，缓存 12 页，快速滑动时淘汰队列旧请求|页数上限不能证明解码内存受控，已运行的慢读取仍可能占线程|保留上限，PSS、队列峰值和回收未测|否|ui/PageWindow.java:22–27、148–159、188–212，ui/GalleryActivity.java:1818–1835|
|29|外部存储|SAF 空游标、加载中和错误状态分开处理。|SAF 挂载的实际网络错误不一定按约定上报。|回环 SMB2 断线与重开通过，未测真实 NAS 和 DAVx⁵|否|source/LocalSource.java:59–84，source/SmbSource.java:82–105|
|30|导入质量|持久授权前后复核，写入失败可释放新增权限。|持久权限并不保证目录可完整枚举。|保留，无效目录实机未测|否|source/Sources.java:80–109、122–136、148–171|
|31|去重幂等|同区域、路径的授权别名在首页查询时合并。|SMB 大小写不同可指向不同文件，不能统一转小写。|保留，重叠授权实测待补|否|index/Index.java:635–658，source/Sources.java:682–687、705–731|
|32|调度恢复|刷新停止旧枚举、拍摄时间任务并关闭旧连接。|关闭请求未必能立即结束提供方阻塞。|保留，取消后迟到未实测|否|Catalog.java:196–219、238–247，index/Index.java:1244–1272|
|33|故障隔离|并行子目录有 45 秒空闲保护，部分 I/O 故障继续访问兄弟目录。|根目录和单线程扫描不受同一超时保护。|P2，未复现卡死，暂不改超时策略|否|index/ImageWalker.java:57–80、94–103，source/SmbSource.java:58–61|
|34|索引时效|部分遍历仅提交已发现项并抛错，不执行完成态清理。|旧记录存在不代表可以读取原件，须独立核验授权。|静查保留，掉线重连未测|否|index/Index.java:1257–1272、1712–1740，source/Sources.java:366–381|
|35|文件与库一致性|原件删除成功后索引失败，会标记需刷新。|失败后的历史、封面与播放列表恢复需故障注入验证。|保留，故障注入未测|否|Catalog.java:1113–1164|
|36|SMB 会话|按端点核验目标，连接失效后要求重新建立。|现有会话复用仍需测试凭据轮换和不同账号。|静查保留，未连接真实共享|否|source/SmbSource.java:82–105、127–142，source/Sources.java:148–169|
|37|写入权限|P2，只读外部存储 SAF 仍显示移动及批量改名。|执行前会复核写权限，未见无权限写入，但菜单会引导到必失败操作。|合并移动与复制的资格判断，画册、首页与阅读器按写权限显示操作，执行时仍复核。|已修。隔离样本通过，真实授权切换未测|source/Sources.java:651–659，SelectionFileActions.java:38–52，source/LocalSource.java:136–139、219–225|
|38|媒体授权|按系统版本分别请求图片、视频与部分选择权限。|部分授权不能复用完整库缓存，恢复前台仍应重读。|授权矩阵未实测|否|source/Sources.java:520–560、578–604|
|39|不可信输入|SMB 路径拒绝父级、控制字符和非规范形式，写操作复核重解析点。|这些边界不替代损坏媒体和字体解码测试。|静查保留，畸形样本未测|否|source/SmbEndpoint.java:20–57，source/SmbSource.java:349–357、448–465|
|40|凭据与安全配置|SMB 凭据用 Android Keystore 密钥封装，绑定来源 ID。仅启动 Activity 对外开放，分享 Provider 依赖临时授权。|密钥丢失有显式失败路径。源码检查不能证明所有厂商备份行为和密钥硬件属性。|未发现需改配置。|否，未实测凭据失效。|source/CredentialVault.java:21–69，app/src/main/AndroidManifest.xml:11–21，.github/workflows/android.yml:117–127。|
|41|隐私数据暴露|分享在私有缓存中创建随机名副本，限制单文件、总容量和个数。诊断仅记录时间、事件和原因。站点整目录复制 docs/media。|一小时删除依赖进程运行，重启时重新安排清理，无法保证断电或进程被杀时准时删除。站点文件路径存在不能证明画面可公开。|保留已有分享授权时限。逐张公开素材内容及移除来源后的缓存残留未核实。|否。|ReaderShareProvider.java:19–51、68–118，App.java:20，Diagnostics.java:22–46，site/build.py:263–271、313–314。git ls-files 计 docs/media 共 468 个图像文件。|
|42|关键操作结果追踪|批处理保留已完成项和首个失败。删除后索引修复失败时与原件删除失败分开记录。|SMB 删除提交后若响应丢失，不能将错误按确定未删处理。已有结果不确定分支及测试。|维持阶段区分，未实测断线、用户取消、删除后写库失败。|否。|ExplorerMutation.java:129–195，Catalog.java:1113–1165，source/Sources.java:474–498，app/src/test/java/dev/picbranch/source/SmbDeleteResultTest.java:26–36。|
|43|测试质量与回归覆盖|P2 新滑块拖动测试验证底部、顶部、浮签消失。取消后能否恢复常规滚动尚缺独立断言。|脚本会核验指定方法是否通过、已执行总数、跳过和错误。构建设备包不能代替执行。|补充手柄按住、松开和取消断言。|已修。SMB 缺项另用回环样本补跑|BrowseSelectionDeviceTest.java:110–181，ExplorerNavigationTest.java:1117，tests/run-device.ps1:156–187。|
|44|依赖与供应链|Gradle 9.9.4 Wrapper JAR 实测 SHA-256 与官方一致，配置的发行 ZIP 校验和亦一致。应用编译和运行类路径启用锁定，Actions 固定提交。|测试工具链及 SDK 不在该锁范围，未逐项核实传递依赖安全公告和最新版本。|锁文件 78 项通过 OSV 批量查询，未返回匹配公告。未核实每项最新版本。|保留依赖，未新增|[Gradle 官方校验值](https://gradle.org/release-checksums/)，gradle/wrapper/gradle-wrapper.properties:3–4，app/build.gradle:36–59，settings.gradle:1–4，.github/workflows/android.yml:32–48，.github/workflows/pages.yml:33–39、60。|
|45|构建可复现与产物追踪|复核正式和滚动 APK 的包名、签名、版本与哈希。站点生成器校验本地化、资源摘要、页面引用。|已有发布流程允许重构建字节不同，复核身份不能证明完全可复现。|核实基线签名，尚未证明构建字节可复现。|未改构建流程|.github/workflows/android.yml:117–127、162–201，site/build.py:263–310。Get-FileHash、aapt dump badging、apksigner verify --print-certs。|
|46|迁移兼容|按旧版本逐级补齐目录、拍摄时间和冲突记录。|v11 仅补名称索引，直接重建会丢失旧槽位。|保留，旧库覆盖未执行|否|index/Index.java:109–147|
|47|版本升级与渠道切换|正式版 dev.picbranch 2.46.0，滚动版 dev.picbranch.preview 2.46.0-test.e58e1a52，versionCode 均为 100，隔离包后缀 audit。|同签名不能跨包名原地升级，不能据此认定双渠道数据迁移或设备只留一个入口。|基线渠道身份无冲突。2.46.1 版本码 101，沿用原包名。|发布后另核安装结果|app/build.gradle:10–25，git diff v2.46.0..68e421a -- app 为空。|
|48|异常诊断与可观测性|事件区分扫描、网络、解码、崩溃和系统记录的 ANR、低内存，保留 24 小时至多 64 条。|历史进程退出原因依赖 Android 11 及厂商实现，嵌套异常可能只记录外层 IO 类别。保留隐私限制比直接写异常原文更稳妥。|保留脱敏事件，未实测真实 ANR 或内存终止。|否。|Diagnostics.java:13–46、58–61、113–154，source/SmbSource.java:111，app/src/test/java/dev/picbranch/DiagnosticsTest.java:9–62。|
|49|数据保护|显式刷新与删除分别维护缓存、索引和记录。|索引可恢复，外部文件删除无法由数据库回滚。|保留，中断后原件回读未执行|否|Catalog.java:1113–1175，PhotoEpochs.java:33–56|
|50|实机测试隔离与环境安全|Runner 限定隔离包和非零 scrcpy 屏，Activity 启动绑定显示器，脚本检查焦点与超时。|350 毫秒轮询不能提供逐帧保证。脚本要求唯一 scrcpy 屏，多屏会安全拒绝。|两台设备各有一次主屏焦点超时。停止对应会话并核实恢复，设置改为分项运行。|已复测，未向主屏输入或截图|IsolatedRunner.java:35–63、76–78、100–108，DeviceUi.java:70–88，tests/run-device.ps1:23–67、129–154。|
|51|原始文件变更|P2，MediaStore 单条删改按 URI 查询，未像批量删除一样比对选择时元数据。|校验来源与 URI、系统授权可限制对象范围，但无法证明同 URI 内容在确认期间没变化。|保留风险，未复现，需可丢弃样本确认同 URI 变化语义|否|source/MediaAlbumSource.java:627–654、680–695，source/Sources.java:725–729，ExplorerMutation.java:227–238，ui/PendingDelete.java:39–43|
|52|解码保真|静态解码有方向、色域、缩略图和主图像素限制|主图边长上限 4096，不等同于全分辨率保真。动图及 HDR 需样片和目标屏幕核验|解码与缓存组 11 项通过，未核实全部显示能力|否|ui/NativePictureDecoder.java:39–85、88–98|
|53|阅读定位与选择|目标定位回读按 ID 和类型核实，多选重开需核对目录及扫描状态|检查能挡住条目错位，仍存在 #19 的拖动时机问题|同 #19。阅读器翻页与重建后的收藏测试通过，未覆盖系统杀进程。|已修拖动判断|ExplorerActivity.java:735–776，HomePhotoFeed.java:430–448，ui/GalleryActivity.java:440–491|
|54|手势和播放|快速滑块在右侧 48dp 热区处理单指，多指或取消结束拖动|现有回归覆盖端点及取消，不能替代与多选、缩放、视频及幻灯片冲突测试|未验证全部交互，补持续拖动期间取消及第二指切入|建议补测|MediaRecyclerView.java:23–52，androidTest/BrowseSelectionDeviceTest.java:110–180，ui/ZoomImage.java:77–93、126–178，ui/GalleryActivity.java:698–734|
|55|国际化与展示|七套资源各 1065 个可翻译 string/plurals 键，缺少和多余均为 0。日期浮签演示仍标示 2.33.0|键集合一致不证明翻译和可读性，旧图无法说明新增右侧滑块|保留旧图版本标记。阅读器按钮在七语、两档字体、三种宽度下通过布局测试。|未补拍旧展示，未逐语验收全应用|app/src/main/res/values*/*.xml 逐文件 XML 键集合差集，README.md:70，docs/demo-album.md:51–55，site/build.py:36、126，docs/media/l10n/*/scroll-date.webp 七张|
