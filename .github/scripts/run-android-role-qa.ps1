$ErrorActionPreference = "Stop"

$androidHome = $env:ANDROID_HOME
if ([string]::IsNullOrWhiteSpace($androidHome)) {
    throw "ANDROID_HOME is not set by the Android SDK setup step."
}

$sdkManager = Join-Path $androidHome "cmdline-tools\16.0\bin\sdkmanager.bat"
$avdManager = Join-Path $androidHome "cmdline-tools\16.0\bin\avdmanager.bat"
$emulatorExe = Join-Path $androidHome "emulator\emulator.exe"
$adb = Join-Path $androidHome "platform-tools\adb.exe"
$systemImage = "system-images;android-35;google_apis;x86_64"
$avdName = "sfc-role-qa-api35"
$deviceSerial = "emulator-5554"
$emulatorProcess = $null
$gradleExitCode = 0

foreach ($tool in @($sdkManager, $avdManager, $emulatorExe, $adb)) {
    if (-not (Test-Path $tool)) { throw "Required Android tool not found: $tool" }
}

Write-Host "Creating or refreshing disposable QA emulator $avdName"
$existingAvd = & $avdManager list avd 2>&1 | Out-String
if ($existingAvd -notmatch [regex]::Escape($avdName)) {
    "no" | & $avdManager create avd -n $avdName -k $systemImage -d "pixel_2" --force
    if ($LASTEXITCODE -ne 0) { throw "AVD creation failed with exit code $LASTEXITCODE." }
}

Write-Host "Starting clean headless Android emulator"
$emulatorArgs = @(
    "-avd", $avdName,
    "-port", "5554",
    "-no-window",
    "-no-audio",
    "-no-boot-anim",
    "-no-snapshot",
    "-wipe-data",
    "-gpu", "swiftshader_indirect",
    "-memory", "2048",
    "-cores", "2"
)
$emulatorProcess = Start-Process -FilePath $emulatorExe -ArgumentList $emulatorArgs -PassThru -WindowStyle Hidden
try {
    & $adb start-server
    if ($LASTEXITCODE -ne 0) { throw "adb start-server failed." }

    $booted = $false
    for ($attempt = 0; $attempt -lt 120; $attempt++) {
        if ($emulatorProcess.HasExited) { throw "The Android emulator exited before boot completed." }
        Start-Sleep -Seconds 5
        $bootState = (& $adb -s $deviceSerial shell getprop sys.boot_completed 2>$null | Out-String).Trim()
        if ($bootState -eq "1") {
            $booted = $true
            break
        }
    }
    if (-not $booted) { throw "Android emulator did not finish booting within 10 minutes." }

    & $adb -s $deviceSerial shell settings put global window_animation_scale 0
    & $adb -s $deviceSerial shell settings put global transition_animation_scale 0
    & $adb -s $deviceSerial shell settings put global animator_duration_scale 0

    Write-Host "Running QA-only Android UI/accessibility instrumentation tests"
    & gradle --no-daemon --stacktrace :app:connectedQaDebugAndroidTest
    $gradleExitCode = $LASTEXITCODE

    $resultsPath = Join-Path (Get-Location) "app\build\outputs\androidTest-results\connected\qa\debug"
    $xmlFiles = @(Get-ChildItem -Path $resultsPath -Filter "TEST-*.xml" -File -Recurse -ErrorAction SilentlyContinue)
    if ($xmlFiles.Count -gt 0) {
        $total = 0; $failures = 0; $errors = 0; $skipped = 0
        foreach ($file in $xmlFiles) {
            [xml]$report = Get-Content -Path $file.FullName -Raw
            $suites = @()
            if ($report.DocumentElement.LocalName -eq "testsuites") {
                $suites = @($report.testsuites.testsuite)
            } else {
                $suites = @($report.DocumentElement)
            }
            foreach ($suite in $suites) {
                $total += [int]$suite.tests
                $failures += [int]$suite.failures
                $errors += [int]$suite.errors
                $skipped += [int]$suite.skipped
            }
        }
        $passed = $total - $failures - $errors - $skipped
        Write-Host "SFC_ROLE_QA_TEST_SUMMARY total=$total passed=$passed failures=$failures errors=$errors skipped=$skipped"
    } else {
        Write-Warning "No connected Android test XML was found. Inspect the Gradle output for test discovery or install failures."
    }

    if ($gradleExitCode -ne 0) {
        throw "connectedQaDebugAndroidTest failed with exit code $gradleExitCode."
    }
}
finally {
    Write-Host "Stopping disposable QA emulator"
    try { & $adb -s $deviceSerial emu kill 2>$null | Out-Null } catch {}
    if ($emulatorProcess -and -not $emulatorProcess.HasExited) {
        try { Stop-Process -Id $emulatorProcess.Id -Force -ErrorAction SilentlyContinue } catch {}
    }
}
