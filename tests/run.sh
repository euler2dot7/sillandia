#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# Runs the rule tests with nothing but a JDK (no Android SDK, no test library).
# Compiling only domain + presentation + the content tables also proves that
# those layers do not depend on Android.
set -e
cd "$(dirname "$0")/.."
SRC=app/src/main/java/it/sillabe/sillandia
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
javac -Xlint:all -Werror -d "$OUT" \
    $(find $SRC/domain $SRC/presentation -name '*.java') \
    $SRC/data/ItalianContent.java $SRC/data/RussianContent.java $SRC/data/EnglishContent.java \
    $SRC/data/ClipFiles.java \
    tests/it/sillabe/sillandia/*.java
java -cp "$OUT" -Dassets=app/src/main/assets it.sillabe.sillandia.AllTests
