param([string[]] $Tasks = @('assembleDebug','testDebugUnitTest'), [switch] $UseSystemProxy)
$ErrorActionPreference = 'Stop'
$toolsDir = Join-Path $env:TEMP 'PicBranchTools'
if (-not $env:JAVA_HOME) {
    $java = Get-ChildItem "$toolsDir\jdk-*\bin\java.exe" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($java) { $env:JAVA_HOME = $java.Directory.Parent.FullName }
}
if (-not $env:ANDROID_HOME -and (Test-Path "$toolsDir\sdk")) { $env:ANDROID_HOME = "$toolsDir\sdk" }
if (-not $env:ANDROID_HOME) { $env:ANDROID_HOME = $env:ANDROID_SDK_ROOT }
$env:ANDROID_USER_HOME = Join-Path $toolsDir 'android-user'
$env:GRADLE_USER_HOME = Join-Path $toolsDir 'gradle-user'
if (-not $env:PICBRANCH_BUILD_DIR) { $env:PICBRANCH_BUILD_DIR = Join-Path $toolsDir 'build' }
if ($UseSystemProxy) {
    $px = (Get-ItemProperty 'HKCU:\Software\Microsoft\Windows\CurrentVersion\Internet Settings').ProxyServer
    if ($px -match '^([^:;=]+):(\d+)$') {
        $env:JAVA_TOOL_OPTIONS = "$env:JAVA_TOOL_OPTIONS -Dhttps.proxyHost=$($Matches[1]) -Dhttps.proxyPort=$($Matches[2]) -Dhttp.proxyHost=$($Matches[1]) -Dhttp.proxyPort=$($Matches[2])"
    }
}
$gradle = Join-Path $toolsDir 'gradle-8.11.1\bin\gradle.bat'
if (!(Test-Path $gradle)) { $gradle = Join-Path $PSScriptRoot 'gradlew.bat' }
$projectCache = if ($env:PICBRANCH_PROJECT_CACHE) { $env:PICBRANCH_PROJECT_CACHE } else { "$toolsDir\project-cache" }
& $gradle -p $PSScriptRoot --project-cache-dir $projectCache --console=plain @Tasks
if ($LASTEXITCODE) { exit $LASTEXITCODE }
if ($Tasks -contains 'assembleDebug' -or $Tasks -contains ':app:assembleDebug') {
    $output = Join-Path $PSScriptRoot 'dist'
    New-Item -ItemType Directory -Force $output | Out-Null
    $apkDir = Join-Path $env:PICBRANCH_BUILD_DIR 'app\outputs\apk\debug'
    $metadata = Get-Content -Raw -LiteralPath "$apkDir\output-metadata.json" | ConvertFrom-Json
    $apk = $metadata.elements[0]
    Copy-Item -LiteralPath "$apkDir\$($apk.outputFile)" -Destination "$output\PicBranch-$($apk.versionName)-debug.apk"
}
