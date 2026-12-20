# 图枝 2.34.0 设置滑轨与缩略图专项复核

本次基线为 b2cdd12。两名子智能体分别处理设置滑轨和缩略图，并交换检查，第三名子智能体独立检查动效和复用机会。以下路径相对于 app/src/main/java/dev/picbranch/。优先级 P3 表示待确认的体验改进。

## 已改与已测

| 编号 | 审计项目 | 审计意见 | 反审计意见 | 最终决定 | 直接修改 | 验证证据 |
|---|---|---|---|---|---|---|
| #12、#14 | 字号与线程数 | 软件字号混用 pt 和 px，列表字号拖动时又切到 px，线程数缺少常驻读数 | 软件字号代表全局倍率，不能把实际屏幕像素当作字号 | 软件字号以 15 sp 为基准，数值和气泡共用格式。保留中间档旧值，直到用户选档 | 是 | InterfaceFontSize.java:19、SettingsSlider.java:74，SettingsControlsRegressionTest |
| #9、#19 | 滑点移动 | 点击换档时滑点跳变，软件字号切换会重建页面 | 如果延后写偏好，快速返回可能丢失选择 | 立即保存已提交的选择。滑点、气泡和轨道同步过渡 135 毫秒，反向从当前位置接续，完成后重建页面。系统关闭动画时直接更新 | 是 | SettingsSlider.java:191、SettingsPanel.java:1071，实机核对起点和终点，未测帧耗时 |
| #12、#19 | 图上文字 | 固定高度会在单行时遮住过多画面 | 相邻字段能合并，字段数量不等于行数 | 按首行基线和字体上边界算透明端，最下方黑色不透明度约 70%。复用时清除旧状态 | 是 | ThumbnailCaption.java:24、ExplorerCaptionDeviceTest，覆盖一行与四行 |
| #11、#14 | 开关与预览 | 关闭图上文字后要收起阴影选项 | 暂时关闭叠字不应抹掉用户上次选择 | 一级与二级分别记忆，二级随应用按钮保存。面板重置只处理本面板 | 是 | ExplorerDisplayOptions.java:278、ThumbnailShadeDeviceTest，含取消、重开和恢复默认 |

## 后续候选

| 编号 | 审计项目 | 审计意见 | 反审计意见 | 最终决定 | 直接修改 | 验证方法 |
|---|---|---|---|---|---|---|
| #11、#12 | 条件选项 | 封面填充、随机返回和字幕设置展开时内容突然出现 | 整页高度动画会带动滚动位置 | P3 优先共用显隐逻辑。用户展开时淡入约 120 毫秒，收起立即移出焦点，快切从当前透明度接续 | 否 | HomeDisplayOptions.java:90、ui/ReaderSettings.java:217 和 252，待测快切、读屏和关闭动画 |
| #9、#19 | 显示预览 | 缩略图和详情切换时重新装入预览和控件 | 重画整个面板会影响字号拖动和滚动锚点 | P3 只淡入新预览，切回时取消上一次过渡，首次加载不播放 | 否 | DisplayModePanel.java:76，待测连续切换和滚动位置 |
| #12、#14 | 编辑器按钮 | 文字按钮各自处理尺寸和反馈 | 暗色编辑器和原图按住对比需要即时响应 | P3 共用 48 dp 触区、焦点和按压反馈。切换工具只过渡图标与文字颜色 | 否 | ui/EditorActivity.java:157、ui/FrameTools.java:233、ui/MarkupTools.java:65，待测长按、取消和键盘 |
| #12、#18 | 调色与设置滑轨 | 可共用读数测宽和状态播报 | 连续调色和视频定位需要跟手 | P3 共享数值布局，保留不同输入逻辑 | 否 | render/AdjustmentSlider.java:32、SettingsSlider.java:299，待测窄屏和大字号 |
| #12、#18 | 改名对话框 | 单项与批量输入框的样式各自维护 | 批量预览、编号和冲突检查有独立规则 | P3 复用输入框、间距和按钮，保留校验逻辑 | 否 | AlbumPresentation.java:143、SelectionRename.java:37，待测冲突和取消 |

## 实机范围

Redmi K80 Pro，Android 17，隔离包 dev.picbranch.audit，虚拟屏 45，1440 × 3200，600 dpi，字体缩放 1.0。正常入口通过设备测试操作，展示截图使用隔离样片和预置选项。首次采集期间主屏窗口变化，已停止该会话，新建虚拟屏后重新取证。未向主屏发送输入。

设备回归计划 21 项，执行 21 项，通过 21 项，失败 0 项，跳过 0 项。包括 SettingsControlsRegressionTest 6 项、ExplorerCaptionDeviceTest 10 项、ThumbnailShadeDeviceTest 1 项、HomeDisplayOptionsTest 字号 1 项、SettingsDeviceTest 设置和搜索 2 项、ExplorerDisplayTest 重置 1 项。未在平板、极端字体缩放或真实 TalkBack 会话下验证，未做整库性能测试。

本地 Gradle Wrapper 执行 :app:assembleDebug、:app:assembleDebugAndroidTest、:app:testDebugUnitTest 和 :app:lintDebug。第一次单测缺少网络夹具，跳过 3 项。启动隔离 SMB 服务后重新执行，计划 111 项，实际执行和通过各 111 项，失败和跳过各 0 项。Lint 报告 0 个错误和 142 条警告。实拍中，西班牙语的名称字号和详情字号标题末尾仍会省略，读数保持可见。
