# 短选项交互审查

2026-12-05。三个审查方向分别覆盖窄屏与触控、单选和拖拽状态、其他页面的短选项。各方向交换了检查清单，补上了字号放大、焦点区分、设置搜索和测试偏好恢复。

## 缩略图名称行数

- 首页和资源管理器都将「1 行」「2 行」「3 行」、名称复选框和手柄放在同一条横线上，点一次即选中。宽度不足时，行数选项横向收紧，保留 48 dp 点击高度。Android 推荐 48 × 48 dp，窄屏下按用户要求优先保证单行布局。[Android 单选控件](https://developer.android.com/develop/ui/views/components/radiobutton) · [Android 触控区域](https://developer.android.com/guide/topics/ui/accessibility/views/apps-views#use-large-simple-controls)
- 选中态和键盘焦点分别呈现。拖拽手柄与行数单选分开，资源管理器的「应用」「取消」「恢复默认值」继续管理整组显示设置。
- 搜索「名称行数」可定位到首页和资源管理器的显示设置。回归用例覆盖名称和选项属于同一拖拽条目、直接选择、应用和恢复默认值。

## 两级显示设置复用

- 顶部模式切换和实时样张使用同一套布局。缩略图与列表显示各自的选项，字号行、网格选项、密度和拖拽字段沿用共用控件。
- 字号按首页缩略图、首页列表、资源管理器缩略图、资源管理器列表分别读写。每组首次读取时沿用本级原有字号，选定后保存到该组。
- 首页与资源管理器的样张共用封面和文字布局。首页按画册字段与阅读进度渲染，资源管理器按文件字段、扩展名和叠字规则渲染。

## 其他可减少点按的地方

首页视图、资源管理器视图和看图时的屏幕方向已经平铺到设置页。可搜索选项名称，并在同组内直接点选。

| 优先级 | 位置 | 建议 |
| --- | --- | --- |
| 中 | [主题](../app/src/main/java/dev/picbranch/SettingsPanel.java) | 把 4 种主题就地展示，选中后预览。 |
| 中 | [分页转场和随机后退](../app/src/main/java/dev/picbranch/ui/ReaderSettings.java) | 分别直接展示 4 项和 2 项。 |
| 低 | [扫描并发数](../app/src/main/java/dev/picbranch/SettingsPanel.java)、[基础滤镜和缩放采样](../app/src/main/java/dev/picbranch/render/RenderSettings.java) | 选项少，可以考虑平铺。先在高级设置区确认术语的可读性和纵向占用。 |

默认缩放需要图示，播放倍速和手势映射有较多选项，适合用弹窗组织。清除历史需要确认。拖拽手柄的「上移／下移」菜单为键盘和辅助操作提供入口。[Android 分段按钮](https://developer.android.com/develop/ui/compose/components/segmented-button)
