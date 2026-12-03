$ErrorActionPreference = "Stop"
Set-Location (Split-Path -Parent $PSScriptRoot)
docker --context default compose down
if ($LASTEXITCODE -ne 0) {
    throw "Docker Compose could not stop PeerHour cleanly."
}
