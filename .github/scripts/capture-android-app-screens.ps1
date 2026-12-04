$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"

$sdkRoot = $env:ANDROID_HOME
if ([string]::IsNullOrWhiteSpace($sdkRoot)) { throw "ANDROID_HOME is not set." }

$sdkManager = Join-Path $sdkRoot "cmdline-tools\\16.0\\bin\\sdkmanager.bat"
$avdManager = Join-Path $sdkRoot "cmdline-tools\\16.0\\bin\\avdmanager.bat"
$emulatorExe = Join-Path $sdkRoot "emulator\\emulator.exe"
$adb = Join-Path $sdkRoot "platform-tools\\adb.exe"
$systemImage = "system-images;android-35;google_apis;x86_64"
$avdName = "sfc-connect-screen-capture"
$qaApk = Join-Path $env:GITHUB_WORKSPACE "app\\build\\outputs\\apk\\qa\\debug\\app-qa-debug.apk"

foreach ($required in @($sdkManager, $avdManager, $emulatorExe, $adb, $qaApk)) {
    if (-not (Test-Path $required)) { throw "Required Android capture component not found: $required" }
}

$avdList = & $avdManager list avd 2>&1 | Out-String
if ($avdList -notmatch [regex]::Escape($avdName)) {
    Write-Host "Creating Android virtual device $avdName..."
    $createOutput = "no" | & $avdManager create avd --force --name $avdName --package $systemImage --device "pixel_2" 2>&1
    $createExit = $LASTEXITCODE
    $createOutput | ForEach-Object { Write-Host $_ }
    if ($createExit -ne 0) { throw "AVD creation failed with exit code $createExit." }
}

$accelCheck = & $emulatorExe -accel-check 2>&1
$accelExit = $LASTEXITCODE
$accelMode = if ($accelExit -eq 0) { "auto" } else { "off" }
Write-Host "Android emulator acceleration mode: $accelMode"
$accelCheck | ForEach-Object { Write-Host $_ }

$emulatorOut = Join-Path $env:RUNNER_TEMP "sfc-emulator-stdout.log"
$emulatorErr = Join-Path $env:RUNNER_TEMP "sfc-emulator-stderr.log"
$arguments = @(
    "-avd", $avdName,
    "-port", "5554",
    "-no-window",
    "-no-audio",
    "-no-boot-anim",
    "-no-snapshot",
    "-wipe-data",
    "-gpu", "swiftshader_indirect",
    "-accel", $accelMode,
    "-memory", "2048",
    "-cores", "2"
)
$emulatorProcess = $null

function Invoke-Adb([string[]]$Arguments) {
    & $adb @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "adb $($Arguments -join ' ') failed with exit code $LASTEXITCODE."
    }
}

try {
    Write-Host "Starting the QA emulator..."
    $emulatorProcess = Start-Process -FilePath $emulatorExe -ArgumentList $arguments -PassThru -WindowStyle Hidden -RedirectStandardOutput $emulatorOut -RedirectStandardError $emulatorErr
    Invoke-Adb @("start-server")
    $booted = $false

    for ($elapsed = 0; $elapsed -lt 420; $elapsed += 5) {
        if ($emulatorProcess.HasExited) {
            if (Test-Path $emulatorErr) { Get-Content $emulatorErr -Tail 80 | ForEach-Object { Write-Host $_ } }
            throw "Android emulator exited before boot completed (exit $($emulatorProcess.ExitCode))."
        }

        # Do not call adb shell until the emulator transport is online. Querying
        # emulator-5554 while it is still starting raises a native-command error
        # under ErrorActionPreference=Stop and aborts the boot wait prematurely.
        $deviceList = (& $adb devices 2>&1 | Out-String)
        if ($deviceList -match "(?m)^emulator-5554\s+device$") {
            $bootValue = (& $adb -s "emulator-5554" shell getprop sys.boot_completed 2>&1 | Out-String).Trim()
            if ($LASTEXITCODE -eq 0 -and $bootValue -eq "1") {
                $booted = $true
                break
            }
        }
        Start-Sleep -Seconds 5
    }
    if (-not $booted) {
        if (Test-Path $emulatorErr) { Get-Content $emulatorErr -Tail 100 | ForEach-Object { Write-Host $_ } }
        throw "Android emulator did not finish booting within seven minutes."
    }

    Invoke-Adb @("-s", "emulator-5554", "shell", "wm", "size", "480x960")
    Invoke-Adb @("-s", "emulator-5554", "shell", "wm", "density", "240")
    Invoke-Adb @("-s", "emulator-5554", "install", "-r", $qaApk)
    Invoke-Adb @("-s", "emulator-5554", "shell", "am", "start", "-n", "ph.edu.sfc.connect.qa/ph.edu.sfc.connect.MainActivity")
    Start-Sleep -Seconds 12

    $captureDir = Join-Path $env:RUNNER_TEMP "sfc-connect-screens"
    New-Item -ItemType Directory -Path $captureDir -Force | Out-Null
    Add-Type -AssemblyName System.Drawing

    function Capture-Screen([string]$Name) {
        $remote = "/sdcard/$Name.png"
        $png = Join-Path $captureDir "$Name.png"
        $jpg = Join-Path $captureDir "$Name.jpg"
        Invoke-Adb @("-s", "emulator-5554", "shell", "screencap", "-p", $remote)
        Invoke-Adb @("-s", "emulator-5554", "pull", $remote, $png)

        $bitmap = [System.Drawing.Bitmap]::FromFile($png)
        try {
            $sourceWidth = $bitmap.Width
            $sourceHeight = $bitmap.Height
            $encoder = [System.Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object { $_.MimeType -eq "image/jpeg" } | Select-Object -First 1
            if ($null -eq $encoder) { throw "JPEG encoder is unavailable." }
            $encoderParams = New-Object System.Drawing.Imaging.EncoderParameters(1)
            try {
                $encoderParams.Param[0] = New-Object System.Drawing.Imaging.EncoderParameter([System.Drawing.Imaging.Encoder]::Quality, [long]72)
                $bitmap.Save($jpg, $encoder, $encoderParams)
            }
            finally {
                $encoderParams.Dispose()
            }
            $bytes = [System.IO.File]::ReadAllBytes($jpg)
        }
        finally {
            $bitmap.Dispose()
        }

        Write-Host "Captured $Name (${sourceWidth}x${sourceHeight} source pixels; $([Math]::Round($bytes.Length / 1KB, 1)) KiB JPEG)."
        Write-Host "Screenshot file: $jpg"
    }

    # The app opens to its real Welcome screen when the clean QA emulator has no session.
    Capture-Screen "welcome"

    # Open the real Sign In screen using the visible Continue button.
    Invoke-Adb @("-s", "emulator-5554", "shell", "input", "tap", "240", "650")
    Start-Sleep -Seconds 4
    Capture-Screen "sign-in"

    # Return to Welcome, then open the public Admissions entry without authenticating.
    Invoke-Adb @("-s", "emulator-5554", "shell", "input", "keyevent", "4")
    Start-Sleep -Seconds 2
    Invoke-Adb @("-s", "emulator-5554", "shell", "input", "tap", "240", "745")
    Start-Sleep -Seconds 6
    Capture-Screen "public-admissions"

    Write-Host "Screen capture completed without sign-in or API mutations."
}
finally {
    if ($null -ne $emulatorProcess -and -not $emulatorProcess.HasExited) {
        try { & $adb -s "emulator-5554" emu kill | Out-Null } catch {}
        try { Stop-Process -Id $emulatorProcess.Id -Force -ErrorAction SilentlyContinue } catch {}
    }
}
