$ErrorActionPreference = "Stop"

$apkDirectory = Join-Path $env:GITHUB_WORKSPACE "app\build\outputs\apk\live\release"
$aabDirectory = Join-Path $env:GITHUB_WORKSPACE "app\build\outputs\bundle\liveRelease"
$apks = @(Get-ChildItem -LiteralPath $apkDirectory -Filter "*.apk" -File -ErrorAction Stop)
$aabs = @(Get-ChildItem -LiteralPath $aabDirectory -Filter "*.aab" -File -ErrorAction Stop)

if ($apks.Count -ne 1) {
    throw "Expected exactly one production Live APK; found $($apks.Count)."
}
if ($aabs.Count -ne 1) {
    throw "Expected exactly one production Live App Bundle; found $($aabs.Count)."
}
if ([string]::IsNullOrWhiteSpace($env:ANDROID_KEYSTORE_PATH) -or
    -not (Test-Path -LiteralPath $env:ANDROID_KEYSTORE_PATH -PathType Leaf)) {
    throw "The upload keystore path was not made available to Gradle."
}

$buildTools = Join-Path $env:ANDROID_HOME "build-tools"
$apksigner = Get-ChildItem -LiteralPath $buildTools -Filter "apksigner.bat" -Recurse -File |
    Sort-Object { [version]($_.Directory.Name -replace "-.*$", "") } |
    Select-Object -Last 1
if ($null -eq $apksigner) {
    throw "Android apksigner was not found under $buildTools."
}

$apkVerification = (& $apksigner.FullName verify --verbose --print-certs $apks[0].FullName 2>&1 | Out-String)
if ($LASTEXITCODE -ne 0) {
    throw "The production APK signature verification failed: $apkVerification"
}
if ($apkVerification -notmatch "Verified using") {
    throw "apksigner did not report a verified APK signing scheme."
}

$jarsigner = Get-Command jarsigner.exe -ErrorAction Stop
$aabVerification = (& $jarsigner.Source -verify $aabs[0].FullName 2>&1 | Out-String)
if ($LASTEXITCODE -ne 0 -or $aabVerification -notmatch "jar verified") {
    throw "The production App Bundle signature verification failed: $aabVerification"
}

foreach ($file in @($apks[0], $aabs[0])) {
    if ($file.Length -lt 1MB) {
        throw "Production release output is unexpectedly small ($($file.Length) bytes): $($file.FullName)"
    }
}

Write-Host "Production Live APK and App Bundle signatures verified successfully."
Write-Host ("APK: {0} ({1:N0} bytes)" -f $apks[0].FullName, $apks[0].Length)
Write-Host ("AAB: {0} ({1:N0} bytes)" -f $aabs[0].FullName, $aabs[0].Length)
