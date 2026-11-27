$ErrorActionPreference = "Stop"

if ([string]::IsNullOrWhiteSpace($env:GITHUB_WORKSPACE)) {
    throw "GITHUB_WORKSPACE is missing; cannot locate the self-hosted runner workspace."
}
if ([string]::IsNullOrWhiteSpace($env:GITHUB_RUN_ID)) {
    throw "GITHUB_RUN_ID is missing; refusing to create an untraceable APK archive."
}

# GITHUB_WORKSPACE is normally <runner-work>\<repo>\<repo>. Store the APKs
# beside the checkout, not inside it, so a later checkout cleanup cannot remove
# the only local copy when GitHub artifact storage is unavailable.
$repositoryWorkDirectory = Split-Path -Parent $env:GITHUB_WORKSPACE
$runnerWorkRoot = Split-Path -Parent $repositoryWorkDirectory
if ([string]::IsNullOrWhiteSpace($runnerWorkRoot) -or -not (Test-Path $runnerWorkRoot -PathType Container)) {
    throw "Unable to resolve the persistent runner work directory from $($env:GITHUB_WORKSPACE)."
}

$archiveRoot = Join-Path $runnerWorkRoot "sfc-connect-apk-archive"
$attempt = if ([string]::IsNullOrWhiteSpace($env:GITHUB_RUN_ATTEMPT)) { "1" } else { $env:GITHUB_RUN_ATTEMPT }
$archiveDirectory = Join-Path $archiveRoot ("run-{0}-attempt-{1}" -f $env:GITHUB_RUN_ID, $attempt)

$qaSource = Join-Path $env:GITHUB_WORKSPACE "app\build\outputs\apk\qa\debug"
$liveSource = Join-Path $env:GITHUB_WORKSPACE "app\build\outputs\apk\live\debug"
$qaFiles = @(Get-ChildItem -LiteralPath $qaSource -Filter "*.apk" -File -ErrorAction Stop)
$liveFiles = @(Get-ChildItem -LiteralPath $liveSource -Filter "*.apk" -File -ErrorAction Stop)

if ($qaFiles.Count -ne 1) {
    throw "Expected exactly one QA APK in $qaSource, found $($qaFiles.Count)."
}
if ($liveFiles.Count -ne 1) {
    throw "Expected exactly one Live APK in $liveSource, found $($liveFiles.Count)."
}

New-Item -ItemType Directory -Path $archiveDirectory -Force | Out-Null
$qaDestination = Join-Path $archiveDirectory "sfc-connect-qa-debug.apk"
$liveDestination = Join-Path $archiveDirectory "sfc-connect-live-debug.apk"
Copy-Item -LiteralPath $qaFiles[0].FullName -Destination $qaDestination -Force
Copy-Item -LiteralPath $liveFiles[0].FullName -Destination $liveDestination -Force

$manifest = @(
    "SFC Connect local QA/Live APK archive",
    "GitHub repository: $($env:GITHUB_REPOSITORY)",
    "Workflow run: $($env:GITHUB_RUN_ID)",
    "Run attempt: $attempt",
    "Commit: $($env:GITHUB_SHA)",
    "Created (UTC): $([DateTime]::UtcNow.ToString('o'))",
    "",
    "Files:"
)
foreach ($path in @($qaDestination, $liveDestination)) {
    $file = Get-Item -LiteralPath $path
    $hash = (Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash
    $manifest += ("{0} | {1:N0} bytes | SHA256 {2}" -f $file.Name, $file.Length, $hash)
}
Set-Content -LiteralPath (Join-Path $archiveDirectory "MANIFEST.txt") -Value $manifest -Encoding UTF8

if (-not [string]::IsNullOrWhiteSpace($env:GITHUB_OUTPUT)) {
    Add-Content -LiteralPath $env:GITHUB_OUTPUT -Value "directory=$archiveDirectory"
}
if (-not [string]::IsNullOrWhiteSpace($env:GITHUB_STEP_SUMMARY)) {
    Add-Content -LiteralPath $env:GITHUB_STEP_SUMMARY -Value @(
        "## Local APK retention",
        "",
        "Both verified APKs were copied to the persistent self-hosted runner workspace:",
        "",
        "$archiveDirectory",
        "",
        "The directory is outside the checkout and is retained independently of GitHub Actions artifact storage."
    )
}

Write-Host "Verified QA and Live APKs copied to persistent runner storage:"
Write-Host $archiveDirectory
Get-ChildItem -LiteralPath $archiveDirectory -File | Select-Object Name, Length | Format-Table -AutoSize
