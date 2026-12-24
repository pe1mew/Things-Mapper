#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
"""TC-SO-04: no text of the screens stands in the code (REQ-F-102).

A Kotlin file with a composable function, tests left out, holds no string with a word in it: texts
stand in lib/ui/src/commonMain/composeResources. A line that needs one that nobody translates,
such as the name of a file or of the application, ends with the comment "// no text".
"""
import pathlib
import re
import subprocess
import sys

NOT_SHIPPED = re.compile(r"/src/\w*[tT]est/|^lib/testing/|/src/icon/|/src/mapTrial/")
STRING = re.compile(r'"((?:[^"\\]|\\.)*)"')
# What a template fills in is no text: ${...} and $name
TEMPLATE = re.compile(r"\$\{[^}]*\}|\$\w+|\\.")
WORD = re.compile(r"[^\W\d_]{2,}")

root = pathlib.Path(__file__).resolve().parent.parent
names = subprocess.run(
    ["git", "ls-files", "-z", "--cached", "--others", "--exclude-standard", "lib", "app"],
    cwd=root, capture_output=True, text=True, check=True,
).stdout.split("\0")
files = [n for n in names if n.endswith(".kt") and not NOT_SHIPPED.search(n) and (root / n).is_file()]
checked = problems = 0
for name in files:
    source = (root / name).read_text(encoding="utf-8")
    if "@Composable" not in source:
        continue
    checked += 1
    # Comments may name what they like; the lines keep their numbers
    source = re.sub(r"/\*.*?\*/", lambda m: "\n" * m.group().count("\n"), source, flags=re.S)
    for number, line in enumerate(source.splitlines(), 1):
        code = line.strip()
        if code.endswith("// no text") or code.startswith(("//", "@Suppress", "require(", "check(")):
            continue
        for text in STRING.findall(line):
            if WORD.search(TEMPLATE.sub("", text)):
                print(f'{name}:{number}: "{text}" belongs in the resources of lib/ui')
                problems += 1
print(f"check-texts: {checked} files with composables, {problems} problem(s)")
sys.exit(1 if problems or not checked else 0)
