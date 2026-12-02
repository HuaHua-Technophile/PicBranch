# 2.1 首页与跨模块复核

2026-12-02。A 负责首页和封面加载，独立编译生产代码与设备测试，运行 JVM 回归，并在本机 Chrome 直接验证最终离线原型。Android 设备由总工程 Agent 操作，以下设备数据取自实际测试日志。

## 首页行为

| 功能 | 已实现的行为和验证 |
| --- | --- |
| 分区和打开画册 | 「系统相册」「自己导入的相册」各有跨列标题，共用一个 RecyclerView。两种模式绑定同一批相册、调用同一个 `openAlbum(key,label)`。已有阅读记录时，普通点击仍进入该画册的资源管理器。用户可在单册菜单明确选择「继续上次阅读」。[首页](../app/src/main/java/dev/picbranch/LibraryShelf.java) · [适配器](../app/src/main/java/dev/picbranch/ShelfAlbums.java) |
| 可选文字 | 名字、位置、张数分别控制。上次阅读还要求该册允许显示、存在有效记录。隐藏字段时清空回收视图中的旧文字。即便关闭全部可视字段，读屏仍可识别所选画册。系统画册有卷与目录，SMB 位置由主机、共享和相对目录组成，第三方 SAF 不公开不透明文档 ID。[来源位置](../app/src/main/java/dev/picbranch/source/Sources.java) |
| 构图和样式 | 普通画册的文字位于封面下方。叠图模式下，整个卡片为正方形，文字置于图内。完整封面保留画幅比例，裁剪封面取方形中心区域。Glide 请求与历史磁盘预览均区分两种变换，已有裁剪图不会被当成完整图。[封面入口](../app/src/main/java/dev/picbranch/ui/AlbumCover.java) · [图像请求](../app/src/main/java/dev/picbranch/ui/PhotoRequests.java) · [Glide 变换说明](https://bumptech.github.io/glide/doc/transformations.html) |
| 刷新与回收 | 首页显示设置只重绑现有数据，无需重新查询 MediaStore。导入源后台扫描进度按变化的来源合并更新。权限返回时，先隐藏旧窗口，再根据当前授权建立新清单。首页以来源身份和像素偏移恢复滚动位置。[首页呈现设备测试](../app/src/androidTest/java/dev/picbranch/ShelfPresentationTest.java) |

## 设备验收

- **路由**：固定同一份 192 张图片的测试树，并给目标画册预置有效阅读记录。先点封面，再切位置索引点同一册。每次都验证资源管理器已取得焦点、当次来源 key 和根目录相符，按页面返回键后回到原首页实例，同时验证没有启动图片查看器。真实 SAF 通过，耗时 1.360 秒。真实 SMB 通过，耗时 1.544 秒。早期测试重复使用已经注销或尚未完全恢复的 ActivityMonitor，修正后每次导航分别监听并核对实际 RESUMED 窗口。[HomeModeTest](../app/src/androidTest/java/dev/picbranch/HomeModeTest.java)
- **封面**：使用带红蓝两端和绿色中心的 512×128 PNG，验证真实解码后的裁剪封面为 256×256，两侧均为绿色。完整封面为 256×64，两端分别为红色和蓝色。清除内存缓存、切断测试图片流并改变未知修改时间图片的版本后，两种磁盘预览分别恢复正确。系统相册的真实封面、进度及单册菜单测试另通过，耗时 1.020 秒。[AlbumCoverDeviceTest](../app/src/androidTest/java/dev/picbranch/ui/AlbumCoverDeviceTest.java) · [SystemShelfTest](../app/src/androidTest/java/dev/picbranch/SystemShelfTest.java)
- **呈现与性能边界**：设备断言分区标题跨列、正方卡片宽高、字段实际可见性、进度开关联动和切换后的卡片点击。用 300 个系统画册加 1 个导入画册验证屏幕只创建少量持有者。该用例、首页设置、封面像素、资源管理器和阅读浮层的联合验收共 8 项通过，耗时 31.862 秒。此处验证视图回收，未测数百个真实来源首次枚举所需的时间。

## 交叉审计与修复

| 负责人/位置 | 触发条件与影响 | 复核结果 |
| --- | --- | --- |
| A · [ShelfAlbums](../app/src/main/java/dev/picbranch/ShelfAlbums.java) | B 指出数据集更新后、下一次绑定前，旧卡片或“更多”可能还持有已移除的来源。 | A 在卡片和菜单的点击入口同时核对当前绑定位置和 Album 实例，补充旧持有者点击断言。B、C 分别复读修复。 |
| A/总工程 · [LibraryShelf](../app/src/main/java/dev/picbranch/LibraryShelf.java) · [Catalog](../app/src/main/java/dev/picbranch/Catalog.java) | 缺少修改时间时，如果首页封面和扫描版本采用两个随机起点，先显示的封面版本可能在数值上压过后来成功的刷新。 | 总工程 Agent 提供同步的递增版本分配，A 在每个首页实例构造时从同一序列取一次。已有扫描的导入源继续使用该次扫描的版本。 |
| 总工程 · [ExplorerActivity](../app/src/main/java/dev/picbranch/ExplorerActivity.java) | A 指出目录异步更新开始前用户可能已进入同一次拖动或惯性滚动。交付数据时恢复旧锚点会把视口拉回。 | 现有实现同时检查查询开始和提交时均处于空闲状态，并校验交互序号。A 复读了具体来源、每层锚点、返回路径，以及平铺全部图片的独立浏览状态。 |
| B · [GalleryActivity](../app/src/main/java/dev/picbranch/ui/GalleryActivity.java) | A 发现展开不透明底部工具时会覆盖位于画布底边的幻灯进度条。 | B 改为按已显示的导航高度与安全区计算进度条位置，并使说明文字避让。原图不随工具栏重新排版。设备窗口测量中，同一 80×120 图片在工具收起与展开时的边界均为 (0,520)–(1440,2680)。[浮层测试](../app/src/androidTest/java/dev/picbranch/ui/ViewerOverlayTest.java) |
| C · [交互原型](../design/reader/reader.js) | A 指出系统 MediaStore 单个 bucket 对应一个具体图片目录，深层树演示应使用导入的 SAF 或 SMB 来源。 | C 调整后，两本系统画册平铺本册文件，两本导入画册展示目录层级。A 在 Chrome 直接打开最终单文件，验证两种入口、32 种首页字段组合、4 种封面组合、整册连续阅读及返回原层。整个过程没有 HTTP 请求或页面异常。[原型验收脚本](../design/reader/verify.py) |
