# Earth Atlas 示例画册

Earth Atlas 用十一张 NASA 公开影像演示目录浏览。四个一级目录是 `01 Lakes`、`02 Dunes`、`03 Mountains` 和 `04 From Orbit`。最深的分支是 `01 Lakes/Wetlands/Channels`。红米 K80 Pro 截图保留了原生 1440 × 3200 像素。显示设置的缩略图示意也复用了纳米布沙丘、马拉斯皮纳冰川和大西洋沿岸沙丘。图枝安装包不包含完整的 Earth Atlas 画册。

项目 README 和介绍页的多语言实机图位于 `docs/media/l10n/`。简体中文、英语、西班牙语、葡萄牙语、法语、日语和俄语各有十八张对应截图。图枝 2.19 重拍了两栏首页、看图历史、二级资源管理器及显示新顶栏和字体导入按钮的设置场景。图枝 2.18.2 的一级和二级显示设置实拍展示了按住「缩略图」时的半透明水波。图枝 2.18.1 重拍了自定义相册首页及两种相册的「全部图片」。图枝 2.18 重拍了按文件夹浏览、整册和子树遍历、二级显示设置、文件夹详细信息、深层路径、排序及删除进度。删除演示使用独立的可丢弃目录。系统相册遍历演示在隔离包中用公开样片模拟部分授权。

截图均在红米 K80 Pro 上使用浅色主题和同一套演示画册拍摄。手机主屏实测为 1440 × 3200、600 dpi，系统字体缩放为 1.0。七语实拍使用同分辨率、同密度的虚拟屏，保留 1440 × 3200 原生像素，系统字体缩放保持 1.0，应用统一使用中字号档和标准间距。照片和目录沿用样片名称，按钮、状态、菜单及设置由应用以所选语言显示。

七种语言的 README 横幅采用同一宽幅排版，右侧以对应语言的遍历结果和带胶片带的看图实拍展示界面。项目介绍页的湖山主图来自公开样片。 [样片目录图](media/earth-atlas-tree.webp?v=2.17) · [简体中文宽幅横幅](media/l10n/zh/banner.webp?v=2.19) · [湖山主图](media/cover.jpg)

## 复现截图

打开下表中的 NASA 页面下载原图，按表内路径整理文件。后缀沿用下载文件的真实格式即可。实拍中的样片经 WebP 转码，所以后缀显示为 `.webp`。打开「自定义相册」，添加 `Earth Atlas`，将资源管理器排序设为「名称 → 正序」。

1. **遍历子文件夹。** 在 `Earth Atlas` 根目录点顶栏范围组里的叠图图标，可以看到来自各层的十一张图片。进入 `01 Lakes` 再点同一图标，一共显示四张。`01 Lakes` 自身两张，`Wetlands` 和它里面的 `Channels` 各一张。 [根目录](media/l10n/zh/folders.webp?v=2.18) · [文件夹详细信息](media/l10n/zh/explorer-details.webp?v=2.18) · [深层路径](media/l10n/zh/deep-path.webp?v=2.18) · [遍历整册](media/l10n/zh/explorer.webp?v=2.18) · [遍历湖泊目录](media/l10n/zh/subtree.webp?v=2.18)
2. **同层跨文件夹。** 在根目录的遍历结果打开 `02 Lake Baikal`，左滑到下一张 `03 Namib Dunes`，从 `01 Lakes` 进入同层的 `02 Dunes`。
3. **不同层跨文件夹。** 在 `03 Mountains` 的遍历结果打开 `05 Himalayas`，左滑到下一张 `06 Malaspina Glacier`，从当前目录进入其下的 `Glaciers`。

整册按名称升序时，从 `Wetlands` 的 `10 Lena Delta` 左滑到下一张，即可到达 `01 Lakes/Wetlands/Channels/11 Sundarbans.webp`，它是第 11/11 张。请在「阅读与导航」的沉浸文字中选择包含「路径」的模板。收起工具栏后，可查看图片所在目录和序号。使用资源管理器的文件夹视图打开图片时，默认浏览当前目录内的图片。 [看图页中的来源路径](media/l10n/zh/reader.webp?v=2.17)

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
