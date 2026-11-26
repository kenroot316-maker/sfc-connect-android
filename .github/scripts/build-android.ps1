param(
    [ValidateSet("qa", "live", "both")]
    [string]$Variant = "both",
    [ValidateSet("fast", "maximum")]
    [string]$Profile = "maximum"
)

$ErrorActionPreference = "Stop"
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$propertiesPath = Join-Path $repoRoot "gradle.properties"
$profileScript = Join-Path $PSScriptRoot "configure-gradle-profile.ps1"

if (-not (Get-Command gradle -ErrorAction SilentlyContinue)) {
    throw "Gradle 8.13 was not found on PATH. Install Gradle 8.13 and JDK 17, then reopen PowerShell."
}
if (-not (Test-Path $propertiesPath)) { throw "gradle.properties is missing from $repoRoot" }

$originalProperties = [System.IO.File]::ReadAllText($propertiesPath)
$oldProfile = $env:REQUESTED_PROFILE
$env:REQUESTED_PROFILE = $Profile

try {
    Set-Location $repoRoot
    & $profileScript
    if ($LASTEXITCODE -ne 0) { throw "Gradle performance profile setup failed." }

    $tasks = switch ($Variant) {
        "qa" { @(":app:testQaDebugUnitTest", ":app:assembleQaDebug") }
        "live" { @(":app:testLiveDebugUnitTest", ":app:assembleLiveDebug") }
        default {
            @(
                ":app:testQaDebugUnitTest",
                ":app:testLiveDebugUnitTest",
                ":app:assembleQaDebug",
                ":app:assembleLiveDebug"
            )
        }
    }

    Write-Host "Building SFC Connect variant: $Variant"
    Write-Host "Using adaptive profile: $Profile"
    & gradle --parallel --stacktrace @tasks
    if ($LASTEXITCODE -ne 0) { throw "Gradle build failed with exit code $LASTEXITCODE." }

    Write-Host ""
    Write-Host "Build and unit tests completed successfully."
    if ($Variant -in @("qa", "both")) {
        Write-Host "QA APK: app\build\outputs\apk\qa\debug\app-qa-debug.apk"
    }
    if ($Variant -in @("live", "both")) {
        Write-Host "Live APK: app\build\outputs\apk\live\debug\app-live-debug.apk"
    }
    Write-Host "Gradle daemon remains running to speed up your next local build."
}
finally {
    # The profile is temporary for this build; keep the checked-in config clean.
    [System.IO.File]::WriteAllText($propertiesPath, $originalProperties, (New-Object System.Text.UTF8Encoding($false)))
    if ($null -eq $oldProfile) { Remove-Item Env:REQUESTED_PROFILE -ErrorAction SilentlyContinue }
    else { $env:REQUESTED_PROFILE = $oldProfile }
}
