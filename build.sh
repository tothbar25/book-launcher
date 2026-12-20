#!/bin/bash
set -e
cd "$(dirname "$0")"
export JAVA_HOME="$PWD/toolchain/jdk-17.0.21.1+2"
export ANDROID_HOME="$PWD/toolchain/android-sdk"
export GRADLE_OPTS="-XX:MaxMetaspaceSize=512m -Xms256m -Xmx1536m -Dfile.encoding=UTF-8"
toolchain/gradle-8.14.3/bin/gradle --max-workers=1 "$@"
