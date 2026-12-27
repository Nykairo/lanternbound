#!/usr/bin/env bash
# Copies the jar, the build log and test reports onto the ci-output branch so
# they can be fetched with plain git.
set -u
outcome="${1:-unknown}"
work="$(mktemp -d)"
mkdir -p "$work/libs" "$work/reports"
cp build/libs/*.jar "$work/libs/" 2>/dev/null || true
cp -r build/needs "$work/" 2>/dev/null || true
cp -r build/reports/tests "$work/reports/" 2>/dev/null || true
cp -r build/test-results "$work/reports/" 2>/dev/null || true
cp build.log "$work/" 2>/dev/null || true
cp -r run/screenshots "$work/" 2>/dev/null || true
cp -r build/playtest "$work/" 2>/dev/null || true
cp client.log "$work/" 2>/dev/null || true
cp package.log "$work/" 2>/dev/null || true
cp alone.log pack.log "$work/" 2>/dev/null || true
cp build/only-this-mod/self-test.txt "$work/self-test-alone.txt" 2>/dev/null || true
cp build/with-pack/self-test.txt "$work/self-test-pack.txt" 2>/dev/null || true
cp build/only-this-mod/logs/latest.log "$work/alone-latest.log" 2>/dev/null || true
cp build/with-pack/logs/latest.log "$work/pack-latest.log" 2>/dev/null || true
cp -r build/package/dist "$work/" 2>/dev/null || true
# screenshots from the client smoke test, wherever loom put them
mkdir -p "$work/screenshots"
# (the gametest api may prefix a counter, so match anywhere in the name)
find . -path ./.gradle -prune -o -name '*lanternbound-*.png' -print 2>/dev/null | while read -r f; do cp "$f" "$work/screenshots/"; done
find . -path ./.gradle -prune -o -type d -name screenshots -print 2>/dev/null > "$work/screenshot-dirs.txt"
find . \( -path ./build/only-this-mod -o -path ./build/with-pack \) -prune -o -path '*/logs/latest.log' -newer build.gradle -print 2>/dev/null | head -1 | while read -r f; do cp "$f" "$work/client-latest.log"; done
echo "$outcome client:${CLIENT_OUTCOME:-skipped} alone:${ALONE_OUTCOME:-skipped} pack:${PACK_OUTCOME:-skipped} package:${PACKAGE_OUTCOME:-skipped} $(git rev-parse --short HEAD)" > "$work/STATUS"

cd "$work" || exit 1
git init -q -b ci-output
git config user.name "lanternbound-ci"
git config user.email "ci@softwarevault.dev"
git add -A
git commit -q -m "CI output for ${GITHUB_SHA:-local} ($outcome)"
git push -q -f "https://x-access-token:${GITHUB_TOKEN}@github.com/${GITHUB_REPOSITORY}.git" ci-output
