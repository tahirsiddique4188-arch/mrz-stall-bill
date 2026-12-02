#!/bin/sh
set -e

APP_HOME=$( cd "${APP_HOME:-./}" && pwd -P )
WRAPPER_DIR="$APP_HOME/gradle/wrapper"
CLASSPATH="$WRAPPER_DIR/gradle-wrapper.jar"
WRAPPER_JAR_URL="https://raw.githubusercontent.com/gradle/gradle/v8.11.1/gradle/wrapper/gradle-wrapper.jar"

if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
  JAVACMD="$JAVA_HOME/bin/java"
else
  JAVACMD="java"
fi

if [ ! -f "$CLASSPATH" ]; then
  mkdir -p "$WRAPPER_DIR"
  echo "Bootstrapping gradle-wrapper.jar..."
  if command -v curl >/dev/null 2>&1 && curl -fsSL "$WRAPPER_JAR_URL" -o "$CLASSPATH"; then
    echo "Downloaded gradle-wrapper.jar successfully."
  elif command -v wget >/dev/null 2>&1 && wget -qO "$CLASSPATH" "$WRAPPER_JAR_URL"; then
    echo "Downloaded gradle-wrapper.jar successfully."
  elif command -v gradle >/dev/null 2>&1; then
    gradle wrapper --gradle-version 8.11.1
  else
    echo "ERROR: Could not bootstrap gradle-wrapper.jar (no curl, wget, or gradle found)." >&2
    exit 1
  fi
fi

exec "$JAVACMD" -Xmx64m -Xms64m \
  "-Dorg.gradle.appname=gradlew" \
  -classpath "$CLASSPATH" \
  org.gradle.wrapper.GradleWrapperMain "$@"
