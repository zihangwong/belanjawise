# Compiles src/ and starts BelanjaWise. Data is kept in .\data, the AI key in .\config.txt.
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
if (Test-Path out/classes) { Remove-Item -Recurse -Force out/classes }
# Relative paths: Windows PowerShell 5.1 garbles non-ASCII folder names in absolute paths.
$files = Get-ChildItem -Recurse -Path src -Filter *.java | Resolve-Path -Relative
javac --release 17 -encoding UTF-8 -d out/classes $files
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp out/classes belanjawise.Main
