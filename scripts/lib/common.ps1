# Shared helpers for Snow Valley local/demo deployment scripts.
# ASCII-only messages: Windows PowerShell 5.1 may read UTF-8 .ps1 as ANSI.

$script:ProjectRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$script:RunDir = Join-Path $script:ProjectRoot '.run'
$script:LogDir = Join-Path $script:RunDir 'logs'

function Get-ProjectRoot { return $script:ProjectRoot }

function Initialize-RunDirs {
    foreach ($dir in @($script:RunDir, $script:LogDir, (Join-Path $script:RunDir 'tmp'))) {
        if (-not (Test-Path -LiteralPath $dir)) {
            New-Item -ItemType Directory -Path $dir -Force | Out-Null
        }
    }
}

function Write-Info([string]$Message) { Write-Host $Message }
function Write-Ok([string]$Message) { Write-Host "[OK] $Message" -ForegroundColor Green }
function Write-Warn([string]$Message) { Write-Host "[WARN] $Message" -ForegroundColor Yellow }
function Write-Err([string]$Message) { Write-Host "[FAIL] $Message" -ForegroundColor Red }

function Import-DotEnv {
    param(
        [Parameter(Mandatory = $true)][string]$Path,
        [switch]$Override
    )
    if (-not (Test-Path -LiteralPath $Path)) {
        throw "Env file not found: $Path"
    }
    foreach ($line in (Get-Content -LiteralPath $Path -Encoding UTF8)) {
        $text = $line.Trim()
        if ($text.Length -eq 0 -or $text.StartsWith('#')) { continue }
        $index = $text.IndexOf('=')
        if ($index -lt 1) { continue }
        $key = $text.Substring(0, $index).Trim()
        $value = $text.Substring($index + 1).Trim()
        if ($value.Length -ge 2) {
            $first = $value.Substring(0, 1)
            $last = $value.Substring($value.Length - 1, 1)
            if (($first -eq '"' -and $last -eq '"') -or ($first -eq "'" -and $last -eq "'")) {
                $value = $value.Substring(1, $value.Length - 2)
            }
        }
        $existing = [Environment]::GetEnvironmentVariable($key, 'Process')
        if ($Override -or [string]::IsNullOrEmpty($existing)) {
            [Environment]::SetEnvironmentVariable($key, $value, 'Process')
        }
    }
}

function Get-EnvValue {
    param([string]$Name, [string]$Default = '')
    $value = [Environment]::GetEnvironmentVariable($Name, 'Process')
    if ([string]::IsNullOrEmpty($value)) { return $Default }
    return $value
}

function Parse-DbUrl {
    param([string]$Url)
    if ([string]::IsNullOrWhiteSpace($Url)) {
        throw 'DB_URL is empty'
    }
    $pattern = '^jdbc:mysql://(?<host>[^/:?]+)(:(?<port>\d+))?/(?<database>[^?;/]+)'
    $match = [regex]::Match($Url, $pattern, [System.Text.RegularExpressions.RegexOptions]::IgnoreCase)
    if (-not $match.Success) {
        throw "Unsupported DB_URL (expected jdbc:mysql://host:port/database): $Url"
    }
    $port = 3306
    if ($match.Groups['port'].Success) { $port = [int]$match.Groups['port'].Value }
    return [pscustomobject]@{
        Host     = $match.Groups['host'].Value
        Port     = $port
        Database = $match.Groups['database'].Value
        Raw      = $Url
    }
}

function Resolve-Java {
    if ($env:JAVA_EXE -and (Test-Path -LiteralPath $env:JAVA_EXE)) { return $env:JAVA_EXE }
    if ($env:JAVA_HOME) {
        $candidate = Join-Path $env:JAVA_HOME 'bin\java.exe'
        if (Test-Path -LiteralPath $candidate) { return $candidate }
    }
    $cmd = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    return $null
}

function Ensure-JavaHome {
    if ($env:JAVA_HOME) {
        $candidate = Join-Path $env:JAVA_HOME 'bin\java.exe'
        if (Test-Path -LiteralPath $candidate) { return $env:JAVA_HOME }
    }
    $java = Resolve-Java
    if ($java) {
        $javaHomeCandidate = Split-Path -Parent (Split-Path -Parent $java)
        if (Test-Path -LiteralPath (Join-Path $javaHomeCandidate 'bin\java.exe')) {
            $env:JAVA_HOME = $javaHomeCandidate
            return $javaHomeCandidate
        }
    }
    return $null
}

function Resolve-Maven {
    if ($env:MVN_CMD -and (Test-Path -LiteralPath $env:MVN_CMD)) { return $env:MVN_CMD }
    if ($env:MAVEN_HOME) {
        $candidate = Join-Path $env:MAVEN_HOME 'bin\mvn.cmd'
        if (Test-Path -LiteralPath $candidate) { return $candidate }
    }
    if ($env:M2_HOME) {
        $candidate = Join-Path $env:M2_HOME 'bin\mvn.cmd'
        if (Test-Path -LiteralPath $candidate) { return $candidate }
    }
    $cmd = Get-Command mvn.cmd -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $cmd = Get-Command mvn -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    return $null
}

function Resolve-MysqlClient {
    if ($env:MYSQL_CLIENT -and (Test-Path -LiteralPath $env:MYSQL_CLIENT)) { return $env:MYSQL_CLIENT }
    $cmd = Get-Command mysql.exe -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    return $null
}

function Resolve-NpmCmd {
    if ($env:NPM_CMD -and (Test-Path -LiteralPath $env:NPM_CMD)) { return $env:NPM_CMD }
    $cmd = Get-Command npm.cmd -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    return $null
}

function Invoke-Native {
    param(
        [Parameter(Mandatory = $true)][string]$FilePath,
        [string[]]$Arguments = @()
    )
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $output = & $FilePath @Arguments 2>&1 | Out-String
        $code = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $previous
    }
    return [pscustomobject]@{ ExitCode = $code; Output = $output.Trim() }
}

function Invoke-MysqlQuery {
    param(
        [Parameter(Mandatory = $true)][string]$Client,
        [Parameter(Mandatory = $true)][string]$DbHost,
        [Parameter(Mandatory = $true)][int]$Port,
        [Parameter(Mandatory = $true)][string]$User,
        [AllowEmptyString()][string]$Password = '',
        [AllowEmptyString()][string]$Database = '',
        [Parameter(Mandatory = $true)][string]$Query
    )
    $previous = $env:MYSQL_PWD
    $previousPreference = $ErrorActionPreference
    $env:MYSQL_PWD = $Password
    $ErrorActionPreference = 'Continue'
    try {
        $arguments = @(
            "--host=$DbHost",
            "--port=$Port",
            "--user=$User",
            '--default-character-set=utf8mb4',
            '--batch',
            '--skip-column-names'
        )
        if ($Database) { $arguments += "--database=$Database" }
        $arguments += "--execute=$Query"
        $output = & $Client @arguments 2>&1
        if ($LASTEXITCODE -ne 0) {
            throw "mysql query failed (exit $LASTEXITCODE): $($output -join ' ')"
        }
        return @($output)
    } finally {
        $ErrorActionPreference = $previousPreference
        if ($null -eq $previous) { Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue }
        else { $env:MYSQL_PWD = $previous }
    }
}

function Invoke-MysqlFile {
    param(
        [Parameter(Mandatory = $true)][string]$Client,
        [Parameter(Mandatory = $true)][string]$DbHost,
        [Parameter(Mandatory = $true)][int]$Port,
        [Parameter(Mandatory = $true)][string]$User,
        [AllowEmptyString()][string]$Password = '',
        [AllowEmptyString()][string]$Database = '',
        [Parameter(Mandatory = $true)][string]$File
    )
    if (-not (Test-Path -LiteralPath $File)) { throw "SQL file not found: $File" }
    $previous = $env:MYSQL_PWD
    $previousPreference = $ErrorActionPreference
    $env:MYSQL_PWD = $Password
    $ErrorActionPreference = 'Continue'
    try {
        $arguments = @(
            "--host=$DbHost",
            "--port=$Port",
            "--user=$User",
            '--default-character-set=utf8mb4'
        )
        if ($Database) { $arguments += "--database=$Database" }
        $quoted = @()
        foreach ($item in $arguments) {
            if ($item -match '\s') { $quoted += '"' + $item + '"' } else { $quoted += $item }
        }
        $commandLine = '"' + $Client + '" ' + ($quoted -join ' ') + ' < "' + $File + '"'
        $output = cmd /c $commandLine 2>&1
        if ($LASTEXITCODE -ne 0) {
            throw "mysql file failed (exit $LASTEXITCODE) on $File`: $($output -join ' ')"
        }
        return @($output)
    } finally {
        $ErrorActionPreference = $previousPreference
        if ($null -eq $previous) { Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue }
        else { $env:MYSQL_PWD = $previous }
    }
}

function Invoke-MysqlText {
    param(
        [Parameter(Mandatory = $true)][string]$Client,
        [Parameter(Mandatory = $true)][string]$DbHost,
        [Parameter(Mandatory = $true)][int]$Port,
        [Parameter(Mandatory = $true)][string]$User,
        [AllowEmptyString()][string]$Password = '',
        [AllowEmptyString()][string]$Database = '',
        [Parameter(Mandatory = $true)][string]$Sql
    )
    Initialize-RunDirs
    $tempFile = Join-Path $script:RunDir ('tmp\sql-' + [guid]::NewGuid().ToString('N') + '.sql')
    [System.IO.File]::WriteAllText($tempFile, $Sql, (New-Object System.Text.UTF8Encoding($false)))
    try {
        return Invoke-MysqlFile -Client $Client -DbHost $DbHost -Port $Port -User $User `
            -Password $Password -Database $Database -File $tempFile
    } finally {
        Remove-Item -LiteralPath $tempFile -ErrorAction SilentlyContinue
    }
}

function Get-ListeningPid {
    param([Parameter(Mandatory = $true)][int]$Port)
    $connection = Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue |
        Select-Object -First 1
    if ($connection) { return [int]$connection.OwningProcess }
    return 0
}

function Get-ProcessCommandLine {
    param([Parameter(Mandatory = $true)][int]$ProcessId)
    $process = Get-CimInstance Win32_Process -Filter "ProcessId=$ProcessId" -ErrorAction SilentlyContinue
    if ($process) { return $process.CommandLine }
    return $null
}

function Test-ProcessMatches {
    param(
        [Parameter(Mandatory = $true)][int]$ProcessId,
        [Parameter(Mandatory = $true)][string[]]$Patterns
    )
    $commandLine = Get-ProcessCommandLine -ProcessId $ProcessId
    if (-not $commandLine) { return $false }
    foreach ($pattern in $Patterns) {
        if ($commandLine -notmatch $pattern) { return $false }
    }
    return $true
}

function Get-StatePath {
    param([Parameter(Mandatory = $true)][string]$Name)
    return (Join-Path $script:RunDir ($Name + '.json'))
}

function Read-State {
    param([Parameter(Mandatory = $true)][string]$Name)
    $path = Get-StatePath -Name $Name
    if (-not (Test-Path -LiteralPath $path)) { return $null }
    try {
        return (Get-Content -LiteralPath $path -Raw -Encoding UTF8 | ConvertFrom-Json)
    } catch {
        return $null
    }
}

function Write-State {
    param(
        [Parameter(Mandatory = $true)][string]$Name,
        [Parameter(Mandatory = $true)]$Data
    )
    Initialize-RunDirs
    $path = Get-StatePath -Name $Name
    $json = $Data | ConvertTo-Json -Depth 8
    [System.IO.File]::WriteAllText($path, $json, (New-Object System.Text.UTF8Encoding($false)))
}

function Remove-State {
    param([Parameter(Mandatory = $true)][string]$Name)
    $path = Get-StatePath -Name $Name
    Remove-Item -LiteralPath $path -ErrorAction SilentlyContinue
}

function Invoke-HttpRequest {
    param(
        [Parameter(Mandatory = $true)][string]$Method,
        [Parameter(Mandatory = $true)][string]$Url,
        [hashtable]$Headers = @{},
        [AllowNull()][string]$Body = $null,
        [int]$TimeoutSec = 30
    )
    $request = [System.Net.HttpWebRequest]::Create($Url)
    $request.Method = $Method
    $request.Proxy = $null
    $request.KeepAlive = $false
    $request.Timeout = $TimeoutSec * 1000
    $request.ReadWriteTimeout = $TimeoutSec * 1000
    $request.UserAgent = 'SnowValleyDeployCheck/1.0'
    foreach ($key in $Headers.Keys) {
        if ($key -ieq 'Content-Type') { $request.ContentType = $Headers[$key] }
        else { $request.Headers[$key] = $Headers[$key] }
    }
    if ($null -ne $Body -and $Body.Length -gt 0) {
        $bytes = [System.Text.Encoding]::UTF8.GetBytes($Body)
        $request.ContentType = 'application/json; charset=utf-8'
        $request.ContentLength = $bytes.Length
        $stream = $request.GetRequestStream()
        $stream.Write($bytes, 0, $bytes.Length)
        $stream.Close()
    }
    try {
        $response = $request.GetResponse()
        $status = [int]$response.StatusCode
        $reader = New-Object System.IO.StreamReader($response.GetResponseStream(), [System.Text.Encoding]::UTF8)
        $text = $reader.ReadToEnd()
        $reader.Close()
        $response.Close()
    } catch [System.Net.WebException] {
        $webResponse = $_.Exception.Response
        if ($webResponse) {
            $status = [int]$webResponse.StatusCode
            $reader = New-Object System.IO.StreamReader($webResponse.GetResponseStream(), [System.Text.Encoding]::UTF8)
            $text = $reader.ReadToEnd()
            $reader.Close()
            $webResponse.Close()
        } else {
            $status = 0
            $text = $_.Exception.Message
        }
    }
    return [pscustomobject]@{ Status = $status; Text = $text }
}

function Wait-ForHttp {
    param(
        [Parameter(Mandatory = $true)][string]$Url,
        [int]$TimeoutSeconds = 90,
        [int]$IntervalSeconds = 1
    )
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        $result = Invoke-HttpRequest -Method 'GET' -Url $Url -TimeoutSec 5
        if ($result.Status -ge 200 -and $result.Status -lt 500) { return $true }
        Start-Sleep -Seconds $IntervalSeconds
    }
    return $false
}

function Get-LogTail {
    param(
        [Parameter(Mandatory = $true)][string]$Path,
        [int]$Lines = 25
    )
    if (-not (Test-Path -LiteralPath $Path)) { return @() }
    return @(Get-Content -LiteralPath $Path -Tail $Lines -ErrorAction SilentlyContinue)
}

function Get-DbConfigFromEnvironment {
    $url = Get-EnvValue 'DB_URL'
    $parsed = Parse-DbUrl -Url $url
    return [pscustomobject]@{
        Host     = $parsed.Host
        Port     = $parsed.Port
        Database = $parsed.Database
        User     = Get-EnvValue 'DB_USERNAME'
        Password = Get-EnvValue 'DB_PASSWORD'
        Url      = $parsed.Raw
    }
}
