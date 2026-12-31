#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
mvn -B package dependency:build-classpath -Dmdep.outputFile=target/smoke-classpath
mkdir -p target/smoke-classes
javac --release 21 -cp "target/classes:$(cat target/smoke-classpath)" -d target/smoke-classes tools/smoke-test/src/SmokeTest.java
cp tools/smoke-test/plugin.yml target/smoke-classes/
jar --create --file target/EzGeneratorsSmokeTest.jar -C target/smoke-classes .
