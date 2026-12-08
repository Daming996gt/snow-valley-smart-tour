# Start the Snow Valley admin UI (Vite dev server or static preview), recording only this project's processes.
# Usage:
#   powershell -ExecutionPolicy Bypass -File .\scripts\start-admin.ps1 -Mode dev
#   powershell -ExecutionPolicy Bypass -File .\scripts\start-admin.ps1 -Mode preview -Build

param(
    [ValidateSet('dev', 'preview')][string]$Mode = 'dev',
    [int]$Port = 0,
    [switch]$Build,
    [string]$EnvFile = '',
    [int]$WaitSeconds = 120
)

. (Join-Path $PSScriptRoot 'lib\common.ps1')

$ErrorActionPreference = 'Stop'
Initialize-RunDirs

if ($EnvFile) { Import-DotEnv -Path $EnvFile }

if ($Port -le 0) {
    if ($Mode -eq 'preview') { $Port = 4173 } else { $Port = 5173 }
}

$root = Get-ProjectRoot
$adminDir = Join-Path $root 'snow-valley-admin'
$logDir = Join-Path $root '.run\logs'
$stdout = Join-Path $logDir 'admin.out.log'
$stderr = Join-Path $logDir 'admin.err.log'
$stdin = Join-Path $logDir 'empty.stdin'
if (-not (Test-Path -LiteralPath $stdin)) { [System.IO.File]::WriteAllText($stdin, '') }

$existing = Read-State -Name 'admin'
if ($existing) {
    $alive = Get-Process -Id $existing.pid -ErrorAction SilentlyContinue
    if ($alive -and (Test-ProcessMatches -ProcessId $existing.pid -Patterns @('snow-valley-admin', 'vite'))) {
        Write-Ok "Admin is already running (PID $($existing.pid), mode $($existing.mode), port $($existing.port))."
        Write-Info "URL: http://localhost:$($existing.port)/"
        exit 0
    }
    Write-Warn "Removing stale admin state (PID $($existing.pid) is not this project's Vite server)."
    Remove-State -Name 'admin'
}

$npm = Resolve-NpmCmd
if (-not $npm) { Write-Err 'npm.cmd not found. Install Node.js with npm.'; exit 2 }

$portOwner = Get-ListeningPid -Port $Port
if ($portOwner -gt 0) {
    Write-Err "Port $Port is already in use by PID ${portOwner}: $(Get-ProcessCommandLine -ProcessId $portOwner)"
    Write-Info 'Stop the recorded process with scripts\stop.ps1, or choose another -Port.'
    exit 3
}

if (-not (Test-Path -LiteralPath (Join-Path $adminDir 'node_modules'))) {
    Write-Info 'Installing admin dependencies (npm install)...'
    Push-Location $adminDir
    try {
        $install = Invoke-Native -FilePath $npm -Arguments @('install', '--no-audit', '--no-fund')
        [System.IO.File]::WriteAllText((Join-Path $logDir 'admin-install.log'), $install.Output,
            (New-Object System.Text.UTF8Encoding($false)))
        if ($install.ExitCode -ne 0) { Write-Err 'npm install failed.'; exit 4 }
    } finally {
        Pop-Location
    }
}

$distDir = Join-Path $adminDir 'dist'
if ($Mode -eq 'preview' -and ($Build -or -not (Test-Path -LiteralPath (Join-Path $distDir 'index.html')))) {
    Write-Info 'Building admin static bundle (npm run build)...'
    Push-Location $adminDir
    try {
        $build = Invoke-Native -FilePath $npm -Arguments @('run', 'build')
        [System.IO.File]::WriteAllText((Join-Path $logDir 'admin-build.log'), $build.Output,
            (New-Object System.Text.UTF8Encoding($false)))
        if ($build.ExitCode -ne 0) { Write-Err 'Admin build failed.'; exit 4 }
    } finally {
        Pop-Location
    }
    if (-not (Test-Path -LiteralPath (Join-Path $distDir 'index.html'))) {
        Write-Err "Admin build output not found: $distDir"
        exit 4
    }
}

if ($Mode -eq 'preview') {
    $npmArguments = @('run', 'preview', '--', '--port', "$Port", '--host', '0.0.0.0')
} else {
    $npmArguments = @('run', 'dev', '--', '--port', "$Port", '--host', '0.0.0.0')
}

Write-Info "Starting admin ($Mode) on port $Port..."
$process = Start-Process -FilePath $npm -ArgumentList $npmArguments -WorkingDirectory $adminDir `
    -RedirectStandardInput $stdin -RedirectStandardOutput $stdout -RedirectStandardError $stderr `
    -PassThru -WindowStyle Hidden

$url = "http://127.0.0.1:$Port/"
Write-Info "Waiting for admin UI: $url (up to $WaitSeconds s)"
$listenerPid = 0
$deadline = (Get-Date).AddSeconds($WaitSeconds)
while ((Get-Date) -lt $deadline) {
    $listenerPid = Get-ListeningPid -Port $Port
    if ($listenerPid -gt 0 -and (Wait-ForHttp -Url $url -TimeoutSeconds 3)) { break }
    Start-Sleep -Seconds 1
}

if ($listenerPid -le 0) {
    Write-Err "Admin did not listen on port $Port within $WaitSeconds s. Recent log lines:"
    Get-LogTail -Path $stderr -Lines 30 | ForEach-Object { Write-Host "  $_" }
    Get-LogTail -Path $stdout -Lines 30 | ForEach-Object { Write-Host "  $_" }
    Stop-Process -Id $process.Id -Force -ErrorAction SilentlyContinue
    exit 4
}

$commandLine = Get-ProcessCommandLine -ProcessId $listenerPid
if (-not (Test-ProcessMatches -ProcessId $listenerPid -Patterns @('snow-valley-admin', 'vite'))) {
    Write-Err "Port $Port listener PID $listenerPid does not look like this project's Vite server: $commandLine"
    exit 4
}

$state = [pscustomobject]@{
    pid         = $listenerPid
    npmPid      = $process.Id
    mode        = $Mode
    port        = $Port
    projectDir  = $adminDir
    startedAt   = (Get-Date).ToString('yyyy-MM-dd HH:mm:ss')
    url         = "http://localhost:$Port/"
    stdoutLog   = $stdout
    stderrLog   = $stderr
    commandLine = $commandLine
}
Write-State -Name 'admin' -Data $state

Write-Ok "Admin is up (PID $listenerPid, mode $Mode)."
Write-Info "URL: http://localhost:$Port/"
Write-Info "Logs: $stdout"
exit 0
