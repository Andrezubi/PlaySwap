# Local development only. Passwords stay in process environment and are never printed.
[CmdletBinding()]
param(
    [ValidatePattern('^[a-z0-9][a-z0-9_-]*$')]
    [string]$ProjectName = ('playswap-demo-' + (Get-Date -Format 'yyyyMMddHHmmss')),
    [switch]$SeedOnly
)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
$composeFile = Join-Path $PSScriptRoot 'compose.yaml'
$composeArgs = @('compose', '-p', $ProjectName, '-f', $composeFile)
$previousEnvironment = @{}
$keys = @('PLAYSWAP_DB_PASSWORD','PLAYSWAP_ROOT_PASSWORD','Demo__PasswordA','Demo__PasswordB',
    'ConnectionStrings__SwapPlay','Jwt__Key','Jwt__Issuer','Jwt__Audience','Jwt__Minutes','ASPNETCORE_ENVIRONMENT')
foreach ($key in $keys) { $previousEnvironment[$key] = [Environment]::GetEnvironmentVariable($key, 'Process') }
$previousEncoding = $OutputEncoding
function Read-DemoSecret([string]$key, [string]$label) {
    $value = [Environment]::GetEnvironmentVariable($key, 'Process')
    if ([string]::IsNullOrEmpty($value)) {
        $value = [pscredential]::new('demo', (Read-Host $label -AsSecureString)).GetNetworkCredential().Password
    }
    [Environment]::SetEnvironmentVariable($key, $value, 'Process')
    return $value
}
Push-Location $projectRoot
try {
    $engine = & docker info --format '{{.OSType}}' 2>$null
    if ($LASTEXITCODE -or $engine -ne 'linux') {
        throw 'Inicia Docker Desktop con contenedores Linux y espera a que el motor esté disponible.'
    }
    Get-Command dotnet -ErrorAction Stop | Out-Null
    $dbPassword = Read-DemoSecret 'PLAYSWAP_DB_PASSWORD' 'Clave MySQL de playswap (12+ letras/números)'
    $rootPassword = Read-DemoSecret 'PLAYSWAP_ROOT_PASSWORD' 'Clave root MySQL (12+ letras/números)'
    if ($dbPassword -notmatch '^[A-Za-z0-9]{12,}$' -or $rootPassword -notmatch '^[A-Za-z0-9]{12,}$') {
        throw 'Las claves MySQL de esta demo deben tener al menos 12 caracteres alfanuméricos.'
    }
    $passwordA = Read-DemoSecret 'Demo__PasswordA' 'Contraseña para demo.mateo@example.test (12+ caracteres)'
    $passwordB = Read-DemoSecret 'Demo__PasswordB' 'Contraseña para demo.sofia@example.test (12+ caracteres, distinta)'
    if ($passwordA.Length -lt 12 -or $passwordB.Length -lt 12 -or $passwordA -eq $passwordB) {
        throw 'Las contraseñas de Mateo y Sofía deben ser distintas y tener al menos 12 caracteres.'
    }
    & docker @composeArgs config --quiet
    if ($LASTEXITCODE) { throw 'La configuración Docker Compose no es válida.' }
    & docker @composeArgs up -d --wait
    if ($LASTEXITCODE) { throw 'MySQL no pudo iniciar; revisa Docker Desktop y si el puerto 3309 está ocupado.' }

    # The image runs init SQL only on a new volume. Reapply the idempotent catalog for existing volumes too.
    $OutputEncoding = [Text.UTF8Encoding]::new($false)
    $mysqlCommand = 'MYSQL_PWD="$MYSQL_PASSWORD" exec mysql --user="$MYSQL_USER" --default-character-set=utf8mb4 SwapPlayDB'
    Get-Content -LiteralPath (Join-Path $PSScriptRoot 'seed/catalog.sql') -Raw -Encoding UTF8 |
        & docker @composeArgs exec -T mysql sh -c $mysqlCommand
    if ($LASTEXITCODE) { throw 'No se pudo cargar el catálogo; al reabrir un volumen usa sus claves MySQL originales.' }

    $env:ConnectionStrings__SwapPlay = "server=127.0.0.1;port=3309;database=SwapPlayDB;user=playswap;password=$dbPassword"
    $env:Jwt__Key = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
    $env:Jwt__Issuer = 'playswap-dev'
    $env:Jwt__Audience = 'playswap-android'
    $env:Jwt__Minutes = '120'
    $env:ASPNETCORE_ENVIRONMENT = 'Development'
    & dotnet run --no-launch-profile --project backend/PlaySwap.Api -- --seed-demo
    if ($LASTEXITCODE) { throw 'No se pudieron preparar las cuentas demo.' }

    @'
SELECT COUNT(*) AS consoles FROM Console;
SELECT COUNT(*) AS games FROM Game;
SELECT Id, Name, Picture FROM Game WHERE Id IN (1,2) ORDER BY Id;
SELECT Email FROM SwapPlayDB.User WHERE Email IN ('demo.mateo@example.test','demo.sofia@example.test') ORDER BY Email;
'@ | & docker @composeArgs exec -T mysql sh -c $mysqlCommand
    if ($LASTEXITCODE) { throw 'La comprobación del seed no pudo consultar MySQL.' }
    Write-Host "Proyecto Docker: $ProjectName. MySQL local: 127.0.0.1:3309/SwapPlayDB."
    Write-Host 'Cuentas: demo.mateo@example.test y demo.sofia@example.test. Usa las contraseñas elegidas en esta consola.'
    Write-Host 'Si esas cuentas ya existían en el volumen, conservan su contraseña anterior.'
    Write-Host "Para detener solo esta base: docker compose -p $ProjectName -f backend/compose.yaml stop"
    if ($SeedOnly) { return }
    Write-Host 'API local: http://127.0.0.1:5080 . Mantén esta consola abierta. Ctrl+C detiene la API; el volumen conserva sus datos.'
    & dotnet run --no-launch-profile --no-build --project backend/PlaySwap.Api -- --urls http://127.0.0.1:5080
    if ($LASTEXITCODE) { throw 'La API no pudo iniciar; revisa si el puerto 5080 está ocupado.' }
} finally {
    foreach ($key in $previousEnvironment.Keys) {
        [Environment]::SetEnvironmentVariable($key, $previousEnvironment[$key], 'Process')
    }
    $OutputEncoding = $previousEncoding
    Pop-Location
}
