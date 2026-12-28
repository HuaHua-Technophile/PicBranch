# 图枝 PicBranch 2.45.0

## 简体中文

- 加固首页照片授权提示的布局。分屏或横屏窗口较矮时，可以滚动查看提示和授权按钮。
- 播放列表在窄屏、大字号下会将两个操作按钮纵向排列，给文件名留出更多空间，仍保留各自的点击区域。
- 阅读器底部在极窄窗口使用一条可横滑的操作栏，正常宽度继续将发送与更多固定在两侧。编辑器顶栏也可横滑，以显示完整的保存文字和所有工具。
- 导出副本的格式、质量、尺寸等选项统一使用设置界面已有的单行选项和弹窗样式。选项条在窗口变窄后自动将当前值移入可见区域。
- 改善阅读器胶片带相邻照片的滚动过渡，遵循系统动画开关。修复快速返回播放列表、切换顶栏、镜像首页布局及中断设置滑轨动画时的状态问题。
- 介绍网站重新编排目录示意、操作说明、阅读器与编辑器预览，并扩大补充截图链接的可点击区域。大字号下导航支持换行。减弱动效、强制颜色和减弱透明度设置变化后，相应的装饰动效会立即停止。
- 历史交互原型修正缩放平板预览中的年份定位及阅读后返回位置。

本版包含此前未单独发布的 2.44.1 动效修复。Redmi K80 Pro 上的 9 项专项回归全部通过，覆盖底栏镜像布局、胶片带动画、窄屏操作和设置控件等场景。滚动版已从 2.44.0 覆盖升级到 2.45.0，安装包校验一致。已更新编辑器和播放列表 6 个场景的七语实机截图。未在这台手机上切换到正式版或重跑全部设备用例。

## English

- The home media-access notice scrolls when the available height is too short, keeping the permission action reachable in split-screen and landscape windows.
- Playlist rows stack their two actions vertically on narrow screens or with large text, reserving more space for filenames while retaining both touch targets.
- At very narrow widths, the reader's bottom actions share one horizontally scrollable row. At normal widths, Send and More stay fixed at the ends. The editor toolbar also scrolls to accommodate its full Save label and all tools.
- Copy export now uses the shared inline choices and settings-dialog styling for format, quality and size. When a choice row narrows, its selected value returns into view.
- Adjacent reader filmstrip positions transition smoothly and respect the system animation setting. Fixed stale motion state when leaving a playlist quickly, switching header actions, mirroring the home layout or interrupting a settings slider.
- The website reorganizes directory illustrations, instructions and reader/editor previews, with larger touch targets for supplemental screenshots. Navigation wraps at larger text sizes. Decorative effects stop promptly when reduced-motion, forced-colors or reduced-transparency preferences change.
- Fixed year jumps and return-to-photo positioning in the scaled tablet view of the historical interactive prototype.

This release includes the motion fixes from the unpublished 2.44.1 build. All nine targeted tests passed on a Redmi K80 Pro, covering mirrored navigation, filmstrip animation, narrow layouts and settings controls. The rolling preview was upgraded in place from 2.44.0 to 2.45.0 and the installed APK checksum matched. We updated device screenshots for six editor and playlist views in all seven languages. We did not switch this phone to the stable channel or rerun the full device suite.
