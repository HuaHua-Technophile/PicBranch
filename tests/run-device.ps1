param(
    [Parameter(Mandatory)][string] $Adb,
    [Parameter(Mandatory)][string] $Serial,
    [Parameter(Mandatory)][ValidateRange(1,2147483647)][int] $DisplayId,
    [ValidateSet('suite','selection','access','settings','feedback','theme','benchmark','decode','local','smb','real-local','real-smb','smb3','grant','pinch-local','pinch-smb','offline-local','offline-smb','recovered-local','recovered-smb','cleanup','reader','render','delete-saf','delete-media','delete-smb','scan-threads','system-home','progress-font')][string[]] $Cases = @('suite'),
    [ValidateSet('dev.picbranch.audit')][string] $TargetPackage = 'dev.picbranch.audit',
    [ValidatePattern('^[a-zA-Z0-9_-]+$')][string] $Tag = 'current'
)
$ErrorActionPreference = 'Stop'
$logs = Join-Path $env:TEMP 'PicBranchTools'
New-Item -ItemType Directory -Force -Path $logs | Out-Null
$testPackage = "$TargetPackage.test"
$instrumentation = "$testPackage/dev.picbranch.IsolatedRunner"
$registered = & $Adb -s $Serial shell pm list instrumentation $TargetPackage
$expected = "instrumentation:$([regex]::Escape($instrumentation)) \(target=$([regex]::Escape($TargetPackage))\)"
if ($LASTEXITCODE -ne 0 -or -not ($registered -match "^$expected$")) {
    throw "设备上找不到 $TargetPackage 对应的测试运行器 $instrumentation"
}
$packagePath = & $Adb -s $Serial shell pm path $TargetPackage
if ($LASTEXITCODE -ne 0 -or -not ($packagePath -match '^package:')) {
    throw "设备上未安装测试目标 $TargetPackage"
}
function Assert-VerifiedDisplay {
    $screens = @(& $Adb -s $Serial shell cmd display get-displays | Where-Object { $_ -match 'Display id \d+: DisplayInfo\{"scrcpy"' })
    if ($LASTEXITCODE -ne 0 -or $screens.Count -ne 1 -or $screens[0] -notmatch "Display id ${DisplayId}: " -or $screens[0] -notmatch 'type VIRTUAL') {
        throw '必须提供本次 Escrcpy 创建的唯一非零虚拟屏 ID'
    }
}
function Get-PrimaryFocus {
    $windows = (& $Adb -s $Serial shell dumpsys window displays) -join "`n"
    if ($LASTEXITCODE -ne 0 -or $windows -notmatch '(?s)Display: mDisplayId=0\b(?:(?!Display: mDisplayId=).)*?mCurrentFocus=([^\r\n]+)') {
        throw '无法确认主屏状态'
    }
    return $Matches[1].Trim()
}

function Assert-TestFocus([string] $Expected, [ref] $UnfocusedUntil) {
    $actual = Get-PrimaryFocus
    if ($actual -eq $Expected) {
        $UnfocusedUntil.Value = $null
        return
    }
    if ($actual -ne 'null') { throw '主屏出现其他窗口，已停止本轮测试' }
    if ($null -eq $UnfocusedUntil.Value) {
        $UnfocusedUntil.Value = [DateTime]::UtcNow.AddSeconds(4)
        Write-Output '主屏暂时失焦，正在核对原窗口恢复'
    }
    if ([DateTime]::UtcNow -ge $UnfocusedUntil.Value) { throw '主屏焦点未恢复，已停止本轮测试' }
}

$failed = @()
foreach ($case in $Cases) {
    Assert-VerifiedDisplay
    $focus = Get-PrimaryFocus
    if ($focus -match 'dev\.picbranch\.audit|ConfirmStartActivity|permissioncontroller') { throw '主屏存在启动确认、权限弹窗或隔离测试窗口' }
    if ($case -in 'grant','delete-media') {
        throw "$case 依赖未绑定的系统窗口或全局输入，不能在本次隔离测试中执行"
    }
    $argsForTest = switch ($case) {
        'suite' {
            $core = @('index.IndexTest','index.DirectoryMigrationTest','index.FileExplorerIndexTest','index.FolderNavigationTest',
                'index.VisiblePhotoIndexTest','source.SourceDeviceTest','source.MediaProjectionDeviceTest',
                'source.DeleteFixtureDeviceTest#providerCapabilityRejectsFolderOrReadOnlyDocumentBeforeDelete',
                'SettingsSearchCatalogTest','ViewingHistoryTest','PrefsDeviceTest','ProgressAndFontTest')
            @('-e','class',(($core | ForEach-Object { "dev.picbranch.$_" }) -join ','))
        }
        'feedback' { @('-e','class','dev.picbranch.SettingsDeviceTest#feedbackRequiresOnlyNonBlankTextAndSupportsCancel') }
        'settings' { @('-e','class','dev.picbranch.SettingsControlsRegressionTest,dev.picbranch.ui.PlaybackSeekBarTest') }
        'theme' { @('-e','class','dev.picbranch.ThemeDeviceTest') }
        'access' { @('-e','class','dev.picbranch.HomeSearchDeviceTest#revokedTreeHidesWarmCoverAndHistoryUntilTheGrantReturns') }
        'selection' { @('-e','class','dev.picbranch.BrowseSelectionDeviceTest') }
        'benchmark' { @('-e','class','dev.picbranch.index.IndexBenchmarkTest') }
        'decode' { @('-e','class','dev.picbranch.ui.NativeDecodeDeviceTest,dev.picbranch.ui.ExifDecodeDeviceTest,dev.picbranch.ui.ReplacementCacheTest') }
        'grant' { @('-e','class','dev.picbranch.FixtureGrantTest','-e','grantFixture','1','-e','writableFixture','1') }
        'reader' { @('-e','class','dev.picbranch.ui.ReaderNavigationTest') }
        'render' { @('-e','class','dev.picbranch.render.BackgroundChoicesDeviceTest,dev.picbranch.ui.NativeDecodeDeviceTest,dev.picbranch.ui.HdrWindowTest,dev.picbranch.ui.RenderDeviceTest,dev.picbranch.ui.ReplacementCacheTest') }
        'delete-saf' { @('-e','class','dev.picbranch.source.DeleteFixtureDeviceTest#grantedSafTreeDeletesOnlyNewMarkerFile','-e','deleteFixture','saf') }
        'delete-media' { @('-e','class','dev.picbranch.source.DeleteFixtureDeviceTest#systemConfirmationDeletesOnlyFreshOwnedImage','-e','deleteFixture','media') }
        'delete-smb' { @('-e','class','dev.picbranch.source.DeleteFixtureDeviceTest#realLoopbackSmbDeletesVerifiedDisposableAndRemovesIndex','-e','deleteFixture','smb') }
        'scan-threads' { @('-e','class','dev.picbranch.source.ScanThreadsDeviceTest','-e','scanParallel','smb') }
        'system-home' { @('-e','class','dev.picbranch.SystemShelfTest','-e','systemFixture','1') }
        'progress-font' { @('-e','class','dev.picbranch.ProgressAndFontTest') }
        'smb3' { @('-e','class','dev.picbranch.source.Smb3DeviceTest','-e','smb3','true') }
        'local' { @('-e','class','dev.picbranch.GalleryPerfTest','-e','album','local','-e','tree','content://com.android.externalstorage.documents/tree/primary%3ADownload%2FPicBranchFixture2601%2Falbum') }
        'smb' { @('-e','class','dev.picbranch.GalleryPerfTest','-e','album','smb') }
        'real-local' { @('-e','class','dev.picbranch.RealAlbumUiTest','-e','album','local') }
        'real-smb' { @('-e','class','dev.picbranch.RealAlbumUiTest','-e','album','smb') }
        'pinch-local' { @('-e','class','dev.picbranch.ui.PinchAlbumTest','-e','pinch','local') }
        'pinch-smb' { @('-e','class','dev.picbranch.ui.PinchAlbumTest','-e','pinch','smb') }
        'offline-local' { @('-e','class','dev.picbranch.ui.OfflineAlbumTest','-e','offline','local') }
        'offline-smb' { @('-e','class','dev.picbranch.ui.OfflineAlbumTest','-e','offline','smb') }
        'recovered-local' { @('-e','class','dev.picbranch.ui.OfflineAlbumTest','-e','recovered','local') }
        'recovered-smb' { @('-e','class','dev.picbranch.ui.OfflineAlbumTest','-e','recovered','smb') }
        'cleanup' { @('-e','class','dev.picbranch.CleanupFixtureTest','-e','cleanupFixture','1') }
    }
    $result = Join-Path $logs "$Tag-$case-$([guid]::NewGuid().ToString('N')).log"
    $params = @('-s',$Serial,'shell','am','instrument','-w','-r','-e','virtualDisplayName','scrcpy','-e','virtualDisplayId',"$DisplayId") + $argsForTest + $instrumentation
    $runner = Start-Process -WindowStyle Hidden -FilePath $Adb -ArgumentList $params -PassThru -RedirectStandardOutput $result -RedirectStandardError "$result.err"
    $timeout = if ($case -eq 'suite' -or $case -eq 'render') {180000} else {60000}
    try {
        $end = [DateTime]::UtcNow.AddMilliseconds($timeout)
        $unfocusedUntil = $null
        while (!$runner.WaitForExit(500)) {
            if ([DateTime]::UtcNow -gt $end) { throw "$case 超时" }
            Assert-VerifiedDisplay
            Assert-TestFocus $focus ([ref] $unfocusedUntil)
        }
        Assert-VerifiedDisplay
        Assert-TestFocus $focus ([ref] $unfocusedUntil)
        while ($null -ne $unfocusedUntil) {
            Start-Sleep -Milliseconds 150
            Assert-VerifiedDisplay
            Assert-TestFocus $focus ([ref] $unfocusedUntil)
        }
    } catch {
        & $Adb -s $Serial shell am force-stop $testPackage
        & $Adb -s $Serial shell am force-stop $TargetPackage
        if (!$runner.WaitForExit(6000)) { $runner.Kill(); $runner.WaitForExit() }
        Write-Output "主屏焦点恢复检查 $(Get-PrimaryFocus)"
        throw
    }
    $lines = Get-Content -Encoding UTF8 $result
    $lines | Where-Object { $_ -match 'album=|rows=|OK \(|FAILURES|failure|AssertionError|INSTRUMENTATION_|Error:|Exception:' } | ForEach-Object { $_.Substring(0,[Math]::Min(220,$_.Length)) }
    $completed = @($lines -match '^INSTRUMENTATION_STATUS_CODE: 0$').Count
    $skipped = @($lines -match '^INSTRUMENTATION_STATUS_CODE: -[34]$').Count
    Write-Output "$case 完成 $completed 跳过 $skipped，详情 $result"
    if ($runner.ExitCode -ne 0 -or !$completed -or $skipped -or -not ($lines -match '^OK \([1-9]\d* tests?\)') -or
        ($lines -match '^FAILURES!!!|^INSTRUMENTATION_FAILED:|^INSTRUMENTATION_RESULT: shortMsg=')) {
        $failed += $case
    }
}
if ($failed.Count) { throw "未通过的设备用例：$($failed -join ', ')" }
