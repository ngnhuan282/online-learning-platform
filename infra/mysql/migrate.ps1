[CmdletBinding()]
param(
    [string]$ProjectName,
    [string]$EnvFile
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$composeFile = Join-Path $root 'compose.yaml'
if (-not $EnvFile) { $EnvFile = Join-Path $root '.env' }
if (-not (Test-Path -LiteralPath $EnvFile -PathType Leaf)) {
    throw "Environment file not found: $EnvFile. Prepare .env from .env.example."
}
$EnvFile = (Resolve-Path -LiteralPath $EnvFile).Path
$composeArgs = @('compose', '--project-directory', $root, '--file', $composeFile, '--env-file', $EnvFile,
    '--profile', 'backend')
if ($ProjectName) { $composeArgs += @('--project-name', $ProjectName) }

$dbServices = @('auth', 'course', 'learning', 'payment', 'ai')
$databases = @($dbServices | ForEach-Object { "${_}_db" })
$backendServices = @($dbServices | ForEach-Object { "$_-service" }) + 'api-gateway'
$mysqlCommand = 'export MYSQL_PWD=$MYSQL_ROOT_PASSWORD; exec mysql --protocol=socket --default-character-set=utf8mb4 --batch --skip-column-names -uroot'

function Invoke-LocalCompose {
    & docker @composeArgs @args
    if ($LASTEXITCODE -ne 0) { throw "Docker Compose command failed: $($args[0])." }
}

$previousSeedOnInit = $env:MYSQL_SEED_ON_INIT
$lockDirectory = Join-Path $root '.tmp'
[IO.Directory]::CreateDirectory($lockDirectory) | Out-Null
$lock = [IO.File]::Open(
    (Join-Path $lockDirectory 'local-db.lock'), [IO.FileMode]::OpenOrCreate,
    [IO.FileAccess]::Write, [IO.FileShare]::None
)
try {
    $endpoint = $env:DOCKER_HOST
    if ($env:DOCKER_CONTEXT -or -not $endpoint) {
        $dockerContext = & docker context inspect --format '{{ json .Endpoints.docker }}'
        if ($LASTEXITCODE -ne 0) { throw 'Could not identify the Docker context.' }
        $endpoint = ($dockerContext | ConvertFrom-Json).Host
    }
    if ($endpoint -notmatch '^(npipe|unix)://') {
        throw 'This script resets databases only on a local Docker engine. Select a local Docker context.'
    }

    $env:MYSQL_SEED_ON_INIT = 'false'
    $resolvedProject = (Invoke-LocalCompose config --format json | ConvertFrom-Json).name
    if ($resolvedProject -eq 'sgsphere-production') {
        throw 'Use the deployment tooling for the sgsphere-production Compose project.'
    }
    $mysqlId = Invoke-LocalCompose ps --all --quiet mysql
    if ($mysqlId) {
        $labels = & docker inspect --format '{{ json .Config.Labels }}' $mysqlId
        if ($LASTEXITCODE -ne 0) { throw 'Could not identify the MySQL container.' }
        $configFiles = ($labels | ConvertFrom-Json).'com.docker.compose.project.config_files'
        if (-not $configFiles -or
            $configFiles.Replace('\', '/') -ne $composeFile.Replace('\', '/')) {
            throw 'The MySQL container was created with a different Compose configuration. Use the local compose.yaml stack.'
        }
    }

    Write-Host '[1/3] Building backend images and waiting for MySQL.'
    Invoke-LocalCompose build @backendServices
    Invoke-LocalCompose up -d --wait --wait-timeout 300 mysql

    Write-Host '[2/3] Preparing databases and running Flyway.'
    Invoke-LocalCompose exec -T mysql bash /docker-entrypoint-initdb.d/02-users.sh
    Invoke-LocalCompose exec -T mysql test -f /seed/seed-data.sql

    # MySQL's initializer creates empty schemas even on a fresh volume.
    $schemaNames = ($databases | ForEach-Object { "'$_'" }) -join ', '
    $schemaCheck = "SELECT EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema IN ($schemaNames));"
    $hasApplicationTables = $schemaCheck | & docker @composeArgs exec -T mysql sh -ec $mysqlCommand
    if ($LASTEXITCODE -ne 0 -or $hasApplicationTables -notin @('0', '1')) {
        throw 'Could not determine whether the local databases already contain tables.'
    }
    $schemaSql = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'init.sql') -Raw
    if ($hasApplicationTables -eq '1') {
        Write-Host "Existing application tables found. Deleting all data in: $($databases -join ', ')."
        Invoke-LocalCompose stop @backendServices
        $drops = $databases | ForEach-Object { "DROP DATABASE IF EXISTS $_;" }
        $schemaSql = ($drops -join "`n") + "`n" + $schemaSql
    } else {
        Write-Host 'No application tables found. Initializing the databases.'
    }
    $schemaSql | & docker @composeArgs exec -T mysql sh -ec $mysqlCommand
    if ($LASTEXITCODE -ne 0) { throw 'Could not prepare the application databases.' }
    Invoke-LocalCompose up -d --wait --wait-timeout 300 @backendServices

    Write-Host '[3/3] Loading demo data.'
    Invoke-LocalCompose exec -T mysql sh -ec "$mysqlCommand < /seed/seed-data.sql"
} finally {
    $env:MYSQL_SEED_ON_INIT = $previousSeedOnInit
    $lock.Dispose()
}
