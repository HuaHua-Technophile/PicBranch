# Earth Atlas 示例画册

Earth Atlas 用十一张 NASA 公开影像演示目录浏览。四个一级目录是 `01 Lakes`、`02 Dunes`、`03 Mountains` 和 `04 From Orbit`。最深的分支是 `01 Lakes/Wetlands/Channels`。红米 K80 Pro 截图保留了原生 1440 × 3200 像素。显示设置的缩略图示意也复用了纳米布沙丘、马拉斯皮纳冰川和大西洋沿岸沙丘。图枝安装包不包含完整的 Earth Atlas 画册。

项目 README 和介绍页的多语言实机图位于 `docs/media/l10n/`，涵盖简体中文、英语、西班牙语、葡萄牙语、法语、日语和俄语。图枝 2.22.4（版本码 61）更新了自定义相册首页、系统相册遍历、目录列表和整册遍历的七语截图。视频样片由同一套公开 NASA 影像制作。相册首页和资源管理器的玻璃顶栏位置一致。「多选」在第一行，紧靠「搜索」左侧。进入画册后，第二行只显示路径和数量。删除进度实拍在隔离测试包中呈现原生进度组件，目录只含可丢弃样片。系统相册遍历演示在隔离包中用公开样片模拟部分授权。

图枝 2.23.0（版本码 62）重拍了首页、目录、整册与子目录遍历、阅读器、看图工具、阅读设置、界面与性能、缩略图设置、视频条目预览和视频播放，共 77 张。视频条目预览在隔离包的设置草稿中打开。视频播放实拍使用纳米布沙丘公开照片制作的 18 秒竖屏片段。

截图均在红米 K80 Pro 上使用浅色主题和同一套演示画册拍摄。手机主屏实测为 1440 × 3200、600 dpi，系统字体缩放为 1.0。七语实拍使用同分辨率、同密度的虚拟屏，保留 1440 × 3200 原生像素，系统字体缩放保持 1.0，应用统一使用中字号档和标准间距。竖屏时，相册首页和资源管理器的顶栏左右各留 8 dp。照片和目录沿用样片名称，按钮、状态、菜单及设置由应用以所选语言显示。

图枝 2.29.0（版本码 74）的阅读底栏、阅读与导航、看图效果共 21 张实拍，均在 K80 Pro 的隔离测试包中拍摄。演示画册使用 Earth Atlas 的十一张公开样片。测试包读取样片并建立索引后，预置扫描完成状态，直接打开第 11 张图片。阅读与导航面板由测试代码打开，底栏和看图效果面板通过点击展开。

图枝 2.31.0（版本码 77）在 K80 Pro 的独立虚拟屏上重新拍摄了七种语言的看图顶栏、工具菜单和看图效果，共 21 张。隔离测试包给第 11 张公开样片设置了目录层级，预置索引扫描完成状态。三个界面都通过点击打开。横幅沿用各语言的目录遍历实拍，更新了右侧看图画面。

七种语言的 README 横幅采用同一宽幅排版，右侧以对应语言的遍历结果和带胶片带的看图实拍展示界面。项目介绍页的湖山主图来自公开样片。 [样片目录图](media/earth-atlas-tree.webp?v=2.17) · [简体中文宽幅横幅](media/l10n/zh/banner.webp?v=2.39.1) · [湖山主图](media/cover.jpg)

## 复现截图

打开下表中的 NASA 页面下载原图，按表内路径整理文件。后缀沿用下载文件的真实格式即可。实拍中的样片经 WebP 转码，所以后缀显示为 `.webp`。打开「自定义相册」，添加 `Earth Atlas`，将资源管理器排序设为「名称 → 正序」。

1. **遍历子文件夹。** 在 `Earth Atlas` 根目录点顶栏范围组里的叠图图标，可以看到来自各层的十一张图片。进入 `01 Lakes` 再点同一图标，一共显示四张。`01 Lakes` 自身两张，`Wetlands` 和它里面的 `Channels` 各一张。 [根目录](media/l10n/zh/folders.webp?v=2.39.1) · [文件夹详细信息](media/l10n/zh/explorer-details.webp?v=2.24.0) · [深层路径](media/l10n/zh/deep-path.webp?v=2.39.1) · [遍历整册](media/l10n/zh/explorer.webp?v=2.39.1) · [遍历湖泊目录](media/l10n/zh/subtree.webp?v=2.39.1)
2. **同层跨文件夹。** 在根目录的遍历结果打开 `02 Lake Baikal`，左滑到下一张 `03 Namib Dunes`，从 `01 Lakes` 进入同层的 `02 Dunes`。
3. **不同层跨文件夹。** 在 `03 Mountains` 的遍历结果打开 `05 Himalayas`，左滑到下一张 `06 Malaspina Glacier`，从当前目录进入其下的 `Glaciers`。

整册按名称升序时，从 `Wetlands` 的 `10 Lena Delta` 左滑到下一张，即可到达 `01 Lakes/Wetlands/Channels/11 Sundarbans.webp`，它是第 11/11 张。请在「阅读与导航」的沉浸文字中选择包含「路径」的模板。收起工具栏后，可查看图片所在目录和序号。使用资源管理器的文件夹视图打开图片时，默认浏览当前目录内的图片。 [看图页中的来源路径](media/l10n/zh/reader.webp?v=2.23.0) · [展开看图工具栏](media/l10n/zh/reader-tools.webp?v=2.39.1) · [图片信息](media/l10n/zh/reader-exif.webp?v=2.36.0) · [编辑原图 EXIF](media/l10n/zh/reader-exif-edit.webp?v=2.36.0)

图片信息演示使用同一张公开样片的副本，另加作者 NASA Earth Observatory 和描述 Sundarbans, Bangladesh，供展示 EXIF 字段。编辑页演示把作者从 NASA 改为 NASA Earth Observatory，截图时尚未保存。

在自定义相册和资源管理器中，长按公开样片条目后再单点另一项。也可先点顶栏第一行放大镜左侧的「多选」，再依次点两个条目。顶栏显示已选两项。 [首页多选](media/l10n/zh/home-selection.webp?v=2.39.0) · [资源管理器多选](media/l10n/zh/explorer-selection.webp?v=2.39.0)

## 图片出处

| 相对于 Earth Atlas 的路径 | NASA 原始来源 |
| --- | --- |
| `01 Lakes/01 Great Salt Lake` | [Great Salt Lake, Utah, USA](https://images.nasa.gov/details/s36-81-054) |
| `01 Lakes/02 Lake Baikal` | [Lake Baikal from STS-60](https://images.nasa.gov/details/sts060-87-087) |
| `01 Lakes/Wetlands/10 Lena Delta` | [Lena River Delta](https://science.nasa.gov/earth/earth-observatory/lena-river-delta-2704/) |
| `01 Lakes/Wetlands/Channels/11 Sundarbans` | [Sundarbans, Bangladesh](https://science.nasa.gov/earth/earth-observatory/sundarbans-bangladesh-7028/) |
| `02 Dunes/03 Namib Dunes` | [Namib Desert, Namibia](https://images.nasa.gov/details/PIA17632) |
| `02 Dunes/04 Atacama Coast` | [Atacama desert on the Pacific coast](https://images.nasa.gov/details/iss074e0315662) |
| `03 Mountains/05 Himalayas` | [Himalayan glaciers above the Tibetan Plateau](https://images.nasa.gov/details/iss074e0603582) |
| `03 Mountains/Glaciers/06 Malaspina Glacier` | [Malaspina Glacier, Alaska](https://images.nasa.gov/details/GSFC_20171208_Archive_e000507) |
| `03 Mountains/Glaciers/07 Susitna Glacier` | [Susitna Glacier, Alaska](https://images.nasa.gov/details/GSFC_20171208_Archive_e002000) |
| `04 From Orbit/08 Bear Lake and Great Salt Lake` | [Bear Lake and Great Salt Lake](https://images.nasa.gov/details/iss073e0865636) |
| `04 From Orbit/09 Dunes by the Atlantic` | [Namib Desert near the Atlantic coast](https://images.nasa.gov/details/iss073e0511487) |

各影像的贡献者见原始来源页。 [NASA 影像使用指南](https://www.nasa.gov/nasa-brand-center/images-and-media/)

## 2.33.0 时间轴和收藏

本版用红米 K80 Pro 的隔离测试包拍摄，七种语言各九张。样片来自 Earth Atlas 的 11 张公开图片。测试包在自己的媒体库里设置演示日期，预选 8 张收藏。滚动演示循环使用这些样片，生成 60 条记录，方便展示跨日滚动。图片上的日期用于演示分组，不代表原图拍摄日期。

首页和资源管理器的多选画面由测试代码长按首张、再点第二张得到。自定义相册的时间轴示例开启了「自定义画册遍历时包含收藏」。滚动日期浮签示例关闭了分组标题，按修改时间排序。收藏、排序和时间轴的初始状态由测试包预设。

[自定义相册时间轴](media/l10n/zh/custom-dates.webp?v=2.33.0) · [滚动日期浮签](media/l10n/zh/scroll-date.webp?v=2.33.0) · [收藏页](media/l10n/zh/favorites.webp?v=2.39.0)

### 2.38.0 实机演示

2.45.0 的[裁切界面](media/l10n/zh/editor.webp?v=2.45.0)、自动调光、实心遮挡和另存副本截图使用 NASA 的马拉斯皮纳冰川样片。播放列表及详情使用隔离测试包生成的演示图片。[移除画册](media/l10n/zh/remove-import.webp?v=2.38.0)展示隔离包中的确认框，没有移除个人画册。[EXIF 中断恢复](media/l10n/zh/recovery.webp?v=2.38.0)使用预置的测试恢复标记。图中的时间是样片标记生成时间，未对手机执行断电操作。

### 2.47.0 看图设置与手势

[九宫格](media/l10n/zh/tap-grid.webp?v=2.47.0)、[看图工具菜单](media/l10n/zh/reader-settings.webp?v=2.47.0)和[设置首页](media/l10n/zh/viewer-settings.webp?v=2.47.0)均由红米 K80 Pro 的隔离测试包在浅色模式下实拍，七种语言各六张，原图为 1440 × 3200 像素。[屏幕与信息](media/l10n/zh/screen-options.webp?v=2.47.0)和[沉浸预览图](media/l10n/zh/immersive-strip.webp?v=2.47.0)展示开启预览图后的效果。九宫格与对话框为隔离包预设的演示状态，彩色图块为测试包生成的样片。手势测试使用九张图片，先按顺序前进，关闭随机模式后再从末张随机跳转。删除操作只验证到确认和取消。

### 2.48.0 阅读排版、分辨率与复制目标

红米 K80 Pro 上的隔离测试包预设了三个演示场景。七种语言各三张，均为浅色模式，原图 1440 × 3200 像素、600 dpi，系统字体比例 1.0。

- [阅读排版](media/l10n/zh/reader-flow.webp?v=2.48.0)选中纵向连续滚动，同时开启底部胶片带和翻页进度条。
- [分辨率筛选](media/l10n/zh/pixel-filter.webp?v=2.48.0)限定宽度为 1080 像素，高度不限。
- [复制目标](media/l10n/zh/transfer-picker.webp?v=2.48.0)使用模拟目录和两条演示文件记录，仅打开目标选择窗口，没有复制个人文件。
