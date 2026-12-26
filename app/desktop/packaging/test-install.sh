#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
#
# Install test of the package (TC-PK-01, TC-PK-02). Runs as root in a clean container of
# a supported release: test-install.sh <folder with one .deb> <commit, first 12 characters>
set -euo pipefail

export DEBIAN_FRONTEND=noninteractive
package=$(realpath "$1"/thingsmapper_*.deb)
here=$(cd "$(dirname "$0")" && pwd)
commit=$2

echo "--- package"
dpkg-deb --field "$package" Package Version Architecture Maintainer Depends
apt-get update -qq
apt-get install -y -qq --no-install-recommends "$package" >/dev/null

echo "--- version, without a display"
version=$(thingsmapper --version)
echo "$version"
[[ $version == *"($commit)"* ]]

echo "--- libraries: all found, in the package or in its dependencies"
missing=0
while read -r file; do
    while read -r library; do
        if [ -z "$(find /opt/thingsmapper -name "$library" -print -quit)" ]; then
            echo "$file needs $library"
            missing=1
        fi
    done < <(ldd "$file" | awk '/not found/ { print $1 }' | sort -u)
done < <(find /opt/thingsmapper -type f \( -name '*.so' -o -name '*.so.*' -o -path '*/bin/*' \) ! -name '*.sha256')
[ "$missing" -eq 0 ]

echo "--- no test code, recording or track in it (TC-DS-08)"
found=$(find /opt/thingsmapper -name '*.jar' -exec perl -0777 -ne '
    # The names of the files in a jar stand in it uncompressed
    print "$ARGV: $1\n" while m{(nl/pe1mew/thingsmapper/(?:testing|replay|maptrial)/[\w\$/]+|[\w/.-]+\.(?:gpx|nmea|jsonl))}g
' {} + | sort -u)
echo "${found:-nothing}"
[ -z "$found" ]

# Only now, because these tools bring libraries of their own
echo "--- window"
apt-get install -y -qq --no-install-recommends xvfb x11-utils >/dev/null
export DISPLAY=:99
Xvfb :99 -screen 0 800x480x24 >/dev/null 2>&1 &
for _ in $(seq 20); do xwininfo -root >/dev/null 2>&1 && break; sleep 0.5; done
"$here/local-map.sh" /opt/thingsmapper/lib/thingsmapper.png ~/.config/thingsmapper /tmp/tiles.log &
map=$!
sleep 1
started=$(date +%s%N)
SKIKO_RENDER_API=SOFTWARE JAVA_TOOL_OPTIONS="-Xlog:class+load:file=/tmp/classes.log" thingsmapper &
app=$!
for _ in $(seq 120); do
    # A window gets its class, the text between the brackets, a moment after its title
    window=$(xwininfo -root -tree | grep '"Things Mapper": ("' || true)
    [ -n "$window" ] && break
    kill -0 "$app"
    sleep 0.25
done
echo "after $((($(date +%s%N) - started) / 1000000)) ms: $window"
[ -n "$window" ]
grep -q "$(sed -n 's/^StartupWMClass=//p' /usr/share/applications/thingsmapper.desktop)" <<<"$window"
sleep 3
kill -0 "$app"
awk '/^Name:/ { name = $2 } /^VmRSS:/ && name == "thingsmapper" && $2 > most { most = $2 }
    END { print "resident memory: " int(most / 1024) " MB" }' /proc/[0-9]*/status 2>/dev/null || true

echo "--- class archives: the JVM ignores one that does not fit, and starts slower"
# This first start gets the map, and the classes for that are not in the archive on purpose
# (make-class-archive.sh): about 12 in 100
awk '/ source: / { all++ } / source: shared objects file/ { shared++ } / source: shared objects file \(top\)/ { top++ }
    END { print shared + 0 " of " all + 0 " classes from the archives, " top + 0 " of them from that of the application"
          exit !(top > 0 && shared >= 0.85 * all) }' /tmp/classes.log

echo "--- the end: SIGTERM closes the files in order"
kill -TERM "$app"
timeout 15 tail --pid="$app" -f /dev/null
data=~/.local/share/thingsmapper
test -s "$data/thingsmapper.db"
test ! -e "$data/thingsmapper.db-wal"
test -s "$data/installation.json"

echo "--- the map came from this computer, not from the public tile server"
sort -u /tmp/tiles.log | head -3
grep -q '^GET /' /tmp/tiles.log

# Nothing listens there: what counts is that the MQTT client, the module for The Things Stack and the
# database work with the Java runtime of the package
echo "--- kiosk with a provisioning file starts a session by itself"
cat >/tmp/kiosk.toml <<'TOML'
[app]
kiosk = true
auto_start_mapping = true
[gnss]
source = "manual"
latitude = 52.0
longitude = 5.0
[[profiles]]
name = "Test"
type = "tts_v3"
host = "127.0.0.1"
application_id = "test"
tenant_id = "ttn"
api_key_file = "key"
device_ids = ["test"]
TOML
(umask 077 && echo "not-a-key" >/tmp/key)
SKIKO_RENDER_API=SOFTWARE thingsmapper --config=/tmp/kiosk.toml &
log=~/.local/state/thingsmapper/log/thingsmapper.0.log
for _ in $(seq 120); do
    grep -q ' link: .*UNREACHABLE' "$log" && break
    sleep 0.25
done
tail -5 "$log"
grep -q ' link: .*UNREACHABLE' "$log"
kill "$map"
echo "--- passed"
