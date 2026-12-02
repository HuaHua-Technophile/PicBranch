# 首版架构选型

最先确定两条约束。目录访问必须服从 Android 的目录授权，SMB 必须在应用进程内协商；查看器与网格必须共享一个能随扫描追加、跨目录寻址的顺序。目录枚举、图片读取和数据库写入因此各自有独立入口。图片解码继续使用平台已有的原生解码能力。

| 层 | 职责与候选 | 本版选择及依据 |
| --- | --- | --- |
| 语言与运行时 | Java、Kotlin 均可运行在 ART；Rust、C++ 可通过 JNI 实现 SMB、索引或解码 | Java 17 源码配合 Android Gradle Plugin 8.9.2。目录权限、Glide 与 SMBJ 本身都有 Java 接口。数据库和位图解码已有本地实现。引入另一套 ABI、NDK 构建和资源生命周期缺少测量依据。 |
| 界面 | Compose 的 LazyVerticalGrid/HorizontalPager，或 RecyclerView/GridLayoutManager 加 ViewPager2 | 选择后者，版本 1.4.0 / 1.1.0。可用同一页窗口喂给两个 Adapter，并独立处理稳定图片 ID、像素偏移和缩放状态。ViewPager2 已进入维护阶段，适配新 Android 时需复核。没有用整机数据断言 Compose 更慢。 |
| 并发 | Kotlin 协程、Java Executor、线程池并行扫描 | 采用单索引写线程、有界分页缓存、Glide 读取线程、独立 SMB 枚举和图片会话。每次刷新有代次，旧任务无法发布到新会话。只有不可读子目录时继续扫描兄弟目录；整源掉线立即停止。 |
| 本地目录 | MediaStore、DocumentsContract、DocumentFile | 用户通过 SAF 选树；每个目录一次查询投影，取得 ID、名称、类型、大小、修改时间和目录属性。无需对每个孩子再次查元数据。MediaStore 的收藏范围无法表达任意文档提供方的选定子树。 |
| 索引 | 全量内存数组、Room、SQLiteOpenHelper | 选平台 SQLite + WAL。递归用显式队列和已见目录集合，避免调用栈随目录深度增长。首图立即提交，后续按批量或时间提交。同一来源以内用源生 ID 唯一标识文件。取消、断线和部分授权会保留旧行。Room 的迁移与编译期校验有价值，首版 SQL 规模有限。 |
| 分页与顺序 | Paging 3、深 OFFSET、键集分页 | 发现顺序持久化为连续序号，按复合索引直接读任意窗口，按文件 ID 可查回位置。删除后只在成功刷新末尾压紧受影响的部分。避免每批排序全库，也避免深 OFFSET 遍历大量前项。真实比较见验收记录。 |
| 图像加载 | Glide、Coil、自行组合 BitmapFactory/ImageDecoder | 选 Glide 4.16.0，自定义 ModelLoader 从统一的只读流接口取图。256×256 缩略请求和按屏幕、堆预算限制的看图请求分别缓存；EXIF 与解码重用由库处理。无修改时间的来源保存最近成功预览的签名，以兼顾刷新和离线查看。Coil 更适合 Kotlin 调用栈，手工解码需要自行维护方向、回收和取消。 |
| SMB | SMBJ、jcifs-ng、libsmb2 经 JNI | 选实际解析到 Maven 依赖树的 SMBJ 0.15.0。它支持 SMB 2/3、有目录迭代器和流式读；jcifs-ng 的 SMB3 能力和加密范围有限，libsmb2 需要维护多 ABI。仅打开既有目录和文件并请求只读访问。设备对照测试使用专用回环共享。 |
| 凭据 | 明文应用配置、Android Keystore | 私有配置中的 SMB 连接记录整体用 AES-GCM 封装，密钥留在 Android Keystore，记录绑定来源标识，禁用系统备份。普通错误只显示状态，日志及 Glide 模型字符串屏蔽连接信息。 |

## 接口与分工

A 拥有 `source/`，提供选择器持久授权、SMB 会话、凭据和数据流。B 拥有 `index/`，管理目录遍历、分代事务和窗口查询。C 拥有 `ui/`，实现网格、看图和状态恢复。总工程 Agent 拥有 `core/`、`Catalog`、应用入口、构建与集成验收，并直接修改索引写入算法。

`Source.list(directory, sink, cancel)` 边枚举边提交 `Entry`。每个条目包含源内 ID、显示名、MIME、目录标记、字节数和修改时间。读取使用 `Source.open(id)`；文件名不承担唯一性。基本清单是空图片父目录下面的 `a/同名.jpg`、`b/同名.jpg`、`b/深/图.png`，另有应排除的文本文件。放大测量清单再加入 189 张有已知路径和颜色的图片。

## 一手资料

工具链固定版本的对应关系和原生桥接成本见 [Android Gradle Plugin 8.9](https://developer.android.com/build/releases/agp-8-9-0-release-notes)、[Android JNI 指南](https://developer.android.com/ndk/guides/jni-tips)。本地目录、权限和密钥行为见 [SAF 文档](https://developer.android.com/training/data-storage/shared/documents-files)、[Android Keystore](https://developer.android.com/privacy-and-security/keystore)。

分页与展示候选见 [SQLite 查询规划器](https://www.sqlite.org/queryplanner.html)、[Room](https://developer.android.com/jetpack/androidx/releases/room)、[Paging](https://developer.android.com/jetpack/androidx/releases/paging)、[ViewPager2 发布说明](https://developer.android.com/jetpack/androidx/releases/viewpager2)。图像和网络依赖见 [Glide 缓存](https://bumptech.github.io/glide/doc/caching.html)、[Coil 图片管线](https://coil-kt.github.io/coil/image_pipeline/)、[SMBJ 发布页](https://github.com/hierynomus/smbj/releases)、[jcifs-ng 上游](https://github.com/AgNO3/jcifs-ng)、[libsmb2 上游](https://github.com/sahlberg/libsmb2)。
