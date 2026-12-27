param(
    [switch]$Quiet
)

# Keep native-command stderr (e.g. pg_isready / psql probes) from aborting the script.
$ErrorActionPreference = 'Continue'
$projectRoot = Split-Path -Parent $PSScriptRoot
$dbDir = Join-Path $projectRoot '.localdb'
$dataDir = Join-Path $dbDir 'pgdata'
$logFile = Join-Path $dbDir 'postgres.log'
$port = 5433
$dbUser = 'campusone'
$dbPassword = 'campusone'
$dbName = 'campusone'

function Write-Status([string]$Message, [string]$Color = 'Gray') {
    if (-not $Quiet) { Write-Host $Message -ForegroundColor $Color }
}

function Find-PostgresBin {
    if ($env:PG_BIN -and (Test-Path (Join-Path $env:PG_BIN 'pg_ctl.exe'))) { return $env:PG_BIN }
    $roots = @('C:\Program Files\PostgreSQL', 'C:\Program Files (x86)\PostgreSQL')
    foreach ($root in $roots) {
        if (Test-Path $root) {
            $versions = Get-ChildItem $root -Directory | Sort-Object { [version]($_.Name -replace '[^0-9.]', '') } -Descending -ErrorAction SilentlyContinue
            foreach ($v in $versions) {
                $bin = Join-Path $v.FullName 'bin'
                if (Test-Path (Join-Path $bin 'pg_ctl.exe')) { return $bin }
            }
        }
    }
    $cmd = Get-Command pg_ctl.exe -ErrorAction SilentlyContinue
    if ($cmd) { return (Split-Path -Parent $cmd.Source) }
    return $null
}

$bin = Find-PostgresBin
if (-not $bin) {
    Write-Host 'PostgreSQL binaries were not found. Install PostgreSQL 14+ or set PG_BIN to its bin folder.' -ForegroundColor Red
    exit 1
}
$pgCtl = Join-Path $bin 'pg_ctl.exe'
$initDb = Join-Path $bin 'initdb.exe'
$psql = Join-Path $bin 'psql.exe'
$createdb = Join-Path $bin 'createdb.exe'
$pgIsReady = Join-Path $bin 'pg_isready.exe'

New-Item -ItemType Directory -Force -Path $dbDir | Out-Null

# 1. Create the isolated project-local cluster on first run.
if (-not (Test-Path (Join-Path $dataDir 'PG_VERSION'))) {
    Write-Status 'Initializing CampusOne local PostgreSQL cluster (first run, this takes a few seconds)...' 'Cyan'
    $pwFile = Join-Path $dbDir 'init-password.tmp'
    [System.IO.File]::WriteAllText($pwFile, $dbPassword, (New-Object System.Text.UTF8Encoding($false)))
    try {
        $initOutput = & $initDb -D $dataDir -U $dbUser "--pwfile=$pwFile" --auth=scram-sha-256 -E UTF8 --locale=C 2>&1 | Out-String
        if ($LASTEXITCODE -ne 0) {
            Write-Host "Could not initialize the local PostgreSQL cluster: $initOutput" -ForegroundColor Red
            exit 1
        }
    } finally {
        Remove-Item -Force -ErrorAction SilentlyContinue $pwFile
    }
}

# 2. Start the server if it is not already running.
$env:PGPASSWORD = $dbPassword
& $pgCtl -D $dataDir status *> $null
$running = ($LASTEXITCODE -eq 0)
if (-not $running) {
    Write-Status "Starting PostgreSQL on port $port..." 'Cyan'
    # IMPORTANT: launch pg_ctl through Start-Process with redirected file handles.
    # The postgres server started by pg_ctl inherits its parent's stdout/stderr handles,
    # so a PowerShell pipe or redirection would stay open forever (and block calling
    # scripts) even though pg_ctl itself has already exited.
    $pgCtlOut = Join-Path $dbDir 'pgctl-start.out'
    $pgCtlErr = Join-Path $dbDir 'pgctl-start.err'
    $argLine = "-D `"$dataDir`" -l `"$logFile`" -o `"-p $port`" -w start"
    $proc = Start-Process -FilePath $pgCtl -ArgumentList $argLine -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput $pgCtlOut -RedirectStandardError $pgCtlErr
    $null = $proc.Handle  # make sure the handle is cached before waiting
    $proc.WaitForExit()
    if ($proc.ExitCode -ne 0) {
        $detail = ''
        if (Test-Path $pgCtlErr) { $detail = Get-Content $pgCtlErr -Raw }
        Write-Host "Could not start PostgreSQL. See $logFile for details.`n$detail" -ForegroundColor Red
        exit 1
    }
}

# 3. Wait until the server accepts connections.
$ready = $false
for ($i = 0; $i -lt 20; $i++) {
    & $pgIsReady -h localhost -p $port -U $dbUser *> $null
    if ($LASTEXITCODE -eq 0) { $ready = $true; break }
    Start-Sleep -Milliseconds 500
}
if (-not $ready) {
    Write-Host "PostgreSQL did not become ready on port $port. See $logFile for details." -ForegroundColor Red
    exit 1
}

# 4. Make sure the application database exists.
$exists = (& $psql -h localhost -p $port -U $dbUser -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname = '$dbName'" 2>&1 | Out-String)
if ($exists -notmatch '(^|\s)1(\s|$)') {
    Write-Status "Creating database '$dbName'..." 'Cyan'
    & $createdb -h localhost -p $port -U $dbUser $dbName 2>&1 | Out-Null
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Could not create database '$dbName'. Check the local PostgreSQL log at $logFile." -ForegroundColor Red
        exit 1
    }
}

Write-Status "CampusOne PostgreSQL is ready on localhost:$port/$dbName" 'Green'
exit 0
