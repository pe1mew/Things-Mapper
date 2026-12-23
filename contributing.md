# Contributing Guidelines

Thank you for considering contributing to Things Mapper. The design
(phase 1) is written and **phase 2 (implementation)** has started with the
build and the shared libraries. Reviews, corrections and additions to the
design documents stay welcome.

## Getting started

1. **Fork the repository** and clone your fork:
   ```sh
   git clone https://github.com/<your-user>/Things-Mapper.git
   cd Things-Mapper
   ```
2. The original TTN Mapper app is included as a submodule for reference. It
   is *not* required to work on the design documents; initialise it only when
   you want to check a statement in the evaluation against the original code:
   ```sh
   git submodule update --init
   ```
3. **Create a branch** with a descriptive name:
   ```sh
   git checkout -b docs/requirements-gnss-sources
   ```

## Working on the design documents

- Documents live in `design/`; the index and conventions are in
  [design/README.md](design/README.md).
- **Requirement IDs are stable.** `REQ-…` identifiers are referenced from the
  FDS, TDS and test plan. Never renumber; deprecate an ID (status
  *withdrawn*) and add a new one instead.
- A change to a requirement needs a matching change in the documents that
  trace to it (FDS function, TDS component, test cases). If you cannot do all
  of them, say so in the pull request so the maintainer can follow up.
- Decisions with lasting architectural impact are recorded as an ADR in
  `design/adr/` (copy the structure of an existing one: context, options,
  decision, consequences).
- Keep the document header (status, revision table) up to date.
- Diagrams are Mermaid blocks or SVG files in `design/gui/`; both render on
  GitHub. Please do not add binary formats that cannot be diffed.
- Write in plain English, present tense, one requirement per row, and use
  the RFC 2119 words (*shall*, *should*, *may*) consistently.
- New identifiers take the next free number **on the current `main`**. If two
  pull requests take the same number, the one merged later renumbers its
  identifier and every reference to it.
- Run `python3 scripts/check-docs.py` before you open a pull request. It
  checks tables, links and anchors, duplicate identifiers and revision
  tables; CI runs it on every pull request.

## Working with an AI agent

AI coding agents are welcome; you remain responsible for what you submit.

- `AGENTS.md` is the project file that agents load automatically (Codex,
  Cursor, Copilot, Windsurf and others; Claude Code through `CLAUDE.md`,
  which imports it). It lists the hard constraints and what to read before a
  task. Keep it an index: rules live in this guide and in `design/README.md`.
- `memory/` is the project's shared memory: current state, topic notes and
  a gotcha log (Problem → Root cause → Fix). Add a lesson there, with your
  name, when something went wrong in a non-obvious way. Personal preferences
  stay in your own agent's private memory.
- In a revision table, credit the agent: `Your Name (with <agent>)`.
- `AI-DECLARATION.md` states how far AI is involved in each process. Change it
  when your contribution makes it untrue.

## Working on code (phase 2 onwards)

- Kotlin Multiplatform with Gradle. Before a pull request, run
  `./gradlew -p lib check` and `./gradlew -p app check`; the tools they need
  and the other commands are in [lib/README.md](lib/README.md) and
  [app/README.md](app/README.md).
- Every source file carries `SPDX-License-Identifier: GPL-3.0-only` and the
  line `Additional permission: see license.md (GPLv3 section 7)`.
- New behaviour comes with tests in the core module; protocol changes come
  with a recorded fixture message.
- Keep commits focused. Commit messages follow the
  [Conventional Commits](https://www.conventionalcommits.org/) format
  (`feat:`, `fix:`, `docs:`, `test:`, `build:` …).
- Update [changelog.md](changelog.md) under *Unreleased*.

## Submitting a pull request

1. Push your branch to your fork.
2. Open a pull request against `main` with a clear description of *what*
   changed and *why*. Reference issues and requirement IDs where applicable.
3. Pull requests are reviewed by the maintainer; be open to feedback.

## Licence of contributions

By contributing you agree that your contribution is licensed under the
project licence, the GNU GPL v3.0 (`GPL-3.0-only`) with the additional
permission stated in [license.md](license.md) — "inbound = outbound".
Do not submit code or text you are not entitled to license under these
terms (for example, copies of proprietary SDK documentation or code from
projects with an incompatible licence). See [license.md](license.md).

**Clean implementation.** Do not copy source code from the
`ttnmapper-android-v3` submodule into `lib/` or `app/`; implement from the
design documents (REQ-C-009). The clean implementation is what makes the
project's additional permission for app-store distribution and
store/platform vendor libraries possible
([ADR-0007](design/adr/ADR-0007-editions-and-monetisation.md)); code copied
from the submodule would fall outside it. Pull requests confirm this in the
checklist. The author of TTN Mapper has permitted reuse of the original
(see [license.md](license.md#permission-from-the-original-author)); this
rule stays until it is confirmed that the permission also covers the
additional permission (OP-12).

**Unique installation id.** The permission of TTN Mapper's author has one
mandatory condition: every installed copy of Things Mapper sends its own
unique id as `userid` (REQ-C-012, FDS §3.8). Never add a feature that
copies, resets or shares an installation id between installations.

## Reporting issues

- Check whether the issue has already been reported.
- For design issues, quote the document and section (or requirement ID).
- For (future) software issues, include platform, version, steps to
  reproduce and — if relevant — a redacted log. Never paste API keys or MQTT
  passwords; the application's bug-report function redacts them, please do
  the same when reporting by hand.

## Community standards

Follow the [Code of Conduct](code_of_conduct.md). Be respectful and
collaborative.
