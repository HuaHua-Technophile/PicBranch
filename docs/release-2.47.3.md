# 图枝 PicBranch 2.47.3

## 简体中文

- 快速滚动条和阅读器小地图的淡出跟随系统动画时长。淡出时重新抓住滚动条，它会立即恢复显示。阅读器翻页后，上一张图的小地图不会再次出现。
- 快速切换目录时，复制和移动窗口会清除上一页的淡入效果。关闭系统动画后，目录列表和路径直接显示，滚动日期到时直接消失。SMB 连接提示也会立即滚到可见位置。
- 工具栏在切换中隐藏时会释放旧画面。选中滑块收到立即定位的指令后，会停在目标选项上。
- 验证覆盖 Android 17 的默认动画倍率和测试包模拟的关闭状态。未实测其他系统倍率。

[动效审计报告](https://github.com/HuaHua-Technophile/PicBranch/blob/main/docs/motion-2.47.3.md)

## English

- The fast-scroll handle and reader minimap now follow the system animation duration. Grabbing a fading handle restores its opacity immediately. The previous minimap stays hidden after a page turn.
- Opening another folder cancels the previous fade in the copy and move dialog. With animations disabled, the folder list, path, scroll date and SMB status update without animated transitions.
- Toolbars discard stale frames when hidden during a transition. An immediate selection update now stops the sliding highlight at its destination.
- Testing covered the default animation scale on Android 17 and a simulated disabled state in the test build. Other system scales were not tested.
