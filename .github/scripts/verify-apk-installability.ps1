$ErrorActionPreference = "Stop"

$sdk = $env:ANDROID_HOME
if ([string]::IsNullOrWhiteSpace($sdk)) { throw "ANDROID_HOME is not set." }
$buildTools = Join-Path $sdk "build-tools\36.0.0"
$apksigner = Join-Path $buildTools "apksigner.bat"
$aapt = Join-Path $buildTools "aapt.exe"
$zipalign = Join-Path $buildTools "zipalign.exe"
foreach ($tool in @($apksigner, $aapt, $zipalign)) {
    if (-not (Test-Path $tool)) { throw "Required Android build tool not found: $tool" }
}

$artifacts = @(
    @{ Path = "app\build\outputs\apk\qa\debug\app-qa-debug.apk"; Package = "ph.edu.sfc.connect.qa" },
    @{ Path = "app\build\outputs\apk\live\debug\app-live-debug.apk"; Package = "ph.edu.sfc.connect" }
)

foreach ($item in $artifacts) {
    $apk = Join-Path $env:GITHUB_WORKSPACE $item.Path
    if (-not (Test-Path $apk)) { throw "Expected APK missing: $apk" }

    Write-Host "=== Verifying $($item.Path) ==="
    & $apksigner verify --verbose --print-certs $apk
    if ($LASTEXITCODE -ne 0) { throw "APK signature verification failed: $apk" }

    & $zipalign -c -v 4 $apk
    if ($LASTEXITCODE -ne 0) { throw "APK zip alignment verification failed: $apk" }

    $badging = (& $aapt dump badging $apk | Out-String)
    if ($LASTEXITCODE -ne 0) { throw "Could not inspect APK manifest: $apk" }
    if ($badging -notmatch "package: name='$([regex]::Escape($item.Package))'") {
        throw "Unexpected applicationId in $apk. Expected $($item.Package)."
    }
    if ($badging -notmatch "sdkVersion:'26'") {
        throw "Unexpected minSdkVersion in $apk. Expected API 26 (Android 8.0+)."
    }
    Write-Host ($badging -split "`r?`n" | Where-Object { $_ -match "^(package|sdkVersion|targetSdkVersion):" })
}
