# B 的交叉审计记录

审计者负责目录索引，审计对象为 A 的数据源和 C 的浏览界面。下表中的复核指逐项复读修订代码和测试。设备运行结果由总工程 Agent 在测试记录中汇总。

| 对象与发现位置 | 触发条件与影响 | 修复及复测 |
| --- | --- | --- |
| A · [SmbSource.share/list](../app/src/main/java/dev/picbranch/source/SmbSource.java)、[ImageWalker.walk](../app/src/main/java/dev/picbranch/index/ImageWalker.java) | 共享根已返回数千个子目录，第一个子目录发生断线。扫描器原先把断线和单目录拒绝视为同类错误，可能为队列中的每个目录重新连接并等待超时。 | 复核握手、传输和会话终止错误均使用 SourceUnavailableException，全源离线会终止遍历，单目录拒绝仍会继续遍历兄弟。IndexTest 的 transportLossStopsQueuedDirectoryRequestsAndPreservesCachedEntries 用 1000 个待扫目录校验只发出 2 次列表请求，并核对旧缓存和刚枚举的图片。SmbIntegrationTest 在读过真实共享后关闭测试套接字并检查异常类型，再新建连接重读清单。 |
| C · [GalleryActivity.update/resolve/onSaveInstanceState](../app/src/main/java/dev/picbranch/ui/GalleryActivity.java) | 大目录恢复旧位置时，后台仍在按文件 ID 查询，扫描结束或二次旋转先到。原逻辑提前清空等待的锚点，默认布局的第 0 张有机会覆盖用户原来的图片。 | 复核修复后会保存等待中的图片 ID 至查询结果应用，重排重用该 ID，用户滑动会废弃过期结果。GalleryDeviceTest 检查第 210 项在 360dp 和 840dp 网格布局经重建后仍可见，也检查在同名图片之间滑动和重建。额外压力复测可在末端打开图片后连续旋转，让一次扫描在两次重建之间结束，检查最终 ID。 |
| C · [GalleryActivity.saveCurrentZoom、ViewerAdapter.onBindViewHolder](../app/src/main/java/dev/picbranch/ui/GalleryActivity.java) | 用户正在放大图片时扫描结束，页缓存失效，空页重新绑定会清除控件里记录的文件 ID。旧实现可能将同一张图片缩放重置。 | 复核同 ID 缩放与平移在清窗口前保存并在重新绑定时恢复，异步恢复期间其他图片的控件不能覆盖等待中的缩放。复测时放大并平移一张图，结束刷新并旋转，核对落点和倍率。 |
| C 与应用集成 · [PhotoRequests.Photo](../app/src/main/java/dev/picbranch/ui/PhotoRequests.java)、[Catalog.refresh](../app/src/main/java/dev/picbranch/Catalog.java) | 提供方不给文件修改时间。最初用本次扫描的内存代号作为缓存键，断线重开或重启进程时会换代号，无法命中之前成功生成的磁盘缩略图。 | 复核 [PreviewVersions](../app/src/main/java/dev/picbranch/ui/PreviewVersions.java) 按源、ID、大小、请求尺寸和处理方式持久保存上次成功的缓存键，新一代优先读取上次成功的磁盘预览，并尝试加载本次实际内容。检查 [PreviewVersionTest](../app/src/androidTest/java/dev/picbranch/ui/PreviewVersionTest.java) 的红图→离线红图→同大小新绿图→离线绿图像素断言，每次重开均清除 Glide 内存缓存。它通过独立数据库连接读回已保存的版本，完整进程回收另行验收。 |

另核对 A 的 [SourceDeviceTest](../app/src/androidTest/java/dev/picbranch/source/SourceDeviceTest.java) 与 [SmbEndpointTest](../app/src/test/java/dev/picbranch/source/SmbEndpointTest.java)。前者覆盖 Android Keystore 信封回读、随机化、错误关联数据和破损记录，以及 SAF 提供方仅返回部分条目、同级有效项继续发布和取消。后者覆盖中文路径及凭据编码回读。

核对 C 的 [PhotoRequestsTest](../app/src/test/java/dev/picbranch/ui/PhotoRequestsTest.java) 及 [GalleryDeviceTest](../app/src/androidTest/java/dev/picbranch/ui/GalleryDeviceTest.java)。缓存键覆盖源、完整文件 ID、大小及修改标记，测试区分同名图片和未知修改时间。界面测试使用具有固定元数据的离线索引。渲染真图、解码耗时及 SMB 读图需使用能够打开文件的数据源另外验证。840dp 是同机扩展网格宽度实验。

B 为真实数据源增加 [RealAlbumUiTest](../app/src/androidTest/java/dev/picbranch/RealAlbumUiTest.java)。参数 `album=local` 读取已授权的 SAF 样本，`album=smb` 访问隔离回环共享。测试先在第一张图片发布后取消真实扫描，再打开 192 张的完整相册，按照两个同名文件的相对位置触摸翻页、按背景色和位图尺寸校验原图、双击并测量缩放。重建 Activity、切换横屏、恢复竖屏后分别核对同一张图片和倍率，最后返回网格。

B 复核总工程 Agent 的设备日志。未等待窗口稳定的本地用例失败时，窗口收到的 DOWN/MOVE/UP 均为零。增加启动窗口静默等待后，本地和 SMB 各一次手势均收到 DOWN 1、MOVE 11、UP 1，分页控件进入拖动、稳定并选中第 2 页。含原图像素、缩放和横竖屏断言的完整用例分别用时 5.263 秒、5.386 秒，均通过。该等待只在测试中使用。

## B 自验与交叉修复

- C 指出 SAF 仅检查 `image/*` 会把 SVG/TIFF 加入网格，SMB 枚举同名文件时则排除。修订 [ImageWalker.isImage](../app/src/main/java/dev/picbranch/index/ImageWalker.java) 后，有后缀的文件统一按约定栅格扩展名筛选，无后缀的 SAF 文档可使用明确支持的 MIME。主机 JDK 17 运行 [ImageWalkerTest](../app/src/test/java/dev/picbranch/index/ImageWalkerTest.java) 的 3 项测试通过，包含两种数据源的相同清单和 8193 层目录去环。
- 复读总工程 Agent 修复的 [Index.scan、Writer.flush](../app/src/main/java/dev/picbranch/index/Index.java)。开始事务中先检查取消，可保护先前完成状态；热刷新已存在的图片只做一次主键更新。预取消、晚取消、不可读兄弟、完整刷新后删项和跨 256 行窗口压紧均有 [IndexTest](../app/src/androidTest/java/dev/picbranch/index/IndexTest.java) 用例。
- 主机在项目根执行 `python tests/index/bench_page.py` 可对照 OFFSET 与连续序号范围分页。设备端 [IndexBenchmarkTest](../app/src/androidTest/java/dev/picbranch/index/IndexBenchmarkTest.java) 使用同一个已预热的 WAL 数据库，对照旧、新两条热刷新路径及两种分页查询。报告使用每次都校验已知清单的中位耗时。两个微基准均只衡量数据库层。
- B 在隔离回环端口排查了 Impacket 0.13.1 测试服务。先修正文件末尾应答的 SMB2 ERROR 格式，再将 Windows 读句柄改为二进制模式，解决测试端把图片内的 0x1A 识别为文件结束的问题。实际运行相同的 SmbIntegrationTest 得到 `OK (1 test)`，包括整文件长度、文件头、已知路径、取消、断线和重开。修改位置为 [测试服务](../tests/serve_fixture.py)。
