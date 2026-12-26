#!/bin/bash
# Manual JUnitCore harness for fold-duo-v202 (Gradle test executor is
# broken in this environment — see HANDOVER v214/v215 build notes).
set -u
ROOT="$HOME/workspace/fold-duo-v202"
cd "$ROOT"
JAVA="$ROOT/toolchain/jdk-17.0.21.1+2/bin/java"
JAVAC="$ROOT/toolchain/jdk-17.0.21.1+2/bin/javac"
CP="$(cat /tmp/testtaskcp.txt)"
if [ ! -f /tmp/RunAll.class ]; then
  cp "$ROOT/harness/RunAll.java" /tmp/RunAll.java
  "$JAVAC" -cp "$CP" -d /tmp /tmp/RunAll.java || exit 2
fi
CLASSES=$(cd app/build/tmp/kotlin-classes/debugUnitTest &&
  find . -name '*Test.class' ! -name '*$*' | sed 's|^\./||; s|\.class$||; s|/|.|g' | sort)
if [ "${1:-}" = "--list" ]; then echo "$CLASSES" | wc -l; echo "$CLASSES"; exit 0; fi
if [ $# -gt 0 ]; then CLASSES="$*"; fi
"$JAVA" -cp "/tmp:$CP" RunAll $CLASSES
