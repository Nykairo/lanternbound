#!/usr/bin/env bash
# Lanternbound installer for Linux.
#
# Double-click it, or run ./install.sh from a terminal. It finds Minecraft, puts the mod
# and Fabric API in the mods folder and adds a "Lanternbound" profile to the launcher.
#
#   ./install.sh                  ask which Minecraft to use
#   ./install.sh --yes            use the first Minecraft found, ask nothing
#   ./install.sh --dir PATH       use this .minecraft folder (or a Prism/MultiMC instance)
#   ./install.sh --remove         take Lanternbound out again (your stories stay saved)

set -u

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SELF="$HERE/$(basename "${BASH_SOURCE[0]}")"
FILES="$HERE/files"

# ---------------------------------------------------------------- open a window when double-clicked

if [ ! -t 1 ] && [ -z "${LB_IN_TERMINAL:-}" ]; then
	export LB_IN_TERMINAL=1
	wrapper="$(mktemp /tmp/lanternbound-install.XXXXXX)"
	{
		printf 'bash %q' "$SELF"
		for arg in "$@"; do printf ' %q' "$arg"; done
		printf '\necho\nread -r -p "Press Enter to close this window. " _\nrm -f %q\n' "$wrapper"
	} > "$wrapper"
	for term in "${TERMINAL:-}" x-terminal-emulator konsole kgx gnome-terminal xfce4-terminal mate-terminal \
		tilix terminator lxterminal qterminal ptyxis alacritty kitty foot wezterm ghostty xterm urxvt; do
		[ -n "$term" ] && command -v "$term" > /dev/null 2>&1 || continue
		case "${term##*/}" in
			gnome-terminal | kgx | ptyxis) exec "$term" -- bash "$wrapper" ;;
			wezterm) exec "$term" start -- bash "$wrapper" ;;
			xfce4-terminal | mate-terminal | terminator) exec "$term" -x bash "$wrapper" ;;
			kitty | foot) exec "$term" bash "$wrapper" ;;
			tilix | lxterminal) exec "$term" -e "bash $wrapper" ;;
			*) exec "$term" -e bash "$wrapper" ;;
		esac
	done
	# no terminal program anywhere: do the work quietly and leave a note
	rm -f "$wrapper"
	exec > "$HERE/install-log.txt" 2>&1
fi

# ---------------------------------------------------------------- looks

if [ -t 1 ] && [ "$(tput colors 2> /dev/null || echo 0)" -ge 8 ]; then
	AMBER=$'\033[38;5;214m' GOLD=$'\033[38;5;222m' DIM=$'\033[38;5;103m' NIGHT=$'\033[38;5;61m'
	GREEN=$'\033[38;5;114m' RED=$'\033[38;5;203m' BOLD=$'\033[1m' RESET=$'\033[0m'
else
	AMBER="" GOLD="" DIM="" NIGHT="" GREEN="" RED="" BOLD="" RESET=""
fi

lantern() {
	local flame="$1"
	printf '%s' "$NIGHT"
	printf '      .        *          .     \n'
	printf '   *       %s_%s            .        \n' "$AMBER" "$NIGHT"
	printf '          %s(_)%s     *             \n' "$AMBER" "$NIGHT"
	printf '     .   %s.-"-.%s                  \n' "$AMBER" "$NIGHT"
	printf '        %s|`%s %s %s`|%s   %sL A N T E R N B O U N D%s\n' "$AMBER" "$GOLD$BOLD" "$flame" "$RESET$AMBER" "$NIGHT" "$GOLD$BOLD" "$RESET$NIGHT"
	printf '        %s|  %s|%s  |%s   %sa story told in echoes%s\n' "$AMBER" "$GOLD" "$AMBER" "$NIGHT" "$DIM" "$NIGHT"
	printf '        %s`._._.`%s                 \n' "$AMBER" "$NIGHT"
	printf '      %s,,,%s"""""%s,,,%s     .           \n' "$GREEN" "$DIM" "$GREEN" "$NIGHT"
	printf '       %s`~~~~~~~`%s                    \n' "$DIM" "$RESET"
}

light_up() {
	if [ -t 1 ] && [ -n "$AMBER" ]; then
		local f
		for f in "." "," "^" "*" "&" "*"; do
			lantern "$f"
			sleep 0.12
			printf '\033[9A'
		done
	fi
	lantern "*"
	echo
}

step() { printf '  %s~%s %s\n' "$AMBER" "$RESET" "$1"; }
fine() { printf '    %s%s%s\n' "$GREEN" "$1" "$RESET"; }
note() { printf '    %s%s%s\n' "$DIM" "$1" "$RESET"; }
fail() {
	printf '\n  %sStopped:%s %s\n\n' "$RED$BOLD" "$RESET" "$1"
	exit 1
}

# ---------------------------------------------------------------- what we are installing

MODJAR="$(cd "$FILES" 2> /dev/null && ls lanternbound-*.jar 2> /dev/null | head -n 1)"
APIJAR="$(cd "$FILES" 2> /dev/null && ls fabric-api-*.jar 2> /dev/null | head -n 1)"
PROFILE_JSON="$(cd "$FILES" 2> /dev/null && ls fabric-loader-*.json 2> /dev/null | head -n 1)"
PROFILE_ID="${PROFILE_JSON%.json}"
MC_VERSION="${PROFILE_ID##*-}"

YES=0 REMOVE=0 TARGET=""
while [ $# -gt 0 ]; do
	case "$1" in
		--yes | -y) YES=1 ;;
		--remove | --uninstall) REMOVE=1 ;;
		--dir) shift; TARGET="${1:-}" ;;
		--dir=*) TARGET="${1#--dir=}" ;;
		-h | --help) sed -n '2,12p' "$SELF" | sed 's/^# \{0,1\}//'; exit 0 ;;
		*) fail "unknown option $1 (try --help)" ;;
	esac
	shift
done

clear 2> /dev/null || true
echo
light_up

if [ "$REMOVE" = 0 ]; then
	[ -n "$MODJAR" ] && [ -n "$APIJAR" ] && [ -n "$PROFILE_JSON" ] ||
		fail "the files folder next to this script is missing pieces. Unpack the whole ZIP and try again."
fi

# ---------------------------------------------------------------- finding Minecraft

find_targets() {
	local d
	for d in "$HOME/.minecraft" "$HOME/.var/app/com.mojang.Minecraft/.minecraft" "$HOME/snap/mc-installer/current/.minecraft"; do
		[ -d "$d" ] && printf '%s\n' "$d"
	done
	for d in "$HOME/.local/share/PrismLauncher/instances" "$HOME/.var/app/org.prismlauncher.PrismLauncher/data/PrismLauncher/instances" \
		"$HOME/.local/share/multimc/instances" "$HOME/.local/share/PolyMC/instances"; do
		[ -d "$d" ] || continue
		for inst in "$d"/*/; do
			[ -f "$inst/instance.cfg" ] || continue
			if [ -d "$inst/.minecraft" ]; then printf '%s\n' "${inst%/}/.minecraft"
			elif [ -d "$inst/minecraft" ]; then printf '%s\n' "${inst%/}/minecraft"
			else printf '%s\n' "${inst%/}/.minecraft"; fi
		done
	done
}

is_instance() { [ -f "$1/../instance.cfg" ]; }

describe() {
	if is_instance "$1"; then
		printf '%s %s(launcher instance "%s")%s' "$1" "$DIM" "$(basename "$(dirname "$1")")" "$RESET"
	else
		printf '%s %s(Minecraft Launcher)%s' "$1" "$DIM" "$RESET"
	fi
}

step "Looking for Minecraft"
if [ -z "$TARGET" ]; then
	mapfile -t found < <(find_targets)
	if [ "${#found[@]}" -eq 0 ]; then
		if [ "$YES" = 1 ]; then fail "no Minecraft folder found. Start Minecraft once, or pass --dir."; fi
		note "No Minecraft folder found in the usual places."
		read -r -p "    Type the path of your .minecraft folder: " TARGET
	elif [ "${#found[@]}" -eq 1 ] || [ "$YES" = 1 ]; then
		TARGET="${found[0]}"
	else
		i=1
		for d in "${found[@]}"; do
			printf '    %s%d%s  %s\n' "$GOLD" "$i" "$RESET" "$(describe "$d")"
			i=$((i + 1))
		done
		printf '    %s0%s  somewhere else\n' "$GOLD" "$RESET"
		while :; do
			read -r -p "    Which one? [1] " pick
			pick="${pick:-1}"
			if [ "$pick" = 0 ]; then
				read -r -p "    Path of the .minecraft folder: " TARGET
				break
			elif [[ "$pick" =~ ^[0-9]+$ ]] && [ "$pick" -ge 1 ] && [ "$pick" -le "${#found[@]}" ]; then
				TARGET="${found[$((pick - 1))]}"
				break
			fi
		done
	fi
fi
TARGET="${TARGET/#\~/$HOME}"
[ -n "$TARGET" ] || fail "no folder given."
mkdir -p "$TARGET" 2> /dev/null || fail "cannot use $TARGET"
TARGET="$(cd "$TARGET" && pwd)"
fine "$(describe "$TARGET")"

# ---------------------------------------------------------------- the launcher profile

have_python() { [ -z "${LB_NO_PYTHON:-}" ] && command -v python3 > /dev/null 2>&1; }

profile_add() {
	local file="$TARGET/launcher_profiles.json" icon="$FILES/icon.png"
	[ -f "$file.lanternbound-backup" ] || cp "$file" "$file.lanternbound-backup"
	if have_python; then
		python3 - "$file" "$PROFILE_ID" "$icon" << 'PY'
import base64, datetime, json, os, sys
path, version, icon = sys.argv[1:4]
with open(path, encoding="utf-8") as f:
    data = json.load(f)
now = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%S.000Z")
entry = {"name": "Lanternbound", "type": "custom", "created": now, "lastUsed": now, "lastVersionId": version}
if os.path.exists(icon):
    with open(icon, "rb") as f:
        entry["icon"] = "data:image/png;base64," + base64.b64encode(f.read()).decode()
data.setdefault("profiles", {})["lanternbound"] = entry
tmp = path + ".tmp"
with open(tmp, "w", encoding="utf-8") as f:
    json.dump(data, f, indent=2)
os.replace(tmp, path)
PY
		return $?
	fi
	# no python: slip the entry in right after "profiles" : {
	if grep -q '"lanternbound"' "$file"; then
		return 0
	fi
	local now entry
	now="$(date -u +%Y-%m-%dT%H:%M:%S.000Z)"
	entry="\"lanternbound\" : { \"name\" : \"Lanternbound\", \"type\" : \"custom\", \"created\" : \"$now\", \"lastUsed\" : \"$now\", \"lastVersionId\" : \"$PROFILE_ID\" }"
	awk -v entry="$entry" '
		!done && sub(/"profiles"[ \t]*:[ \t]*\{[ \t]*\}/, "\"profiles\" : { " entry " }") { done = 1 }
		!done && sub(/"profiles"[ \t]*:[ \t]*\{/, "\"profiles\" : { " entry ",") { done = 1 }
		{ print }
		END { if (!done) exit 3 }
	' "$file" > "$file.tmp" && mv "$file.tmp" "$file"
}

profile_remove() {
	local file="$TARGET/launcher_profiles.json"
	[ -f "$file" ] || return 0
	have_python || { note "Python is not installed, so the launcher profile stays. Delete it in the launcher."; return 0; }
	python3 - "$file" << 'PY'
import json, os, sys
path = sys.argv[1]
with open(path, encoding="utf-8") as f:
    data = json.load(f)
if data.get("profiles", {}).pop("lanternbound", None) is not None:
    with open(path + ".tmp", "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)
    os.replace(path + ".tmp", path)
PY
}

# ---------------------------------------------------------------- taking it out

if [ "$REMOVE" = 1 ]; then
	step "Taking Lanternbound out"
	rm -f "$TARGET"/mods/lanternbound-*.jar
	profile_remove
	fine "Done. Fabric and your saved stories (config/lanternbound) were left alone."
	echo
	exit 0
fi

# ---------------------------------------------------------------- putting it in

if pgrep -f "net.minecraft.client.main.Main|knot.KnotClient" > /dev/null 2>&1; then
	note "Minecraft seems to be running. Close it first so the new files are picked up."
	[ "$YES" = 1 ] || read -r -p "    Press Enter when it is closed. " _
fi

step "Copying the mod"
mkdir -p "$TARGET/mods" || fail "cannot write to $TARGET/mods"
rm -f "$TARGET"/mods/lanternbound-*.jar
cp "$FILES/$MODJAR" "$TARGET/mods/" || fail "could not copy $MODJAR"
fine "mods/$MODJAR"

step "Adding Fabric API"
existing="$(cd "$TARGET/mods" && ls fabric-api-*"+$MC_VERSION"*.jar 2> /dev/null | head -n 1)"
if [ -n "$existing" ]; then
	fine "already there ($existing)"
else
	cp "$FILES/$APIJAR" "$TARGET/mods/" || fail "could not copy $APIJAR"
	fine "mods/$APIJAR"
	others=""
	for jar in "$TARGET"/mods/fabric-api-*.jar; do
		[ -e "$jar" ] && [ "${jar##*/}" != "$APIJAR" ] && others="$others ${jar##*/}"
	done
	others="${others# }"
	if [ -n "$others" ]; then
		note "Another Fabric API is in there too ($others)."
		note "If Minecraft complains about it, move that one out of the mods folder."
	fi
fi

if is_instance "$TARGET"; then
	step "Launcher instance"
	note "This is a Prism or MultiMC instance, so it keeps its own Fabric setting."
	note "Make sure the instance runs Minecraft $MC_VERSION with Fabric Loader (Edit, Version, Install Fabric)."
else
	step "Adding Fabric Loader for Minecraft $MC_VERSION"
	vdir="$TARGET/versions/$PROFILE_ID"
	mkdir -p "$vdir" || fail "cannot write to $TARGET/versions"
	cp "$FILES/$PROFILE_JSON" "$vdir/$PROFILE_JSON" || fail "could not copy the Fabric profile"
	: > "$vdir/$PROFILE_ID.jar"
	fine "versions/$PROFILE_ID"

	step "Adding the Lanternbound profile to the launcher"
	if [ -f "$TARGET/launcher_profiles.json" ]; then
		if profile_add; then
			fine "Pick \"Lanternbound\" in the launcher next to the Play button."
		else
			note "Could not change launcher_profiles.json (a backup sits next to it)."
			note "In the launcher, add an installation that uses $PROFILE_ID."
		fi
	else
		note "The Minecraft Launcher has not been opened with this folder yet."
		note "Open it once, then run this again, or add an installation using $PROFILE_ID yourself."
	fi
fi

echo
printf '  %sYour lantern is lit.%s\n' "$GOLD$BOLD" "$RESET"
note "Start Minecraft $MC_VERSION with the Lanternbound profile and press J in game."
note "Each Minecraft account keeps its own three stories."
echo
