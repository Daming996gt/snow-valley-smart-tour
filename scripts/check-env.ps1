# Snow Valley environment preflight.
# Usage:
#   powershell -ExecutionPolicy Bypass -File .\scripts\check-env.ps1 -Profile demo
# Optional environment: JAVA_EXE, MVN_CMD, MYSQL_CLIENT when tools are not on PATH.

param(
    [ValidateSet('dev', 'demo', 'prod')][string]$Profile = '',
    [string]$EnvFile = '',
    [int]$BackendPort = 8080,
    [int]$AdminPort = 5173,
    [switch]$SkipDb
)

. (Join-Path $PSScriptRoot 'lib\common.ps1')

$ErrorActionPreference = 'Stop'
$failures = 0
$warnings = 0

function Add-Failure([string]$Message) {
    $script:failures++
    Write-Err $Message
}

function Add-Warning([string]$Message) {
    $script:warnings++
    Write-Warn $Message
}

function Get-MajorVersion([string]$Text, [string]$Pattern) {
    $match = [regex]::Match($Text, $Pattern)
    if ($match.Success) { return [int]$match.Groups[1].Value }
    return 0
}

Write-Info '== Snow Valley environment check =='

if ($EnvFile) {
    Import-DotEnv -Path $EnvFile
    Write-Ok "Loaded env file: $EnvFile"
}

if (-not $Profile) {
    $Profile = Get-EnvValue 'SPRING_PROFILES_ACTIVE' 'demo'
    if (-not $Profile) { $Profile = 'demo' }
}
Write-Info "Profile: $Profile"

# 1. Toolchain
$java = Resolve-Java
if (-not $java) {
    Add-Failure 'java not found. Set JAVA_EXE or JAVA_HOME, or add JDK 17 to PATH.'
} else {
    $javaText = (Invoke-Native -FilePath $java -Arguments @('-version')).Output
    $javaMajor = Get-MajorVersion $javaText 'version "(\d+)'
    if ($javaText -match 'version "1\.(\d+)') { $javaMajor = [int]$Matches[1] }
    if ($javaMajor -lt 17) {
        Add-Failure "JDK major version $javaMajor is below required 17 ($java)"
    } else {
        Write-Ok "java $javaMajor -> $java"
    }
    [void](Ensure-JavaHome)
}

$mvn = Resolve-Maven
if (-not $mvn) {
    Add-Failure 'mvn not found. Set MVN_CMD or MAVEN_HOME, or add Maven 3.9 to PATH.'
} else {
    $mvnText = (Invoke-Native -FilePath $mvn -Arguments @('-v')).Output
    $mvnMatch = [regex]::Match($mvnText, 'Apache Maven (\d+)\.(\d+)')
    if (-not $mvnMatch.Success) {
        Add-Warning "Could not parse Maven version: $mvn"
        Write-Ok "mvn -> $mvn"
    } else {
        $mvnMajor = [int]$mvnMatch.Groups[1].Value
        $mvnMinor = [int]$mvnMatch.Groups[2].Value
        if ($mvnMajor -lt 3 -or ($mvnMajor -eq 3 -and $mvnMinor -lt 6)) {
            Add-Failure "Maven $mvnMajor.$mvnMinor is below required 3.6.3 ($mvn)"
        } else {
            Write-Ok "mvn $mvnMajor.$mvnMinor -> $mvn"
        }
    }
}

$node = Get-Command node.exe -ErrorAction SilentlyContinue
if (-not $node) {
    Add-Failure 'node not found. Install Node.js 20.19+ or 22.12+.'
} else {
    $nodeText = (Invoke-Native -FilePath $node.Source -Arguments @('-v')).Output.Trim()
    $nodeMatch = [regex]::Match($nodeText, 'v(\d+)\.(\d+)')
    if ($nodeMatch.Success) {
        $nodeMajor = [int]$nodeMatch.Groups[1].Value
        $nodeMinor = [int]$nodeMatch.Groups[2].Value
        $nodeOk = ($nodeMajor -gt 22) -or ($nodeMajor -eq 22 -and $nodeMinor -ge 12) -or
            ($nodeMajor -eq 20 -and $nodeMinor -ge 19)
        if (-not $nodeOk) {
            Add-Failure "Node $nodeText does not satisfy Vite engine (^20.19.0 or >=22.12.0)"
        } else {
            Write-Ok "node $nodeText -> $($node.Source)"
        }
    } else {
        Add-Warning "Could not parse Node version: $nodeText"
    }
}

$npm = Resolve-NpmCmd
if (-not $npm) { Add-Failure 'npm.cmd not found. Install Node.js with npm.' }
else { Write-Ok "npm -> $npm" }

$mysql = Resolve-MysqlClient
if (-not $mysql) {
    Add-Failure 'mysql client not found. Set MYSQL_CLIENT to mysql.exe or add MySQL 8.4 bin to PATH.'
} else {
    $mysqlText = (Invoke-Native -FilePath $mysql -Arguments @('--version')).Output
    $mysqlMatch = [regex]::Match($mysqlText, '(\d+)\.(\d+)\.(\d+)')
    if ($mysqlMatch.Success) {
        $mysqlMajor = [int]$mysqlMatch.Groups[1].Value
        if ($mysqlMajor -lt 8) {
            Add-Failure "MySQL client major version $mysqlMajor is below required 8 ($mysql)"
        } else {
            Write-Ok "mysql client $($mysqlMatch.Value) -> $mysql"
        }
    } else {
        Add-Warning "Could not parse MySQL client version: $mysqlText"
    }
}

# 2. Runtime configuration
$dbUrl = Get-EnvValue 'DB_URL'
if (-not $dbUrl) {
    Add-Failure 'DB_URL is not set.'
} else {
    try {
        $db = Parse-DbUrl -Url $dbUrl
        Write-Ok "DB_URL -> $($db.Host):$($db.Port)/$($db.Database)"
    } catch {
        Add-Failure $_.Exception.Message
    }
}

$dbUser = Get-EnvValue 'DB_USERNAME'
if (-not $dbUser) { Add-Failure 'DB_USERNAME is not set.' } else { Write-Ok "DB_USERNAME -> $dbUser" }

$dbPassword = Get-EnvValue 'DB_PASSWORD'
if (-not $dbPassword) {
    if ($Profile -eq 'prod') { Add-Failure 'DB_PASSWORD is required for prod profile.' }
    else { Add-Warning 'DB_PASSWORD is empty (allowed for local root without password only).' }
} else {
    Write-Ok 'DB_PASSWORD is set (value not printed).'
}

$jwt = Get-EnvValue 'JWT_SECRET'
if (-not $jwt -or $jwt.Length -lt 32) {
    Add-Failure 'JWT_SECRET is missing or shorter than 32 characters.'
} else {
    Write-Ok "JWT_SECRET length -> $($jwt.Length)"
}

$cors = Get-EnvValue 'CORS_ALLOWED_ORIGINS'
if (-not $cors) {
    Add-Failure 'CORS_ALLOWED_ORIGINS is not set.'
} elseif ($cors.Trim() -eq '*') {
    Add-Failure 'CORS_ALLOWED_ORIGINS must not be *.'
} else {
    if ($Profile -eq 'prod' -and $cors -match 'localhost|127\.0\.0\.1') {
        Add-Failure 'prod CORS_ALLOWED_ORIGINS must use the real admin origin, not localhost.'
    } else {
        Write-Ok "CORS_ALLOWED_ORIGINS -> $cors"
    }
}

$adminUser = Get-EnvValue 'ADMIN_INIT_USERNAME'
$adminPassword = Get-EnvValue 'ADMIN_INIT_PASSWORD'
if (($adminUser -and -not $adminPassword) -or (-not $adminUser -and $adminPassword)) {
    Add-Failure 'ADMIN_INIT_USERNAME and ADMIN_INIT_PASSWORD must be set together.'
} elseif ($adminUser) {
    if ($adminPassword.Length -lt 6) {
        Add-Failure 'ADMIN_INIT_PASSWORD must be at least 6 characters.'
    } else {
        Write-Ok "Admin bootstrap account -> $adminUser (password not printed)."
    }
}

# 3. MySQL connectivity and version
if (-not $SkipDb -and $mysql -and $dbUrl -and $dbUser) {
    try {
        $db = Parse-DbUrl -Url $dbUrl
        $rows = Invoke-MysqlQuery -Client $mysql -DbHost $db.Host -Port $db.Port `
            -User $dbUser -Password $dbPassword -Query 'SELECT VERSION();'
        $serverVersion = ($rows | Select-Object -First 1)
        if ($serverVersion) {
            $serverMajor = Get-MajorVersion $serverVersion '^(\d+)'
            if ($serverMajor -lt 8) {
                Add-Failure "MySQL server $serverVersion is below required 8.x"
            } else {
                Write-Ok "MySQL server $serverVersion reachable at $($db.Host):$($db.Port)"
            }
        }
        $dbExists = Invoke-MysqlQuery -Client $mysql -DbHost $db.Host -Port $db.Port `
            -User $dbUser -Password $dbPassword `
            -Query "SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name='$($db.Database)';"
        if (($dbExists | Select-Object -First 1) -eq '0') {
            Add-Warning "Database '$($db.Database)' does not exist yet. Run scripts\db-init.ps1."
        }
    } catch {
        Add-Failure "MySQL connectivity check failed: $($_.Exception.Message)"
    }
}

# 4. Ports
foreach ($item in @(@{ Name = 'backend'; Port = $BackendPort }, @{ Name = 'admin'; Port = $AdminPort })) {
    $owner = Get-ListeningPid -Port $item.Port
    if ($owner -gt 0) {
        $commandLine = Get-ProcessCommandLine -ProcessId $owner
        Add-Warning "$($item.Name) port $($item.Port) is already listening by PID $owner. $commandLine"
    } else {
        Write-Ok "$($item.Name) port $($item.Port) is free."
    }
}

# 5. Non-secret reminders
Write-Info ''
Write-Info 'Reminders:'
Write-Info '- Database credentials stay in backend env only; never put them in admin or miniprogram code.'
Write-Info '- WeChat devtools "do not verify request domain" is for local development only.'
Write-Info '- A phone cannot reach http://localhost:8080; use a LAN IP or an HTTPS domain for real devices.'

Write-Info ''
if ($failures -gt 0) {
    Write-Err "Environment check finished with $failures failure(s) and $warnings warning(s)."
    exit 1
}
Write-Ok "Environment check passed with $warnings warning(s)."
exit 0
