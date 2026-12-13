#!/bin/sh
# Compiles the POC and runs the engine tests (needs JDK 21+, no other dependencies).
set -e
cd "$(dirname "$0")"
rm -rf out
javac -d out/main $(find src/main -name '*.java')
javac -cp out/main -d out/test $(find src/test -name '*.java')
java -cp out/main:out/test com.wissen.trust.EngineTest
