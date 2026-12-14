#!/usr/bin/env bash
# Nyalakan emulator headless, pasang APK debug, ambil screenshot.
#   bash tools/emulator-up.sh
set -eu
source "$(dirname "$0")/env.sh" > /dev/null
export XDG_RUNTIME_DIR="${XDG_RUNTIME_DIR:-/run/user/$(id -u)}"
export DBUS_SESSION_BUS_ADDRESS="${DBUS_SESSION_BUS_ADDRESS:-unix:path=$XDG_RUNTIME_DIR/bus}"
export DISPLAY="${DISPLAY:-:0}"
export WAYLAND_DISPLAY="${WAYLAND_DISPLAY:-wayland-1}"

AVD="${AVD:-pena35}"
APK="app/build/outputs/apk/debug/app-debug.apk"
BUKTI="docs/bukti"
mkdir -p "$BUKTI"

if ! avdmanager list avd 2>/dev/null | grep -q "Name: $AVD"; then
    echo "== buat AVD $AVD"
    echo no | avdmanager create avd -n "$AVD" \
        -k "system-images;android-35;google_apis;x86_64" -d pixel_6
fi

if ! adb devices | grep -q "emulator-.*device"; then
    echo "== jalankan emulator (headless)"
    nohup emulator -avd "$AVD" -no-window -no-audio -no-boot-anim \
        -gpu host -cores 2 -memory 1536 -accel on -no-metrics > /tmp/emulator.log 2>&1 &
fi

echo "== tunggu boot selesai"
adb wait-for-device
for i in $(seq 1 90); do
    [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && break
    sleep 2
done
adb shell input keyevent 82 > /dev/null 2>&1 || true
echo "boot_completed=$(adb shell getprop sys.boot_completed | tr -d '\r')"

echo "== pasang APK"
adb install -r "$APK"

echo "== jalankan aplikasi"
adb shell am start -n id.ac.its.abdurrauf.pena/.MainActivity
sleep 6

echo "== screenshot"
adb exec-out screencap -p > "$BUKTI/beranda-mock.png"
ls -l "$BUKTI/beranda-mock.png"

echo "== log aplikasi (10 baris terakhir)"
adb logcat -d -t 40 | grep -iE "pena|AndroidRuntime" | tail -10 || true
