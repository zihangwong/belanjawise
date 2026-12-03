#!/usr/bin/env bash
# Compiles src/ and test/ and runs every test. Exit code 1 if any check fails.
set -e
cd "$(dirname "$0")/.."
rm -rf out/test-classes
mkdir -p out/test-classes
javac --release 17 -encoding UTF-8 -d out/test-classes $(find src test -name '*.java')
java -cp out/test-classes belanjawise.TestMain
