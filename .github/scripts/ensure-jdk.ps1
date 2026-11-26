$ErrorActionPreference = "Stop"

function Add-Candidate([System.Collections.Generic.List[string]]$List, [string]$Path) {
    if ([string]::IsNullOrWhiteSpace($Path)) { return }
    $resolved = [Environment]::ExpandEnvironmentVariables($Path.Trim('"'))
    if (Test-Path (Join-Path $resolved "bin\java.exe")) {
        if (-not $List.Contains($resolved)) { $List.Add($resolved) }
    }
}

$candidates = [System.Collections.Generic.List[string]]::new()
Add-Candidate $candidates $env:JAVA_HOME
Add-Candidate $candidates "$env:ProgramFiles\Android\Android Studio\jbr"
Add-Candidate $candidates "$env:ProgramFiles\Java\jdk-17"
Add-Candidate $candidates "$env:ProgramFiles\Eclipse Adoptium\jdk-17"

if ($env:RUNNER_TOOL_CACHE -and (Test-Path $env:RUNNER_TOOL_CACHE)) {
    $javaRoots = Get-ChildItem -Path $env:RUNNER_TOOL_CACHE -Directory -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -match '^Java_' }
    foreach ($root in $javaRoots) {
        Get-ChildItem -Path $root.FullName -Directory -Recurse -ErrorAction SilentlyContinue |
            ForEach-Object { Add-Candidate $candidates $_.FullName }
        Add-Candidate $candidates $root.FullName
    }
}

$selected = $null
foreach ($candidate in $candidates) {
    $javac = Join-Path $candidate "bin\javac.exe"
    if (-not (Test-Path $javac)) { continue }

    $versionLine = (& $javac -version 2>&1 | Out-String).Trim()
    if ($versionLine -match 'javac\s+(\d+)') {
        $major = [int]$Matches[1]
        if ($major -ge 17) {
            $selected = $candidate
            Write-Host "Selected JDK $major at $selected"
            break
        }
    }
}

if (-not $selected) {
    throw "A JDK 17 or newer was not found on this self-hosted runner. Install JDK 17 (Temurin recommended) or Android Studio with its bundled JBR, then restart the runner service."
}

$env:JAVA_HOME = $selected
$env:PATH = "$(Join-Path $selected 'bin');$env:PATH"
Write-Host (& (Join-Path $selected "bin\java.exe") -version 2>&1 | Out-String)

if ($env:GITHUB_ENV) {
    Add-Content -Path $env:GITHUB_ENV -Value "JAVA_HOME=$selected"
}
if ($env:GITHUB_PATH) {
    Add-Content -Path $env:GITHUB_PATH -Value (Join-Path $selected "bin")
}
