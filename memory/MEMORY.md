# Memory index — Things Mapper

Last audit: 2026-12-22 (defects, fixed the same day)

Reached from `AGENTS.md`. Shared through git by everyone who works on the
project; personal notes belong in your own agent's private memory, not here.
Topic files are read when their trigger applies. Keep this index short:
settled decisions go to their own file. When this index and a topic file
disagree about current state, this index wins — then fix the topic file.

| File | When to load | Key insight |
|---|---|---|
| `memory/ttnmapper-upstream.md` | Upload behaviour, licence, anything involving ttnmapper.org or the original app | Oral permission with one condition, which is enough; clean-implementation rule still holds; the server contract is reconstructed and pinned; the endpoint answered `404` on 2026-12-20 |
| `memory/settled-decisions.md` | Before proposing a feature or a change, or asking the maintainer a question | What is decided, where it is recorded, and what one would not expect |
| `memory/kiosk-and-hardware.md` | Working on the Raspberry Pi kiosk, or testing on a real device | The kiosk has a repository of its own; which phones, Pis and displays exist |
| `memory/gotcha-log.md` | Something behaves strangely, a merge conflicts, a check fails | Problem → Root cause → Fix, newest first |

## Current state (2026-12-23)

- Phase 1 (design) has reached its goal and **phase 2 has started: WP-2.1 on
  the MacBook**, all 4 steps are done except one decision for the
  maintainer (below). `lib/core` builds and is tested
  on the JVM, Android and the iOS simulator; `app/desktop` is a bare window,
  `app/ios` a skeleton app of both editions. The design documents are
  still marked *Draft*; the design review of 01–07 is done and worked in.
  `scripts/check-docs.py` passes. It checks only the Markdown files git
  would commit, so folders git ignores (`scratch/`, `secrets/`, a clone
  excluded in `.git/info/exclude`) are skipped; without git it walks the
  tree.
- **Settled decisions** are in `memory/settled-decisions.md`: uploads and
  servers, nodes and positions, screens, the design review. Read it before
  proposing something or asking the maintainer.
- Open points that block or shape work — full lists in
  `design/02-requirements.md` §10 (OP), `design/04-gui-design.md` §11
  (GUI-OP) and `design/05-tds.md` §14 (TDS-OP):
  - **OP-1** — the oral permission and approval are enough (maintainer,
    2026-12-22). Still to announce: User-Agent and expected volumes; the TTN
    Mapper maintainer has not yet reviewed doc 09 (its §13 lists the
    questions).
  - **OP-1, the endpoint** — `integrations.ttnmapper.org` answered `404` on
    2026-12-20 and the service may close (`memory/ttnmapper-upstream.md`).
    Since ADR-0012 OP-1 is off the critical path.
  - **OP-14** — no community service has agreed to a preset, and whether
    `ttnmapper.live` or `ttn-mapper.org` accepts the uplink-message format
    from the app is untested. Nothing waits for it. Do not draft or send
    messages to their operators (maintainer, 2026-12-22).
  - **OP-12** — only for reusing code of the original app: whether the
    permission also covers the additional permission in `license.md`.
    REQ-C-009 (no upstream code in `lib/` or `app/`) stays in force until
    then; nothing else waits for it.
  - Early in phase 2: OP-6 Pi 3B and Pi 4 performance (WP-2.1, WP-2.4),
    OP-5 The Things Stack endpoints.
  - Before release 1.0 (WP-2.18, M2.4): OP-9 F-Droid.
    Before store publishing of the editions (WP-3.7, release 1.2 at
    M3.2): OP-10 / GUI-OP-5 edition names.
- **The Raspberry Pi kiosk is developed in a repository of its own**
  (maintainer, 2026-12-22), `pe1mew/Things-Mapper-rpi3b-draginoshield`. Its
  state, and all test hardware: `memory/kiosk-and-hardware.md`.
- **On hold: the proxy** (ADR-0013; maintainer, 2026-12-22: lower
  priority). Do not continue it unless the maintainer asks.
  - It lives in `pe1mew/Things-Mapper-proxy`: AGPL-3.0-only, identifiers
    with the prefix `PX-`, design documents only.
  - Reached: requirements (01), functional design (02) and technical
    design (03) as drafts; a web server in front ends TLS (PX-ADR-0002);
    Rust (PX-ADR-0003, D1).
  - To resume: the maintainer reviews PX-ADR-0003 D2–D4 (hyper behind a
    gate, SQLite, packaging) and the limits in 02 §5; then the test plan
    (04) and the contract (05). Contract version 1 starts WP-4.6 and doc
    10; 02 §6 of the proxy lists what then changes in this repository.
- Waiting for the maintainer:
  - The trial of ADR-0015 (*Accepted* 2026-12-22), a node controlled from the
    app (WP-4.7, OP-17): it needs no app code, only a node program that logs
    what it sends, to compare with what the network heard. The rest of WP-4.7
    depends on its result. Firmware stack: RadioLib first, arduino-lmic
    second. The RadioLib node in the kiosk repository joins and sends, but the
    trial itself has not started; start it only when the maintainer asks.
  - OP-16, the RFM95 on the Pi: open are only its keys, its registration and
    the regions. The maintainer's study of LoRaWAN stacks is the input, and
    since 2026-12-22 the results in the kiosk repository; read both before
    researching stacks or the receive-window timing. WP-4.5 waits for the
    result of the trial. LoRaMac-node, the study's first choice, is archived
    since 2026-11-02; alternatives are compared in ADR-0015.
- Phase 2, now in WP-2.1 (two Gradle builds, CI, packaging
  check, iOS skeleton) — `design/07-implementation-plan.md`.
  - **Entry criteria** (07 §8): all met since 2026-12-22. The app icon is
    chosen (04 §2.5) and stands in the README: make every icon from
    `design/gui/app-icon-master.svg`, never draw it again. The ruleset on
    `main` refuses force pushes and deletion for everybody, so a pushed commit
    is never amended.
  - **Where:** Android and iOS are developed on the maintainer's MacBook Air
    (maintainer, 2026-12-22), with WP-2.1; tools: `app/ios/README.md`. The
    kiosk is developed in its own repository (above), on the Windows PC and
    the Pi. In this repository the Windows PC is used for the design only:
    install no build tools for the apps and start no app code there.
  - Order, one commit each: (1) *done:* `lib/` with one tested function and
    `.github/workflows/lib.yml`; how to build: `lib/README.md`; (2) *done:* the
    bare desktop window and its `.deb` packages in CI, how to build:
    `app/README.md`; (3) *done:* the iOS skeleton, how to build:
    `app/ios/README.md`; (4) *done:* the plugin
    and the check for interface modules (ADR-0014), how to add one:
    `lib/README.md`; `lib/testing`, Dependabot, issue templates.
  - **WP-2.2 is done:** domain model, ports and rules in `lib/core`. TDS-4.2
    names the three ports that come later.
  - **WP-2.3 is done:** adapters in `lib/format-tts` and
    `lib/format-chirpstack`, tested on made-up messages and on anonymised
    recordings of real nodes (12 and 10).
  - **WP-2.4 has started:** `lib/map` draws points, lines and gateways, and is
    measured on the Pi 3B and on the Pi 4 at 800×480, which reaches the target
    (TDS §7.3). To do: measure on the Pi 4 with the Touch Display 2 and on the
    phone, which decides go or no-go (ADR-0003); loading
    and caching tiles (TC-MA-03, 04, TC-N-06); gateways that overlap, and
    labels (TC-MA-12, 13); follow mode; the slide of a settling point.
  - TC-LB-05 is only complete when its three modules exist (WP-2.7, WP-2.8);
    listing a module for one Android variant only comes with WP-2.12.
  - The bare window is measured on the Raspberry Pi 3B (OP-6, R-18): figures
    in TDS §9.3, method in `memory/kiosk-and-hardware.md`. Since
    then the package contains class archives, which nearly halve the start
    time (`app/desktop/packaging/make-class-archive.sh`). The first
    start after booting waits 25 s for the desktop portal: gotcha log, to be
    solved in the kiosk (WP-3.1).
  - **For the maintainer:** decide whether the ruleset on `main` shall require
    the CI checks (WP-2.1): that also blocks a direct push of a commit that CI
    has not checked.
  - `compileSdk` rises to 37.1 with the first Compose library for Android,
    WP-2.10 (TDS-9.1); that needs the SDK platform 37.1 on the MacBook.

## Key paths

| Path | What |
|---|---|
| `design/README.md` | Document index, ID scheme, traceability conventions |
| `design/02-requirements.md` | Requirements, targets (TGT), open points (OP) |
| `design/03-fds.md` | Functional design: what the system does |
| `design/05-tds.md` | Technical design: how it is built |
| `design/06-test-plan.md` | Test cases traced to requirements |
| `design/09-ttnmapper-v4-contract.md` | Upload contract, pinned to a server commit (`ttnmapper-services`) |
| `design/11-node-interface.md` | Contract with a connected node: messages, times, duties of both sides |
| `design/adr/README.md` | Decision records index |
| `license.md` | GPL-3.0-only, additional permission, the author's permission |
| `scripts/check-docs.py` | Document consistency checks (also run in CI) |
