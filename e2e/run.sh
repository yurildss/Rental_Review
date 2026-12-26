#!/usr/bin/env bash
# Runs the end-to-end tests with no manual step: starts a windowless Android emulator of its own
# and a local Firebase (Auth + Firestore), runs the tests and shuts both down.
#
# Usage: e2e/run.sh [test class or class#method]
# Needs Node 22+, Java 21+ in the PATH, and an Android SDK with the image below.
set -euo pipefail
cd "$(dirname "$0")/.."

export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
# avdmanager and the emulator do not always agree on the default
export ANDROID_AVD_HOME="${ANDROID_AVD_HOME:-$HOME/.android/avd}"
mkdir -p "$ANDROID_AVD_HOME"
IMAGE="system-images;android-36;google_apis;x86_64"
AVD=rental_e2e_36 # a new image needs a new name, or the old device is reused
PORT=5584
export ANDROID_SERIAL="emulator-$PORT" # Gradle must not touch any other connected device
ADB="$ANDROID_HOME/platform-tools/adb"
LOG="$(mktemp)"

# Not "adb devices", which keeps listing an emulator for a while after it closes
if (exec 3<>"/dev/tcp/127.0.0.1/$PORT") 2>/dev/null; then
    echo "$ANDROID_SERIAL is already running" >&2
    exit 1
fi
if ! "$ANDROID_HOME/emulator/emulator" -list-avds | grep -qx "$AVD"; then
    echo no | "$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager" create avd -n "$AVD" -k "$IMAGE" -d pixel_6
fi

# Behind UTC on purpose: dates picked in the calendar were once saved a day early there
"$ANDROID_HOME/emulator/emulator" -avd "$AVD" -port "$PORT" -no-window -no-audio -no-boot-anim \
    -no-snapshot -wipe-data -partition-size 4096 -memory 2048 -gpu swiftshader -timezone America/Sao_Paulo >"$LOG" 2>&1 &
EMULATOR_PID=$!
stop_emulator() {
    trap - EXIT INT TERM
    "$ADB" emu kill >/dev/null 2>&1 || true
    for _ in $(seq 15); do
        kill -0 "$EMULATOR_PID" 2>/dev/null || return 0
        sleep 1
    done
    kill -9 "$EMULATOR_PID" 2>/dev/null || true
}
trap stop_emulator EXIT
trap 'exit 130' INT TERM

echo "Waiting for the Android emulator (log: $LOG)"
for second in $(seq 180); do
    kill -0 "$EMULATOR_PID" 2>/dev/null || { cat "$LOG" >&2; exit 1; }
    # The network comes up some seconds after Android, and without it no test reaches Firebase
    [ "$("$ADB" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] &&
        "$ADB" shell ip route get 10.0.2.2 >/dev/null 2>&1 && booted=1 && break
    # Sometimes the Wi-Fi never connects by itself
    if ((second % 40 == 0)); then
        echo "No network yet, restarting the Wi-Fi of the emulator"
        "$ADB" shell "svc wifi disable; sleep 2; svc wifi enable" >/dev/null 2>&1 || true
    fi
    sleep 1
done
[ "${booted:-}" = 1 ] || { echo "The Android emulator did not start" >&2; exit 1; }
for scale in window_animation_scale transition_animation_scale animator_duration_scale; do
    "$ADB" shell settings put global "$scale" 0
done

FILTER="${1:+-Pandroid.testInstrumentationRunnerArguments.class=com.example.rentalreview.$1}"
# A "demo-" project can never reach real Firebase resources
npx --yes firebase-tools@15.40.0 emulators:exec --config e2e/firebase.json --project demo-rental-review \
    --only auth,firestore "./gradlew connectedDebugAndroidTest $FILTER"
