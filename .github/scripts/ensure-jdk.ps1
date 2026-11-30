$ErrorActionPreference = "Stop"

function Add-Candidate([System.Collections.Generic.List[string]]$List, [string]$Path) {
    if ([string]::IsNullOrWhiteSpace($Path)) { return }
    $resolved = [Environment]::ExpandEnvironmentVariables($Path.Trim('"'))
    if (Test-Path (Join-Path $resolved "bin\\javac.exe")) {
        if (-not $List.Contains($resolved)) { $List.Add($resolved) }
    }
}

function Add-MatchingDirectories([System.Collections.Generic.List[string]]$List, [string]$Parent, [string]$Filter) {
    if (-not (Test-Path -LiteralPath $Parent -PathType Container)) { return }
    Get-ChildItem -LiteralPath $Parent -Directory -Filter $Filter -ErrorAction SilentlyContinue |
        Sort-Object FullName -Descending |
        ForEach-Object { Add-Candidate $List $_.FullName }
}

$candidates = [System.Collections.Generic.List[string]]::new()
Add-Candidate $candidates $env:JAVA_HOME
Add-Candidate $candidates "$env:ProgramFiles\\Android\\Android Studio\\jbr"
Add-Candidate $candidates "$env:ProgramFiles\\Java\\jdk-17"
Add-Candidate $candidates "$env:ProgramFiles\\Microsoft\\jdk-17"
Add-MatchingDirectories $candidates "$env:ProgramFiles\\Eclipse Adoptium" "jdk-17*"
Add-MatchingDirectories $candidates "$env:ProgramFiles\\Java" "jdk-17*"
Add-MatchingDirectories $candidates "$env:ProgramFiles\\Microsoft" "jdk-17*"

# Also inspect the JDK that is actually on PATH. This covers custom install
# locations and versioned Temurin folders without assuming a fixed directory.
$javacCommand = Get-Command javac.exe -ErrorAction SilentlyContinue
if ($javacCommand -and $javacCommand.Source) {
    $binDirectory = Split-Path -Parent $javacCommand.Source
    Add-Candidate $candidates (Split-Path -Parent $binDirectory)
}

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
    $javac = Join-Path $candidate "bin\\javac.exe"
    if (-not (Test-Path $javac)) { continue }

    $versionLine = (& $javac -version 2>&1 | Out-String).Trim()
    if ($versionLine -match 'javac\\s+(\\d+)') {
        $major = [int]$Matches[1]
        if ($major -ge 17) {
            $selected = $candidate
            Write-Host "Selected JDK $major at $selected"
            break
        }
    }
}

if (-not $selected) {
    throw "A JDK 17 or newer was not found. The helper checked JAVA_HOME, Android Studio JBR, common Java/Temurin/Microsoft installation folders, PATH javac, and the runner tool cache."
}

$env:JAVA_HOME = $selected
$env:PATH = "$(Join-Path $selected 'bin');$env:PATH"
Write-Host "JDK 17+ selected and configured at $selected."

if ($env:GITHUB_ENV) {
    Add-Content -Path $env:GITHUB_ENV -Value "JAVA_HOME=$selected"
}
if ($env:GITHUB_PATH) {
    Add-Content -Path $env:GITHUB_PATH -Value (Join-Path $selected "bin")
}
