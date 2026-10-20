#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
python3 tools/verify_android_architecture.py
python3 tools/test_android_content.py
npm test
cd android
./gradlew :core:test :adapters:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug :app:lintDebug --console=plain
if [[ "${1:-}" == "--connected" ]]; then
    ./gradlew :adapters:connectedDebugAndroidTest :app:connectedDebugAndroidTest --console=plain
fi
