# 图枝 PicBranch 2.36.0

## 简体中文

看图时点文件名右侧的 ⓘ，选择「编辑 EXIF」。修改后点「保存到原图」，图枝会更新当前文件，不再往相册里添加副本。清空字段会从原图中删除该项。图片裁切、滤镜等操作仍另存副本。

支持可写的 JPEG、PNG 和 WebP。可编辑拍摄时间、相机品牌和型号、镜头型号、作者、版权、描述。文字限 1024 个可打印 ASCII 字符，暂不支持中文。文件上限为 64 MiB、2.5 亿像素。

系统相册可能要求确认修改当前图片。若系统隐藏了定位信息，编辑时需要允许读取照片位置，才能保留原图中的定位数据。取消授权不会写入。自定义画册支持有写权限的 Android 本机存储目录和可独占写入的 SMB 文件。

如果原图已变、无法核对文件内容，或检测到未编辑的 EXIF 标签丢失，图枝会停止保存。写入失败时会尝试恢复原图。断电、进程异常退出或网络中断仍有风险。无法确认恢复时，请保留应用数据并检查原图。

## English

Tap ⓘ beside the filename, choose **Edit EXIF**, then **Save original**. PicBranch updates the current file without adding a copy to the gallery. Clearing a field removes it from the original. Cropping, filters and other photo edits still save a copy.

Writable JPEG, PNG and WebP images support edits to capture time, camera make and model, lens model, author, copyright and description. Text is limited to 1,024 printable ASCII characters and excludes Chinese characters. Files are limited to 64 MiB and 250 megapixels.

Android may request permission to modify the selected image. When location data is hidden, editing requires photo location access to preserve the original coordinates. Canceling permission leaves the file untouched. Custom albums support writable Android local storage folders and SMB files that allow exclusive writes.

PicBranch stops if the original has changed, the contents cannot be verified or an untouched EXIF tag would be lost. It attempts to restore the original after write failures. Power loss, process termination and network interruptions can still cause damage. If recovery cannot be confirmed, keep the app data and inspect the original.
