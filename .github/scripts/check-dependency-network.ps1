$ErrorActionPreference = 'Continue'

$hosts = @(
    'maven-central.storage-download.googleapis.com',
    'repo.maven.apache.org',
    'plugins.gradle.org',
    'dl.google.com'
)

foreach ($hostName in $hosts) {
    Write-Host "Checking DNS: $hostName"
    try {
        Resolve-DnsName -Name $hostName -Type A -ErrorAction Stop |
            Select-Object -First 2 Name, IPAddress |
            Format-Table -AutoSize
    } catch {
        Write-Warning "DNS lookup failed for $hostName : $($_.Exception.Message)"
    }
}

Write-Host 'Checking HTTPS access to Google-hosted Maven Central mirror'
try {
    $response = Invoke-WebRequest -Uri 'https://maven-central.storage-download.googleapis.com/maven2/' -Method Head -UseBasicParsing -TimeoutSec 20
    Write-Host "Google Maven Central mirror HTTPS status: $([int]$response.StatusCode)"
} catch {
    Write-Warning "Google Maven Central mirror HTTPS check failed: $($_.Exception.Message)"
}

Write-Host 'Network diagnostics completed. Gradle will now perform the authoritative dependency check.'
