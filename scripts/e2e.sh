#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

PHONE_AVD="${PHONE_AVD:-Medium_Phone_API_36.1}"
WEAR_AVD="${WEAR_AVD:-Wear_OS_XL_Round}"
PHONE_SERIAL="${PHONE_SERIAL:-emulator-5554}"
WEAR_SERIAL="${WEAR_SERIAL:-emulator-5556}"
STARTED_PHONE=0
STARTED_WEAR=0

device_online() {
  adb -s "$1" get-state >/dev/null 2>&1
}

cleanup() {
  if [[ "$STARTED_PHONE" == "1" ]]; then
    android emulator stop "$PHONE_AVD" >/dev/null 2>&1 || true
  fi
  if [[ "$STARTED_WEAR" == "1" ]]; then
    android emulator stop "$WEAR_AVD" >/dev/null 2>&1 || true
  fi
}
trap cleanup EXIT

SKIP_WEAR=0
for arg in "$@"; do
  if [[ "$arg" == "--skip-wear" ]]; then
    SKIP_WEAR=1
  fi
done

if [[ "${SKIP_BUILD:-0}" != "1" ]]; then
  echo "🔨 APK'lar derleniyor..."
  ./gradlew :app:assembleDebug :wear:assembleDebug --console=plain -q
fi

if ! device_online "$PHONE_SERIAL"; then
  echo "📱 Telefon emülatörü başlatılıyor: $PHONE_AVD"
  android emulator start "$PHONE_AVD"
  STARTED_PHONE=1
fi

if [[ "$SKIP_WEAR" != "1" ]] && ! device_online "$WEAR_SERIAL"; then
  echo "⌚ Wear emülatörü başlatılıyor: $WEAR_AVD"
  android emulator start "$WEAR_AVD"
  STARTED_WEAR=1
fi

python3 scripts/e2e_test.py \
  --phone "$PHONE_SERIAL" \
  --wear "$WEAR_SERIAL" \
  --artifacts "${E2E_ARTIFACTS:-build/e2e}" \
  "$@"
