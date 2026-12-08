# Build a self-contained local/demo deployment package under dist\.
# This does not publish anything to an external service.
# Usage:
#   powershell -ExecutionPolicy Bypass -File .\scripts\build-package.ps1
#   powershell -ExecutionPolicy Bypass -File .\scripts\build-package.ps1 -SkipBuild

param(
    [switch]$SkipBuild
)

. (Join-Path $PSScriptRoot 'lib\common.ps1')

$ErrorActionPreference = 'Stop'
Initialize-RunDirs

$root = Get-ProjectRoot
$serverDir = Join-Path $root 'snow-valley-server'
$adminDir = Join-Path $root 'snow-valley-admin'
$miniDir = Join-Path $root 'snow-valley-miniprogram'
$dbDir = Join-Path $serverDir 'src\main\resources\db'
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$stagingRoot = Join-Path $root "dist\deploy\snow-valley-deploy-$stamp"
$zipPath = Join-Path $root "dist\snow-valley-deploy-$stamp.zip"

Write-Info '== Build Snow Valley deployment package =='

[void](Ensure-JavaHome)
$mvn = Resolve-Maven
$npm = Resolve-NpmCmd
if (-not $npm) { Write-Err 'npm.cmd not found.'; exit 2 }

$jar = $null
if (-not $SkipBuild) {
    if (-not $mvn) { Write-Err 'mvn not found. Set MVN_CMD or MAVEN_HOME.'; exit 2 }
    Write-Info 'Building backend jar (mvn -DskipTests package)...'
    Push-Location $serverDir
    try {
        $build = Invoke-Native -FilePath $mvn -Arguments @('-DskipTests', 'package')
        [System.IO.File]::WriteAllText((Join-Path $root '.run\logs\package-backend.log'), $build.Output,
            (New-Object System.Text.UTF8Encoding($false)))
        if ($build.ExitCode -ne 0) { Write-Err 'Backend build failed.'; exit 4 }
    } finally { Pop-Location }

    Write-Info 'Building admin static bundle (npm run build)...'
    Push-Location $adminDir
    try {
        if (-not (Test-Path -LiteralPath (Join-Path $adminDir 'node_modules'))) {
            $install = Invoke-Native -FilePath $npm -Arguments @('install', '--no-audit', '--no-fund')
            if ($install.ExitCode -ne 0) { Write-Err 'npm install failed.'; exit 4 }
        }
        $build = Invoke-Native -FilePath $npm -Arguments @('run', 'build')
        [System.IO.File]::WriteAllText((Join-Path $root '.run\logs\package-admin.log'), $build.Output,
            (New-Object System.Text.UTF8Encoding($false)))
        if ($build.ExitCode -ne 0) { Write-Err 'Admin build failed.'; exit 4 }
    } finally { Pop-Location }
}

$jar = Get-ChildItem -LiteralPath (Join-Path $serverDir 'target') -Filter 'snow-valley-server-*.jar' `
    -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -notmatch '\.original$' } |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1
if (-not $jar) { Write-Err 'Backend jar not found. Run without -SkipBuild first.'; exit 4 }

$adminIndex = Join-Path $adminDir 'dist\index.html'
if (-not (Test-Path -LiteralPath $adminIndex)) {
    Write-Err 'Admin dist\index.html not found. Run without -SkipBuild first.'
    exit 4
}

New-Item -ItemType Directory -Path $stagingRoot -Force | Out-Null
foreach ($dir in @('server', 'admin', 'miniprogram', 'db\migration', 'scripts\lib', 'env', 'docs')) {
    New-Item -ItemType Directory -Path (Join-Path $stagingRoot $dir) -Force | Out-Null
}

Copy-Item -LiteralPath $jar.FullName -Destination (Join-Path $stagingRoot 'server\snow-valley-server.jar')
Copy-Item -Path (Join-Path $adminDir 'dist\*') -Destination (Join-Path $stagingRoot 'admin') -Recurse -Force
Copy-Item -Path (Join-Path $miniDir '*') -Destination (Join-Path $stagingRoot 'miniprogram') -Recurse -Force
$privateConfig = Join-Path $stagingRoot 'miniprogram\project.private.config.json'
if (Test-Path -LiteralPath $privateConfig) { Remove-Item -LiteralPath $privateConfig -Force }

foreach ($file in @('schema.sql', 'data.sql', 'reset-demo.sql')) {
    Copy-Item -LiteralPath (Join-Path $dbDir $file) -Destination (Join-Path $stagingRoot "db\$file")
}
Copy-Item -Path (Join-Path $dbDir 'migration\*') -Destination (Join-Path $stagingRoot 'db\migration') -Recurse -Force

foreach ($script in @('check-env.ps1', 'db-init.ps1', 'db-migrate.ps1', 'start-backend.ps1',
        'start-admin.ps1', 'stop.ps1', 'reset-demo.ps1', 'verify-deployment.ps1',
        'build-package.ps1', 'step26-rehearsal.mjs')) {
    Copy-Item -LiteralPath (Join-Path $root "scripts\$script") -Destination (Join-Path $stagingRoot "scripts\$script")
}
Copy-Item -LiteralPath (Join-Path $root 'scripts\lib\common.ps1') -Destination (Join-Path $stagingRoot 'scripts\lib\common.ps1')

Copy-Item -LiteralPath (Join-Path $root 'deploy\env\demo.env.example') -Destination (Join-Path $stagingRoot 'env\demo.env.example')
Copy-Item -LiteralPath (Join-Path $root 'deploy\env\prod.env.example') -Destination (Join-Path $stagingRoot 'env\prod.env.example')

foreach ($doc in @('deployment.md', 'versions.md', 'demo-data.md', 'database-dictionary.md', 'auth.md',
        'openapi.yaml', 'route-graph.md', 'metrics-dictionary.md', 'traceability.csv',
        'integration-report-step23.md', 'test-report-step24.md',
        'step24-functional-results.json', 'step24-performance.json', 'step25-results.json',
        'demo-script.md', 'acceptance-checklist.md', 'user-manual.md', 'technical-notes.md',
        'known-limitations.md', 'delivery-index.md', 'step26-rehearsal.md',
        'step26-rehearsal-run1.json', 'step26-rehearsal-run2.json', 'step26-rehearsal-run3.json')) {
    $source = Join-Path $root "docs\$doc"
    if (Test-Path -LiteralPath $source) {
        Copy-Item -LiteralPath $source -Destination (Join-Path $stagingRoot "docs\$doc")
    }
}
if (Test-Path -LiteralPath (Join-Path $root 'README.md')) {
    Copy-Item -LiteralPath (Join-Path $root 'README.md') -Destination (Join-Path $stagingRoot 'README.md')
}

$java = Resolve-Java
$javaLine = ''
if ($java) { $javaLine = ((Invoke-Native -FilePath $java -Arguments @('-version')).Output -split "`r?`n")[0] }
$nodeLine = ''
$node = Get-Command node.exe -ErrorAction SilentlyContinue
if ($node) { $nodeLine = (Invoke-Native -FilePath $node.Source -Arguments @('-v')).Output }
$commit = ''
$git = Get-Command git.exe -ErrorAction SilentlyContinue
if ($git -and (Test-Path -LiteralPath (Join-Path $root '.git'))) {
    $commit = (Invoke-Native -FilePath $git.Source -Arguments @('-C', $root, 'rev-parse', '--short', 'HEAD')).Output
}

$manifest = @()
$manifest += 'Snow Valley deployment package'
$manifest += "Built at: $((Get-Date).ToString('yyyy-MM-dd HH:mm:ss'))"
$manifest += 'STATUS: packaged for local/demo deployment only; NOT published to any external service.'
$manifest += "Backend jar: $($jar.Name)"
$manifest += "Java: $javaLine"
$manifest += "Node: $nodeLine"
$manifest += "Git commit: $commit"
$manifest += ''
$manifest += 'Contents:'
Get-ChildItem -LiteralPath $stagingRoot -Recurse -File | ForEach-Object {
    $relative = $_.FullName.Substring($stagingRoot.Length + 1)
    $manifest += ("  {0}  {1} bytes" -f $relative, $_.Length)
}
[System.IO.File]::WriteAllText((Join-Path $stagingRoot 'MANIFEST.txt'), ($manifest -join "`r`n"),
    (New-Object System.Text.UTF8Encoding($false)))

if (Test-Path -LiteralPath $zipPath) { Remove-Item -LiteralPath $zipPath -Force }
Compress-Archive -Path (Join-Path $stagingRoot '*') -DestinationPath $zipPath -CompressionLevel Optimal
$zipSize = (Get-Item -LiteralPath $zipPath).Length

Write-Ok "Package directory: $stagingRoot"
Write-Ok "Package zip: $zipPath ($([math]::Round($zipSize / 1MB, 2)) MB)"
Write-Info 'Reminder: this package is not deployed; follow docs\deployment.md for local/demo startup.'
exit 0
