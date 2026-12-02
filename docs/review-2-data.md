# 图枝 2.0 数据、删除与并行扫描审计

2026-11-30。A 负责数据源与索引，独立编译了应用和设备测试，运行 JVM 回归，并在主机执行真实 SMB 读取与删除。设备操作由总工程 Agent 执行，A 核对设备测试日志。删除测试均使用当次生成、身份已核对的合成文件。

## 系统相册与目录定位

| 实现位置 | 已实现的行为 | 核对方法 |
| --- | --- | --- |
| [Sources](../app/src/main/java/dev/picbranch/source/Sources.java) · [MediaAlbumSource](../app/src/main/java/dev/picbranch/source/MediaAlbumSource.java) | Android 8–12L 申请外部存储读取权限，Android 13 申请图片权限，Android 14 起区分全部、部分、未授权。首页从一次图片投影查询中取得每册计数和封面。卷、桶 ID、实际目录共同构成相册身份，同名目录可分别进入。部分授权每次查询当前可见范围。 | [MediaProjectionDeviceTest](../app/src/androidTest/java/dev/picbranch/source/MediaProjectionDeviceTest.java) 使用受控提供方覆盖跨卷、同卷桶碰撞、部分选择缩减和权限移除。真实系统首页专测通过。 |
| [MediaAlbumSource.pageCursor](../app/src/main/java/dev/picbranch/source/MediaAlbumSource.java) · [Catalog](../app/src/main/java/dev/picbranch/Catalog.java) | 系统相册直接查询 MediaStore。API 26–29 在同一游标移动至目标位置，API 30 起优先使用提供方分页。系统相册增加、删除和授权变化会使首页摘要失效。 | B 发现旧平台深页原先重复执行同一次查询。A 修正为单次定位，受控提供方分别断言旧接口、现代已支持和未声明支持偏移时的调用次数及结果 ID。 |
| [Index](../app/src/main/java/dev/picbranch/index/Index.java) · [FolderNavigationTest](../app/src/androidTest/java/dev/picbranch/index/FolderNavigationTest.java) | SAF、SMB 按持久父目录关系拼接路径。目录导航按真实父目录取组内邻图、组边界、相邻目录入口。刷新后追加在网格末端的旧目录图片仍属于原组。系统桶可转到首页顺序中相邻的可访问画册。 | 专测构造不透明文件 ID、三级目录和非连续槽位。附 v2→v3 迁移用例，保留旧顺序、父目录和完成状态。v1 升级兼容沿用原迁移测试。 |

Android 允许 MediaStore 在部分授权下仅返回当前可见图片；相册 ID 与文件 URI 都带卷信息。系统照片库由平台维护，应用清理 SQLite 索引时仅清理应用维护的数据。[Android 部分照片访问](https://developer.android.com/about/versions/14/changes/partial-photo-video-access) · [Android 共享媒体存储](https://developer.android.com/training/data-storage/shared/media)

## 实际删除与缓存一致性

| 来源 | 审核过的删除链路 | 实际结果 |
| --- | --- | --- |
| 系统媒体 | 应用确认后校验精确相册及图片 URI。Android 11 起向系统提交单项删除请求；Android 10 处理可恢复授权并校验原图片后重试。Android 8–9 需要写入授权。 | 在设备上生成两张应用自有 PNG，限制查询到随机专用目录，执行系统确认后检查目标消失、另一张仍可完整读取。设备专测通过，1.219 秒。第一次测试清理阶段重复删除已消失 URI，在 Android 17 触发异常；修复测试清理后复测通过。[删除测试](../app/src/androidTest/java/dev/picbranch/source/DeleteFixtureDeviceTest.java) · [MediaStore.createDeleteRequest](https://developer.android.com/reference/android/provider/MediaStore#createDeleteRequest(android.content.ContentResolver,%20java.util.Collection)) |
| SAF 文件夹 | 持久化选择器实际授予的权限。删除需持久写授权、提供方声明可删除、目标为文件。仅有旧版只读授权时需要重新选择。 | 通过真实系统提供方，在固定的已授权测试树中创建随机文件，核对其文档 ID 与字节，删除后再次打开失败。设备专测通过，0.151 秒。另设 mock 提供方案例覆盖拒绝能力和目录保护。[LocalSource](../app/src/main/java/dev/picbranch/source/LocalSource.java) · [Android 文档删除能力](https://developer.android.com/reference/android/provider/DocumentsContract.Document#FLAG_SUPPORTS_DELETE) |
| SMB | 普通看图继续使用只读句柄。明确确认删除后，独立会话为目标文件单独打开 DELETE 句柄，设置删除标志并关闭。 | 主机及设备均通过一次性可写夹具。客户端固定访问回环端口 18447，先校验当次随机文件名、单项清单及每个标记字节，删除后确认共享为空，设备还检查索引槽位已经移除。设备专测通过，0.205 秒。[SmbSource](../app/src/main/java/dev/picbranch/source/SmbSource.java) · [隔离夹具](../tests/serve_delete_fixture.py) · [身份校验探针](../app/src/androidTest/java/dev/picbranch/source/DisposableSmbProbe.java) |

总工程 Agent 修复了清索引时误清系统相册 UI 状态，以及文件删除后同位置复用名称、大小、时间戳时误用旧像素。A 复读了单写线程、扫描令牌、槽位压缩、删除文件专属缓存代号和旧预览加载逻辑。系统相册继续使用平台当前权限查询。设备的替换缓存专测随渲染组通过。[Catalog](../app/src/main/java/dev/picbranch/Catalog.java) · [PhotoEpochs](../app/src/main/java/dev/picbranch/PhotoEpochs.java) · [替换缓存回归](../app/src/androidTest/java/dev/picbranch/ui/ReplacementCacheTest.java)

发布前，总工程 Agent 又运行了真实图库操作。测试点击网格内唯一随机标记图片，等待实际 Drawable，打开「看图工具 → 删除这张图片」，核对确认框中的完整文件名。第一次选择取消后，重新读取全部原字节并核对索引位置。第二次确认删除后，同时检查原共享为空、索引为零。该用例通过，耗时 1.179 秒。此前首轮卡在图片预览，A 验出旧合成 PNG 的 IDAT 校验和无效，用通过 PNG 校验的新样本替换，并保留原有的真实预览断言。最终 MediaStore 和 SAF 删除复跑也分别通过，耗时 1.049 秒和 0.103 秒。[完整设备用例](../app/src/androidTest/java/dev/picbranch/source/DeleteFixtureDeviceTest.java)

## 并行度对照

设置范围为 1–4 个目录读取线程，默认 2。根目录直接流式提交，后续目录可并行读取，每个读取任务的队列最多暂存 64 个条目。一个协调线程按广度优先发现顺序消费结果，一个索引写入者提交批次。目录局部拒绝访问时继续读取兄弟目录，全源断线时退出本轮，同一失效 SMB 来源不会由多个读取者反复重连。取消会中止待消费的工作并保留已提交结果。[扫描器](../app/src/main/java/dev/picbranch/index/ImageWalker.java) · [JVM 并行回归](../app/src/test/java/dev/picbranch/index/ParallelWalkerTest.java)

同一张 192 图相对路径清单，同一条已预热、已认证的 SMB2 会话。每轮核对结果与参考顺序。下表时钟测量的是目录读取到第一个图片条目及整树枚举完成，不包含图片解码、屏幕绘制或 SQLite 写入。Windows 主机每组五轮交错，手机每组三轮交错，均列中位数。

| 线程 | 主机首条目 / 完成 ms（五轮） | 安卓手机首条目 / 完成 ms（三轮） |
| ---: | ---: | ---: |
| 1 | 9.151 / 124.902 | 17.491 / 231.436 |
| 2 | 12.111 / 116.737 | 24.573 / 219.908 |
| 4 | 11.840 / 115.132 | 21.957 / 215.376 |

对这棵树，2 线程取得多数整树耗时收益，1 线程更早产出第一项。后台 instrumentation 多轮测量曾在 60 秒处被外层终止，独立心跳也没有输出。单轮诊断通过后，总工程 Agent 改由前台 Activity 保持设备测试进程活跃，同一生产扫描器完成预热及九轮清单检查，总耗时 3.094 秒。原后台超时的单一原因未能从旧日志确定。[主机与设备共用测量代码](../app/src/androidTest/java/dev/picbranch/index/ScanMeasurement.java) · [设备复测入口](../app/src/androidTest/java/dev/picbranch/source/ScanThreadsDeviceTest.java)

## A 对 B、C 的独立复核

| 模块和位置 | 触发条件与影响 | 修复与复测 |
| --- | --- | --- |
| B · [LegacySampler](../app/src/main/java/dev/picbranch/render/LegacySampler.java) | API 26–32 对较大图片使用高阶采样，原实现虽在后台重建核，稳定画面开始时仍在主线程复制最多 100 万像素。 | B 将大样本移到解码线程准备，旧预览无预备样本时的主线程回退上限缩至 16,384 像素。A 复核两条分支、取消令牌和结果归属。最新真机渲染、解码与缓存测试共 5 项通过。API 26–32 大位图首帧耗时仍需旧设备测量。[渲染报告](review-2-render.md) |
| C · [GalleryActivity](../app/src/main/java/dev/picbranch/ui/GalleryActivity.java) | 旧逻辑在系统照片权限收缩且 Activity 重建时，可能沿用进程中先前的总数，留下空页或过期位置。 | C 在系统图库创建和后台恢复时主动刷新，先清旧行与持有视图。原选中 ID 已不可见时返回网格。A 复核了重新绑定、按 ID 恢复及媒体路径的展示。 |
| C · [PendingDelete](../app/src/main/java/dev/picbranch/ui/PendingDelete.java) · [ReaderPlayback](../app/src/main/java/dev/picbranch/ui/ReaderPlayback.java) | 同名文件、确认框期间旋转、后台返回，以及同组图片在刷新后分散于多个槽位，都可能使基于当前下标的操作落错图片。 | 确认结果携带原 sourceKey 和 fileId，系统确认取消时终止删除。组内读取按 parent 与 slot 查询，跨系统桶打开相邻可见画册的稳定 ID。A 复核代码，设备阅读导航专测 2 项通过。[阅读导航回归](../app/src/androidTest/java/dev/picbranch/ui/ReaderNavigationTest.java) |

本次真实 SMB 是受控回环服务。商业 NAS 的 ACL、不同厂商的系统相册确认对话框、独立可移除存储卷，以及旧版 Android 的真实权限交互仍有设备与服务差异。跨卷冲突和旧接口的分页降级另有受控提供方测试。
