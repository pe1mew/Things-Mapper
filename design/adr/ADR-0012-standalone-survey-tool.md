# ADR-0012 — A standalone survey tool, and a smaller first release

Status: **Accepted** (maintainer decisions, 2026-12-20) · Date: 2026-12-20.
*Corrected 2026-12-20:* the exclusion of a server was attributed to
ADR-0008 D6, which excludes only commercial services; it rests on the scope
of 02 §4.2 and on doc 08, which plans no hosting.
*Amended 2026-12-22 (maintainer):* D5, upload is the only connection to
ttnmapper.org. Also 2026-12-22: the desktop reaches parity (TGT-01) with
release 1.1, and the app holds no demo or replay data (REQ-C-015).
Amends the timing of [ADR-0007](ADR-0007-editions-and-monetisation.md) and
[ADR-0008](ADR-0008-cost-awareness-and-support.md); their decisions stay.

## Context

Things Mapper was planned as a remake of TTN Mapper whose measurements go to
ttnmapper.org, with release 1.0 after the Raspberry Pi kiosk and Android
Auto, both editions and the money features of ADR-0007 and ADR-0008, and the
agreement with the TTN Mapper maintainer (OP-1) on the critical path
(WP-2.15).

On 2026-12-20 that basis had changed:

- **ttnmapper.org may close.** Its maintainer asked on The Things Network
  forum whether to shut it down (thread opened 2025-12-04), is looking for a
  successor and funding, would not release the collected data, and has not
  posted there since 2026-01-16. On 2026-12-20 the heatmap did not show, and
  both `/android/v4` and TTN Mapper's webhook for The Things Stack answered
  `404` (EVAL-33, OP-1, R-16).
- **No alternative takes what Things Mapper produces.** The community
  services LoRa NextGEN Mapper (`ttnmapper.live`) and the copy at
  `ttn-mapper.org` accept only uplinks from The Things Stack — a webhook, or
  for `ttnmapper.live` also an MQTT connection with the user's API key — and
  need the device to report its own position. Neither accepts the phone's
  position, which is what Things Mapper adds (verified 2026-12-20, OP-1).
- **Running a server is outside the scope** (02 §4.2; doc 08 plans no
  hosting), and it is the burden that
  is ending TTN Mapper.

Asked whether continuing makes sense, the maintainer decided to continue
with Things Mapper as a standalone survey tool and a smaller first release
(2026-12-20), and chose the Free build without money features and Android
only for that release.

## Decision drivers

- **Useful without ttnmapper.org:** the live map, the gateways that hear the
  device, levels, statistics, sessions and exports work on the device. With
  the phone as position source any node can map, also one without GNSS —
  the niche the community services leave open.
- **One maintainer** (R-4): a first release as early as possible, and no
  larger than useful.
- **No service to run** (02 §4.2) and **resource economy**
  (REQ-NF-007): data goes only where it serves a purpose.
- **No outside party on the critical path:** the rule ADR-0011 applied to
  The Things Industries applies to every operator.
- The decisions of ADR-0007 and ADR-0008 stay; only their timing changes.

## Options

| Option | Assessment |
|---|---|
| O1 Stop after phase 1 | No further effort; the design stays documented. The niche stays open. |
| O2 Continue as planned | Release 1.0 waits for the kiosk, Android Auto, both editions and OP-1; the main purpose depends on a service that may close. |
| O3 Own coverage backend | Outside the scope (02 §4.2); costs and operation are what end TTN Mapper. |
| **O4 Standalone survey tool, smaller first release** | The survey works on its own; uploads are optional; release 1.0 needs neither ttnmapper.org nor money features. **Chosen.** |

## Decision

- **D1 — A standalone survey tool.** Things Mapper's purpose is the survey
  on the device: live map, receiving gateways, levels, statistics, sessions
  and exports. Uploading is optional, and ttnmapper.org is one upload target
  beside the custom endpoint (REQ-F-085, REQ-F-173). No requirement, work
  package or release waits for OP-1 or for the operator of any upload
  service; OP-1 continues as documented. REQ-F-080 (upload to ttnmapper.org)
  and REQ-F-062 (its coverage overlay) become *should* (the overlay is
  withdrawn since, D5). Whether a release offers the ttnmapper.org target
  follows the release check of doc 09 obligation 8 (R-16). REQ-C-012 is
  unchanged: every installation keeps its own id for the uploads it may
  make.
- **D2 — Release 1.0 is the Free build on Android, without money
  features.**
  - Included: profiles, mapping, map and drive view, sessions, statistics,
    alerts and sounds, exports and imports, uploads as decided at the upload
    gate (D4), Dutch translation.
  - Not included: advertising code (the reserved ad slots stay empty and the
    build uses `NoAdProvider`), the Paid edition, billing, support products,
    the start screen, the cost page, the yearly card and the funding data —
    REQ-F-150…167 apply from release 1.2. The 1.0 listing is not monetised,
    so REQ-C-010 (payments profile, trader declaration) does not apply to
    it yet.
  - Channels: Google Play (`freePlay`), GitHub Releases (`freeFoss`), and
    F-Droid if OP-9 says yes.
  - The desktop `.deb` stays a GitHub pre-release; with the kiosk it becomes
    a supported release (**1.1**, M3.1). Android Auto comes with the Paid
    edition and the money features of ADR-0007 and ADR-0008 in release
    **1.2** (M3.2). iOS stays in phase 4. M3.3 is withdrawn; its work moves
    to these three releases.
- **D3 — A second upload format for the custom endpoint.** For profiles of
  The Things Stack, the custom endpoint may send — instead of the
  `/android/v4` JSON — an uplink message in The Things Stack's structure
  with the phone's position as `decoded_payload` (`latitude`, `longitude`,
  and when known `altitude`, `hdop`, `sats`, `accuracy`), with user-defined
  request headers (FDS-10.6, REQ-F-173). This is the shape that the webhooks
  of the community services receive from devices that report their own
  position. Only what such a service needs is sent: no raw payload, no other
  decoded fields, no device version or correlation ids (REQ-NF-007). Things
  Mapper ships no preset for a service of a third party unless its operator
  agrees (REQ-C-013, OP-14); the user may configure any endpoint. Whether a
  service accepts these messages from Things Mapper has not been tested: no
  data was sent to either service.
- **D4 — Upload gate before WP-2.8.** Before WP-2.8 starts, the maintainer
  decides which upload targets it builds and records the outcome in 07 §3:
  - (a) **ttnmapper.org**, if `/android/v4` answers (doc 09 obligation 8);
  - (b) **the custom endpoint** with both formats, if the maintainer, or
    users the maintainer knows, will use it — an own receiver, or a service whose
    operator agreed (OP-14);
  - (c) **none**: WP-2.8 then delivers only the outbox with the upload state
    on the device (ADR-0005 stays, so that targets can be added later
    without a migration), and REQ-F-080…089, 172, 173 move to a later
    release.

  For the ttnmapper.org target the check is repeated before each release
  (R-16).

  *Outcome so far (maintainer, 2026-12-22):* (b) is built, so (c) no longer
  applies; (a) stays open until its endpoint answers.
  *Outcome 2026-12-24:* it answers, so (a) applies too.
- **D5 — Upload is the only connection to ttnmapper.org** (maintainer,
  2026-12-22). Things Mapper is a tool that collects data. What
  ttnmapper.org makes of that data is shown on ttnmapper.org, not in the
  app. The app therefore has no coverage overlay (REQ-F-062 is withdrawn)
  and fetches nothing else from that service. What it took over from TTN
  Mapper — the colour scale, the upload rules and the JSON format — is
  written down in this design and built in, not looked up. The service may
  end at any time (R-16), and the app is prepared for it (REQ-C-014):
  nothing but the upload notices, a silent server is not asked over and over
  (FDS-10.2), and a release can leave the target out (FDS-10.1). The custom
  endpoint is then the way to upload.

## Consequences

- **02:** §1.3, §4.1, §4.2, REQ-F-062 and REQ-F-080 (M → S), REQ-F-085,
  REQ-C-002, TGT-02, TGT-09 (counted from release 1.2), OP-1 (off the
  critical path), OP-9, A-2, timing notes in §6.16 and §6.17; new REQ-F-173,
  REQ-C-013 and OP-14.
- **03:** FDS-10.4 and the new FDS-10.6; timing notes in FDS-17 and FDS-18.
- **04:** SCR-09 (payload format, headers, the URL as a secret field);
  timing notes in §5a and §5b.
- **05:** `UplinkMessagePayloadBuilder` and `CustomEndpointConfig`
  (TDS-4.3); timing notes in TDS-9.5 and TDS-9.6.
- **06:** TC-UP-18 and TC-UP-19; milestone exit criteria (§11).
- **07:** approach, milestones (M2.4 is release 1.0, M3.1 release 1.1, M3.2
  release 1.2, M3.3 withdrawn), the upload gate, new WP-2.18, WP-2.15…2.17
  and WP-3.5…3.7, sequencing, release strategy, budget.
- **Users of the Free build** see the ad slots filled from release 1.2 on,
  when the sponsor catalogue starts; that update says so in its notes.
- **Money:** income starts with release 1.2 at the earliest. Until then the
  maintainer carries the costs of doc 08 (Google Play registration and
  hardware); doc 08 §5 notes it.
- **D5 (2026-12-22):** 01 §6 and EVAL-19; 02 §1.3, §3, REQ-F-062 and A-2
  withdrawn, REQ-F-172, new REQ-C-014; 03 FDS-8.3 withdrawn, FDS-10.1 and
  FDS-10.2; 04 *Map layers* and the drawings; 05 TDS-5.2, TDS-7, TDS-R-15;
  06 TC-MA-05 withdrawn, TC-UP-22…24; 07 WP-2.8, WP-2.18, R-16; 09 §9. The
  user no longer sees in the app where others have measured already;
  ttnmapper.org shows that in a browser.
- **If the gate builds no target** (D4 c), release 1.0 is a survey tool that
  keeps everything on the device; exports remain the way to share data.
  *Does not apply since 2026-12-22:* the custom endpoint is built.

## Links

[02 Requirements REQ-F-062, REQ-F-080, REQ-F-085, REQ-F-173, REQ-C-013, REQ-C-014, OP-1, OP-14](../02-requirements.md),
[03 FDS FDS-10.4, FDS-10.6](../03-fds.md),
[07 Implementation plan §2, §3](../07-implementation-plan.md),
[ADR-0005](ADR-0005-storage-and-outbox.md),
[ADR-0007](ADR-0007-editions-and-monetisation.md),
[ADR-0008](ADR-0008-cost-awareness-and-support.md),
[ADR-0011](ADR-0011-linking-without-typed-key.md).
