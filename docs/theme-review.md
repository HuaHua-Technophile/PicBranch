# 图枝 1.1 · 界面与系统主题验收

本次交付含一个可覆盖安装的 Android APK 和五套供评审的设计。安装包沿用现有操作方式，并跟随 Android 系统切换亮色与纯黑主题。五套布局使用本地交互原型呈现，便于在决定下一版之前比较浏览流程。[打开原型](../design/index.html) · [查看总览](../design/overview.png) · [竞品与功能差距](gallery-comparison.md)

## 五种布局的选择依据

| 方案 | 来到图库后如何操作 | 取舍 |
| --- | --- | --- |
| 满幅画廊 | 从封面与拼贴进入大图，收起控件后滑动翻页 | 照片占据主要空间，缩略图保留的边缘信息较少 |
| 目录索引 | 按相对目录筛选，在文件名下核对路径，进入查看器后仍能切换同目录图片 | 更容易区分同名图，每行容纳的图片较少 |
| 拍摄手记 | 点击年份定位时间段，从有日期标记的条目进入看图 | 适合记得时间的人。原型采用 NASA 档案日期；正式应用接入前需要确定 EXIF、修改日期和未知日期的展示规则 |
| 接触印样 | 调整密度，通过序号选片，在查看器胶片带中选相邻图片 | 便于快速扫过大图集，需要放大才能判断细节 |
| 双栏工作台 | 在平板左栏选片，右栏更新预览与信息；手机使用上下布局 | 宽屏可连续核图，窄屏同时可见的缩略图较少 |

三个页面阶段均有可操作入口。原型支持切换来源、返回网格、切换手机或平板、预览系统/亮色/纯黑、键盘左右翻页与触摸手势。照片是随文件交付的十二张 NASA 档案缩图，示例文件夹与文件名由原型构造，每张图的出处列在原型底部。[NASA 媒体使用说明](https://www.nasa.gov/nasa-brand-center/images-and-media/)

## 手机上的主题实现

使用 `values-night` 切换原生主题父类与语义色。亮色主背景为 `#F6F7F1`，暗色首页、网格、看图区域及 SMB 表单主底为 `#000000`。照片本身的颜色保持原样，按钮、文字、分隔线、占位、选中反馈和上下系统栏按主题调整。Android 11 及以上使用 WindowInsetsController 设置状态栏与导航栏图标；旧系统使用兼容标志。Android 10 及以上显式关闭自动强制反色。[Android 深色主题文档](https://developer.android.com/develop/ui/views/theming/darktheme)

SMB 表单在系统切换后恢复服务器、共享名、起始目录、用户名、域和端口。密码不写入 Activity 状态。查看器用稳定图片 ID 和缩放参数恢复，继续沿原网格顺序翻页。

## 实测与复现

2026-11-30，在红米 K80 Pro（API 37）覆盖安装 1.1。总工程 Agent 重新执行 Gradle 构建、JVM 单元测试、Android Lint、APK 签名校验和下列真机测试。

| 真机用例 | 已验证结果 |
| --- | --- |
| 系统亮色、系统纯黑分别运行 | 每种模式各 3 项通过，覆盖首页、SMB 输入控件、已绘制的网格背景、缩略图标签、看图工具栏、系统栏图标及旋转 |
| 看图时从纯黑切到亮色 | 停在第二张图片并放大 2.5 倍，切换后检测到同一张图片与保留的倍率，返回时仍可见第二个网格项 |
| 填表时从亮色切到纯黑 | 实际触发系统主题变化，表单重建后保留测试主机名、清空密码，并使用纯黑背景 |
| 原有设备回归 | 仪器运行器报告 `OK (24 tests)`，其中需要外部图库、网络或指定开关的用例按条件跳过。1.0 的 SMB 协议和大目录性能数据见独立验收记录 |

测试结束后已恢复手机原本的系统暗色设置并移除测试 APK。交付应用留在设备上。交付包通过 APK Signature Scheme v2 校验，手机已安装的 `base.apk` 与交付文件 SHA-256 均为 `553f30d1f4591d755a079eb3967aca94365a10220ec8542d73f9d32f465e4765`。

原型另外用 Chrome 进行离线验证，覆盖五种来源/网格/看图流程、手机和平板宽度、浅色与纯黑配色、返回位置以及单文件直接打开。独立平板硬件和其他厂商系统栏的外观仍待实测。

```powershell
.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')
$adb = Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe'
$serial = '替换为设备序列号'
& $adb -s $serial install -r -t .\dist\PicBranch-1.1-debug.apk
& $adb -s $serial install -r -t "$env:TEMP\PicBranchTools\build\app\outputs\apk\androidTest\debug\app-debug-androidTest.apk"
.\tests\theme-device.ps1 -Adb $adb -Serial $serial
python design/export.py
```
