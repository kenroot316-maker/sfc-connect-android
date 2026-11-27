$ErrorActionPreference = "Stop"

$first = $env:FIRST_UPLOAD
$retry = $env:RETRY_UPLOAD
$label = if ([string]::IsNullOrWhiteSpace($env:ARTIFACT_LABEL)) { "APK" } else { $env:ARTIFACT_LABEL }

if ($first -ne "success" -and $retry -ne "success") {
    $localDirectory = $env:LOCAL_ARTIFACT_DIRECTORY
    if (-not [string]::IsNullOrWhiteSpace($localDirectory) -and
        (Test-Path -LiteralPath $localDirectory -PathType Container)) {
        $expectedFile = if ($label -eq "QA") {
            Join-Path $localDirectory "sfc-connect-qa-debug.apk"
        } else {
            Join-Path $localDirectory "sfc-connect-live-debug.apk"
        }

        if (-not (Test-Path -LiteralPath $expectedFile -PathType Leaf)) {
            throw "$label APK was not uploaded to GitHub and its verified local fallback is missing: $expectedFile"
        }

        $message = "$label APK GitHub artifact upload unavailable (initial: $first; retry: $retry). Verified APK retained locally at $expectedFile."
        Write-Warning $message
        if (-not [string]::IsNullOrWhiteSpace($env:GITHUB_STEP_SUMMARY)) {
            Add-Content -LiteralPath $env:GITHUB_STEP_SUMMARY -Value @(
                "### $label APK delivery",
                "",
                "GitHub artifact upload was unavailable, but the APK was retained on the self-hosted runner:",
                "",
                $expectedFile
            )
        }
        exit 0
    }

    throw "$label APK artifact upload failed (initial: $first; retry: $retry), and no local APK fallback was found."
}

Write-Host "$label APK artifact upload verified (initial: $first; retry: $retry)."
