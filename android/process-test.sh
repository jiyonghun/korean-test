#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
adb_bin="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
serial="${1:?실행할 시험용 에뮬레이터 serial을 지정하세요}"
package=com.signkorean.prototype
"$adb_bin" -s "$serial" install -r app/build/outputs/apk/debug/app-debug.apk
"$adb_bin" -s "$serial" install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
for stage in seed verify; do
    output=$("$adb_bin" -s "$serial" shell am instrument -w -e class com.signkorean.app.NativeProcessPersistenceTest -e stage "$stage" "$package.test/androidx.test.runner.AndroidJUnitRunner")
    printf '%s\n' "$output"
    [[ "$output" == *"OK (1 test)"* ]] || exit 1
    if [[ "$stage" == seed ]]; then
        "$adb_bin" -s "$serial" shell am force-stop "$package"
    fi
done
