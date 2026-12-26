#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
#
# Makes the class archives of the JVM (CDS) in an unpacked application, so that it
# starts in about half the time on a Raspberry Pi 3B (TDS-9.3). Java finds the jar
# files again by path, size and time. So the archives are made in a copy at the place
# where the package installs the application, and no jar file may change afterwards.
# An archive that does not fit is ignored: the application only starts slower.
# Opens the window twice, on $DISPLAY or else in Xvfb, with folders of its own instead of those of the user,
# and with a map of this computer (local-map.sh).
# Usage: make-class-archive.sh <application folder> [place of installation]
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
app=$(realpath "$1")
installed=${2:-/opt/thingsmapper}
base=lib/runtime/lib/server/classes.jsa
archive=lib/app/thingsmapper.jsa

if [ -e "$installed" ]; then
    echo "$installed exists: remove the installed application first" >&2
    exit 1
fi
if ! mkdir -p "$installed" 2>/dev/null; then
    echo "warning: no right to write $installed, so the package starts slower, without class archives" >&2
    exit 0
fi
xvfb=
map=
files=$(mktemp -d)
trap 'rm -rf "$installed" "$files"; [ -z "$xvfb" ] || kill "$xvfb"; [ -z "$map" ] || kill "$map"' EXIT
export XDG_CONFIG_HOME="$files/config" XDG_DATA_HOME="$files/data"
export XDG_CACHE_HOME="$files/cache" XDG_STATE_HOME="$files/state"
cp -a "$app/." "$installed"

# The JVM's own classes; jpackage leaves this archive out. G1 is named because only it
# can store objects as well, whatever the size of the build host.
JAVA_TOOL_OPTIONS="-Xshare:dump -XX:+UseG1GC" "$installed/bin/thingsmapper"
test -s "$installed/$base"

if [ -z "${DISPLAY:-}" ]; then
    export DISPLAY=:98
    Xvfb "$DISPLAY" -screen 0 800x480x24 >/dev/null 2>&1 &
    xvfb=$!
    for _ in $(seq 20); do [ -S /tmp/.X11-unix/X98 ] && break; sleep 0.5; done
fi

"$here/local-map.sh" "$installed/lib/thingsmapper.png" "$files/config/thingsmapper" "$files/tiles.log" &
map=$!
# A kiosk with a settings file, because the Raspberry Pi 3B needs the archive most. Not one that starts mapping
# by itself, for the same reason as below (TDS-9.3)
cat >"$files/kiosk.toml" <<'TOML'
[app]
kiosk = true
[gnss]
source = "manual"
latitude = 52.0
longitude = 5.0
[upload]
consent = false
[[profiles]]
name = "Example"
type = "tts_v3"
host = "127.0.0.1"
application_id = "example"
tenant_id = "ttn"
api_key_file = "key"
device_ids = ["example"]
TOML
(umask 077 && echo "not-a-key" >"$files/key")

# Starts the application with these options for the JVM
start() {
    SKIKO_RENDER_API=SOFTWARE JAVA_TOOL_OPTIONS=$1 "$installed/bin/thingsmapper" --config="$files/kiosk.toml" &
    window=$!
}

# Ends it after so many seconds
stop_after() {
    sleep "$1"
    kill -TERM "$window"
    wait "$window" || true
}

# Once to store the map, and to see that it does not come from the public server
start ""
for _ in $(seq 60); do grep -qs '^GET /' "$files/tiles.log" && break; sleep 1; done
stop_after 10
if ! grep -qs '^GET /' "$files/tiles.log"; then
    echo "the application did not ask for the map of this computer" >&2
    exit 1
fi
kill "$map"
map=
# The classes of the application and its libraries, as far as the first window with its map loads them. The map is
# stored now, so those for the network stay out of it: they make every start 0.6 s longer on a Raspberry Pi 3B
start "-XX:ArchiveClassesAtExit=$installed/$archive"
stop_after 25
test -s "$installed/$archive"

install -m 644 "$installed/$base" "$app/$base"
install -m 644 "$installed/$archive" "$app/$archive"
# shellcheck disable=SC2016 # the launcher fills in $APPDIR
echo 'java-options=-XX:SharedArchiveFile=$APPDIR/thingsmapper.jsa' >>"$app/lib/app/thingsmapper.cfg"
ls -l "$app/$base" "$app/$archive"
