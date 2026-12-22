#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
#
# Adds to the package of jpackage what lies outside /opt/thingsmapper (TDS-9.3):
# the command "thingsmapper", the menu entry and its icon. The kiosk unit follows
# with WP-3.1. Usage: complete-deb.sh <folder with one .deb> <output folder>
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
install -d "$root/usr/bin"
ln -s /opt/thingsmapper/bin/thingsmapper "$root/usr/bin/thingsmapper"
install -D -m 644 "$here/thingsmapper.desktop" "$root/usr/share/applications/thingsmapper.desktop"
install -D -m 644 "$root/opt/thingsmapper/lib/thingsmapper.png" \
    "$root/usr/share/icons/hicolor/512x512/apps/thingsmapper.png"

rm -rf "$output"
mkdir -p "$output"
dpkg-deb --root-owner-group -Zxz --build "$root" "$output"
