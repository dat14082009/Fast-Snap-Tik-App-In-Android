#!/bin/bash
# Runs the JUnit tests WITHOUT Gradle (for machines that have kotlinc and JUnit jars but no Android SDK).
# With Gradle, just run:  ./gradlew test
# Env overrides: KOTLINC, JUNIT, HAMCREST. Run from anywhere.
set -e
cd "$(dirname "$0")/../app"
KOTLINC=${KOTLINC:-kotlinc}
JUNIT=${JUNIT:-/usr/share/java/junit4.jar}
JSON=${JSON:-/usr/share/java/com.android.json.jar}   # the real org.json (Android's own stub fails in unit tests)
HAMCREST=${HAMCREST:-/usr/share/java/hamcrest-core.jar}
STDLIB="$(dirname "$(command -v "$KOTLINC")")/../lib/kotlin-stdlib.jar"
SRC=src/main/java/com/stone/tiktoksave
OUT=$(mktemp -d)
"$KOTLINC" -nowarn -cp "$JUNIT:$HAMCREST:$JSON" \
  $SRC/extractor/Extractor.kt $SRC/extractor/ErrorInfo.kt $SRC/i18n/AppLanguage.kt $SRC/extractor/ExportOptions.kt $SRC/extractor/LinkParser.kt $SRC/extractor/douyin/DouyinParsing.kt $SRC/download/AudioSupport.kt $SRC/ui/effects/BlobGeometry.kt $SRC/ui/effects/LoadingModel.kt $SRC/ui/effects/FallingModel.kt $SRC/data/ThemeChoice.kt $SRC/data/ShareMode.kt $SRC/log/Changelog.kt \
  ../dev-tests/stubs/okhttp3/HttpUrl.kt \
  $(find src/test -name '*.kt') -d "$OUT"
CLASSES=$(cd src/test/java && find . -name '*Test.kt' | sed 's#^\./##; s#\.kt$##; s#/#.#g')
java -Dfile.encoding=UTF-8 -cp "$OUT:$JUNIT:$HAMCREST:$JSON:$STDLIB" org.junit.runner.JUnitCore $CLASSES
