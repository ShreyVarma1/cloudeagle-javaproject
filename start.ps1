param(
    [Parameter(Mandatory = $false)]
    [string]$GitHubToken
)

$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$toolsDir = Join-Path $projectRoot ".tools"
$mavenVersion = "3.9.9"
$mavenHome = Join-Path $toolsDir "apache-maven-$mavenVersion"
$mvnCmd = Join-Path $mavenHome "bin\\mvn.cmd"

if (-not (Test-Path $mvnCmd)) {
    New-Item -ItemType Directory -Path $toolsDir -Force | Out-Null
    $zipPath = Join-Path $toolsDir "apache-maven-$mavenVersion-bin.zip"
    $downloadUrl = "https://archive.apache.org/dist/maven/maven-3/$mavenVersion/binaries/apache-maven-$mavenVersion-bin.zip"

    Write-Host "Downloading Maven $mavenVersion..."
    Invoke-WebRequest -Uri $downloadUrl -OutFile $zipPath

    Write-Host "Extracting Maven..."
    Expand-Archive -Path $zipPath -DestinationPath $toolsDir -Force
}

if ([string]::IsNullOrWhiteSpace($GitHubToken)) {
    $GitHubToken = $env:GITHUB_TOKEN
}

if ([string]::IsNullOrWhiteSpace($GitHubToken)) {
    $GitHubToken = Read-Host "Enter GitHub token (PAT)"
}

if ([string]::IsNullOrWhiteSpace($GitHubToken)) {
    throw "GitHub token is required."
}

$env:GITHUB_TOKEN = $GitHubToken

Write-Host "Starting API on http://localhost:8080 ..."
& $mvnCmd spring-boot:run
