param(
    [Parameter(Mandatory)][string] $Adb,
    [Parameter(Mandatory)][string] $Serial,
    [Parameter(Mandatory)][ValidateRange(1,2147483647)][int] $DisplayId,
    [ValidateSet('suite','index-audit','source-audit','media-audit','home-cost','selection','access','settings','feedback','theme','benchmark','decode','local','smb','real-local','real-smb','smb3','grant','pinch-local','pinch-smb','offline-local','offline-smb','recovered-local','recovered-smb','cleanup','reader','render','delete-saf','delete-media','delete-smb','scan-threads','system-home','progress-font')][string[]] $Cases = @('suite'),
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
function Assert-TestFocus([ref] $UnfocusedUntil) {
    $windows = (& $Adb -s $Serial shell dumpsys window displays) -join "`n"
    if ($LASTEXITCODE -ne 0) { throw '无法读取显示器窗口' }
    $primary = $null
    $virtual = $null
    foreach ($block in ($windows -split 'Display: mDisplayId=')) {
        if ($block -notmatch '^(\d+)\b') { continue }
        $id = [int]$Matches[1]
        if ($id -ne 0 -and $id -ne $DisplayId) { continue }
        if ($block -notmatch '(?m)^\s*mCurrentFocus=([^\r\n]+)') { throw '无法确认焦点窗口' }
        $focus = $Matches[1].Trim()
        if ($id -eq 0) {
            if ($block -match '(?m)^\s*(?:mCurrentFocus|mFocusedApp|mInputMethodTarget|mImeInputTarget|mImeLayeringTarget|mImeControlTarget)=.*dev\.picbranch\.audit' -or
                $focus -match 'ConfirmStartActivity|permissioncontroller|GrantPermissionsActivity|PermissionDialog') {
                throw '主屏出现测试窗口或无法确认归属的系统授权窗口'
            }
            $primary = $focus
        } else { $virtual = $focus }
    }
    if (!$primary -or !$virtual) { throw '无法核对主屏及虚拟屏归属' }
    if ($virtual -ne 'null' -and $virtual -notmatch 'dev\.picbranch\.audit(?:\.test)?/') {
        # Dialog titles may replace the component name. Verify the actual owner instead.
        $details = (& $Adb -s $Serial shell dumpsys window windows) -join "`n"
        $owned = @($details -split 'Window #\d+ ' | Where-Object {
            $_.StartsWith($virtual + ':') -and $_ -match "mDisplayId=$DisplayId\b" -and
            $_ -match '\bpackage=dev\.picbranch\.audit(?:\.test)?\b(?=\s|$)'
        })
        if ($LASTEXITCODE -ne 0 -or $owned.Count -ne 1) { throw '无法确认虚拟屏焦点归属' }
    }
    if ($null -ne $UnfocusedUntil.Value -and [DateTime]::UtcNow -ge $UnfocusedUntil.Value) {
        throw '主屏焦点未在 4 秒内恢复，已停止本轮测试'
    }
    if ($primary -eq 'null') {
        if ($null -eq $UnfocusedUntil.Value) { $UnfocusedUntil.Value = [DateTime]::UtcNow.AddSeconds(4) }
    } elseif ($primary -match '^Window\{.+\}$') {
        # An unrelated foreground app or a different page in it is a normal user action.
        $UnfocusedUntil.Value = $null
    } else { throw '无法识别主屏窗口' }
}

$failed = @()
foreach ($case in $Cases) {
    Assert-VerifiedDisplay
    $unfocusedUntil = $null
    Assert-TestFocus ([ref] $unfocusedUntil)
    while ($null -ne $unfocusedUntil) {
        Start-Sleep -Milliseconds 150
        Assert-VerifiedDisplay
        Assert-TestFocus ([ref] $unfocusedUntil)
    }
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
        'index-audit' { @('-e','class','dev.picbranch.index.AuditIndexDeviceTest,dev.picbranch.index.FolderNavigationTest,dev.picbranch.ViewingHistoryTest') }
        'source-audit' { @('-e','class','dev.picbranch.source.SourceRetentionDeviceTest,dev.picbranch.source.SourceDeviceTest,dev.picbranch.source.MediaProjectionDeviceTest') }
        # Use an isolated package with selected-photo permission. Fixtures insert their own items.
        'media-audit' { @('-e','class','dev.picbranch.source.MediaAuditDeviceTest,dev.picbranch.ui.PhotoExifRecoveryTest') }
        'home-cost' { @('-e','class','dev.picbranch.HomeCostDeviceTest','-e','settled','true') }
        'feedback' { @('-e','class','dev.picbranch.SettingsDeviceTest#feedbackRequiresOnlyNonBlankTextAndSupportsCancel') }
        'settings' { @('-e','class','dev.picbranch.SettingsControlsRegressionTest,dev.picbranch.ui.PlaybackSeekBarTest') }
        'theme' { @('-e','class','dev.picbranch.ThemeDeviceTest') }
        'access' { @('-e','class','dev.picbranch.HomeSearchDeviceTest#revokedTreeHidesWarmCoverAndHistoryUntilTheGrantReturns') }
        'selection' {
            # The screenshot fixture requires an explicit transferLocale and is run separately.
            @('-e','class','dev.picbranch.BrowseSelectionDeviceTest',
              '-e','notClass','dev.picbranch.BrowseSelectionDeviceTest#transferPickerDemo')
        }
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
        while (!$runner.WaitForExit(350)) {
            if ([DateTime]::UtcNow -gt $end) { throw "$case 超时" }
            Assert-VerifiedDisplay
            Assert-TestFocus ([ref] $unfocusedUntil)
        }
        do {
            Assert-VerifiedDisplay
            Assert-TestFocus ([ref] $unfocusedUntil)
            if ($null -ne $unfocusedUntil) { Start-Sleep -Milliseconds 150 }
        } while ($null -ne $unfocusedUntil)
    } catch {
        & $Adb -s $Serial shell am force-stop $testPackage
        & $Adb -s $Serial shell am force-stop $TargetPackage
        if (!$runner.WaitForExit(6000)) { $runner.Kill(); $runner.WaitForExit() }
        $state = (& $Adb -s $Serial shell dumpsys window displays) -join "`n"
        if ($state -match '(?s)Display: mDisplayId=0\b(?:(?!Display: mDisplayId=).)*?mCurrentFocus=([^\r\n]+)') {
            Write-Output "主屏焦点恢复检查 $($Matches[1].Trim())"
        }
        throw
    }
    $lines = Get-Content -Encoding UTF8 $result
    $lines | Where-Object { $_ -match 'album=|rows=|OK \(|FAILURES|failure|AssertionError|INSTRUMENTATION_|Error:|Exception:' } | ForEach-Object { $_.Substring(0,[Math]::Min(220,$_.Length)) }
    $declared = @($lines | ForEach-Object {
        if ($_ -match '^INSTRUMENTATION_STATUS: numtests=(\d+)$') { [int]$Matches[1] }
    } | Sort-Object -Unique)
    $reported = @($lines | ForEach-Object {
        if ($_ -match '^OK \(([1-9]\d*) tests?\)$') { [int]$Matches[1] }
    })
    # A filtered runner can return an internally consistent count while omitting a requested method.
    $passed = [Collections.Generic.HashSet[string]]::new([StringComparer]::Ordinal)
    $className = $method = $null
    foreach ($line in $lines) {
        if ($line -match '^INSTRUMENTATION_STATUS: class=(.+)$') { $className = $Matches[1] }
        if ($line -match '^INSTRUMENTATION_STATUS: test=(.+)$') { $method = $Matches[1] }
        if ($line -match '^INSTRUMENTATION_STATUS_CODE: (-?\d+)$') {
            if ($Matches[1] -eq '0' -and $className -and $method) {
                [void]$passed.Add($className)
                [void]$passed.Add("$className#$method")
            }
            $className = $method = $null
        }
    }
    $classIndex = [array]::IndexOf($argsForTest, 'class')
    if ($classIndex -lt 0) { throw '缺少测试类参数' }
    $missing = @($argsForTest[$classIndex+1].Split(',') | Where-Object { !$passed.Contains($_) })
    if ($missing.Count) { Write-Output "未确认通过 $($missing -join ', ')" }
    $completed = @($lines -match '^INSTRUMENTATION_STATUS_CODE: 0$').Count
    $skipped = @($lines -match '^INSTRUMENTATION_STATUS_CODE: -[34]$').Count
    Write-Output "$case 完成 $completed 跳过 $skipped，详情 $result"
    if ($runner.ExitCode -ne 0 -or $missing.Count -or !$completed -or $skipped -or $declared.Count -ne 1 -or
        $reported.Count -ne 1 -or $completed -ne $declared[0] -or $completed -ne $reported[0] -or
        ($lines -match '^FAILURES!!!|^INSTRUMENTATION_FAILED:|^INSTRUMENTATION_RESULT: shortMsg=')) {
        $failed += $case
    }
}
if ($failed.Count) { throw "未通过的设备用例：$($failed -join ', ')" }
