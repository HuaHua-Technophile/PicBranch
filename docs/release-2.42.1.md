# 图枝 PicBranch 2.42.1

## 简体中文

在首页照片网格或资源管理器里横拖多选时，手指一旦滑出网格的可操作区域，本次拖选就会取消，之前选好的照片仍然保留。拖到浮动顶栏或底栏时，不会再选中被遮住的照片。

关闭照片信息后，图枝会取消这次读取，跳过排队中已经关闭的请求。查看信息和定位照片分开处理。若网络来源暂时无法中断读取，再次打开详情时仍可能需要等上一次读取返回。

## English

Dragging outside the usable grid in the home photo feed or file explorer cancels the current range gesture and keeps your earlier selections. Dragging onto a floating toolbar no longer selects photos hidden behind it.

Closing photo details cancels the read and skips queued requests for dismissed dialogs. Photo location tasks now run separately from details reads. If a network source cannot interrupt an active read, reopening details may still have to wait for that read to return.
