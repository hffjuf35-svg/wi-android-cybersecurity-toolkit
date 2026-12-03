#!/usr/bin/env sh
# Bootstrap launcher for wi. CI generates the official Gradle Wrapper JAR with
# "gradle wrapper" before invoking this script. For local use, install Gradle 8.9
# or generate the wrapper once with: gradle wrapper --gradle-version 8.9.
set -eu
APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
if [ -f "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" ]; then
  exec java -classpath "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain "$@"
fi
if command -v gradle >/dev/null 2>&1; then
  exec gradle "$@"
fi
echo "Gradle Wrapper JAR is not present. Install Gradle 8.9 and run: gradle wrapper --gradle-version 8.9" >&2
exit 1
