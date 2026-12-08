# Stop only the backend/admin processes recorded by scripts\start-*.ps1.
# Never stops processes by image name and never kills unrelated Java/Node processes.
# Usage:
#   powershell -ExecutionPolicy Bypass -File .\scripts\stop.ps1 -Target all

param(
    [ValidateSet('backend', 'admin', 'all')][string]$Target = 'all'
)

. (Join-Path $PSScriptRoot 'lib\common.ps1')

$ErrorActionPreference = 'Stop'

function Stop-RecordedProcess([int]$ProcessId, [string[]]$Patterns, [string]$Label) {
    $process = Get-Process -Id $ProcessId -ErrorAction SilentlyContinue
    if (-not $process) {
        Write-Warn "$Label PID $ProcessId is not running; removing stale state."
        return $true
    }
    if (-not (Test-ProcessMatches -ProcessId $ProcessId -Patterns $Patterns)) {
        $commandLine = Get-ProcessCommandLine -ProcessId $ProcessId
        Write-Err "$Label PID $ProcessId does not match this project; refusing to stop. Command line: $commandLine"
        return $false
    }
    Write-Info "Stopping $Label (PID $ProcessId)..."
    Stop-Process -Id $ProcessId -Force -ErrorAction Stop
    for ($i = 0; $i -lt 20; $i++) {
        if (-not (Get-Process -Id $ProcessId -ErrorAction SilentlyContinue)) { break }
        Start-Sleep -Milliseconds 250
    }
    if (Get-Process -Id $ProcessId -ErrorAction SilentlyContinue) {
        Write-Err "Failed to stop $Label PID $ProcessId."
        return $false
    }
    Write-Ok "$Label stopped (PID $ProcessId)."
    return $true
}

$ok = $true

if ($Target -eq 'backend' -or $Target -eq 'all') {
    $state = Read-State -Name 'backend'
    if (-not $state) {
        Write-Info 'No recorded backend process.'
    } elseif (Stop-RecordedProcess -ProcessId $state.pid -Patterns @('java', 'snow-valley-server') -Label 'backend') {
        $port = [int]$state.port
        if ((Get-ListeningPid -Port $port) -eq 0) { Write-Ok "Port $port released." }
        else { Write-Warn "Port $port is still listening by another process." }
        Remove-State -Name 'backend'
    } else {
        $ok = $false
    }
}

if ($Target -eq 'admin' -or $Target -eq 'all') {
    $state = Read-State -Name 'admin'
    if (-not $state) {
        Write-Info 'No recorded admin process.'
    } else {
        $stopped = Stop-RecordedProcess -ProcessId $state.pid -Patterns @('snow-valley-admin', 'vite') -Label 'admin (vite)'
        if ($stopped) {
            if ($state.npmPid -and [int]$state.npmPid -ne [int]$state.pid) {
                $npmProcess = Get-Process -Id $state.npmPid -ErrorAction SilentlyContinue
                if ($npmProcess) {
                    if (Test-ProcessMatches -ProcessId $state.npmPid -Patterns @('npm')) {
                        Stop-Process -Id $state.npmPid -Force -ErrorAction SilentlyContinue
                        Write-Ok "Admin npm wrapper stopped (PID $($state.npmPid))."
                    } else {
                        Write-Warn "npm wrapper PID $($state.npmPid) no longer matches npm; left untouched."
                    }
                }
            }
            $port = [int]$state.port
            if ((Get-ListeningPid -Port $port) -eq 0) { Write-Ok "Port $port released." }
            else { Write-Warn "Port $port is still listening by another process." }
            Remove-State -Name 'admin'
        } else {
            $ok = $false
        }
    }
}

if ($ok) { Write-Ok 'Stop finished.'; exit 0 }
Write-Err 'Stop finished with errors.'
exit 1
