# 图枝 PicBranch 2.37.0

## 简体中文

打开看图工具后翻页，文件名或路径换行时，顶栏会平滑展开或收起。快速翻回上一张，顶栏会从当前高度往回收，不会先撑到最高。图片保持原位。关闭系统动画后，高度会直接切换。

- 矮窗口里的裁切工具可以上下滚动，给图片预览留出空间。打开图片遇到过期列表时，可以重新定位，避免误开相邻图片。
- 文件大小和修改时间没变时，若来源提供了新的变更时间，图枝会重新读取缩略图和拍摄时间。在多个本机目录中授权了同一张图片，保存 EXIF 后也会更新关联索引。
- 修复重叠目录中收藏视频按名称搜索时可能漏项的问题。已索引文件改名后，历史和阅读进度会一并更新。
- 单条改名和删除前复核文件状态。SMB 重连时，如果服务器把普通账号降为访客，图枝会拒绝继续访问。EXIF 写入失败后，本地诊断会区分恢复成功和恢复结果不明。

如果文件标识、大小和时间等信息全部相同，且来源没有通知删除，图枝仍可能无法识别外部替换。改名记录同步不包括目录和系统媒体。

## English

With the viewer controls open, the header expands and contracts as filenames and paths wrap. Turning back mid-transition reverses the movement from the current height. The photo stays in place. Disabling system animations makes height changes immediate.

- Crop controls scroll in short windows to keep the preview visible. If the viewer receives a stale list, retry the lookup without opening a neighboring photo.
- A new change timestamp from the source invalidates thumbnails and capture times even when file size and modification time match. EXIF edits also invalidate index entries for the same photo in overlapping local folder grants.
- Fixed missing favorite videos in name searches across overlapping folders. Renaming indexed files now updates history and reading progress.
- Single-item rename and delete actions recheck file details. SMB reconnects reject a named account unexpectedly mapped to guest. Local diagnostics distinguish successful EXIF rollback from uncertain recovery.

External replacements may remain undetected when all identifying attributes match and the source reports no deletion. History and progress migration for renames excludes folders and system media.
