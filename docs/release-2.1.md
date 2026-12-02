# 图枝 2.1 · 首页、资源管理器和看图浮层

本版沿用 2.0 离线原型，保留一套应用流程。首页展示同一批画册；用户选择封面或位置索引后，点画册都进入同一个资源管理器。查看器在单独的全窗口画布上绘图。[打开本版原型](../design/reader/index.html) · [查看同一原型的各页面状态](../design/reader/preview.webp)

2.0 参考 HTML 原件的 SHA-256 为 `b37811c88231d0ac425caa82bead2cf9c92a7f240a5a0a7d4705178b2bbcf00c5`。2.1 为开发签名包，版本码 5，minSdk 26。GitHub 首次发布时，从红米读回已安装的 APK，确认它与发布附件的 SHA-256 均为 `9c0ab2816eb5edeae26fbb8afb36c253b42af4439e52c5227886a67d148a8b2`，并用 Android Build Tools 验证发布附件的签名。

## 使用方式

| 需求 | 交付行为 |
| --- | --- |
| 画册分区与可选字段 | 「系统相册」「自己导入的相册」分别列出。首页的「首页显示」和设置页的同名入口共用一套偏好。上次阅读、名字、位置、张数可分别勾选；上次阅读还受该画册自己的进度开关控制。 |
| 封面与文字 | 可选等比裁剪填满、等比完整显示。裁剪策略与文字位置独立。图下模式在正方形封面之下放置所选字段；叠字模式的整张卡片是正方形，所选字段显示在封面上。 |
| 统一资源管理器 | 两个首页入口都从相同画册根目录开始，即使已有书签也是如此。「继续上次阅读」保留在画册菜单。目录和文件共用一套操作，内部缩略图／列表切换独立记忆。导入来源可用「全部图片」进入全册平铺清单。 |
| 从文件到看图再返回 | 点击文件按来源内稳定 ID 定位。看图仍可跨子目录翻页；返回时直接回到原资源管理器的目录和位置。 |
| 沉浸与适配 | 每次新选图片，工具栏、底部胶片带和进度条均收起。中央轻点或「工具」可唤回浮层，胶片带与进度条仍可独立开关。「适应图」保留完整图像和宽高比，较小图片也会放大至当前窗口的可容纳尺寸。旧「原始尺寸」偏好自动迁移。 |

## 实现与交叉审阅

- 首页采用一个可回收列表，分区标题跨整行。完整显示和裁剪请求使用不同的 Glide 变换与历史预览缓存键，切到不裁剪时可以取回图片两侧原有像素。首页显示选项变动只重绑当前数据。
- 资源管理器复用图库的有界分页窗口。目录用源内 ID 导航，查询当前层文件夹和图片。各层持有独立的可见条目 ID 和像素偏移。切目录时作废旧异步结果，同一目录扫描期间的更新则合并处理，慢查询不会因通知频繁而一直得不到显示。滚动或拖动中的视口不强制回到旧锚点。
- 阅读画布使用窗口全尺寸。系统栏安全区只作用于交互浮层和目录布局。工具出现时不会改变图片的矩阵、可视中心或解码目标尺寸；长卷的排版轴也保持不变。现有「适应页面」和用户要求的等比完整显示采用同一计算，因此设置中统一显示「适应图」。

## 验收证据

2026-12-02，总工程 Agent 在红米 K80 Pro（API 37）上覆盖安装并运行测试，使用单独的测试画册。开发交叉审阅分别检查了首页绑定和缓存、目录分页与返回锚点、阅读器的窗口几何及离线原型。

交付版本的 Gradle 构建、JVM 测试和 Android Lint 通过。普通仪器套件报告 `OK (63 tests)`，其中需要指定外部夹具的场景按条件跳过；下表中的真实 SAF、SMB 和宽屏用例单独启用。测试结束后，比对了 197 个临时数据文件的内容哈希，再移除测试数据、专用测试包和 USB 转发。

| 用例 | 结果 |
| --- | --- |
| 首页显示面板、封面和分区 | 实机通过首页与设置编辑同一组偏好、面板重建、旧缩放值迁移、两个分区跨列标题、逐册进度与全局字段组合、普通／叠字卡片、裁剪／完整图实际解码和缓存隔离检查。 |
| 两种入口与目录层级 | 本地 SAF 和 SMB 各使用含 192 图的已知清单。已有阅读记录时，分别从封面和位置索引点击同一画册，均进入同一类型、同一 source key 的资源管理器，显示相同根目录。旧记录只能通过显式续读入口打开。 |
| 导航与恢复 | 通过 154 项合成目录的分页及深页切换，核对同名文件的稳定 ID、从看图返回原子目录、全册平铺返回、布局切换和界面重建后的滚动位置。真实 SAF 和 SMB 跨目录滑动测试也分别通过。 |
| Android 实际画面 | 以 **80×120** 图片在红米上测量。工具收起和同时展开时，画布均为 **1440×3200**，图片矩形均为 **(0,520)–(1440,2680)**，显示尺寸为 **1440×2160**。除视图几何外，还用 PixelCopy 读取未被控件盖住的标记像素；旋转与两轴连续阅读另行复测。 |
| Chrome 离线原型 | 单独验证两个分区、32 种字段／进度组合、4 种裁剪／叠字组合、同一目录下的网格与列表、各层返回、小图放大和工具覆盖。手机和平板窗口中，四种底部控件组合引起的图片与画布边界差均小于 0.05 CSS 像素。 |
| 宽屏 | 同一设备临时使用 1,024 dp 逻辑宽度，分别运行资源管理器、看图浮层与首页分区 6 项用例，全部通过；分辨率和显示密度已按测试前的读数还原。 |

独立审阅记录包括 [首页与封面](review-2.1-shelf.md)、[看图、分页与浮层](review-2.1-viewer.md) 和 [原型验证](../design/reader/validation-2.1.md)。

物理设备验证使用上述红米，独立平板硬件及其他厂商的系统栏仍待专项验证。网页使用内嵌样片；系统相册权限、SAF 授权与 SMB 读取由 APK 执行。[Android 图片适配定义](https://developer.android.com/reference/android/widget/ImageView.ScaleType) · [Android 窗口边缘与安全区](https://developer.android.com/develop/ui/views/layout/edge-to-edge)

## 复跑

按 [README](../README.md) 构建并安装应用与测试 APK。首页跨来源测试沿用 [既有的 192 图专用夹具](verification.md)。设备测试均通过 `dev.picbranch.test/androidx.test.runner.AndroidJUnitRunner` 运行。

```powershell
$adb = Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe'
$serial = '替换为设备序列号'
& $adb -s $serial shell am instrument -w -e class dev.picbranch.HomeDisplayOptionsTest,dev.picbranch.ShelfPresentationTest,dev.picbranch.ui.AlbumCoverDeviceTest dev.picbranch.test/androidx.test.runner.AndroidJUnitRunner
& $adb -s $serial shell am instrument -w -e class dev.picbranch.ExplorerNavigationTest,dev.picbranch.ui.ViewerOverlayTest dev.picbranch.test/androidx.test.runner.AndroidJUnitRunner
& $adb -s $serial shell am instrument -w -e class dev.picbranch.HomeModeTest -e library local dev.picbranch.test/androidx.test.runner.AndroidJUnitRunner
& $adb -s $serial shell am instrument -w -e class dev.picbranch.HomeModeTest -e library smb dev.picbranch.test/androidx.test.runner.AndroidJUnitRunner
python -B design/reader/export.py
python -B design/reader/verify.py
```
