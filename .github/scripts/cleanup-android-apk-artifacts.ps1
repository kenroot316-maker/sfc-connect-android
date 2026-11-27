# Retain one previous complete QA/Live APK pair and prune only superseded
# Android debug artifacts. This runs after a successful build/signature check.
$ErrorActionPreference = "Stop"

try {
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

    # Only artifacts with these exact names are eligible. Do not touch unrelated
    # workflows, files, packages, source artifacts, or any school data.
    $eligible = @($allArtifacts | Where-Object {
        ($artifactNames -contains $_.name) -and
        ($_.expired -eq $false) -and
        ($null -ne $_.workflow_run) -and
        ([string]$_.workflow_run.id -ne [string]$currentRunId)
    })

    $completePairs = @()
    foreach ($group in @($eligible | Group-Object { [string]$_.workflow_run.id })) {
        $qa = @($group.Group | Where-Object { $_.name -eq "sfc-connect-qa-debug" })
        $live = @($group.Group | Where-Object { $_.name -eq "sfc-connect-live-debug" })
        if ($qa.Count -gt 0 -and $live.Count -gt 0) {
            $latestTimestamp = ($group.Group | ForEach-Object {
                [DateTimeOffset]::Parse($_.created_at)
            } | Measure-Object -Maximum).Maximum

            $completePairs += [pscustomobject]@{
                RunId = [string]$group.Name
                CreatedAt = $latestTimestamp
                Artifacts = @($group.Group)
            }
        }
    }

    if ($completePairs.Count -eq 0) {
        Write-Warning "No previous complete QA/Live artifact pair was found. Skipping cleanup."
        exit 0
    }

    $keepPair = $completePairs | Sort-Object CreatedAt -Descending | Select-Object -First 1
    $keepIds = @($keepPair.Artifacts | ForEach-Object { [string]$_.id })
    $toDelete = @($eligible | Where-Object { $keepIds -notcontains [string]$_.id })

    Write-Host "Keeping previous complete QA/Live pair from run $($keepPair.RunId)."
    Write-Host "Keeping artifact IDs: $($keepIds -join ', ')"
    Write-Host "Superseded matching artifacts to delete: $($toDelete.Count)"

    $deletedBytes = [int64]0
    foreach ($artifact in $toDelete) {
        $deleteUri = "$apiUrl/repos/$repository/actions/artifacts/$($artifact.id)"
        Invoke-RestMethod -Method Delete -Uri $deleteUri -Headers $headers | Out-Null
        $deletedBytes += [int64]$artifact.size_in_bytes
        Write-Host "Deleted $($artifact.name) artifact $($artifact.id) from run $($artifact.workflow_run.id)."
    }

    $deletedMiB = [Math]::Round($deletedBytes / 1MB, 1)
    Write-Host "Artifact retention cleanup finished. Approximate space requested for reclamation: $deletedMiB MiB."
    Write-Host "GitHub may take several hours to recalculate available artifact storage."
}
catch {
    # This is a housekeeping step only. The build/test/signature results remain
    # authoritative; upload steps will report quota/permission problems.
    Write-Warning "Artifact cleanup was not completed: $($_.Exception.Message)"
    exit 0
}
