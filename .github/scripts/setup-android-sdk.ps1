$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'

if ([string]::IsNullOrWhiteSpace($env:RUNNER_TOOL_CACHE)) {
  throw 'RUNNER_TOOL_CACHE is not set; cannot prepare a persistent Android SDK location.'
}

$sdkRoot = Join-Path $env:RUNNER_TOOL_CACHE 'android-sdk'
$cmdlineToolsDir = Join-Path $sdkRoot 'cmdline-tools\16.0'
$sdkManager = Join-Path $cmdlineToolsDir 'bin\sdkmanager.bat'
New-Item -ItemType Directory -Path $sdkRoot -Force | Out-Null

if (-not (Test-Path $sdkManager)) {
  $archive = Join-Path $env:RUNNER_TEMP 'android-commandline-tools-win-12266719.zip'
  $extractRoot = Join-Path $env:RUNNER_TEMP 'android-commandline-tools-extract'

  if (Test-Path $archive) { Remove-Item -LiteralPath $archive -Force }
  if (Test-Path $extractRoot) { Remove-Item -LiteralPath $extractRoot -Recurse -Force }

  Write-Host 'Downloading Android command-line tools...'
  Invoke-WebRequest -Uri 'https://dl.google.com/android/repository/commandlinetools-win-12266719_latest.zip' -OutFile $archive -UseBasicParsing

  if (-not (Test-Path $archive)) {
    throw 'Android command-line tools download did not create the expected ZIP file.'
  }

  $signature = [System.IO.File]::ReadAllBytes($archive)
  if ($signature.Length -lt 4 -or $signature[0] -ne 0x50 -or $signature[1] -ne 0x4B) {
    throw 'Android command-line tools download is not a valid ZIP archive. Check the network/proxy response.'
  }

  # Preserve the .zip extension because Windows PowerShell Expand-Archive requires it.
  Expand-Archive -LiteralPath $archive -DestinationPath $extractRoot -Force
  $sourceTools = Join-Path $extractRoot 'cmdline-tools'
  if (-not (Test-Path (Join-Path $sourceTools 'bin\sdkmanager.bat'))) {
    throw 'The extracted Android command-line tools archive has an unexpected layout.'
  }

  $toolsParent = Split-Path -Parent $cmdlineToolsDir
  New-Item -ItemType Directory -Path $toolsParent -Force | Out-Null
  if (Test-Path $cmdlineToolsDir) {
    Remove-Item -LiteralPath $cmdlineToolsDir -Recurse -Force
  }
  Move-Item -LiteralPath $sourceTools -Destination $cmdlineToolsDir
  Remove-Item -LiteralPath $extractRoot -Recurse -Force
  Remove-Item -LiteralPath $archive -Force
}

if (-not (Test-Path $sdkManager)) {
  throw "Android SDK manager was not found at $sdkManager"
}

$env:ANDROID_HOME = $sdkRoot
$env:ANDROID_SDK_ROOT = $sdkRoot
$env:PATH = "$cmdlineToolsDir\bin;$sdkRoot\platform-tools;$env:PATH"
$utf8NoBom = [System.Text.UTF8Encoding]::new($false)
[System.IO.File]::AppendAllText($env:GITHUB_ENV, "ANDROID_HOME=$sdkRoot`nANDROID_SDK_ROOT=$sdkRoot`n", $utf8NoBom)
[System.IO.File]::AppendAllText($env:GITHUB_PATH, "$cmdlineToolsDir\bin`n$sdkRoot\platform-tools`n", $utf8NoBom)

# Accept the Android SDK licenses non-interactively for the runner service account.
$licenseFile = Join-Path $env:RUNNER_TEMP 'android-sdk-license-answers.txt'
$answers = [string[]](1..100 | ForEach-Object { 'y' })
[System.IO.File]::WriteAllLines($licenseFile, $answers, [System.Text.Encoding]::ASCII)
$licenseCommand = "`"$sdkManager`" --sdk_root=`"$sdkRoot`" --licenses < `"$licenseFile`""
& $env:ComSpec /d /c $licenseCommand
$licenseExitCode = $LASTEXITCODE
Remove-Item -LiteralPath $licenseFile -Force
if ($licenseExitCode -ne 0) {
  throw "Android SDK license acceptance failed with exit code $licenseExitCode"
}

Write-Host "Android SDK command-line tools are ready at $sdkRoot"
