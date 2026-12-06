# Windows development launcher. Each run owns a fresh, isolated MySQL data directory.
[CmdletBinding()]
param([Parameter(Mandatory)][string]$MySqlBin, [switch]$IntegrationTest)
$ErrorActionPreference = 'Stop'
$mysql = Join-Path $MySqlBin 'mysql.exe'
$server = Join-Path $MySqlBin 'mysqld.exe'
if ((& $server --version) -notmatch 'Ver 9\.') { throw 'Se requiere MySQL 9.' }
foreach ($port in 3309,5080) {
    if ([Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners().Port -contains $port) {
        throw "El puerto $port está ocupado."
    }
}
$previousEnvironment = @{}
foreach ($key in 'MYSQL_PWD','PLAYSWAP_TEST_MYSQL_CONNECTION','ConnectionStrings__SwapPlay','Jwt__Key',
        'Jwt__Issuer','Jwt__Audience','Jwt__Minutes','ASPNETCORE_ENVIRONMENT','Demo__PasswordA','Demo__PasswordB') {
    $previousEnvironment[$key] = [Environment]::GetEnvironmentVariable($key, 'Process')
}
function Read-DemoPassword($label) {
    $secure = Read-Host "$label (mínimo 12 caracteres)" -AsSecureString
    [PSCredential]::new('demo', $secure).GetNetworkCredential().Password
}
if (!$IntegrationTest -and !$env:Demo__PasswordA) { $env:Demo__PasswordA = Read-DemoPassword 'Clave de Mateo' }
if (!$IntegrationTest -and !$env:Demo__PasswordB) { $env:Demo__PasswordB = Read-DemoPassword 'Clave de Sofía' }
$instance = Join-Path ([IO.Path]::GetTempPath()) ("playswap-demo-" + [guid]::NewGuid().ToString('N'))
$data = Join-Path $instance 'data'
$init = Join-Path $instance 'init.sql'
$rootPassword = [guid]::NewGuid().ToString('N')
$dbPassword = [guid]::NewGuid().ToString('N')
$process = $null
New-Item -ItemType Directory -Path $instance | Out-Null
Push-Location (Split-Path $PSScriptRoot)
try {
    & $server --no-defaults --initialize-insecure "--datadir=$data" --lower-case-table-names=2
    if ($LASTEXITCODE) { throw 'Falló la inicialización de MySQL.' }
    @(
        "ALTER USER 'root'@'localhost' IDENTIFIED BY '$rootPassword';"
        "CREATE USER 'playswap'@'localhost' IDENTIFIED BY '$dbPassword';"
        "GRANT ALL PRIVILEGES ON SwapPlayDB.* TO 'playswap'@'localhost';"
    ) | Set-Content -LiteralPath $init -Encoding Ascii
    $process = Start-Process -FilePath $server -WindowStyle Hidden -PassThru -ArgumentList @(
        '--no-defaults', "--datadir=`"$data`"", '--lower-case-table-names=2', '--port=3309',
        '--bind-address=127.0.0.1', '--mysqlx=OFF', '--default-time-zone=+00:00', "--init-file=`"$init`""
    )
    $env:MYSQL_PWD = $dbPassword
    $clientArgs = @('--no-defaults','--protocol=TCP','-h127.0.0.1','-P3309','-uplayswap','--default-character-set=utf8mb4')
    $ready = $false
    for ($i = 0; $i -lt 30 -and !$process.HasExited; $i++) {
        Start-Sleep -Seconds 1
        $ready = & {
            $ErrorActionPreference = 'Continue'
            & $mysql @clientArgs --execute='SELECT VERSION()' 2>$null | Out-Host
            $LASTEXITCODE -eq 0
        }
        if ($ready) { break }
    }
    if (!$ready) { throw "MySQL no arrancó. Revisar $data." }
    Remove-Item -LiteralPath $init
    $OutputEncoding = [Text.UTF8Encoding]::new($false)
    $files = @('DATABASE.txt')
    if (!$IntegrationTest) { $files += 'backend/seed/catalog.sql' }
    foreach ($file in $files) {
        Get-Content -Raw -Encoding UTF8 -LiteralPath $file | & $mysql @clientArgs
        if ($LASTEXITCODE) { throw "Falló la carga de $file." }
    }
    & $mysql @clientArgs "--execute=SELECT COUNT(*) AS tables_in_snapshot FROM information_schema.tables WHERE table_schema='SwapPlayDB'; SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE FROM information_schema.columns WHERE table_schema='SwapPlayDB' AND LOWER(table_name)='exchange' AND column_name IN ('StartDate','DueDate');"
    if ($LASTEXITCODE) { throw 'Schema inspection failed.' }
    $env:MYSQL_PWD = $null
    $env:ConnectionStrings__SwapPlay = "server=127.0.0.1;port=3309;database=SwapPlayDB;user=playswap;password=$dbPassword"
    if ($IntegrationTest) {
        $env:PLAYSWAP_TEST_MYSQL_CONNECTION = $env:ConnectionStrings__SwapPlay
        dotnet test backend/PlaySwap.slnx --filter 'Category=MySQL9' --verbosity quiet
        if ($LASTEXITCODE) { throw 'MySQL 9 integration test failed.' }
        return
    }
    $env:Jwt__Key = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
    $env:Jwt__Issuer = 'playswap-dev'
    $env:Jwt__Audience = 'playswap-android'
    $env:Jwt__Minutes = '120'
    $env:ASPNETCORE_ENVIRONMENT = 'Development'
    dotnet run --no-launch-profile --project backend/PlaySwap.Api -- --seed-demo
    if ($LASTEXITCODE) { throw 'Falló el seed de las cuentas.' }
    Write-Host "MySQL 9 en 127.0.0.1:3309. Datos de esta sesión en $data"
    dotnet run --no-launch-profile --no-build --project backend/PlaySwap.Api -- --urls http://127.0.0.1:5080
} finally {
    if ($process -and !$process.HasExited) {
        $env:MYSQL_PWD = $rootPassword
        & (Join-Path $MySqlBin 'mysqladmin.exe') '--no-defaults' '--protocol=TCP' '-h127.0.0.1' '-P3309' '-uroot' shutdown
    }
    if (Test-Path -LiteralPath $init) { Remove-Item -LiteralPath $init }
    foreach ($key in $previousEnvironment.Keys) {
        [Environment]::SetEnvironmentVariable($key, $previousEnvironment[$key], 'Process')
    }
    Pop-Location
}
