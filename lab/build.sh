#!/bin/sh
# build.sh [Debug|Release] — one heavy job at a time (shared lock), output to a file (never pipe gradle).
cd "$(dirname "$0")/.." || exit 1
KIND="${1:-Debug}"
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" lockf -k ~/KIPTV-lab/heavy-build.lock ./gradlew ":app:assemble$KIND" > lab/logs/build-last.log 2>&1
rc=$?
grep -E "^e: |error:|FAILED|BUILD SUCCESSFUL|warning: unre" lab/logs/build-last.log | cut -c1-400 | head -${2:-40}
exit $rc
