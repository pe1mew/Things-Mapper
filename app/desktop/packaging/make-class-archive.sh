#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
#
# Makes the class archives of the JVM (CDS) in an unpacked application, so that it
# starts in about half the time on a Raspberry Pi 3B (TDS-9.3). Java finds the jar
# files again by path, size and time. So the archives are made in a copy at the place
# where the package installs the application, and no jar file may change afterwards.
# An archive that does not fit is ignored: the application only starts slower.
# Opens the window once, on $DISPLAY or else in Xvfb, with folders of its own instead of those of the user.
# Usage: make-class-archive.sh <application folder> [place of installation]
set -euo pipefail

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
files=$(mktemp -d)
trap 'rm -rf "$installed" "$files"; [ -z "$xvfb" ] || kill "$xvfb"' EXIT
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

# The classes of the application and its libraries, as far as the first window loads them
SKIKO_RENDER_API=SOFTWARE JAVA_TOOL_OPTIONS="-XX:ArchiveClassesAtExit=$installed/$archive" \
    "$installed/bin/thingsmapper" &
window=$!
sleep 25
kill -TERM "$window"
wait "$window" || true
test -s "$installed/$archive"

install -m 644 "$installed/$base" "$app/$base"
install -m 644 "$installed/$archive" "$app/$archive"
# shellcheck disable=SC2016 # the launcher fills in $APPDIR
echo 'java-options=-XX:SharedArchiveFile=$APPDIR/thingsmapper.jsa' >>"$app/lib/app/thingsmapper.cfg"
ls -l "$app/$base" "$app/$archive"
