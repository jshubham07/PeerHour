$ErrorActionPreference = "Stop"
Set-Location (Split-Path -Parent $PSScriptRoot)

if (-not (Test-Path -LiteralPath ".env")) {
    Write-Host "No .env found; starting with local defaults and provider integrations disabled."
}

& (Join-Path $PSScriptRoot "generate-local-secrets.ps1")
if (-not (Test-Path -LiteralPath ".local-secrets/jwt-private.pem") -or
    -not (Test-Path -LiteralPath ".local-secrets/jwt-public.pem")) {
    throw "Local JWT key generation failed; Docker Compose was not started."
}

& (Join-Path (Split-Path -Parent $PSScriptRoot) "mvnw.cmd") -B -ntp verify
if ($LASTEXITCODE -ne 0) {
    throw "The Maven verification failed; Docker Compose was not started."
}

docker --context default compose up -d --build
if ($LASTEXITCODE -ne 0) {
    throw "Docker Compose failed to start PeerHour."
}
docker --context default compose ps
