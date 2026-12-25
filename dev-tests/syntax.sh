#!/bin/bash
# Parses every Kotlin source with the real compiler and fails on SYNTAX errors only. Type errors about
# missing Android/Compose libraries are expected and ignored here. Run from the project root.
cd "$(dirname "$0")/.."
KOTLINC=${KOTLINC:-kotlinc}
find app/src/main/java app/src/test/java -name '*.kt' > /tmp/kt-sources.txt
echo "Kotlin files: $(wc -l < /tmp/kt-sources.txt)"
"$KOTLINC" -nowarn -d /tmp/kt-syntax-out @/tmp/kt-sources.txt 2>&1 | grep -E "error:" > /tmp/kt-errors.txt
n=$(grep -Eci "expecting|unexpected|missing|unclosed|illegal|unterminated|syntax" /tmp/kt-errors.txt)
echo "syntax errors: $n"
[ "$n" -eq 0 ]
