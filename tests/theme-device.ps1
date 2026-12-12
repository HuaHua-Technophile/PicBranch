param(
    [Parameter(Mandatory)][string] $Adb,
    [Parameter(Mandatory)][string] $Serial,
    [Parameter(Mandatory)][ValidateRange(1,2147483647)][int] $DisplayId
)
# Verify the current theme on the isolated display. A system-wide night switch affects the owner's screen.
& "$PSScriptRoot/run-device.ps1" -Adb $Adb -Serial $Serial -DisplayId $DisplayId -Cases theme -Tag theme
