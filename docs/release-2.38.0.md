# 图枝 PicBranch 2.38.0

## 简体中文

- 首页先显示相册，停留后在空闲时准备设置页。修复自定义字体下重建设置页时的滚动偏移。首次打开大画册会升级索引，单个来源按名称升序翻到后几页更快。
- 图片内容已变、文件名和时间却没变时，在对应画册里手动刷新，可重新读取图片和拍摄时间。普通打开仍会使用缓存。修复系统相册里文件扩展名与媒体类型冲突、异常日期溢出等问题。
- 裁切时可以用键盘切换角点并按方向键微调，也可以使用无障碍操作。修复连续播放时第二段视频偶尔打不开的问题。
- 页面重建时，资源管理器最多恢复 64 项普通选择，播放队列最多恢复 128 项。超出长度限制、授权变化或文件身份无法确认时，部分状态不会恢复。按路径定位的目录改名后，会同步更新关联的收藏、历史和阅读位置。
- 移除画册会保留个人记录。重新添加后会重新读取预览。如果系统授权未能释放，可以重试。分享暂存最多 256 个文件，总计 1 GiB，单个文件最多 512 MiB。
- 正常保存 EXIF 仍直接更新原图。若上一次写入中断且图枝保留了可用备份，下次返回首页时可选择恢复。确认恢复会在系统相册新增一张修改前的图片，当前文件保持不变。
- 并行扫描遇到长时间无响应的子目录时，会保留未核实的旧记录。真实远端的超时和恢复时间取决于提供方，未覆盖所有 NAS、DAVx⁵ 和断电场景。

## English

- Albums appear before settings are prepared during idle time. Fixed a scroll offset when restoring settings with a custom font. The index upgrades on first use. Late pages load faster when sorting a single source by name in ascending order.
- Manually refresh the album to reload images and capture times when contents change without a new filename or timestamp. Normal opens still use the cache. Fixed conflicting file extensions and media types in system albums and overflow from invalid dates.
- Crop corners now support keyboard selection, arrow keys and accessibility actions. Fixed an intermittent failure to play the second video in a queue.
- After activity recreation, Explorer can restore up to 64 ordinary selections and the active playback queue can restore up to 128 items. Length limits, changed permissions or uncertain file identity may prevent restoration. Renaming path-based folders updates associated favorites, history and reading positions.
- Removing an album keeps personal records. Adding it again reloads previews. Permission release failures can be retried. Temporary sharing is capped at 256 files, 1 GiB total and 512 MiB per file.
- EXIF edits still update the original directly. If a write is interrupted and a usable backup remains, the home screen offers recovery. Confirming recovery adds the pre-edit image to the system gallery and leaves the current file untouched.
- Parallel scans retain unverified entries when a subfolder stalls. Remote timeout and recovery behavior depends on the provider. Testing did not cover every NAS, DAVx⁵ or power-loss scenario.
