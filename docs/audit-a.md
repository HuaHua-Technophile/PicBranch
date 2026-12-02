# A 的交叉审计记录

## B · 递归索引和刷新

审阅了 `index/ImageWalker.java`、`index/Index.java` 和 Android 上的 `index/IndexTest.java`。生产代码位于 `app/src/main/java/dev/picbranch/`，设备测试位于 `app/src/androidTest/java/dev/picbranch/`。

| 位置 | 触发条件和影响 | 修复、复核与复测 |
| --- | --- | --- |
| `Index.Writer.flush`，现 `Index.java:148` | 热刷新时，旧代码对每个已有且未变的图片依次尝试插入、条件更新元数据和更新扫描标记，同一个主键访问三次。 | 总 Agent 改成先按主键一次更新元数据和扫描标记，仅缺行才追加序号。A 复读了事务边界、重复 ID、更新后的序号与收尾通知。A 在内存 SQLite 中回放同一组 900 行，用 SQL trace 实测旧逻辑 2700 条、新逻辑 900 条，核对 900 个扫描标记和全部连续序号。此数值是语句计数，整机性能由设备测试记录。 |
| `Index.scan`，现 `Index.java:86` | 已经被取消的扫描晚到时，旧逻辑先换扫描令牌并清空完成状态，可能覆盖已完成的索引状态。 | 总 Agent 将取消检查移入首次写事务且置于更新之前。A 复读对应回归用例 `anAlreadyCancelledRefreshCannotInvalidatePreviousGeneration`。复测先完成扫描，再传入一开始就取消的任务，检查图片位置、总数和完成状态。 |
| `ImageWalker.java:41` | 根目录下大量子目录已经入队时，若整台共享断开，逐个重连会推迟失败提示。只有单个子目录拒绝访问时，仍应看见其他兄弟目录。 | A 复读 B 对全源不可用与目录局部失败的区分，并核对 SMB 分类。复测让首个子目录报告连接中断，再让单个目录报告拒绝访问。前者应停止后续列举，后者应继续扫描可达兄弟。两种情况下都保留旧索引。 |

## C · 网格、看图与设备适配

审阅了 `ui/GalleryActivity.java`、`ui/PageWindow.java`、`ui/ZoomImage.java`、`ui/PhotoRequests.java` 及 `ui/GalleryDeviceTest.java`、`ui/PhotoRequestsTest.java`。核对了网格与翻页共用分页结果，返回和重建按文件 ID 异步查位，以及解码目标大小和缓存键。

| 位置 | 触发条件和影响 | 修复、复核与复测 |
| --- | --- | --- |
| `PhotoRequests.Read.loadData` | Glide 取消发生在开始读取前，或发生在共享文件打开期间时，旧逻辑直接返回，使已启动请求缺少终结回调。旧实现还在与主线程共用的锁内关闭流，慢网络可能拖慢取消。 | C 改为对取消的两条分支回调空数据，文件关闭在锁外。A 复读代码，确认主线程取消只写可见标志。复测在开始和打开文件期间分别取消，检查回调次数为 1。模拟缓慢关闭，检查主线程可继续接收触摸。 |
| `PhotoRequests.thumbnail`、`PhotoRequests.full`、`PreviewVersions` | SAF 提供方缺少修改时间时，刷新会使用新的版本键，离线重新打开可能失去已经解码的缩略图。 | C 按文件身份、目标尺寸和裁切方式记住最后一次成功解码的版本，在 Glide 磁盘缓存中查旧图，并请求当前代次的新图。A 复读了读写边界和缓存命中后启动前台请求的路径。复测版本未知的图片时，先在线查看，再退出应用、断网重开，检查旧图能显示；同一文件内容更新后恢复联网，检查新图取代旧图。 |

`GalleryDeviceTest` 通过离线缓存清单走点击、跨目录滑动、Activity 重建和返回，使用的占位记录不提供实际图片。因此完整解码、实际手势缩放和 SAF、SMB 图像一致性还要在真实图片路径上验收。Glide 对回调与取消线程的规定见其接口文档。[Glide DataFetcher](https://raw.githubusercontent.com/bumptech/glide/v4.16.0/library/src/main/java/com/bumptech/glide/load/data/DataFetcher.java)

## A · 数据源复核

B 检查了整源离线与目录局部失败的分流。C 检查了 SAF 坏行之后的正常记录、加载未完成状态和错误脱敏。A 将投影中缺少必需 ID 或名称的行跳过，保留正常兄弟，未知 MIME 的记录按扩展名继续识别，扫描最后报告不完整。`SourceDeviceTest` 包含坏行在前、未知 MIME、取消、密文关联位置及篡改后重新打开等断言。

A 使用 JDK 17、SMBJ 0.15.0、JUnit 4.13.2 对仅绑定回环的 Scapy 2.7.0 只读合成共享执行实际文件读取。强制 SMB 3.0.2 通过 3 图清单、大小和格式签名、取消、关闭真实客户端套接字、重建连接后再次核对的全部断言。强制 SMB 3.1.1 时，原版测试服务器额外答复客户端没有请求的签名算法协商项，引出上游接收线程解码异常。A 在私有接收器边界把此类解码失败转入 SMBJ 的传输错误处理并复测，应用收到已脱敏的连接异常。B 和 C 独立复核了边界。

在 Scapy 的临时测试副本中，只将上述响应项限定为客户端已请求时返回，保留 SMB 3.1.1、签名、加密协商、用户认证、端点和相同清单，再执行相同 JUnit 检查。正式数据源及端点测试两项均通过。此处区分了标准协商互通和原版夹具的扩展不兼容；实际 NAS 的互通结果取决于独立端到端验证。[Microsoft SMB2 NEGOTIATE 请求处理](https://learn.microsoft.com/en-us/openspecs/windows_protocols/ms-smb2/b39f253e-4963-40df-8dff-2f9040ebbeb1) · [Scapy SMB 文档](https://scapy.readthedocs.io/en/latest/layers/smb.html)

总 Agent 另在 Android 设备上运行 `Smb3DeviceTest`，A 核对了设备结果。两个方言用例均通过，共 0.412 秒。每个用例读取三份文件至流结束，校验列举的长度，使用 Android `BitmapFactory` 解码并读取像素；两份同名文件按独立路径核对。设备通过 ADB 端口转发访问同一台回环测试服务。

## 复跑 SMB 3 设备用例

在项目根目录使用 PowerShell。测试手机需开启 USB 调试，预先安装本项目的 debug APK 与 Android 测试 APK。下面用 Python 3.12 建立临时环境，按实测版本安装 PyPI 依赖。ADB 路径和设备序列号请替换为本机值。

```powershell
$testEnv = Join-Path $env:TEMP 'PicBranchSmb3Venv'
$env:PIP_CACHE_DIR = Join-Path $env:TEMP 'PicBranchPipCache'
py -3.12 -m venv $testEnv
$testPython = Join-Path $testEnv 'Scripts\python.exe'
& $testPython -m pip install 'scapy==2.7.0' 'Pillow==13.0.0' 'cryptography==50.0.2'
& $testPython -B tests\serve_smb3_fixture.py --prepare-only
$adb = Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe'
$serial = '设备序列号'
& $testPython -B tests\serve_smb3_fixture.py --adb $adb --serial $serial
```

服务在前台运行。它每次生成随机账户口令、三张已知图片与同一份 192 图基准相册，仅监听 `127.0.0.1:18446`。口令经标准输入写入测试设备的应用私有缓存。为避免覆盖已有映射，启动时要求 ADB 的 18446 转发端口空闲。在第二个 PowerShell 窗口运行设备测试。

```powershell
$adb = Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe'
$serial = '设备序列号'
& $adb -s $serial shell am instrument -w -e smb3 true -e class dev.picbranch.source.Smb3DeviceTest dev.picbranch.test/androidx.test.runner.AndroidJUnitRunner
```

两个方言应分别完成，末行显示 `OK (2 tests)`。在服务窗口按 Ctrl+C 结束本轮，脚本清理本轮的 ADB 转发、设备测试口令和临时副本。只跑主机 JUnit 时，可省略服务启动参数 `--adb` 和 `--serial`，向 `SmbIntegrationTest` 提供屏幕上显示的口令文件及相应端点环境变量。
