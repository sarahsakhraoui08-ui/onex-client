#!/bin/sh
# Compiles and tests everything that does not need Minecraft. Usage: GSON=/path/gson.jar ./test-core.sh
set -e
GSON=${GSON:-$(ls /opt/gradle/lib/gson-*.jar /opt/gradle/lib/plugins/gson-*.jar 2>/dev/null | head -1)}
OUT=$(mktemp -d)
javac -Xlint:all -d "$OUT" -cp "$GSON" $(find src/main/java -name '*.java' ! -path '*/dev/onex/client/OnexClient.java' ! -name McCanvas.java ! -name '*Screen.java' ! -name Game[ER]*.java) src/test/java/CoreTest.java
java -cp "$OUT:$GSON" CoreTest
