#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_ROOT"

printf '%s\n' \
    'Running JVM unit tests (no emulator required).' \
    'JUnit XML: app/build/test-results/testDebugUnitTest/TEST-*.xml' \
    'HTML report: app/build/reports/tests/testDebugUnitTest/index.html'

exec bash ./gradlew \
    --no-daemon \
    --console=plain \
    --stacktrace \
    :app:testDebugUnitTest \
    "$@"