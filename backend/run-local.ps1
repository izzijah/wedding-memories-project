# Loads ../.env into the current process, then starts the backend.
# The .env file is gitignored and holds the database credentials.
$ErrorActionPreference = 'Stop'

$repoRoot = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $repoRoot '.env'

if (-not (Test-Path $envFile)) {
    Write-Error "Missing .env at $envFile - copy the values from the README and try again."
}

Get-Content $envFile | ForEach-Object {
    if ($_ -match '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*?)\s*$') {
        [Environment]::SetEnvironmentVariable($matches[1], $matches[2].Trim('"'), 'Process')
    }
}

Push-Location $PSScriptRoot
try {
    & mvn spring-boot:run
} finally {
    Pop-Location
}
