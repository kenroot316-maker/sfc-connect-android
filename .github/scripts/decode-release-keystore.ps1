$ErrorActionPreference = "Stop"

if ([string]::IsNullOrWhiteSpace($env:ANDROID_KEYSTORE_BASE64)) {
    throw "Missing required repository secret: ANDROID_KEYSTORE_BASE64"
}
foreach ($name in @("ANDROID_KEYSTORE_PASSWORD", "ANDROID_KEY_ALIAS", "ANDROID_KEY_PASSWORD")) {
    if ([string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($name))) {
        throw "Missing required repository secret: $name"
    }
}

try {
    $bytes = [Convert]::FromBase64String($env:ANDROID_KEYSTORE_BASE64)
} catch {
    throw "ANDROID_KEYSTORE_BASE64 is not valid Base64."
}
if ($bytes.Length -lt 1024) {
    throw "Decoded Android upload keystore is unexpectedly small; refusing to build."
}

$keystorePath = Join-Path $env:RUNNER_TEMP "sfc-connect-upload-keystore.jks"
[System.IO.File]::WriteAllBytes($keystorePath, $bytes)
if (-not (Test-Path -LiteralPath $keystorePath -PathType Leaf)) {
    throw "The Android upload keystore could not be written to the runner temp directory."
}

# Only the temporary file path is persisted to the job environment. Never print
# the Base64 secret, keystore contents, alias password, or key password.
Add-Content -LiteralPath $env:GITHUB_ENV -Value "ANDROID_KEYSTORE_PATH=$keystorePath"
Write-Host "Android upload keystore decoded into the ephemeral runner temp directory."
