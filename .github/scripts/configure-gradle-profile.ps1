$ErrorActionPreference = "Stop"

$requested = $env:REQUESTED_PROFILE
if ([string]::IsNullOrWhiteSpace($requested)) {
    $requested = "maximum"
}
$requested = $requested.Trim().ToLowerInvariant()

if ($requested -notin @("fast", "maximum")) {
    throw "Unsupported performance profile: $requested"
}

$os = Get-CimInstance Win32_OperatingSystem
$freeGb = [math]::Round(($os.FreePhysicalMemory / 1MB), 2)
$active = $requested
$fallbackReason = ""

# Maximum mode needs a larger free-memory reserve for Windows and worker processes.
if ($requested -eq "maximum" -and $freeGb -lt 9.0) {
    $active = "fast"
    $fallbackReason = "Only $freeGb GB RAM was free at job start; switched to Fast to protect Windows responsiveness."
    Write-Warning $fallbackReason
}

if ($active -eq "maximum") {
    $settings = @(
        "org.gradle.jvmargs=-Xmx5g -XX:MaxMetaspaceSize=1g -Dfile.encoding=UTF-8",
        "org.gradle.workers.max=4",
        "org.gradle.parallel=true"
    )
}
else {
    $settings = @(
        "org.gradle.jvmargs=-Xmx4g -XX:MaxMetaspaceSize=1g -Dfile.encoding=UTF-8",
        "org.gradle.workers.max=2",
        "org.gradle.parallel=false"
    )
}

$path = Join-Path $PWD "gradle.properties"
$existing = @(Get-Content $path | Where-Object {
    $_ -notmatch '^\s*org\.gradle\.(jvmargs|workers\.max|parallel)='
})
$updated = @($existing + $settings)
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllLines($path, [string[]]$updated, $utf8NoBom)

$heap = if ($active -eq "maximum") { "5 GB" } else { "4 GB" }
$workers = if ($active -eq "maximum") { "4" } else { "2" }
$parallel = if ($active -eq "maximum") { "enabled" } else { "disabled" }

$summary = @(
    "## Gradle performance profile",
    "- Requested: **$requested**",
    "- Active: **$active**",
    "- Available RAM at start: **$freeGb GB**",
    "- JVM heap: **$heap**",
    "- Gradle workers: **$workers**",
    "- Parallel task execution: **$parallel**"
)
if ($fallbackReason) {
    $summary += "- Safety fallback: $fallbackReason"
}

Add-Content -Path $env:GITHUB_STEP_SUMMARY -Value ($summary -join "`n")
Write-Host "Requested profile: $requested"
Write-Host "Active profile: $active"
Write-Host "Available physical RAM at start: $freeGb GB"
Write-Host "Gradle JVM heap: $heap"
Write-Host "Gradle workers: $workers"
Write-Host "Parallel execution: $parallel"
