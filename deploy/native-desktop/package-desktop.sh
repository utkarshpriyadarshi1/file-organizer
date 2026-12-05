#!/usr/bin/env bash
set -euo pipefail

# Build Native Desktop App Executables (AppImage / .deb / .dmg / .exe)
# Optional args: --portable | --win | --mac | --linux
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
node "$SCRIPT_DIR/../../scripts/build.js" "$@"
