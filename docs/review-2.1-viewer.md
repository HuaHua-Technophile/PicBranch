# 2.1 看图与资源管理器交叉复核

## 图片如何占用窗口

分页与横、竖长卷均使用完整应用窗口。顶部工具、胶片带、进度条与翻页按钮在独立图层绘制，系统栏与屏幕缺口的安全距离只用于可操作控件和目录网格。唤回工具时，Glide 的目标尺寸、图片视图的位置、缩放矩阵与长卷条目尺寸均沿用原值。播放幻灯片时，播放进度贴在已展开导航的上边缘。收起导航后，进度回到窗口底部安全区。[GalleryActivity](../app/src/main/java/dev/picbranch/ui/GalleryActivity.java) [Android 边到边窗口](https://developer.android.com/develop/ui/views/layout/edge-to-edge)

「适应图」使用图宽、图高与窗口宽高计算等比缩放，完整显示一张图并让至少一条边贴合窗口。小图会放大。「填满并裁切」「拉伸全屏」「宽度占满」「高度占满」仍可独立选择。旧 `original` 设置迁移到 `contain`，现有固定初始比例、锚点与手势缩放继续生效。[缩放矩阵](../app/src/main/java/dev/picbranch/ui/ZoomImage.java) [偏好](../app/src/main/java/dev/picbranch/Prefs.java)

从资源管理器选择图片时，阅读器按真实文件 ID 打开，复用已建立的非媒体相册索引。每次新选图都先收起上、下工具栏；阅读中旋转会恢复手动展开状态。返回后继续浏览原文件夹。全量刷新结束后发现选中的图已消失，直接回原入口；刷新过程中暂时读到零项会继续等待。MediaStore 仍按新的访问权限查询。

## 总工程 Agent 与三个模块的复核

| 审阅位置 | 验证及修订 |
| --- | --- |
| A · [首页适配器](../app/src/main/java/dev/picbranch/ShelfAlbums.java)、[封面请求](../app/src/main/java/dev/picbranch/ui/PhotoRequests.java) | B 复核了完整封面与裁剪封面的 Glide 变换、历史预览身份，以及图片回收后的状态。初审发现数据已经替换但控件尚未重新绑定时仍可能点击旧来源。A 在卡片与更多菜单都检查当前适配器位置及已绑定来源。[封面像素测试](../app/src/androidTest/java/dev/picbranch/ui/AlbumCoverDeviceTest.java) 同时核对冷加载和断线重开后的图像尺寸、边缘颜色。 |
| 总工程 Agent · [目录读取](../app/src/main/java/dev/picbranch/ExplorerActivity.java)、[目录排行](../app/src/main/java/dev/picbranch/index/Index.java) | B 指出高频通知可能淘汰前一轮慢读取、滚动布局落地前可能提前丢锚、旋转可能重启已完成扫描。修订后以目录和生命周期区分旧任务，同一目录一次读取进行中仅合并后续刷新；滚动锚保留到布局前绘制回调。B 另在主机 SQLite 用 20,000 项含重名的数据对照实际子页查询及逆排名，七个窗口包含目录与图片交界，清单均相符。 |
| B · [窗口测试](../app/src/androidTest/java/dev/picbranch/ui/ViewerOverlayTest.java)、[幻灯导航测试](../app/src/androidTest/java/dev/picbranch/ui/ReaderNavigationTest.java) | A 指出初稿的幻灯进度会被新导航浮层遮住，B 修正其垂直位置。窗口测试核对真正绘制的小图片像素、矩阵及窗口坐标，涵盖分页、两个长卷方向、旋转、网格选择、从资源管理器返回及选中图消失。 |
| C · [离线原型测试](../design/reader/verify.py) | B 独立用 Chromium 对导出的单文件原型运行检查。360×800 和 1024×768 视口中，168×104 图片分别放大 2.1429 倍和 6.0952 倍；915×900 图片在窄屏缩小至 0.3934 倍。不同底部控件组合引起的画布与图片边界偏差小于 0.05 CSS 像素。两种首页入口、真实目录返回、32 种字段组合、旧设置迁移和零外部请求均获验证。 |

Android 的设备执行由总工程 Agent 负责。B 复核了 2026-12-02 的设备日志。ExplorerNavigationTest 与 ViewerOverlayTest 的四个用例合计 5 项通过，耗时 18.696 秒。HomeDisplayOptionsTest、ShelfPresentationTest 与 AlbumCoverDeviceTest 共 3 项通过。真实本地 SAF 和 SMB 用例分别耗时 3.078 秒、5.539 秒；两组均记录到一次按下、11 次移动和一次抬起，成功翻到另一目录的同名图片。原型的 CSS 像素数说明网页的测量结果，Android 测试独立使用窗口坐标、图像矩阵和 PixelCopy。
