#!/usr/bin/env bash
# Baut das Addon mit dem Java 21 und der API, die LabyMod selbst mitbringt, und testet es.
set -euo pipefail
cd "$(dirname "$0")"
JDK="$APPDATA/LabyMod/runtime/java-runtime-delta/bin"
LIB="$(cygpath -m "$APPDATA/LabyMod/libraries")"
newest() { ls $1 | sort -V | tail -1; }
GSON="$(newest "$LIB/com/google/code/gson/gson/*/*.jar")"
API="$LIB/net/labymod/LabyMod/4-snapshot/LabyMod-4-snapshot.jar;$(newest "$LIB/net/labymod/laby3d-api/*/*.jar");$(newest "$LIB/org/joml/joml/*/*.jar");$GSON"
rm -rf build && mkdir -p build/classes build/test
"$JDK/javac" -encoding UTF-8 --release 21 -proc:none -Xlint:all,-classfile,-processing -cp "$API" -d build/classes src/main/java/de/bedwarstab/*.java
cp -r src/main/resources/. build/classes/
"$JDK/javac" -encoding UTF-8 -cp "$API;build/classes" -d build/test src/test/java/de/bedwarstab/*.java
"$JDK/java" -cp "$GSON;build/classes;build/test" de.bedwarstab.CoreTest
"$JDK/java" -cp "$API;build/classes;build/test" de.bedwarstab.HitMapTest
"$JDK/java" -cp "$API;build/classes;build/test" de.bedwarstab.SecretFieldTest
"$JDK/java" -Djava.awt.headless=true -cp "$GSON;build/classes;build/test" de.bedwarstab.Preview "$(cygpath -m "$APPDATA/LabyMod/versions/1_8_9.jar")" build
"$JDK/jar" cf build/BedwarsTab-1.1.1.jar -C build/classes .
echo "Fertig: build/BedwarsTab-1.1.1.jar"
