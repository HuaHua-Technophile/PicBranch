# 版本与正式发布

- 应用功能、界面交互、数据兼容性或底层行为有实质改动时，同一交付批次统一上调 `app/build.gradle` 的 `versionName` 和 `versionCode`，更新本版说明并发行正式版。新增或明显改造用户功能时升级次版本，兼容性修复可升级补丁版本。`versionCode` 必须大于上一正式版。
- 每次推送 `main` 继续自动编译并更新滚动测试版。纯文档、截图或维护性改动可以只走主线验证。实质改动须在本轮完成正式发布，测试版用于验收。
- 本地构建、单测、Lint 和本轮实机验收完成后推送 `main`。核验主线编译通过，再为同一提交推送与应用版本匹配的 `v<versionName>` 标签，由 GitHub Actions 签名并发布 APK 和 SHA-256 文件。读回正式 Release、应用版本、证书和校验值，按下节用公开发布包覆盖安装并回读。
- README 和介绍页的「下载最新版」进入滚动测试版，「下载稳定版」进入正式 Releases。发版时检查安装与校验示例的文件名和链接。

# 新版安装与验收

- 每次交付新版 Android 改动，都要将本轮构建的 APK 直接安装到用户指定的实机和测试机。更新设备上实际使用的 `dev.picbranch`，优先使用同签名覆盖安装，保留已有相册、设置及阅读记录。
- 测试机只覆盖安装当轮最新可验收 APK，优先更新现有画册数据所在的安装。同一轮不重复给测试机安装正式包和独立测试包。
- 安装后逐台读回 APK 的 SHA-256，并与本轮构建产物核对。版本号相同时，以 APK 校验值确认设备已经更新。汇报时写明每台设备的安装结果和未完成的原因。
- 可在虚拟屏完成的界面验收、交互和截图，优先用 Escrcpy 自带的 `scrcpy.exe --new-display=<宽>x<高>/<dpi> --start-app=<包名>`。用 `adb shell dumpsys window displays` 核对虚拟屏 ID，再通过 `adb shell input -d <显示器 ID> ...` 操作。用隔离测试包和演示数据，避免影响手机主屏。
- 用户已授权代点图枝打开本轮测试包的「本次允许」时，先核对小米 `ConfirmStartActivity`、目标包名及按钮。如果普通 ADB 坐标点击未关闭弹窗，用 `adb shell -T hid -` 临时注册 USB HID 鼠标。读取 `adb shell dumpsys input` 确认指针停在「本次允许」按钮内且悬停事件发给同一确认窗口，再发送一次左键按下和释放。读回确认弹窗关闭、焦点切到该测试包，最后关闭 HID 会话。无需操控 Escrcpy 窗口或更改安全设置。[Android HID 命令](https://android.googlesource.com/platform/frameworks/base/%2Bshow/1789c71c123e/cmds/hid/README.md)

# 界面截图

- 修改 Android 页面、导航或主题后，用浅色模式重新截取受影响页面的实机样例，更新 `docs/media/` 和 README 中相应的展示。介绍页引用同一批截图。
- 对外截图使用公开样片或专用演示数据。原始截图和中间产物放在 `%TEMP%` 中，仓库保留最终展示用图片。
- 实机截图按 `adb shell wm size` 和 `adb shell wm density` 读取的手机原生分辨率和密度采集。红米 K80 Pro 为 1440 × 3200、600 dpi。保留截图像素尺寸，仓库展示图优先用 WebP 压缩，验收时核对分辨率与界面文字清晰度。
