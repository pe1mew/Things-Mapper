# 06 — Test plan

Status: **Draft**

| Rev | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-09-11 | R. Welling (with Claude) | First complete version |
| 0.2 | 2026-10-24 | R. Welling (with Claude) | Project renamed to Things Mapper; editions (ADR-0007): TC-ED-01…14, both editions in CI, car tests on the Paid edition |
| 0.3 | 2026-10-24 | R. Welling (with Claude) | Sponsor catalogue is the only ad source (OP-7); licence route L-A (OP-8); no ad consent |
| 0.4 | 2026-10-24 | R. Welling (with Claude) | Free start screen; cost awareness and voluntary support (ADR-0008); budget per milestone |
| 0.5 | 2026-10-25 | R. Welling (with Claude) | Linux fixes: §6.22 packaging install tests TC-PK-01/02; TC-KI-08 boot to kiosk, TC-KI-09 provisioning-file precedence, TC-KI-03 owner/mode cases; TC-SO-06 desktop settings survive a power cut; CI-Desktop builds in `debian:12` |
| 0.6 | 2026-10-25 | R. Welling (with Claude) | Libraries tested as libraries (ADR-0009): principle, CI-iOS environment, §6.23 TC-LB-01…04, unit level on every target, PR checklist, traceability for REQ-NF-045 |
| 0.7 | 2026-10-25 | R. Welling (with Claude) | iOS development setup (ADR-0010): §6.24 TC-IO-01…03, CI-iOS builds the iOS app, LAB-Mac; early packaging check: TC-PK-01/02 and TC-IO-01/02 in the M2.1 exit |
| 0.8 | 2026-12-19 | R. Welling (with Claude) | Unique installation id (REQ-C-012): TC-UP-09 changed (no reset), new TC-UP-12…14 and TC-RU-08; TC-ED-09 expects separate ids; traceability |
| 0.9 | 2026-12-19 | R. Welling (with Claude) | TC-UP-15 conformance with the ingress API at the commit pinned in doc 09 |
| 0.10 | 2026-12-20 | R. Welling (with Claude) | TC-UP-16 upload check; TC-UP-15 proves device and server agree; TC-UP-11, TC-F-01 and field protocol count only measurements that pass the check |
| 0.11 | 2026-12-20 | R. Welling (with Claude) | Upload check (REQ-F-089, FDS-10.5) applies to the custom endpoint as well: same verdict as for ttnmapper.org |
| 0.12 | 2026-12-20 | R. Welling (with Claude) | TC-UP-16 covers the custom-endpoint override and its warning (REQ-NF-007); TC-UP-02, TC-F-02 and the field protocol compare only uploaded measurements and allow `userid` to differ (TGT-03) |
| 0.13 | 2026-12-20 | R. Welling (with Claude) | TC-UP-16 covers switching the override off and the kept check result; TC-KI-03 covers the provisioned override; TC-N-06 traces to REQ-NF-007 |
| 0.14 | 2026-12-20 | R. Welling (with Claude) | TC-KI-03 covers a refused `secret_file` of the provisioned custom endpoint |
| 0.15 | 2026-12-20 | R. Welling (with Claude) | From the GUI walkthrough (01 §9): TC-PR-11…13 secret fields, TC-SE-08 start after the permission flow, TC-SE-09 notification posts, TC-ST-11 export file names, TC-MA-12…14 gateway markers and first zoom; traceability |
| 0.16 | 2026-12-20 | R. Welling (with Claude) | TC-UP-15 builds the ingress API as doc 09 §11 prescribes: the archived, MIT-licensed ingress-api `4e93ff6` while it handles Things Mapper's payloads like the pinned `ttnmapper-services` commit |
| 0.17 | 2026-12-20 | R. Welling (with Claude) | TC-UP-17: an upload target whose endpoint is not found pauses and resumes (REQ-F-172) |
| 0.18 | 2026-12-20 | R. Welling (with Claude) | ADR-0012: fixture GOLD-UPLINK, TC-UP-18 uplink-message format, TC-UP-19 no third-party presets; §11 exit criteria for release 1.0 (M2.4), 1.1 (M3.1) and 1.2 (M3.2), M3.3 withdrawn |
| 0.19 | 2026-12-20 | R. Welling (with Claude) | LAB-Mac: the MacBook Air and iPhone XR bought second-hand, Apple Developer Program enrolled (doc 08 I-11…I-13) |
| 0.20 | 2026-12-20 | R. Welling (with Claude) | TC-UP-20 success rule: unexpected answers, redirects and the pause (REQ-F-174) |
| 0.21 | 2026-12-20 | R. Welling (with Claude) | TC-UP-21: HTTP 401 and 403 pause a target; a changed target ends the pause (REQ-F-172) |
| 0.22 | 2026-12-20 | R. Welling (with Claude) | ADR-0011 accepted: TC-PR-14 link with the pasted key, TC-PR-15 paste helper and devices heard, TC-PR-16 profile transfer with the key; TC-PR-08 withdrawn |
| 0.23 | 2026-12-20 | R. Welling (with Claude) | ADR-0014: TC-LB-05 interfaces chosen by the build, TC-LB-06 no module names an interface module, TC-LB-07 two bindings side by side |
| 0.24 | 2026-12-20 | R. Welling (with Claude) | Live view and position at the reception time (REQ-F-179…182): new TC-PO-10…14, TC-MA-15, TC-IS-06, TC-F-08; TC-PO-01 counts from the reception time; TC-P-02 includes provisional points; TC-F-02 lets the position differ (TGT-03); M2.4 and traceability |
| 0.25 | 2026-12-20 | R. Welling (with Claude) | Review of rev 0.24: TC-PO-09 and TC-PO-10 check that no position is interpolated across a gap; TC-PO-14 and TC-ST-06 cover the track in the GeoJSON export |
| 0.26 | 2026-12-21 | R. Welling (with Claude) | Nodes of an application (REQ-F-183): new TC-PR-17; traceability |
| 0.27 | 2026-12-22 | R. Welling (with Claude) | ADR-0013 accepted: new TC-PR-18 proxy profile, TC-IN-17 long polling, TC-IN-18 catch-up, TC-IN-19 no answer; exit criteria for WP-4.6; traceability |
| 0.28 | 2026-12-22 | R. Welling (with Claude) | Consistency review: TC-PR-17 moves from M2.3 to M2.4, where WP-2.13 delivers the session statistics; TC-IN-17 covers a full idle wait and the device filter, TC-IN-19 a proxy that stops answering during a session; TC-DS-01 the stream code; traceability |
| 0.29 | 2026-12-22 | R. Welling (with Claude) | Onboarding (FDS-12.1): TC-SO-01 extended, new TC-SO-07 permission answers, TC-SO-08 interruption, TC-PR-19 nothing heard and incomplete profile; TC-SE-08 with notifications refused; traceability, M2.3 |
| 0.30 | 2026-12-22 | R. Welling (with Claude) | *Nodes heard* on the screens (GUI-OP-10): TC-PR-03, 15 and 17; TC-SO-03 checks the word |
| 0.31 | 2026-12-22 | R. Welling (with Claude) | TC-PR-17: the help sheet names the fair use policy for The Things Network only; traceability REQ-F-186…189 (ADR-0015, *Proposed*) |
| 0.32 | 2026-12-22 | R. Welling (with Claude) | New TC-SO-09 About, TC-MA-16 base map follows the theme; TC-MA-06 and TC-MA-09 made precise (04 *Map layers*); TC-MA-09/10 at M2.4, when their parts exist. Upload is the only connection to ttnmapper.org: TC-MA-05 withdrawn, new TC-UP-22…24 (REQ-C-014, REQ-F-172), TC-UP-05 follows; TC-UP-18/19 without condition, the custom endpoint is built |
| 0.33 | 2026-12-22 | R. Welling (with Claude) | Position per node (REQ-F-190, REQ-F-191): new FIX-POS, TC-PO-15…17, TC-PR-20, TC-SE-10, TC-MA-17, TC-F-09; TC-PR-17, TC-SE-03 and TC-UP-18 follow |
| 0.34 | 2026-12-22 | R. Welling (with Claude) | Design review of 2026-12-22 ([review](reviews/2026-12-22-design-review.md)): new TC-PR-21…23, TC-SE-11…13, TC-PO-18, TC-RU-09, TC-ST-12, TC-IS-07, TC-UP-25…29, TC-SO-10, TC-DS-08, TC-CA-07, TC-KI-10; TC-RT-03 withdrawn; many expected results follow the corrected 02 to 05; field protocol: the server of the custom endpoint is stopped instead of airplane mode, and stored measurements are counted against what the app received (§7); tests at the milestone where their function exists (§11); emulator with API 26, Pi 4 and GPS tracker available (§4) |
| 0.35 | 2026-12-22 | R. Welling (with Claude) | TC-CA-07: the start with a locked phone is expected to work (REQ-F-120) |
| 0.36 | 2026-12-22 | R. Welling (with Claude) | The maintainer's hardware (§4): Galaxy S9 and Huawei for daily tests, new LAB-Phone-C (Galaxy S23) for acceptance, Raspberry Pi 500 for the Pi 5, GPS of a Dragino HAT, a phone's hotspot for the Pi; TC-KI-01, TC-UP-28, TC-F-03, §7 and §11 follow |
| 0.37 | 2026-12-22 | R. Welling (with Claude) | The Touch Display 2 is available, on the Raspberry Pi 4 (§4) |
| 0.38 | 2026-12-22 | R. Welling (with Claude) | TC-P-03: on the Raspberry Pi 4 once with each display (REQ-NF-003) |
| 0.39 | 2026-12-22 | R. Welling (with Claude) | New TC-SO-11 (app icon, REQ-C-006), at M2.3 |
| 0.40 | 2026-12-22 | R. Welling (with Claude) | ADR-0016: new TC-LB-08 (exchangeable nodes behind the node interface, REQ-NF-048); TC-F-03 with an unconnected node |
| 0.41 | 2026-12-22 | R. Welling (with Claude) | Raspberry Pi 3B supported: new LAB-Pi3, in TC-KI-01, TC-P-01/03/04, TC-F-03, TC-PK-02 and the exit criteria; new TC-PO-19 (GPS on the shield and on USB); no gpsd: TC-PO-05 withdrawn, TC-PO-03/04/06/18 and TC-RT-02 changed; TC-LB-05 also without a position source |
| 0.42 | 2026-12-22 | R. Welling (with Claude) | New TC-LB-09: the node interface line by line, against document 11 |
| 0.43 | 2026-12-22 | R. Welling (with Claude) | TC-PK-01/02: also the libraries and the window; the kiosk files from WP-3.1 |
| 0.44 | 2026-12-23 | R. Welling (with Claude) | TC-LB-06: also the sources, and a LoRaWAN stack or radio driver (REQ-NF-048) |
| 0.45 | 2026-12-23 | R. Welling (with Claude) | TC-PK-01: the class archives of the package are used |
| 0.46 | 2026-12-23 | R. Welling (with Claude) | TC-PO-11 names its work package, WP-2.3, because it needs the fixtures |
| 0.47 | 2026-12-23 | R. Welling (with Claude) | WP-2.3: where the fixtures are and what they are made from; TC-IN-03 checks the order of the Packet Broker rules; FIX-CS3 is one event |
| 0.48 | 2026-12-23 | R. Welling (with Claude) | TC-PO-11: the reception time of ChirpStack |
| 0.49 | 2026-12-23 | R. Welling (with Claude) | FIX-TTS has its recorded messages (12, SF7 to SF12); FIX-CS4 has 2 of the 10 |
| 0.50 | 2026-12-23 | R. Welling (with Claude) | FIX-CS4 has its 10 recorded messages |
| 0.51 | 2026-12-23 | R. Welling (with Claude) | Raspberry Pi 3B primary target with values of its own (TC-P-01, TC-P-03); Touch Display 2 out of LAB-Pi4, LAB-Pi5, TC-KI-01 and TC-P-03 |
| 0.52 | 2026-12-23 | R. Welling (with Claude) | TC-P-03: a moving map must also show its points and lines everywhere; how it is measured |
| 0.53 | 2026-12-23 | R. Welling (with Claude) | New TC-KI-11: the kiosk on a UPS; TC-LB-09 uses the schema and the example lines of document 11 |
| 0.54 | 2026-12-23 | R. Welling (with Claude) | TC-LB-09: interface version 0.2 with set-up, keys, content and the duty cycle switch; TC-KI-11: the mapper ends in order, *Shut down* with a UPS; ADR in TC-LB-09 and TC-PR-17; new TC-SO-12 two levels of detail (*Proposed*) |
| 0.55 | 2026-12-23 | R. Welling (with Claude) | TC-SO-12: REQ-F-197 accepted |
| 0.56 | 2026-12-23 | R. Welling (with Claude) | TC-IN-01, TC-IN-02, TC-LB-09: powers as reported (REQ-F-198) |
| 0.57 | 2026-12-23 | R. Welling (with Claude) | New TC-KI-12 day and night on the kiosk; TC-SO-05 during a session (REQ-NF-031) |
| 0.58 | 2026-12-23 | R. Welling (with Claude) | New TC-KI-13: dimming at night (REQ-F-199) |
| 0.59 | 2026-12-23 | R. Welling (with Claude) | TC-P-03: tiles from the disk, and no shorter phases |
| 0.60 | 2026-12-23 | R. Welling (with Claude) | TC-MA-11: light edge along blue and black lines at night |
| 0.61 | 2026-12-23 | R. Welling (with Claude) | TC-MA-12: many gateways at every zoom |
| 0.62 | 2026-12-23 | R. Welling (with Claude) | New TC-KI-14: zooming on the kiosk |
| 0.63 | 2026-12-24 | R. Welling (with Claude) | TC-MA-07, 14 and 17 also as unit tests; TC-MA-07 with zooming while following |
| 0.64 | 2026-12-24 | R. Welling (with Claude) | New TC-MA-18 swipe and double tap; TC-MA-15 with the slide |
| 0.65 | 2026-12-24 | R. Welling (with Claude) | TC-MA-11: approved pictures, and the tolerance as measured |
| 0.66 | 2026-12-24 | R. Welling (with Claude) | New TC-MA-19: the map in the direction of travel (REQ-F-200) |
| 0.67 | 2026-12-24 | R. Welling (with Claude) | TC-UP-16: discarded and rejected items follow the override too; TC-ST-02 from the first release on; TC-ST-12: 6 s instead of 2 s for the foreign transaction |
| 0.68 | 2026-12-24 | R. Welling (with Claude) | TC-PO-08: the *Position* sheet; TC-SO-02: the pages of the settings |
| 0.69 | 2026-12-24 | R. Welling (with Claude) | New TC-PO-20 (NMEA sentences, document 13); TC-PO-06: lock and nothing written; TC-PO-07: height; TC-ST-06: height as a property |
| 0.70 | 2026-12-24 | R. Welling (with Claude) | New TC-MA-20: map controls clear of the buttons of the system, upright and sideways |
| 0.71 | 2026-12-24 | R. Welling (with Claude) | TC-LB-09: channels that the network changes (REQ-F-201, node interface 0.3) |
| 0.72 | 2026-12-24 | R. Welling (with Claude) | TC-IN-06: a message over 64 kB; TC-SE-11: a stub for the uploads in WP-2.6, the real workers in WP-2.8 |
| 0.73 | 2026-12-24 | R. Welling (with Claude) | WP-2.7: the MQTT tests run with a broker of their own on the JVM and on Android, and with an installed Mosquitto in CI, no longer with a container (§2.1, §4, §9); TC-PR-06, TC-IN-09 to TC-IN-13 as built |
| 0.74 | 2026-12-24 | R. Welling (with Claude) | TC-LB-09: a node that refuses the channels of its list, as a LoStik does when the network asks for repeats (document 11 §9) |
| 0.75 | 2026-12-24 | R. Welling (with Claude) | WP-2.8: GOLD-INGRESS and GOLD-UPLINK come from a generator of their own; TC-UP-02 compares with what the code of TTN Mapper v3 makes of the messages, because no recorded uploads exist, and names every difference; TC-UP-15 not run yet; TC-UP-19 by a script in CI; TC-LB-05: which half waits for the shells |
| 0.76 | 2026-12-24 | R. Welling (with Claude) | TC-UP-15: the Windows PC has Docker (maintainer), so the test can run there |
| 0.77 | 2026-12-24 | R. Welling (with Claude) | TC-UP-15 passed on 2026-12-24; its tool is `tools/ingress-conformance` |
| 0.78 | 2026-12-24 | R. Welling (with Claude) | WP-2.9: TC-RT-01, TC-RT-02 and TC-PO-09 say what every build checks; TC-PO-09: an uplink delivered before the first fix after the tunnel has no position (FDS-4.3) |
| 0.79 | 2026-12-24 | R. Welling (with Claude) | WP-2.10: TC-IS-01 in both languages and with a large font; TC-SO-04 by a script of the project, because Android Lint does not see Compose; TC-MA-20, TC-CX-02 and TC-PR-12 say what a test checks; the indicator bar instead of the chips |
| 0.80 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, first step: TC-PO-06 and TC-RT-02 say what every build checks, with a simulated port made by Python instead of `socat` |
| 0.81 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, second step: TC-KI-03 has a unit part, TC-LB-03 says how the keyring is tested |
| 0.82 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, third step: TC-SE-12 also with an end by the system, new TC-SO-13 one copy; the install test of TC-PK-01/02 ends the app with `SIGTERM` and starts a kiosk with a provisioning file |
| 0.83 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step: TC-MA-06 and TC-MA-20 name the tests of the whole map screen |
| 0.84 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step: TC-IS-05 says which numerals are 56 dp and which test covers what; TC-SO-05 and TC-MA-20 name the drive view |
| 0.85 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step, the profiles: TC-PR-04, 05, 09, 11, 14, 15, 19, 20, 21 and 23 say what the tests of `ui`, `core` and `format-tts` check and what waits for the transfer of profiles; TC-MA-20 with the keyboard |
| 0.86 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step, transfer of profiles: TC-PR-07, 16 and 23 say what the tests of `core`, `net`, `ui` and `desktop` check and what waits for the scanner and a second installation |
| 0.87 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step, settings: TC-SO-05, TC-SO-12, TC-PO-18, TC-MA-04 and TC-UP-26 say what `SettingsTest` checks and what waits |
| 0.88 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step, banners and summary: TC-SE-11, TC-PR-20, TC-IS-05, TC-IS-07, TC-UP-17 and TC-UP-27 say what `SessionAlertsTest`, `NodeHintsTest`, `BannersTest` and `EndedSessionTest` check |
| 0.89 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step, About and diagnostics: TC-DS-01…03, TC-DS-06, TC-SO-09, TC-SO-12 and TC-UP-09 say what the tests check and what waits |
| 0.90 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fifth step: TC-P-01 measured with the whole app on both Pis; TC-PK-01 with a map of the test computer; TC-DS-08 checks the `.deb` in the install test |
| 0.91 | 2026-12-26 | R. Welling (with Claude) | New TC-MA-21: the track on the map (REQ-F-202). TC-P-01, TC-P-02 and TC-P-04 measured with the whole app on both Pis |
| 0.92 | 2026-12-26 | R. Welling (with Claude) | First results of the Android shell (WP-2.12) on LAB-Phone-A: TC-SE-02, 03, 04, 05, TC-SO-07, TC-PO-07, TC-P-01; TC-UP-13 and TC-DS-05 as built; TC-P-01 with the package of CI on LAB-Pi3 |
| 0.93 | 2026-12-26 | R. Welling (with Claude) | WP-2.12, second step: TC-SO-01, TC-SO-08, TC-SE-10, TC-PO-18, TC-PR-16 and TC-PR-23 say what `OnboardingTest` and `ScanTest` check |
| 0.94 | 2026-12-26 | R. Welling (with Claude) | WP-2.12, third step: new TC-PO-21 (Google Play services as the source); TC-DS-06 and TC-LB-06 for the variants `foss` and `play` |
| 0.95 | 2026-12-26 | R. Welling (with Claude) | WP-2.12, fourth step: TC-AL-01 says what the tests check and what the phone did |
| 0.96 | 2026-12-26 | R. Welling (with Claude) | WP-2.12, fifth step: TC-SE-07 says what the tests check and what the phone did |
| 0.97 | 2026-12-27 | R. Welling (with Claude) | WP-2.12, sixth step: TC-PR-07 and TC-DS-02 with the share sheet; TC-SE-04, TC-SE-07, TC-AL-01 and TC-SO-08 on LAB-Phone-B |
| 0.98 | 2026-12-27 | R. Welling (with Claude) | WP-2.12, seventh step: new TC-PO-22, the approximate position |

Related: [02 Requirements](02-requirements.md) (acceptance basis),
[03 FDS](03-fds.md) (expected behaviour), [05 TDS](05-tds.md) (test hooks,
budgets), [07 Implementation plan](07-implementation-plan.md) (when which
tests exist).

Identifiers: **TC-<area>-nn** = test case. Types: **U** unit, **I**
integration (several modules, fakes or containers), **S** system (built
application), **F** field (real network, real movement), **A** acceptance
(against a success target), **X** exploratory/checklist.

---

## 1. Introduction

### 1.1 Purpose
Define how Things Mapper is verified against its requirements and validated
in the field, which environments and data are needed, and when a milestone
may be called done.

### 1.2 Scope
The software of phase 2 and 3 (core, data, net, map, ui, Android app incl.
Android Auto, desktop/kiosk, replay tool). The design documents themselves
are reviewed, not tested; review checklists are in §9.

### 1.3 Principles
- **Test the core without hardware.** Every port has a fake; protocol
  behaviour is fixed by recorded fixtures; sessions are replayable. CI must
  run the whole functional suite without a phone, a Pi or a LoRaWAN node.
- **One requirement, at least one test.** The traceability matrix (§8) is
  maintained with the code; a pull request that adds behaviour adds or
  updates the matrix.
- **Field tests are formal.** A written protocol (§7), a fixed route, and a
  side-by-side comparison with TTN Mapper v3 define the acceptance of the
  data path (TGT-02, TGT-03).
- **Security is tested, not assumed.** Redaction, TLS enforcement and
  secret handling have their own automated tests.
- **Libraries are tested as libraries.** The shared libraries in `lib/`
  are built and tested without any shell; their common tests run on every
  target (JVM, Android, iOS simulator), and every platform implementation
  of a port runs the same contract suite (ADR-0009, REQ-NF-045).

## 2. Test strategy

### 2.1 Levels

| Level | What | Where | Gate |
|---|---|---|---|
| Unit (U) | Rules, adapters, payload builder, exporters, state machines, renderer geometry, view-model reducers | Library tests on JVM, Android host and iOS simulator in CI on every PR (shell code: JVM) | 100 % pass, coverage of `core` ≥ 80 % lines (REQ-NF-041) |
| Integration (I) | Pipeline + SQLDelight + fake link + recorded positions; MQTT link against a broker in the tests and against Mosquitto; upload worker against a stub ingress server; migrations | CI on every PR (containers) | 100 % pass |
| System (S) | Built apps on emulator/desktop: onboarding, profiles, session, map, export, diagnostics; Compose UI tests; screenshot tests | CI nightly + before each milestone | No open High defects |
| Field (F) | Real node, real network server(s), real movement, side-by-side with TTN Mapper v3, Pi in a car, Android Auto head unit | Before beta and before each release (1.0, 1.1, 1.2; ADR-0012) | Protocol §7 passed |
| Acceptance (A) | Success targets TGT-01…08 | Milestone reviews | Targets met or consciously deferred |

### 2.2 Entry and exit criteria (per milestone)
Entry: CI green; test environment available; fixtures for new protocol
fields recorded. Exit: all planned TCs for the milestone executed; no open
*Critical*/*High* defects; *Medium* defects have an owner and a target
milestone; the traceability matrix has no requirement of the milestone
without a passed test; release notes list known issues.

### 2.3 Defect severity

| Severity | Definition |
|---|---|
| Critical | Data loss, secret exposure, crash on start, cannot map at all |
| High | Requirement of priority M not met; wrong data uploaded; session ends unexpectedly |
| Medium | Requirement of priority S not met; degraded UX with workaround |
| Low | Cosmetic, priority C, documentation |

## 3. Test items

Tested: everything in TDS §3 (all modules and shells). Not tested by this
plan: ttnmapper.org's server-side processing (only its acceptance response is
checked), the Google Play review outcome, third-party tile servers beyond
contract behaviour.

## 4. Test environments

| Environment | Content | Used for |
|---|---|---|
| CI-JVM | GitHub-hosted Ubuntu, JDK 21, Mosquitto 2.x from the distribution's packages, stub ingress | U, I |
| CI-Android | Emulators API 26 (the oldest supported, with SQLite 3.18), 30, 34, 36 (x86_64), `freeFoss` and `paidFoss` variants | I (service, secret store), S (UI tests) |
| CI-Desktop | Compose UI tests headless (x86_64), `packageDeb` in a `debian:12` container on x86_64 and arm64 runners, install tests in clean distribution containers (TC-PK) | S |
| CI-iOS | GitHub-hosted macOS runner with Xcode and the iOS simulator (free for public repositories): `iosSimulatorArm64Test` of every library; XcodeGen + `xcodebuild` build and test of the iOS app, both editions (TC-IO) | U, I, S |
| LAB-Phone-A | Samsung Galaxy S9, Android 10 (its last version): the phone for daily tests, `freePlay`, `paidPlay` and `freeFoss` variants | S, F, performance |
| LAB-Phone-B | Huawei Mate 20 Lite, Android 10 with EMUI: the second phone of the field test (TTN Mapper v3), and a check of a maker with strict battery management. A mid-range phone of 2018, so a speed reached here should also be reached on the 2022-class phone of REQ-NF-001; one missed here is measured again on LAB-Phone-A and C. Android 8 is covered by the emulator with API 26 | S, F, performance |
| LAB-Phone-C | Samsung Galaxy S23, Android 16 or newer: acceptance only, at the end of M2.3 and before each release, not for daily tests. Until then, what exists only since Android 13 or 14 (notification permission, foreground-service types, limits on starts from the background) is tested on emulators with API 34 and 36 | S, F, A |
| LAB-Tablet | 10" tablet (expanded layout) | S |
| LAB-Pi3 | Raspberry Pi 3 Model B Rev 1.2 (1 GB), the primary target of the kiosk and the smallest supported model; Raspberry Pi OS 64-bit on Debian 13, 7" 800×480 touch display on the DSI connector (permanent installation), GPS of a Dragino LoRa/GPS HAT on `/dev/serial0` (the Pi of the kiosk repository); for TC-PO-19 also a GNSS receiver on USB, which is not there yet (doc 08 I-16) | S, F, performance |
| LAB-Pi4 | Raspberry Pi 4 (4 GB), Raspberry Pi OS 64-bit on Debian 12, 7" 800×480 touch display on the DSI connector (permanent installation), GPS of a Dragino LoRa/GPS HAT on the serial port (`/dev/serial0`, NMEA at 9600 baud) internet over the Wi-Fi hotspot of an Android phone | S, F, performance |
| LAB-Pi5 | Raspberry Pi 500 with a screen: the processor of the Raspberry Pi 5 in a keyboard. It has no connector for a touch display, so SCR-30 is shown in a window of 800×480 here | S, performance |
| LAB-Mac | MacBook Air with Apple silicon (doc 08 I-11, available since 2026-12-20), Xcode, JDK 21, XcodeGen; iPhone XR (I-12), iOS 18 at most — newer iOS versions in the simulator; team of the Apple Developer Program (I-13) | X (TC-IO-03), S (phase 4) |
| LAB-Desktop | Ubuntu 24.04 x86_64 (X11 and Wayland/XWayland) | S |
| LAB-Car | Desktop Head Unit (DHU) on the developer machine; one real Android Auto head unit (wired), in the car or on a 12 V bench supply (doc 08 I-5, I-6); Paid edition | S, F |
| LAB-Billing | Play Console license testers and test products for both listings (StoreKit sandbox in phase 4) | S |
| NS-TTS | The Things Stack Sandbox application `thingsmapper-test` with two devices (`mapper-01`, `mapper-02`) and an MQTT API key; one real node transmitting every 10 s at SF7 (GPS-less payload), and from WP-2.15 a tracker with GPS and a payload formatter | I (recording), F |
| NS-CS4 | ChirpStack v4 in docker (with MQTT broker), one simulated device (ChirpStack simulator) and — where available — the same real node through a private gateway | I (recording), F |
| TOOLS | replay tool (never part of an app package, REQ-C-015), stub ingress server, also as the server of a custom endpoint for the field test, `adb`, Perfetto, `dumpsys batterystats`, Battery Historian, `mitmproxy` (negative TLS tests), `tcpdump` | performance, security |

All environments are available (maintainer, 2026-12-22): phones, tablet,
Raspberry Pis with their displays, Linux desktop, car, both network servers,
the node and the tracker. A GNSS receiver on USB is still missing (doc 08
I-16, needed at M3.1); until then a desktop uses a fixed position or the
replay tool.

## 5. Test data

| Data set | Content | Source |
|---|---|---|
| FIX-TTS | ≥ 12 recorded TTS v3 `ApplicationUp` messages: LoRa SF7…SF12, FSK, LR-FHSS, with/without `dev_eui`, with Packet Broker receptions (forwarder ids present/absent, `ttnv2`), gateway location present/absent/null-island, `simulated:true`, missing `f_port`, `coding_rate` in both places, timestamps with 9 fractional digits | `lib/testing/fixtures/tts/`: made up from the definitions of lorawan-stack v3.37.0, + 12 recordings from NS-TTS, anonymised (`recorded-…`, two per spreading factor, each with a gateway behind Packet Broker and the position of the node); upstream `TestJsonParsing.kt` (GPL, attributed; kept in the test-only directory `testing/upstream-fixtures/`, REQ-C-009) |
| FIX-CS4 | ≥ 10 ChirpStack v4 events: LoRa, FSK, LR-FHSS, multiple `rxInfo`, `crcStatus` ≠ OK, location sources, 64-bit fields as strings, missing `time` | `lib/testing/fixtures/chirpstack/`: made up from the definitions of ChirpStack v4.20.2, + recordings from NS-CS4, anonymised (`recorded-…`: 10, one SF12 and nine SF7) |
| FIX-CS3 | 1 ChirpStack v3 event (legacy detection) | upstream fixture |
| FIX-BAD | Malformed JSON, empty payload, 100 kB payload, wrong topic, binary protobuf payload | synthetic |
| FIX-POS | Decoded payloads for TTS and ChirpStack, one per case: each name of FDS §3.2.3, values as numbers and as strings, nested `location`, `gps`, `value`, Cayenne LPP `gps_1` and `gpsLocation.1`; without a decoded payload; without position fields; latitude and longitude 0, null, out of range, a fallback point of doc 09 §6; `fixFailed` true, `gnss_fix` false | synthetic, from the sources cited in FDS §3.2.3, + recordings of a tracker on NS-TTS and NS-CS4 |
| GOLD-INGRESS | Expected `/android/v4` JSON for each FIX-TTS/FIX-CS4 message with a fixed position (golden files) | `lib/testing/golden/`: 29 for The Things Stack and 20 for ChirpStack, written by `lib/testing/golden.py` from doc 09 and FDS §3, without the code of the app |
| GOLD-UPLINK | Expected uplink-message JSON (FDS-10.6) for each FIX-TTS message with a fixed position | `lib/testing/golden/golden-uplink`: 29, by the same generator |
| TRACK-URBAN | 1 h GPX, 30 km/h average, tunnels (fix gaps) | recorded drive |
| TRACK-HIGHWAY | 20 min GPX at 100–130 km/h | recorded drive |
| TRACK-WALK | 30 min GPX walking | recorded |
| REC-SESSION | JSON-lines recording of a real 1 h session synchronised with TRACK-URBAN | recorded with the replay tool |
| LEGACY-CSV | CSV exported by TTN Mapper v3 (Room v2 schema), 41 columns | from the original app |
| DB-VERSIONS | Database files of every released schema version | archived per release |

## 6. Test case catalogue

Columns: id, title, type, requirements, procedure (summary), expected result.

### 6.1 Profiles and linking (TC-PR)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-PR-01 | Create TTS profile, derived username/topics | U | REQ-F-002 | Build profile with app `a`, tenant `ttn`, devices `d1,d2` | username `a@ttn`; topics `v3/a@ttn/devices/d1/up`, `…/d2/up` |
| TC-PR-02 | Single-tenant TTS (empty tenant) | U | REQ-F-002 | tenant empty | username `a`, topics without `@` |
| TC-PR-03 | ChirpStack profile topics with prefix and wildcard | U | REQ-F-003, F-005 | app UUID, EUIs, prefix `eu/`, "all nodes" | `eu/application/<uuid>/device/+/event/up`, filter accepts only listed EUIs |
| TC-PR-04 | Validation of ids, EUIs, host | U | REQ-F-002, F-003 | invalid inputs | field errors, Save disabled. `ProfilesTest` checks that the form says so once the user has left the field |
| TC-PR-05 | TLS default and insecure acknowledgement | S | REQ-F-002, NF-020 | new profile; toggle TLS off | port switches 8883→1883; Save blocked until acknowledgement; open-lock icon in list; switching on again returns to 8883 |
| TC-PR-06 | Test connection outcomes | I | REQ-F-004 | run against a broker with: wrong host, a port where nothing listens, no answer, TLS cert mismatch, wrong password, a refused topic (the broker of the tests; Mosquitto with an access list refuses none, FDS-1.4), ok without traffic, ok with traffic | each step reports the documented outcome; nothing stored |
| TC-PR-07 | Export/import profile JSON without secret | S | REQ-F-006 | export, inspect file, import on second device | file has no key; import asks for key; profile identical. Automated in WP-2.11 (`ProfileJsonTest`, `ProfileTransferTest`); by hand with a second computer: open. *2026-12-27:* sharing: `SharingTest`, `SharedFilesTest` and `ManifestTest`; on LAB-Phone-A and B the share sheet of Android opens, on A it names the file, and a program without the right is refused; open: receiving it in another app |
| TC-PR-08 | *Withdrawn 2026-12-20* (ADR-0011 D3: a QR code may carry the key by choice; see TC-PR-16). Was: QR import refuses key-like content | S | REQ-F-006 | QR with `"api_key":"NNSXS.…"` | refused with explanation |
| TC-PR-09 | Activate another profile while mapping | S | REQ-F-007 | running session; activate B | prompt to stop; after stop B active |
| TC-PR-10 | Secrets stored in secure store, masked | I | REQ-NF-021 | save profile; inspect preferences/db files; open editor | no secret in db/prefs; field masked; reveal toggle works |
| TC-PR-11 | Secret field hidden by default, eye icon | S | REQ-F-170 | open the editor of a saved TTS profile; tap the eye icon twice; leave and reopen the editor; look at the profile list and settings | key hidden on opening; the first tap shows it, the second hides it; hidden again after reopening; lists and settings show only *set* |
| TC-PR-12 | Keyboard does not change a secret | S (Android) | REQ-F-171 | enter a test key by typing and by pasting, with Gboard and with SwiftKey | stored key equals the input character for character; no suggestions shown; no spaces added after dots, no case changed. `PhoneKeyboardTest` checks on the connected phone that the field asks for a password keyboard |
| TC-PR-13 | Form check of a TTS API key | U | REQ-F-171 | `ProfileFieldSpec` with a valid key, a space after a dot, a missing dot, lower case, 97 and 99 characters | the valid key passes; each other case is reported with what differs; saving stays possible |
| TC-PR-14 | Link with the pasted key | U + I | REQ-F-175 | stub Identity Server answering `auth_info` with: an application key with `RIGHT_APPLICATION_TRAFFIC_READ`, one with `RIGHT_APPLICATION_ALL` (implied), one without traffic read, a user key, `401 api_key_not_found`, `401 api_key_expired`, a timeout; host `eu1` preset and a Cloud tenant host; paste the same key twice; choose the other host; after the timeout press *Try again* | application id filled and username derived (`ttn` tenant on TTN hosts, the tenant from the Cloud host name); each other case shows its message of FDS-1.2 and fills nothing or only the application id; exactly one request per key and host, a second one only after *Try again*, only to the host the user chose, over HTTPS, with the key only in the `Authorization` header; nothing saved before *Save*; the fields stay editable; an unknown key goes to no other host before the user chooses one, and not to a host that is being typed. `TtsKeyLookupTest`, `ProfileLinkingTest` and `ProfilesTest` cover this with a server of the test |
| TC-PR-15 | Paste helper and devices heard | U + I | REQ-F-176, F-004 | paste `my-app@ttn` and `my-app@acme` into the application field; connection test against Mosquitto with uplinks from three devices, two of them in the wildcard subscription (TTS ids and ChirpStack EUIs) | application id and tenant filled; *Nodes heard* lists the devices that sent uplinks during the test; only the selected ones are saved; nodes of the profile that were not heard stay in it. `ProfilesTest` does this with a stand-in for the server |
| TC-PR-16 | Profile transfer with the key by explicit choice | S | REQ-F-006, C-012 | export a TTS profile as file and as QR code, without and with *Include key*; cancel the warning once; import each on a second installation (file; QR by scanning on Android); a ChirpStack profile with password | default exports have no `secret`; *Include key* shows the warning, *Cancel* exports without key, *Include* adds `secret`; the option is off again for the next export; the import sheet shows the fields, *Key included* and the source; a carried key lands in secure storage and works; without key the editor asks for it; no export contains the installation id. Automated in WP-2.11 (`ProfileTransferTest`, `DesktopFilesTest`): both choices as file and as code, which ZXing reads back from the picture of the screen, the import, the rights of the file. `QrCodeTest` checks the code of iOS only on a simulator that is started. Scanning with a phone comes with WP-2.12. *2026-12-26:* `ScanTest`: a scanned code becomes a profile, with a camera that is a stand-in |
| TC-PR-17 | Nodes of an application | U + I | REQ-F-183, F-005 | profile with two of three devices selected and the application wildcard; Mosquitto publishes uplinks of all three during two sessions; open *Nodes heard* after a connection test, the session statistics and the help sheet | the statistics list three devices with their uplink counts, two *mapped* and one *not mapped*; the banner appears once per session, at the first uplink of the unselected device, and opens the help sheet; of the unselected device only its count and last time are stored; the help sheet names an application of its own, selecting nodes that travel along or send their own position, how a node with GPS is set up, the region's radio rules, and the fair use policy for The Things Network only; it says to switch ADR off on a node that moves |
| TC-PR-18 | Proxy profile | U + I | REQ-F-184, F-006 | stub proxy (a test HTTP server serving fixtures); create a *The Things Stack via proxy* and a *ChirpStack via proxy* profile by pasting a stream code and by importing a QR code with and without *Include key*; test connection with an allowed code with uplinks, an allowed code without (`seen: false`), a code the stub answers by closing the connection, and `404` on `/v1/` | the stream code is in the secure store and a secret field, never in a URL or a log; an import without the key asks for it; each outcome shows the message of FDS-1.8; *Devices heard* lists the devices in the items |
| TC-PR-19 | Nothing heard, incomplete profile | I + S | REQ-F-004, F-001, F-005 | connection test against Mosquitto without uplinks for 90 s, then one uplink; repeat and choose *Continue, choose the node later*; press Start; choose the node | after 60 s *connected, nothing heard yet* without an error; the uplink at 90 s is still offered; the incomplete profile is saved with its key, marked *no node yet* and not started; after the choice it starts |
| TC-PR-20 | Position mode per node | U + S | REQ-F-190, F-006 | connection test with a node without GPS, one with a position and one with position fields but no fix; a node entered by hand whose first uplink arrives in a session; a node whose first uplink has no decoded payload and whose second has a position; a node whose mode the app set to `APP` and that then sends a valid position, once with *Undo*; the same with a mode the user set; a node in mode `NODE` that loses its fix; three uplinks without position of a node in mode `NODE`; export and import the profile, also through a provisioning file | modes `APP`, `NODE`, `NODE`; the node entered by hand gets its mode from its first uplink with a decoded payload, an uplink without one decides nothing; the app-set `APP` becomes `NODE` with one announcement, *Undo* restores it for good; a mode set by the user or a file never changes by itself; `NODE` never becomes `APP` by itself; the banner names the reason and opens the help sheet; modes survive export, import and restart. The hints, once per node and session, and *Undo*: `NodeHintsTest`, and on the screen with the help at its fifth step `BannersTest` |
| TC-PR-21 | Network name for ChirpStack | U + S | REQ-F-003, F-024, F-086 | ChirpStack profile: leave *Network name* empty and try to switch *Contribute* on; enter ` my-net ` with spaces; map; upload to the stub ingress; clear the name again; export and import the profile | without a name the switch stays off and points to the field, mapping and the custom endpoint work, no `network_id` is stored; with it `NS_CHIRP://my-net` in the measurement, its receptions and the payload; clearing it asks as in TC-UP-26 when uploads wait; the app proposes no name; the name is in the exported file |
| TC-PR-22 | All nodes of the application | I + S | REQ-F-005, F-190 | profile with *all nodes* on; uplinks of two nodes with a position and one without; then add the third by hand | the two are mapped in mode `NODE` without being selected; the third is listed as heard, not mapped, until it is added, and then takes the app's position; no hint about unselected nodes for the first two |
| TC-PR-23 | Profile functions | S | REQ-F-001, F-006, NF-021 | duplicate a profile; delete it, and try to delete the active one during a session; add a certificate authority from a file; on Android refuse the camera in the scanner; scan a code that is no profile; make the stored secret unreadable (test double, and by restoring the app's files on another phone) | the copy has the fields but asks for the key; deleting the active profile is refused during a session; subject of the authority shown, *Remove* works; after the refusal *Open a file* and the phone's settings are offered; "This is not a Things Mapper profile"; the unreadable secret shows as *not set*, Start opens the field, no crash. Built in WP-2.11: the copy, deleting, the certificate authority (`PemCertificatesTest`, `ProfileTransferTest`; a private key in the file is not kept) and a file that is no profile; the camera, the scanner and the unreadable secret on Android come with WP-2.12. *2026-12-26:* `ScanTest`: a camera that is refused, allowed later in the settings, and a code that is no profile |

### 6.2 Session control (TC-SE)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-SE-01 | Session state machine | U | REQ-F-010, F-012 | drive `SessionController` with fake link/position: also *Stop* while starting, and each cause of *Error* of FDS §5.1 | transitions per FDS §5.1; session rows created and closed, with `ended_by` |
| TC-SE-02 | Start without profile / permission | S | REQ-F-010, F-100 | fresh install, press Start | empty-state / permission flow, no crash. *2026-12-26:* permission flow on LAB-Phone-A; without a profile as on the desktop (`HomeTest`) |
| TC-SE-03 | Foreground service start and notification | I (Android) | REQ-F-011, F-092, NF-060 | start; check service type, notification, `startForeground` timing | service `location` type (another type in TC-SE-10), notification within 1 s, Stop action works. *2026-12-26:* on LAB-Phone-A by hand: service, notification and *Stop* work; the time until the notification is not measured |
| TC-SE-04 | Screen off, background 30 min | S | REQ-F-011 | replay session, screen off | all replayed messages stored. *2026-12-26:* on LAB-Phone-A 21 min with the screen off, the first 10 with Android forced into its deep sleep: all 249 uplinks counted, one every 5 s over MQTT without TLS; 6 % of one core; open: 30 min, and what the database holds. *2026-12-27:* on LAB-Phone-B 30 min with the screen off, Android told that no charger is there: all 207 uplinks of the node counted, one every 10 s over one connection, service and position still at work, 5 % of one core. Android did not reach its deep sleep in that time, perhaps because of the vibration for each packet |
| TC-SE-05 | Activity destroyed and recreated | S | REQ-F-011 | rotate, kill activity (`am kill` of the UI only) | session continues; UI reattaches with correct state. *2026-12-26:* turned and put in the background on LAB-Phone-A: the session goes on; open: the activity ended |
| TC-SE-06 | Kiosk auto-start and resume after kill | S (Pi) | REQ-F-013, NF-012 | `auto_start_mapping`; `kill -9`; reboot; let the session end in *Error* (wrong password), correct it after 15 min; in another run press *Close* | new session starts within 20 s, the previous one is closed as *interrupted*; after the error a new attempt every 10 min until one runs; none after *Close* |
| TC-SE-07 | Keep screen on setting | S | REQ-F-015 | toggle | flag applied/removed. *2026-12-26:* `SettingsTest` checks when it applies: on a phone, while a session starts, runs or stops, and not with the setting off. Passed on LAB-Phone-A, by the locks that Android lists: held during a session in front, also on the drive view; not behind another app, with the switch off, after *Stop* or without a session. The screen was still on after 11.5 min without a touch, with the limit of the phone at 10 min. *2026-12-27:* on LAB-Phone-B held in a session, not behind another app or without a session |
| TC-SE-08 | Start continues after the permission flow | S (Android) | REQ-F-010, F-100 | fresh install with a profile; press Start once; grant the permissions | the session starts without a second press, also when only the notification permission is refused; after a denial the screen explains what is missing |
| TC-SE-09 | Notification posted only on change | I (Android) | REQ-F-014 | map 10 min with one uplink per minute; count the posts of the notification | posts ≤ content changes (states, packet count); the last-packet age keeps counting without posts |
| TC-SE-10 | Session without the app's position | S (Android) | REQ-F-191, F-011, NF-060 | fresh install; choose only a node with GPS; refuse nothing, as the location is not asked; map for 30 min with the screen off; then add a node without GPS during the session | onboarding asks for notifications only; the session starts with one press; no location request (`dumpsys location`), service type `connectedDevice` (`dumpsys activity services`), no row in `fix`; all uplinks stored; with the added node the location permission is asked and the service type becomes `location`. *2026-12-26:* `OnboardingTest`: with such a node only the notifications are asked; the session itself waits for the phone |
| TC-SE-11 | Stop is a stop | U + I | REQ-F-010, F-082 | session with a provisional measurement, five messages in the queue, two requests under way at a slow stub (one answers after 3 s, one never) and 20 waiting items, some of an earlier interrupted session; press *Stop* | within 10 s: link closed, the five messages stored, the provisional point settled with the fixes at hand, the first request recorded, the second broken off; all other waiting items *discarded*, expired and withheld ones unchanged; no request, no location request and no open socket afterwards; all measurements stored; the summary names the number not sent. The requests are those of a stub of `UploadControl` in WP-2.6; repeated with the real workers and sockets in WP-2.8. The summary on the screen: `EndedSessionTest` |
| TC-SE-12 | Interrupted session | I + S | REQ-F-012, F-082, NF-010 | `kill -9` during a session with waiting uploads and a provisional point; start the app again on phone and desktop; close the app before the queue is empty and open it again; in another run let the system end the app (`SIGTERM`) | session closed with the time of its last record, marked *interrupted*; one notice, also after `SIGTERM`, and none at the start after that; no new session on phone and desktop; the point settled; the waiting items are sent without a session, while the app is open; Android: no foreground service and no scheduled job for it (`dumpsys jobscheduler`) |
| TC-SE-13 | Changes during a session | S | REQ-F-007, F-046, F-191 | during a session add and remove a node, change a position mode, switch *Contribute* off; then change the host; switch *Experiment* on; withdraw the location permission in a session with GPS nodes only, and in one that uses the app's position | the first group takes effect at once; the host asks to stop first; the experiment applies to the next session only and is off after it; the first session goes on, the second is closed with the reason at the next start |

### 6.3 Ingest and protocols (TC-IN)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-IN-01 | TTS v3 field extraction | U | REQ-F-021, F-198 | parse every FIX-TTS | fields per FDS §3.2.1 (golden); RSSI and signal RSSI as in the message |
| TC-IN-02 | ChirpStack v4 field extraction | U | REQ-F-021, F-198 | parse every FIX-CS4 | fields per FDS §3.2.2; RSSI as in the message |
| TC-IN-03 | Packet Broker rules | U | REQ-F-023 | PB fixtures, all with the gateway id `packetbroker`, with and without `forwarder_gateway_id` | the forwarder's gateway takes the place of `packetbroker`; without one the reception is skipped; forwarder ids/network id; pb_only flag |
| TC-IN-04 | Network id formats | U | REQ-F-024 | TTS `net_id` variants; ChirpStack with and without a network name | `NS_TTS_V3://ttn@000013` etc.; `NS_CHIRP://my-net`; absent without a name |
| TC-IN-05 | Lenient parsing | U | REQ-F-022 | FIX-TTS with extra members, string numbers, missing optionals | parsed; nulls where absent |
| TC-IN-06 | Malformed messages | U/I | REQ-F-022, F-112 | FIX-BAD via pipeline | counted; redacted sample; a message over 64 kB is counted without being read; session continues |
| TC-IN-07 | ChirpStack v3 detection | U | REQ-F-003 | FIX-CS3 | "v3 format not supported" diagnostic |
| TC-IN-08 | Simulated uplink ignored | U | FDS §3.2.1 | `simulated:true` | counted, not stored |
| TC-IN-09 | Link connect/subscribe/receive over TLS | I | REQ-F-020, NF-020 | broker with TLS cert, on the JVM (also Mosquitto) and on Android; publish FIX-TTS and a message of 200 kB | messages delivered to pipeline; QoS 0; MQTT 3.1.1 |
| TC-IN-10 | Reconnect with backoff | I | REQ-F-025, NF-011 | stop/start broker repeatedly | backoff 1,2,4…60 s ±20 %; resubscribe; state visible; no give-up in 30 min (in virtual time); a connection that lasts less than 5 s counts as a failure |
| TC-IN-11 | Terminal auth failure | I | REQ-F-025 | wrong password | session → Error with explanation; no retry loop |
| TC-IN-12 | Plaintext refused without acknowledgement | I | REQ-NF-020 | profile TLS off, no ack | connect refused by core |
| TC-IN-13 | Custom CA | I | REQ-NF-020 | broker with private CA; profile with CA PEM; without it; on Linux the CA only in the system's list; a certificate not yet valid because the clock is behind, until the clock has reached it; a certificate for another name | connects; without PEM the link keeps trying and a warning shows subject and issuer; connects with the system's list; connects by itself once the clock is right |
| TC-IN-14 | Duplicate merge | U | REQ-F-026 | same fCnt within 30 s | merged when enabled; separate + flagged when disabled |
| TC-IN-15 | Burst 10 msg/s for 60 s | I | REQ-F-045 | replay at speed | 600 stored, order preserved, dropped counter 0 |
| TC-IN-16 | Queue overflow counted | U | REQ-F-045 | block store, push 1 500 | oldest dropped, counter 500, no exception |
| TC-IN-17 | Proxy long polling | I | REQ-F-184, NF-002 | stub proxy that holds requests; post fixtures of both sources, also of a device outside the profile, while a request waits; let a wait of the full 30 s end empty | the empty wait is not a timeout or a reconnect; each uplink is parsed by the adapter of its source within 1 s of the stub's answer; the next request goes out at once with the new cursor, also after an empty answer; only the profile's devices are stored |
| TC-IN-18 | Catch-up after a gap | I | REQ-F-185, F-179, F-181 | session with a recorded track; cut the connection for 60 s while the stub receives five uplinks; restore it | the next request carries the last cursor; the five uplinks are stored once, placed at their reception time on the track and marked late; uplinks from before the session are not fetched |
| TC-IN-19 | Proxy gives no answer | I | REQ-F-184, F-025, NF-011 | the stub closes the connection without an answer: (a) once; (b) three times in a row from the start of a session; (c) for 60 s after it has answered in the session, while two uplinks arrive, then it answers again | (a) retried with backoff, the session keeps running; (b) the session is in *Error* with the message of FDS-3.6 and a link to the profile editor; (c) the session keeps running and retrying, the warning of FDS-3.6 appears from the third closed connection and goes with the next answer, and both uplinks are caught up |

### 6.4 Positioning (TC-PO)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-PO-01 | Freshness window | U | REQ-F-031 | fixes at t−5, t−15 with window 10 (t = reception time) | first attached, second → no position |
| TC-PO-02 | Coarse fix never replaces fresh precise fix | U | REQ-F-033 | gps 4 m then network 800 m 2 s later; gps 4 m, 5 m, 11 m, 13 m one second apart | the network fix is taken only after the gps fix has expired; 5 m and 11 m are taken at once, 13 m (more than a factor 3) only when the 4 m fix has expired |
| TC-PO-03 | Source priority | U | REQ-F-033 | equal accuracy `nmea` vs `manual` | `nmea` wins |
| TC-PO-04 | Fields recorded (accuracy, hdop, sats, speed, bearing, source) | U/I | REQ-F-032, F-035 | NMEA fixtures; Android `Location` with extras | all present in measurement |
| TC-PO-05 | *Withdrawn 2026-12-22* (maintainer): gpsd is not used (ADR-0014 D6), see TC-PO-06 and TC-PO-19. Was: gpsd source | — | — | — | — |
| TC-PO-06 | NMEA serial source | I | REQ-F-030 | pseudo-tty with NMEA, fed by the replay tool's `track` mode; close it and open it again; hold its lock with a second program, then release it | GGA/RMC/GSA parsed; accuracy from HDOP; fixes flow again within 5 s; while locked the status is *port in use by another program*; the app has written nothing to the port. Every build checks this with `SerialPortTest` in `position-serial`, which makes the port with Python |
| TC-PO-07 | Android GPS provider + GnssStatus | S | REQ-F-030 | LAB-Phone-A outdoors, and a phone with Android 14 or later, at a place of known height | satellites count shown; 1 Hz fixes; the height is the one above sea level within 15 m, or left out. *2026-12-26:* indoors on LAB-Phone-A: 8 m, 22 satellites; open: the height at a known place, and Android 14 |
| TC-PO-08 | GNSS indicator states and warnings | S | REQ-F-034 | simulate 23 m accuracy, stale 14 s; open the *Position* sheet in every state of 04 §2.4, also with location refused, and leave it open while the state changes | `poor`, `stale` states, warning banner after 30 s; the sheet has the texts of 04 §2.4 and follows the change within 1 s; no row for a value the source does not give; *Allow location* leads to the permission |
| TC-PO-09 | Tunnel gap (TRACK-URBAN) | I | REQ-F-031, F-179 | replay through gap; every build does so with a track made up for it, the recorded one follows | no measurement interpolated across the gap; those within the freshness window of the last fix before it take that fix (`NEAREST`), and so do those before the first fix after it when they are delivered after that fix; the rest are stored without position and none of them is uploaded |
| TC-PO-10 | Position at the reception time | U | REQ-F-179 | fixes 1 s apart on a straight line at 100 km/h; an uplink whose reception time lies between two fixes arrives 3 s later; repeat with the two fixes 5 s apart | position interpolated at the reception time (within 0.5 m of the line's point at that time), method `INTERPOLATED`, with the larger accuracy, the larger HDOP and the fewer satellites of the two fixes, so that the upload check withholds it when either fix would fail — not 83 m further on; with fixes 5 s apart the nearest fix, method `NEAREST` |
| TC-PO-11 | Reception time per source | U | REQ-F-179 | with the adapters of WP-2.3: FIX-TTS with and without `uplink_message.received_at`; FIX-CS4; node messages | The Things Stack: `uplink_message.received_at`, else the measurement time; ChirpStack: with GPS time of a gateway the event time, else the earliest `nsTime`; nodes as FDS-4.3; `time` of the upload stays the top-level `received_at` for The Things Stack |
| TC-PO-12 | Provisional position settles | U | REQ-F-180, F-179 | an uplink arrives before any fix later than its reception time; then (a) the next fix 0.8 s later, (b) no fix for 3 s | at once a `PROJECTED` point and no outbox rows; (a) settles `INTERPOLATED`, (b) after 2 s `NEAREST`; upload check and outbox rows only after settling |
| TC-PO-13 | Unusable or early reception time | U | REQ-F-179, F-031 | reception time 5 s later than the arrival; reception time absent; reception time 20 s before the session's first fix | first two: position at arrival, method `ARRIVAL`, flag `TIME_AT_ARRIVAL`; third: no position |
| TC-PO-14 | Session track and late uplinks | I | REQ-F-182, F-179, F-181 | session with 10 min of fixes; kill the app with a provisional measurement; restart; deliver an uplink 5 min late; delete the session | the provisional measurement settles from the stored track first, with HDOP and satellites; the late uplink lies on the track at its reception time, flagged late; deleting the session removes its track; only a GeoJSON export with *Include track* contains it |
| TC-PO-15 | Position in the decoded payload | U | REQ-F-190 | FIX-POS through both adapters | latitude, longitude and the optional fields as in the table of FDS §3.2.3; the first place that has both is taken; without a valid position `NOT_DECODED`, `NO_FIELDS` or `NO_FIX` as FDS-4.6 says |
| TC-PO-16 | A node with GPS never takes the app's position | I | REQ-F-190, F-044 | session with fresh fixes of the app; a node in mode `NODE` sends a valid position 5 km away, then a message without a fix, then one that is not decoded | first: point at the node's position, method `NODE`, final at once, outbox rows written; others: stored without position with the reason, not drawn, not queued; the app's position appears in none of them |
| TC-PO-17 | Nodes of both modes in one session | I | REQ-F-190 | one node in each mode, uplinks alternating while the app moves and the node with GPS drives another route | each measurement at the position of its mode; method `NODE` and source `node` for the second node only; the track holds the app's fixes only; the measurements of the first node are the same as in a session without the second |
| TC-PO-18 | Choosing the position source | S | REQ-F-030, F-034 | desktop: the form in the onboarding and in the settings with a receiver on a serial port (right and wrong speed, no right to read the port, not connected) and a fixed position from the centre of the map; phone: *Fixed position*; map and upload with it to the stub | the status card shows at once what works or what is wrong; the choice survives a restart; the GNSS indicator reads `fixed position`; measurements have the position, no accuracy, HDOP or satellites, source `manual`, and are uploaded; no source offers a recording (REQ-C-015) *2026-12-25:* `SettingsTest` does the settings of the desktop with a receiver that is a stand-in; the onboarding, the phone and a real port wait. *2026-12-26:* `OnboardingTest` sets a fixed position in the onboarding of the desktop |
| TC-PO-19 | GPS on the shield and on USB | S (Pi) | REQ-P-004, F-030, F-034, F-132 | LAB-Pi3: map with the GPS of the shield; choose the USB receiver in the settings; during a session pull it out and put it into another USB port; have a second USB device with a serial port connected all the time | position, accuracy and satellites come from the chosen receiver; the GNSS indicator shows the loss; the position returns within 10 s without any action; the other device is never opened |
| TC-PO-20 | NMEA sentences become positions | U | REQ-F-030, F-032, C-015 | the lines of [document 13](13-gnss-receiver.md) §8; and variants of them: no checksum, a wrong one, 121 characters, `GGA` and `RMC` with different times, status `V`, quality 0, 6, 7 and 8, HDOP empty, `GSA` with `2`, height empty, a date before the build, south and west, the change of day | the values of §8; every faulty line is dropped and counted; no position for the invalid ones; without a height only `alt` is missing |
| TC-PO-21 | Google Play services as the source | S | REQ-F-030, F-032, C-003 | variant `play` on LAB-Phone-A outdoors: choose *Google Play services*, map with it, switch location off and on; then install `foss` over it; the same variant on a phone or emulator without these services | the phone's own GPS is the source until the user chooses; 1 Hz fixes with source `fused`, without satellites, height above sea level or left out; *location off* within 3 s; `foss` takes the phone's own GPS again and has no trace of the choice; without the services the status says so and the phone's own GPS works. *2026-12-26:* `PlayServicesTest` checks the choice and its texts with a stand-in, `ChosenSourceTest` the return to the own GPS. On LAB-Phone-A, indoors, with the shrunk `play`: the choice, fixes every second of 8 to 13 m, no satellites, the receiver off while the app is hidden, and `foss` over it with the own GPS again; open: outdoors with a session, location off and on, and a phone without these services |
| TC-PO-22 | Approximate position from the mobile network | U/S | REQ-F-030, F-033, NF-023 | on a phone without a view of the sky: look at the map with the switch off, then on; go to another screen and back, hide the app; let GPS find a position; see with `dumpsys location` what the app asks for; start a session before GPS has a position | off: only `gps` is asked; on: `network` after 5 s of searching, only while the map can be seen, and no longer once GPS has a position; a circle without a dot that fits on the map; the indicator says *searching*; no measurement and no fix of the session with source `network`; the text and the privacy page name Google and the maker. *2026-12-27:* `ApproximatePositionTest`, `TrackStoreTest`, `FollowingTest`, `OwnPositionTest` and `ApproximateTest`. On LAB-Phone-A, indoors with the shrunk `foss`: as described; a GPS that is quicker than 5 s leaves the network alone; open: hiding the app while `network` is asked (checked in `ApproximatePositionTest` only), a session. On LAB-Phone-B the page, the switch and the map are right, but its GPS had a position within 5 s each time, also after 8 min of rest, so its network was never asked: open |

### 6.5 Rules (TC-RU)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-RU-01 | Level formula and classes | U | REQ-F-040 | table of rssi/snr incl. boundaries −100, −105, … | exact class per legend; snr ≥ 0 ignored |
| TC-RU-02 | Best level and PB ring | U | REQ-F-041 | multi-reception fixtures | best level; pb_only |
| TC-RU-03 | Gateway location validation | U | REQ-F-042 | null island, 91°, 181°, valid | invalid → no marker/line, data kept |
| TC-RU-04 | Gateway registry update and *moved* | U | REQ-F-043 | same gateway with new location > 100 m | moved flag; counts and best level |
| TC-RU-05 | Stored without position | U | REQ-F-044 | no fix | row with null position, flag |
| TC-RU-06 | Experiment applied | U | REQ-F-046 | session with experiment | field on measurement and payload |
| TC-RU-07 | Normalisation | U | REQ-F-047 | `CR_4_5`, Hz strings, EUI case | `4/5`, longs, upper-case EUI |
| TC-RU-08 | Default experiment name on first start | U | REQ-F-046, C-012 | fresh store; start-up sequence with the default experiment name read in the first run | default is `experiment_<id>` with the stored, non-empty id; never the bare `experiment_` (EVAL-32) |
| TC-RU-09 | Uplink without a gateway | U + I | REQ-F-044, F-041 | The Things Stack and ChirpStack messages whose metadata names no gateway, with a fix | stored, drawn in black, counted in the last legend class; uploaded with an empty `gateways` array and without inventing a reception; altitude omitted when unknown |

### 6.6 Storage and export (TC-ST)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-ST-01 | Transactional store | I | REQ-NF-010 | inject failure after measurement insert | nothing committed; retry succeeds |
| TC-ST-02 | Migration from every released version | I | REQ-NF-013 | open DB-VERSIONS (from the first release on; until then a made-up next version) | schema current, data intact; a step that fails leaves the old version; a newer database is refused and not changed |
| TC-ST-03 | Sessions list and delete | S | REQ-F-051 | create 3 sessions, one with waiting uploads, and a running one; delete one; delete all | the confirmation names sessions, measurements and waiting uploads; the running session cannot be deleted and stays; cascade; the file gets smaller |
| TC-ST-04 | CSV export correctness | U/S | REQ-F-052 | export REC-SESSION, and a session with nodes in both position modes (FDS-4.6); parse with a CSV library; compare with DB | all rows/columns, RFC 4180 quoting, legacy column order, no trailing comma; `UploadState` and `UploadStateCustom` for sessions with both targets; `PositionMethod` `NODE` and `AccuracySource` `node` for the node with GPS |
| TC-ST-05 | CSV export 100 000 rows streamed | I | REQ-F-053 | large synthetic session | completes; heap flat; cancel works |
| TC-ST-06 | GeoJSON validity | U | REQ-F-052, F-182 | export with and without *Include track*; validate against GeoJSON schema | valid; feature kinds/properties; coordinates of two numbers, the height as `altitude`; with the switch one `track` line per session, fixes in time order; without it none |
| TC-ST-07 | Android SAF export and share | S | REQ-F-053 | export to Downloads; share | file created with MIME `text/csv` |
| TC-ST-08 | Kiosk export to USB | S (Pi) | REQ-F-053 | insert stick; export | file on stick |
| TC-ST-09 | Legacy CSV import | S | REQ-F-054 | import LEGACY-CSV | imported session on map, flagged, never uploaded |
| TC-ST-10 | Size warning | S | REQ-F-055 | lower threshold; fill | warning with shortcut |
| TC-ST-11 | Export file names valid everywhere | U | REQ-F-052, F-053 | session started 2026-12-20T11:04:41Z; export one and all | `thingsmapper-20261220T110441Z.csv`; no `:` in any proposed name |
| TC-ST-12 | Database on every platform and under load | I | REQ-NF-010, NF-013 | the database tests on the Android 8 emulator and on the JVM; 10 msg/s with the track, two upload workers and an export reading at the same time for 5 min; a foreign transaction holding the file for 6 s, longer than `busy_timeout`; read the pragmas on several connections | every query works with SQLite 3.18; no *busy* error, no lost write; foreign keys on for every connection, `auto_vacuum` incremental |

### 6.7 Map (TC-MA)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-MA-01 | Projection round trip | U | REQ-F-060 | lat/lon ↔ world ↔ screen at zooms 2–19 | error < 1e-9 world units |
| TC-MA-02 | Visible tile set | U | REQ-F-061 | camera cases incl. rotation, date line | correct z/x/y set |
| TC-MA-03 | Tile cache and validators | I | REQ-F-061, NF-006 | stub tile server; repeated loads | second load from cache; `If-None-Match` sent; ≤ 2 concurrent per host |
| TC-MA-04 | User-Agent and attribution | I/S | REQ-F-061, NF-061 | capture requests; view map | UA `ThingsMapper/…`; attribution visible for every preset and custom source *2026-12-25:* `SettingsTest` enters a custom source, sees its attribution and that no tile is asked for elsewhere |
| TC-MA-05 | *Withdrawn 2026-12-22* with REQ-F-062 (ADR-0012 D5). Was: coverage overlay URL follows network id | — | — | — | — |
| TC-MA-06 | Layers toggles and persistence | S | REQ-F-063, F-067 | toggle each layer of the sheet with the map in view; switch the points off; restart; tap *Show* | every change shows at once without closing the sheet; state restored; *Your points are hidden* is shown as long as they are, also after the restart; *Show* brings them back. `MapScreenTest` does this in every build |
| TC-MA-07 | Follow mode and re-centre | U, S | REQ-F-060 | pan → follow off, control visible; tap → follow on; zoom with wheel, buttons and two fingers while following; tap on a group of gateways. U also: steps as at 100 km/h | per FDS-8.4; zooming keeps the position in the centre and following on, also when the last of two fingers still moves; a step within the finished picture draws no new one |
| TC-MA-08 | Gateway tap → sheet | S | REQ-F-073 | tap marker | sheet with distance/bearing |
| TC-MA-09 | Earlier sessions on map | S | REQ-F-065 | during a session select two earlier sessions in the layers sheet | both drawn, smaller and with a grey outline (04 SCR-02); no point of the running session is covered |
| TC-MA-10 | Legend | S | REQ-F-066 | toggle | seven classes with dBm, the last one black for −140 dBm and below or unknown; the histogram has the same |
| TC-MA-11 | Renderer golden images | U | REQ-F-063 | render a fixed scene to a bitmap: every legend colour, points live, late, Packet Broker only (rings), of an earlier session, a point that settles with its lines | the map looks as in the approved pictures (`lib/map/src/jvmTest/resources/golden`), by day and by night, at the density of the kiosk and of a phone: at most 20 pixels differ by more than 8 of 255, letters left out; at night only blue and black lines have a light edge, also while the map moves; the lines start at the settled place |
| TC-MA-12 | Gateway markers never hide points | U | REQ-F-168 | golden scene: one point at the position of three gateways, zoom 12 and 17; many gateways at every zoom | point and own position fully visible; at 17 three separate symbols with hairlines, at 12 one symbol with count 3; no logo; no symbol covers another, and at the largest zoom each gateway has its own |
| TC-MA-13 | Gateway marker looks and labels | U/S | REQ-F-169 | scene with gateways of the latest uplink and earlier-only ones, light and night; tap a marker, tap a group | the two looks are distinguishable in both themes; labels only where they fit; a tap opens the gateway sheet, a tap on a group zooms in |
| TC-MA-14 | First fix zooms in | U, S | REQ-F-060 | fresh install; start; first fix | map centred on the fix at zoom 16; on later starts the stored zoom is kept |
| TC-MA-15 | Live and late points | U/S | REQ-F-180, F-181 | golden scene with a newest live point, a provisional point and late points; then a settle and a catch-up of 50 late points | the newest point has the ring; the provisional point slides to its settled place in 200 ms, with its line, and jumps when the animations of the system are off; late points have a dashed outline and no ring; the catch-up does not move the map |
| TC-MA-16 | Base map follows the theme | S | REQ-F-061, NF-031 | theme *auto*; for each base map switch the system from light to dark and back, without a network but with cached tiles | *Standard* is drawn in the night rendering while the theme is dark and light again after it, with the tick on *Standard*; *Grey*, *Night* and *Own map* do not change; no tile is requested for the change |
| TC-MA-17 | Follow without own position | U, S | REQ-F-060, F-191 | session with one node with GPS; then with two of them 30 km apart; pan the map; tap re-centre | no own position on the map; the map follows the newest point, with two nodes only when it lies outside the visible part; panning ends following, re-centre resumes it; GNSS indicator `node · n sat`, or `no position` after a message without one |
| TC-MA-18 | Swipe and double tap | U, S | REQ-F-060 | swipe and lift; swipe, hold still, lift; touch the map while it glides; re-centre while it glides; double tap beside a gateway, and while following; two taps far apart; tap on a gateway; the animations of the system off | the map glides on and slows down, not after holding still and not without animations; a touch and the re-centre control end it; a double tap zooms in one level at its place, or around the followed position; two taps far apart do nothing; a gateway opens at the first tap |
| TC-MA-19 | Follow rotation | U, S (Android) | REQ-F-200 | fresh install, drive; switch *Follow rotation* on; drive round a bend, stop for a minute, drive on; pan; tap re-centre; switch it off; also with a session that follows the newest point | north is up until the setting is on; then the direction of travel points up, with the arrow of the own position; the map does not turn while standing still or without a bearing; after a pan it keeps its direction, and re-centre turns it again; symbols and ids stay upright; north is up at once when the setting is off, and always in the session that follows the newest point |
| TC-MA-20 | Controls clear of the system's buttons | S (Android) | REQ-P-006, REQ-F-060 | phone with navigation buttons and one with a camera cutout; the map upright and turned to either side; drag the map | re-centre, *plus*, *minus*, the primary control, indicator bar and the attribution are whole, and none lies under a bar, a button of the system or the camera; each can be tapped. `PhoneFrameTest` checks the indicator bar, its rows, the navigation, the drive view and the whole map screen on the connected phone in the three positions; `MapScreenTest` checks four sizes of the display without a phone; `PhoneFormTest` checks that the field being typed in and the buttons of a form stand above the keyboard |
| TC-MA-21 | Track on the map | U, S | REQ-F-202 | a session with positions and no uplink; a tunnel; stand still for an hour; a straight road and a town; stop, start the next session; switch *Track* off; a session whose nodes send their own position | the line grows with every position, up to the own one; a gap at the tunnel; no fix further than 3 m from the line; few corners; it stays until the next session; hidden at once; points, lines and gateways cover it; no line in the last case. *2026-12-26:* `TrackTest`, `MapViewTest`, `SessionOnMapTest`, `MapScreenTest`, pictures `track-*` |

### 6.8 Indicators and statistics (TC-IS)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-IS-01 | Indicator states | U | REQ-F-070 | reducer with every state of 04 §2.4; two upload targets in different states; a profile name of 40 characters; in English and Dutch, and the font at 200 % | texts and colours per GUI §2.4; the Upload indicator shows the more serious state of the two, its detail both; the name is shortened, never the state; the bar says as much as fits, a problem keeps its words longest and then shows `!` (`FrameTest`); the bar looks as in the approved pictures (`lib/ui`) |
| TC-IS-02 | Last-packet age counts up | S | REQ-F-070 | wait | updates each second |
| TC-IS-03 | Session statistics | U | REQ-F-071 | REC-SESSION; a session with two nodes in mode `APP` and one in mode `NODE` on another route (FDS-4.6) | packets, gateways, distance (± 1 %), histogram, per-gateway table; in the second session the distance is that of the longer route, not the way between the nodes; packets without position with the reason |
| TC-IS-04 | Distance ignores jumps | U | FDS-9.2 | inject 5 km jump in 1 s | excluded |
| TC-IS-05 | Drive view readability | X | REQ-F-072, NF-030 | view at 1 m in daylight and at night | RSSI and SNR ≥ 56 dp for usual values, the other figures ≥ 34 dp, link, GNSS, session and queue 24 sp, contrast ok; kiosk rows ≥ 20 px. Automated: `DriveScreenTest` (a packet from the server in figures, a banner covers no bar and not the control) and `DrivePictureTest` (upright, sideways, longest texts, large font); the look at 1 m stays a test by hand. A banner has no button that leads away, and the summary covers no bar and not the control |
| TC-IS-06 | Delivery delay in the last-packet indicator | U | REQ-F-181 | reducer with delays of 1 s and 45 s, live threshold 10 s | the detail shows the delay; the second gives `late 45 s` in the warn colour |
| TC-IS-07 | Session bar and banners | S | REQ-F-010, F-091, F-101 | session running: open every screen of 04 §4; then cause at the same time: link down, GNSS lost, a paused target, hidden points; let the session end in *Error* | every screen without the primary control shows the bar, a tap opens the map; one banner at a time in the order of SCR-13 with *1 of 4*, the list on a tap; the error banner leads to *Edit profile* and *Close*, and *Start* works again. Automated: when each alert begins and ends (`SessionAlertsTest`, in virtual time), the banners, their buttons and where these lead (`BannersTest`), the order and the list (`ScreenTest`), the look (`MapPictureTest`). By hand: all four at the same time in a real session |

### 6.9 Upload (TC-UP)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-UP-01 | Payload golden files | U | REQ-F-080, F-047 | build payload for GOLD-INGRESS inputs | byte-equal JSON (ignoring member order), nulls omitted |
| TC-UP-02 | Payload equals TTN Mapper v3 for upstream fixtures | U | TGT-03 | compare with what v3 sends for its own 6 test messages, derived from its code (`ObjectCopy.kt` at `be325ba`), as no recorded uploads exist; both get the same `userid` and position | the same except: `useragent`; `time` keeps the part below a millisecond that v3 cuts off; and members that Things Mapper omits when their value is unknown, where v3 sends `port` 0, `0` or `0.0` for the antenna, latitude, longitude, altitude and accuracy of a gateway, the clock of the phone as the time of a gateway, and `NS_TTS_V3://null@null` as network id; v3 has no satellites, HDOP and fine timestamps |
| TC-UP-03 | Consent gating | U | REQ-F-081, F-086 | consent off / profile contribute off / no position; custom endpoint on and off, *Send to my server* off for one of two profiles | no outbox row for ttnmapper.org; rows for the custom endpoint exactly while it and the profile's switch are on, whatever the consent for ttnmapper.org says |
| TC-UP-04 | Outbox with pipeline transaction | I | REQ-F-082, NF-010 | store 100 with stub ingress down | 100 pending; kill and restart the app; all sent when up |
| TC-UP-05 | Retry schedule and expiry | U | REQ-F-082 | fake clock; one item gets `500` each time while others succeed; 10 h without a network and a restart in between | 5 s, 30 s, 2 m, 10 m, 30 m, 1 h, hourly; expired after 24 h in which sending was possible, so not before 34 h |
| TC-UP-06 | Response handling | I | REQ-F-083 | stub returns 200 `success:false "rate limited"`, 429, 500, 400 | `success:false` and 400 rejected, 429 and 500 retried and counted as *no answer* (FDS-10.2), `Retry-After` respected; message visible in diagnostics |
| TC-UP-07 | Concurrency ≤ 2 | I | REQ-F-088 | 50 pending, slow stub | never > 2 in flight |
| TC-UP-08 | Custom endpoint with auth header | I | REQ-F-085 | stub requiring bearer; two items waiting while the user changes the payload format | header sent; separate queue state; the waiting items go out in the new format; ChirpStack items that the uplink-message format cannot carry are discarded after the question |
| TC-UP-09 | Installation id shown, stable, no reset | S | REQ-F-087, C-012 | fresh install: read the id in Settings and About, copy it; restart the app and the device; upload a session; use *Delete all data*; search the UI for a reset | lower-case UUIDv4; same value everywhere and after restarts; equals `userid` of every payload; kept after *Delete all data*; no reset action exists. *Changed 2026-12-19* (was: reset gives a new UUID) |
| TC-UP-10 | Network change triggers immediate retry | S | REQ-NF-011 | airplane mode on/off | send within 5 s of connectivity |
| TC-UP-11 | Real ingress acceptance | F | REQ-F-080, TGT-02 | field session | `success:true` for ≥ 99 % of the geo-tagged measurements that pass the upload check, no `success:false`; visible on ttnmapper.org within 24 h |
| TC-UP-12 | One id per installation | S | REQ-C-012 | install Free and Paid on one phone; install on a second phone; install the desktop build; reinstall Free; record a session in each | all ids differ; a reinstall gets a new id; each upload's `userid` is the id of the installation that recorded it |
| TC-UP-13 | Id never copied | U (CI) + S | REQ-C-012 | CI: merged manifest and `data_extraction_rules.xml` / `full_backup_content.xml` of all variants exclude every domain of the app from cloud backup and device-to-device transfer, and the installation id and the secrets file lie in `no_backup`; S: `adb shell bmgr backupnow` + restore on a second device; export a profile and its QR; provisioning file with an `installation_id` key | nothing of the app in backup and transfer; the target device creates a new id and starts with the onboarding; profile JSON/QR without id; provisioning key ignored with a diagnostic. *2026-12-26:* the checks of CI are `ManifestTest`; S is open |
| TC-UP-14 | Copied data directory gets a new id (desktop/Pi) | I | REQ-C-012 | create an id; change the machine id seen by the store (test double for `/etc/machine-id`); start; then an empty machine id | mismatch → new id, `INSTALLATION_ID_RENEWED` event with old and new id; empty machine id → id kept, check reported once |
| TC-UP-15 | Conformance with the ingress API | I | REQ-F-080, C-002, C-012 | build the ingress API in a container as doc 09 §11 prescribes — today the archived, MIT-licensed ingress-api at `4e93ff6`, which handles these payloads like the pinned `ttnmapper-services` commit — with a RabbitMQ container; the tool `tools/ingress-conformance/conformance.py` does this and removes both again; POST every golden payload (TC-UP-01), one case per validation rule of doc 09 §6, an experiment payload that breaks a rule, and payloads with a fractional gateway `altitude` and invalid base64; read the queue | golden payloads: `success:true`, queued message equals the payload, apart from the clean-up of doc 09 §7; rule cases: `success:false` with the message of doc 09 §6, and `IngressCheck` (FDS-10.5) withholds exactly these payloads with the same rule while passing every accepted one; experiment accepted; type errors: `Can not parse json body`; the payload builder never produces a type error. *Passed 2026-12-24 on the Windows PC, the only computer of the project with Docker, with the payloads at `e574490`: all 126 cases as expected, 49 golden payloads, 43 at the rules and their limits, 26 of these again as an experiment, 4 types, 4 clean-up. `IngressCheck` itself does not run there: the tool asks the server for the values and verdicts of `IngressCheckTest`, so whoever changes that test changes the tool too* |
| TC-UP-16 | Upload check | U + I | REQ-F-089, NF-007, NF-010 | `IngressCheck` table: per rule of doc 09 §6 the boundary values (satellites 3/4, accuracy 15/15.01 m, HDOP 5/5.01, each position rule) and absent / `0` values; the same failing measurement with an experiment name; with a stub ingress: store a session with passing and failing measurements, custom endpoint enabled; then the override on, and off again while the custom stub is down | first failing rule and value recorded; absent and `0` pass rules 1–3; experiment passes; failing measurements get `WITHHELD` items for ttnmapper.org and the custom endpoint, and neither stub receives a request for them, also after restarts and *retry now*; passing measurements reach both; statistics, session list, last-packet detail and CSV (`withheld:<reason>`) show them; Upload indicator unchanged; then switch on the custom endpoint's override: the warning is shown and *Cancel* leaves it off; after *Send anyway* new failing measurements reach the custom stub and keep their check result after the send, but still get `WITHHELD` for ttnmapper.org, and items withheld before the change stay withheld; switching it off needs no dialog and turns the custom items of failing measurements that were not delivered (pending, retrying, expired, discarded, rejected) into `WITHHELD`, which *Upload again* does not send either and the stub never receives once it is up |
| TC-UP-17 | Endpoint not found pauses the target | U + I | REQ-F-172, NF-007 | stub ingress and stub custom endpoint with a test clock; measurements queued for both; the ingress stub answers `404` (repeat with `405` and `410`), later `200` with `success:true`; also a single `404` between successes | after the third consecutive not-found response no further request to that target until a probe; the custom endpoint keeps sending; affected items *pending* or *retry*, none *rejected* or *expired*; one notice per pause; indicator `paused`; still paused after a restart; probes only with the first item of a session and at most once per 24 h of test clock; a transport failure during a probe keeps the pause; a `200` ends it and all items are sent in order; *retry now* ends it; a single `404` does not pause. The banner with its reason, *Retry now* with and without a session: `BannersTest` |
| TC-UP-18 | Uplink-message format | U + I | REQ-F-173, NF-007 | stored FIX-TTS measurements with fixes (with and without altitude, HDOP, satellites, accuracy) → `UplinkMessagePayloadBuilder`; custom endpoint stub with the format *The Things Stack uplink with position* and two headers, one with `{experiment}`; sessions with and without experiment name; a ChirpStack profile session; a measurement without position; one of a node that sends its own position under other names (FDS-4.6) | golden JSON per FDS-10.6 (GOLD-UPLINK): only the listed members, 64-bit integers as strings, unknown members omitted, position in `decoded_payload`, for the node with GPS its own under the names of FDS-10.6; no raw payload, device decoded fields, version or correlation ids or installation id; headers sent as configured, `{experiment}` replaced (empty without experiment); ChirpStack and position-less measurements not queued; upload-check verdict equals the `/android/v4` verdict of the same measurement |
| TC-UP-19 | No presets for third-party services | U (CI) | REQ-C-013 | scan default settings, provisioning-file examples, string resources and user documentation for upload URLs; the code of `lib/` and `app/` by `scripts/check-addresses.py` in CI, the others when they exist | only ttnmapper.org and reserved example domains (`example.org`, `example.com`) appear; the custom endpoint has no default URL |
| TC-UP-20 | Success rule | U + I | REQ-F-174, F-172 | stub ingress and stub custom endpoint (both formats) answering, one case each: `200` with `{"success":true}`, `{"success":false,"message":"x"}`, an empty body, other JSON, plain text, an HTML page (`text/html`), `204`; `301` and `302` with a `Location` on another host; then three HTML answers in a row, and a mix of `404` and HTML answers | per the table of FDS-10.2: ttnmapper.org *done* only on `success:true`, empty, other JSON, text, `204` and HTML → *unexpected answer* (item *retry*); custom endpoint *done* on `success:true`, empty, other JSON, text and `204`, HTML → *unexpected answer*; `success:false` → *rejected* with its message on both; redirects never followed (the `Location` host receives nothing) and counted as unexpected; three unexpected answers, or a mix with `404`, pause the target with the content type or redirect target in the diagnostics; a probe answered with HTML keeps the pause |
| TC-UP-21 | Access refused pauses the target | U + I | REQ-F-172, NF-007 | stub custom endpoint and stub ingress with a test clock; the custom stub answers `401` (repeat with `403`), then a mix of `403`, `404` and an HTML page; a single `403` between successes; then the user changes the custom endpoint's header value; the ingress stub answers `403` | after the third consecutive answer no further request until a probe; items *retry*, none *rejected*; the notice for 401/403 asks to check URL, authorisation and headers and offers *Edit endpoint* (custom endpoint only); the mix pauses as well, its notice after the last answer; a single `403` does not pause; saving the changed header ends the pause and the queue is sent in order; ttnmapper.org pauses on its own with the same notice without *Edit endpoint* |
| TC-UP-22 | ttnmapper.org is gone | S | REQ-C-014 | full session with the replay tool, every `ttnmapper.org` name unresolvable, all requests and name look-ups recorded; once with *contribute* on, once off | *contribute* on: the only requests meant for ttnmapper.org are `POST /android/v4`; off: none, and no look-up; in both runs map, indicators, statistics, sessions, export and the custom endpoint work as with the service available |
| TC-UP-23 | Release without the ttnmapper.org target | I + S | REQ-C-014 | database of a build with the target, rows in every outbox state for both targets; start a build without it, twice | waiting rows of the target *discarded*, final ones unchanged, custom-endpoint rows untouched; one notice with the right number, not repeated; measurements present and exportable; no contribute question, switch or setting for ttnmapper.org |
| TC-UP-24 | Target does not answer at all | U + I | REQ-F-172, C-014, NF-007 | test clock, 100 items queued; the target refuses connections (repeat with a timeout, an unknown name, `503` and `429`); 6 h of it without a network; then `200` with `success:true` | after the third failure only the oldest item is tried, on the backoff schedule; paused after 24 h with a network, none *expired*; one notice; one probe per 24 h after it; the `200` ends it and all items are sent in order |
| TC-UP-25 | Process killed while sending | I | REQ-F-082, NF-010 | stub that accepts the request and holds the answer; kill the process between send and mark; start again; repeat with 100 random moments | no row stays `IN_FLIGHT`; every measurement reaches the stub at least once and at most twice; none is lost |
| TC-UP-26 | Switching an upload off | U + S | REQ-F-081, F-085, F-086 | items pending, retrying, expired and rejected for both targets and two profiles, one request under way; switch off in turn: *Contribute* of one profile, *Send to my server* of the other, the custom endpoint, the consent; each time first *Cancel*, then *Switch off*; switch on again | the question names the right number; *Cancel* changes nothing and leaves the switch on; *Switch off* discards exactly the items of that switch, the request under way completes; nothing is sent afterwards, also not after switching on again; without waiting items no question *2026-12-25:* the question for the consent and for another format is in `SettingsTest` |
| TC-UP-27 | Upload again | S | REQ-F-082 | stopped session with discarded, expired, rejected, withheld and sent items; press *Upload again*; the same with the target switched off, and with an imported session | offered with the right number; the first three kinds are sent, withheld and sent ones not; not offered while the target is off or for the imported session; nothing is sent before the press. In the summary after *Stop*, also with the target switched off: `EndedSessionTest`; in the detail of a session with WP-2.13 |
| TC-UP-28 | Wi-Fi only | S | REQ-F-088 | setting on; upload over mobile data, over Wi-Fi, over the hotspot of another Android phone, which may be marked as metered, over a cable, over a VPN on each; mapping over mobile data for 25 h of test clock | requests only over Wi-Fi and cable, the metered Wi-Fi included; on mobile data the Upload indicator reads *waiting for Wi-Fi*, no target pauses and nothing expires; mapping and map tiles work on every network |
| TC-UP-29 | No contact without need | S | REQ-C-014, NF-007 | desktop and Android, idle and in a session with every upload off, 30 min, all name look-ups and connections recorded; pull the network cable and plug it in | contact only with the network server and the map tiles in view; no probe of any host; the loss and return of the network are noticed within 10 s |

### 6.10 Alerts and sounds (TC-AL)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-AL-01 | Packet sound and vibration | S | REQ-F-090 | enable; receive | sound, and on the phone vibration, for each packet; silent mode respected. *2026-12-26:* `PacketCueTest` checks when there is one, `AlertsPageTest` the switches. On LAB-Phone-A with a made-up node every 10 s: one sound and one vibration for each packet in front, behind another app and with the screen off, by the log of Android; open: silent mode, a call, music and a car over Bluetooth. *2026-12-27:* on LAB-Phone-B a vibration for each packet, 30 min with the screen off; the sound when it is switched on |
| TC-AL-02 | Alert conditions | U | REQ-F-091 | fake clock: GNSS lost 31 s, link down 31 s, no packet 5 min | alerts raised and cleared |

### 6.11 Settings and onboarding (TC-SO)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-SO-01 | Onboarding flow | S | REQ-F-100 | fresh install | four steps per FDS-12.1; the answer to *Contribute* is *No* until changed, and the question is absent in a build without the ttnmapper.org target; no node preselected, and *Enter the node id by hand* and *Continue, choose the node later* shown as long as none is selected, also when other nodes are heard; after the last step one press of Start starts the session; *Skip for now* leads to the card "Add a profile". *2026-12-26:* `OnboardingTest` goes the whole way with a made-up phone and server, from the first page to a session with one press, and *Skip*, the node by hand and a login that fails; `OnboardingPictureTest` keeps the look of every page |
| TC-SO-02 | Settings catalogue present and persisted | S | REQ-F-101 | open every page of SCR-09; change each setting; restart; on *My server* change the URL and leave without *Save* | every setting of FDS-12.2 is on its page; persisted; the URL that was not saved is not used |
| TC-SO-03 | Localisation nl | S | REQ-F-102 | device locale nl | translated; layouts intact at +30 %; no screen text calls the LoRaWAN node a device (04 §9), in either language |
| TC-SO-04 | No hard-coded strings | U (CI) | REQ-F-102 | `scripts/check-texts.py`: every file with a composable in `lib/` and `app/` (Android Lint does not see texts in composables) | zero |
| TC-SO-05 | Theme auto/dark/light | S | REQ-NF-031 | during a session choose *Light*, *Dark* and *Auto*; with *Auto* switch the system between light and dark | tokens applied at once; the open screen and the session go on; level colours unchanged. The drive view is dark from sunset to sunrise also with *Light*, and only this screen (`DriveScreenTest`) *2026-12-25:* `SettingsTest` changes the theme on the screen; during a session and with the system by hand |
| TC-SO-06 | Desktop settings survive a power cut | I | REQ-F-101, F-013 | JVM: a child process changes settings in a loop and is killed with `SIGKILL` at random moments (100 runs); load the settings after each kill | file always parses and holds either the previous or the new value; stored in `$XDG_CONFIG_HOME/thingsmapper/settings.properties`; nothing under `~/.java` |
| TC-SO-07 | Answers to the permission dialogs | S (Android) | REQ-F-100, F-010 | per run a fresh install: (a) precise and notifications granted; (b) approximate only; (c) location refused once, (d) twice; (e) location switched off in the phone; (f) notifications refused; (g) *Go on without*, then Start | each reaction of the table in FDS-12.1; (d) opens the phone's settings, and the permission is recognised on return; (f) the session starts and records; (g) Start returns to the step and then continues by itself. *2026-12-26:* every reaction in `RightsTest` with a made-up phone; on LAB-Phone-A (c) once, then (a), and the location taken away during a session; open: the rest by hand |
| TC-SO-08 | Onboarding interrupted | S (Android) | REQ-F-100, NF-021 | in step 3 rotate; change to the browser and back; end the process while in the browser (`adb shell am kill`) and reopen: (a) with a key pasted but not accepted; (b) while listening | same step with server and entered values; (a) the key field is empty and no key is in the app's files; (b) the incomplete profile is there with its key in secure storage, and it listens again; the clipboard is not read before *Paste* is pressed. *2026-12-26:* `OnboardingTest` ends the application on the form of the server and while it listens, and begins again with the same settings. *2026-12-27:* on LAB-Phone-B the four steps without interruption, with a server without TLS and two nodes heard; interrupted on a phone: open |
| TC-SO-09 | About | S | REQ-F-101, F-087, C-001, NF-023 | open About with and without a connection; every entry; font size 200 % | version, edition and the installation id of Settings; copyright, no warranty and licence on the page itself; the privacy page, the licence text with the additional permission and the third-party notices open without a connection; *Source code* and *User guide* open the browser. *2026-12-25:* `AboutTest` and `DetailsPictureTest`, on the desktop and the kiosk; the edition and *User guide* come with WP-2.16 and WP-2.18 |
| TC-SO-10 | Delete all data | S | REQ-F-051, C-012, NF-062 | sessions, profiles with keys, logs, tiles, waiting uploads; try during a session; then *Delete all data*; look at the app's files; on a kiosk with a provisioning file restart | disabled during a session; afterwards the onboarding, no session, profile, secret, log or tile left, consent off; the installation id is the same and the dialog said so; the values of the file apply again |
| TC-SO-11 | App icon | S | REQ-C-006 | Android: launcher with a round and a square mask, themed icons on Android 13 or newer, the notification of a session; Linux: the application menu; iOS simulator: the home screen; compare with 04 §2.5 | the icon of the master everywhere, nothing of the pin or the waves cut off; one colour in the themed icon and the notification; no template icon of a build tool left; no logo of a third party |
| TC-SO-12 | Two levels of detail | U + S | REQ-F-197 | U: every setting and profile field at its default and changed, with the switch off and on. S: change three hidden settings, among them the log level, then switch *Show all settings* off; open every group and the profile editor; use *Show all* in a group; the same with a provisioning file that sets a hidden value | with the switch off only the settings of the first column of FDS-12.2 and those that differ from their default; the number in the line is right; switching changes no value and nothing in the behaviour; with the switch on every setting of the catalogue is there *2026-12-25:* `SettingsTest` counts the hidden settings of every page, also with values of the file; `DiagnosticsTest` does so for the log level |
| TC-SO-13 | One copy, and an orderly start | U + S (Pi) | REQ-F-012, NF-010 | start the desktop app twice with the same folders; start it with a database that is no database, then remove that file and start again | the second copy says that the app is running already and changes nothing; with the first closed it starts; the wrong database is told with its reason, and holds no lock afterwards |

### 6.12 Diagnostics and security (TC-DS)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-DS-01 | Redaction in logs | U | REQ-F-112, NF-021 | log strings with a full-length API key (both parts), one cut off, one in lower case, password and stream code members, the header `Things-Mapper-Stream`, the custom endpoint's header `X-Auth` and its URL with a token in the path, the last also inside the text of a time-out exception | nothing of any secret left, neither part of the key; of the URL only scheme and host; the same in `outbox.last_error` |
| TC-DS-02 | Bug-report bundle has no secrets | S | REQ-F-111 | configure a profile with a full-length test key and a custom endpoint with a token in the path and a secret header, let uploads fail; export bundle; search for every part of them | not found anywhere. *2026-12-25:* `BugReportTest` and `DiagnosticsTest` do so with the secrets of a profile and a custom endpoint, `DesktopFilesTest` checks the ZIP file; open: a report of a real session, read by a person. *2026-12-27:* the report goes to the share sheet of LAB-Phone-A; open: receiving it in another app |
| TC-DS-03 | Diagnostics counters | S | REQ-F-110, NF-050 | provoke parse errors, reconnects | every counter of REQ-NF-050 per target, the position source, the delays; local time on the screen, UTC in the file. *2026-12-25:* `DiagnosticsTest` (`core` and `ui`) checks the counters, the filters, the dates and the names; open: reconnects of a real server |
| TC-DS-04 | No cleartext without acknowledgement (network capture) | S | REQ-NF-020 | `tcpdump` during TLS session | no plaintext credentials |
| TC-DS-05 | Permissions manifest | U (lint) | REQ-NF-060 | inspect merged manifests of all variants | only listed permissions; no `AD_ID` in any variant. *2026-12-26:* `ManifestTest`, with one variant so far; it also checks that only the main activity can be opened from outside |
| TC-DS-06 | Dependency licences | U (CI) | REQ-C-001 | licence report | all GPL-3.0-compatible except Google Play services in `play` variants (additional permission (a)); no advertising, analytics or tracking library. *2026-12-25:* `LibrariesTest` checks that About names every library in the desktop package, not yet its licence; the report comes with WP-2.18. *2026-12-26:* the same test runs for the release of `foss` and of `play`: only the latter may have a library of Google |
| TC-DS-07 | Payload size cap | U | TDS-10.4 | 1 MB message | rejected, counted |
| TC-DS-08 | No demo, replay or test code in the app | U (CI) | REQ-C-015 | scan the APKs, the `.deb` packages and the iOS app for classes of `testing` and `tools/replay`, recordings, GPX and NMEA files; list the position sources and command-line options | none found; no option, source or profile that plays a recording. *2026-12-25:* `test-install.sh` looks in every jar of the `.deb`; the APKs with WP-2.12 |

### 6.13 Car (TC-CA)

All car tests run against the **Paid** edition (REQ-F-160); TC-ED-13
verifies that the Free edition has no car service.

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-CA-01 | Map template renders and updates | S (DHU) | REQ-F-120 | replay session; DHU | map drawn, rows update, night mode switch |
| TC-CA-02 | Start/Stop coupling | S (DHU) | REQ-F-120 | start in car; stop on phone and vice versa | both reflect state |
| TC-CA-03 | Profiles list selection only | S | REQ-F-122 | open profiles; switch the sound | list with *Sound for each packet*, which takes effect; no text input anywhere |
| TC-CA-04 | Fallback grid/list | S | REQ-F-121 | build with `carCategory=iot` | tiles, GNSS among them, and recent list work; both actions present |
| TC-CA-05 | Car app quality checklist | X | REQ-NF-032, TGT-05 | walk the checklist on DHU and real head unit | all items pass |
| TC-CA-06 | Car location source | S | REQ-F-123 | grant car location | used when better |
| TC-CA-07 | Start from the car with a locked phone | S (DHU) + F | REQ-F-120 | first step of WP-3.3: phone locked, app not in front; press *Start* in the car; Android 14, 15 and 16; repeat with the location permission withdrawn | the session starts and has a position while the phone stays locked; in a second run without the location permission the car screen says *Start on the phone* and nothing crashes |

### 6.14 Kiosk (TC-KI)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-KI-01 | Full-screen kiosk on 800×480 | S (Pi) | REQ-F-130, P-004 | start with `kiosk=true` on LAB-Pi3, LAB-Pi4 and LAB-Pi5 | layout SCR-30; targets ≥ 64 px |
| TC-KI-02 | Touch keyboard | S (Pi) | REQ-F-130 | edit a profile, a number field and a secret, with and without a system keyboard installed and a USB keyboard connected | the app's own keyboard appears for every field; all symbols of keys, hosts and topics can be entered; the USB keyboard works too |
| TC-KI-03 | Provisioning file | U + S | REQ-F-131, F-085, NF-007 | valid file; file with error; secret file 0644; secret file 0600 owned by another user (e.g. root); secret file 0400 owned by the kiosk user; relative `api_key_file`; `[upload.custom]` with a `secret_file` of mode 0644; `[upload.custom]` with `send_failing_check = true` | applied; error screen with line; refused with diagnostic naming path, owner, mode and the expected ones (both cases); accepted; resolved against the provisioning file's directory; custom endpoint stays off with the same diagnostic, ttnmapper.org uploads continue; override on without a dialog, its switch read-only with the warning icon and *Set by the provisioning file*, one diagnostic per start with the warning text |
| TC-KI-04 | systemd restart | S (Pi) | REQ-NF-012 | kill the process; in another run let its window hang (`SIGSTOP`) | restarted in ≤ 10 s, the hanging one after the watchdog's 2 min; a new session starts (TC-SE-06) |
| TC-KI-05 | Intermittent connectivity | S (Pi) | REQ-F-133 | toggle hotspot during replay | session continues; queue drains; cached tiles shown |
| TC-KI-06 | Unsynced clock flag | I | REQ-F-132 | offset system clock 1 h vs GNSS | `TIME_UNSYNCED` flag |
| TC-KI-07 | Status page | S | REQ-F-135 | enable; curl | JSON with state; read-only |
| TC-KI-08 | Boot to kiosk | S (Pi) | REQ-F-130, P-004, NF-012 | fresh Raspberry Pi OS (labwc), autologin, package installed, autostart lines of the Pi guide added; power on; then log out of the session | app full screen without any input; `systemctl --user show thingsmapper-kiosk` lists `WAYLAND_DISPLAY`/`DISPLAY`; unit not started before the session; unit inactive after logout, no restart loop |
| TC-KI-09 | Provisioning-file precedence | U | REQ-F-131 | combinations of `--config` (existing / missing), user file and system file | exactly one file read: `--config`, else user, else system; missing `--config` path → start-screen error without fall-through; values never merged; diagnostics names the file used |
| TC-KI-10 | Settings sheet of the kiosk | S (Pi) | REQ-F-134, F-053 | during a session with waiting uploads: open *Sessions* and export to a USB stick, once without a stick; open every link; *Exit*, then *Shut down*, each first with *Cancel* | file on the stick, or "No USB stick found"; links as QR codes, no browser; the confirmation names the running session and the waiting points; *Exit* ends the app without a restart; *Shut down* stops the session, clears the queue and switches the Pi off; the database is intact at the next start |
| TC-KI-11 | Power supply of the kiosk | I, S (Pi) | REQ-F-192, F-082, F-013 | I: a script writes the status file of [document 12](12-power-status.md): its four examples, unknown members, half a file, 5 kB, wrong types, no new `time` for 30 s, a jump of the system clock, the file removed. S, with a UPS: pull the supply during a session with waiting uploads and let the UPS shut the Pi down; connect the supply again; once more without a UPS, and once with *Shut down* in the kiosk while the UPS feeds the Pi | nothing shown on the supply and without a UPS; on battery the symbol with the time; the banner before the shutdown; what does not fit is dropped, an old or missing status is *unknown* and shown in Diagnostics only; the mapper ends in order within 10 s, not by being killed (journal); the session is closed as *interrupted*, nothing waiting is discarded, and mapping goes on after the start; after *Shut down* the UPS cuts the power as well |
| TC-KI-12 | Day and night on the kiosk | U, S (Pi) | REQ-NF-031, F-130 | U: `isNight` around sunrise and sunset in Utrecht in June and in December, in a place south of the equator, and in Tromsø in June and in December; with a fix, with a fixed position, with only a stored measurement, with none; with a clock that is not known to be right. S, on LAB-Pi3: start by day and after sunset; choose *Light*, *Dark* and *Auto* during a session; start after sunset without a receiver and without a network | U: within 5 minutes of an almanac; no sunset in Tromsø in June and no sunrise in December; without place or time the last theme, the first time the light one. S: layout SCR-30 readable in both colours, the *Standard* map in the night rendering with the dark theme; no uplink lost and no restart; the last theme without fix and network |
| TC-KI-13 | Dimming at night | U, S (Pi) | REQ-F-199 | U: day, night and unknown, with the setting on and off; 10, 30 and 100 % of a range of 255 and of 31. S, on LAB-Pi3 with its 7-inch display: setting on after sunset and by day; move the slider; *Exit*; end the process with `kill -9`; start without a fix and without a network; the same on a Pi with a monitor on HDMI | U: full brightness when unknown; never below 10 %; nothing written when the setting is off or nothing changed. S: dimmed at night only, readable at 10 %; full brightness after *Exit* and without place or time; the right brightness after the restart; no setting with the monitor; no root rights needed |
| TC-KI-14 | Zooming on the kiosk | U, S (Pi) | REQ-F-060, F-130 | U: events of the kernel for one, two and lifted fingers, a finger at the height of the one before it, lost events, no display; a pinch with one finger as a mouse, on the map, beside it and on what lies over it; *plus* and *minus*, also tapped quickly and at the largest zoom. S, on LAB-Pi3 with its 7-inch display: spread and pinch two fingers on the map; *plus*, *minus*; the same as a user without the group `input` | U: what lies under two fingers stays under them; lifting one does not move the map; no gateway opens; the buttons go to whole levels. S: the map follows the fingers; without the group the buttons work and nothing fails |

### 6.15 Replay tool (TC-RT)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-RT-01 | Record → publish round trip | I | REQ-F-140 | record from Mosquitto; publish back; compare. Runs in CI, and with the broker of the MQTT tests in every build | identical payloads and relative timing (± 50 ms) |
| TC-RT-02 | Track as a GPS receiver | I | REQ-F-140 | `track` through `socat` into the module `position-serial`. Every build compares the sentences with those of document 13 §8, and sends a short track through a simulated port into the module (`ReceiverTest` in `tools/replay`), made with Python, which every computer that builds has, instead of `socat` | valid GGA, RMC and GSA; the fixes have the places and times of the track |
| TC-RT-03 | *Withdrawn 2026-12-22* with REQ-F-141 (REQ-C-015). Was: in-app demo mode | — | — | — | — |

### 6.16 Network/tiles (TC-N)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-N-06 | Tile traffic discipline | I | REQ-NF-006, NF-007 | pan across cached area; count requests | zero re-downloads for cached tiles; ≤ 2 concurrent |
| TC-N-07 | HTTP timeouts and UA | I | TDS-6.2 | slow stub | connect 10 s / request 30 s; UA header |

### 6.17 Performance (TC-P)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-P-01 | Cold start | S | REQ-NF-001 | 5 cold starts, measure to first map frame; also on LAB-Pi3 | median ≤ 3 s (phone), ≤ 8 s (Pi 4), ≤ 12 s (Pi 3B). *2026-12-25:* the whole app with cached tiles, the files out of memory: 11.6 s on LAB-Pi3 and 6.4 s on LAB-Pi4; with mapping started by itself 12.6 to 13.3 s on LAB-Pi3 (TDS-9.3). *2026-12-26:* the package of CI of `3d1deb8` 12.2 s on LAB-Pi3, too slow; with the class archive of the changed script 11.8 to 12.3 s, just on the limit; the package of CI of `806083d` with that script 12.3 to 12.4 s on LAB-Pi3, **0.4 s too slow**; the phone about 0.7 s until the first picture, one start (`am start -W`, shrunk package); open: LAB-Pi3, five starts of the phone to the first map, and the first start after booting |
| TC-P-02 | Message-to-point latency | I/S | REQ-NF-002, F-180 | replay with timestamps, provisional points included; instrument | p95 ≤ 500 ms phone, ≤ 1 s Pi. *2026-12-26:* 25 uplinks, seen on the screen (TDS-9.3): p95 0.32 s on LAB-Pi3, 0.14 s on LAB-Pi4; open: the phone |
| TC-P-03 | Frame rate with 20 k points/lines | S | REQ-NF-003 | load synthetic session, map over the whole screen; on LAB-Pi3 with 20 k and with 5 k points, on LAB-Pi4 with 20 k; with the map trial (task `mapTrial` of `app/desktop`, `tools/map-trial` on a phone), panning at 360 dp a second, tiles from the store on the disk (`tools/map-trial/tile-server.py`, second run at the same port); pan/zoom 30 s, because shorter phases measure the start of the JVM; Perfetto / frame counter | ≥ 30 fps phone, ≥ 15 fps Pi 4; on LAB-Pi3 ≥ 15 fps while panning and ≥ 10 fps while zooming; points and lines on ≥ 95 % of the map on average in every moving phase |
| TC-P-04 | Memory with 50 k measurements | S | REQ-NF-004 | load; export; map; on LAB-Pi3 the resident memory of the application and the use of swap | heap ≤ 256 MB, no OOM; on LAB-Pi3 ≤ 400 MB resident and no swapping. *2026-12-26:* **not passed on LAB-Pi3**: 50 000 live uplinks stored without a loss and without swapping, but 404 MB at the end and 416 at most (TDS-9.3); open: that, the export, and the phone |
| TC-P-05 | Pipeline throughput | I | REQ-F-045 | 10 msg/s × 60 s | queue depth stays < 100 |

### 6.18 Field (TC-F)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-F-01 | Urban drive, phone, TTS | F | TGT-02 | protocol §7, 1 h | ≥ 99 % of what the app received stored, ≥ 99 % of those passing the upload check uploaded ≤ 5 min after connectivity |
| TC-F-02 | Side-by-side with TTN Mapper v3 | F | TGT-03 | protocol §7 with second phone | same measurements ± duplicates; for the measurements Things Mapper uploaded, payload diff = `useragent`, `userid` and the position, which lies earlier on the track by about speed × delivery delay (REQ-F-179, TGT-03) |
| TC-F-03 | Pi in car, unconnected node, GPS of the shield, internet over a phone's Wi-Fi hotspot | F | TGT-04 | 4 h drive with LAB-Pi4 and LAB-Pi3 at the same time | no restart; queue drained; fps target; no swapping on LAB-Pi3 |
| TC-F-04 | Android Auto on real head unit | F | TGT-05 | 30 min drive | usable, no distraction violations, night mode |
| TC-F-05 | Battery | F | REQ-NF-005, TGT-07 | 1 h screen-off session, `batterystats` before/after | ≤ 8 % |
| TC-F-06 | ChirpStack v4 private network | F | REQ-F-003 | private gateway + CS4 | measurements stored; upload disabled per profile works; with a network name uploaded with `NS_CHIRP://…` |
| TC-F-07 | Walk test | F | REQ-F-030 | 30 min | plausible positions; accuracy recorded |
| TC-F-08 | Live view at speed | F | REQ-F-179, F-180, NF-002 | drive at 80–100 km/h past marked landmarks, the node sending every 10 s, over direct MQTT (and the proxy once built); log arrival, reception time and fixes | points appear ≤ 1 s after arrival; each lies on the driven track at its reception time within the GNSS accuracy, not about speed × delay further on; median and p95 delivery delay per path recorded |
| TC-F-09 | Node with GPS in the field | F | REQ-F-190, F-191 | a tracker with GPS on The Things Stack with a payload formatter drives a route in another car, the phone stays at home; repeat on ChirpStack with a payload codec | points on the tracker's route, compared with a GPX track recorded beside it; none at the phone's place; messages before the first fix are stored without position with `NO_FIX` |

### 6.19 Compliance and accessibility (TC-CX)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-CX-01 | TalkBack pass | X | REQ-NF-033 | navigate all screens | labels, order |
| TC-CX-02 | Contrast check | U, X | REQ-NF-030 | tokens against surfaces, the `-text` variants as text | ≥ 4.5:1 text, ≥ 3:1 state dots and icons; every level bar and swatch has its outline. `ColoursTest` checks the tokens in every build |
| TC-CX-03 | Play pre-launch and Data Safety consistency | X | REQ-NF-060, NF-023 | compare declarations of both editions with TC-DS-02/04 and TC-ED-02/06 findings | consistent |
| TC-CX-04 | OSM policy checklist | X | REQ-NF-061 | UA, attribution, caching, concurrency | all satisfied |
| TC-CX-05 | Font scale 200 % | S | REQ-NF-030 | phone | no clipped controls |

### 6.20 Editions and advertising (TC-ED)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-ED-01 | Functional parity of editions | S (CI) | REQ-F-151, F-152 | run the complete system/UI suite (all TC-S cases except TC-CA) against `freeFoss` and `paidFoss` in the CI matrix | identical results; any edition-specific failure is a defect |
| TC-ED-02 | Paid edition contains no ad code | U (CI) | REQ-F-152, NF-060 | `apkanalyzer`/dex scan and merged-manifest check of `paidPlay`/`paidFoss` | no ad SDK or sponsor-provider classes reachable, no consent SDK, no `AD_ID`, no ad network hosts in resources |
| TC-ED-03 | `AdPolicy` decision table | U | REQ-F-153 | all combinations of edition × screen × session state × modal × consent × online | visible exactly per FDS-17.2 |
| TC-ED-04 | No ads while mapping and in notifications | S | REQ-F-153 | Free edition: start a session on the map, open drive view, inspect notification and lock screen; stop | map/drive slot collapsed while Starting/Running/Stopping; never in notification or lock screen; reappears when idle |
| TC-ED-05 | Slot placement and spacing | S (screenshot) | REQ-F-153 | screenshots at 360×640 dp, 411×891 dp and tablet; measure distance to Start/Stop, map controls, attribution | ≥ 48 dp; attribution never covered; label *Sponsor*/*Ad* visible |
| TC-ED-06 | No personal data reaches the ad source | S | REQ-F-154, NF-022 | mitmproxy during a replayed session in the Free edition; search all ad-related requests for coordinates, device/gateway ids, profile data, installation id | none found; sponsor requests are plain GETs without identifiers |
| TC-ED-07 | *Withdrawn 2026-10-24* — no ad consent (REQ-F-155 withdrawn, OP-7) | — | — | — | — |
| TC-ED-08 | Ad failure and traffic budget | S | REQ-F-156 | offline, no fill, invalid catalogue signature; 1 h foreground use with network counter | slot collapses silently; ≤ 1 refresh per 60 s; ≤ 1 MB/h; no wake locks from ad code |
| TC-ED-09 | Import from Free into Paid | S | REQ-F-158, C-012 | Free edition with 3 sessions, 20 pending uploads and 2 profiles; install Paid; import; repeat import; record a new session in Paid | data complete; profiles flagged for keys; pending uploads sent once (stub ingress counts) with the Free `userid`; Paid's own id differs from Free's and is used for the new session; repeated import adds nothing |
| TC-ED-10 | Sponsor catalogue handling | U/I | REQ-F-159, NF-022 | stub host serving valid, tampered and expired catalogues; count fetches | tampered/expired rejected (no ads); ≤ 1 fetch per 24 h; images cached; tap opens external browser with `utm_source=thingsmapper` |
| TC-ED-11 | Desktop and kiosk builds without ads | S | REQ-F-161 | inspect desktop/Pi packages and UI | no slots, no ad requests |
| TC-ED-12 | Store declarations | X | REQ-NF-060, NF-064, REQ-C-010 | compare Data Safety (per edition), "contains ads", trader declaration and listings with TC-ED-02/06 findings | consistent |
| TC-ED-13 | Free edition has no car service | U (CI) | REQ-F-160 | merged manifest of `free*` variants; connect Free edition to the DHU | no `CarAppService`, no `automotive_app_desc`; app not listed on the DHU |
| TC-ED-14 | Upgrade entry | S | REQ-F-157 | Free edition: check settings, about, map, drive view, notifications | entry only in settings, about and the start screen; opens the Paid listing; absent in Paid |
| TC-ED-15 | Free start screen rules | U + S | REQ-F-162 | `StartScreenPolicy` table; then launcher start, resume from background, open from the mapping notification, session running, rotation and process restore, first start, Paid edition, desktop | shown only on a launcher start without a running session; first start shows the notice in onboarding; both buttons active at once; back = continue; no sponsor content; never in Paid or desktop |

### 6.21 Cost awareness and support (TC-SU)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-SU-01 | Funding data handling | U/I | REQ-F-167 | stub host with valid, tampered and expired files; count fetches; capture Paid-edition traffic | tampered rejected; ≤ 1 fetch per 24 h and only when needed; no identifiers; Paid fetches the funding file but never the sponsor catalogue |
| TC-SU-02 | Cost page | S | REQ-F-163 | open with fresh data, with cached data offline, without data offline, with data older than 120 days | figures and date; cached figures with date; explanation without amounts; outdated note |
| TC-SU-03 | Thank-you card decision table | U | REQ-F-165 | `YearlyCardPolicy` with a fake clock: install age, session count, last shown, supporter, speed, car screen, open dialog | shown exactly per FDS-18.4 |
| TC-SU-04 | Thank-you card in use | S | REQ-F-165 | replay a session; stop while moving (replayed 30 km/h) and while standing; advance the clock 12 months | not shown while moving or running; shown once when standing; not again within 12 months; the user's figures match the statistics |
| TC-SU-05 | Store purchases | S | REQ-F-166 | Play license tester: buy, cancel and renew the subscription, buy each tip, restore after reinstall | purchases acknowledged/consumed; supporter badge; card suppressed; no function changes; Free keeps banners and start screen |
| TC-SU-06 | Support outside the stores | S | REQ-F-166 | `freeFoss`, desktop, kiosk: tap *Support*; dependency/dex scan | GitHub Sponsors opens in the browser; card suppressed for 12 months; no Play Billing classes in `foss` |
| TC-SU-07 | No outside payment links in store builds | U (CI) | REQ-C-011 | scan strings, resources and URLs of `freePlay` and `paidPlay` | no GitHub Sponsors, PayPal or similar payment URLs |
| TC-SU-08 | Why this update | U (CI) / S | REQ-F-164 | release build without the line; *About → What's new* after an update | CI refuses the build; the installed version's notes with the line; no dialog after the update |
| TC-SU-09 | Data Safety purchase history | X | REQ-NF-060 | compare the Play declarations with the billing use | purchase history declared for the `play` variants |
| TC-SU-10 | Prices shown | X | REQ-F-162, REQ-C-010 | start screen in EUR and non-EUR locales; compare with the store listings | €6 in EUR locales, generic text elsewhere; consistent with the store price |

### 6.22 Packaging (TC-PK)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-PK-01 | x86_64 `.deb` installs on every supported release | S (CI) | REQ-P-003, C-008 | in clean `debian:12`, `debian:13`, `ubuntu:22.04` and newest-Ubuntu-LTS containers: `apt-get update && apt-get install -y ./thingsmapper_*_amd64.deb`, then `thingsmapper --version`; look up the libraries of every binary in the package (`ldd`); start the application on a virtual display (`app/desktop/packaging/test-install.sh`) | installs without unmet dependencies on every release; prints the version and git SHA, exit code 0; no library missing; the window opens and the application keeps running; at least 90 % of the loaded classes come from the class archives of the package; the tiles come from the test computer, none from the public server |
| TC-PK-02 | arm64 `.deb` installs on Raspberry Pi OS bases | S (CI) | REQ-P-004, C-008 | as TC-PK-01 in clean arm64 `debian:12` and `debian:13` containers (bases of Raspberry Pi OS Bookworm and Trixie); once per milestone also on LAB-Pi4 with Raspberry Pi OS Bookworm and on LAB-Pi3 with Trixie | as TC-PK-01; from WP-3.1 the kiosk unit and `/usr/share/thingsmapper/kiosk/autostart` are installed, the unit is not enabled |

### 6.23 Libraries (TC-LB)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-LB-01 | Library build stands alone | U (CI) | REQ-NF-045 | clean checkout with `app/` deleted; build and `check` the `lib/` build | builds and all library tests pass; nothing in `lib/` refers to `app/` |
| TC-LB-02 | Common tests pass on every target | U (CI) | REQ-NF-045, P-005 | run every library's `commonTest` as JVM test, Android host test and `iosSimulatorArm64Test` | same tests pass on all three; no target skipped in CI |
| TC-LB-03 | Port contract suites | U/I (CI) | REQ-NF-045, NF-040 | run each contract suite of `testing` against every implementation of its port — e.g. `SecretStoreContract` against the in-memory fake, Secret Service, the `0600` file store, the Android Keystore store (instrumented, CI-Android) and later the iOS Keychain store. The Secret Service is a GNOME Keyring of the test itself, on a D-Bus of its own, never the one of the user; CI requires it (`REQUIRE_KEYRING`) | every implementation passes the same suite |
| TC-LB-04 | Public API changes are explicit | U (CI) | REQ-NF-045 | change a public declaration of a library without updating its ABI dump | CI fails until the dump is updated in the same pull request |
| TC-LB-05 | Interfaces chosen by the build | U (CI) | REQ-NF-046 | build the desktop shell with only `source-chirpstack-mqtt`, `node-unconnected` and `target-custom-v3` in its interface list, and no position source | builds without a source change; the profile types offer only ChirpStack and the upload settings only the custom endpoint, the position settings only the fixed position; importing a The Things Stack profile is refused with a message naming `source-tts-mqtt`. *The build and its list of modules were checked in WP-2.8; the screens and the import follow with the shells* |
| TC-LB-06 | No module names an interface module | U (CI) | REQ-NF-046, NF-048 | dependency-graph check over `lib/` and `app/`; in a test branch add a dependency from `core`, `ui` or another interface module to `target-custom-v3`; let a shell depend on an interface module that is not in its list, or name one in its sources; add a dependency on a LoRaWAN stack or an SPI/GPIO library | the check passes on `main`; with each of these additions CI fails and names the module; only the generated `InstalledInterfaces` refers to interface modules. *2026-12-26:* a shell can list a module for one variant (`interfacesOf`); `InstalledInterfacesTest` and `LibrariesTest` check that `foss` has neither `position-fused` nor its library |
| TC-LB-07 | Two bindings side by side | I | REQ-NF-047, F-178 | two bindings in one session: a scripted The Things Stack link with fake target A and a scripted ChirpStack link with fake target B; interleaved uplinks; then pause target A and stop the first binding | each measurement carries its binding id; each target receives only its binding's measurements; the pause of A does not touch B; the second binding keeps running |
| TC-LB-08 | Exchangeable nodes behind the node interface | I | REQ-NF-048, F-186 | one build of the mapper, first with an unconnected node alone, then with two scripted nodes ([document 11](11-node-interface.md) §12) that differ in stack name, radio and abilities; change from one to the other; a node with unknown fields, with another major version, and one whose connection breaks during a session; search the dependencies of the build for a LoRaWAN stack or an SPI/GPIO library | all three work without a change in the mapper; with the unconnected node nothing is missing or shown as a fault; with the others the mapper offers only what each node can do; unknown fields ignored; the other major version refused with a message that names both; after the break the session goes on and the link returns by itself; no stack and no SPI/GPIO library in the build |
| TC-LB-09 | The node interface, line by line | U | REQ-NF-048, F-186…188, F-193…196, F-198, F-201 | [document 11](11-node-interface.md): the dialogues of its §10 (`design/node-interface.examples.txt`) in pieces of any size, and every line the mapper writes against `design/node-interface.schema.json`; start-up text between the lines; lines that are too long, cut off, no JSON or without a required member; values out of range; unknown types, members and abilities; *hello* without being asked while a request is open; a node without `commission` and `settable`; *commission* with keys, then search the log, the database, the settings, a bug report and an export for them; the duty cycle limit switched off, then a restart of the node; a session with ADR off and one with ADR on; a list of channels that loses one and gains one between two uplinks, a node that restarts during a channel test, and one that refuses every channel of its list from then on; no answer for 30 s and a report after that; reports kept for 10 minutes | every line of §10 gives the right observation; whatever does not fit is dropped and counted, and nothing stops; the open request becomes *unknown* and a late report still counts; the times are right to 50 ms whatever the age; every power and RSSI is kept as the node reported it; no line of the mapper is longer than 1024 bytes; a position is only sent when switched on; nothing is offered that the node does not list; the keys are found nowhere; with ADR on *send* names no data rate and no power, and every uplink is stored with ADR on or off; a named channel is always in the last list, the lost one gets no more uplinks, the new one none in the running test, and a test without channels left ends and keeps its counts; the limit is switched off again after the restart, and the session says so |

### 6.24 iOS development setup (TC-IO)

| ID | Title | Type | Req | Procedure | Expected |
|---|---|---|---|---|---|
| TC-IO-01 | iOS app builds from a clean checkout | S (CI) | REQ-P-010 | on CI-iOS: `xcodegen generate` in `app/ios`, then `xcodebuild build` of `ThingsMapper` and `ThingsMapperPaid` for the iOS simulator with `CODE_SIGNING_ALLOWED=NO` | both targets build; the Kotlin framework is built by the Xcode build phase; no manual step |
| TC-IO-02 | Swift reaches the libraries | S (CI) | REQ-P-010, NF-045 | `xcodebuild test` on an iOS simulator for both targets: the XCTest calls `ThingsMapperKit` (version string, one `core` function with a known result, edition constant) | correct values; edition is `free` for `ThingsMapper` and `paid` for `ThingsMapperPaid` |
| TC-IO-03 | Mac developer setup | X | REQ-P-010 | on LAB-Mac, starting from a clean Mac: follow `app/ios/README.md` from clone to the app in the simulator; then with a personal team in `Local.xcconfig` on an iPhone | works without steps missing from the README (otherwise the README is fixed); `git status` shows no signing data or generated project to commit |

## 7. Field test protocol

**Preparation.** Charge devices to 100 %; node transmitting every 10 s at
SF7 (EU868), registered in NS-TTS (and NS-CS4 for TC-F-06); phone A with
Things Mapper (`freePlay`, `paidPlay` or `freeFoss` as under test), phone B
with TTN Mapper v3 linked to the same device; both subscribed (MQTT allows
several subscribers); on phone A uploads to ttnmapper.org on and a custom
endpoint set to a server of the tester that answers like the ingress API and
can be stopped; Pi boxes powered from the car, with the GPS of the shield, on the
Wi-Fi hotspot of a third phone, so that sharing the connection does not
weigh on the battery of phone A; note app versions, git SHA, weather, time.

**Route.** Fixed 1 h urban loop with at least one tunnel or underground car
park (fix loss), one stretch ≥ 80 km/h, and known gateways of two networks
(home network and one reachable through Packet Broker). Record the route
GPX independently (dedicated GNSS logger).

**Procedure.** Start all devices within 30 s of each other; drive the loop;
at the mid-point stop the custom endpoint's server for 5 min and start it
again (queue test; airplane mode would stop the reception of uplinks too,
REQ-F-020); wait until the Upload indicator shows `queue 0`; stop all within 30 s
of each other; export CSV from all devices and the diagnostics bundle from
Things Mapper; read `batterystats` for phone A.

**Evaluation.**
1. Uplinks that the app received (the counter *received* in the diagnostics)
   vs. measurements stored → ≥ 99 % stored (TGT-02). Beside it, for
   information, the node's own counter: what the network or a phone without
   coverage missed is no fault of the app.
2. Join A and B exports on `dev_id` + `f_cnt` for the uplinks that both
   phones received: same receptions, positions within accuracy of each
   other, taking into account that A places a point where the uplink was
   sent; compare A's payloads (from the diagnostics upload log) with B's
   recorded uploads of the same measurements → only the differences that
   TGT-03 lists; B's uploads of measurements that A withheld are left out of
   this comparison (see 3).
3. Outbox: all geo-tagged measurements that passed the upload check `done`
   for both targets, for the custom endpoint within 5 min after its server
   is back; none expired, rejected or discarded; every withheld measurement
   fails a rule of doc 09 §6 with the recorded reason (B uploaded those too;
   the server would have rejected them).
4. After 24 h check the session's points on ttnmapper.org (advanced maps →
   device) for A's `userid`.
5. Battery delta ≤ 8 % (TC-F-05); Pi: no restart in `journalctl`, fps log
   ≥ 15 (TC-F-03).

## 8. Traceability matrix (requirement → test cases)

| Requirement | Test cases |
|---|---|
| REQ-P-001…010 | TC-SE-03, TC-CA-*, TC-KI-01, TC-KI-08, TC-PO-19, TC-PK-01, 02, TC-CX-05, TC-LB-02, TC-IO-01…03, CI matrix (TDS-11), TC-DS-05, TC-ED-01, TC-MA-20 |
| REQ-F-001…009 | TC-PR-01…07, 09, 10, TC-PR-16 (REQ-F-006), TC-PR-19, TC-PR-21…23, TC-SE-13 (REQ-F-007), TC-F-06 (REQ-F-003) |
| REQ-F-175 | TC-PR-14 |
| REQ-F-176 | TC-PR-15 |
| REQ-F-183 | TC-PR-17 |
| REQ-F-184 | TC-PR-18, TC-IN-17, TC-IN-19 |
| REQ-F-185 | TC-IN-18 |
| REQ-F-010…015 | TC-SE-01…13, TC-IS-07 (REQ-F-010) |
| REQ-F-020…028 | TC-IN-01…16, TC-IN-19, TC-PR-21 (REQ-F-024) |
| REQ-F-030…036 | TC-PO-01…04, 06…09, TC-PO-13, TC-PO-18…22, TC-F-07 |
| REQ-F-179 | TC-PO-10…14, TC-F-02, TC-F-08 |
| REQ-F-182 | TC-PO-14, TC-ST-06 |
| REQ-F-190 | TC-PO-15…17, TC-PR-20, TC-PR-22, TC-IS-03, TC-ST-04, TC-UP-18, TC-F-09 |
| REQ-F-191 | TC-SE-10, TC-SE-13, TC-MA-17, TC-F-09 |
| REQ-F-040…047 | TC-RU-01…09, TC-UP-01, TC-SE-13 (REQ-F-046) |
| REQ-F-050…056 | TC-ST-01…12, TC-SO-10 (REQ-F-051) |
| REQ-F-060…069 | TC-MA-01…11, TC-MA-14, TC-MA-16, TC-MA-17, TC-MA-18, TC-MA-20, TC-KI-14, TC-N-06 |
| REQ-F-180 | TC-PO-12, TC-MA-15, TC-P-02, TC-F-08 |
| REQ-F-181 | TC-PO-14, TC-MA-15, TC-IS-06 |
| REQ-F-070…073 | TC-IS-01…05, TC-MA-08 |
| REQ-F-080…089 | TC-UP-01…11, TC-UP-15, TC-UP-16, TC-UP-25…28, TC-SE-11, 12, TC-KI-03 |
| REQ-F-090…092 | TC-AL-01, 02, TC-IS-07, TC-SE-03 |
| REQ-F-100…103 | TC-SO-01…10 |
| REQ-F-197 | TC-SO-12 |
| REQ-F-198 | TC-IN-01, TC-IN-02, TC-LB-09 |
| REQ-F-110…112 | TC-DS-01…03, TC-IN-06 |
| REQ-F-120…124 | TC-CA-01…07, TC-F-04 (Paid edition) |
| REQ-F-130…135 | TC-KI-01…10, TC-KI-14, TC-F-03 |
| REQ-F-192 | TC-KI-11 |
| REQ-F-199 | TC-KI-13 |
| REQ-F-200 | TC-MA-19 |
| REQ-F-202 | TC-MA-21 |
| REQ-F-140 | TC-RT-01, 02 |
| REQ-F-150…162 | TC-ED-01…15 |
| REQ-F-163…167 | TC-SU-01…10 |
| REQ-F-168, 169 | TC-MA-12, 13 |
| REQ-F-170, 171 | TC-PR-11…13 |
| REQ-F-172 | TC-UP-17, TC-UP-20, TC-UP-21, TC-UP-24 |
| REQ-F-173 | TC-UP-18 |
| REQ-F-174 | TC-UP-20 |
| REQ-NF-001…006 | TC-P-01…05, TC-N-06, TC-N-07, TC-F-05, TC-F-08 |
| REQ-NF-007 | TC-UP-16, TC-UP-29, TC-KI-03, TC-N-06 |
| REQ-NF-010…013 | TC-SO-13, TC-ST-01, 02, 12, TC-UP-04, TC-UP-10, TC-UP-25, TC-SE-12, TC-IN-10, TC-IN-19, TC-KI-04, TC-KI-08 |
| REQ-NF-020…024 | TC-IN-09, 12, 13, TC-PR-10, TC-PR-23, TC-DS-01, 02, 04, 06 |
| REQ-NF-030…034 | TC-IS-05, TC-SO-05, TC-MA-16, TC-KI-12, TC-CX-01, 02, 05, TC-SO-03, TC-CA-05 |
| REQ-NF-040…045 | CI gates (coverage, lint), review checklist §9, TC-LB-01…04 |
| REQ-NF-046 | TC-LB-05, TC-LB-06 |
| REQ-NF-047 | TC-LB-07 |
| REQ-NF-048 | TC-LB-08, TC-LB-09 |
| REQ-F-177 | — (test cases with WP-4.5, after OP-16) |
| REQ-F-178 | TC-LB-07 (readiness); function tests with WP-4.3 |
| REQ-F-186…189, REQ-F-193…196, REQ-F-201 | TC-LB-09 (the interface); the rest with WP-4.7, after OP-17 |
| REQ-NF-050 | TC-DS-03 |
| REQ-NF-060…064 | TC-DS-05, TC-CX-03, 04, TC-SO-01, TC-SO-10, TC-ED-02, TC-ED-12 |
| REQ-C-001…011 | TC-SU-07, TC-SU-10, TC-DS-06, TC-PO-21 (REQ-C-003), TC-UP-02, TC-DS-05, TC-CX-04, CI arm64 job, TC-PK-01, 02 (REQ-C-008), TC-ED-12, TC-SO-11 (REQ-C-006), review of `lib/` and `app/` for upstream code (REQ-C-009) |
| REQ-C-012 | TC-UP-09, TC-UP-12…14, TC-ED-09, TC-SO-10, TC-RU-08 |
| REQ-C-013 | TC-UP-19 |
| REQ-C-014 | TC-UP-22, TC-UP-23, TC-UP-24, TC-UP-29 |
| REQ-C-015 | TC-DS-08, TC-PO-18 |
| TGT-01…09 | parity checklist (M2.4 review), TC-F-01…05, TC-P-*, CI gates, adapter-guide review, store revenue reports (TGT-09) |

## 9. Review checklists (design and code)

- **Design review (phase 1 exit):** every REQ has an FDS function or a
  design element; every EVAL finding with Change/Drop/New has a REQ; open
  points have owners; ADRs cover the stack, map, car, storage, MQTT and
  licence decisions.
- **Adapter guide review (TGT-08):** a new adapter touched only its own
  package and one registration line.
- **Pull request checklist:** tests added/updated, traceability row updated,
  no new hard-coded strings, no secrets in code or fixtures, licence header
  present, changelog entry; every new implementation of a port runs its
  contract suite (TC-LB-03).

## 10. Reporting and defect management

GitHub Issues with labels `bug`, `severity:critical|high|medium|low`,
`area:*`, `platform:*`; test runs recorded per milestone in
`design/test-reports/<milestone>.md` (created in phase 2) with the executed
TC list, results, environment and known issues. CI publishes JUnit reports
and coverage.

## 11. Exit criteria per milestone (summary)

| Milestone | Must pass |
|---|---|
| M2.1 Foundation | all U/I tests of TC-IN (TC-IN-17…19 with WP-4.6), TC-RU, TC-PO (non-hardware), TC-SE-01, TC-SE-11, TC-ST-01, 02, 12, TC-UP-01…08, TC-UP-14…21, TC-UP-23…26, TC-N-07, TC-P-05, TC-RT-01, 02; TC-LB-01…07; TC-PK-01, 02 (bare desktop window, its memory and start time also measured on LAB-Pi3); TC-IO-01, 02 (iOS skeleton); coverage gate |
| M2.2 Desktop MVP | TC-MA-01…07, 11…17, TC-N-06, TC-P-02, 03 on desktop, TC-P-03 on LAB-Pi3, LAB-Pi4 and a phone (go/no-go of WP-2.4), TC-PR-21, 22, TC-IS-01, 02, 05…07, TC-PO-04, 06, 18, TC-SE-12, 13 and TC-UP-27, 29 on desktop, TC-SO-04…06, TC-KI-09, TC-DS-08, TC-PK-01 |
| M2.3 Android MVP | TC-SE-02…05, TC-SE-08…10, 12, 13, TC-PR-* (TC-PR-17 at M2.4, with the session statistics of WP-2.13; TC-PR-18 with WP-4.6), TC-PO-07, 08, 21, TC-SO-01, 02, 07, 08, 10, 11, TC-UP-09, 10, 13, 27…29, TC-DS-*, TC-P-01…03 on phone, TC-ED-13 (TC-ED-01/02 from M3.2, ADR-0012); TC-SE-02, 03, 08, 10, 12 and TC-SO-07 also on LAB-Phone-C |
| M2.4 Release 1.0 (Android, Free build; ADR-0012) | TC-PR-17, TC-ST-03…07, 09…11, TC-IS-03, 04, TC-MA-08…10, TC-AL-*, TC-SE-07, TC-SO-03, TC-SO-09, TC-P-04, TC-F-01, TC-F-02, TC-F-05…09, TC-UP-11 (while ttnmapper.org is offered), TC-UP-18, TC-UP-19, TC-UP-22, TC-CX-* on Android, full regression of the Free build, TC-F-01 and TC-CX also on LAB-Phone-C, TGT-01 (Android) and TGT-03 review, TGT-06 |
| M3.1 Kiosk (release 1.1) | TC-KI-*, TC-SE-06, TC-ST-08, TC-PK-02, TC-F-03, TC-PO-19, TC-P-01/03 on Pi, TC-P-04 on LAB-Pi3, TGT-01 for the desktop, regression of the desktop and Pi builds |
| M3.2 Android Auto, editions and support (release 1.2) | TC-CA-*, TC-F-04, TC-ED-*, TC-SU-*, TC-UP-12 (needs the Paid edition), full regression on both editions |
| M3.3 | *Withdrawn 2026-12-20* (ADR-0012): its criteria moved to M2.4, M3.1 and M3.2 |
| WP-4.6 Proxy (phase 4) | TC-PR-18, TC-IN-17…19 against the stub proxy; TC-F-08 over a proxy |

## 12. Risks to testing

| Risk | Mitigation |
|---|---|
| ttnmapper.org processing delay makes TC-UP-11 slow | Evaluate after 24 h; use `success:true` as the immediate criterion |
| No real Android Auto head unit available | DHU covers most; borrow a unit for TC-F-04 before release 1.2 |
| Flaky broker tests | A broker in the tests at a free port of its own; Mosquitto is waited for until it answers; no retries of a test |
| Battery test variance | Same device, same route, three runs, median |
| Fixture privacy (device ids, positions) | Fixtures anonymised (ids replaced, positions shifted) before commit |
