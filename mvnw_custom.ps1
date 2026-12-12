$ErrorActionPreference = 'Stop'

# Load environment variables from .env
$envFile = Join-Path $PSScriptRoot ".env"

if (Test-Path $envFile) {
    Get-Content $envFile | ForEach-Object {
        $line = $_.Trim()

        if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
            $parts = $line -split "=", 2
            $name = $parts[0].Trim()
            $value = $parts[1].Trim()

            if ($name -match '^[A-Za-z_][A-Za-z0-9_]*$') {
                if (($value.StartsWith('"') -and $value.EndsWith('"')) -or
                    ($value.StartsWith("'") -and $value.EndsWith("'"))) {
                    $value = $value.Substring(1, $value.Length - 2)
                }

                # Existing process environment variables take precedence.
                if ([string]::IsNullOrWhiteSpace(
                    [Environment]::GetEnvironmentVariable($name, "Process")
                )) {
                    [Environment]::SetEnvironmentVariable($name, $value, "Process")
                }
            }
        }
    }

    Write-Host ".env configuration loaded." -ForegroundColor Green
}

# Launch Maven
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
    exit $LASTEXITCODE
} else {
    mvn @args
    exit $LASTEXITCODE
}
