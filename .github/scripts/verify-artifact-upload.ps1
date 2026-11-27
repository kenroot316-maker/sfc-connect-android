$ErrorActionPreference = "Stop"

$first = $env:FIRST_UPLOAD
$retry = $env:RETRY_UPLOAD
$label = if ([string]::IsNullOrWhiteSpace($env:ARTIFACT_LABEL)) { "APK" } else { $env:ARTIFACT_LABEL }

if ($first -ne "success" -and $retry -ne "success") {
    $localDirectory = $env:LOCAL_ARTIFACT_DIRECTORY
    $expectedName = if ($label -eq "QA") {
        "sfc-connect-qa-debug.apk"
    } else {
        "sfc-connect-live-debug.apk"
    }
    $expectedFile = if ([string]::IsNullOrWhiteSpace($localDirectory)) {
        $null
    } else {
        Join-Path $localDirectory $expectedName
    }

    if ([string]::IsNullOrWhiteSpace($expectedFile) -or
        -not (Test-Path -LiteralPath $expectedFile -PathType Leaf)) {
        throw "$label APK GitHub artifact upload failed (initial: $first; retry: $retry), and its validated local fallback is missing."
    }

    $hash = (Get-FileHash -LiteralPath $expectedFile -Algorithm SHA256).Hash
    $message = "$label APK missing from GitHub Actions artifacts. The validated local copy remains at $expectedFile (SHA256 $hash)."
    Write-Warning $message
    if (-not [string]::IsNullOrWhiteSpace($env:GITHUB_STEP_SUMMARY)) {
        Add-Content -LiteralPath $env:GITHUB_STEP_SUMMARY -Value @(
            "### $label APK delivery: failed",
            "",
            "GitHub Actions artifact upload failed (initial: $first; retry: $retry).",
            "A validated local fallback exists on the self-hosted runner:",
            "",
            $expectedFile,
            "",
            "SHA256: $hash"
        )
    }
    throw "$label APK GitHub artifact upload is still blocked; local fallback is not a GitHub-downloadable artifact."
}

Write-Host "$label APK artifact upload verified (initial: $first; retry: $retry)."
