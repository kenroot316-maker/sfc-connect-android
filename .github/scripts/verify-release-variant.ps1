$ErrorActionPreference = "Stop"

$apkDirectory = Join-Path $env:GITHUB_WORKSPACE "app\build\outputs\apk\live\release"
$aabDirectory = Join-Path $env:GITHUB_WORKSPACE "app\build\outputs\bundle\liveRelease"
$apks = @(Get-ChildItem -LiteralPath $apkDirectory -Filter "*.apk" -File -ErrorAction Stop)
$aabs = @(Get-ChildItem -LiteralPath $aabDirectory -Filter "*.aab" -File -ErrorAction Stop)

if ($apks.Count -ne 1) {
    throw "Expected exactly one minified Live release APK in $apkDirectory; found $($apks.Count)."
}
if ($aabs.Count -ne 1) {
    throw "Expected exactly one Live release App Bundle in $aabDirectory; found $($aabs.Count)."
}
foreach ($file in @($apks[0], $aabs[0])) {
    if ($file.Length -lt 1MB) {
        throw "Release output is unexpectedly small ($($file.Length) bytes): $($file.FullName)"
    }
}

$jar = Get-Command jar.exe -ErrorAction Stop
$apkEntries = @(& $jar.Source tf $apks[0].FullName)
if ($LASTEXITCODE -ne 0 -or $apkEntries -notcontains "AndroidManifest.xml" -or $apkEntries -notcontains "classes.dex") {
    throw "Live release APK archive validation failed."
}
$aabEntries = @(& $jar.Source tf $aabs[0].FullName)
if ($LASTEXITCODE -ne 0 -or
    $aabEntries -notcontains "BundleConfig.pb" -or
    $aabEntries -notcontains "base/manifest/AndroidManifest.xml" -or
    -not ($aabEntries | Where-Object { $_ -match "^base/dex/classes(\d+)?\.dex$" })) {
    throw "Live release App Bundle archive validation failed."
}

Write-Host "Minified Live release variant compiled and both archives passed structural validation."
Write-Host ("APK: {0} ({1:N0} bytes)" -f $apks[0].FullName, $apks[0].Length)
Write-Host ("AAB: {0} ({1:N0} bytes)" -f $aabs[0].FullName, $aabs[0].Length)
Write-Warning "This CI validation build is not a production-signed release. The manual release workflow requires the dedicated upload keystore secrets."
