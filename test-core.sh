#!/bin/sh
set -eu
cd "$(dirname "$0")"
out=build/core-test
mkdir -p "$out"
src=src/main/java/dev/sunrise/duel
javac --release 17 -encoding UTF-8 -d "$out" "$src/Arena.java" "$src/Rules.java" src/test/java/dev/sunrise/duel/DuelTest.java
java -cp "$out" dev.sunrise.duel.DuelTest
