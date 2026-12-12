#!/usr/bin/env bash
set -euo pipefail

if [ $# -lt 2 ]; then
  echo "usage: tools/receipt_batch.sh <images_dir> <output_dir> [device_serial]" >&2
  exit 1
fi

IMAGES=$(cd "$1" && pwd)
mkdir -p "$2"
OUTPUT=$(cd "$2" && pwd)
if [ $# -ge 3 ]; then export ANDROID_SERIAL="$3"; fi

PKG=com.crunchy.cero
REMOTE=/sdcard/Android/data/$PKG/files/receipt_batch

cd "$(dirname "$0")/.."
./gradlew :app:installDebug :app:installDebugAndroidTest -q

RUNNER="$PKG.test/androidx.test.runner.AndroidJUnitRunner"
TEST=com.crunchy.cero.ai.ReceiptBatchExport

adb shell rm -rf "$REMOTE"
for attempt in 1 2 3 4 5; do
  adb shell am instrument -w -e class "$TEST" "$RUNNER" > /dev/null
  if adb shell ls "$REMOTE/in" > /dev/null 2>&1; then break; fi
  if [ "$attempt" = 5 ]; then echo "the app did not create $REMOTE/in" >&2; exit 1; fi
  sleep 2
done
for image in "$IMAGES"/*; do
  lower=$(printf '%s' "$image" | tr '[:upper:]' '[:lower:]')
  case "$lower" in
    *.jpg|*.jpeg|*.png|*.webp) adb push "$image" "$REMOTE/in/" > /dev/null ;;
  esac
done

adb logcat -c
adb shell am instrument -w -e class "$TEST" "$RUNNER" | tail -2
adb logcat -d -s ReceiptBatch:I | tail -1

adb pull "$REMOTE/out/." "$OUTPUT/" > /dev/null
adb shell rm -rf "$REMOTE"
echo "JSON written to $OUTPUT"
