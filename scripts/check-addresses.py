#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
"""TC-UP-19: the shipped code names no service of a third party (REQ-C-013).

Every web address in lib/ and app/, tests left out, must stand in ALLOWED. Whoever adds one
says here what it is for; an upload service needs the agreement of its operator (OP-14).
"""
import pathlib
import re
import subprocess
import sys

ALLOWED = {
    "integrations.ttnmapper.org": "uploads to ttnmapper.org (document 09)",
    "tile.openstreetmap.org": "the base map",
    "www.openstreetmap.org": "the attribution of the base map",
    "127.0.0.1": "the computer itself, for a map in the scripts of the package",
    "github.com": "the source code, which About opens in the browser",
    "www.gnu.org": "named in the text of the GPL, never contacted",
    "fsf.org": "named in the text of the GPL, never contacted",
    "www.apache.org": "named in the text of the Apache License, never contacted",
    "schemas.android.com": "name of an XML vocabulary, never contacted",
    "www.apple.com": "name of an XML vocabulary, never contacted",
    "example.org": "reserved for examples (RFC 2606)",
    "example.com": "reserved for examples (RFC 2606)",
}
NOT_SHIPPED = re.compile(r"/src/\w*Test/|/api/|^lib/testing/|^app/ios/ThingsMapperTests/|\.md$|\.example$")
ADDRESS = re.compile(r"\b(?:https?|wss?|mqtts?)://([A-Za-z0-9.-]*)")

root = pathlib.Path(__file__).resolve().parent.parent
names = subprocess.run(
    ["git", "ls-files", "-z", "--cached", "--others", "--exclude-standard", "lib", "app"],
    cwd=root, capture_output=True, text=True, check=True,
).stdout.split("\0")
files = [n for n in names if n and not NOT_SHIPPED.search(n) and (root / n).is_file()]
problems = 0
for name in files:
    try:
        lines = (root / name).read_text(encoding="utf-8").splitlines()
    except UnicodeDecodeError:
        continue  # a picture
    for number, line in enumerate(lines, 1):
        for host in ADDRESS.findall(line):
            if host and host.lower() not in ALLOWED:
                print(f"{name}:{number}: {host} is not in ALLOWED of scripts/check-addresses.py")
                problems += 1
print(f"check-addresses: {len(files)} files, {problems} problem(s)")
sys.exit(1 if problems or not files else 0)
