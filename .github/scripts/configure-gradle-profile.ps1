$ErrorActionPreference = "Stop"

$requested = $env:REQUESTED_PROFILE
if ([string]::IsNullOrWhiteSpace($requested)) { $requested = "maximum" }
$requested = $requested.Trim().ToLowerInvariant()
if ($requested -notin @("fast", "maximum")) {
    throw "Unsupported performance profile: $requested"
}

$os = Get-CimInstance Win32_OperatingSystem
$totalGb = [math]::Round(($os.TotalVisibleMemorySize / 1MB), 1)
$freeGb = [math]::Round(($os.FreePhysicalMemory / 1MB), 1)
$logicalProcessors = [math]::Max(1, [Environment]::ProcessorCount)
$active = $requested
$fallbackReason = ""

if ($requested -eq "fast") {
    $heapGb = 3
    $metaSpace = "768m"
    $kotlinHeap = "768m"
    $workers = [math]::Min(2, [math]::Max(1, $logicalProcessors - 1))
    $parallel = "false"
}
else {
    # Size the Gradle and Kotlin daemons for the machine instead of assuming
    # every self-hosted runner has the same memory or CPU.
    if ($totalGb -le 8) {
        $heapGb = 2
        $metaSpace = "768m"
        $kotlinHeap = "1g"
        $workerCap = 2
    }
    elseif ($totalGb -le 16) {
        $heapGb = 4
        $metaSpace = "1g"
        $kotlinHeap = "2g"
        $workerCap = 4
    }
    elseif ($totalGb -le 32) {
        $heapGb = 6
        $metaSpace = "1g"
        $kotlinHeap = "2g"
        $workerCap = 6
    }
    else {
        $heapGb = 8
        $metaSpace = "1g"
        $kotlinHeap = "3g"
        $workerCap = 8
    }

    $workers = [math]::Min($workerCap, [math]::Max(1, $logicalProcessors - 1))
    $parallel = if ($logicalProcessors -ge 4) { "true" } else { "false" }

    # Leave memory for Windows, Android SDK tools, Gradle workers and IDEs.
    if ($freeGb -lt 4.5) {
        $heapGb = [math]::Max(2, $heapGb - 1)
        $kotlinHeap = "1g"
        $workers = [math]::Min(2, $workers)
        $parallel = "false"
        $fallbackReason = "Free RAM was $freeGb GB; reduced heap/workers to avoid swapping or out-of-memory failures."
    }
    if ($freeGb -lt 3.0) {
        $heapGb = 2
        $kotlinHeap = "1g"
        $workers = 1
        $parallel = "false"
        $fallbackReason = "Free RAM was critically low ($freeGb GB); using a safe single-worker build."
    }
}


# The laptop's Android and WSL runners share 16 GB of physical memory. When
# another app/emulator is active, trim the fast profile rather than swapping.
if ($requested -eq "fast" -and $freeGb -lt 4.5) {
    $heapGb = 2
    $metaSpace = "512m"
    $kotlinHeap = "512m"
    $workers = 1
    $parallel = "false"
    $fallbackReason = "Free RAM was $freeGb GB; reduced to a 2 GB heap and one worker."
}
if ($requested -eq "fast" -and $freeGb -lt 3.0) {
    $heapGb = 2
    $workers = 1
    $parallel = "false"
    $fallbackReason = "Free RAM was critically low ($freeGb GB); using the smallest safe profile."
}

$path = Join-Path $PWD "gradle.properties"
$existing = @(Get-Content $path | Where-Object {
    $_ -notmatch '^\s*org\.gradle\.(jvmargs|workers\.max|parallel)=' -and
    $_ -notmatch '^\s*kotlin\.daemon\.jvmargs=' -and
    $_ -notmatch '^\s*kotlin\.compiler\.execution\.strategy='
})
$settings = @(
    "org.gradle.jvmargs=-Xmx${heapGb}g -XX:MaxMetaspaceSize=$metaSpace -Dfile.encoding=UTF-8",
    "org.gradle.workers.max=$workers",
    "org.gradle.parallel=$parallel",
    "kotlin.daemon.jvmargs=-Xmx$kotlinHeap",
    "kotlin.compiler.execution.strategy=in-process"
)
$updated = @($existing + $settings)
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllLines($path, [string[]]$updated, $utf8NoBom)

$summary = @(
    "## Adaptive Gradle performance profile",
    "- Requested: **$requested**",
    "- Active: **$active**",
    "- Detected RAM: **$totalGb GB total / $freeGb GB free**",
    "- Logical CPU threads: **$logicalProcessors**",
    "- Gradle JVM heap: **$heapGb GB**",
    "- Kotlin daemon heap: **$kotlinHeap**",
    "- Gradle workers: **$workers**",
    "- Parallel task scheduling: **$parallel**"
)
if ($fallbackReason) { $summary += "- Memory safety adjustment: $fallbackReason" }

if (-not [string]::IsNullOrWhiteSpace($env:GITHUB_STEP_SUMMARY)) {
    Add-Content -Path $env:GITHUB_STEP_SUMMARY -Value ($summary -join "`n")
}
Write-Host ($summary -join "`n")
