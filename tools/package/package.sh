#!/usr/bin/env bash
# Builds the release files from build/libs: the Windows setup and the ZIP.
# Needs curl, zip, python3 and makensis (apt install nsis). Run after ./gradlew build.
set -euo pipefail
cd "$(dirname "$0")/../.."

prop() { grep "^$1=" gradle.properties | cut -d= -f2; }
MC="$(prop minecraft_version)"
LOADER="$(prop loader_version)"
API="$(prop fabric_api_version)"
VERSION="$(prop mod_version)"
PROFILE="fabric-loader-$LOADER-$MC"
MODJAR="lanternbound-$VERSION+$MC.jar"
APIJAR="fabric-api-$API.jar"

OUT="$PWD/build/package"
STAGE="$OUT/stage"
DIST="$OUT/dist"
rm -rf "$OUT"
mkdir -p "$STAGE" "$DIST"

cp "build/libs/$MODJAR" "$STAGE/"
curl -fsSL --retry 3 -o "$STAGE/$APIJAR" "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$API/$APIJAR"
curl -fsSL --retry 3 -o "$STAGE/$PROFILE.json" "https://meta.fabricmc.net/v2/versions/loader/$MC/$LOADER/profile/json"
python3 - "$STAGE/$PROFILE.json" "$PROFILE" "$MC" << 'PY'
import json, sys
data = json.load(open(sys.argv[1]))
assert data["id"] == sys.argv[2], data["id"]
assert data["inheritsFrom"] == sys.argv[3], data["inheritsFrom"]
assert any(lib["name"].startswith("net.fabricmc:fabric-loader:") for lib in data["libraries"])
PY
unzip -tq "$STAGE/$APIJAR" > /dev/null

SETUP="Lanternbound-$VERSION-Setup.exe"
(cd tools/package && makensis -V2 -DVERSION="$VERSION" -DMC="$MC" -DPROFILE="$PROFILE" \
	-DAPIJAR="$APIJAR" -DSTAGE="$STAGE" -DOUTFILE="$DIST/$SETUP" installer.nsi)

NAME="Lanternbound-$VERSION"
ZIPDIR="$OUT/zip/$NAME"
mkdir -p "$ZIPDIR/files"
cp "$STAGE/$MODJAR" "$STAGE/$APIJAR" "$STAGE/$PROFILE.json" "$ZIPDIR/files/"
cp tools/package/branding/profile-icon.png "$ZIPDIR/files/icon.png"
cp tools/package/install.sh "$ZIPDIR/install.sh"
chmod +x "$ZIPDIR/install.sh"
cp "$DIST/$SETUP" "$ZIPDIR/"
cp README.md LICENSE tools/package/THIRD-PARTY.txt "$ZIPDIR/"
(cd "$OUT/zip" && zip -qr9X "$DIST/$NAME.zip" "$NAME")
cp "$STAGE/$MODJAR" "$DIST/"

ls -l "$DIST"
