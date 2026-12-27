$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$dataDir = Join-Path $projectRoot '.localdb\pgdata'

function Find-PostgresBin {
    if ($env:PG_BIN -and (Test-Path (Join-Path $env:PG_BIN 'pg_ctl.exe'))) { return $env:PG_BIN }
    foreach ($root in @('C:\Program Files\PostgreSQL', 'C:\Program Files (x86)\PostgreSQL')) {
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

if (-not (Test-Path (Join-Path $dataDir 'PG_VERSION'))) {
    Write-Host 'No CampusOne local database cluster exists yet.' -ForegroundColor Yellow
    exit 0
}
$bin = Find-PostgresBin
if (-not $bin) {
    Write-Host 'PostgreSQL binaries were not found.' -ForegroundColor Red
    exit 1
}
& (Join-Path $bin 'pg_ctl.exe') -D $dataDir -m fast -w stop
if ($LASTEXITCODE -eq 0) {
    Write-Host 'CampusOne PostgreSQL stopped.' -ForegroundColor Green
}
