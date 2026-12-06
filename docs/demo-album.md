# Earth Atlas 示例画册

Earth Atlas 用九张不同的 NASA 公开影像演示目录浏览。红米 K80 Pro 截图保留了原生 1440 × 3200 像素。显示设置的缩略图示意也复用了纳米布沙丘、马拉斯皮纳冰川和大西洋沿岸沙丘。图枝安装包不包含完整的 Earth Atlas 画册。

项目 README 和介绍页的多语言实机图位于 `docs/media/l10n/`。简体中文、英语、西班牙语、葡萄牙语、法语、日语和俄语分别拍摄相册首页、递归资源管理器、看图、浏览设置和应用语言五个画面。所有画面来自红米 K80 Pro 上运行的图枝 2.9，使用浅色主题、同一套示例画册和 600 dpi 虚拟屏，保留 1440 × 3200 像素。照片和目录沿用样片名称，按钮、状态、菜单及设置由应用以所选语言显示。

中文 README 的[宽幅横幅](media/hero-2.9.webp)沿用[原版横幅](media/hero.jpg)的排版，右侧采用 2.9 的[遍历](media/l10n/zh/explorer.webp)和[看图](media/l10n/zh/reader.webp)实拍。其他语言的 README 使用[Earth Atlas 横幅](media/readme-banner.webp)，其中的纳米布沙丘、喜马拉雅和大西洋沿岸沙丘来自下表。项目介绍页使用[湖山主图](media/cover.jpg)。

## 复现截图

打开下表中的 NASA 页面下载原图，按表内路径整理文件。后缀沿用下载文件的真实格式即可。实拍中的样片经 WebP 转码，所以后缀显示为 `.webp`。打开「自定义相册」，添加 `Earth Atlas`，将资源管理器排序设为「名称 → 正序」。

1. **遍历子文件夹。** 在 `Earth Atlas` 根目录点返回按钮旁的叠图图标，可以看到来自各层的九张图片。进入 `03 Mountains` 再点同一图标，范围收窄到当前目录和 `Glaciers`，一共三张。 [根目录](media/atlas-folders.webp) · [全树](media/atlas-traverse.webp) · [子树](media/atlas-subtree.webp)
2. **同层跨文件夹。** 在根目录的遍历结果打开 `02 Lake Baikal`，左滑到下一张 `03 Namib Dunes`，从 `01 Lakes` 进入同层的 `02 Dunes`。 [翻页前](media/atlas-sibling-lake.webp) · [翻页后](media/atlas-sibling-dunes.webp)
3. **不同层跨文件夹。** 在 `03 Mountains` 的遍历结果打开 `05 Himalayas`，左滑到下一张 `06 Malaspina Glacier`，从当前目录进入其下的 `Glaciers`。 [翻页前](media/atlas-depth-mountains.webp) · [翻页后](media/atlas-depth-glacier.webp)

读图路径来自「阅读与导航」里的沉浸文字。选择包含「路径」的模板，可以在工具栏收起时看到图片所在目录以及序号。使用资源管理器的文件夹视图打开图片时，默认浏览当前目录内的图片。

## 图片出处

| 相对于 Earth Atlas 的路径 | NASA 原始来源 |
| --- | --- |
| `01 Lakes/01 Great Salt Lake` | [Great Salt Lake, Utah, USA](https://images.nasa.gov/details/s36-81-054) |
| `01 Lakes/02 Lake Baikal` | [Lake Baikal from STS-60](https://images.nasa.gov/details/sts060-87-087) |
| `02 Dunes/03 Namib Dunes` | [Namib Desert, Namibia](https://images.nasa.gov/details/PIA17632) |
| `02 Dunes/04 Atacama Coast` | [Atacama desert on the Pacific coast](https://images.nasa.gov/details/iss074e0315662) |
| `03 Mountains/05 Himalayas` | [Himalayan glaciers above the Tibetan Plateau](https://images.nasa.gov/details/iss074e0603582) |
| `03 Mountains/Glaciers/06 Malaspina Glacier` | [Malaspina Glacier, Alaska](https://images.nasa.gov/details/GSFC_20171208_Archive_e000507) |
| `03 Mountains/Glaciers/07 Susitna Glacier` | [Susitna Glacier, Alaska](https://images.nasa.gov/details/GSFC_20171208_Archive_e002000) |
| `04 From Orbit/08 Bear Lake and Great Salt Lake` | [Bear Lake and Great Salt Lake](https://images.nasa.gov/details/iss073e0865636) |
| `04 From Orbit/09 Dunes by the Atlantic` | [Namib Desert near the Atlantic coast](https://images.nasa.gov/details/iss073e0511487) |

各影像的贡献者见原始来源页。 [NASA 影像使用指南](https://www.nasa.gov/nasa-brand-center/images-and-media/)
