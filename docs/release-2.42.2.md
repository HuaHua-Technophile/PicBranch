# 图枝 PicBranch 2.42.2

## 简体中文

- 改名或移动照片时，图枝会更新已确认的收藏、旋转角度、阅读进度和历史记录。移动到另一个系统相册时，保留目标相册原有的阅读位置。删除后只清理已核实的关联记录。
- 按拍摄时间排列时，新读取的 EXIF 时间可区分同一秒内的连拍。已有画册可刷新原件，重新读取拍摄时间。手选的文件夹封面移出该目录后，改用目录内的照片。
- 修复系统相册重试后仍显示旧错误、删除过程中无法进入其他文件夹，以及随机阅读遇到较长路径时丢失当前位置的问题。
- 本地目录返回的文件信息不完整或文件类型不符时，停止相关写入。部分媒体授权下无法确认文件已删除时，保留本地记录。
- 反馈框保留超长粘贴内容，按 Unicode 码点计数。仅有空白、零宽空格或零宽连接符的内容无法提交。网址中的协议和紧随其后的 www. 只计作一个链接。

跨大量长路径相册批量删除且操作期间应用进程重建时，图枝会缩小保存的确认清单，只按原始媒体地址核对播放列表。其他关联记录可能保留。

## English

- Renames and moves now update confirmed favorites, saved rotations, reading positions and history. Moving a photo between system albums preserves the destination album’s existing position. Deletion clears only verified references.
- Newly read EXIF timestamps distinguish burst shots within a second. Refresh originals in existing albums to reread timestamps. A selected folder cover now falls back to a photo in that folder when the original moves outside it.
- Fixed stale errors after retrying system albums, navigation to other folders during deletion, and loss of the current position in shuffle history with long paths.
- Incomplete document metadata or a conflicting file type stops the affected write. When partial media access prevents verification of a deletion, local records are retained.
- Feedback keeps overlong pasted drafts and counts Unicode code points. Drafts containing only whitespace, zero-width spaces or zero-width joiners cannot be submitted. A URL scheme immediately followed by www. counts as one link.

If the process restarts during a large deletion across many albums with long paths, the saved confirmation list may fall back to media URIs only. In that case, only playlist references are reconciled and other records can remain.
