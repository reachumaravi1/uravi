#!/bin/sh
# Compiles and starts the POC at http://localhost:${PORT:-8080} (needs JDK 21+, no other dependencies).
set -e
cd "$(dirname "$0")"
rm -rf out/main
javac -d out/main $(find src/main -name '*.java')
exec java -Dweb.root=web -cp out/main com.wissen.trust.Server
