# Memory index — Things Mapper

Reached from `AGENTS.md`. Shared through git by everyone who works on the
project; personal notes belong in your own agent's private memory, not here.
Topic files are read when their trigger applies. When this index and a
topic file disagree about current state, this index wins — then fix the
topic file.

| File | When to load | Key insight |
|---|---|---|
| `memory/ttnmapper-upstream.md` | Upload behaviour, licence, anything involving ttnmapper.org or the original app | Permission with one condition; clean-implementation rule still holds; the server contract is reconstructed and pinned |
| `memory/gotcha-log.md` | Something behaves strangely, a merge conflicts, a check fails | Problem → Root cause → Fix, newest first |

## Current state (2026-12-20)

- Phase 1 (design). No application code; `lib/` and `app/` hold READMEs only.
- Recently settled: the original author's permission and the unique
  installation id (REQ-C-012), the written `/android/v4` contract (doc 09),
  the on-device upload check (REQ-F-089), the resource-economy principle
  (REQ-NF-007), shared libraries (ADR-0009) and the iOS setup (ADR-0010).
- Open points that block or shape work — full list in
  `design/02-requirements.md` §10:
  - **OP-1** — the permission is not yet confirmed in writing; the TTN
    Mapper maintainer has not yet reviewed doc 09.
  - **OP-2** — ChirpStack v4 network id: proposal `NS_CHIRP://{network name}`.
    Until it is confirmed, `network_id` is omitted.
  - **OP-12** — whether the permission also covers the additional
    permission in `license.md` for reused code: (a) store and platform
    vendor libraries, (b) app-store distribution. REQ-C-009 stays in force
    until then.
  - **OP-11** — the Apple hardware purchase decides when iOS (WP-4.1) starts.
- Next phase: phase 2 starts with WP-2.1 (two Gradle builds, CI, packaging
  check, iOS skeleton) — `design/07-implementation-plan.md`.

## Key paths

| Path | What |
|---|---|
| `design/README.md` | Document index, ID scheme, traceability conventions |
| `design/02-requirements.md` | Requirements, targets (TGT), open points (OP) |
| `design/03-fds.md` | Functional design: what the system does |
| `design/05-tds.md` | Technical design: how it is built |
| `design/06-test-plan.md` | Test cases traced to requirements |
| `design/09-ttnmapper-v4-contract.md` | Upload contract, pinned to an ingress-api commit |
| `design/adr/README.md` | Decision records index |
| `license.md` | GPL-3.0-only, additional permission, the author's permission |
| `scripts/check-docs.py` | Document consistency checks (also run in CI) |

Last audit: never
