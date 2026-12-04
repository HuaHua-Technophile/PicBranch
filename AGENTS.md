# 新版安装与验收

- 每次交付新版 Android 改动，都要将本轮构建的 APK 直接安装到用户指定的实机和测试机。更新设备上实际使用的 `dev.picbranch`，优先使用同签名覆盖安装，保留已有相册、设置及阅读记录。
- 安装后逐台读回 APK 的 SHA-256，并与本轮构建产物核对。版本号相同时，以 APK 校验值确认设备已经更新。汇报时写明每台设备的安装结果和未完成的原因。
- 可在虚拟屏完成的界面验收、交互和截图，优先用 Escrcpy 自带的 `scrcpy.exe --new-display=<宽>x<高>/<dpi> --start-app=<包名>`。用 `adb shell dumpsys window displays` 核对虚拟屏 ID，再通过 `adb shell input -d <显示器 ID> ...` 操作。用隔离测试包和演示数据，避免影响手机主屏。
- 用户已授权代点图枝打开本轮测试包的「本次允许」时，先核对小米 `ConfirmStartActivity`、目标包名及按钮。如果普通 ADB 坐标点击未关闭弹窗，用 `adb shell -T hid -` 临时注册 USB HID 鼠标。读取 `adb shell dumpsys input` 确认指针停在「本次允许」按钮内且悬停事件发给同一确认窗口，再发送一次左键按下和释放。读回确认弹窗关闭、焦点切到该测试包，最后关闭 HID 会话。无需操控 Escrcpy 窗口或更改安全设置。[Android HID 命令](https://android.googlesource.com/platform/frameworks/base/%2Bshow/1789c71c123e/cmds/hid/README.md)

# 界面截图

- 修改 Android 页面、导航或主题后，用浅色模式重新截取受影响页面的实机样例，更新 `docs/media/` 和 README 中相应的展示。介绍页引用同一批截图。
- 对外截图使用公开样片或专用演示数据。原始截图和中间产物放在 `%TEMP%` 中，仓库保留最终展示用图片。
- 实机截图按 `adb shell wm size` 和 `adb shell wm density` 读取的手机原生分辨率和密度采集。红米 K80 Pro 为 1440 × 3200、600 dpi。保留截图像素尺寸，仓库展示图优先用 WebP 压缩，验收时核对分辨率与界面文字清晰度。
