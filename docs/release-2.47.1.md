# 图枝 PicBranch 2.47.1

## 简体中文

- 修复自定义画册里单独重命名视频或普通文件时误报文件不存在的问题。只读目录仍需写入授权。
- 系统相册单项删除或改名前，会核对选中时的文件名、类型、大小和修改时间。四项都没变化的替换仍无法识别。Android 11 及以上由系统执行删除，应用无法在系统确认期间再次核验。
- 分辨率筛选在读取尺寸时会显示「正在搜索」。设置搜索支持「随机上一张」和「随机下一张」。
- 系统相册按文件名定位单张图片时不再为全部结果排序。阅读器减少重复的图像变换，复制和移动共用目标检查。

## English

- Fixed a false missing-file error when renaming a single video or document in an imported album. Read-only folders still require write access.
- Before deleting or renaming a system album item, the app checks its original name, type, size and modification time. Replacements with identical metadata remain undetectable. On Android 11 and later, the system handles deletion and the app cannot recheck the file during the system confirmation dialog.
- Resolution searches show a pending state while dimensions are loading. Settings search now recognizes Random previous and Random next.
- Finding one photo by name order in system albums no longer sorts the entire result. The viewer avoids duplicate image transforms. Copy and move share destination checks.
