# 渲染与阅读链路交叉审计

B 负责渲染，独立复读了 A 的来源、并行扫描和删除代码，以及 C 的阅读器、手势和幻灯片代码。总工程 Agent 负责设备运行和最终 APK。

| 代码位置 | 触发条件与影响 | 复核与复测入口 |
| --- | --- | --- |
| [Catalog.clearIndex](../app/src/main/java/dev/picbranch/Catalog.java)、[MediaAlbumSource](../app/src/main/java/dev/picbranch/source/MediaAlbumSource.java) | 清除本地 SQLite 索引时，旧逻辑也把正在浏览的系统相册发布为零张，系统媒体库实际仍有图片。 | 总工程 Agent 将清理范围收窄到应用维护的索引。B 复读了按来源筛选任务、阅读器和状态的逻辑。系统相册仍通过 MediaStore 的当前访问权限查询。 |
| [MediaAlbumSource.query](../app/src/main/java/dev/picbranch/source/MediaAlbumSource.java) | API 26–29 无服务端 OFFSET，深页原先会执行两次相同的未分页查询。 | A 已改为在第一个游标上定位；API 30+ 仅在提供方没有报告 OFFSET 支持时才回退。测试时应分别比较旧 API、支持分页的提供方和未声明支持的提供方返回的实际 ID。 |
| [Catalog.afterDelete](../app/src/main/java/dev/picbranch/Catalog.java)、[PhotoEpochs](../app/src/main/java/dev/picbranch/PhotoEpochs.java)、[PhotoRequests.Photo](../app/src/main/java/dev/picbranch/ui/PhotoRequests.java) | SAF/SMB 文件删除后，另一个文件可能使用同一源、本地 ID、大小和修改时间。旧缓存键会返回旧图；忘记刷新页面位置也会指向相邻的新下标。 | 总工程 Agent 在确认删除完成后更新文件专属缓存代号，清当前阅读记录，写线程删除索引条目并重算位置。旧代号为零时保留既有键。B 新增 [ReplacementCacheTest](../app/src/androidTest/java/dev/picbranch/ui/ReplacementCacheTest.java)，在应用私有测试目录真实删除红色 PNG，以同名、同大小、同 mtime 写入绿色 PNG，分别核对清内存前后 Glide 返回的像素。系统删除真实确认与各文件提供方的删除结果另由来源用例验收。旧磁盘缓存数据随 Glide 淘汰。 |
| [ImageWalker.scanParallel](../app/src/main/java/dev/picbranch/index/ImageWalker.java) | 后续目录先于前一目录完成时，若直接并发写库，会扰乱网格顺序；大目录还可能积压未消费条目。 | 工作线程仅枚举，协调线程依广度优先队列顺序提交，每个活跃目录的传递队列限制为 64 项，最多 4 个活跃目录。全源离线立即终止，单目录错误继续可读兄弟。已遍历和待遍历的目录 ID 仍随目录数增长。B 独立运行 [ParallelWalkerTest](../app/src/test/java/dev/picbranch/index/ParallelWalkerTest.java)，覆盖乱序完成、四个工人取消以及局部/全源错误。 |
| [GalleryActivity](../app/src/main/java/dev/picbranch/ui/GalleryActivity.java) 的长卷、分页和可见页 | 在网格、分页和长卷间只切换可见性，两个全图 RecyclerView 可能同时持有 Glide 大图和旧机采样快照。切换 EXIF 设置时只重绑查看器，已有胶片和网格还可能显示旧方向。 | C 将当前全图适配器挂接到唯一活动的阅读器，切走时释放旧视图池；回收时清除 Glide 目标和 drawable，保留文件 ID/流偏移。解码策略改变还会重绑网格及胶片。横竖长卷和前后页通过 [ReaderNavigationTest](../app/src/androidTest/java/dev/picbranch/ui/ReaderNavigationTest.java) 复测。 |
| [ReaderPlayback](../app/src/main/java/dev/picbranch/ui/ReaderPlayback.java)、[GalleryActivity](../app/src/main/java/dev/picbranch/ui/GalleryActivity.java) | 幻灯或手势发起的目录/历史位置异步查询可能在窗口失焦、跳到后台或打开模态对话框之后返回。只移除定时回调仍可能让旧查询执行翻页。 | C 增加前台和窗口焦点失去时的请求失效处理。阅读器销毁清定时器、关闭对话框。B 独立运行 [ReaderLogicTest](../app/src/test/java/dev/picbranch/ui/ReaderLogicTest.java)，涵盖 907 项无重复随机轮次及实际前后历史；设备生命周期和手势属于另一个测试层。 |

## 渲染核对

- 默认双线性使用平台位图绘制。API 33+ 的高阶路径在图像像素坐标上执行 Catmull–Rom 4×4 或 Lanczos3 6×6 采样。旧 API 的高阶路径在手势期间先绘制双线性预览，在后台重建停止后的可见区域，源快照上限约 100 万像素，输出上限约 64 万像素。两条路径均避免用整个原始相册填充内存。
- 总工程 Agent 把自动取色与模糊分开。取色只读取最长边 36 像素的样本；用户选择模糊时再生成三次 5×5 盒式模糊。B 复读 [BackdropBlur](../app/src/main/java/dev/picbranch/render/BackdropBlur.java) 的两次一维滑窗、边缘重复规则与整数舍入。[BackdropBlurTest](../app/src/test/java/dev/picbranch/render/BackdropBlurTest.java) 对照逐点 25 邻域的参考结果。
- 静态位图支持非线性伽玛及锐化。动态图继续由原 Drawable 播放，使用可应用于 Drawable 的颜色矩阵。EXIF 关闭会改变完整图和缩图解码键。宽色域与 Ultra HDR 开关启用后，缓存保留原始编码；窗口是否请求 HDR 还取决于实际位图的 gain map、系统版本、屏幕能力和未施加高级像素处理。截图输出 SDR，不能用来证明面板实际亮度或色域覆盖。[Android Ultra HDR](https://developer.android.com/media/grow/ultra-hdr/display) [Android 宽色域](https://developer.android.com/training/wide-color-gamut)
- B 使用 JDK 17 和 JUnit 4.13.2 独立运行 ParallelWalkerTest、ReaderLogicTest、PixelKernelTest、BackdropBlurTest，合计 10 个方法通过。[PixelKernelTest](../app/src/test/java/dev/picbranch/render/PixelKernelTest.java) 每个采样模式对照独立重建公式，并验证透明边缘、伽玛和锐化。设备 [RenderDeviceTest](../app/src/androidTest/java/dev/picbranch/ui/RenderDeviceTest.java) 则通过 PixelCopy 检查实际窗口中的三种采样、背景、透明遮罩和非线性调色，另核矩阵的固定比例和锚点。EXIF、ICC 和 gain map 的编解码检查见 [NativeDecodeDeviceTest](../app/src/androidTest/java/dev/picbranch/ui/NativeDecodeDeviceTest.java)。

## 最后一次代码复核

- [看图背景小样](../app/src/main/java/dev/picbranch/render/BackgroundChoices.java) 展示自定义、自动取色、模糊三个可选项。卡片从仓库现有的国际空间站照片 ISS043E284951 裁取同一张 240×139 像素的 [WebP 小图](../app/src/main/res/drawable-nodpi/pb_fill_sample.webp)，占 5,314 字节。各卡调用 [PictureSurface](../app/src/main/java/dev/picbranch/render/PictureSurface.java) 绘制底图。选择会更新选中边框、持久配置和正在看的图片。跟随主题作为单独的重置操作。[BackgroundChoicesDeviceTest](../app/src/androidTest/java/dev/picbranch/render/BackgroundChoicesDeviceTest.java) 读取小样控件真实绘制的上下留白颜色，并验证三种选择和重置。
- A 审阅时指出，旧设备如果在首次绘制时提取 100 万像素快照，可能阻塞一帧。最终实现用 [NativePictureDecoder](../app/src/main/java/dev/picbranch/ui/NativePictureDecoder.java) 在 Glide 解码线程生成只读像素，并将数组字节数算入资源大小。高阶采样请求禁用硬件位图，资源回收时同步释放映射。工作线程仅持有自己的数组；切图或变换会使旧任务失效。过渡中没有快照的临时位图最多读取 16,384 像素。[SoftwarePixels](../app/src/main/java/dev/picbranch/render/SoftwarePixels.java) [LegacySampler](../app/src/main/java/dev/picbranch/render/LegacySampler.java)
- B 复核了源删除成功与失败的分支。仅在源操作成功后推进对应文件的代号，完整图、缩略图、既有磁盘预览和尺寸都用该文件身份。重新创建的文件不会复用删除前的预览。B 也复核了模糊算法的缓存失效及边缘规则；自定义背景与取色背景均不触发模糊位图分配，三次盒式模糊逐像素等价性已由独立测试核对。
- 总工程 Agent 在设备上再次执行三个渲染测试类，2026-11-30 17:45 的发布候选记录为 `OK (5 tests)`，耗时 3.478 秒。覆盖 EXIF 开关、固定 Display-P3 ICC 图的宽色域与 sRGB 分支、Ultra HDR JPEG gain map、生产渲染像素，以及实际删除后同 ID、大小和 mtime 的换图缓存。该版本也包含软件层采样和预解码快照的缓存预算断言。发布候选设备套件报告为 `OK (51 tests)`，背景小样交互作为单独用例。未在 Android 8–12 的物理设备上取得帧时或峰值内存数据。HDR 文件格式验证也不等同于面板峰值亮度测量。
