<#
MCBH-80 (DEV-05): load or reset the demo data.

  .\backend\scripts\demo-seed.ps1                 # local Docker database (docker compose up postgres)
  .\backend\scripts\demo-seed.ps1 -Target remote  # the database in DATABASE_URL (Supabase), through Docker

It reads the demo accounts from backend/scripts/demo-accounts.env (copy demo-accounts.env.example).
That file is git-ignored: Auth0 IDs and the Supabase URL stay on your computer.
Safe to run again: it resets the demo rows and never duplicates them. See docs/operations/demo-data.md.
#>
param(
    [ValidateSet('local', 'remote')]
    [string]$Target = 'local'
)

$ErrorActionPreference = 'Stop'
$scripts = $PSScriptRoot
$envFile = Join-Path $scripts 'demo-accounts.env'
if (-not (Test-Path $envFile)) {
    throw "Missing $envFile. Copy demo-accounts.env.example to demo-accounts.env and fill it in."
}

$values = @{}
foreach ($line in Get-Content $envFile) {
    if ($line -match '^\s*([A-Z0-9_]+)\s*=\s*(.*?)\s*$') { $values[$Matches[1]] = $Matches[2] }
}
foreach ($key in 'CUSTOMER_AUTH0_ID', 'CUSTOMER_EMAIL', 'BARBER_AUTH0_ID', 'BARBER_EMAIL') {
    if (-not $values[$key]) { throw "$key is empty in $envFile" }
}

$psqlVariables = @(
    '-v', "customer_auth0_id=$($values.CUSTOMER_AUTH0_ID)",
    '-v', "customer_email=$($values.CUSTOMER_EMAIL)",
    '-v', "barber_auth0_id=$($values.BARBER_AUTH0_ID)",
    '-v', "barber_email=$($values.BARBER_EMAIL)"
)

# Windows PowerShell pipes text to programs as ASCII unless told otherwise.
$OutputEncoding = [System.Text.UTF8Encoding]::new($false)
$sql = Get-Content -Raw (Join-Path $scripts 'demo-seed.sql')

# docker compose finds the project from the repository root.
Push-Location (Resolve-Path (Join-Path $scripts '..\..'))
try {
    if ($Target -eq 'local') {
        $sql | docker compose exec -T postgres psql -U barberhub -d barberhub @psqlVariables
    } else {
        if (-not $values.DATABASE_URL) { throw "DATABASE_URL is empty in $envFile" }
        # psql comes from the postgres image, so there is nothing to install on Windows.
        $sql | docker run --rm -i postgres:16-alpine psql $values.DATABASE_URL @psqlVariables
    }
    if ($LASTEXITCODE -ne 0) { throw "The demo seed failed (psql exit code $LASTEXITCODE). Nothing was changed." }
} finally {
    Pop-Location
}
Write-Host 'Demo data is ready.' -ForegroundColor Green