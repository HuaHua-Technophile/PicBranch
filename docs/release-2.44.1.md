# 图枝 PicBranch 2.44.1

## 简体中文

- 相邻照片翻页时，底部胶片带中的缩略图会平滑移动到中央。快速反向翻页、远距离跳转和布局变化后，仍按实际选中的照片定位。
- 阅读器遵循系统的动画开关。系统关闭动画时，跳过翻页过渡，直接显示目标照片。
- 修复首页底栏随布局方向调整时选中背景错位、顶栏过渡期间关闭动画可能残留图标的问题。
- 修复设置搜索重新挂载字号滑轨时，已保存的调整未及时刷新界面的问题。未完成的拖动会取消并恢复已保存的值。
- 修复播放列表快速返回或切换时，旧列表的透明度和位移未及时复位的问题。
- 网站在减弱动效、强制颜色及减弱透明度模式下及时停止相应动效，保留常用交互的状态反馈。

本轮网站已完成七语言 Chromium 回归。Android 实机动效、截图及安装验收仍待完成，其他浏览器和实际移动设备上的网站表现也尚未复测。

## English

- The filmstrip scrolls smoothly to the center when moving to an adjacent photo. Rapid reversals, distant jumps and layout changes keep the actual selected photo as the positioning target.
- The reader respects the system animation setting and switches directly to the target photo when animations are disabled.
- Fixed a misplaced home dock selection background after a layout-direction change and stale header icons when animations are disabled during a transition.
- Fixed missed interface refreshes when settings search reattaches the font-size slider after an adjustment. An unfinished drag is canceled and restores the saved value.
- Fixed stale opacity and translation on playlists when quickly navigating back or switching views.
- The website promptly stops the corresponding effects in reduced-motion, forced-colors and reduced-transparency modes while preserving interaction state feedback.

Chromium regression checks cover all seven website languages. Android motion, screenshots and installation still await device verification. Website checks on other browsers and physical mobile devices are also pending.
