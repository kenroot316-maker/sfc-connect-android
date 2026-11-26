$ErrorActionPreference = "Stop"

$gradleVersion = "8.13"
$expectedSha256 = "20f1b1176237254a6fc204d8434196fa11a4cfb387567519c61556e8710aed78"
$distributionUrl = "https://services.gradle.org/distributions/gradle-$gradleVersion-bin.zip"

# Keep the Gradle installation outside the per-job workspace so future runs reuse it.
$toolCache = $env:RUNNER_TOOL_CACHE
if ([string]::IsNullOrWhiteSpace($toolCache)) {
    $toolCache = "C:\actions-runner\_work\_tool"
}
$installRoot = Join-Path $toolCache "gradle\$gradleVersion"
$gradleHome = Join-Path $installRoot "gradle-$gradleVersion"
$gradleBin = Join-Path $gradleHome "bin"
$gradleBat = Join-Path $gradleBin "gradle.bat"

if (-not (Test-Path $gradleBat)) {
    New-Item -ItemType Directory -Path $installRoot -Force | Out-Null

    # Reuse the distribution previously installed by gradle/actions/setup-gradle when present.
    $legacyCandidates = @()
    if (-not [string]::IsNullOrWhiteSpace($env:RUNNER_TEMP)) {
        $legacyCandidates += (Join-Path $env:RUNNER_TEMP ".gradle-actions\gradle-installations\installs\gradle-$gradleVersion")
    }
    $legacyCandidates += "C:\actions-runner\_work\_temp\.gradle-actions\gradle-installations\installs\gradle-$gradleVersion"

    $legacy = $legacyCandidates |
        Select-Object -Unique |
        Where-Object { Test-Path (Join-Path $_ "bin\gradle.bat") } |
        Select-Object -First 1

    if ($legacy) {
        Write-Host "Reusing existing Gradle $gradleVersion installation from $legacy"
        New-Item -ItemType Directory -Path $gradleHome -Force | Out-Null
        Copy-Item -Path (Join-Path $legacy "*") -Destination $gradleHome -Recurse -Force
    }
    else {
        Write-Host "No reusable Gradle installation found. Downloading the official Gradle $gradleVersion binary distribution."
        [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
        $zipPath = Join-Path $installRoot "gradle-$gradleVersion-bin.zip"
        $downloaded = $false

        for ($attempt = 1; $attempt -le 3; $attempt++) {
            try {
                if (Test-Path $zipPath) {
                    Remove-Item $zipPath -Force
                }
                Invoke-WebRequest -Uri $distributionUrl -OutFile $zipPath -UseBasicParsing -TimeoutSec 1200
                $downloaded = $true
                break
            }
            catch {
                Write-Warning "Gradle download attempt $attempt failed: $($_.Exception.Message)"
                if (Test-Path $zipPath) {
                    Remove-Item $zipPath -Force
                }
                if ($attempt -lt 3) {
                    Start-Sleep -Seconds (10 * $attempt)
                }
            }
        }

        if (-not $downloaded -or -not (Test-Path $zipPath)) {
            throw "Unable to download Gradle $gradleVersion after three attempts."
        }

        $actualSha256 = (Get-FileHash -Path $zipPath -Algorithm SHA256).Hash.ToLowerInvariant()
        if ($actualSha256 -ne $expectedSha256) {
            Remove-Item $zipPath -Force
            throw "Gradle distribution checksum mismatch. Expected $expectedSha256 but received $actualSha256."
        }

        Add-Type -AssemblyName System.IO.Compression.FileSystem
        [System.IO.Compression.ZipFile]::ExtractToDirectory($zipPath, $installRoot)
        Remove-Item $zipPath -Force
    }
}

if (-not (Test-Path $gradleBat)) {
    throw "Gradle executable was not found at $gradleBat after installation."
}

Add-Content -Path $env:GITHUB_PATH -Value $gradleBin
$env:PATH = "$gradleBin;$env:PATH"

$summary = @(
    "## Gradle installation",
    "- Version: **$gradleVersion**",
    "- Location: `$gradleHome`",
    "- Persistent tool cache: **enabled**",
    "- Gradle distribution SHA-256: **verified** (when downloaded)"
)
Add-Content -Path $env:GITHUB_STEP_SUMMARY -Value ($summary -join "`n")

Write-Host "Gradle $gradleVersion is ready at $gradleBat"
& $gradleBat --version
if ($LASTEXITCODE -ne 0) {
    throw "Gradle version verification failed with exit code $LASTEXITCODE."
}
