# 图枝 PicBranch 2.15

## 简体中文

- 自定义画册支持从当前层或子目录删除文件夹、图片、视频和普通文件。确认后，页面底部显示删除进度，可以继续浏览其他内容。存储端确认成功后，条目原位移除并显示结果。
- 成功删除时直接更新受影响的索引。索引完整时省去整册重扫，扫描中或出现部分失败时在后台复核索引。
- 受支持的 SMB 服务器在递归删除时每个子文件少一次请求。服务器明确拒绝该选项时，使用兼容路径。

[删除进度实拍](https://huahua-technophile.github.io/PicBranch/media/l10n/zh/delete-progress.webp?v=2.15)

`PicBranch-2.15.apk` 支持 Android 8.0 及以上，版本码为 35。发布页提供签名 APK 和对应的 SHA-256 校验文件。 [稳定版](https://github.com/HuaHua-Technophile/PicBranch/releases/latest) · [滚动测试版](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev)

## English

- Delete folders, photos, videos, and other files from any level of a custom album. After confirmation, progress appears at the bottom while you continue browsing other items. When storage confirms deletion, the item disappears and the result is shown.
- Successful deletion now updates the affected index entries directly. Complete indexes skip a full album rescan. When scanning is in progress or an operation fails partway through, the app checks the index in the background.
- Recursive SMB deletion can skip one protocol request per eligible file, with a compatibility path for older servers.

[Deletion progress on a device](https://huahua-technophile.github.io/PicBranch/media/l10n/en/delete-progress.webp?v=2.15)

`PicBranch-2.15.apk` supports Android 8.0 and later and has version code 35. The release page provides the signed APK and its matching SHA-256 checksum. [Stable release](https://github.com/HuaHua-Technophile/PicBranch/releases/latest) · [Rolling preview](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev)
