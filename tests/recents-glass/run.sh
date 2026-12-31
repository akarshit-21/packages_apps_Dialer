#!/usr/bin/env bash
set -euo pipefail
here="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
root="$(cd -- "$here/../.." && pwd)"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
"${KOTLINC:-kotlinc}" "$root/java/com/android/dialer/expressive/RecentsGlassNavigation.kt" \
    "$here/GlassNavigationTest.kt" -include-runtime -d "$tmp/glass-navigation-tests.jar"
java -jar "$tmp/glass-navigation-tests.jar"
