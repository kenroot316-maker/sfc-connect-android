$ErrorActionPreference = 'Stop'

$androidHome = $env:ANDROID_HOME
if ([string]::IsNullOrWhiteSpace($androidHome)) {
    throw 'ANDROID_HOME is not set. The Android SDK setup step must run first.'
}

$sdkManager = Join-Path $androidHome 'cmdline-tools\16.0\bin\sdkmanager.bat'
if (-not (Test-Path $sdkManager -PathType Leaf)) {
    throw "Android SDK manager not found: $sdkManager"
}

if ([string]::IsNullOrWhiteSpace($env:ComSpec) -or -not (Test-Path $env:ComSpec)) {
    throw 'The Windows command processor (ComSpec) is unavailable.'
}

$packages = @(
    [pscustomobject]@{
        Id = 'platform-tools'
        Directory = 'platform-tools'
        RequiredFiles = @('platform-tools\adb.exe')
        MinimumFileBytes = 0
    },
    [pscustomobject]@{
        Id = 'platforms;android-36'
        Directory = 'platforms\android-36'
        RequiredFiles = @('platforms\android-36\android.jar')
        MinimumFileBytes = 0
    },
    [pscustomobject]@{
        Id = 'build-tools;36.0.0'
        Directory = 'build-tools\36.0.0'
        RequiredFiles = @('build-tools\36.0.0\aapt.exe')
        MinimumFileBytes = 0
    },
    [pscustomobject]@{
        Id = 'emulator'
        Directory = 'emulator'
        RequiredFiles = @('emulator\emulator.exe')
        MinimumFileBytes = 0
    },
    [pscustomobject]@{
        Id = 'system-images;android-35;google_apis;x86_64'
        Directory = 'system-images\android-35\google_apis\x86_64'
        RequiredFiles = @(
            'system-images\android-35\google_apis\x86_64\source.properties',
            'system-images\android-35\google_apis\x86_64\system.img'
        )
        MinimumFileBytes = 100MB
    }
)

function Test-SdkPackage {
    param([pscustomobject]$Package)

    foreach ($relativePath in $Package.RequiredFiles) {
        $fullPath = Join-Path $androidHome $relativePath
        if (-not (Test-Path $fullPath -PathType Leaf)) {
            return $false
        }

        if ($Package.MinimumFileBytes -gt 0 -and $relativePath.EndsWith('system.img')) {
            $file = Get-Item -LiteralPath $fullPath
            if ($file.Length -lt $Package.MinimumFileBytes) {
                Write-Warning "System image is incomplete ($($file.Length) bytes)."
                return $false
            }
        }
    }

    return $true
}

$maxAttempts = 4
$installedPackages = New-Object System.Collections.Generic.List[string]

foreach ($package in $packages) {
    if (Test-SdkPackage -Package $package) {
        Write-Host "Already installed and verified: $($package.Id)"
        $installedPackages.Add($package.Id)
        continue
    }

    $packageDirectory = Join-Path $androidHome $package.Directory
    if (Test-Path $packageDirectory) {
        Write-Warning "Removing incomplete SDK package directory only: $packageDirectory"
        Remove-Item -LiteralPath $packageDirectory -Recurse -Force
    }

    $packageInstalled = $false
    for ($attempt = 1; $attempt -le $maxAttempts; $attempt++) {
        Write-Host "Installing $($package.Id) (attempt $attempt of $maxAttempts)..."

        # Run through cmd.exe and merge sdkmanager stderr into stdout. This
        # prevents Windows PowerShell 5.1 from converting native stderr warnings
        # into terminating NativeCommandError records before retry logic runs.
        $commandLine = 'call "' + $sdkManager + '" --sdk_root="' + $androidHome + '" "' + $package.Id + '" 2>&1'
        & $env:ComSpec /d /c $commandLine
        $exitCode = $LASTEXITCODE

        if ($exitCode -eq 0 -and (Test-SdkPackage -Package $package)) {
            Write-Host "Installed and verified: $($package.Id)"
            $packageInstalled = $true
            break
        }

        if ($attempt -lt $maxAttempts) {
            $delaySeconds = [int](20 * [math]::Pow(2, ($attempt - 1)))
            Write-Warning "SDK package $($package.Id) failed verification or exited with code $exitCode. Retrying in $delaySeconds seconds."
            Start-Sleep -Seconds $delaySeconds

            if (-not (Test-SdkPackage -Package $package) -and (Test-Path $packageDirectory)) {
                Write-Warning "Removing only the incomplete package folder before retry: $packageDirectory"
                Remove-Item -LiteralPath $packageDirectory -Recurse -Force
            }
        }
    }

    if (-not $packageInstalled) {
        throw "Unable to install and verify SDK package $($package.Id) after $maxAttempts attempts."
    }

    $installedPackages.Add($package.Id)
}

$summary = @(
    '## Android QA SDK packages',
    '',
    'All required SDK packages were installed or reused and verified:',
    ($installedPackages | ForEach-Object { "- $_" })
)
if (-not [string]::IsNullOrWhiteSpace($env:GITHUB_STEP_SUMMARY)) {
    Add-Content -Path $env:GITHUB_STEP_SUMMARY -Value ($summary -join [Environment]::NewLine)
}

Write-Host 'All Android SDK components required for isolated Role QA are ready.'
