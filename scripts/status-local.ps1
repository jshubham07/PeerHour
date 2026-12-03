$ErrorActionPreference = "Stop"
Set-Location (Split-Path -Parent $PSScriptRoot)
docker compose ps
if ($LASTEXITCODE -ne 0) {
    throw "Docker Compose status could not be read."
}
