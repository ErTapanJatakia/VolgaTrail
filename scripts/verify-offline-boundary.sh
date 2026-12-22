#!/usr/bin/env bash
set -euo pipefail

manifest="app/src/main/AndroidManifest.xml"
gradle_file="app/build.gradle.kts"

if [[ ! -f "$manifest" || ! -f "$gradle_file" ]]; then
  echo "Offline-boundary verification could not find the Android manifest or app build file." >&2
  exit 1
fi

if grep -Eq 'android\\.permission\\.(INTERNET|ACCESS_NETWORK_STATE)' "$manifest"; then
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

# Inspect the merged manifests produced by the Android manifest merger.
if [[ ! -d "app/build/intermediates" ]]; then
  echo "Android build intermediates are missing; merged manifest inspection cannot run." >&2
  exit 1
fi

mapfile -t merged_manifests < <(
  find app/build/intermediates -type f -path '*/merged_manifest/*/AndroidManifest.xml' -print
)
if [[ ${#merged_manifests[@]} -eq 0 ]]; then
  echo "No merged Android manifest was found; refusing to pass an incomplete offline-boundary check." >&2
  exit 1
fi

for merged_manifest in "${merged_manifests[@]}"; do
  if grep -Eq 'android\\.permission\\.(INTERNET|ACCESS_NETWORK_STATE)' "$merged_manifest"; then
    echo "A merged dependency manifest introduces a network permission: $merged_manifest" >&2
    exit 1
  fi
  if grep -Eiq 'usesCleartextTraffic[[:space:]]*=[[:space:]]*"true"' "$merged_manifest"; then
    echo "A merged manifest enables cleartext network traffic: $merged_manifest" >&2
    exit 1
  fi
done

if ! grep -q 'android:allowBackup="false"' "$manifest"; then
  echo "Android automatic backup must remain disabled for local travel data." >&2
  exit 1
fi

echo "Offline boundary verified: inspected ${#merged_manifests[@]} merged manifest(s); no network permissions or direct network clients; Android backup disabled."
