#!/usr/bin/env bash
# Lingkungan build Android di mesin ini. Di-source sebelum memakai gradlew:
#   source tools/env.sh
export JAVA_HOME="$HOME/Data/APP/opt/jdk-21"      # Temurin 21, punya javac
export ANDROID_HOME="$HOME/Data/APP/opt/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/cmdline-tools/latest/bin:$HOME/Data/APP/opt/gradle/gradle-8.11.1/bin:$PATH"
echo "JAVA_HOME=$JAVA_HOME"
echo "ANDROID_HOME=$ANDROID_HOME"
java -version 2>&1 | head -1
