# Delete stale CI APK artifacts from previous runs. The runner keeps a
# SHA-256-manifested local copy outside the checkout, so retaining old remote
# debug APK pairs is unnecessary and can exhaust the account-wide Actions quota.
$ErrorActionPreference = "Stop"

$token = $env:GITHUB_TOKEN
$apiUrl = $env:GITHUB_API_URL
$repository = $env:GITHUB_REPOSITORY
$currentRunId = $env:GITHUB_RUN_ID

if ([string]::IsNullOrWhiteSpace($token) -or
    [string]::IsNullOrWhiteSpace($apiUrl) -or
    [string]::IsNullOrWhiteSpace($repository) -or
    [string]::IsNullOrWhiteSpace($currentRunId)) {
    throw "Required GitHub Actions environment values are missing."
}

$apiUrl = $apiUrl.TrimEnd("/")
$headers = @{
    Authorization = "Bearer $token"
    Accept = "application/vnd.github+json"
    "X-GitHub-Api-Version" = "2022-11-28"
}

$artifactNames = @("sfc-connect-qa-debug", "sfc-connect-live-debug")
$allArtifacts = @()
$page = 1
do {
    $uri = "$apiUrl/repos/$repository/actions/artifacts?per_page=100&page=$page"
    $response = Invoke-RestMethod -Method Get -Uri $uri -Headers $headers
    $batch = @($response.artifacts)
    if ($batch.Count -gt 0) {
        $allArtifacts += $batch
    }
    $page++
} while ($batch.Count -eq 100 -and $page -le 100)

if ($page -gt 100) {
    throw "Artifact listing exceeded the 100-page safety bound; refusing to prune an incomplete listing."
}

$byName = @($allArtifacts | Group-Object name | ForEach-Object {
    $bytes = ($_.Group | Measure-Object -Property size_in_bytes -Sum).Sum
    [pscustomobject]@{ Name = $_.Name; Count = $_.Count; MiB = [Math]::Round($bytes / 1MB, 1) }
})
Write-Host "Artifact inventory before APK cleanup:"
$byName | Sort-Object Name | Format-Table -AutoSize

# Delete only these exact, superseded debug artifact names. Never touch release
# assets, screenshots, other workflows, Actions caches, packages, or school data.
$toDelete = @($allArtifacts | Where-Object {
    ($artifactNames -contains $_.name) -and
    ($_.expired -eq $false) -and
    ([string]$_.workflow_run.id -ne [string]$currentRunId) -and
    ($_.workflow_run.status -eq "completed")
})

$deletedBytes = [int64]0
foreach ($artifact in $toDelete) {
    $deleteUri = "$apiUrl/repos/$repository/actions/artifacts/$($artifact.id)"
    Invoke-RestMethod -Method Delete -Uri $deleteUri -Headers $headers | Out-Null
    $deletedBytes += [int64]$artifact.size_in_bytes
    Write-Host "Deleted $($artifact.name) artifact $($artifact.id) from completed run $($artifact.workflow_run.id)."
}

$deletedMiB = [Math]::Round($deletedBytes / 1MB, 1)
Write-Host "Deleted $($toDelete.Count) stale APK artifacts; approximately $deletedMiB MiB requested for reclamation."
Write-Host "GitHub updates usage after its storage recalculation interval; this does not instantly override the account quota."
