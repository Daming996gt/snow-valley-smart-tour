# Initialize an empty Snow Valley MySQL database: schema + versioned migrations + demo data.
# This script never drops an existing database.
# Usage:
#   powershell -ExecutionPolicy Bypass -File .\scripts\db-init.ps1 -EnvFile .\deploy\env\demo.env
#   powershell -ExecutionPolicy Bypass -File .\scripts\db-init.ps1 -Database snow_valley_deploy_demo

param(
    [string]$DbHost = '',
    [int]$Port = 0,
    [string]$Database = '',
    [string]$User = '',
    [AllowNull()][string]$Password = $null,
    [string]$MysqlClient = '',
    [string]$EnvFile = '',
    [switch]$SkipData
)

. (Join-Path $PSScriptRoot 'lib\common.ps1')

$ErrorActionPreference = 'Stop'

if ($EnvFile) { Import-DotEnv -Path $EnvFile }

$client = $MysqlClient
if (-not $client) { $client = Resolve-MysqlClient }
if (-not $client) { throw 'mysql client not found. Set MYSQL_CLIENT or add MySQL bin to PATH.' }

if (-not $DbHost -or $Port -le 0 -or -not $Database) {
    $fromEnv = Get-EnvValue 'DB_URL'
    if (-not $fromEnv) { throw 'Provide -DbHost/-Port/-Database or set DB_URL.' }
    $parsed = Parse-DbUrl -Url $fromEnv
    if (-not $DbHost) { $DbHost = $parsed.Host }
    if ($Port -le 0) { $Port = $parsed.Port }
    if (-not $Database) { $Database = $parsed.Database }
}
if (-not $User) { $User = Get-EnvValue 'DB_USERNAME' }
if ($null -eq $Password) { $Password = Get-EnvValue 'DB_PASSWORD' }
if (-not $User) { throw 'Database user is required (set DB_USERNAME or -User).' }
if ($Database -notmatch '^[A-Za-z0-9_]+$') { throw "Invalid database name: $Database" }

$dbDir = Join-Path $PSScriptRoot '..\snow-valley-server\src\main\resources\db'
$schemaFile = Join-Path $dbDir 'schema.sql'
$dataFile = Join-Path $dbDir 'data.sql'
if (-not (Test-Path -LiteralPath $schemaFile)) { throw "schema.sql not found: $schemaFile" }
if (-not (Test-Path -LiteralPath $dataFile)) { throw "data.sql not found: $dataFile" }

Write-Info '== Snow Valley database initialization =='
Write-Info "Target: $DbHost`:$Port/$Database"

$createSql = "CREATE DATABASE IF NOT EXISTS ``$Database`` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
Invoke-MysqlText -Client $client -DbHost $DbHost -Port $Port -User $User `
    -Password $Password -Sql $createSql | Out-Null
Write-Ok "Database '$Database' exists (created if missing, never dropped)."

$schemaText = [System.IO.File]::ReadAllText($schemaFile, [System.Text.Encoding]::UTF8)
if ($Database -ne 'snow_valley') {
    $schemaText = $schemaText.Replace('snow_valley', $Database)
}
Invoke-MysqlText -Client $client -DbHost $DbHost -Port $Port -User $User `
    -Password $Password -Database $Database -Sql $schemaText | Out-Null
Write-Ok 'schema.sql applied (14 business tables, latest columns included).'

& (Join-Path $PSScriptRoot 'db-migrate.ps1') -DbHost $DbHost -Port $Port -Database $Database `
    -User $User -Password $Password -MysqlClient $client
if ($LASTEXITCODE -ne 0) { throw "db-migrate.ps1 failed with exit code $LASTEXITCODE" }

if ($SkipData) {
    Write-Warn 'Demo data skipped (-SkipData).'
} else {
    $dataText = [System.IO.File]::ReadAllText($dataFile, [System.Text.Encoding]::UTF8)
    if ($Database -ne 'snow_valley') {
        $dataText = $dataText.Replace('snow_valley', $Database)
    }
    Invoke-MysqlText -Client $client -DbHost $DbHost -Port $Port -User $User `
        -Password $Password -Database $Database -Sql $dataText | Out-Null
    Write-Ok 'data.sql applied (demo rows marked is_demo = 1).'
}

$tables = @(
    'sys_user', 'sys_admin', 'park_info', 'park_area', 'attraction', 'crowd_data',
    'queue_record', 'route_record', 'route_item', 'user_favorite', 'warning_record',
    'system_notice', 'feedback', 'operation_log'
)
$missing = @()
foreach ($table in $tables) {
    $rows = Invoke-MysqlQuery -Client $client -DbHost $DbHost -Port $Port -User $User `
        -Password $Password -Database $Database `
        -Query "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$Database' AND table_name='$table';"
    if (($rows | Select-Object -First 1) -ne '1') { $missing += $table }
}
if ($missing.Count -gt 0) {
    throw "Expected tables are missing: $($missing -join ', ')"
}
Write-Ok "Verified $($tables.Count) business tables."

if (-not $SkipData) {
    foreach ($item in @(
            @{ Table = 'park_area'; Label = 'areas' },
            @{ Table = 'attraction'; Label = 'attractions' },
            @{ Table = 'crowd_data'; Label = 'crowd records' },
            @{ Table = 'queue_record'; Label = 'queue records' },
            @{ Table = 'park_info'; Label = 'park config rows' })) {
        $count = (Invoke-MysqlQuery -Client $client -DbHost $DbHost -Port $Port -User $User `
                -Password $Password -Database $Database -Query "SELECT COUNT(*) FROM $($item.Table);") |
            Select-Object -First 1
        Write-Info "  $($item.Label): $count"
    }
}

Write-Info ''
Write-Info "Next: run scripts\start-backend.ps1 -Profile demo with DB_URL pointing to '$Database'."
exit 0
