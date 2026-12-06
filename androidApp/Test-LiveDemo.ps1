# Run against the isolated demo seed on 127.0.0.1:5080 and a dedicated debug emulator.
[CmdletBinding()]
param([int]$RemoteChip, [ValidateSet('propose','accept','checkReceiver','readAcceptance','checkProposer')]
    [string[]]$Step = @('propose','accept','checkReceiver','readAcceptance','checkProposer'))
$ErrorActionPreference = 'Stop'
$adb = Join-Path $env:LOCALAPPDATA 'Android/Sdk/platform-tools/adb.exe'
$runner = 'ucb.playswap.test/androidx.test.runner.AndroidJUnitRunner'
Push-Location (Split-Path $PSScriptRoot)
try {
    & $adb reverse tcp:5080 tcp:5080
    if ($LASTEXITCODE) { throw 'adb reverse failed' }
    foreach ($apk in 'androidApp/build/outputs/apk/debug/androidApp-debug.apk',
            'androidApp/build/outputs/apk/androidTest/debug/androidApp-debug-androidTest.apk') {
        & $adb install -r $apk
        if ($LASTEXITCODE) { throw "adb install failed for $apk" }
    }
    foreach ($phase in $Step) {
        $extra = @()
        if ($phase -in 'propose','readAcceptance','accept') {
            $who = if ($phase -eq 'accept') { 'B' } else { 'A' }
            $pass = [Environment]::GetEnvironmentVariable("Demo__Password$who")
            if (!$pass) {
                $pass = [pscredential]::new('demo', (Read-Host "Demo $who" -AsSecureString)).GetNetworkCredential().Password
            }
            # adb shell runs these arguments on Android. Quote the test-only password for its shell.
            $quoted = "'" + $pass.Replace("'", "'\''") + "'"
            $extra += @('-e','demoPassword',$quoted)
        }
        if ($RemoteChip) { $extra += @('-e','remoteChip',"$RemoteChip") }
        & $adb shell am force-stop ucb.playswap
        $result = & $adb shell am instrument -w -e class ucb.playswap.LiveExchangeUiTest -e demoStep $phase -e captureDemo true @extra $runner
        if ($LASTEXITCODE -or ($result -join " " -notmatch 'OK \(1 test\)')) {
            $result | Write-Output
            throw "Demo failed at $phase"
        }
        Write-Output "$phase OK"
    }
} finally {
    Pop-Location
}
