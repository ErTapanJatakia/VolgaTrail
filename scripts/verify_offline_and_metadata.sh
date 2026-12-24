#!/usr/bin/env bash
set -euo pipefail

VARIANT="${1:-debug}"
if [[ "$VARIANT" != "debug" && "$VARIANT" != "release" ]]; then
  echo "ERROR: Variant must be 'debug' or 'release' (got: '$VARIANT')" >&2
  exit 1
fi

CAP_VARIANT="$(tr '[:lower:]' '[:upper:]' <<< "${VARIANT:0:1}")${VARIANT:1}"
APK_PATH="${2:-app/build/outputs/apk/${VARIANT}/app-${VARIANT}.apk}"
MERGED_MANIFEST="app/build/intermediates/merged_manifests/${VARIANT}/process${CAP_VARIANT}Manifest/AndroidManifest.xml"
OUTPUT_METADATA="app/build/outputs/apk/${VARIANT}/output-metadata.json"

if [[ ! -f "$APK_PATH" ]]; then
  echo "ERROR: APK not found at '$APK_PATH'" >&2
  exit 1
fi

if [[ ! -f "$MERGED_MANIFEST" ]]; then
  echo "ERROR: Merged manifest not found at '$MERGED_MANIFEST'" >&2
  exit 1
fi

if [[ ! -f "$OUTPUT_METADATA" ]]; then
  echo "ERROR: output-metadata.json not found at '$OUTPUT_METADATA'" >&2
  exit 1
fi

echo "==> Checking Gradle & Kotlin sources for prohibited network/cloud/analytics dependencies"
FORBIDDEN_DEPS_REGEX='retrofit|okhttp|ktor|volley|firebase|com\.google\.android\.gms|billingclient|admob|play-services-ads|appsflyer|amplitude|mixpanel|facebook\.ads|crashlytics'
if grep -rnEI "$FORBIDDEN_DEPS_REGEX" build.gradle.kts app/build.gradle.kts settings.gradle.kts; then
  echo "ERROR: Prohibited network/cloud/analytics/billing dependency found in Gradle config" >&2
  exit 1
fi

FORBIDDEN_NET_REGEX='HttpURLConnection|HttpsURLConnection|java\.net\.Socket|java\.net\.ServerSocket|DatagramSocket|android\.webkit\.WebView'
if grep -rnEI "$FORBIDDEN_NET_REGEX" app/src/main; then
  echo "ERROR: Prohibited networking or WebView API usage found in app/src/main" >&2
  exit 1
fi

echo "==> Verifying merged manifest offline & privacy boundary ($MERGED_MANIFEST)"
python3 - "$MERGED_MANIFEST" "$OUTPUT_METADATA" <<'PY'
import json
import sys
import xml.etree.ElementTree as ET

manifest_path, meta_path = sys.argv[1], sys.argv[2]
android_ns = "{http://schemas.android.com/apk/res/android}"

tree = ET.parse(manifest_path)
root = tree.getroot()

package_attr = root.attrib.get("package", "")
version_code = root.attrib.get(f"{android_ns}versionCode", "")
version_name = root.attrib.get(f"{android_ns}versionName", "")

assert package_attr == "com.volgatrail.app", f"Expected package com.volgatrail.app, got {package_attr!r}"
assert version_code == "1", f"Expected versionCode '1', got {version_code!r}"
assert version_name == "1.0.0", f"Expected versionName '1.0.0', got {version_name!r}"

app_elem = root.find("application")
assert app_elem is not None, "Missing <application> in merged manifest"
allow_backup = app_elem.attrib.get(f"{android_ns}allowBackup", "")
assert allow_backup.lower() == "false", f"Expected android:allowBackup='false', got {allow_backup!r}"

allowed_perms = {"com.volgatrail.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"}
found_perms = set()
for tag in ("uses-permission", "uses-permission-sdk-23"):
    for elem in root.findall(tag):
        name = elem.attrib.get(f"{android_ns}name", "")
        if name:
            found_perms.add(name)

disallowed = sorted(p for p in found_perms if p not in allowed_perms)
assert not disallowed, f"Disallowed permissions in merged manifest: {disallowed}"

with open(meta_path, "r", encoding="utf-8") as f:
    meta = json.load(f)

assert meta.get("applicationId") == "com.volgatrail.app", (
    f"output-metadata applicationId mismatch: {meta.get('applicationId')!r}"
)
elements = meta.get("elements", [])
assert elements, "output-metadata elements is empty"
elem0 = elements[0]
assert str(elem0.get("versionCode")) == "1", f"output-metadata versionCode mismatch: {elem0.get('versionCode')!r}"
assert elem0.get("versionName") == "1.0.0", f"output-metadata versionName mismatch: {elem0.get('versionName')!r}"

print(f"Merged manifest OK: package={package_attr}, versionCode={version_code}, versionName={version_name}, allowBackup={allow_backup}, perms={sorted(found_perms)}")
PY

SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
APKANALYZER_BIN=""
if command -v apkanalyzer >/dev/null 2>&1; then
  APKANALYZER_BIN="$(command -v apkanalyzer)"
elif [[ -n "$SDK_ROOT" ]]; then
  APKANALYZER_BIN="$(find "$SDK_ROOT" -maxdepth 4 -type f -name apkanalyzer 2>/dev/null | head -n 1 || true)"
fi

if [[ -n "$APKANALYZER_BIN" ]]; then
  echo "==> Verifying compiled APK metadata with $APKANALYZER_BIN ($APK_PATH)"
  APP_ID="$("$APKANALYZER_BIN" manifest application-id "$APK_PATH" | tr -d '[:space:]')"
  VER_NAME="$("$APKANALYZER_BIN" manifest version-name "$APK_PATH" | tr -d '[:space:]')"
  VER_CODE="$("$APKANALYZER_BIN" manifest version-code "$APK_PATH" | tr -d '[:space:]')"
  APK_PERMS="$("$APKANALYZER_BIN" manifest permissions "$APK_PATH")"

  echo "APK applicationId=$APP_ID versionName=$VER_NAME versionCode=$VER_CODE"
  test "$APP_ID" = "com.volgatrail.app" || { echo "ERROR: APK applicationId is '$APP_ID'" >&2; exit 1; }
  test "$VER_NAME" = "1.0.0" || { echo "ERROR: APK versionName is '$VER_NAME'" >&2; exit 1; }
  test "$VER_CODE" = "1" || { echo "ERROR: APK versionCode is '$VER_CODE'" >&2; exit 1; }

  while IFS= read -r perm; do
    perm_trimmed="$(echo "$perm" | tr -d '[:space:]')"
    [[ -z "$perm_trimmed" ]] && continue
    if [[ "$perm_trimmed" != "com.volgatrail.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION" ]]; then
      echo "ERROR: Disallowed permission in APK: $perm_trimmed" >&2
      exit 1
    fi
  done <<< "$APK_PERMS"

  "$APKANALYZER_BIN" manifest print "$APK_PATH" | grep -q 'android:allowBackup="false"' || {
    echo "ERROR: Compiled APK manifest missing android:allowBackup=\"false\"" >&2
    exit 1
  }
else
  echo "WARNING: apkanalyzer binary not found in PATH or ANDROID_HOME/ANDROID_SDK_ROOT; verified merged manifest + output-metadata.json."
fi

echo "==> Offline privacy and APK metadata verification PASSED for variant=$VARIANT"
