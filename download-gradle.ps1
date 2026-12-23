param([Parameter(Mandatory=$true)][string]$Destination,[string]$Version="8.9")
$ErrorActionPreference = "Stop"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
New-Item -ItemType Directory -Force -Path $Destination | Out-Null
$base = "https://services.gradle.org/distributions/gradle-$Version-bin.zip"
$zip = Join-Path $Destination "gradle-$Version-bin.zip"
$checksum = "$zip.sha256"
Invoke-WebRequest -UseBasicParsing -Uri $base -OutFile $zip
Invoke-WebRequest -UseBasicParsing -Uri "$base.sha256" -OutFile $checksum
$expected = (Get-Content -LiteralPath $checksum -Raw).Trim().Split()[0].ToLowerInvariant()
$actual = (Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash.ToLowerInvariant()
if ($expected -ne $actual) { Remove-Item $zip -Force; throw "La descarga de Gradle no coincide con su SHA-256." }
Expand-Archive -LiteralPath $zip -DestinationPath $Destination -Force
Remove-Item -LiteralPath $zip,$checksum -Force
