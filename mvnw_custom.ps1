# Maven Wrapper installer
# This is a simplified version of what mvn -N io.takari:maven:wrapper would produce
# to get the project building without a global maven installation.

$ErrorActionPreference = 'Stop'

if ($null -eq (Get-Command "mvn" -ErrorAction SilentlyContinue)) {
    Write-Host "Maven not found in PATH. Using manual download..."
    $MW_VERSION = "3.9.6"
    $MW_URL = "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/$MW_VERSION/apache-maven-$MW_VERSION-bin.zip"
    $MW_DIR = "$HOME/.m2/wrapper/dists/apache-maven-$MW_VERSION-bin"

    if (-not (Test-Path $MW_DIR)) {
        New-Item -ItemType Directory -Force $MW_DIR | Out-Null
        $dest = Join-Path $MW_DIR "maven.zip"
        Write-Host "Downloading Maven $MW_VERSION..."
        Invoke-WebRequest -Uri $MW_URL -OutFile $dest
        Expand-Archive -Path $dest -DestinationPath $MW_DIR
        Remove-Item $dest
    }

    $MVN_BIN = Join-Path $MW_DIR "apache-maven-$MW_VERSION\bin\mvn.cmd"
    Write-Host "Running Maven: $MVN_BIN"
    & $MVN_BIN @args
} else {
    mvn @args
}
