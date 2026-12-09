#!/usr/bin/env bash
# Compiles src/, web/src/ and web/test/ and runs the web app's tests. Exit code 1 if any check fails.
set -e
cd "$(dirname "$0")/.."
rm -rf out/web-test-classes
mkdir -p out/web-test-classes
javac --release 17 -encoding UTF-8 -d out/web-test-classes $(find src web/src web/test -name '*.java')
java -cp out/web-test-classes belanjawise.web.InsightsTest
java -cp out/web-test-classes belanjawise.web.SupabaseSyncTest
java -cp out/web-test-classes belanjawise.web.WebFeaturesTest
java -cp out/web-test-classes belanjawise.web.AssistantTest
java -cp out/web-test-classes belanjawise.web.MoneyTest
java -cp out/web-test-classes belanjawise.web.PlanTest
