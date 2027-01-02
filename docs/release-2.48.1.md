# 图枝 PicBranch 2.48.1

## 简体中文

- 首页和目录复用排序选项，读取排序字段时一并取出方向。系统相册、普通目录和 SMB 共享仍各自显示适用的选项。
- 统一图片打开、预载和离线预览的解码配置。保留原有缓存标识、仅从缓存读取的限制和图片方向处理。
- 删除没有调用方的旧入口，减少索引查询和显示设置中的多层转发。调整滑轨时，读屏说明和浮动提示共用同一次计算结果。
- 介绍页按截图文件名生成链接。版本号不变时，七语站点的 580 个输出文件与精简前逐字节一致。

162 项单元测试和 K80 Pro（Android 17）上的 128 项实机测试均通过。未在旧版 Android、实体平板或真实远程 NAS 上复测，未测量启动时间或帧率变化。

## English

- Home and folder views share sort choices and read the field and direction together. System albums, local folders and SMB shares retain their respective options.
- Opening images, preloading and offline previews share decoding settings. Cache identities, cache-only reads and image orientation handling are preserved.
- Removed unused entry points and redundant forwarding in index queries and display settings. Slider tooltips and accessibility descriptions reuse the same computed value.
- The website generates screenshot links from filenames. With the version held constant, all 580 output files across seven languages were byte-for-byte identical to the previous build.

All 162 unit tests and 128 device tests passed. Device tests ran on a K80 Pro with Android 17. Older Android versions, physical tablets and remote NAS devices were not retested. Startup time and frame rate were not benchmarked.
