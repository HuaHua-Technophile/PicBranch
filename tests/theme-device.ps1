param([Parameter(Mandatory)][string]$Adb, [Parameter(Mandatory)][string]$Serial)
$ErrorActionPreference = 'Stop'
$logdir = Join-Path $env:TEMP 'PicBranchTools'
New-Item -ItemType Directory -Force $logdir | Out-Null
$original = (& $Adb -s $Serial shell cmd uimode night) -join ' '
if ($original -notmatch 'Night mode:\s*(yes|no|auto)\s*$') {
    throw "无法可靠还原当前模式 $original"
}
$restore = $Matches[1]
function Set-Night([string]$mode) {
    & $Adb -s $Serial shell cmd uimode night $mode | Out-Null
    if ($LASTEXITCODE) { throw '切换系统主题失败' }
}
function Invoke-ThemeCase([string]$name,[string[]]$options,[string]$switchTo) {
    $out = Join-Path $logdir "theme-final-$name.log"
    $params = @('-s',$Serial,'shell','am','instrument','-w') + $options + 'dev.picbranch.test/androidx.test.runner.AndroidJUnitRunner'
    $process = Start-Process -WindowStyle Hidden -FilePath $Adb -ArgumentList $params -PassThru -RedirectStandardOutput $out -RedirectStandardError "$out.err"
    try {
        if ($switchTo) {
            $deadline = (Get-Date).AddSeconds(28)
            while (!$process.HasExited -and (Get-Date) -lt $deadline -and !(Select-String -LiteralPath $out -Pattern 'THEME_SWITCH_READY' -Quiet)) {
                Start-Sleep -Milliseconds 150
            }
            if (!(Select-String -LiteralPath $out -Pattern 'THEME_SWITCH_READY' -Quiet)) { throw "$name 未到达切换检查点" }
            Set-Night $switchTo
        }
        if (!$process.WaitForExit(55000)) { throw "$name 超时" }
        $result = Get-Content -LiteralPath $out -Raw
        if ($result -notmatch 'OK \(\d+ tests?\)') { throw "$name 未通过。详见 $out" }
        Write-Output "$name $($Matches[0])"
    } finally {
        if (!$process.HasExited) { & $Adb -s $Serial shell am force-stop dev.picbranch }
    }
}
$test = 'dev.picbranch.ThemeDeviceTest'
try {
    Set-Night 'no'
    Invoke-ThemeCase 'light' @('-e','class',$test,'-e','theme','light','-e','rotateTheme','1') ''
    Set-Night 'yes'
    Invoke-ThemeCase 'black' @('-e','class',$test,'-e','theme','black','-e','rotateTheme','1') ''
    Invoke-ThemeCase 'viewer' @('-e','class',"$test#gridAndViewerFollowSystemAcrossRecreation",'-e','theme','black','-e','watchTheme','viewer') 'no'
    Invoke-ThemeCase 'dialog' @('-e','class',"$test#smbDialogRestoresFieldsAndUsesSystemPalette",'-e','theme','light','-e','watchTheme','dialog') 'yes'
} finally {
    Set-Night $restore
    $after = (& $Adb -s $Serial shell cmd uimode night) -join ' '
    if ($after -ne $original) { throw "系统主题未还原：$after" }
    Write-Output "已还原 $after"
}
