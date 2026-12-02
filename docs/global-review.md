# 图枝 1.2 · 全局布局与阅读工具

1.2 把应用串成「首页 → 图库 → 看图」三层，同时提供一个全局设置页。首页和看图工具内均可进入设置。五套设计原型复用了相同样片，变化的是整个应用的主导航、来源层级、设置入口和返回路径。[五套方案及复跑方法](../design/global/README.md)

[查看五张实机界面](android-1.2.webp)。实拍采用与交付应用相同的 Android 界面代码，使用独立测试包名和两个只含 NASA 演示图片的 SMB 画册。截图依次为首页、列表、底部接触印样、进度条和设置。已在设备视图树核对列表、印样带和进度条实际可见。

## 安装包内的操作

| 页面 | 可以实际完成的操作 |
| --- | --- |
| 首页 | 「画册」展示已保存本地或 SMB 来源的真实封面和索引数量。「目录索引」可逐层进入子目录和返回上级；点击图片时按稳定 ID 定位到同一画册的连续浏览序列。 |
| 图库 | 右上角切换缩略图网格和图片列表。列表提供文件名、直接父目录和可用的文件元数据。两种视图共用一个排序。 |
| 看图 | 默认沉浸阅读。中央单击或「显示看图工具」唤回操作；「显示 → 看图模式」切换沉浸、底部胶片带、翻页进度条。胶片带可直接选图，进度条松手跳到目标页。可开关左右两侧各三分之一区域的单击切图，双击缩放独立识别。 |
| 适配与调色 | 可选适应屏幕、填满并裁切、拉伸全屏、原始尺寸。「调节」面板可组合负片、黑白、色调和亮度，并可恢复原色。显示调整对随后查看的图片也有效，恢复原色同样立即生效。 |
| 方向 | 每张图可向左或向右旋转 90°，按来源与图片 ID 记忆。设置中的屏幕方向另有跟随系统、固定竖屏、固定横屏三项。 |

「原始尺寸」以源文件的像素边长布局；解码位图仍受屏幕与内存预算限制。超大图进行逐像素细节检查还需要分块解码。首次读取尺寸时若源离线且没有尺寸缓存，会先用已有预览。视图默认使用系统亮色或纯黑主题。[Android 图像适配](https://developer.android.com/reference/android/widget/ImageView.ScaleType) · [Android 沉浸模式](https://developer.android.com/develop/ui/views/layout/immersive)

## 实测与审计

测试日期为 2026-11-30，设备为红米 K80 Pro（Android API 37）。目录测试使用同一份 192 张已知图片的本地授权树和 USB 回环只读 SMB 共享。总工程 Agent 在设备上覆盖安装并执行验收。

交付版本号为 1.2，versionCode 为 3，minSdk 为 26。已验证 APK v2 签名，手机中安装的文件和交付 APK 的 SHA-256 均为 `0693aded4d94dbf20519b0bbf211a6f40c2f79cf5c1f5296a7d6b03f5f83d010`。

- **首页到指定文件。** 本地与 SMB 分别从真实封面切入目录索引，打开 `b/同名.jpg`，核对传递的文件身份、看图页码和已解码位图。跨目录滑动、双指/双击、横竖屏与回网格沿用 1.0 的真实像素测试。两个来源均逐项核对 192 图清单。
- **索引升级。** 旧库原位增加父子关系；升级瞬间仍可读旧图及原有顺序，经过刷新补齐目录，源中消失的文件夹只在完整刷新后清除。测试使用不透明 ID、相同文件名、目录环和混合分页。目录分页使用一条 SQLite 语句读取一致快照，文件与目录各自沿复合索引查询，最终排序上限为一页。独立交叉检查对 1,470 组分页输入与参考清单逐项比较。
- **选图与布局。** 设备用例按 ID 直达第 94 张，验证两侧单击、禁用侧点、胶片带直接跳页、进度条选图、返回后切列表保留当前图片，并重建界面。四种适配模式的显示尺寸、中心点和 90°/270° 旋转矩阵另行断言。
- **像素与旋转。** 通过真实看图工具面板开启负片，以 Android PixelCopy 抽取窗口中的显示像素，检查旋转和面板重建；退出再开后，目标图片保持 90°，另一目录的同名图保持 0°。原始 PNG 的字节、尺寸和颜色均核对一致。主机矩阵测试、实机绘制与设置页测试另外覆盖黑白、色调、亮度组合及复位。
- **真机修复。** 快速从画册切到目录时，旧卡片曾能在异步读取期间接收点击；现先撤除旧操作并丢弃过时代次。返回后立刻改列表时，改用刚看过的文件身份恢复位置。调色面板打开时重建曾重复移除窗口；现由宿主 Activity 持有并在销毁前关闭，保存状态后重开。上述路径均有回归用例。
- **构建与主题。** Gradle 编译、JVM 测试及 Android Lint 完成。普通设备套件报告 `OK (31 tests)`，另行启用真实来源与像素用例。亮色、纯黑各 3 项，已放大图片和已填 SMB 表单的系统主题热切换各 1 项，通过后还原原系统设置。
- **宽屏与手势。** 在红米的 1,024 dp 完整窗口实测 9 列，打开 640×480 原图、核对像素和返回网格通过。真实双指放大缩小在本地和 SMB 上复测通过。独立平板硬件仍待验证。已还原系统分辨率、密度和主题，并清理临时共享、测试目录和测试安装包。

## 复跑

构建与安装入口见 [README](../README.md)。手机测试需先解锁并允许 USB 调试。使用 [1.0 测试说明](verification.md) 准备两个专用合成目录和 SMB 回环服务；以下命令均从工程根目录运行。

```powershell
.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')
$adb = Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe'
$serial = '替换为设备序列号'
& $adb -s $serial install -r -t dist/PicBranch-1.2-debug.apk
& $adb -s $serial install -r -t "$env:TEMP\PicBranchTools\build\app\outputs\apk\androidTest\debug\app-debug-androidTest.apk"
.\tests\run-device.ps1 -Adb $adb -Serial $serial -Cases @('suite')
& $adb -s $serial shell am instrument -w -e class dev.picbranch.HomeModeTest -e library smb dev.picbranch.test/androidx.test.runner.AndroidJUnitRunner
& $adb -s $serial shell am instrument -w -e class dev.picbranch.HomeModeTest -e library local dev.picbranch.test/androidx.test.runner.AndroidJUnitRunner
& $adb -s $serial shell am instrument -w -e class dev.picbranch.ui.DisplayAdjustmentTest -e displayFixture 1 dev.picbranch.test/androidx.test.runner.AndroidJUnitRunner
.\tests\theme-device.ps1 -Adb $adb -Serial $serial
```
