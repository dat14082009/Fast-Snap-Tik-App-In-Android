#!/bin/bash
# Type-checks the extractor sources (everything that does not need AndroidX) with the real Kotlin compiler,
# against Android SDK 23 stubs, an old coroutines jar and sandbox-only OkHttp stand-ins.
# Prints one normalized error message per line (file and line numbers removed) so two layouts can be diffed.
# Usage: bash dev-tests/typecheck.sh [project-root]   (default: the project this script lives in)
ROOT=${1:-"$(cd "$(dirname "$0")/.." && pwd)"}
KOTLINC=${KOTLINC:-kotlinc}
SRC="$ROOT/app/src/main/java/com/stone/tiktoksave"
STUBS="$(cd "$(dirname "$0")" && pwd)/stubs/okhttp3"
JARS=/usr/share/java
CP="$JARS/com.android.android-23.jar:$JARS/com.android.json.jar:$JARS/kotlinx-coroutines-core.jar:$JARS/atomicfu.jar"
FILES=$(find "$SRC/extractor" -name '*.kt'; echo "$SRC/log/AppLog.kt"; echo "$STUBS/HttpUrl.kt"; echo "$STUBS/OkHttpStubs.kt")
"$KOTLINC" -nowarn -cp "$CP" -d /tmp/typecheck-out $FILES 2>&1 | grep -E "error:" | sed -E 's#^[^ ]*\.kt:[0-9]+:[0-9]+: ##' | sort > /tmp/typecheck-actual.txt
cat /tmp/typecheck-actual.txt
# The only errors allowed are the Android SDK 23 stub's missing API 24/26 classes (WebView callbacks).
if diff -q /tmp/typecheck-actual.txt "$(dirname "$0")/typecheck-expected.txt" > /dev/null; then
  echo "TYPECHECK OK: only the expected Android-stub limitations remain"
else
  echo "TYPECHECK FAILED: unexpected compiler errors (diff against dev-tests/typecheck-expected.txt):"
  diff /tmp/typecheck-actual.txt "$(dirname "$0")/typecheck-expected.txt"
  exit 1
fi
