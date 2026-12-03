$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$secretDirectory = Join-Path $projectRoot ".local-secrets"
$privateKeyPath = Join-Path $secretDirectory "jwt-private.pem"
$publicKeyPath = Join-Path $secretDirectory "jwt-public.pem"
$otpPepperPath = Join-Path $secretDirectory "otp-hash-pepper.txt"

New-Item -ItemType Directory -Path $secretDirectory -Force | Out-Null
$utf8 = [System.Text.UTF8Encoding]::new($false)
if (-not (Test-Path -LiteralPath $otpPepperPath)) {
    $pepperBytes = [byte[]]::new(32)
    [System.Security.Cryptography.RandomNumberGenerator]::Fill($pepperBytes)
    $pepperTemporaryPath = "$otpPepperPath.tmp"
    [System.IO.File]::WriteAllText($pepperTemporaryPath, [Convert]::ToBase64String($pepperBytes), $utf8)
    [System.IO.File]::Move($pepperTemporaryPath, $otpPepperPath)
}
$privateExists = Test-Path -LiteralPath $privateKeyPath
$publicExists = Test-Path -LiteralPath $publicKeyPath
if ($privateExists -and $publicExists) {
    Write-Host "Local PeerHour JWT key pair already exists."
    return
}
if ($privateExists -or $publicExists) {
    throw "Only one local JWT key file exists. Restore the matching file or remove both files before generating a new pair."
}

$rsa = [System.Security.Cryptography.RSA]::Create(3072)
$privateTemporaryPath = "$privateKeyPath.tmp"
$publicTemporaryPath = "$publicKeyPath.tmp"

function ConvertTo-Pem {
    param([byte[]] $Bytes, [string] $Label)
    $body = [Convert]::ToBase64String($Bytes, [Base64FormattingOptions]::InsertLineBreaks)
    return "-----BEGIN $Label-----`r`n$body`r`n-----END $Label-----`r`n"
}

try {
    [System.IO.File]::WriteAllText(
        $privateTemporaryPath,
        (ConvertTo-Pem -Bytes $rsa.ExportPkcs8PrivateKey() -Label "PRIVATE KEY"),
        $utf8)
    [System.IO.File]::WriteAllText(
        $publicTemporaryPath,
        (ConvertTo-Pem -Bytes $rsa.ExportSubjectPublicKeyInfo() -Label "PUBLIC KEY"),
        $utf8)
    [System.IO.File]::Move($privateTemporaryPath, $privateKeyPath)
    [System.IO.File]::Move($publicTemporaryPath, $publicKeyPath)
} catch {
    Remove-Item -LiteralPath $privateTemporaryPath, $publicTemporaryPath -Force -ErrorAction SilentlyContinue
    if ((Test-Path -LiteralPath $privateKeyPath) -and -not (Test-Path -LiteralPath $publicKeyPath)) {
        Remove-Item -LiteralPath $privateKeyPath -Force
    }
    throw
} finally {
    $rsa.Dispose()
}

Write-Host "Generated local RSA signing keys under .local-secrets. The private key is mounted only into Auth Service."
