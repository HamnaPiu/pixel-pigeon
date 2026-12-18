#!/usr/bin/env bash
# Fails the build unless the APK asks for the camera and nothing that could reach a network.
set -euo pipefail
apk="$1"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?set ANDROID_HOME}}"
aapt2="$(ls -d "$sdk"/build-tools/*/ | sort -V | tail -1)aapt2"
[ -x "$aapt2" ] || aapt2="$aapt2.exe"

permissions="$("$aapt2" dump permissions "$apk" | tr -d '\r')"
echo "$permissions"

# androidx adds one private, app-only permission; Android never shows it to users.
requested="$(echo "$permissions" | sed -n "s/^uses-permission: name='\([^']*\)'.*/\1/p" |
  grep -v '\.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION$' || true)"

if [ "$requested" != "android.permission.CAMERA" ]; then
  echo "FAIL: expected only android.permission.CAMERA, got: ${requested:-none}" >&2
  exit 1
fi
echo "OK: camera is the only permission; no INTERNET."
