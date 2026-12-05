param(
    [Parameter(Mandatory)][string] $Adb,
    [Parameter(Mandatory)][string] $Serial,
    [ValidateSet('suite','local','smb','real-local','real-smb','smb3','grant','pinch-local','pinch-smb','offline-local','offline-smb','recovered-local','recovered-smb','cleanup','reader','render','delete-saf','delete-media','delete-smb','scan-threads','system-home','progress-font')][string[]] $Cases = @('suite'),
    [ValidatePattern('^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+$')][string] $TargetPackage = 'dev.picbranch',
    [string] $Tag = 'current'
)
$ErrorActionPreference = 'Stop'
$logs = Join-Path $env:TEMP 'PicBranchTools'
New-Item -ItemType Directory -Force -Path $logs | Out-Null
$testPackage = "$TargetPackage.test"
$instrumentation = "$testPackage/androidx.test.runner.AndroidJUnitRunner"
$registered = & $Adb -s $Serial shell pm list instrumentation $TargetPackage
$expected = "instrumentation:$([regex]::Escape($instrumentation)) \(target=$([regex]::Escape($TargetPackage))\)"
if ($LASTEXITCODE -ne 0 -or -not ($registered -match "^$expected$")) {
    throw "设备上找不到 $TargetPackage 对应的测试运行器 $instrumentation"
}
$packagePath = & $Adb -s $Serial shell pm path $TargetPackage
if ($LASTEXITCODE -ne 0 -or -not ($packagePath -match '^package:')) {
    throw "设备上未安装测试目标 $TargetPackage"
}
$failed = @()
foreach ($case in $Cases) {
    $argsForTest = switch ($case) {
        'suite' { @() }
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
    $result = Join-Path $logs "$Tag-$case.log"
    $params = @('-s',$Serial,'shell','am','instrument','-w') + $argsForTest + $instrumentation
    $runner = Start-Process -WindowStyle Hidden -FilePath $Adb -ArgumentList $params -PassThru -RedirectStandardOutput $result -RedirectStandardError "$result.err"
    $timeout = if ($case -eq 'suite' -or $case -eq 'render') {180000} else {60000}
    $finished = $runner.WaitForExit($timeout)
    if (!$finished) {
        & $Adb -s $Serial shell am force-stop $testPackage
        & $Adb -s $Serial shell am force-stop $TargetPackage
        if (!$runner.WaitForExit(6000)) { $runner.Kill(); $runner.WaitForExit() }
        Write-Output "$case TIMEOUT"
    }
    $lines = Get-Content -Encoding UTF8 $result
    $lines | Where-Object { $_ -match 'album=|rows=|OK \(|FAILURES|failure|AssertionError|INSTRUMENTATION_|Error:|Exception:' } | ForEach-Object { $_.Substring(0,[Math]::Min(220,$_.Length)) }
    if (!$finished -or $runner.ExitCode -ne 0 -or -not ($lines -match '^OK \([1-9]\d* tests?\)') -or
        ($lines -match '^FAILURES!!!|^INSTRUMENTATION_FAILED:|^INSTRUMENTATION_RESULT: shortMsg=')) {
        $failed += $case
    }
}
if ($failed.Count) { throw "未通过的设备用例：$($failed -join ', ')" }
