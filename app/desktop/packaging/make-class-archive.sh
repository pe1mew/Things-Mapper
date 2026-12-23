#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
#
# Makes the class archives of the JVM (CDS) in an unpacked application, so that it
# starts in about half the time on a Raspberry Pi 3B (TDS-9.3). Java checks the jar
# files by name, size and time: change none of them afterwards. An archive that does
# not fit is ignored, and the application only starts slower.
# Opens the window once, on $DISPLAY or else in Xvfb.
# Usage: make-class-archive.sh <application folder> [seconds the window stays open]
set -euo pipefail

app=$(realpath "$1")
seconds=${2:-15}
base=$app/lib/runtime/lib/server/classes.jsa
archive=$app/lib/app/thingsmapper.jsa
config=$app/lib/app/thingsmapper.cfg

# The JVM's own classes; jpackage leaves this archive out. G1 is named because only it
# can store objects as well, whatever the size of the build host.
JAVA_TOOL_OPTIONS="-Xshare:dump -XX:+UseG1GC" "$app/bin/thingsmapper"
test -s "$base"

if [ -z "${DISPLAY:-}" ]; then
    export DISPLAY=:98
    Xvfb "$DISPLAY" -screen 0 800x480x24 >/dev/null 2>&1 &
    trap 'kill %1' EXIT
    for _ in $(seq 20); do [ -S /tmp/.X11-unix/X98 ] && break; sleep 0.5; done
fi

# The classes of the application and its libraries, as far as the first window loads them
SKIKO_RENDER_API=SOFTWARE JAVA_TOOL_OPTIONS="-XX:ArchiveClassesAtExit=$archive" "$app/bin/thingsmapper" &
window=$!
sleep "$seconds"
kill -TERM "$window"
wait "$window" || true
test -s "$archive"

# shellcheck disable=SC2016 # the launcher fills in $APPDIR
echo 'java-options=-XX:SharedArchiveFile=$APPDIR/thingsmapper.jsa' >>"$config"
chmod 644 "$base" "$archive"
ls -l "$base" "$archive"
