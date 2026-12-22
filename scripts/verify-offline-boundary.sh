#!/usr/bin/env bash
set -euo pipefail

manifest="app/src/main/AndroidManifest.xml"
gradle_file="app/build.gradle.kts"

if [[ ! -f "$manifest" || ! -f "$gradle_file" ]]; then
  echo "Offline-boundary verification could not find the Android manifest or app build file." >&2
  exit 1
fi

if grep -Eq 'android\.permission\.(INTERNET|ACCESS_NETWORK_STATE)' "$manifest"; then
  echo "Network permission detected in the app manifest." >&2
  exit 1
fi

if grep -Eiq 'usesCleartextTraffic[[:space:]]*=[[:space:]]*"true"' "$manifest"; then
  echo "Cleartext network traffic is explicitly enabled." >&2
  exit 1
fi

if grep -Eiq 'implementation.*(firebase|retrofit|okhttp|volley|ktor-client)' "$gradle_file"; then
  echo "A direct network/cloud client dependency was detected in app dependencies." >&2
  exit 1
fi

if ! grep -q 'android:allowBackup="false"' "$manifest"; then
  echo "Android automatic backup must remain disabled for local travel data." >&2
  exit 1
fi

echo "Offline boundary verified: no network permissions or direct network clients; Android backup disabled."
