# 图枝 PicBranch 2.47.2

## 简体中文

- 自定义画册按默认顺序倒序遍历图片时，翻页和返回原位置可以直接利用索引。仅适用于从画册根目录遍历全部图片且未筛选的情况。
- 首页刷新时先在原页查找当前图片。图片移到其他页时，可能多读取一页。返回应用时减少重复的画册权限比对。
- 时间轴按本地日期分组时减少临时对象。系统相册按名称排列时，时间轴只读取名称和两项时间。
- Android 13 及以上的阅读器在同一张图、采样方式、滤镜和伽马值不变时，跳过重复设置着色器参数。

[性能审计与测试范围](https://github.com/HuaHua-Technophile/PicBranch/blob/main/docs/audit-2.47.2.md)

## English

- Paging and position lookup now use the index directly when browsing all photos from a custom album’s root in reverse default order with no filters.
- Home refresh looks for the current photo on its previous page first. A photo that moved can cost one extra page read. Resuming the app also requires fewer album access comparisons.
- Local date grouping creates fewer temporary objects. When sorting system photos by name, the timeline reads only the name and two timestamps.
- On Android 13 and later, the reader skips redundant shader updates when the image, sampling mode, filter and gamma are unchanged.
