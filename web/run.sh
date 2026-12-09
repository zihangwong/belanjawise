#!/usr/bin/env bash
# Compiles src/ and web/src/ and starts the BelanjaWise web app on port 8080 (or the port given).
# Data is shared with the console version: ./data and ./config.txt in the project folder.
set -e
cd "$(dirname "$0")/.."
# first run: start from the made-up demo data (see demo-data/README.md)
[ -d data ] || cp -r demo-data data
rm -rf out/web-classes
mkdir -p out/web-classes
javac --release 17 -encoding UTF-8 -d out/web-classes $(find src web/src -name '*.java')
java -cp out/web-classes belanjawise.web.WebMain "${1:-8080}"
