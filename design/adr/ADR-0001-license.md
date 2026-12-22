# ADR-0001 — Licence: GPL-3.0-only

Status: **Accepted**, amended by [ADR-0007](ADR-0007-editions-and-monetisation.md) · Date: 2026-09-11 (amended 2026-10-24; upstream permission recorded 2026-12-19)

## Context

Things Mapper is a remake of the TTN Mapper Android app
(`ttnmapper-android-v3`, JP Meijers). The upstream repository's `LICENSE`
file is the unmodified GNU GPL v3.0 text; the source files carry no
per-file notices and there is no "or any later version" statement. The
remake reuses the upstream's behaviour, data contracts, mapping rules,
Packet Broker conventions, recorded test fixtures and — where convenient —
code, which makes it a derived work in the sense of the GPL. The repository
scaffold copied from another project of the maintainer was MIT-licensed and
had to be corrected.

## Decision drivers

- Legal correctness for a public repository containing a derived work.
- Simplicity for contributors (one licence for everything).
- Compatibility with the planned dependency set and distribution channels.

## Options

| Option | Assessment |
|---|---|
| **GPL-3.0-only** | Matches the upstream grant exactly; no consent needed; Apache-2.0/MIT/BSD/LGPL/MPL dependencies are compatible one-way; F-Droid and GitHub distribution are straightforward; Google Play accepts GPL apps in practice. |
| GPL-3.0-or-later | Preferable for long-term flexibility, but the upstream grant is v3 without "or later"; relicensing the derived parts to "or later" would need the upstream copyright holders' agreement. Could be applied to *new* files only, at the cost of a mixed repository. |
| Permissive licence via clean-room rewrite | Would require not reusing any upstream expression (code, fixtures) and documenting the clean-room process; contradicts the project's intent to build on the original and adds no practical benefit for a community tool. |

## Decision

The whole repository is licensed **GPL-3.0-only**. Source files carry
`SPDX-License-Identifier: GPL-3.0-only`. Contributions are accepted under
the same terms (inbound = outbound). The upstream authors are credited in
`license.md` and in the About screen.

## Consequences

- Every runtime dependency must be GPL-3.0-compatible; the TDS dependency
  table is checked by a licence report in CI (TC-DS-06). Proprietary SDKs
  (including Google Play Services libraries) cannot be part of the `foss`
  build; the optional `play` flavour links Play Services location as a
  system-provided library, which is the common practice for GPL Android apps
  but should be reviewed before the first Play release.
- Binary distributions must offer the corresponding source; the public
  repository and tagged releases satisfy this.
- A future **iOS shell** faces the known tension between GPLv3 and the App
  Store terms (the FSF's position is that they are incompatible). Options
  then: distribution outside the App Store (TestFlight/enterprise/alternative
  marketplaces where available) or an additional permission, which would
  require the agreement of all copyright holders including upstream. This
  is recorded as risk R-9 in the implementation plan and decided in
  phase 4.
- If the project ever becomes a fully clean-room implementation, this ADR
  must be revisited before any licence change.

## Amendment (2026-10-24)

The maintainer decided to publish Free (with advertisements) and Paid
editions on Google Play and — later — the Apple App Store
([ADR-0007](ADR-0007-editions-and-monetisation.md)). Two consequences for
this decision:

- GPL-3.0-only **stays** the licence of the repository.
- Linking a proprietary ad SDK and distributing through the App Store need a
  GPLv3 section 7 additional permission. Because this ADR treats the remake
  as a derived work of ttnmapper-android-v3, that permission requires either
  a clean implementation of `app/` without upstream code (route L-A, after
  which the "derived work" basis of this ADR is narrowed to the design
  documents and test-only fixtures) or the upstream authors' agreement
  (route L-B). The choice is open point OP-8; until it is decided no such
  library is linked and the clean-implementation rule (REQ-C-009) applies
  from the first line of code. The iOS consequence above is handled there.

**Route L-A chosen (2026-10-24).** The additional permission is in force
(see `license.md`): (a) store and platform vendor libraries, excluding
advertising, analytics and tracking libraries; (b) distribution through
application stores. The basis of this ADR changes accordingly: the
application code is a clean implementation written from the design
documents; only the evaluation's excerpts and the test-only fixtures come
from ttnmapper-android-v3 and remain under the plain GPL-3.0. GPL-3.0-only
remains the licence of the whole repository.

## Upstream permission (recorded 2026-12-19)

At The Things Conference 2026 (22–23 September 2026) JP Meijers gave the
maintainer permission to develop Things Mapper as a rebuild of TTN Mapper
and to reuse everything from ttnmapper-android-v3. The one mandatory
condition: every installed copy of Things Mapper carries a unique
identifier, so that the TTN Mapper maintainer can filter out each
installation's data on ttnmapper.org. This condition is requirement
REQ-C-012 and is met by the installation id sent as `userid` (FDS §3.8,
TDS-5.5).

Consequences for this decision:

- GPL-3.0-only stays the licence of the repository; reused upstream code
  is used under that licence with its author's consent.
- Licence route L-B of ADR-0007 D5 is now open in principle. Whether the
  permission also lets the additional permission in license.md apply to
  reused upstream code (store vendor libraries, app-store distribution) is
  open point OP-12. Until that is answered, the clean-implementation rule
  REQ-C-009 stays in force, so that the store builds remain covered whatever
  the answer is.
- *Changed 2026-12-22 (maintainer):* the oral permission and the oral
  approval of the upload are enough; no written confirmation is waited for
  (OP-1). Was: a written confirmation is to be filed with the repository.

## Links

[license.md](../../license.md), [01 Evaluation EVAL-31](../01-evaluation.md),
[02 Requirements REQ-C-001](../02-requirements.md).
