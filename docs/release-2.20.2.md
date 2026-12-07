# 图枝 PicBranch 2.20.2

## 简体中文

- 系统相册和自定义相册切换时，顶栏图标从当前显示位置连续移动。搜索图标也随槽位调整，快速反向切换会从当前画面接续。
- 减少切换相册时重复的列表配置和无自定义壁纸时的背景重绘。「全部图片」后台刷新时，如果用户已经滚动，列表会保留当前视口。
- 系统相册定位滚动锚点时只为候选记录构建完整照片身份。自定义相册的来源没有重叠授权域时，索引可跳过逐照片的别名去重查询。

`PicBranch-2.20.2.apk` 支持 Android 8.0 及以上，版本码为 45。发布页提供签名 APK 和对应的 SHA-256 校验文件。 [稳定版](https://github.com/HuaHua-Technophile/PicBranch/releases/latest) · [滚动测试版](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev)

## English

- Toolbar icons move continuously from their current positions when switching between system and custom albums. Search follows the slot resizing, and switching back mid-animation picks up from the current frame.
- Album switching does less redundant list configuration. Scrolling skips unnecessary panel redraws when there is no custom wallpaper. All Photos keeps the current viewport when a background refresh finishes after the user has scrolled.
- System album anchor lookup builds full photo identities only for matching candidate rows. The custom album index skips per-photo alias checks when the source permission scopes cannot overlap.

`PicBranch-2.20.2.apk` supports Android 8.0 and later and has version code 45. The release page provides the signed APK and its matching SHA-256 checksum. [Stable release](https://github.com/HuaHua-Technophile/PicBranch/releases/latest) · [Rolling preview](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev)
