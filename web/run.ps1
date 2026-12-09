# Compiles src/ and web/src/ and starts the BelanjaWise web app on port 8080 (or the port given).
# Data is shared with the console version: .\data and .\config.txt in the project folder.
param([int]$Port = 8080)
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
# first run: start from the made-up demo data (see demo-data/README.md)
if (-not (Test-Path data)) { Copy-Item -Recurse demo-data data }
if (Test-Path out/web-classes) { Remove-Item -Recurse -Force out/web-classes }
# Relative paths: Windows PowerShell 5.1 garbles non-ASCII folder names in absolute paths.
$files = @(Get-ChildItem -Recurse -Path src, web/src -Filter *.java | Resolve-Path -Relative)
javac --release 17 -encoding UTF-8 -d out/web-classes $files
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp out/web-classes belanjawise.web.WebMain $Port
