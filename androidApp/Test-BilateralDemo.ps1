# Run against the fresh Mateo/Sofia demo seed with two dedicated Android devices.
[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$MateoDevice,
    [Parameter(Mandatory)][string]$SofiaDevice,
    [string[]]$Step = @('install','loginMateo','loginSofia','swipeTabs','newProposal','firstThread','reject','checkRejected',
        'newProposal','sameThread','staleAndAccept','sendFromSofia','previewMateo','readBell','confirmFirst',
        'waiting','confirmSecond','completedMateo','completedSofia','visualAndBack','visualSofia')
)
$ErrorActionPreference = 'Stop'
if ($MateoDevice -eq $SofiaDevice) { throw 'Se requieren dos dispositivos distintos.' }
$adb = Join-Path $env:LOCALAPPDATA 'Android/Sdk/platform-tools/adb.exe'
$runner = {
    param($adb, $serial, $phase, $extra)
    & $adb -s $serial shell am force-stop ucb.playswap
    if ($LASTEXITCODE) { throw "No se pudo reiniciar la app en $serial" }
    $result = & $adb -s $serial shell am instrument -w -e class ucb.playswap.LiveExchangeUiTest -e demoStep $phase @extra ucb.playswap.test/androidx.test.runner.AndroidJUnitRunner
    if ($LASTEXITCODE -or ($result -join ' ') -notmatch 'OK \(1 test\)') {
        # Avoid printing instrumentation arguments or contents of the login form.
        $result | Select-String 'AssertionError|ComposeTimeoutException|TimeoutCancellationException|at ucb.playswap.LiveExchangeUiTest\.' | Select-Object -First 7 | Write-Output
        throw "Falló $phase en $serial"
    }
    Write-Output "$phase OK ($serial)"
}
foreach ($phase in $Step) {
    if ($phase -eq 'install') {
        foreach ($serial in $MateoDevice,$SofiaDevice) {
            & $adb -s $serial reverse tcp:5080 tcp:5080
            if ($LASTEXITCODE) { throw "Falló el puente USB en $serial" }
            foreach ($apk in 'debug/androidApp-debug.apk','androidTest/debug/androidApp-debug-androidTest.apk') {
                & $adb -s $serial install -r -g "$PSScriptRoot/build/outputs/apk/$apk"
                if ($LASTEXITCODE) { throw "Falló la instalación en $serial" }
            }
        }
        continue
    }
    if ($phase -eq 'staleAndAccept') {
        $job = Start-Job -ScriptBlock $runner -ArgumentList $adb,$MateoDevice,'staleForm',@()
        try {
            $ready = $false
            for ($attempt = 0; $attempt -lt 60 -and $job.State -eq 'Running'; $attempt++) {
                & $adb -s $MateoDevice shell run-as ucb.playswap test -f files/stale-form-ready
                if (!$LASTEXITCODE) { $ready = $true; break }
                Start-Sleep -Seconds 1
            }
            if (!$ready) { throw 'Mateo no llegó al formulario de la copia disponible.' }
            & $runner $adb $SofiaDevice 'acceptPending' @()
            Receive-Job $job -Wait
        } finally { Stop-Job $job; Remove-Job $job }
        continue
    }
    $serial = if ($phase -in 'loginSofia','reject','sendFromSofia','confirmSecond','completedSofia','visualSofia') { $SofiaDevice } else { $MateoDevice }
    $extra = @()
    if ($phase -in 'visualAndBack','visualSofia') { $extra = @('-e','captureDemo','true') }
    $testStep = $phase
    if ($phase -in 'loginSofia','loginMateo') {
        $account = if ($phase -eq 'loginSofia') { 'B' } else { 'A' }
        $password = [Environment]::GetEnvironmentVariable("Demo__Password$account")
        if (!$password) { $password = [pscredential]::new('demo',(Read-Host "Clave demo $account" -AsSecureString)).GetNetworkCredential().Password }
        $extra = @('-e','demoPassword',("'" + $password.Replace("'","'\''") + "'"))
    }
    if ($phase -in 'completedMateo','completedSofia') {
        $testStep = 'checkCompleted'
        $title = if ($phase -eq 'completedMateo') { "'Elden Ring'" } else { "'God of War Ragnarok'" }
        $extra = @('-e','availableTitle',$title)
    }
    & $runner $adb $serial $testStep $extra
}
