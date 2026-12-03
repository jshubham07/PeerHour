$ErrorActionPreference = "Stop"
$baseUrl = "http://localhost:8080"
$gatewayInstances = [System.Collections.Generic.HashSet[string]]::new()

for ($i = 0; $i -lt 20; $i++) {
    $response = Invoke-WebRequest -Uri "$baseUrl/" -Method Get
    if ($response.StatusCode -ne 200) {
        throw "Landing page returned HTTP $($response.StatusCode)."
    }
    $gateway = $response.Headers["X-PeerHour-Gateway"]
    if ($gateway) {
        [void]$gatewayInstances.Add([string]$gateway)
    }
}

if ($gatewayInstances.Count -lt 2) {
    throw "The requests did not reach both gateway instances. Observed: $($gatewayInstances -join ', ')"
}

Write-Host "The public URL served the landing page through $($gatewayInstances.Count) gateway upstreams: $($gatewayInstances -join ', ')"
