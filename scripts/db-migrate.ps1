# Apply versioned SQL migrations (V1..V4) to an existing Snow Valley database.
# Safe to re-run: each migration is applied only when its schema object is missing.
# Usage:
#   powershell -ExecutionPolicy Bypass -File .\scripts\db-migrate.ps1 -EnvFile .\deploy\env\demo.env

param(
    [string]$DbHost = '',
    [int]$Port = 0,
    [string]$Database = '',
    [string]$User = '',
    [AllowNull()][string]$Password = $null,
    [string]$MysqlClient = '',
    [string]$EnvFile = ''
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

$migrationDir = Join-Path $PSScriptRoot '..\snow-valley-server\src\main\resources\db\migration'
if (-not (Test-Path -LiteralPath $migrationDir)) { throw "Migration directory not found: $migrationDir" }

function Test-ColumnExists([string]$Table, [string]$Column) {
    $query = "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='$Database' " +
        "AND table_name='$Table' AND column_name='$Column';"
    $rows = Invoke-MysqlQuery -Client $client -DbHost $DbHost -Port $Port -User $User `
        -Password $Password -Query $query
    return (($rows | Select-Object -First 1) -eq '1')
}

$dbExists = Invoke-MysqlQuery -Client $client -DbHost $DbHost -Port $Port -User $User `
    -Password $Password `
    -Query "SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name='$Database';"
if (($dbExists | Select-Object -First 1) -ne '1') {
    throw "Database '$Database' does not exist. Run scripts\db-init.ps1 first."
}

$baseExists = Invoke-MysqlQuery -Client $client -DbHost $DbHost -Port $Port -User $User `
    -Password $Password -Database $Database `
    -Query "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$Database' AND table_name='sys_user';"
if (($baseExists | Select-Object -First 1) -ne '1') {
    throw "Base schema is missing in '$Database'. Run scripts\db-init.ps1 first."
}

Write-Info "== Snow Valley database migration =="
Write-Info "Target: $DbHost`:$Port/$Database"

$applied = 0
$skipped = 0

function Apply-Migration([string]$File, [string]$Description) {
    $path = Join-Path $migrationDir $File
    if (-not (Test-Path -LiteralPath $path)) { throw "Migration file not found: $path" }
    Write-Info "Applying $File ($Description)"
    Invoke-MysqlFile -Client $client -DbHost $DbHost -Port $Port -User $User `
        -Password $Password -Database $Database -File $path | Out-Null
    $script:applied++
}

if (-not (Test-ColumnExists 'system_notice' 'warning_id')) {
    Apply-Migration 'V2__notice_warning_link.sql' 'notice -> warning link'
} else {
    Write-Ok 'V2 skipped: system_notice.warning_id already exists.'
    $script:skipped++
}

if (-not (Test-ColumnExists 'route_record' 'save_token_hash')) {
    Apply-Migration 'V3__route_save_token.sql' 'route save credential fingerprint'
} else {
    Write-Ok 'V3 skipped: route_record.save_token_hash already exists.'
    $script:skipped++
}

if (-not (Test-ColumnExists 'sys_admin' 'token_version')) {
    Apply-Migration 'V4__admin_token_version.sql' 'admin token version'
} else {
    Write-Ok 'V4 skipped: sys_admin.token_version already exists.'
    $script:skipped++
}

Write-Ok "Migration finished: $applied applied, $skipped skipped."
exit 0
