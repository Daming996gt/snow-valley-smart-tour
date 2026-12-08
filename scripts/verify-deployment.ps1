# Repeatable deployment smoke / persistence / demo-reset verification.
# Usage:
#   powershell -ExecutionPolicy Bypass -File .\scripts\verify-deployment.ps1 -Mode all `
#     -BaseUrl http://127.0.0.1:8081/api/v1 -BackendPort 8081 -Profile demo `
#     -AdminUser <user> -AdminPassword <password> -EnvFile .\deploy\env\demo.env

param(
    [string]$BaseUrl = 'http://127.0.0.1:8080/api/v1',
    [ValidateSet('smoke', 'persistence', 'reset', 'all')][string]$Mode = 'smoke',
    [string]$AdminUser = '',
    [string]$AdminPassword = '',
    [ValidateSet('dev', 'demo', 'prod')][string]$Profile = 'demo',
    [int]$BackendPort = 0,
    [string]$EnvFile = '',
    [string]$ResultFile = '',
    [switch]$SkipRestore,
    [switch]$StartBackend,
    [switch]$StopBackend
)

. (Join-Path $PSScriptRoot 'lib\common.ps1')

$ErrorActionPreference = 'Stop'
Initialize-RunDirs

if ($EnvFile) { Import-DotEnv -Path $EnvFile }
if ($BackendPort -le 0) {
    if ($BaseUrl -match '://[^/:]+:(\d+)') { $BackendPort = [int]$Matches[1] } else { $BackendPort = 8080 }
}
if (-not $ResultFile) {
    $ResultFile = Join-Path (Get-ProjectRoot) 'docs\step25-results.json'
}

$checks = New-Object System.Collections.ArrayList
$notes = New-Object System.Collections.ArrayList
$traceFile = Join-Path (Get-ProjectRoot) '.run\verify-progress.log'

function Trace([string]$Message) {
    $line = "$(Get-Date -Format 'HH:mm:ss.fff') $Message"
    Add-Content -LiteralPath $traceFile -Value $line -Encoding UTF8
    Write-Host $line
}

function Add-Check([string]$Name, [bool]$Pass, [string]$Evidence) {
    [void]$checks.Add([pscustomobject]@{ name = $Name; pass = $Pass; evidence = $Evidence })
    if ($Pass) { Write-Ok "$Name | $Evidence" } else { Write-Err "$Name | $Evidence" }
}

function Invoke-Api {
    param(
        [Parameter(Mandatory = $true)][string]$Method,
        [Parameter(Mandatory = $true)][string]$Path,
        [string]$Token = '',
        [AllowNull()]$Body = $null,
        [int]$TimeoutSec = 30
    )
    $headers = @{}
    if ($Token) { $headers['Authorization'] = "Bearer $Token" }
    $bodyText = $null
    if ($null -ne $Body) { $bodyText = ($Body | ConvertTo-Json -Depth 12) }
    $response = Invoke-HttpRequest -Method $Method -Url ($BaseUrl + $Path) -Headers $headers `
        -Body $bodyText -TimeoutSec $TimeoutSec
    $status = $response.Status
    $text = $response.Text
    $json = $null
    if ($text) {
        try { $json = $text | ConvertFrom-Json } catch { $json = $null }
    }
    return [pscustomobject]@{ Status = $status; Text = $text; Json = $json }
}

function Get-LoginToken {
    if (-not $AdminUser -or -not $AdminPassword) {
        throw 'AdminUser and AdminPassword are required for admin-side verification.'
    }
    $response = Invoke-Api -Method 'POST' -Path '/admin/login' -Body @{
        username = $AdminUser
        password = $AdminPassword
    }
    if ($response.Status -ne 200 -or $response.Json.code -ne 200 -or -not $response.Json.data.token) {
        throw "Admin login failed (HTTP $($response.Status)): $($response.Text)"
    }
    return $response.Json.data.token
}

function Wait-Health {
    $healthUrl = "http://127.0.0.1:$BackendPort/api/v1/health"
    return (Wait-ForHttp -Url $healthUrl -TimeoutSeconds 120)
}

function Invoke-ChildScript([string]$ScriptName, [string[]]$Arguments) {
    $path = Join-Path $PSScriptRoot $ScriptName
    Initialize-RunDirs
    $suffix = [guid]::NewGuid().ToString('N')
    $outFile = Join-Path (Get-ProjectRoot) ".run\logs\child-$suffix.out.log"
    $errFile = Join-Path (Get-ProjectRoot) ".run\logs\child-$suffix.err.log"
    $nativeArguments = @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', $path) + $Arguments
    $quoted = @()
    foreach ($item in $nativeArguments) {
        if ($item -match '[\s"]') { $quoted += '"' + ($item -replace '"', '\"') + '"' }
        else { $quoted += $item }
    }
    $powershellPath = (Get-Command powershell.exe -ErrorAction Stop).Source
    $commandLine = '"' + $powershellPath + '" ' + ($quoted -join ' ') +
        ' > "' + $outFile + '" 2> "' + $errFile + '"'
    Trace "child cmd begin $ScriptName"
    $previousPreference = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        cmd /c $commandLine | Out-Null
        $exitCode = $LASTEXITCODE
        Trace "child cmd end $ScriptName exit=$exitCode"
    } finally {
        $ErrorActionPreference = $previousPreference
    }
    $text = ''
    if (Test-Path -LiteralPath $outFile) { $text += (Get-Content -LiteralPath $outFile -Raw -Encoding UTF8) }
    if (Test-Path -LiteralPath $errFile) { $text += (Get-Content -LiteralPath $errFile -Raw -Encoding UTF8) }
    return [pscustomobject]@{
        ExitCode = $exitCode
        Output   = $text.Trim()
    }
}

function Get-MapBody($Map) {
    $areas = @()
    foreach ($area in $Map.areas) {
        $areas += @{
            areaId = [string]$area.areaId
            x      = [double]$area.x
            y      = [double]$area.y
            width  = [double]$area.width
            height = [double]$area.height
        }
    }
    $attractions = @()
    foreach ($attraction in $Map.attractions) {
        $attractions += @{
            attractionId = [string]$attraction.attractionId
            x            = [double]$attraction.x
            y            = [double]$attraction.y
        }
    }
    return @{
        version       = $Map.version
        backgroundUrl = [string]$Map.backgroundUrl
        width         = [int]$Map.width
        height        = [int]$Map.height
        areas         = $areas
        attractions   = $attractions
    }
}

# ---------------- optional self-contained startup ----------------
Trace 'begin startup/probe'
if ($StartBackend) {
    $probe = Invoke-Api -Method 'GET' -Path '/health'
    Trace "probe finished status=$($probe.Status)"
    if ($probe.Status -ne 200) {
        $startArgs = @('-Profile', $Profile, '-Port', "$BackendPort", '-SkipDbCheck')
        if ($EnvFile) { $startArgs += @('-EnvFile', $EnvFile) }
        $started = Invoke-ChildScript 'start-backend.ps1' $startArgs
        Trace "child start returned exit=$($started.ExitCode)"
        $healthy = ($started.ExitCode -eq 0) -and (Wait-Health)
        Trace "wait health result=$healthy"
        Add-Check 'start backend from script' $healthy "exit=$($started.ExitCode), health=$healthy"
        if (-not $healthy) { Write-Info $started.Output }
    } else {
        Add-Check 'start backend from script' $true 'backend was already healthy'
    }
}

# ---------------- smoke checks ----------------
Trace 'begin smoke checks'
$health = Invoke-Api -Method 'GET' -Path '/health'
Trace 'health responded'
Add-Check 'health endpoint' ($health.Status -eq 200 -and $health.Json.code -eq 200 -and $health.Json.data.status -eq 'UP') `
    "HTTP $($health.Status), status=$($health.Json.data.status)"

$park = Invoke-Api -Method 'GET' -Path '/park/info'
Trace 'park info responded'
Add-Check 'park info endpoint' ($park.Status -eq 200 -and $park.Json.code -eq 200 -and $park.Json.data.currentScenarioId) `
    "HTTP $($park.Status), scenario=$($park.Json.data.currentScenarioId), map=$($park.Json.data.mapConfigVersion)"

$homeOverview = Invoke-Api -Method 'GET' -Path '/home/overview'
Add-Check 'home overview endpoint' ($homeOverview.Status -eq 200 -and $homeOverview.Json.code -eq 200 -and $null -ne $homeOverview.Json.data) `
    "HTTP $($homeOverview.Status)"

$token = $null
if ($AdminUser -and $AdminPassword) {
    try {
        Trace 'admin login request'
        $token = Get-LoginToken
        Trace 'admin login responded'
        Add-Check 'admin login' $true 'JWT issued (value not printed)'
        $dashboard = Invoke-Api -Method 'GET' -Path '/admin/dashboard' -Token $token
        Add-Check 'admin dashboard endpoint' ($dashboard.Status -eq 200 -and $dashboard.Json.code -eq 200) `
            "HTTP $($dashboard.Status)"
    } catch {
        Add-Check 'admin login' $false $_.Exception.Message
    }
} else {
    Add-Check 'admin login' $false 'AdminUser/AdminPassword not supplied'
}

# Frontend must never contain database coordinates or credentials.
$scanRoots = @(
    (Join-Path (Get-ProjectRoot) 'snow-valley-admin\src'),
    (Join-Path (Get-ProjectRoot) 'snow-valley-miniprogram')
)
$pattern = 'jdbc:mysql|DB_USERNAME|DB_PASSWORD|3306|3307'
$hits = @()
foreach ($scanRoot in $scanRoots) {
    if (-not (Test-Path -LiteralPath $scanRoot)) { continue }
    $hits += Get-ChildItem -LiteralPath $scanRoot -Recurse -File -Include *.js, *.vue, *.json, *.wxml, *.wxss `
        -ErrorAction SilentlyContinue |
        Where-Object { $_.FullName -notmatch 'node_modules|dist' } |
        Select-String -Pattern $pattern
}
Add-Check 'frontend has no DB endpoint or credentials' ($hits.Count -eq 0) `
    "matches=$($hits.Count)"

$projectConfig = Join-Path (Get-ProjectRoot) 'snow-valley-miniprogram\project.config.json'
$urlCheck = $null
if (Test-Path -LiteralPath $projectConfig) {
    $projectJson = [System.IO.File]::ReadAllText($projectConfig, [System.Text.Encoding]::UTF8) | ConvertFrom-Json
    $urlCheck = $projectJson.setting.urlCheck
}
[void]$notes.Add("WeChat devtools urlCheck=$urlCheck is a development-only setting; production requires a legal HTTPS request domain.")

# ---------------- persistence checks ----------------
$shouldPersist = ($Mode -eq 'persistence' -or $Mode -eq 'all')
$shouldReset = ($Mode -eq 'reset' -or $Mode -eq 'all')
$persistenceDone = $false

if ($shouldPersist) {
    if (-not $token) { $token = Get-LoginToken }

    $scenarioBefore = Invoke-Api -Method 'GET' -Path '/admin/scenario' -Token $token
    $thresholdBefore = Invoke-Api -Method 'GET' -Path '/admin/settings/thresholds' -Token $token
    $mapBefore = Invoke-Api -Method 'GET' -Path '/admin/map-config' -Token $token
    if ($scenarioBefore.Status -ne 200 -or $thresholdBefore.Status -ne 200 -or $mapBefore.Status -ne 200) {
        Add-Check 'read config before restart' $false `
            "scenario=$($scenarioBefore.Status), thresholds=$($thresholdBefore.Status), map=$($mapBefore.Status)"
    } else {
        Add-Check 'read config before restart' $true `
            "scenario=$($scenarioBefore.Json.data.currentScenarioId), thresholds=$($thresholdBefore.Json.data.warning.yellow)/$($thresholdBefore.Json.data.warning.red), map=$($mapBefore.Json.data.version)"

        $currentScenario = [string]$scenarioBefore.Json.data.currentScenarioId
        $targetScenario = if ($currentScenario -ne 'WEEKEND_PEAK') { 'WEEKEND_PEAK' } else { 'HOLIDAY_JAM' }
        $currentYellow = [int]$thresholdBefore.Json.data.warning.yellow
        $currentRed = [int]$thresholdBefore.Json.data.warning.red
        $targetYellow = if ($currentYellow -ne 62 -or $currentRed -ne 81) { 62 } else { 63 }
        $targetRed = if ($targetYellow -eq 62) { 81 } else { 82 }
        $mapBody = Get-MapBody $mapBefore.Json.data
        if ($mapBody.version -match '^map-v(\d+)$') {
            $expectedMapVersion = 'map-v' + ([int]$Matches[1] + 1)
        } else {
            $expectedMapVersion = $null
        }

        $scenarioPut = Invoke-Api -Method 'PUT' -Path '/admin/scenario' -Token $token -Body @{
            scenarioId = $targetScenario
            dataSource = 'MOCK'
        }
        $thresholdPut = Invoke-Api -Method 'PUT' -Path '/admin/settings/thresholds' -Token $token -Body @{
            yellow = $targetYellow
            red    = $targetRed
        }
        $mapPut = Invoke-Api -Method 'PUT' -Path '/admin/map-config' -Token $token -Body $mapBody

        Add-Check 'write scenario/threshold/map' `
            ($scenarioPut.Status -eq 200 -and $thresholdPut.Status -eq 200 -and $mapPut.Status -eq 200) `
            "scenario=$($scenarioPut.Status), thresholds=$($thresholdPut.Status), map=$($mapPut.Status), expectedMapVersion=$expectedMapVersion"

        Trace 'stopping backend for restart'
        $stop = Invoke-ChildScript 'stop.ps1' @('-Target', 'backend')
        Trace "stop finished exit=$($stop.ExitCode)"
        Add-Check 'stop recorded backend' ($stop.ExitCode -eq 0) "exit=$($stop.ExitCode)"

        $startArgs = @('-Profile', $Profile, '-Port', "$BackendPort", '-SkipDbCheck')
        if ($EnvFile) { $startArgs += @('-EnvFile', $EnvFile) }
        Trace 'restarting backend'
        $start = Invoke-ChildScript 'start-backend.ps1' $startArgs
        Trace "start finished exit=$($start.ExitCode)"
        $healthy = ($start.ExitCode -eq 0) -and (Wait-Health)
        Add-Check 'restart backend' $healthy "exit=$($start.ExitCode), health=$healthy"

        if ($healthy) {
            $token = Get-LoginToken
            $scenarioAfter = Invoke-Api -Method 'GET' -Path '/admin/scenario' -Token $token
            $thresholdAfter = Invoke-Api -Method 'GET' -Path '/admin/settings/thresholds' -Token $token
            $mapAfter = Invoke-Api -Method 'GET' -Path '/admin/map-config' -Token $token

            $scenarioOk = ($scenarioAfter.Json.data.currentScenarioId -eq $targetScenario) -and
                ($scenarioAfter.Json.data.currentDataSource -eq 'MOCK')
            Add-Check 'scenario survives restart' $scenarioOk `
                "expected=$targetScenario/MOCK, actual=$($scenarioAfter.Json.data.currentScenarioId)/$($scenarioAfter.Json.data.currentDataSource)"

            $thresholdOk = ([int]$thresholdAfter.Json.data.warning.yellow -eq $targetYellow) -and
                ([int]$thresholdAfter.Json.data.warning.red -eq $targetRed)
            Add-Check 'thresholds survive restart' $thresholdOk `
                "expected=$targetYellow/$targetRed, actual=$($thresholdAfter.Json.data.warning.yellow)/$($thresholdAfter.Json.data.warning.red)"

            $mapVersionOk = (-not $expectedMapVersion) -or ($mapAfter.Json.data.version -eq $expectedMapVersion)
            $mapGeometryOk = ($mapAfter.Json.data.backgroundUrl -eq $mapBody.backgroundUrl) -and
                ([int]$mapAfter.Json.data.width -eq $mapBody.width) -and
                ([int]$mapAfter.Json.data.height -eq $mapBody.height)
            Add-Check 'map config survives restart' ($mapVersionOk -and $mapGeometryOk) `
                "expectedVersion=$expectedMapVersion, actualVersion=$($mapAfter.Json.data.version), background=$($mapAfter.Json.data.backgroundUrl)"
            $persistenceDone = $true
        }
    }
}

# ---------------- demo reset checks ----------------
if ($shouldReset -or ($persistenceDone -and -not $SkipRestore)) {
    $db = Get-DbConfigFromEnvironment
    $resetArgs = @(
        '-Environment', 'demo',
        '-ConfirmReset',
        '-DbHost', $db.Host,
        '-Port', "$($db.Port)",
        '-Database', $db.Database,
        '-User', $db.User
    )
    if ($EnvFile) { $resetArgs += @('-EnvFile', $EnvFile) }
    $reset = Invoke-ChildScript 'reset-demo.ps1' $resetArgs
    Add-Check 'demo reset (is_demo only)' ($reset.ExitCode -eq 0) "exit=$($reset.ExitCode); see console summary for before/after counts"
    if ($reset.ExitCode -ne 0) {
        Write-Info $reset.Output
    }

    $parkAfterReset = Invoke-Api -Method 'GET' -Path '/park/info'
    Add-Check 'baseline scenario after reset' `
        ($parkAfterReset.Json.data.currentScenarioId -eq 'NORMAL' -and $parkAfterReset.Json.data.currentDataSource -eq 'MOCK') `
        "scenario=$($parkAfterReset.Json.data.currentScenarioId)/$($parkAfterReset.Json.data.currentDataSource)"

    if (-not $token) { $token = Get-LoginToken }
    $thresholdAfterReset = Invoke-Api -Method 'GET' -Path '/admin/settings/thresholds' -Token $token
    Add-Check 'baseline thresholds after reset' `
        ([int]$thresholdAfterReset.Json.data.warning.yellow -eq 61 -and [int]$thresholdAfterReset.Json.data.warning.red -eq 80) `
        "thresholds=$($thresholdAfterReset.Json.data.warning.yellow)/$($thresholdAfterReset.Json.data.warning.red)"

    $mapAfterReset = Invoke-Api -Method 'GET' -Path '/admin/map-config' -Token $token
    Add-Check 'baseline map after reset' ($mapAfterReset.Json.data.version -eq 'map-v1') `
        "map=$($mapAfterReset.Json.data.version)"
}

# ---------------- result file ----------------
$java = Resolve-Java
$javaLine = ''
if ($java) { $javaLine = ((Invoke-Native -FilePath $java -Arguments @('-version')).Output -split "`r?`n")[0] }
$nodeLine = ''
$node = Get-Command node.exe -ErrorAction SilentlyContinue
if ($node) { $nodeLine = (Invoke-Native -FilePath $node.Source -Arguments @('-v')).Output }
$mysql = Resolve-MysqlClient
$mysqlLine = ''
if ($mysql) { $mysqlLine = (Invoke-Native -FilePath $mysql -Arguments @('--version')).Output }
$dbInfo = $null
try { $dbInfo = Get-DbConfigFromEnvironment } catch { }

$failed = @($checks | Where-Object { -not $_.pass }).Count
$databaseText = ''
if ($dbInfo) { $databaseText = "$($dbInfo.Host):$($dbInfo.Port)/$($dbInfo.Database)" }
$result = [pscustomobject]@{
    generatedAt = (Get-Date).ToString('yyyy-MM-dd HH:mm:ss')
    mode        = $Mode
    baseUrl     = $BaseUrl
    profile     = $Profile
    database    = $databaseText
    environment = [pscustomobject]@{
        java          = $javaLine
        node          = $nodeLine
        mysqlClient   = $mysqlLine
        adminUsername = $AdminUser
    }
    summary     = [pscustomobject]@{
        total  = $checks.Count
        passed = $checks.Count - $failed
        failed = $failed
    }
    checks      = $checks
    notes       = $notes
    unexecuted  = @(
        'External hosting / cloud deployment',
        'HTTPS certificate and legal request domain configuration',
        'WeChat devtools and real-device run',
        'Production MySQL instance and backup policy',
        'Load balancer / reverse proxy in front of the backend',
        'Monitoring and alerting integration'
    )
}

$resultDir = Split-Path -Parent $ResultFile
if (-not (Test-Path -LiteralPath $resultDir)) { New-Item -ItemType Directory -Path $resultDir -Force | Out-Null }
[System.IO.File]::WriteAllText($ResultFile, ($result | ConvertTo-Json -Depth 10),
    (New-Object System.Text.UTF8Encoding($false)))
Write-Info ''
Write-Info "Result file: $ResultFile"
Write-Info "Checks: $($checks.Count - $failed)/$($checks.Count) passed."

if ($StopBackend) {
    $stop = Invoke-ChildScript 'stop.ps1' @('-Target', 'backend')
    Write-Info "Backend stop requested: exit=$($stop.ExitCode)"
}

if ($failed -gt 0) { exit 1 }
exit 0
