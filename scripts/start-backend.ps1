# Build (optional) and start the Snow Valley backend, recording only this process ID.
# Usage:
#   powershell -ExecutionPolicy Bypass -File .\scripts\start-backend.ps1 -Profile demo -EnvFile .\deploy\env\demo.env
#   powershell -ExecutionPolicy Bypass -File .\scripts\start-backend.ps1 -Profile demo -Build

param(
    [ValidateSet('dev', 'demo', 'prod')][string]$Profile = 'demo',
    [int]$Port = 8080,
    [switch]$Build,
    [switch]$SkipDbCheck,
    [string]$EnvFile = '',
    [int]$WaitSeconds = 120
)

. (Join-Path $PSScriptRoot 'lib\common.ps1')

$ErrorActionPreference = 'Stop'
Initialize-RunDirs

if ($EnvFile) { Import-DotEnv -Path $EnvFile }

$root = Get-ProjectRoot
$serverDir = Join-Path $root 'snow-valley-server'
$logDir = Join-Path $root '.run\logs'
$stdout = Join-Path $logDir 'backend.out.log'
$stderr = Join-Path $logDir 'backend.err.log'
$stdin = Join-Path $logDir 'empty.stdin'
if (-not (Test-Path -LiteralPath $stdin)) { [System.IO.File]::WriteAllText($stdin, '') }

$existing = Read-State -Name 'backend'
if ($existing) {
    $alive = Get-Process -Id $existing.pid -ErrorAction SilentlyContinue
    if ($alive -and (Test-ProcessMatches -ProcessId $existing.pid -Patterns @('java', 'snow-valley-server'))) {
        Write-Ok "Backend is already running (PID $($existing.pid), port $($existing.port), profile $($existing.profile))."
        Write-Info "Health: http://127.0.0.1:$($existing.port)/api/v1/health"
        exit 0
    }
    Write-Warn "Removing stale backend state (PID $($existing.pid) is not this project's backend)."
    Remove-State -Name 'backend'
}

$java = Resolve-Java
if (-not $java) { Write-Err 'java not found. Set JAVA_EXE or JAVA_HOME.'; exit 2 }
[void](Ensure-JavaHome)
$mvn = Resolve-Maven

# Configuration validation before any process is started.
$problems = @()
$dbUrl = Get-EnvValue 'DB_URL'
$dbUser = Get-EnvValue 'DB_USERNAME'
$dbPassword = Get-EnvValue 'DB_PASSWORD'
$jwt = Get-EnvValue 'JWT_SECRET'
$cors = Get-EnvValue 'CORS_ALLOWED_ORIGINS'
if (-not $dbUrl) { $problems += 'DB_URL is not set' }
if (-not $dbUser) { $problems += 'DB_USERNAME is not set' }
if (-not $jwt -or $jwt.Length -lt 32) { $problems += 'JWT_SECRET is missing or shorter than 32 characters' }
if (-not $cors) { $problems += 'CORS_ALLOWED_ORIGINS is not set' }
if ($cors.Trim() -eq '*') { $problems += 'CORS_ALLOWED_ORIGINS must not be *' }
if ($Profile -eq 'prod' -and -not $dbPassword) { $problems += 'DB_PASSWORD is required for prod profile' }
if ($problems.Count -gt 0) {
    foreach ($problem in $problems) { Write-Err $problem }
    Write-Info 'Set the missing variables in the current shell or pass -EnvFile. See deploy\env\demo.env.example.'
    exit 2
}
if (-not $dbPassword) { Write-Warn 'DB_PASSWORD is empty (only valid for a local account without password).' }

try { $db = Parse-DbUrl -Url $dbUrl } catch { Write-Err $_.Exception.Message; exit 2 }
if ($Profile -eq 'demo' -and $db.Host -notmatch '^(localhost|127\.0\.0\.1)$') {
    Write-Warn "Demo profile points to a non-local database host: $($db.Host). Confirm it is a demo database."
}

$portOwner = Get-ListeningPid -Port $Port
if ($portOwner -gt 0) {
    Write-Err "Port $Port is already in use by PID ${portOwner}: $(Get-ProcessCommandLine -ProcessId $portOwner)"
    Write-Info 'Stop the recorded process with scripts\stop.ps1, or choose another -Port.'
    exit 3
}

$mysql = Resolve-MysqlClient
if (-not $SkipDbCheck -and $mysql) {
    try {
        Invoke-MysqlQuery -Client $mysql -DbHost $db.Host -Port $db.Port -User $dbUser `
            -Password $dbPassword -Query 'SELECT 1;' | Out-Null
        Write-Ok "Database reachable: $($db.Host):$($db.Port)/$($db.Database)"
    } catch {
        Write-Err "Database check failed: $($_.Exception.Message)"
        Write-Info 'Check DB_URL, DB_USERNAME, DB_PASSWORD and that MySQL is running. Use -SkipDbCheck to bypass.'
        exit 2
    }
} elseif (-not $mysql) {
    Write-Warn 'mysql client not found; database connectivity check skipped.'
}

$jar = Get-ChildItem -LiteralPath (Join-Path $serverDir 'target') -Filter 'snow-valley-server-*.jar' `
    -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -notmatch '\.original$' } |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1

if ($Build -or -not $jar) {
    if (-not $mvn) { Write-Err 'mvn not found. Set MVN_CMD or MAVEN_HOME.'; exit 2 }
    Write-Info 'Building backend (mvn -DskipTests package)...'
    $buildLog = Join-Path $logDir 'backend-build.log'
    Push-Location $serverDir
    try {
        $build = Invoke-Native -FilePath $mvn -Arguments @('-DskipTests', 'package')
        [System.IO.File]::WriteAllText($buildLog, $build.Output, (New-Object System.Text.UTF8Encoding($false)))
        if ($build.ExitCode -ne 0) {
            Write-Err "Backend build failed. See $buildLog"
            exit 4
        }
    } finally {
        Pop-Location
    }
    $jar = Get-ChildItem -LiteralPath (Join-Path $serverDir 'target') -Filter 'snow-valley-server-*.jar' |
        Where-Object { $_.Name -notmatch '\.original$' } |
        Sort-Object LastWriteTime -Descending |
        Select-Object -First 1
    if (-not $jar) { Write-Err 'Backend jar not found after build.'; exit 4 }
    Write-Ok "Built $($jar.Name)"
}

$env:SPRING_PROFILES_ACTIVE = $Profile

Write-Info "Starting backend: $($jar.Name) (profile $Profile, port $Port)"

# Launch through a short-lived cmd + start so the long-running Java process does not
# keep the caller's stdout pipe open. The listener PID is verified by its command line.
$launcher = Join-Path $logDir 'launch-backend.cmd'
$portArgument = ''
if ($Port -ne 8080) { $portArgument = " --server.port=$Port" }
$launcherText = '@echo off' + "`r`n" +
    'set "DB_URL=' + $dbUrl + '"' + "`r`n" +
    'set "DB_USERNAME=' + $dbUser + '"' + "`r`n" +
    'set "DB_PASSWORD=' + $dbPassword + '"' + "`r`n" +
    'set "JWT_SECRET=' + $jwt + '"' + "`r`n" +
    'set "CORS_ALLOWED_ORIGINS=' + $cors + '"' + "`r`n" +
    'set "SPRING_PROFILES_ACTIVE=' + $Profile + '"' + "`r`n" +
    '"' + $java + '" -jar "' + $jar.FullName + '"' + $portArgument +
    ' > "' + $stdout + '" 2> "' + $stderr + '" < "' + $stdin + '"' + "`r`n"
[System.IO.File]::WriteAllText($launcher, $launcherText, (New-Object System.Text.UTF8Encoding($false)))
$launcherProcess = Start-Process -FilePath $env:ComSpec -ArgumentList @('/c', 'start', '""', '/b', $launcher) `
    -WindowStyle Hidden -PassThru

$healthUrl = "http://127.0.0.1:$Port/api/v1/health"
Write-Info "Waiting for health check: $healthUrl (up to $WaitSeconds s)"
if (Wait-ForHttp -Url $healthUrl -TimeoutSeconds $WaitSeconds) {
    $listenerPid = Get-ListeningPid -Port $Port
    if ($listenerPid -le 0 -or -not (Test-ProcessMatches -ProcessId $listenerPid -Patterns @('java', 'snow-valley-server'))) {
        Write-Err "Backend health is up but listener PID $listenerPid does not match this project."
        exit 4
    }
    $state = [pscustomobject]@{
        pid          = $listenerPid
        launcherPid  = $launcherProcess.Id
        profile      = $Profile
        port         = $Port
        database     = $db.Database
        dbHost       = $db.Host
        dbPort       = $db.Port
        jar          = $jar.FullName
        startedAt    = (Get-Date).ToString('yyyy-MM-dd HH:mm:ss')
        healthUrl    = $healthUrl
        stdoutLog    = $stdout
        stderrLog    = $stderr
    }
    Write-State -Name 'backend' -Data $state
    Remove-Item -LiteralPath $launcher -Force -ErrorAction SilentlyContinue
    Write-Ok "Backend is up (PID $listenerPid)."
    Write-Info "Health: $healthUrl"
    Write-Info "Logs: $stdout"
    exit 0
}

Write-Err "Backend did not become healthy within $WaitSeconds s. Recent log lines:"
Get-LogTail -Path $stderr -Lines 30 | ForEach-Object { Write-Host "  $_" }
Get-LogTail -Path $stdout -Lines 30 | ForEach-Object { Write-Host "  $_" }

$failedPid = Get-ListeningPid -Port $Port
if ($failedPid -gt 0 -and (Test-ProcessMatches -ProcessId $failedPid -Patterns @('java', 'snow-valley-server'))) {
    Stop-Process -Id $failedPid -Force -ErrorAction SilentlyContinue
    Write-Warn "Stopped the failed backend process (PID $failedPid)."
}
Remove-Item -LiteralPath $launcher -Force -ErrorAction SilentlyContinue
Remove-State -Name 'backend'
exit 4
