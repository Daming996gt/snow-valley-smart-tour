# Reset demo data only: deletes rows with is_demo = 1, then reseeds demo data.
# Guard rails:
#   - must be explicitly run for the demo environment (-Environment demo -ConfirmReset)
#   - refuses non-local database hosts unless -AllowRemoteHost is also passed
#   - refuses when park_info is not a demo row
#   - never drops a database and never deletes rows with is_demo = 0
# Usage:
#   powershell -ExecutionPolicy Bypass -File .\scripts\reset-demo.ps1 -Environment demo -ConfirmReset -EnvFile .\deploy\env\demo.env

param(
    [Parameter(Mandatory = $true)][ValidateSet('demo')][string]$Environment,
    [switch]$ConfirmReset,
    [string]$DbHost = '',
    [int]$Port = 0,
    [string]$Database = '',
    [string]$User = '',
    [AllowNull()][string]$Password = $null,
    [string]$MysqlClient = '',
    [string]$EnvFile = '',
    [switch]$AllowRemoteHost
)

. (Join-Path $PSScriptRoot 'lib\common.ps1')

$ErrorActionPreference = 'Stop'

if ($EnvFile) { Import-DotEnv -Path $EnvFile }

if (-not $ConfirmReset) {
    Write-Err 'Refused: demo reset requires -ConfirmReset.'
    Write-Info 'Example: .\scripts\reset-demo.ps1 -Environment demo -ConfirmReset -EnvFile .\deploy\env\demo.env'
    exit 3
}
if ($Environment -ne 'demo') {
    Write-Err 'Refused: reset is only allowed for the demo environment.'
    exit 3
}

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

if ($DbHost -notmatch '^(localhost|127\.0\.0\.1)$' -and -not $AllowRemoteHost) {
    Write-Err "Refused: database host '$DbHost' is not localhost. Pass -AllowRemoteHost only for a confirmed remote demo database."
    exit 3
}

Write-Info '== Snow Valley demo reset =='
Write-Info "Target: $DbHost`:$Port/$Database (environment: demo)"

function Count-Rows([string]$Query) {
    $rows = Invoke-MysqlQuery -Client $client -DbHost $DbHost -Port $Port -User $User `
        -Password $Password -Database $Database -Query $Query
    return [int](($rows | Select-Object -First 1))
}

$parkDemoRows = Count-Rows "SELECT COUNT(*) FROM park_info WHERE is_demo = 1;"
$parkTotal = Count-Rows 'SELECT COUNT(*) FROM park_info;'
if ($parkTotal -eq 0) {
    Write-Err "park_info is empty in '$Database'. Run scripts\db-init.ps1 first."
    exit 3
}
if ($parkDemoRows -eq 0) {
    Write-Err "Refused: park_info is not marked as demo (is_demo = 1). '$Database' looks like a real database."
    exit 3
}

$demoTables = @('sys_user', 'park_info', 'park_area', 'attraction', 'crowd_data',
    'queue_record', 'route_record', 'warning_record', 'system_notice', 'user_favorite', 'feedback')

$before = @{}
$totalDemo = 0
foreach ($table in $demoTables) {
    $total = Count-Rows "SELECT COUNT(*) FROM $table;"
    $demo = Count-Rows "SELECT COUNT(*) FROM $table WHERE is_demo = 1;"
    $real = Count-Rows "SELECT COUNT(*) FROM $table WHERE is_demo = 0;"
    $before[$table] = @{ Total = $total; Demo = $demo; Real = $real }
    $totalDemo += $demo
}
$routeItemsReal = Count-Rows 'SELECT COUNT(*) FROM route_item i JOIN route_record r ON i.route_id = r.id WHERE r.is_demo = 0;'
$routeItemsTotal = Count-Rows 'SELECT COUNT(*) FROM route_item;'
$adminsBefore = Count-Rows 'SELECT COUNT(*) FROM sys_admin;'
$logsBefore = Count-Rows 'SELECT COUNT(*) FROM operation_log;'
$before['route_item'] = @{ Total = $routeItemsTotal; Demo = $routeItemsTotal - $routeItemsReal; Real = $routeItemsReal }
$before['sys_admin'] = @{ Total = $adminsBefore; Demo = 0; Real = $adminsBefore }
$before['operation_log'] = @{ Total = $logsBefore; Demo = 0; Real = $logsBefore }

if ($totalDemo -eq 0) {
    Write-Err "Refused: no is_demo = 1 rows found in '$Database'. This is not a seeded demo database."
    exit 3
}

Write-Info ''
Write-Info 'Before reset (rows):'
Write-Info ('  {0,-16} {1,8} {2,8} {3,8}' -f 'table', 'total', 'demo', 'real')
foreach ($table in ($before.Keys | Sort-Object)) {
    $row = $before[$table]
    Write-Info ('  {0,-16} {1,8} {2,8} {3,8}' -f $table, $row.Total, $row.Demo, $row.Real)
}
Write-Info ''
Write-Info 'Scope: delete is_demo = 1 transient rows, upsert seed catalog via data.sql, restore NORMAL / MOCK / 61 / 80 / map-v1.'
Write-Info 'Seed catalog (park_area/attraction/sys_user) is not deleted because real rows may reference it by FK.'
Write-Info "Preserved: all is_demo = 0 rows, sys_admin ($adminsBefore), operation_log ($logsBefore). No DROP DATABASE."

$dbDir = Join-Path $PSScriptRoot '..\snow-valley-server\src\main\resources\db'
$resetFile = Join-Path $dbDir 'reset-demo.sql'
$dataFile = Join-Path $dbDir 'data.sql'
foreach ($file in @($resetFile, $dataFile)) {
    if (-not (Test-Path -LiteralPath $file)) { throw "SQL file not found: $file" }
}

$resetText = [System.IO.File]::ReadAllText($resetFile, [System.Text.Encoding]::UTF8)
$dataText = [System.IO.File]::ReadAllText($dataFile, [System.Text.Encoding]::UTF8)
if ($Database -ne 'snow_valley') {
    $resetText = $resetText.Replace('snow_valley', $Database)
    $dataText = $dataText.Replace('snow_valley', $Database)
}

Write-Info ''
Write-Info 'Applying reset-demo.sql + data.sql in one transaction...'
$combined = "SET NAMES utf8mb4;`r`nSTART TRANSACTION;`r`n" + $resetText + "`r`n" + $dataText + "`r`nCOMMIT;`r`n"
Invoke-MysqlText -Client $client -DbHost $DbHost -Port $Port -User $User `
    -Password $Password -Database $Database -Sql $combined | Out-Null

$after = @{}
foreach ($table in $demoTables) {
    $total = Count-Rows "SELECT COUNT(*) FROM $table;"
    $demo = Count-Rows "SELECT COUNT(*) FROM $table WHERE is_demo = 1;"
    $real = Count-Rows "SELECT COUNT(*) FROM $table WHERE is_demo = 0;"
    $after[$table] = @{ Total = $total; Demo = $demo; Real = $real }
}
$routeItemsRealAfter = Count-Rows 'SELECT COUNT(*) FROM route_item i JOIN route_record r ON i.route_id = r.id WHERE r.is_demo = 0;'
$routeItemsTotalAfter = Count-Rows 'SELECT COUNT(*) FROM route_item;'
$adminsAfter = Count-Rows 'SELECT COUNT(*) FROM sys_admin;'
$logsAfter = Count-Rows 'SELECT COUNT(*) FROM operation_log;'
$after['route_item'] = @{ Total = $routeItemsTotalAfter; Demo = $routeItemsTotalAfter - $routeItemsRealAfter; Real = $routeItemsRealAfter }
$after['sys_admin'] = @{ Total = $adminsAfter; Demo = 0; Real = $adminsAfter }
$after['operation_log'] = @{ Total = $logsAfter; Demo = 0; Real = $logsAfter }

Write-Info ''
Write-Info 'After reset (rows):'
Write-Info ('  {0,-16} {1,8} {2,8} {3,8}' -f 'table', 'total', 'demo', 'real')
foreach ($table in ($after.Keys | Sort-Object)) {
    $row = $after[$table]
    Write-Info ('  {0,-16} {1,8} {2,8} {3,8}' -f $table, $row.Total, $row.Demo, $row.Real)
}

$violations = @()
foreach ($table in $before.Keys) {
    if ($before[$table].Real -ne $after[$table].Real) {
        $violations += "$table real rows changed: $($before[$table].Real) -> $($after[$table].Real)"
    }
}
if ($violations.Count -gt 0) {
    Write-Err 'Real-data preservation check FAILED:'
    $violations | ForEach-Object { Write-Err "  $_" }
    exit 4
}

$scenario = (Invoke-MysqlQuery -Client $client -DbHost $DbHost -Port $Port -User $User `
        -Password $Password -Database $Database `
        -Query 'SELECT current_scenario_id, current_data_source, threshold_yellow, threshold_red, map_config_version FROM park_info WHERE id = 1;') |
    Select-Object -First 1
Write-Info ''
Write-Info "Baseline config after reset: $scenario"
Write-Ok 'Demo reset finished. Real rows were preserved (verified per table).'
exit 0
