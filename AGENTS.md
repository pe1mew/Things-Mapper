# AGENTS.md — Things Mapper

This file is for AI coding agents and the people who run them. It is the
canonical project file; `CLAUDE.md` imports it. It points to the documents
that hold the rules — `contributing.md` and `design/README.md` stay the
source of truth for people and agents alike.

## What this is

Things Mapper is a GPL-3.0-only, multi-platform remake of the TTN Mapper
Android app: it maps LoRaWAN coverage from MQTT uplinks (The Things Stack v3,
ChirpStack v4) plus a GNSS position, shows it on a map, keeps it on the
device and — when the user wants — contributes it to ttnmapper.org or another
endpoint (a standalone survey tool, ADR-0012). Targets: Android (+ Android Auto), Linux desktop / Raspberry
Pi kiosk, later iOS. **Status: phase 2 has started**, with WP-2.1: Kotlin
Multiplatform libraries in `lib/` (so far `core`, `testing` and a first interface module) and app shells in `app/`
(so far a `desktop` application without most of its screens and an iOS skeleton). The design in `design/` stays leading: code follows it.

## Hard constraints

1. **Clean implementation.** Never copy code from the `ttnmapper-android-v3`
   submodule into `lib/` or `app/`; implement from the design (REQ-C-009).
   The original author permits reuse, but this rule stays until open point
   OP-12 is settled (`contributing.md`, `license.md`).
2. **One installation id per installed copy** (REQ-C-012, FDS §3.8) — the
   condition of the original author's permission. Nothing may copy, reset or
   share an id between installations.
3. **Resource economy** (REQ-NF-007, the maintainer's principle): data that
   cannot serve its purpose is not sent by default; only a per-target switch
   the user deliberately turns on, after a brief warning (or the owner sets
   in a provisioning file), overrides it. Apply this to every new feature
   that sends or fetches data.
4. **Identifiers are stable.** Never renumber `REQ-…`, `TC-…`, `TDS-…`,
   `OP-…` etc.; mark a dropped one *withdrawn* and add a new one.
5. **Changes ripple.** A changed requirement needs the matching change in
   every document that traces to it — see the checklist below — or the
   change says which ones still need it.
6. **`scratch/` is private** (git-ignored): never commit, publish or quote
   its contents.
7. **Never act for the maintainer outside the repository** — no messages,
   issues, comments or posts to other people or projects unless asked.
8. **Say what you checked.** Never claim a check passes, or that a file or
   commit says something, without having run or read it. Claims about the
   original app or the ttnmapper.org server cite file and commit.
9. **The mapper is independent of the node** (REQ-NF-048, ADR-0016; the
   maintainer's foundation principle). A node that travels along without a
   connection is the base case, and no function may come to need one. No
   LoRaWAN stack or radio driver in `lib/` or `app/`; LoRaWAN keys only pass
   through when a node is set up, and are never stored, logged or exported
   (REQ-F-193); a connected node is reached through the node interface only.
10. **Only what data collection needs** (REQ-C-014, REQ-C-015). Before
    proposing a function, service or dependency for the app, name the step
    of collecting, showing, keeping or uploading the user's own measurements
    that fails without it. If there is none, leave it out, or place it
    outside the applications. What the maintainer has already decided stays.

## Before You Start

| When you are … | Read first |
|---|---|
| Changing any design document | `design/README.md` (documents, ID scheme, traceability) and `contributing.md` § Working on the design documents |
| Changing or adding a requirement | The ripple checklist below; the traceability tables at the end of 02, 03, 05 and 06 |
| Touching upload, payload or ttnmapper.org behaviour | `design/09-ttnmapper-v4-contract.md`, FDS §3.4 and FDS-10, `memory/ttnmapper-upstream.md` |
| Touching a connected node, its messages or a node program | `design/11-node-interface.md` (the contract), ADR-0016, TDS §6.4 |
| Adding another device around the mapper (GNSS receiver, UPS …) | ADR-0014 D6 and D7, `design/12-power-status.md` for a UPS, `design/13-gnss-receiver.md` for a receiver |
| Touching licence, reuse of the original code or store distribution | `license.md`, ADR-0001, ADR-0007, `memory/ttnmapper-upstream.md` |
| Proposing a different design or architecture | `design/adr/README.md` — check the decision records first; most "why not X?" questions are answered there |
| Working on the build, libraries or iOS (phase 2) | ADR-0009, ADR-0010, `lib/README.md`, `app/README.md`, `app/ios/README.md`, TDS §3 and §11 |
| Editions, ads, prices or costs | ADR-0007, ADR-0008, `design/08-costs-and-funding.md` |
| Checking a statement about the original app | `design/01-evaluation.md`; the submodule (`git submodule update --init`) |
| Picking up where the last session left off, or looking for current state and open points | `memory/MEMORY.md` |
| Proposing a feature or a change, or about to ask the maintainer a question | `memory/settled-decisions.md` — it may be settled already |
| Working on the Raspberry Pi kiosk, or testing on a real device | `memory/kiosk-and-hardware.md` |
| Something behaves strangely, or you are stuck | `memory/gotcha-log.md` |

## Ripple checklist — changing a requirement

Requirement (02) → function (03 FDS) → screens (04, if visible) → components
(05 TDS) → test cases (06) → work package (07) → contract (09, if upload;
11, if the node interface) → ADR (if it changes a decision) →
`changelog.md`. In each changed document: add a row to its revision table
and update its traceability table. New identifiers and revision numbers take
the next free number **on the current `main`**: run `git fetch` first, and
again before handing over, because work is done on more than one computer.

## Conventions that are easy to get wrong

- **Revision tables:** one new row per change, at the bottom, numbers
  consecutive (`0.9`, `0.10`, `0.11` …), dates never earlier than the row
  above. Author: your name, plus `(with <agent>)` when an agent wrote it.
- **Tables:** GitHub splits a cell on every `|`, also inside a code span —
  write `\|`.
- **Style:** plain English, present tense, one requirement per row, RFC 2119
  words (*shall*, *should*, *may*). Diagrams as Mermaid or SVG, never binary.
- **Line endings:** LF everywhere (`.gitattributes`), also on Windows.
- **Shell on macOS (zsh):** quote patterns (`--include='*.md'`) and write
  `"${HOST}:path"`, with braces, before a colon.
- **Commits:** Conventional Commits (`docs:`, `feat:`, `fix:` …). The
  maintainer commits directly on `main`; contributors fork and open a pull
  request with the template in `.github/`.
- **Source files (phase 2):** `SPDX-License-Identifier: GPL-3.0-only` and
  `Additional permission: see license.md (GPLv3 section 7)`.

## Checking your work

```sh
python3 scripts/check-docs.py   # tables, links and anchors, duplicate ids, revision tables, conflict markers
python3 scripts/check-addresses.py   # web addresses in the shipped code (REQ-C-013)
python3 scripts/check-texts.py   # texts of the screens in the code (REQ-F-102)
git diff --check                # whitespace errors
```

CI (`.github/workflows/docs.yml`) runs them on every push and pull request.

For code in `lib/` and `app/` (tools and further tasks: their `README.md`):

```sh
./gradlew -p lib check          # lint, ABI check, coverage gate, tests on every target of this host
./gradlew -p app check          # lint and tests of the shells
```

CI runs them (`lib.yml`, `app.yml`), the iOS tests and the iOS app on macOS, and
builds and installs the desktop packages (`desktop.yml`), all in `.github/workflows/`.

## Keeping memory current

`memory/` holds what was learned working on this project and is shared by
everyone through git. At the end of a session: add surprises to
`memory/gotcha-log.md` (Problem → Root cause → Fix, newest first, with your
name) and update the current state in `memory/MEMORY.md`. Facts that a
document already records belong in that document, not in memory.
