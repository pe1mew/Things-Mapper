#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
#
# Install test of the package (TC-PK-01, TC-PK-02). Runs as root in a clean container of
# a supported release: test-install.sh <folder with one .deb> <commit, first 12 characters>
set -euo pipefail

export DEBIAN_FRONTEND=noninteractive
package=$(realpath "$1"/thingsmapper_*.deb)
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

# Only now, because these tools bring libraries of their own
echo "--- window"
apt-get install -y -qq --no-install-recommends xvfb x11-utils >/dev/null
export DISPLAY=:99
Xvfb :99 -screen 0 800x480x24 >/dev/null 2>&1 &
for _ in $(seq 20); do xwininfo -root >/dev/null 2>&1 && break; sleep 0.5; done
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
awk '/ source: / { all++ } / source: shared objects file/ { shared++ } / source: shared objects file \(top\)/ { top++ }
    END { print shared + 0 " of " all + 0 " classes from the archives, " top + 0 " of them from that of the application"
          exit !(top > 0 && shared >= 0.9 * all) }' /tmp/classes.log
echo "--- passed"
