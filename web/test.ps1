# Compiles src/, web/src/ and web/test/ and runs the web app's tests. Exit code 1 if any check fails.
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
if (Test-Path out/web-test-classes) { Remove-Item -Recurse -Force out/web-test-classes }
$files = @(Get-ChildItem -Recurse -Path src, web/src, web/test -Filter *.java | Resolve-Path -Relative)
javac --release 17 -encoding UTF-8 -d out/web-test-classes $files
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp out/web-test-classes belanjawise.web.InsightsTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp out/web-test-classes belanjawise.web.SupabaseSyncTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp out/web-test-classes belanjawise.web.WebFeaturesTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp out/web-test-classes belanjawise.web.AssistantTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp out/web-test-classes belanjawise.web.MoneyTest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp out/web-test-classes belanjawise.web.PlanTest
exit $LASTEXITCODE
