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

function Invoke-AdbCommand {
    param(
        [Parameter(Mandatory = $true)]
        [string[]]$Arguments,
        [int]$TimeoutSeconds = 30
    )

    # Execute adb.exe directly and redirect both streams to files. PowerShell
    # 5.1 can promote native stderr (for example "device offline") to a
    # terminating NativeCommandError when ErrorActionPreference is Stop.
    # Capturing the streams separately lets boot polling treat transient ADB
    # states as retryable instead of aborting the emulator startup.
    $tempRoot = $env:RUNNER_TEMP
    if ([string]::IsNullOrWhiteSpace($tempRoot)) { $tempRoot = $env:TEMP }
    if ([string]::IsNullOrWhiteSpace($tempRoot)) { $tempRoot = [System.IO.Path]::GetTempPath() }

    $token = [guid]::NewGuid().ToString("N")
    $stdoutPath = Join-Path $tempRoot "sfc-adb-$token.stdout.txt"
    $stderrPath = Join-Path $tempRoot "sfc-adb-$token.stderr.txt"
    $argumentLine = ($Arguments | ForEach-Object {
        if ($_ -match '[\s"]') { '"' + $_.Replace('"', '\"') + '"' } else { $_ }
    }) -join " "

    $process = $null
    try {
        $process = Start-Process -FilePath $adb -ArgumentList $argumentLine -PassThru -NoNewWindow -RedirectStandardOutput $stdoutPath -RedirectStandardError $stderrPath

        if (-not $process.WaitForExit($TimeoutSeconds * 1000)) {
            try { Stop-Process -Id $process.Id -Force -ErrorAction SilentlyContinue } catch {}
            try { $process.WaitForExit() } catch {}
            return [pscustomobject]@{
                ExitCode = 124
                Output = "adb command timed out after $TimeoutSeconds seconds: adb $($Arguments -join ' ')"
            }
        }

        $process.WaitForExit()
        $process.Refresh()
        $exitCode = $process.ExitCode
        $stdout = if (Test-Path $stdoutPath) { Get-Content -LiteralPath $stdoutPath -Raw -ErrorAction SilentlyContinue } else { "" }
        $stderr = if (Test-Path $stderrPath) { Get-Content -LiteralPath $stderrPath -Raw -ErrorAction SilentlyContinue } else { "" }
        $combined = (@($stdout, $stderr) | Where-Object { -not [string]::IsNullOrWhiteSpace($_) }) -join [Environment]::NewLine

        return [pscustomobject]@{
            ExitCode = $exitCode
            Output = $combined.Trim()
        }
    }
    finally {
        foreach ($path in @($stdoutPath, $stderrPath)) {
            if (Test-Path $path) {
                Remove-Item -LiteralPath $path -Force -ErrorAction SilentlyContinue
            }
        }
    }
}

Write-Host "Creating or refreshing disposable QA emulator $avdName"
$existingAvd = & $avdManager list avd 2>&1 | Out-String
if ($existingAvd -notmatch [regex]::Escape($avdName)) {
    "no" | & $avdManager create avd -n $avdName -k $systemImage -d "pixel_2" --force
    if ($LASTEXITCODE -ne 0) { throw "AVD creation failed with exit code $LASTEXITCODE." }
}

# Start the ADB server before the emulator so the emulator can register against
# an already-running server. Clear any stale emulator-5554 entry left by a
# previous interrupted run; errors here are expected and deliberately ignored.
$adbServer = Invoke-AdbCommand -Arguments @("start-server") -TimeoutSeconds 30
if ($adbServer.ExitCode -ne 0) {
    # On Windows, adb may report a non-zero first-start status while its
    # background daemon has nevertheless started. Verify the server with a
    # separate devices query instead of treating the startup text/code alone
    # as authoritative.
    Write-Warning "adb start-server returned $($adbServer.ExitCode): $($adbServer.Output)"
}

$adbServerReady = $false
for ($attempt = 1; $attempt -le 12; $attempt++) {
    $adbCheck = Invoke-AdbCommand -Arguments @("devices") -TimeoutSeconds 15
    # Treat the canonical device-list header as proof that the server
    # answered. Some Windows ADB builds return a non-zero process code on
    # first daemon startup even though the daemon is now serving requests.
    if ($adbCheck.Output -match "(?m)^List of devices attached") {
        $adbServerReady = $true
        break
    }
    if ($attempt -eq 1 -or ($attempt % 4) -eq 0) {
        Write-Host "Waiting for ADB server readiness (attempt $attempt/12). $($adbCheck.Output)"
    }
    Start-Sleep -Seconds 2
}
if (-not $adbServerReady) {
    throw "ADB server did not become responsive to 'adb devices'. Last output: $($adbCheck.Output)"
}
Write-Host "ADB server is responsive."
$null = Invoke-AdbCommand -Arguments @("-s", $deviceSerial, "emu", "kill") -TimeoutSeconds 10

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
    $booted = $false
    $lastReportedState = ""
    $lastBootDiagnostic = $null
    # A freshly wiped Android 35 AVD can take several minutes to become
    # transport-ready and finish first boot. "offline" is transient during
    # emulator startup; it must not abort the loop.
    for ($attempt = 1; $attempt -le 180; $attempt++) {
        $emulatorProcess.Refresh()
        if ($emulatorProcess.HasExited) {
            throw "The Android emulator exited before boot completed (exit code $($emulatorProcess.ExitCode))."
        }

        $devices = Invoke-AdbCommand -Arguments @("devices") -TimeoutSeconds 15
        $deviceState = "not listed"
        foreach ($line in ($devices.Output -split "\r?\n")) {
            if ($line -match "^$([regex]::Escape($deviceSerial))\s+(\S+)") {
                $deviceState = $Matches[1]
                break
            }
        }

        if ($deviceState -eq "device") {
            $bootState = Invoke-AdbCommand -Arguments @("-s", $deviceSerial, "shell", "getprop", "sys.boot_completed") -TimeoutSeconds 20
            $lastBootDiagnostic = $bootState
            # Native adb.exe may produce the expected stdout while returning an
            # unusual status during initial transport recovery. The Android
            # boot-completed property is the authoritative signal; match a
            # standalone "1" line rather than requiring the entire combined
            # stdout/stderr payload to equal exactly one character.
            if ($bootState.Output -match "(?m)^\s*1\s*$") {
                $booted = $true
                break
            }
            $deviceState = "device; waiting for sys.boot_completed (adb exit $($bootState.ExitCode), output: '$($bootState.Output.Trim())')"
        }

        if ($deviceState -ne $lastReportedState -or ($attempt % 12) -eq 0) {
            Write-Host "Waiting for emulator boot (attempt $attempt/180, state: $deviceState)."
            if (-not [string]::IsNullOrWhiteSpace($devices.Output)) {
                Write-Host "ADB devices diagnostic: $($devices.Output)"
            }
            if ($lastBootDiagnostic -and -not [string]::IsNullOrWhiteSpace($lastBootDiagnostic.Output)) {
                Write-Host "ADB boot-property diagnostic (exit $($lastBootDiagnostic.ExitCode)): $($lastBootDiagnostic.Output)"
            }
            $lastReportedState = $deviceState
        }

        Start-Sleep -Seconds 5
    }

    if (-not $booted) {
        $finalDevices = Invoke-AdbCommand -Arguments @("devices", "-l") -TimeoutSeconds 15
        $finalBoot = Invoke-AdbCommand -Arguments @("-s", $deviceSerial, "shell", "getprop", "sys.boot_completed") -TimeoutSeconds 20
        $bootAnimation = Invoke-AdbCommand -Arguments @("-s", $deviceSerial, "shell", "getprop", "init.svc.bootanim") -TimeoutSeconds 20
        $bootComplete = Invoke-AdbCommand -Arguments @("-s", $deviceSerial, "shell", "getprop", "dev.bootcomplete") -TimeoutSeconds 20
        throw ("Android emulator did not report sys.boot_completed=1 within 15 minutes. " +
            "Final devices: $($finalDevices.Output) | sys.boot_completed (exit $($finalBoot.ExitCode)): $($finalBoot.Output) | " +
            "dev.bootcomplete: $($bootComplete.Output) | boot animation service: $($bootAnimation.Output)")
    }

    Write-Host "Emulator transport is online and sys.boot_completed=1."
    $settings = @(
        [pscustomobject]@{ Name = "window_animation_scale"; Value = "0" },
        [pscustomobject]@{ Name = "transition_animation_scale"; Value = "0" },
        [pscustomobject]@{ Name = "animator_duration_scale"; Value = "0" }
    )
    foreach ($setting in $settings) {
        $settingArgs = @("-s", $deviceSerial, "shell", "settings", "put", "global", $setting.Name, $setting.Value)
        try {
            $result = Invoke-AdbCommand -Arguments $settingArgs -TimeoutSeconds 20
            if ($result.ExitCode -ne 0) {
                # Animation settings are a test-speed optimization, not a
                # precondition for Android instrumentation. Some ADB/platform
                # combinations report a non-zero native process code after
                # successfully executing a shell command; warn and continue.
                Write-Warning "Optional emulator setting $($setting.Name) returned exit code $($result.ExitCode): $($result.Output). Continuing with instrumentation."
            } else {
                Write-Host "Applied optional emulator setting $($setting.Name)=$($setting.Value)."
            }
        } catch {
            Write-Warning "Unable to apply optional emulator setting $($setting.Name): $($_.Exception.Message). Continuing with instrumentation."
        }
    }

    Write-Host "Running QA-only Android UI/accessibility instrumentation tests"
    $qaRunStartedAtUtc = [DateTime]::UtcNow
    & gradle --no-daemon --stacktrace :app:connectedQaDebugAndroidTest
    $gradleExitCode = $LASTEXITCODE

    if ($gradleExitCode -ne 0) {
        throw "connectedQaDebugAndroidTest failed with exit code $gradleExitCode."
    }

    # A zero Gradle exit code is not sufficient evidence that instrumentation
    # tests actually ran. AGP nests flavor reports by build type first
    # (for example connected/debug/flavors/qa), and that layout can vary across
    # plugin versions. Search the connected instrumentation output root rather
    # than assuming a fixed connected/qa/debug directory.
    $resultsRoot = Join-Path (Get-Location) "app\build\outputs\androidTest-results"
    if (-not (Test-Path -LiteralPath $resultsRoot -PathType Container)) {
        throw "Android instrumentation result root is missing: $resultsRoot"
    }

    # Ignore stale XML left by an interrupted earlier build. The checkout step
    # may be unable to clean a few long Windows filenames, so only accept
    # report files written during this instrumentation invocation.
    $xmlFiles = @(
        Get-ChildItem -LiteralPath $resultsRoot -Filter "TEST-*.xml" -File -Recurse -ErrorAction Stop |
            Where-Object { $_.LastWriteTimeUtc -ge $qaRunStartedAtUtc.AddSeconds(-5) }
    )
    if ($xmlFiles.Count -eq 0) {
        $candidateReports = @(Get-ChildItem -LiteralPath $resultsRoot -Filter "*.xml" -File -Recurse -ErrorAction SilentlyContinue |
            Select-Object -ExpandProperty FullName)
        throw ("No fresh connected Android JUnit XML was produced under $resultsRoot. " +
            "Gradle returned success, but QA cannot be verified. XML candidates: " +
            ($candidateReports -join "; "))
    }
    Write-Host "Found $($xmlFiles.Count) fresh connected Android JUnit XML report(s):"
    $xmlFiles | ForEach-Object { Write-Host " - $($_.FullName)" }

    $total = 0
    $failures = 0
    $errors = 0
    $skipped = 0
    foreach ($file in $xmlFiles) {
        try {
            [xml]$report = Get-Content -LiteralPath $file.FullName -Raw -ErrorAction Stop
        } catch {
            throw "Malformed JUnit XML '$($file.FullName)': $($_.Exception.Message)"
        }
        if ($null -eq $report.DocumentElement) {
            throw "JUnit XML has no document element: $($file.FullName)"
        }

        # Count testcase nodes once; summing nested testsuite attributes can
        # double-count suites when a testsuites root contains child suites.
        $cases = @($report.SelectNodes("//*[local-name()='testcase']"))
        foreach ($case in $cases) {
            $total++
            if ($case.SelectSingleNode("./*[local-name()='failure']")) { $failures++ }
            if ($case.SelectSingleNode("./*[local-name()='error']")) { $errors++ }
            if ($case.SelectSingleNode("./*[local-name()='skipped']")) { $skipped++ }
        }
    }

    $passed = $total - $failures - $errors - $skipped
    Write-Host "SFC_ROLE_QA_TEST_SUMMARY files=$($xmlFiles.Count) total=$total passed=$passed failures=$failures errors=$errors skipped=$skipped"

    # The Compose accessibility suite contains two required test methods. A
    # lower count means test discovery or instrumentation execution was
    # incomplete, even if Gradle happened to return exit code zero.
    if ($total -lt 2 -or $passed -lt 2) {
        throw "Insufficient Android instrumentation evidence: expected at least 2 executed, passing testcases; found total=$total passed=$passed skipped=$skipped."
    }
    if ($failures -gt 0 -or $errors -gt 0) {
        throw "Android instrumentation QA failed: $failures failure(s), $errors error(s)."
    }
}
finally {
    Write-Host "Stopping disposable QA emulator"
    try { $null = Invoke-AdbCommand -Arguments @("-s", $deviceSerial, "emu", "kill") -TimeoutSeconds 10 } catch {}
    if ($emulatorProcess) {
        try {
            $emulatorProcess.Refresh()
            if (-not $emulatorProcess.HasExited) {
                Stop-Process -Id $emulatorProcess.Id -Force -ErrorAction SilentlyContinue
            }
        } catch {}
    }
}
