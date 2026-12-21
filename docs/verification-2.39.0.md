# 图枝 2.39.0 缩略图文字专项复核

基线为 9370455。Redmi K80 Pro，Android 17，隔离包 dev.picbranch.audit，Escrcpy 虚拟屏 57 和 58，1440 × 3200、600 dpi，系统字体缩放 1.0。两名子智能体分别复核偏好、设置和文字绘制，主执行者用同一组 Earth Atlas 公开样片复测。实拍中的时间轴和收藏页使用公开样片。多选和预览状态由隔离测试预置。

## 问题和取舍

源码位置相对于 app/src/main/java/dev/picbranch/。

|编号|审计项目|审计意见|反审计意见|最终决定|直接修复|验证证据|
|---|---|---|---|---|---|---|
|#12、#14|一级和二级的阴影选项|二级叠字和阴影分别占一行，阴影需要换成勾选框|直接把两个控件按相同宽度排布会挤压较长的文字|复用字段复选框，二级保留左侧主开关，右侧勾选阴影。长译文可以换行，极窄窗口可横向滚动|是|DisplayFieldOptions.java、SettingsSwitch.java:22、ExplorerDisplayOptions.java:280、HomeDisplayOptions.java:98 |
|#19、#21|默认值和升级|新设置和恢复默认都要勾选|旧版保存二级面板时也会写入关闭值，无法辨别是否手动取消|保留已存状态。一级即时保存，二级继续支持取消和应用|是|Prefs.java、ExplorerDisplay.java、ThumbnailShadeDeviceTest 和 ExplorerDisplayTest |
|#11、#14|设置搜索|打开面板后变更叠字，原搜索结果未及时切换|整页重建会丢失位置和焦点|在同一次搜索中切换复选框和前往叠字设置的入口，写入前重新检查依赖|是|SettingsPanel.java:381–435 |
|#12、#13|图下字影扩散|在亮色主题选深浅渐变背景，把缩略图文字移到图下，左侧深色区域的字边发白。暗色主题下黑影也偏散|整块浅底会挡住自定义背景。直接去掉字影，文字落在相近颜色上时难以辨认|两种主题都保留字影，收紧模糊半径，去掉偏移。亮色字色调深，暗色字色提亮。无背景时不额外加影。图上和详情列表保留原效果|是|ExplorerCaption.java:92、EffectText.java:19 和 122。标准档透明通道由 177 提至 240，白影和黑影半径均从 4.3125 像素降至 1.875 像素 |

## 同一背景下的图下文字

| 主题 | 2.38.0 | 2.39.0 |
|---|---|---|
| 亮色，深字白影 | [原版整屏](media/verification-2.39.0/zh-before.webp) | [改后整屏](media/verification-2.39.0/zh-after.webp) |
| 暗色，浅字黑影 | [原版整屏](media/verification-2.39.0/zh-dark-before.webp) | [改后整屏](media/verification-2.39.0/zh-dark-after.webp) |

四张图均为隔离演示。背景是为本次测试生成的深浅渐变，文件来自公开的 Earth Atlas 样片。可比较第一排左侧的大小、时间和文件名。检测值取自 Android 文字控件的实际绘制参数。

## 验证范围

Gradle Wrapper 执行 :app:assembleDebug、:app:assembleDebugAndroidTest、:app:testDebugUnitTest、:app:lintDebug。使用本机隔离 SMB 服务。单元测试计划 128，执行 128，通过 128，失败 0，跳过 0。Lint 有 141 条警告，错误 0。

实机回归计划 17 项，执行 17 项，通过 17 项，失败 0 项，跳过 0 项。设备测试包括 ThumbnailShadeDeviceTest 2 项、HomeBackgroundDeviceTest 2 项、ExplorerCaptionDeviceTest 10 项、ExplorerDisplayTest 1 项和 DisplaySettingsIconsDeviceTest 2 项。图标用例首次在英文环境查找中文名称失败，切回简体中文后重新运行通过。另核对七种语言各 7 张实拍，共 49 张。

未测平板和极窄分屏。极端字号及真实 TalkBack 会话也未实测。七种语言在标准竖屏核对。西班牙语中原有的两个长字号标题仍有省略，读数可见。
