# 图枝 PicBranch 2.40.0

## 简体中文

在资源管理器里复制或移动文件时，图枝从当前文件夹开始显示可选目录。可搜索当前层的子文件夹，点路径中的文件夹名跳回那一层，或按返回键逐层返回。选到原文件夹时，图枝会提示更换目标。

系统相册支持按名称或路径搜索。点选相册后，先核对高亮的目标，再提交。复制时，图枝不再额外弹窗确认。移动前仍需确认，Android 的授权提示照常显示。

复制本地文件或系统媒体时，若已知原文件大小，图枝会核对副本大小。大小不符会报告失败。批量操作系统媒体时，图枝按目标目录集中检查重名文件，写入前再逐个复查。

自定义画册只支持在同一来源内操作。系统相册的复制和移动需要 Android 11 或更高版本，照片和视频须分开操作，目标须为同一存储卷上的已有相册。检测到重名时，图枝会停止操作，不覆盖已有文件。

## English

When you copy or move files in the file browser, the destination picker opens in the current folder. Search its immediate subfolders, tap a folder in the path to jump back to it, or use Back to go up one level at a time. If you choose the source folder, PicBranch prompts you to pick another destination.

Search system albums by name or path. Tap an album and check the highlighted destination before submitting. PicBranch no longer asks for a second confirmation when copying. Moves still require confirmation, and Android may still ask for permission.

When the original size is known, PicBranch checks the size of each local file or system media copy and reports a failure if the sizes differ. For batch operations on system media, PicBranch checks for name conflicts by destination folder, then checks again before writing each file.

Transfers in custom albums stay within one source. Copying or moving system media requires Android 11 or later. Handle photos and videos separately and choose an existing album on the same storage volume. If PicBranch detects a name conflict, it stops the operation without overwriting the existing file.
