#!/usr/bin/env bash
set -euo pipefail
root="$PWD"
repo="$RUNNER_TEMP/mango-maven"
previous="$RUNNER_TEMP/mango-previous"
git fetch origin 672623b8ee47f31af896136b449456232a0b4b8f --depth=1
git worktree add --detach "$previous" 672623b8ee47f31af896136b449456232a0b4b8f
for module in glass glass-compose; do
  cp "$root/$module/build.gradle.kts" "$previous/$module/build.gradle.kts"
done
gradle -p "$previous" --no-daemon -PmangoVersion=0.7.0-compat -PmangoRepo="$repo" \
  :glass:publishReleasePublicationToMangoRepository :glass-compose:publishReleasePublicationToMangoRepository
gradle --no-daemon -PmangoRepo="$repo" \
  :glass:publishReleasePublicationToMangoRepository :glass-compose:publishReleasePublicationToMangoRepository
cp LICENSE "$repo/LICENSE"
cp docs/engine-implementation/DELIVERY.md "$repo/DELIVERY.md"
python3 scripts/verify-maven-bundle.py "$repo" 0.8.0
# Resolve the independently configured sample from a new Gradle cache.
export GRADLE_USER_HOME="$RUNNER_TEMP/mango-clean-consumer-cache"
for version in 0.8.0 0.7.0-compat 0.8.0; do
  gradle -p standalone --no-daemon --no-build-cache -PmangoRepo="$repo" -PmangoVersion="$version" \
    clean :app:testDebugUnitTest :app:assembleDebug
done
mkdir -p "$RUNNER_TEMP/mango-probe"
base="$repo/io/github/batmancpu/mangoglass/glass"
unzip -p "$base/0.7.0-compat/glass-0.7.0-compat.aar" classes.jar > "$RUNNER_TEMP/mango-probe/old.jar"
unzip -p "$base/0.8.0/glass-0.8.0.aar" classes.jar > "$RUNNER_TEMP/mango-probe/new.jar"
stdlib=$(find "$GRADLE_USER_HOME/caches" -name 'kotlin-stdlib-2.0.21.jar' -print -quit)
test -n "$stdlib"
javac -cp "$RUNNER_TEMP/mango-probe/old.jar:$stdlib" -d "$RUNNER_TEMP/mango-probe" standalone/CompatibilityProbe.java
for jar in old new; do
  java -cp "$RUNNER_TEMP/mango-probe:$RUNNER_TEMP/mango-probe/$jar.jar:$stdlib" CompatibilityProbe
done
