# PicBranch 项目规则

## 界面与交互

- 短选项优先平铺。主题标题与四项共用一个横排，保留文字与选中状态。窄屏或大字号可横向滚动。字号用五档预设。条件不满足时收起无关编辑控件。
- 图标应表达明确含义。Android 优先复用原生矢量图标，由主题着色。文字保留原有语义，装饰图标不重复播报。
- 同类界面复用组件、命名、顺序与交互。预览跟随实际字段、排序、视图和字号。设置搜索允许直接调整独立短选项，复杂操作定位原控件。恢复默认值按当前面板或全局入口的范围执行。
- 画册先显示当前范围可用条目，再在后台处理递归扫描、拍摄信息和缩略图。保留既有排序、授权范围和返回锚点。

## 构建与发布

- 使用仓库 Gradle Wrapper 固定的版本。提交前运行 `:app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug`，完成对应实机验收。跨模块改动交叉复核。性能对照区分冷开、缓存重开和后台索引。
- 同批实质功能、交互、数据兼容或底层修复统一更新 `app/build.gradle` 的 `versionName` 和 `versionCode`。明显改造升级次版本，兼容性修复可升补丁。正式版 `versionCode` 必须递增。纯文档、截图或维护性改动可只走主线验证。
- `main` 推送通过检查后更新滚动测试版。实质改动在当轮完成正式发布。主线编译通过后为同一提交推送匹配的 `v<versionName>` 标签，由 Actions 签名并发布 APK 和 SHA-256，读回核对。
- README 与介绍页的「下载最新版」指向滚动测试版，「下载稳定版」指向正式 Releases。发版同步版本说明与安装示例。

## 实机与展示资料

- 每次交付 Android 改动，将当轮 APK 直接安装到指定的实机和测试机。用同签名 APK 覆盖有画册数据的 `dev.picbranch`，保留相册、设置和历史。测试机每轮只更新最新可验收的安装，逐台读回 SHA-256 并记录未完成项。
- 可在虚拟屏完成的验收优先用 Escrcpy 内置 scrcpy、隔离测试包和演示数据。核对逻辑显示器 ID 后用 `adb shell input -d <ID>` 操作。代点已获授权的测试包启动确认前，核对窗口、包名和按钮。普通输入无效时可用临时 USB HID，先确认悬停落在同一弹窗，点击一次，读回目标焦点并结束输入会话。[Android HID](https://android.googlesource.com/platform/frameworks/base/%2Bshow/1789c71c123e/cmds/hid/README.md)
- 界面改动后用浅色模式和公开样片或专用演示数据采集截图。验收用户指出的边距和对齐时，逐项检查实际可见内容边界。读取 `adb shell wm size` 与 `adb shell wm density`，保留原生像素尺寸并优先使用 WebP。同步 `docs/media/`、README 和介绍页对应展示。临时脚本、缓存和原图放入系统临时目录。
