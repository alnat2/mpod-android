#!/usr/bin/env bash
set -euo pipefail

BASELINE_CLASSES="com.example.mpod.data.local.dao.AudiobookDaoIntegrationTest,com.example.mpod.playback.AudiobookPlaybackE2ETest,com.example.mpod.playback.PlaybackServiceNotificationTest,com.example.mpod.ui.screens.audiobooks.AudiobooksLayoutTest,com.example.mpod.ui.screens.home.HomeScreenTest,com.example.mpod.ui.components.MiniPlayerTest"

MODE="full"
TARGET_CLASS=""
if [[ $# -eq 1 && "$1" == "--baseline" ]]; then
  MODE="baseline"
  TARGET_CLASS="$BASELINE_CLASSES"
elif [[ $# -eq 1 ]]; then
  MODE="targeted"
  TARGET_CLASS="$1"
elif [[ $# -gt 1 ]]; then
  echo "Usage: $0 [--baseline | fully.qualified.TestClass[,Class2...]]" >&2
  exit 2
fi

REPO_ROOT="$(git rev-parse --show-toplevel)"
cd "$REPO_ROOT"

# Resolve local adb or VirtualBuddy Mac host adb socket.
if [[ -z "${ADB_SERVER_SOCKET:-}" ]]; then
  if adb devices 2>/dev/null | grep -qE '[[:space:]]device([[:space:]]|$)'; then
    :
  elif ADB_SERVER_SOCKET="tcp:192.168.64.1:5037" adb devices 2>/dev/null | grep -qE '[[:space:]]device([[:space:]]|$)'; then
    export ADB_SERVER_SOCKET="tcp:192.168.64.1:5037"
  fi
fi

DEVICE_SERIAL="${ANDROID_SERIAL:-}"
if [[ -z "$DEVICE_SERIAL" ]]; then
  DEVICES=()
  while IFS= read -r serial; do
    [[ -n "$serial" ]] && DEVICES+=("$serial")
  done < <(adb devices 2>/dev/null | tr -d '\r' | awk '$2 == "device" {print $1}')

  if [[ ${#DEVICES[@]} -eq 0 ]]; then
    echo "ERROR: No Android emulator/device connected (checked local adb and tcp:192.168.64.1:5037)." >&2
    exit 1
  elif [[ ${#DEVICES[@]} -gt 1 ]]; then
    echo "ERROR: Multiple Android devices attached (${DEVICES[*]}). Set ANDROID_SERIAL." >&2
    exit 1
  fi
  DEVICE_SERIAL="${DEVICES[0]}"
fi

ADB_ARGS=(-s "$DEVICE_SERIAL")
if [[ "$(adb "${ADB_ARGS[@]}" get-state 2>/dev/null | tr -d '\r')" != "device" ]]; then
  echo "ERROR: Device '$DEVICE_SERIAL' is not online." >&2
  exit 1
fi

PRE_BUILD_FP="$(python3 "$REPO_ROOT/scripts/verification_gate.py" --print-fingerprint)"
if [[ -z "$PRE_BUILD_FP" ]]; then
  echo "ERROR: Unable to compute pre-build verification fingerprint." >&2
  exit 1
fi

./gradlew assembleDebug assembleDebugAndroidTest

adb "${ADB_ARGS[@]}" install -r -t app/build/outputs/apk/debug/app-debug.apk
adb "${ADB_ARGS[@]}" install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

RUNNER_COMPONENT="$(
  adb "${ADB_ARGS[@]}" shell pm list instrumentation 2>/dev/null |
    python3 "$REPO_ROOT/scripts/verification_gate.py" --resolve-runner "com.prod.mpod.test"
)"
if [[ -z "$RUNNER_COMPONENT" ]]; then
  echo "ERROR: Unable to resolve mpod AndroidJUnitRunner for com.prod.mpod.test via pm list instrumentation." >&2
  exit 1
fi

LOG_FILE="$(mktemp)"
trap 'rm -f "$LOG_FILE"' EXIT

if [[ -n "$TARGET_CLASS" ]]; then
  adb "${ADB_ARGS[@]}" shell am instrument -w -r -e class "$TARGET_CLASS" \
    "$RUNNER_COMPONENT" | tr -d '\r' | tee "$LOG_FILE"
else
  adb "${ADB_ARGS[@]}" shell am instrument -w -r \
    "$RUNNER_COMPONENT" | tr -d '\r' | tee "$LOG_FILE"
fi

if grep -qE '^FAILURES!!!$' "$LOG_FILE"; then
  echo "ERROR: Android instrumentation suite reported failures." >&2
  exit 1
fi

TEST_COUNT="$(sed -nE 's/^OK \(([1-9][0-9]*) tests?\)$/\1/p' "$LOG_FILE" | tail -n 1)"
if [[ -z "$TEST_COUNT" ]]; then
  echo "ERROR: Android instrumentation run did not report >= 1 passing tests." >&2
  exit 1
fi

if [[ "$MODE" == "full" || "$MODE" == "baseline" ]]; then
  python3 "$REPO_ROOT/scripts/verification_gate.py" --write-stamp "$TEST_COUNT" "$MODE" --expected-fingerprint "$PRE_BUILD_FP"
fi
