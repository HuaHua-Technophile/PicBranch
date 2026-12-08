# 图枝 PicBranch 2.21.7

覆盖 2.21.6（versionCode 53）与 2.21.7（versionCode 54）两批改动。

## 简体中文

### 新增

- `ThumbnailBadge` 缩略图角标基类：文件夹标记与视频角标共用同一套底板、圆角策略、内边距和字号。
- `SettingsSwitch` 统一开关行：设置页四处手写 Switch 收敛为同一组件，标签统一 15 sp。
- `SettingsSlider` 带刻度滑轨：一行标题加四点刻度，无独立读数；拖动过程中只更新无障碍描述，松手才提交。
- `ic_chevron_right` 矢量箭头与 `pb_seek_tick` 刻度圆点。
- 「文件夹标记」分段带图标示意（文件夹图标 / 字母 A）。
- 「扫描并发线程数」滑轨（1~4 四点刻度、无读数）。

### 变更

- 文件夹角标更透明（60% 不透明度）、贴左上角无额外偏移、背景更小；列表圆角按 outline 半径内缩，不再被切角。
- 视频角标与文件夹角标统一设计语言。
- `compactAction` 删除，图标统一走 `compactCenteredAction`；分段图标与文字居中补偿，消除拉伸后的空隙。
- GalleryActivity 返回键改为矢量图标。
- DialogChoice 与 SettingsPanel 的箭头统一为 `ic_chevron_right` / 同一套尾随图标规则。
- 「扫描并发数」改名为「扫描并发线程数」；1~4 四段选项改为四点滑轨，拖动结束才提交。

### 修复

- 列表角标被圆角切角：改为按 outline 半径内缩（r·(1−1/√2)）。
- 分段图标与文字间距过大：居中补偿，图文贴合。
- 俄语「N 线程」误译为 темы（主题）→ потока。
- 滑轨在大字号或长译文下被挤压：标题宽度上限 60%，滑轨保留余量。
- `ACTION_CANCEL` 时读数与落盘不一致：取消手势也提交当前值，屏幕显示优先。

`PicBranch-2.21.7.apk` 支持 Android 8.0 及以上，版本码为 54。发布页提供签名 APK 和对应的 SHA-256 校验文件。 [稳定版](https://github.com/HuaHua-Technophile/PicBranch/releases/latest) · [滚动测试版](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev)

## English

Covers the 2.21.6 (versionCode 53) and 2.21.7 (versionCode 54) batches together.

### Added

- `ThumbnailBadge` base class for thumbnail cover labels: folder and video badges share one backdrop, corner strategy, padding and type scale.
- `SettingsSwitch` unified switch row: four hand-written switches collapse into one component with a shared 15 sp label.
- `SettingsSlider` ticked slider: a title plus four tick dots and no separate readout. Dragging only updates the accessibility description; the value commits when the gesture ends.
- `ic_chevron_right` vector chevron and `pb_seek_tick` tick dot.
- Folder-marker segmented control with icon samples (folder glyph / letter A).
- Scan threads slider (1–4, four ticks, no readout).

### Changed

- Folder badges are more transparent (60% opacity), sit flush in the top-start corner with no extra offset, and use a smaller backdrop. Video badges share the same design language.
- `compactAction` is gone; icons go through `compactCenteredAction`. GalleryActivity’s back control is now a vector. DialogChoice and SettingsPanel share one chevron rule.
- “Concurrent scan threads” is renamed to “Scan threads”. The 1–4 four-segment choice is now a four-tick slider that commits when the drag ends.

### Fixed

- List badges were clipped by the rounded outline: they now inset by the outline radius (r·(1−1/√2)).
- Segmented icons sat too far from their labels: equalised side padding keeps the pair centred.
- Russian “N threads” said темы (topics) instead of потока.
- Large type or long translations squeezed the slider: the title is capped at 60% of the row.
- `ACTION_CANCEL` left the readout and the saved value out of sync: a cancelled drag now commits the on-screen value.

`PicBranch-2.21.7.apk` supports Android 8.0 and later and has version code 54. The release page provides the signed APK and its matching SHA-256 checksum. [Stable release](https://github.com/HuaHua-Technophile/PicBranch/releases/latest) · [Rolling preview](https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev)
