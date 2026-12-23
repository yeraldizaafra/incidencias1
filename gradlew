#!/usr/bin/env sh
set -eu
APP_HOME=$(CDPATH='' cd -- "$(dirname -- "$0")" && pwd)
VERSION=8.9
BASE="${GRADLE_USER_HOME:-$HOME/.gradle}/incidentia-bootstrap"
BIN="$BASE/gradle-$VERSION/bin/gradle"
if [ ! -x "$BIN" ]; then
  mkdir -p "$BASE"
  ZIP="$BASE/gradle-$VERSION-bin.zip"
  URL="https://services.gradle.org/distributions/gradle-$VERSION-bin.zip"
  curl -fL "$URL" -o "$ZIP"
  curl -fL "$URL.sha256" -o "$ZIP.sha256"
  EXPECTED=$(awk '{print $1}' "$ZIP.sha256")
  if command -v sha256sum >/dev/null 2>&1; then ACTUAL=$(sha256sum "$ZIP" | awk '{print $1}'); else ACTUAL=$(shasum -a 256 "$ZIP" | awk '{print $1}'); fi
  [ "$EXPECTED" = "$ACTUAL" ] || { rm -f "$ZIP"; echo "Gradle: SHA-256 incorrecto"; exit 1; }
  unzip -q -o "$ZIP" -d "$BASE"
  rm -f "$ZIP" "$ZIP.sha256"
fi
exec "$BIN" -p "$APP_HOME" "$@"
