#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
#
# Adds to the package of jpackage what lies outside /opt/thingsmapper (TDS-9.3):
# the command "thingsmapper", the menu entry and its icon; and in it the class
# archives of the JVM. The kiosk unit follows with WP-3.1.
# Usage: complete-deb.sh <folder with one .deb> <output folder>
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
input=("$1"/*.deb)
output=$2
if [ "${#input[@]}" -ne 1 ] || [ ! -f "${input[0]}" ]; then
    echo "expected one .deb in $1" >&2
    exit 1
fi

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
root=$work/root
dpkg-deb --raw-extract "${input[0]}" "$root"

test -x "$root/opt/thingsmapper/bin/thingsmapper"

# jpackage registers a menu entry of its own from the install scripts, with
# xdg-desktop-menu. That fails where no desktop is installed, and the package with it.
rm "$root/opt/thingsmapper/lib/thingsmapper-thingsmapper.desktop"
for file in postinst prerm control; do
    sed -E -e '/^xdg-desktop-menu /d' -e '/^Depends:/s/, xdg-utils//' "$root/DEBIAN/$file" >"$work/edited"
    cat "$work/edited" >"$root/DEBIAN/$file"
done
if grep -rn 'xdg-' "$root/DEBIAN"; then
    echo "jpackage's install scripts have changed" >&2
    exit 1
fi

install -d "$root/usr/bin"
ln -s /opt/thingsmapper/bin/thingsmapper "$root/usr/bin/thingsmapper"
install -D -m 644 "$here/thingsmapper.desktop" "$root/usr/share/applications/thingsmapper.desktop"
install -D -m 644 "$root/opt/thingsmapper/lib/thingsmapper.png" \
    "$root/usr/share/icons/hicolor/512x512/apps/thingsmapper.png"

# Last, because the archives only fit the files as they are now
"$here/make-class-archive.sh" "$root/opt/thingsmapper"

rm -rf "$output"
mkdir -p "$output"
dpkg-deb --root-owner-group -Zxz --build "$root" "$output"
