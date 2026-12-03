#!/usr/bin/env bash
# Compiles src/ and starts BelanjaWise. Data is kept in ./data, the AI key in ./config.txt.
set -e
cd "$(dirname "$0")/.."
rm -rf out/classes
mkdir -p out/classes
javac --release 17 -encoding UTF-8 -d out/classes $(find src -name '*.java')
java -cp out/classes belanjawise.Main
