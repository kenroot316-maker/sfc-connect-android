$ErrorActionPreference = "Stop"

foreach ($name in @("GITHUB_TOKEN", "GITHUB_API_URL", "GITHUB_REPOSITORY", "GITHUB_RUN_ID", "GITHUB_SHA")) {
    if ([string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($name))) {
        throw "Required GitHub Actions environment value is missing: $name"
    }
}

$sourceDirectory = $env:SFC_APK_ARCHIVE_DIR
if ([string]::IsNullOrWhiteSpace($sourceDirectory)) {
    $qaPath = Join-Path $env:GITHUB_WORKSPACE "app/build/outputs/apk/qa/debug/sfc-connect-qa-debug.apk"
    $livePath = Join-Path $env:GITHUB_WORKSPACE "app/build/outputs/apk/live/debug/sfc-connect-live-debug.apk"
    $manifestPath = Join-Path $env:GITHUB_WORKSPACE "MANIFEST.txt"
} else {
    $qaPath = Join-Path $sourceDirectory "sfc-connect-qa-debug.apk"
    $livePath = Join-Path $sourceDirectory "sfc-connect-live-debug.apk"
    $manifestPath = Join-Path $sourceDirectory "MANIFEST.txt"
}
foreach ($path in @($qaPath, $livePath)) {
    if (-not (Test-Path -LiteralPath $path -PathType Leaf)) {
        throw "Required debug APK is missing: $path"
    }
    if ((Get-Item -LiteralPath $path).Length -lt 1MB) {
        throw "Debug APK is unexpectedly small: $path"
    }
}

if (-not (Test-Path -LiteralPath $manifestPath -PathType Leaf)) {
    throw "SHA-256 manifest is missing from the retained APK archive."
}

$apiUrl = $env:GITHUB_API_URL.TrimEnd("/")
$repository = $env:GITHUB_REPOSITORY
$headers = @{
    Authorization = "Bearer $($env:GITHUB_TOKEN)"
    Accept = "application/vnd.github+json"
    "X-GitHub-Api-Version" = "2022-11-28"
}

$attempt = if ([string]::IsNullOrWhiteSpace($env:GITHUB_RUN_ATTEMPT)) { "1" } else { $env:GITHUB_RUN_ATTEMPT }
$tag = "sfc-connect-debug-$($env:GITHUB_RUN_ID)-a$attempt"
$targetCommitish = if ([string]::IsNullOrWhiteSpace($env:SFC_TARGET_COMMITISH)) { $env:GITHUB_SHA } else { $env:SFC_TARGET_COMMITISH }
$releasePayload = @{
    tag_name = $tag
    target_commitish = $targetCommitish
    name = "SFC Connect debug export $tag"
    body = @"
Automated QA and Live **debug** APKs from commit $targetCommitish.

This is a private, draft-only engineering export. It is not a production release, is not signed with the production upload key, and must not be distributed to students or staff as a production application.
"@
    draft = $true
    prerelease = $true
} | ConvertTo-Json -Depth 8

$release = Invoke-RestMethod -Method Post -Uri "$apiUrl/repos/$repository/releases" -Headers $headers -ContentType "application/json" -Body $releasePayload
if ($null -eq $release.id -or [string]::IsNullOrWhiteSpace($release.upload_url)) {
    throw "GitHub created no usable draft release record."
}
$uploadTemplate = [string]$release.upload_url
$braceIndex = $uploadTemplate.IndexOf("{")
$uploadBase = if ($braceIndex -ge 0) {
    $uploadTemplate.Substring(0, $braceIndex)
} else {
    $uploadTemplate
}
$uploadBase = $uploadBase.TrimEnd("/")
if ([string]::IsNullOrWhiteSpace($uploadBase) -or -not $uploadBase.StartsWith("https://uploads.github.com/", [StringComparison]::OrdinalIgnoreCase)) {
    throw "GitHub returned an invalid Release asset upload endpoint."
}
foreach ($path in @($qaPath, $livePath, $manifestPath)) {
    $file = Get-Item -LiteralPath $path
    $name = [Uri]::EscapeDataString($file.Name)
    $uri = $uploadBase + "?name=" + $name
    $contentType = if ($file.Extension -eq ".txt") { "text/plain" } else { "application/octet-stream" }
    $asset = Invoke-RestMethod -Method Post -Uri $uri -Headers $headers -InFile $file.FullName -ContentType $contentType
    if ($asset.state -ne "uploaded" -or [int64]$asset.size -ne [int64]$file.Length) {
        throw "GitHub Release asset upload did not verify for $($file.Name)."
    }
    Write-Host ("Uploaded {0} ({1:N0} bytes) to draft release." -f $asset.name, $asset.size)
}

$assets = Invoke-RestMethod -Method Get -Uri "$apiUrl/repos/$repository/releases/$($release.id)/assets?per_page=100" -Headers $headers
foreach ($required in @("sfc-connect-qa-debug.apk", "sfc-connect-live-debug.apk", "MANIFEST.txt")) {
    if (-not (@($assets) | Where-Object { $_.name -eq $required -and $_.state -eq "uploaded" })) {
        throw "Draft release is missing the required uploaded APK asset: $required"
    }
}

if (-not [string]::IsNullOrWhiteSpace($env:GITHUB_STEP_SUMMARY)) {
    Add-Content -LiteralPath $env:GITHUB_STEP_SUMMARY -Value @(
        "## Debug APKs uploaded to a draft GitHub Release",
        "",
        "Both QA and Live debug APKs were uploaded and verified outside the Actions artifact storage pool.",
        "",
        $release.html_url,
        "",
        "This release is draft-only. It is not a production release."
    )
}
Write-Host "Draft release URL: $($release.html_url)"
, '').TrimEnd("/")
if ([string]::IsNullOrWhiteSpace($uploadBase) -or $uploadBase -notmatch "^https://uploads\.github\.com/") {
    throw "GitHub returned an invalid Release asset upload endpoint."
}
foreach ($path in @($qaPath, $livePath, $manifestPath)) {
    $file = Get-Item -LiteralPath $path
    $name = [Uri]::EscapeDataString($file.Name)
    $uri = "$uploadBase?name=$name"
    $contentType = if ($file.Extension -eq ".txt") { "text/plain" } else { "application/octet-stream" }
    $asset = Invoke-RestMethod -Method Post -Uri $uri -Headers $headers -InFile $file.FullName -ContentType $contentType
    if ($asset.state -ne "uploaded" -or [int64]$asset.size -ne [int64]$file.Length) {
        throw "GitHub Release asset upload did not verify for $($file.Name)."
    }
    Write-Host ("Uploaded {0} ({1:N0} bytes) to draft release." -f $asset.name, $asset.size)
}

$assets = Invoke-RestMethod -Method Get -Uri "$apiUrl/repos/$repository/releases/$($release.id)/assets?per_page=100" -Headers $headers
foreach ($required in @("sfc-connect-qa-debug.apk", "sfc-connect-live-debug.apk", "MANIFEST.txt")) {
    if (-not (@($assets) | Where-Object { $_.name -eq $required -and $_.state -eq "uploaded" })) {
        throw "Draft release is missing the required uploaded APK asset: $required"
    }
}

if (-not [string]::IsNullOrWhiteSpace($env:GITHUB_STEP_SUMMARY)) {
    Add-Content -LiteralPath $env:GITHUB_STEP_SUMMARY -Value @(
        "## Debug APKs uploaded to a draft GitHub Release",
        "",
        "Both QA and Live debug APKs were uploaded and verified outside the Actions artifact storage pool.",
        "",
        $release.html_url,
        "",
        "This release is draft-only. It is not a production release."
    )
}
Write-Host "Draft release URL: $($release.html_url)"
