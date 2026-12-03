# Compiles src/ and test/ and runs every test. Exit code 1 if any check fails.
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
if (Test-Path out/test-classes) { Remove-Item -Recurse -Force out/test-classes }
# Relative paths: Windows PowerShell 5.1 garbles non-ASCII folder names in absolute paths.
$files = Get-ChildItem -Recurse -Path src, test -Filter *.java | Resolve-Path -Relative
javac --release 17 -encoding UTF-8 -d out/test-classes $files
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp out/test-classes belanjawise.TestMain
exit $LASTEXITCODE
