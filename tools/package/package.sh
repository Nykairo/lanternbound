#!/usr/bin/env bash
# Builds the release files from build/libs: the Windows setup and the ZIP.
# Needs curl, zip, python3 and makensis (apt install nsis). Run after ./gradlew build, which
# leaves the mods a player needs next to this one in build/needs.
set -euo pipefail
cd "$(dirname "$0")/../.."

prop() { grep "^$1=" gradle.properties | cut -d= -f2; }
MC="$(prop minecraft_version)"
LOADER="$(prop loader_version)"
VERSION="$(prop mod_version)"
PROFILE="fabric-loader-$LOADER-$MC"
MODJAR="lanternbound-$VERSION+$MC.jar"

OUT="$PWD/build/package"
STAGE="$OUT/stage"
DIST="$OUT/dist"
rm -rf "$OUT"
mkdir -p "$STAGE/needs" "$DIST"

cp "build/libs/$MODJAR" "$STAGE/"
cp build/needs/*.jar "$STAGE/needs/"
curl -fsSL --retry 3 -o "$STAGE/$PROFILE.json" "https://meta.fabricmc.net/v2/versions/loader/$MC/$LOADER/profile/json"
python3 - "$STAGE/$PROFILE.json" "$PROFILE" "$MC" << 'PY'
import json, sys
data = json.load(open(sys.argv[1]))
assert data["id"] == sys.argv[2], data["id"]
assert data["inheritsFrom"] == sys.argv[3], data["inheritsFrom"]
assert any(lib["name"].startswith("net.fabricmc:fabric-loader:") for lib in data["libraries"])
PY
python3 tools/ci/check-needs.py "$STAGE/$MODJAR" "$STAGE/needs"
for jar in "$STAGE"/needs/*.jar; do printf 'File "%s"\n' "$jar"; done > "$STAGE/needs.nsh"

SETUP="Lanternbound-$VERSION-Setup.exe"
(cd tools/package && makensis -V2 -DVERSION="$VERSION" -DMC="$MC" -DPROFILE="$PROFILE" \
	-DSTAGE="$STAGE" -DOUTFILE="$DIST/$SETUP" installer.nsi)

NAME="Lanternbound-$VERSION"
ZIPDIR="$OUT/zip/$NAME"
mkdir -p "$ZIPDIR/files/needs"
cp "$STAGE/$MODJAR" "$STAGE/$PROFILE.json" "$ZIPDIR/files/"
cp "$STAGE"/needs/*.jar "$ZIPDIR/files/needs/"
cp tools/package/branding/profile-icon.png "$ZIPDIR/files/icon.png"
cp tools/package/install.sh "$ZIPDIR/install.sh"
chmod +x "$ZIPDIR/install.sh"
cp "$DIST/$SETUP" "$ZIPDIR/"
cp README.md LICENSE tools/package/THIRD-PARTY.txt "$ZIPDIR/"
cp -r tools/package/licenses "$ZIPDIR/"
(cd "$OUT/zip" && zip -qr9X "$DIST/$NAME.zip" "$NAME")
cp "$STAGE/$MODJAR" "$DIST/"

ls -l "$DIST"
