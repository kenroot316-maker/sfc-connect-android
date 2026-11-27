$ErrorActionPreference = "Stop"

if ([string]::IsNullOrWhiteSpace($env:GITHUB_WORKSPACE) -or
    [string]::IsNullOrWhiteSpace($env:GITHUB_RUN_ID)) {
    throw "GitHub Actions workspace/run metadata is missing."
}

$repositoryWorkDirectory = Split-Path -Parent $env:GITHUB_WORKSPACE
$runnerWorkRoot = Split-Path -Parent $repositoryWorkDirectory
if ([string]::IsNullOrWhiteSpace($runnerWorkRoot) -or
    -not (Test-Path -LiteralPath $runnerWorkRoot -PathType Container)) {
    throw "Unable to resolve the persistent self-hosted runner work directory."
}

$archiveRoot = Join-Path $runnerWorkRoot "sfc-connect-release-archive"
$attempt = if ([string]::IsNullOrWhiteSpace($env:GITHUB_RUN_ATTEMPT)) { "1" } else { $env:GITHUB_RUN_ATTEMPT }
$archiveDirectory = Join-Path $archiveRoot ("run-{0}-attempt-{1}" -f $env:GITHUB_RUN_ID, $attempt)
$apkDirectory = Join-Path $env:GITHUB_WORKSPACE "app\build\outputs\apk\live\release"
$aabDirectory = Join-Path $env:GITHUB_WORKSPACE "app\build\outputs\bundle\liveRelease"

$apks = @(Get-ChildItem -LiteralPath $apkDirectory -Filter "*.apk" -File -ErrorAction Stop)
$aabs = @(Get-ChildItem -LiteralPath $aabDirectory -Filter "*.aab" -File -ErrorAction Stop)
if ($apks.Count -ne 1 -or $aabs.Count -ne 1) {
    throw "Expected one signed Live APK and one signed AAB before local retention."
}

New-Item -ItemType Directory -Path $archiveDirectory -Force | Out-Null
$apkDestination = Join-Path $archiveDirectory $apks[0].Name
$aabDestination = Join-Path $archiveDirectory $aabs[0].Name
Copy-Item -LiteralPath $apks[0].FullName -Destination $apkDestination -Force
Copy-Item -LiteralPath $aabs[0].FullName -Destination $aabDestination -Force

$manifest = @(
    "SFC Connect signed Live release archive",
    "GitHub repository: $($env:GITHUB_REPOSITORY)",
    "Workflow run: $($env:GITHUB_RUN_ID)",
    "Run attempt: $attempt",
    "Commit: $($env:GITHUB_SHA)",
    "Version code: $($env:APP_VERSION_CODE)",
    "Version name: $($env:APP_VERSION_NAME)",
    "Created (UTC): $([DateTime]::UtcNow.ToString('o'))",
    "",
    "Files:"
)
foreach ($path in @($apkDestination, $aabDestination)) {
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
        "## Signed release retained locally",
        "",
        "Both signature-verified Live release files were copied outside the checkout:",
        "",
        $archiveDirectory,
        "",
        "The archive includes a SHA-256 manifest. Treat this directory as sensitive release output."
    )
}
Write-Host "Signed Live release files retained at $archiveDirectory"
Get-ChildItem -LiteralPath $archiveDirectory -File | Select-Object Name, Length | Format-Table -AutoSize
