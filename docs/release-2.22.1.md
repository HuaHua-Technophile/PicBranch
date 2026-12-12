# 图枝 PicBranch 2.22.1

## 简体中文

- 修复阅读页随机切换时闪过其他图片的问题。滑动、淡化和翻转只作用于当前图与目标图，随机历史回看也使用所选动效。

- 首页和资源管理器的「多选」移至搜索左侧，与其他操作同排。手机竖屏窗口宽 384 dp 时，标准间距下顶栏左右各留 8 dp。资源管理器的路径与数量共用下方一行。搜索时仍能进入多选。
- 修复看图返回后切换列表逐行跳回顶部的问题。阅读器优先保留页码，长翻页文字可以换行，空间不足时改用带完整无障碍名称的箭头。取消拖动阅读或视频进度条时保留当前页或播放位置。
- 撤销目录授权后，隐藏该目录的缩略图、封面、进度和历史。重新授权同一目录可恢复记录。授权有效、仅网络中断时仍可查看已有预览。
- 文件和目录互换类型后，即使刷新中断，也只显示最近确认的类型。修正首页照片与视频统计、失效封面和超大目录容量汇总。删除后索引更新失败时，重叠授权目录会一同标为待刷新。
- 添加 SMB 来源时先验证账号和目录，移除来源或替换登录信息后停止复用旧连接。删除结果不确定时会提示刷新核对。修复授权变化后的选择残留，以及应用实例更换后仍使用旧图片版本的问题。
- 更新图片解码、拍摄时间解析、加密和构建依赖。补齐西班牙语、法语和葡萄牙语的整百万数量形式，更新七语实拍。
- 已知限制包括极窄窗口的按钮宽度会缩小，长选项需要横向滚动。外部程序原位替换文件且保留全部缓存标识时仍可能显示旧图。Ultra HDR 增益图已在红米 K80 Pro 验证，主机模拟环境无法保留该信息。

稳定版 `PicBranch-2.22.1.apk` 需要 Android 8.0 或更高版本，版本码为 58。请使用对应渠道的安装包覆盖升级，稳定版与滚动测试版的画册和目录授权彼此独立。[稳定版](https://github.com/HuaHua-Technophile/PicBranch/releases/latest) · [滚动测试版](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev)

## English

- Fixed unrelated images flashing during shuffled reading. Slide, fade, and flip transition directly between the current and target images, including when moving through shuffle history.

- Select multiple now sits immediately to the left of Search on the home and file browser toolbars. On a 384 dp wide phone in portrait with standard spacing, each side margin is 8 dp. The path and item count share the next row. Multi-select is also available while searching.
- Fixed the list drifting to the top after returning from a photo and switching layouts. The reader reserves space for the page counter. Long navigation labels wrap or use arrows with full accessibility labels. Cancelling a page or video scrub preserves the current page or playback position.
- Revoking folder access hides thumbnails, covers, progress and history for that folder. Grant access to the same folder again to restore its records. Cached previews remain available offline while access is valid.
- When an item changes between a file and a folder, an interrupted refresh shows only its most recently confirmed type. Fixed photo and video counts, stale covers and byte totals for large folders. Overlapping grants are marked for refresh if the index update fails after deletion.
- SMB imports now verify the account and folder before saving. Removing a source or updating its credentials retires the old connection. Uncertain deletion results prompt a refresh and review. Fixed stale selections after permission changes and stale image versions after an application instance is recreated.
- Updated image decoding, capture time parsing, cryptography and build dependencies. Added exact-million plural forms for Spanish, French and Portuguese and refreshed screenshots in all seven languages.
- In very narrow windows, buttons become narrower and long option rows scroll horizontally. External replacements that retain all cache identifiers can still show stale images. Ultra HDR gain maps were verified on a Redmi K80 Pro. The host simulation could not preserve them.

The stable `PicBranch-2.22.1.apk` requires Android 8.0 or later and has version code 58. Update using the same channel. Stable and rolling preview installations keep separate albums and folder grants. [Stable release](https://github.com/HuaHua-Technophile/PicBranch/releases/latest) · [Rolling preview](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev)
