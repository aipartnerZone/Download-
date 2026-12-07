#!/usr/bin/env bash
set -euo pipefail

echo "=== Building Download Zone APK ==="

if [ ! -f debug.keystore ] && [ -f debug.keystore.base64 ]; then
  echo "Decoding debug.keystore from debug.keystore.base64..."
  base64 -d debug.keystore.base64 > debug.keystore
fi

if [ -x ./gradlew ]; then
  ./gradlew :app:assembleDebug
else
  gradle :app:assembleDebug
fi

cp app/build/outputs/apk/debug/app-debug.apk DownloadZone-debug.apk
echo "SUCCESS! APK created at: DownloadZone-debug.apk"
