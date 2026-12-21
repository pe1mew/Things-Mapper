#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
"""Consistency checks for the Things Mapper documents.

Run from anywhere: python3 scripts/check-docs.py
Exit status 0 when every check passes, 1 when a problem is found.

Checks every Markdown file that git would commit: tracked files and
untracked files that are not ignored (.gitignore, .git/info/exclude), so
local folders such as scratch/, secrets/ or an excluded clone are skipped;
the ttnmapper-android-v3 submodule is skipped too. Without git (an exported
tree) it checks every Markdown file outside SKIP_DIRS:

1. Leftover merge-conflict markers.
2. Table rows with a different number of cells than their header row.
   GitHub splits a cell on every unescaped `|`, also inside a code span,
   so such a pipe must be written as `\\|`.
3. Relative links whose target file does not exist, and links to a
   heading anchor (`file.md#anchor`) that no heading of the target produces.
4. An identifier (REQ-…, TC-…, TDS-R-…, OP-…, WP-…, …) defined twice in
   the first column of the tables of one document.
5. Revision tables (`| 0.n | yyyy-mm-dd |` rows) whose numbers are not
   consecutive, or whose dates go backwards.
"""
import os
import re
import subprocess
import sys
import unicodedata

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SKIP_DIRS = {".git", "ttnmapper-android-v3", "scratch", "node_modules", "build"}

ID_RE = re.compile(
    r"^\| ((?:REQ-(?:F|NF|P|C)|TC-[A-Z]+|TDS-R|TDS-OP|GUI-OP|EVAL|OP|TGT|WP|R|I)-[0-9][0-9.]*) \|"
)
REV_RE = re.compile(r"^\| (\d+)\.(\d+) \| (\d{4}-\d{2}-\d{2}) \|")
PIPE_RE = re.compile(r"(?<!\\)\|")
LINK_RE = re.compile(r"\]\(([^)\s]+)\)")
CODE_SPAN_RE = re.compile(r"`[^`]*`")


def git_markdown_files():
    """Markdown files git would commit, or None when git cannot tell."""
    try:
        out = subprocess.run(
            ["git", "ls-files", "-z", "--cached", "--others", "--exclude-standard",
             "--", "*.md"],
            cwd=ROOT, capture_output=True, check=True).stdout
    except (OSError, subprocess.CalledProcessError):
        return None
    files = []
    for rel in sorted(set(p for p in out.decode("utf-8").split("\0") if p)):
        parts = rel.split("/")
        path = os.path.join(ROOT, *parts)
        if not SKIP_DIRS.intersection(parts[:-1]) and os.path.isfile(path):
            files.append(path)
    return files


def markdown_files():
    files = git_markdown_files()
    if files is not None:
        yield from files
        return
    for dirpath, dirnames, filenames in os.walk(ROOT):
        dirnames[:] = sorted(d for d in dirnames if d not in SKIP_DIRS)
        for name in sorted(filenames):
            if name.endswith(".md"):
                yield os.path.join(dirpath, name)


def github_slug(heading):
    """Anchor GitHub generates for a heading."""
    text = CODE_SPAN_RE.sub(lambda m: m.group(0)[1:-1], heading)
    text = re.sub(r"\[([^\]]*)\]\([^)]*\)", r"\1", text)  # links keep their text
    text = text.strip().lower()
    out = []
    for ch in text:
        cat = unicodedata.category(ch)
        if ch in " -_" or cat[0] in "LN":
            out.append("-" if ch == " " else ch)
    return "".join(out)


_anchor_cache = {}


def anchors_of(path):
    if path not in _anchor_cache:
        seen, result, fence = {}, set(), False
        with open(path, encoding="utf-8") as f:
            for line in f:
                if line.startswith("```"):
                    fence = not fence
                    continue
                m = None if fence else re.match(r"^#{1,6}\s+(.*?)\s*#*\s*$", line)
                if m:
                    slug = github_slug(m.group(1))
                    n = seen.get(slug, 0)
                    seen[slug] = n + 1
                    result.add(slug if n == 0 else f"{slug}-{n}")
        _anchor_cache[path] = result
    return _anchor_cache[path]


def check_file(path, problems):
    rel = os.path.relpath(path, ROOT)
    with open(path, encoding="utf-8") as f:
        lines = f.read().split("\n")

    fence = False
    header_cells = None
    ids = {}
    revs = []
    for no, line in enumerate(lines, 1):
        where = f"{rel}:{no}"
        if line.startswith(("<<<<<<< ", ">>>>>>> ")) or line == "=======":
            problems.append(f"{where}: merge-conflict marker")
        if line.startswith("```"):
            fence = not fence
            header_cells = None
            continue
        if fence:
            continue

        # 2. table shape
        if line.startswith("|"):
            cells = len(PIPE_RE.findall(line))
            if header_cells is None:
                header_cells = cells
            elif cells != header_cells:
                problems.append(
                    f"{where}: table row has {cells - 1} cells, header has "
                    f"{header_cells - 1} (escape a `|` in a code span as `\\|`)"
                )
        else:
            header_cells = None

        # 3. links (code spans are not links)
        for target in LINK_RE.findall(CODE_SPAN_RE.sub("", line)):
            if re.match(r"^[a-z][a-z0-9+.-]*:", target, re.I):
                continue  # http:, https:, mailto:, …
            file_part, _, anchor = target.partition("#")
            dest = path if not file_part else os.path.normpath(
                os.path.join(os.path.dirname(path), file_part))
            if not os.path.exists(dest):
                problems.append(f"{where}: link target not found: {target}")
            elif anchor and dest.endswith(".md") and anchor not in anchors_of(dest):
                problems.append(f"{where}: no heading for anchor: {target}")

        # 4. identifiers
        m = ID_RE.match(line)
        if m:
            ids.setdefault(m.group(1), []).append(no)

        # 5. revision rows
        m = REV_RE.match(line)
        if m:
            revs.append((no, int(m.group(1)), int(m.group(2)), m.group(3)))

    for ident, at in ids.items():
        if len(at) > 1:
            problems.append(f"{rel}: {ident} defined more than once (lines {', '.join(map(str, at))})")

    for (n1, ma1, mi1, d1), (n2, ma2, mi2, d2) in zip(revs, revs[1:]):
        if n2 != n1 + 1:
            continue  # only rows of one table follow each other directly
        if (ma2, mi2) != (ma1, mi1 + 1) and (ma2, mi2) != (ma1 + 1, 0):
            problems.append(f"{rel}:{n2}: revision {ma2}.{mi2} does not follow {ma1}.{mi1}")
        if d2 < d1:
            problems.append(f"{rel}:{n2}: revision date {d2} is earlier than {d1}")


def main():
    problems = []
    count = 0
    for path in markdown_files():
        count += 1
        check_file(path, problems)
    for p in problems:
        print(p)
    print(f"check-docs: {count} files, {len(problems)} problem(s)")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
