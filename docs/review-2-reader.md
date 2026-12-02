# 2.0 阅读与导航复审

C 负责阅读器和独立原型的随机后退行为，A 负责数据源与索引，B 负责渲染，总工程 Agent 构建 APK 并执行 Android 设备测试。

## 随机翻页

在「阅读与导航」开启「随机顺序翻页」后，默认的「也随机抽取」使上一张、下一张都从同一副牌抽取。开始时排除当前图，每轮不重复，手动翻页耗尽后重新洗牌。「回看随机历史」按实际图片 ID 后退和前进。退到历史开头时再抽取一张，随后前进可回到原图。幻灯片单独控制是否遵循随机和是否循环。[导航实现](../app/src/main/java/dev/picbranch/ui/ReaderPlayback.java) · [随机与历史](../app/src/main/java/dev/picbranch/ui/RandomReading.java)

| 复测 | 证据 |
| --- | --- |
| JDK 17、JUnit 4.13.2 | C 在新的临时目录编译、运行 4 个纯逻辑用例，得到 `OK (4 tests)`。用例覆盖 907 张无重复抽取、历史分支、向历史开头补图后原路返回，以及七种文字模板。[主机测试](../app/src/test/java/dev/picbranch/ui/ReaderLogicTest.java) |
| Android 阅读导航 | C 复核总工程 Agent 的最终真机日志，耗时 19.789 秒，`OK (3 tests)`。覆盖文件夹跨组、首尾循环、幻灯片按设定顺序前进和暂停、两轴连续阅读、重建、书签和隐藏适配器释放。新增用例从首张交替使用「上一张」「下一张」，检查六张图互不重复；重新进入历史模式后，从历史开头补图，再按实际图片 ID 双向重走。[设备测试](../app/src/androidTest/java/dev/picbranch/ui/ReaderNavigationTest.java) |
| 实际图片字幕 | C 复核了两次 `ActualCaptionTest` 设备结果。本地授权树和 SMB 分别通过 1 项，实际核对同一批 192 张图片中的目录、完整路径、640×480 文件头尺寸、文件字节、页序及重建后的显示。[真实来源测试](../app/src/androidTest/java/dev/picbranch/ui/ActualCaptionTest.java) |
| 单文件原型 | C 重新导出并用独立 Chrome 会话点击验收。6 张样片交替「上一张」「下一张」抽取 5 次，加上起始图正好 6 个不同页序；改为历史模式后可向前补图，并双向复走同一对图片。宽窄布局、离线加载和原有交互断言也通过。[原型验收脚本](../design/reader/verify.py) |

## A、B 与 C 的交审

- A 发现，系统相册 Activity 在进程仍存活时重建，旧图片总数可能超出新的授权范围。C 修改了初始化和前台恢复流程，重新查询当前可见范围，稳定 ID 失效时返回网格。A 复核了精确绑定来源和文件 ID 的删除结果，以及基于真实父目录导航的逻辑。设备夹具把 A16 在刷新时追加到平铺末尾，实际顺序仍是从 A15 到 A16，再到相邻目录的 B0。[数据审计](review-2-data.md)
- B 发现隐藏的分页或长卷仍可能持有全图和高级采样器，异步跳转也可能在失焦后才执行。C 改为只挂载当前全图适配器，切换时解绑旧适配器、清回收池、释放 Glide 视图目标并移除 Drawable；前台状态、窗口焦点和来源 ID 共同约束异步结果。C 复核了 B 在 Drawable 替换和视图分离时清理采样状态的实现。Glide 的共享内存缓存仍由其预算管理。[阅读器](../app/src/main/java/dev/picbranch/ui/GalleryActivity.java) · [渲染审计](review-2-render.md)
- 首轮长卷真机测试暴露出动态行尺寸替换 RecyclerView 内部布局参数引发的崩溃。C 改为原对象上更新宽高，保留 ViewHolder 关联。复测时分别停在横卷和纵卷的两张图片之间，再核对当前书签、切回分页和返回网格后的适配器状态。

## 模块接口和适用范围

- 设置入口使用 `ReaderSettings.show(Activity, ReaderOptions, Runnable)`，返回宿主管理的 `AlertDialog`。胶片带、翻页进度条独立保存。阅读器在实际图片可见且滚动停止后，通过 `ReadingProgress.record(key, id, position, total)` 保存每个画册的书签。
- 安卓和原型共用两个随机配置值。`random` 控制开关，`randomBack` 的 `draw` 表示双向抽取，`history` 表示可重走实际历史。旧配置没有 `randomBack` 时使用 `draw`。安卓通过 `ReaderOptions.put("randomBack", value)` 改写。
- 路径由 `Catalog.displayPath` 按需读取，组内、跨组和系统相册邻接分别通过 `neighborInFolder`、`adjacentFolder`、`adjacentSystemAlbum` 查询。模板需要尺寸时才额外读图头，来源无法提供且无缓存时显示「—」。SAF 的路径以用户授权的目录树为根。
- 随机历史在会话内最多保留 256 个图片 ID。配置重建保留活跃会话；进程重启从受大小限制的历史片段恢复，重新建立抽取牌堆。连续阅读的物理滚动保持索引次序，手动翻页动作和可选的幻灯片随机模式使用抽取牌堆。单文件原型使用本地样片；原文件删除和系统授权以 Android 设备记录为准。
