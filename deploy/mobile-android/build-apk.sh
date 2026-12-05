#!/usr/bin/env bash
set -euo pipefail

# Build Native Android APK (Kotlin + Jetpack Compose) & Run Unit Tests
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR/../../android"
if [ -x ./gradlew ]; then
    ./gradlew testDebugUnitTest assembleDebug
else
    gradle testDebugUnitTest assembleDebug
fi
