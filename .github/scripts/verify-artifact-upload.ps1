$ErrorActionPreference = "Stop"

$first = $env:FIRST_UPLOAD
$retry = $env:RETRY_UPLOAD
$label = if ([string]::IsNullOrWhiteSpace($env:ARTIFACT_LABEL)) { "APK" } else { $env:ARTIFACT_LABEL }

$uploadFailed = ($first -ne "success" -and $retry -ne "success")
if ($uploadFailed) {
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
    $message = "$label APK was retained locally, but GitHub Actions artifact upload is unavailable (initial: $first; retry: $retry). SHA256: $hash"
    Write-Warning $message
    if (-not [string]::IsNullOrWhiteSpace($env:GITHUB_STEP_SUMMARY)) {
        Add-Content -LiteralPath $env:GITHUB_STEP_SUMMARY -Value @(
            "### $label APK: Actions artifact upload unavailable",
            "",
            "A verified local copy exists at:",
            "",
            $expectedFile,
            "",
            "SHA256: $hash",
            "",
            "The workflow will attempt the private draft-Release fallback."
        )
    }
} else {
    Write-Host "$label APK GitHub artifact upload verified (initial: $first; retry: $retry)."
}

if (-not [string]::IsNullOrWhiteSpace($env:GITHUB_OUTPUT)) {
    Add-Content -LiteralPath $env:GITHUB_OUTPUT -Value ("upload_failed=" + $uploadFailed.ToString().ToLowerInvariant())
}
