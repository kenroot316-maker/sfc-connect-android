$ErrorActionPreference = "Stop"

$first = $env:FIRST_UPLOAD
$retry = $env:RETRY_UPLOAD
$label = if ([string]::IsNullOrWhiteSpace($env:ARTIFACT_LABEL)) { "APK" } else { $env:ARTIFACT_LABEL }

if ($first -ne "success" -and $retry -ne "success") {
    Write-Error "$label APK artifact upload failed on the initial attempt and retry."
    exit 1
}

Write-Host "$label APK artifact upload verified (initial: $first; retry: $retry)."
