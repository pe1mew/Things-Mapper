# 07 — Implementation plan

Status: **Draft**

| Rev | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-09-11 | R. Welling (with Claude) | First complete version |
| 0.2 | 2026-10-24 | R. Welling (with Claude) | Project renamed to Things Mapper; editions (ADR-0007): WP-2.16, WP-3.7, Paid-only Android Auto, release channels per edition, risks R-9…R-12 |
| 0.3 | 2026-10-24 | R. Welling (with Claude) | Sponsor catalogue is the only ad source (OP-7); licence route L-A (OP-8); no ad consent |
| 0.4 | 2026-10-24 | R. Welling (with Claude) | Free start screen; cost awareness and voluntary support (ADR-0008); budget per milestone |
| 0.5 | 2026-10-25 | R. Welling (with Claude) | Linux fixes in WP-2.11 and WP-3.1: `.deb` built in `debian:12` with install tests, kiosk unit started by the session, settings with atomic writes, provisioning-file precedence, secret-file owner/mode check |
| 0.6 | 2026-10-25 | R. Welling (with Claude) | ADR-0009: WP-2.1 sets up the library build `lib/` and the shell build `app/`, `lib.yml` with an iOS simulator job, `app.yml`; M2.1 exit adds TC-LB |
| 0.7 | 2026-10-25 | R. Welling (with Claude) | WP-2.1 also carries the early packaging check (bare desktop window as `.deb`, x86_64 and arm64, TC-PK-01/02) and the iOS skeleton of ADR-0010 (`app/ios-kit`, XcodeGen project, macOS CI job, TC-IO-01/02); WP-2.1 size L; WP-2.11, WP-3.1 and WP-4.1 build on them; risk R-15 |
| 0.8 | 2026-12-19 | R. Welling (with Claude) | Permission of TTN Mapper's author recorded: OP-1 partly settled, new OP-12, R-2 and R-9 updated, entry criterion 3; unique installation id (REQ-C-012) in WP-2.5, WP-2.12, WP-2.16, WP-3.1 |
| 0.9 | 2026-12-19 | R. Welling (with Claude) | WP-2.8 implements the `/android/v4` contract (doc 09) with conformance test TC-UP-15 |
| 0.10 | 2026-12-20 | R. Welling (with Claude) | WP-4.1: App Store distribution relies on the additional permission (b) in license.md (OP-8 decided), no longer an open licence route |
| 0.11 | 2026-12-20 | R. Welling (with Claude) | WP-2.8 adds the on-device upload check (FDS-10.5, REQ-F-089, TC-UP-16) |
| 0.12 | 2026-12-20 | R. Welling (with Claude) | WP-2.8 adds the custom-endpoint override of the upload check (REQ-NF-007) |
| 0.13 | 2026-12-20 | R. Welling (with Claude) | WP-3.1 provisions the custom endpoint and its upload-check override (REQ-NF-007) |
| 0.14 | 2026-12-20 | R. Welling (with Claude) | From the GUI walkthrough (01 §9): WP-2.4 compact gateway markers (REQ-F-168/169), WP-2.10 `SecretField` (REQ-F-170/171), WP-2.12 TC-SE-08/09, WP-2.13 TC-ST-11 |
| 0.15 | 2026-12-20 | R. Welling (with Claude) | New risk R-16: ttnmapper.org closes or stays unavailable (OP-1) |
| 0.16 | 2026-12-20 | R. Welling (with Claude) | WP-2.8 adds the pause of a target whose endpoint is not found (REQ-F-172, TC-UP-17); R-16: the alternatives verified |
| 0.17 | 2026-12-20 | R. Welling (with Claude) | ADR-0012: release 1.0 is the Free build on Android at M2.4 (new WP-2.18); M3.1 is release 1.1 (supported desktop and Pi), M3.2 release 1.2 (Android Auto, editions, support; WP-2.16, 2.17, 3.7 moved there), M3.3 withdrawn; upload gate before WP-2.8; WP-2.8, 2.15, 3.5, 3.6, R-2, sequencing, release strategy and budget follow |
| 0.18 | 2026-12-20 | R. Welling (with Claude) | Mac and iPhone bought second-hand, Apple Developer Program enrolled (doc 08 I-11…I-13; OP-11 settled): phase 4 row, WP-4.1, R-14, R-15 (likelihood L), budget §9 |
| 0.19 | 2026-12-20 | R. Welling (with Claude) | WP-2.8 adds the success rule (REQ-F-174, TC-UP-20) |
| 0.20 | 2026-12-20 | R. Welling (with Claude) | WP-2.8: the pause also on 401/403 (REQ-F-172, TC-UP-21) |
| 0.21 | 2026-12-20 | R. Welling (with Claude) | ADR-0011 accepted: WP-2.11 and WP-2.12 add linking by the pasted key, the paste helper, the devices heard and profile transfer with the key (REQ-F-006, 175, 176; TC-PR-14…16) |
| 0.22 | 2026-12-20 | R. Welling (with Claude) | ADR-0014: WP-2.1 builds the interface-module plugin and check, WP-2.3 the format building blocks, WP-2.6 bindings, WP-2.7 the MQTT sources and the unconnected node, WP-2.8 the target modules; WP-4.3 covers REQ-F-178; new WP-4.5 radio node on the Pi |
| 0.23 | 2026-12-20 | R. Welling (with Claude) | Position at the reception time and live view (REQ-F-179…182): WP-2.2, WP-2.4, WP-2.5, WP-2.6, WP-2.10 and WP-2.15 take them on, with TC-PO-10…14, TC-MA-15, TC-IS-06 and TC-F-08 |
| 0.24 | 2026-12-20 | R. Welling (with Claude) | WP-2.13: the GeoJSON exporter includes the optional session track (REQ-F-182) |
| 0.25 | 2026-12-21 | R. Welling (with Claude) | Nodes of an application (REQ-F-183): WP-2.12 help sheet and one-time banner, WP-2.13 devices heard in the statistics |
| 0.26 | 2026-12-22 | R. Welling (with Claude) | ADR-0013 accepted: new WP-4.6 proxy profile and link (app side), after release 1.0 and the proxy's contract version 1; phase 4 milestone |
| 0.27 | 2026-12-22 | R. Welling (with Claude) | Consistency review: TC-PR-17 and the banner of FDS-1.7 move from WP-2.12 to WP-2.13 (M2.4), which builds `DevicesHeard`; WP-4.6 notes that the proxy is on hold |
| 0.28 | 2026-12-22 | R. Welling (with Claude) | WP-2.12: TC-SO-07 and TC-SO-08 (onboarding: permission answers, interruption) |
| 0.29 | 2026-12-22 | R. Welling (with Claude) | WP-2.12: *Nodes heard* (GUI-OP-10) |
| 0.30 | 2026-12-22 | R. Welling (with Claude) | New WP-4.7 controlled node (ADR-0015, *Proposed*); WP-4.5 waits for its trial |
| 0.31 | 2026-12-22 | R. Welling (with Claude) | ADR-0015 accepted: WP-4.5 and WP-4.7 |
| 0.32 | 2026-12-22 | R. Welling (with Claude) | About page (SCR-11) in WP-2.11 and WP-2.12, complete in WP-2.18 (TC-SO-09); layers sheet in WP-2.11 (TC-MA-16); TC-MA-09/10 in WP-2.14, where their parts are built; REQ-C-014 in WP-2.8 (TC-UP-23/24) and WP-2.18 (TC-UP-22), R-16; upload gate: the custom endpoint is built |
| 0.33 | 2026-12-22 | R. Welling (with Claude) | Position per node (REQ-F-190, REQ-F-191) in WP-2.2, 2.3, 2.6, 2.11, 2.12, 2.13 and 2.15 |
| 0.34 | 2026-12-22 | R. Welling (with Claude) | Design review of 2026-12-22 ([review](reviews/2026-12-22-design-review.md)): every test case and every *Must* requirement has a work package; desktop parity in release 1.1; upload gate names the switch, not the whole of REQ-F-086; `target-ttnmapper-chirpstack` built with WP-2.8; replay tool apart from the app (REQ-C-015); kiosk settings sheet, touch keyboard and shut down in WP-3.1; start from the car first in WP-3.3; Google Play's closed test (WP-2.18, §6); entry criteria 1 and 3 done, 4 updated (§8); purchases: Google Play paid, Pi 4 and GPS tracker available (§9) |
| 0.35 | 2026-12-22 | R. Welling (with Claude) | Entry criterion 5 done: ruleset on `main`, Dependabot on (§8); the rest of it in WP-2.1; WP-3.3 proves the start with a locked phone first |
| 0.36 | 2026-12-22 | R. Welling (with Claude) | Entry criteria 4 and 7 done: accounts and hardware available, only the icon direction is left (§8); purchases reduced to the Touch Display 2 and, if wanted, a bench supply (§9); R-6 lower, new R-17 (daily test phones run Android 10); WP-3.1 guide: GPS on the serial port |
| 0.37 | 2026-12-22 | R. Welling (with Claude) | The Touch Display 2 is available: no purchase left but an optional bench supply (§9, R-6) |
| 0.38 | 2026-12-22 | R. Welling (with Claude) | WP-2.4, R-1: the spike measures the Raspberry Pi 4 with each display (REQ-NF-003) |
| 0.39 | 2026-12-22 | R. Welling (with Claude) | App icon chosen: entry criterion 2 done, so all criteria of §8 are met; icons in WP-2.1 and WP-2.12 (TC-SO-11) |
| 0.40 | 2026-12-22 | R. Welling (with Claude) | ADR-0016: WP-4.5 without a radio driver in the app, WP-4.7 writes the contract of the node interface first (TC-LB-08); WP-2.1 keeps LoRaWAN stacks and radio drivers out of the build (REQ-NF-048) |
| 0.41 | 2026-12-22 | R. Welling (with Claude) | Raspberry Pi 3B supported: measured in WP-2.1 and WP-2.4, field test in WP-3.2, new R-18, no newer model as the way out of R-1; WP-2.11 and WP-2.12 build the position sources as modules, no gpsd; WP-2.9 in a build of its own; purchase of a USB receiver at M3.1 |
| 0.42 | 2026-12-22 | R. Welling (with Claude) | The contract of the node interface is written (document 11): WP-4.5, WP-4.7 with TC-LB-09 |
| 0.43 | 2026-12-23 | R. Welling (with Claude) | WP-2.1: `node-unconnected` exists as the first interface module; WP-2.7 completes it |
| 0.44 | 2026-12-23 | R. Welling (with Claude) | TC-PO-11 moved from WP-2.2 to WP-2.3 (it needs the fixtures); the ports of nodes and forms come with the work packages that use them |
| 0.45 | 2026-12-23 | R. Welling (with Claude) | WP-2.3 names TC-PR-01…03 and TC-PR-13; TC-IN-06 through the pipeline comes with WP-2.6 |
| 0.46 | 2026-12-23 | R. Welling (with Claude) | WP-2.4 measured on both Raspberry Pis; WP-3.1 without the layout for 720×1280; R-1 and R-18 updated |
| 0.47 | 2026-12-23 | R. Welling (with Claude) | WP-2.4 measured on the phone and both Raspberry Pis: go for the own renderer (ADR-0003), R-1 closed |
| 0.48 | 2026-12-23 | R. Welling (with Claude) | New WP-4.8: the power supply of the kiosk (REQ-F-192) |
| 0.49 | 2026-12-23 | R. Welling (with Claude) | WP-4.5 and WP-4.7 after the review of document 11: interface version 0.2, REQ-F-193…195, LoStik behind a node program; WP-2.11: two levels of detail once accepted (REQ-F-197) |
| 0.50 | 2026-12-23 | R. Welling (with Claude) | WP-2.11 and WP-2.12 build the settings in two levels of detail (REQ-F-197, accepted) |
| 0.51 | 2026-12-23 | R. Welling (with Claude) | WP-2.3 covers REQ-F-198 (powers as reported); the adapters already do so |
| 0.52 | 2026-12-23 | R. Welling (with Claude) | WP-2.10 and WP-3.1: day and night, on the kiosk by the sun (REQ-NF-031, TC-KI-12) |
| 0.53 | 2026-12-23 | R. Welling (with Claude) | New WP-4.9: dimming of the kiosk at night (REQ-F-199) |
| 0.54 | 2026-12-23 | R. Welling (with Claude) | §9: PiUPS+ (I-17) and LoStik (I-18) are available |
| 0.55 | 2026-12-23 | R. Welling (with Claude) | WP-4.9: the display of the Raspberry Pi 3B can be dimmed, tried |
| 0.56 | 2026-12-23 | R. Welling (with Claude) | WP-3.1: TC-KI-14 and the group `input` |
| 0.57 | 2026-12-24 | R. Welling (with Claude) | WP-2.4: TC-MA-18 |
| 0.58 | 2026-12-24 | R. Welling (with Claude) | WP-2.4: the map in the direction of travel (REQ-F-200, TC-MA-19) |
| 0.59 | 2026-12-24 | R. Welling (with Claude) | WP-2.11 builds `position-serial` against document 13, with TC-PO-20; WP-2.12: height above sea level |
| 0.60 | 2026-12-24 | R. Welling (with Claude) | WP-2.11: the open point on the height of the L80 is settled (document 13 §9) |
| 0.61 | 2026-12-24 | R. Welling (with Claude) | WP-2.10: controls clear of the buttons of the system (TC-MA-20) |
| 0.62 | 2026-12-24 | R. Welling (with Claude) | WP-4.7: node interface 0.3 and REQ-F-201 |
| 0.63 | 2026-12-24 | R. Welling (with Claude) | WP-2.8: TC-SE-11 again, with real requests |
| 0.64 | 2026-12-24 | R. Welling (with Claude) | WP-2.7: `ReconnectingLink` and `MqttTransport` instead of `MqttLink`, Mosquitto without a container |
| 0.65 | 2026-12-24 | R. Welling (with Claude) | Upload gate: the endpoint of ttnmapper.org answers again (2026-12-24), so WP-2.8 builds that target; WP-2.8: `golden.py`, connectivity as built |
| 0.66 | 2026-12-24 | R. Welling (with Claude) | WP-2.9 is built; the serial half of TC-RT-02 moves to WP-2.11 |
| 0.67 | 2026-12-24 | R. Welling (with Claude) | WP-2.10 is built. TC-IS-07, TC-SO-05 and the rest of TC-MA-20 need whole screens and are done in WP-2.11 and WP-2.12 |
| 0.68 | 2026-12-25 | R. Welling (with Claude) | WP-2.11 has begun: `position-serial` and the fixed position are built (TC-PO-06, TC-PO-20, TC-RT-02). WP-2.4: the real drive is done, 10 degrees stay |
| 0.69 | 2026-12-25 | R. Welling (with Claude) | WP-2.11: folders, settings, secrets, provisioning file and log of the desktop are built (not yet wired into the app) |
| 0.70 | 2026-12-25 | R. Welling (with Claude) | WP-2.11: the desktop application is wired together: it opens its files, starts and stops sessions and ends in order (TC-SO-13, TC-SE-12). The screens are next |
| 0.71 | 2026-12-25 | R. Welling (with Claude) | WP-2.11: the map screen with the layers sheet is built for phone, desktop and kiosk, and shows the running session (TC-MA-06). The drive view, profiles, settings, About and diagnostics are next |
| 0.72 | 2026-12-25 | R. Welling (with Claude) | WP-2.11: the drive view is built (SCR-03, TC-IS-05), dark at night on every platform. Profiles, settings, About and diagnostics are next; WP-2.12 gives the bars of the system the same look |
| 0.73 | 2026-12-25 | R. Welling (with Claude) | WP-2.11: the list of profiles and the editor are built (SCR-07, SCR-08), with the pasted key, the connection test with *Nodes heard*, and the sheets. Next: transfer of profiles with file and QR code and a certificate authority from a file, then settings, About and diagnostics. WP-2.12 needs `adjustResize` |
| 0.74 | 2026-12-25 | R. Welling (with Claude) | WP-2.11: profiles go to and from a file, show as a QR code and take a certificate authority from a file (REQ-F-006). Next: settings, About and diagnostics. WP-2.12 brings the scanner and the file dialogs of Android (`UserFiles`), WP-3.1 the USB stick |
| 0.75 | 2026-12-25 | R. Welling (with Claude) | WP-2.11: the settings are built (SCR-09) in two levels of detail, with the form for the position source and the own map (REQ-F-030, 034, 061, 069, 086, 197). Next: About, diagnostics, the other banners and the summary after *Stop*. WP-2.13 brings *Storage* and *Delete all data*, WP-2.14 the alerts |
| 0.76 | 2026-12-25 | R. Welling (with Claude) | WP-2.11: the banners of SCR-13 with their buttons and the summary after *Stop* with *Upload again* are built (REQ-F-082, 091, 190). Next: About and diagnostics, with the *Details* of the banners. WP-2.12 brings *Allow location*, WP-2.13 *Open session* and the banner on the database size |
| 0.77 | 2026-12-25 | R. Welling (with Claude) | WP-2.11: About (SCR-11) and Diagnostics (SCR-10) with the bug report are built (REQ-F-101, 110, 111, 112), and with them the fourth step, the screens. Next: the fifth step, packages and measuring. WP-2.18 brings *User guide* and the generated notices, WP-3.1 the bug report on a USB stick |
| 0.78 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fifth step begun: the packages have the whole application and pass their install tests; the start is measured on both Pis and shortened. Still to measure: latency (TC-P-02), memory with 50 000 measurements (TC-P-04), the frame rate in the whole app (TC-P-03), the first start after booting |
| 0.79 | 2026-12-26 | R. Welling (with Claude) | WP-2.11: the track of the session on the map is built (REQ-F-202, TC-MA-21); fifth step: response time and memory are measured on both Pis |
| 0.80 | 2026-12-26 | R. Welling (with Claude) | WP-2.12 has begun: its first step is built, and what follows in which order |
| 0.81 | 2026-12-26 | R. Welling (with Claude) | WP-2.12: onboarding and QR scanner are built |
| 0.82 | 2026-12-26 | R. Welling (with Claude) | WP-2.12: third step built, the variants `foss` and `play` with `position-fused` |
| 0.83 | 2026-12-26 | R. Welling (with Claude) | WP-2.12: fourth step built, the sound and the vibration for a packet; the picker, the sounds of the alerts and the desktop stay in WP-2.14 |
| 0.84 | 2026-12-26 | R. Welling (with Claude) | WP-2.12: fifth step built, keep screen on for the phone; the desktop stays in WP-2.14 |
| 0.85 | 2026-12-27 | R. Welling (with Claude) | WP-2.12: sixth step built, the share sheet for profiles and the bug report; the exports follow in WP-2.13 |
| 0.86 | 2026-12-27 | R. Welling (with Claude) | WP-2.12: seventh step built, the approximate position from the mobile network |

Related: [02 Requirements](02-requirements.md), [05 TDS](05-tds.md)
(what is built), [06 Test plan](06-test-plan.md) (exit criteria per
milestone), [changelog](../changelog.md).

---

## 1. Approach

- **Core first, vertical slices second.** The platform-independent core with
  its tests and the replay tool come first, so that every later slice
  (desktop, phone, kiosk, car) is a thin shell over verified behaviour and
  can be demonstrated with replayed sessions before any hardware is
  involved.
- **Desktop before phone.** The desktop shell is the fastest feedback loop
  (no emulator, no signing) and is needed anyway for the Pi; the map
  renderer spike happens there.
- **Parity, then new ground.** Phase 2 ends with feature parity with TTN
  Mapper v3 on Android (TGT-01) and with release 1.0: the Free build on
  Android as a standalone survey tool, without money features
  ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md)). Phase 3 adds what
  the original never had: the Pi kiosk together with the supported desktop
  build, for which TGT-01 is then checked (release 1.1), and Android Auto
  with the Paid edition and the money features of ADR-0007 and ADR-0008
  (release 1.2).
- **Every platform from the first build.** WP-2.1 already packages a bare
  desktop window as `.deb` for x86_64 and arm64 and builds a skeleton iOS
  app in CI, so packaging problems show up in week one and phase 4 starts
  from a working Xcode project (ADR-0010).
- **Small releases.** Every milestone produces installable artefacts
  (GitHub pre-release); the Play internal track starts at M2.3.
- **AI-assisted, human-verified.** Development continues with Claude under
  the maintainer's supervision; the test plan, the review checklists and the
  field protocol are the verification, not the generator's confidence.

### Definition of done (per work package)
Code merged to `main` with green CI; tests of the package's test cases
implemented and passing; traceability matrix updated; documentation
(developer notes, user docs where applicable) updated; changelog entry;
no new High defects.

## 2. Phases and milestones

| Milestone | Content | Exit (test plan §11) | Artefacts |
|---|---|---|---|
| **Phase 1 — Design** (done with this repository state) | Evaluation, requirements, FDS, GUI, TDS, test plan, this plan, ADRs | design review checklist: [review of 2026-12-22](reviews/2026-12-22-design-review.md), corrections in 01–09 | `design/` |
| **M2.1 Foundation** | Repository/build/CI with the early packaging check and the iOS skeleton, core domain and ports, adapters with fixtures, pipeline, SQLDelight store and outbox, upload worker against stub, replay tool | U/I suites, TC-LB, TC-PK-01/02, TC-IO-01/02, coverage gate | `core`, `data`, `net` libraries (build `lib/`); `thingsmapper-replay`; CI artefacts: bare-window `.deb` (amd64, arm64), iOS simulator build |
| **M2.2 Desktop MVP** | Map renderer spike and go/no-go, desktop shell with map, indicators, session control, the receiver on a serial port or USB and the fixed position, profiles editor, TLS MQTT | TC-MA, TC-P-02/03 desktop, TC-PK-01 | `thingsmapper_0.1.0_amd64.deb` (pre-release) |
| **M2.3 Android MVP** | Android shell: onboarding, profiles, foreground service, map, drive view, upload with consent, secure store, diagnostics | TC-SE, TC-PR (without TC-PR-17 and 18), TC-SO, TC-DS | APK 0.2.0 (`freeFoss`), Play internal track for the Free build (the Paid edition from M3.2, ADR-0012) |
| **M2.4 Release 1.0 — survey tool on Android** | Sessions, exports (CSV/GeoJSON), statistics, alerts/sounds, legacy import, Dutch translation, field tests and closed beta, release of the Free build without money features (WP-2.18); uploads to the custom endpoint, and to ttnmapper.org as decided at the upload gate ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md)) | TC-PR-17, TC-F-01/02/05/06, TGT-01/03, TGT-06 | 1.0.0 APK: Google Play (`freePlay`), GitHub (`freeFoss`), F-Droid if OP-9 says yes; the desktop `.deb` stays a pre-release |
| **M3.1 Raspberry Pi kiosk — release 1.1** | Kiosk layouts, touch keyboard, settings sheet with *Sessions*, *Exit* and *Shut down*, provisioning file, systemd, arm64 packaging, Pi field test; the desktop and Pi `.deb` become supported releases (WP-3.5, 3.6) | TC-KI, TC-PK-02, TC-F-03, TGT-04, TGT-01 for the desktop | `thingsmapper_1.1.0_amd64.deb`, `thingsmapper_1.1.0_arm64.deb`, Pi guide |
| **M3.2 Android Auto and editions — release 1.2** | Car App service, map template, profiles list, IoT fallback, DHU and head-unit tests, Play car review; editions and sponsor ad slot (WP-2.16), cost awareness and support (WP-2.17), store publishing with payments profile and trader declaration (WP-3.7) | TC-CA, TC-F-04, TC-ED, TC-SU, TGT-05 | 1.2.0: Paid edition with Android Auto; Free edition with sponsor slot and start screen |
| **M3.3** | *Withdrawn 2026-12-20* ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md)): release 1.0 moved to M2.4; hardening, store publishing and the further channels moved to M3.1 (release 1.1) and M3.2 (release 1.2) | — | — |
| **Phase 4 (later)** | Apple hardware and Developer Program in place since 2026-12-20 (OP-11, doc 08), iOS shell with Free and Paid editions (Compose Multiplatform or SwiftUI on the core), generic MQTT/JSON adapter (TGT-08), multi-device sessions, the app side of the Things Mapper proxy (WP-4.6, ADR-0013), AAOS packaging, status page | — | — |

## 3. Work packages

Effort is indicative, in person-weeks of focused work (maintainer with AI
assistance), and excludes waiting time for reviews, hardware or external
parties. Sizes: S ≈ 0.5–1 week, M ≈ 1–2, L ≈ 2–4.

### Phase 2

| WP | Title | Scope and deliverables | Depends on | Requirements | Size | Milestone |
|---|---|---|---|---|---|---|
| WP-2.1 | Repository and build | Two Gradle KTS builds per ADR-0009 — `lib/` with the library modules (targets `jvm`, `android` where an SDK is configured, `iosArm64`, `iosSimulatorArm64`) and `app/` with the shell modules, joined as a composite build (TDS §3); root wrapper, shared version catalogue and convention plugins, ktlint/detekt, ABI dumps, contract-suite scaffolding in `testing`, the convention plugin for interface modules with the generated `InstalledInterfaces` and the dependency-graph check (ADR-0014), which also refuses a LoRaWAN stack or a radio driver (REQ-NF-048), GitHub Actions `lib.yml` (Ubuntu and macOS iOS-simulator job) and `app.yml`, coverage gate, SPDX headers with the additional-permission line (license.md), PR checklist item "no upstream code copied", issue/PR templates, `.github/dependabot.yml` for GitHub Actions and both Gradle builds with grouped pull requests, the CI checks required by the ruleset on `main`, `lib/README.md` and `app/README.md`, `CLAUDE.md` for the code base; **early packaging check:** a bare `desktop` window with `--version`, `packageDeb` x86_64 and arm64 in the `debian:12` container with the install tests (`desktop.yml`, TDS-9.3), and the arm64 package once on the Raspberry Pi 3B to measure memory and start time (OP-6, R-18); the icons of all shells made from `app-icon-master.svg` (04 §2.5); **iOS skeleton** per ADR-0010: `app/ios-kit`, XcodeGen project `app/ios/` with Free and Paid targets, `Local.xcconfig.example`, `app/ios/README.md`, macOS job in `app.yml`; TC-LB-01, 02, 04, 05, 06, TC-PK-01/02, TC-IO-01/02 | — | REQ-NF-040…042, REQ-NF-045, 046, 048, REQ-P-005, 010, REQ-C-001, REQ-C-008 | L | M2.1 |
| WP-2.2 | Core domain, ports, rules | Domain model, value classes, ports, `Level`/`LevelClass`, gateway validation, normalisation, freshness, fix selection, position at the reception time (interpolation, projection, delivery delay), position mode per node (FDS-4.6), the port for upload targets (TDS-4.2); unit tests TC-RU-01…07, 09, TC-PO-01…03, TC-PO-10, TC-PO-13 | WP-2.1 | REQ-F-040…047, REQ-F-031…033, 179, 190 | M | M2.1 |
| WP-2.3 | Protocol adapters and fixtures | `TtsV3Adapter` and `ChirpStackV4Adapter` in the building blocks `format-tts` and `format-chirpstack` (ADR-0014), Packet Broker rules, network id of ChirpStack from the profile's network name (REQ-F-024), adapter registry, position in the decoded payload (`PayloadPosition`, FDS §3.2.3), `ProfileFieldSpec`; fixtures FIX-TTS/CS4/CS3/BAD recorded and anonymised, FIX-POS; TC-IN-01…08 (TC-IN-06 through the pipeline with WP-2.6), TC-PO-11, TC-PO-15, TC-PR-01…03, TC-PR-13 | WP-2.2, NS-TTS/NS-CS4 access | REQ-F-020…024, REQ-F-008, 190, 198 | L | M2.1 |
| WP-2.4 | **Map renderer spike** | Projection, tile set, `DrawTarget`, tile cache, point/line/marker layers (compact gateway symbols below the points, spread or grouped when they overlap; TC-MA-12/13), live view (ring of the newest point, late points dashed, provisional points updated in place with their lines; TC-MA-15), rings for Packet Broker only, points of earlier sessions (their choice on the map comes with WP-2.14), Compose `MapView`; benchmark scene (20 k points/lines, with all these looks) on desktop, on the Pi 3B and the Pi 4 at 800×480 and on the phone (TC-P-03; *2026-12-23:* all meet REQ-NF-003); **go/no-go on ADR-0003** (*go, 2026-12-23*); TC-MA-01…04, TC-MA-11, TC-MA-18, TC-MA-19, TC-N-06 | WP-2.1 | REQ-F-060…064, 168, 169, 180, 181, 200, REQ-NF-003, 006 | L | M2.2 |
| WP-2.5 | Storage and outbox | SQLDelight schema within SQLite 3.18, drivers, one writer, repositories, transactional `storeUplink`, outbox queries, migrations framework, settings store, installation id store with machine fingerprint (TDS-5.5), session track (`fix` table, FDS-4.5), the start-up step for interrupted sessions and rows under way (`SessionRecovery`, FDS-2.5); secret store port with the file store and the Secret Service of Linux in WP-2.11; TC-ST-01, 02, 12, TC-UP-25, TC-LB-03, TC-UP-04, TC-UP-14, TC-RU-08 | WP-2.2 | REQ-F-050, 056, 182, REQ-NF-010, 013, REQ-C-012 | M | M2.1 |
| WP-2.6 | Pipeline and session controller | Bounded actor, dedupe (optional), geo-tagging at the reception time with settling of provisional positions (`GeoTagger`, `TrackStore`), nodes that send their own position and sessions without the app's position (FDS-4.6), gateway registry, session state machine with the steps of *Stopping* and all causes of *Error*, bindings (binding id on every measurement, no single-instance assumption, ADR-0014), diagnostics events/counters; TC-SE-01, TC-SE-11, TC-IN-14…16, TC-P-05, TC-LB-07, TC-PO-12, TC-PO-14, TC-PO-16/17 | WP-2.2, 2.5 | REQ-F-010, 012, 043…045, 110, 179…182, 190, 191, REQ-NF-047, 050 | M | M2.1 |
| WP-2.7 | MQTT link and sources | `ReconnectingLink` in `core` on `MqttTransport` in `net` with HiveMQ, the interface modules `source-tts-mqtt`, `source-chirpstack-mqtt` and `node-unconnected` (which exists since WP-2.1, with its registration only), TLS + custom CA + the system's certificate authorities on Linux, certificate errors retried and shown, link state machine with backoff, connection test; a broker in the tests, Mosquitto in CI; TC-IN-09…13, TC-PR-06 | WP-2.6 | REQ-F-004, 025, 027, REQ-NF-011, 020 | M | M2.1 |
| WP-2.8 | Upload workers and payload | Scope set by the upload gate below (ADR-0012 D4): both targets are built. The target modules (`target-ttnmapper-tts` and `target-ttnmapper-chirpstack`, `target-custom-v3`, `target-custom-v4`; ADR-0014) and the building block `format-ingress-v4` with `IngressPayloadBuilder` and golden files (incl. equality with TTN Mapper v3 outputs), workers with retry schedule, custom endpoint, connectivity monitor without a probe host and *Wi-Fi only* (TDS-6.3), discarding at *Stop* and when an upload is switched off, *Upload again*, a switch per target and profile, stub ingress for tests, payload per the `/android/v4` contract (doc 09), on-device upload check `IngressCheck` with `WITHHELD` outbox rows and the custom-endpoint override (FDS-10.5), the success rule and the pause of a target whose endpoint is not found, answers unexpectedly, refuses access or does not answer at all (FDS-10.2), rows of a target the build does not have (FDS-10.1), the uplink-message format with headers for the custom endpoint (`UplinkMessagePayloadBuilder`, FDS-10.6); TC-UP-01…08, TC-UP-15…21, TC-UP-23, 24, 26, TC-SE-11 with real requests, TC-N-07 | WP-2.5, 2.6 | REQ-F-080…089, 172…174, REQ-C-013, REQ-C-014, REQ-NF-007, 011, 022 | M | M2.1 |
| WP-2.9 | Replay tool | Developer tool outside the applications, with a build of its own in `tools/replay/` and in no app package (REQ-C-015): `record`, `publish`, `track`, `local`; JSON-lines format; `ReplayLink`/`ReplayPositionSource` in `testing`; TC-RT-01, TC-PO-09, and of TC-RT-02 the sentences (with a serial port in WP-2.11) | WP-2.7 | REQ-F-140, REQ-C-015 | S | M2.1 |
| WP-2.10 | UI foundation | Compose Multiplatform module: theme tokens, typography, navigation, adaptive scaffolds (controls clear of the buttons of the system, TC-MA-20), resources/i18n infrastructure, indicator bar with a text for every state (the last packet with the delivery delay, TC-IS-06), session bar and banner host (TC-IS-07), light and dark theme with the text variants of 04 §2.1 and *Auto* with `isNight` (FDS-12.3), `SecretField`, view-model base; screenshot test harness; TC-IS-01, TC-SO-04, 05 | WP-2.1 | REQ-P-006, 007, REQ-NF-030, 031, REQ-F-010, 070, 102, 170, 171, 181 | M | M2.2 |
| WP-2.11 | Desktop shell | `main()`, window, wiring (TDS-10.1), provisioning file (TOML, precedence of FDS §3.7), settings store with atomic writes (TDS-5.3), the module `position-serial` (a receiver on a shield or on USB, against [document 13](13-gnss-receiver.md)), the fixed position and the form for the position source (FDS-4.1), secret store of Linux (Secret Service, else the `0600` file, TDS-5.4), XDG paths, logging with rotation, `--version`, the full application through the packaging pipeline of WP-2.1 (x86_64); screens: map with the layers sheet, drive view, profiles/editor with linking by the pasted key, paste helper the position mode of each node (FDS-4.6), *all nodes*, network name, duplicate and delete, profile export/import with the key by choice (ADR-0011), settings (subset, with the switches for uploads and their question, and in two levels of detail: `DetailLevel` for every `SettingKey` and `ProfileFieldRule`, TC-SO-12), *Upload again* and the notice of an interrupted session, About (SCR-11), diagnostics; TC-PR-01…05, TC-PR-21, 22, TC-PO-04, 06, 18, 20, TC-RT-02, TC-MA-06, 07, 14, 16, 17, 21, TC-IS-02, 05, TC-SE-12, 13, TC-UP-27, 29, TC-SO-06, 13, TC-DS-08, TC-KI-09, TC-P-02, TC-PK-01 | WP-2.4, 2.6…2.10 | REQ-P-003, REQ-F-001…003, 005…007, 012, 024, 175, 176, 190, 191, REQ-F-030, 034, 035, 060…067, 070, 072, 101, 111, 112, 197, 202, REQ-NF-002, 021, REQ-C-008, REQ-C-015 | L | M2.2 |
| WP-2.12 | Android shell | *First step built 2026-12-26: the application with the screens of WP-2.11, service, notification, permissions, `position-android`, secure store, extraction rules and R8 (TDS-9.1). Second step, the same day: the onboarding, on the desktop too, and the QR scanner. Third step, the same day: the variants `foss` and `play` with `position-fused`. Fourth step, the same day: sound and vibration for a packet. Fifth step, the same day: keep screen on. Sixth step, 2026-12-27: the share sheet, for a profile and the bug report. Seventh step, 2026-12-27: the approximate position from the mobile network, for the map only and off by default. Then: the tests by hand, Play.* Application, `MainActivity`, `MappingService`, notification with Stop and its own icon (04 §2.5), posted only on change, permissions flow (service types `location` and `connectedDevice`, the second checked with Google Play on the first upload, TDS-R-19), the modules `position-android` (`LocationManagerSource` + `GnssStatus`, height above sea level by document 13 §5) and `position-fused` (`play` only), secure store (Keystore, in `noBackupFilesDir`), extraction rules that move nothing to a new phone, packet sound and vibration, flavours `foss`/`play`, R8; screens: onboarding, map, drive, profiles/editor with linking by the pasted key, paste helper and *Nodes heard* with the help sheet *Setting up an application for mapping* (FDS-1.7), QR import with the scanner's refusal and the key by choice (ADR-0011), QR export, settings in two levels of detail (REQ-F-197), About with the licence notices, diagnostics; TC-SE-02…05, TC-SE-08…10, 12, 13, TC-PR-* (except TC-PR-17 and 18), TC-PO-07, 08, TC-SO-01, 02, 07, 08, 10…12, TC-UP-09, 10, 13, 27…29, TC-DS-*, TC-P-01, TC-LB-03 for the Keystore; Play internal track | WP-2.10, 2.11 | REQ-P-001, 008, REQ-F-006, 175, 176, 183, 190, 191, REQ-F-011, 014, 015, 090, 092, 100, 101, 111, 112, 197, REQ-NF-001, 002, 021, 060, REQ-C-012 (installation id file excluded from backup and device-to-device transfer, TC-UP-09, 13; TC-UP-12 with the Paid edition in WP-2.16) | L | M2.3 |
| WP-2.13 | Sessions, statistics, export/import | Sessions and session detail screens, statistics engine and screen (with the devices heard: `DevicesHeard`, `device_heard`, and the banner of FDS-1.7, and the distance per node, FDS-9.2), CSV/GeoJSON exporters (streamed; GeoJSON with the optional session track), SAF/share on Android, legacy CSV import, retention warning, deletion with what is lost, *Delete all data*; TC-ST-03…07, 09…11, TC-IS-03, 04, TC-PR-17, TC-P-04 | WP-2.12 | REQ-F-051…055, 065, 071, 073, 182, 183, REQ-NF-004 | M | M2.4 |
| WP-2.14 | Alerts, sounds, polish | Alert engine with its sounds, packet sound picker, packet sound on the desktop, legend with black, gateway sheet and list, earlier sessions on map, keep-screen-on on the desktop, Dutch translation, accessibility pass; TC-AL, TC-SE-07, TC-SO-03, TC-MA-08…10, TC-CX-01, 02 | WP-2.13 | REQ-F-015, 066, 073, 090, 091, REQ-NF-033, 034 | M | M2.4 |
| WP-2.15 | Field validation | Field tests TC-F-01/02/05/06/07/08/09 and TC-UP-11 (the last with a tracker that has GPS) with protocol §7, fixes, parity checklist TGT-01 (Android) and TGT-03, closed beta — as Google Play's closed test, see WP-2.18; release check of the ttnmapper.org endpoint (doc 09 obligation 8), which decides whether release 1.0 offers that target; the OP-1 coordination continues, but no release waits for it (ADR-0012) | WP-2.13, 2.14 | TGT-01…03, 07, REQ-C-002 | M | M2.4 |
| WP-2.16 | Editions and ad slot (release 1.2, ADR-0012) | Build variants `free`/`paid` × `foss`/`play`, `Edition` constant, `ads` module with `AdPolicy`, `AdSlot`, `NoAdProvider`, `SponsorAdProvider` + catalogue signing script and `gh-pages` publication, upgrade entry, `EditionTransferProvider` and Paid import, CI manifest checks (no ad code in Paid, no car service in Free, no `AD_ID` anywhere); TC-ED-01…06, 08…11, 13, 14; the transfer carries no installation id (REQ-C-012, TC-UP-12) | WP-2.12, 2.18 | REQ-F-150…161, REQ-NF-022 | M | M3.2 |
| WP-2.17 | Cost awareness and support (release 1.2, ADR-0012) | Funding file format, ledger and signing script (`tools/funding/`), `FundingRepository`; cost page (SCR-15); Free start screen (SCR-14) with `StartScreenPolicy`; yearly thank-you card (SCR-16) with `YearlyCardPolicy`; support (SCR-17): Play Billing provider in the `play` variants, GitHub Sponsors link in `foss` and desktop; *What's new* in About; release-notes template with the *Why this update* line and its CI check; TC-ED-15, TC-SU-01…04, 06…08 | WP-2.16 | REQ-F-162…167, REQ-C-011 | M | M3.2 |
| WP-2.18 | Release 1.0 on Android | The Free build as a standalone survey tool (ADR-0012 D2): full regression of `freeFoss` and `freePlay`, a session without ttnmapper.org (TC-UP-22), TC-CX on Android, Data Safety form (no ads, no tracking), privacy page, licence report and SBOM, About complete with both (TC-SO-09), reproducible `freeFoss` build, Android user documentation in `documentation/`, a Google Play listing that is not monetised (I-1); *if the developer account is a personal one created after 13 November 2023*, Google Play asks for a closed test with at least 12 testers for 14 days in a row before production: the beta of WP-2.15 is then set up as that test; staged production rollout, GitHub release, F-Droid metadata if OP-9 says yes, tag 1.0.0, announcement; no advertising code, billing, support products or cost screens (TC-ED-13, and the ad-code scan of TC-ED-02 run on the Free build) | WP-2.15 | REQ-NF-023, 024, 044, 060…062, TGT-06 | M | M2.4 |

### Upload gate (before WP-2.8)

Decided by the maintainer before WP-2.8 starts and recorded here
([ADR-0012](adr/ADR-0012-standalone-survey-tool.md) D4):

| Target | Built when | Outcome |
|---|---|---|
| ttnmapper.org (`/android/v4`) | the endpoint answers (doc 09 obligation 8; TC-UP-15 against the pinned version) | **Built** (2026-12-24): a `GET` without data on `/android/v4` and `/android/v4/` got `405`, as the published code answers it, and `404` on a path that does not exist; on 2026-12-20 every path got `404`. No upload was tried. TC-UP-15 has not run yet (06) |
| Custom endpoint with both formats (FDS-10.4, FDS-10.6) | the maintainer, or users the maintainer knows, will use it: an own receiver, or a service whose operator agreed (OP-14) | **Built** (maintainer, 2026-12-22): the app uploads to a server of the user's choice too, and this target stays when ttnmapper.org ends |
| None | neither of the above | Does not apply: the custom endpoint is built |

So WP-2.8 builds both targets. The check of the endpoint is repeated before
each release (R-16): if it does not answer then, that release ships with the
custom endpoint alone, REQ-F-080 and the switch *Contribute to ttnmapper.org*
of REQ-F-086 move to a later one, and the onboarding does not ask about
ttnmapper.org.
Whether a community service accepts the uplink-message format from Things
Mapper is not tested yet; that needs its operator's agreement (OP-14).

### Phase 3

| WP | Title | Scope and deliverables | Depends on | Requirements | Size | Milestone |
|---|---|---|---|---|---|---|
| WP-3.1 | Kiosk shell | Kiosk scaffold for 800×480, day and night by the sun (FDS-12.3), touch keyboard of the app, settings sheet with *Sessions*, *Exit* and *Shut down*, links as QR codes, export to a USB stick, watchdog, a new session after a crash and a new attempt after an error, provisioning file with secrets from file/env (owner/mode check) and the custom endpoint with its upload-check override (FDS §3.7, FDS-10.5), systemd user unit started from the session autostart, the full kiosk as arm64 `.deb` through the packaging pipeline of WP-2.1, Pi guide in `documentation/` (autologin, labwc autostart lines, X server with shared memory (TDS-9.3), the GPS of a shield on the serial port of the GPIO header with the serial console switched off, a receiver on USB, the groups `dialout` and `input`, secret-file ownership, preparing an image for cloning without sharing the installation id, TDS-R-14); TC-KI-01…04, TC-KI-08, TC-KI-10, TC-KI-12, TC-KI-14, TC-PO-19, TC-SE-06, TC-ST-08, TC-PK-02 | WP-2.11, 2.15 | REQ-P-004, REQ-F-013, 130, 131, 134, REQ-NF-012, REQ-NF-007, REQ-NF-031, REQ-C-008, REQ-C-012 | L | M3.1 |
| WP-3.2 | Kiosk resilience and Pi field test | Connectivity toggling, cache behaviour, unsynced-clock flag, optional status page, 4 h drive test TC-F-03, TC-KI-05…07, performance TC-P-01…03 on the Pi 4 and, with TC-P-04, on the Pi 3B (OP-6) | WP-3.1 | REQ-F-132, 133, 135, TGT-04 | M | M3.1 |
| WP-3.3 | Android Auto (Paid edition) | First step: prove that a session starts from the car while the phone is locked (TC-CA-07, FDS-14.2). Then the Car App service in the `paid` source set, `MapCarScreen` with `SurfaceCallback` renderer, profiles list with the sound switch, permissions for the map template and its surface, fallback grid/list behind build flag, host validator, DHU tests TC-CA-01…04/06, car location source; Play "Android Auto" review submission (OP-3) | WP-2.12, 2.4 | REQ-P-002, REQ-F-120…123 | L | M3.2 |
| WP-3.4 | Car field test and quality checklist | Real head unit test TC-F-04, checklist TC-CA-05, night mode, fixes | WP-3.3 | REQ-NF-032, TGT-05 | S | M3.2 |
| WP-3.5 | Hardening and compliance (releases 1.1 and 1.2) | As WP-2.18, for the desktop and Pi builds (1.1, with TGT-01 for the desktop) and for both editions with Android Auto (1.2): full regression, TC-CX, Data Safety forms, privacy page, licence report and SBOM, reproducible `foss` builds, crash-free monitoring without third-party SDK (Play vitals only), documentation set (`documentation/`) | WP-3.2 (1.1); WP-3.4, 2.17 (1.2) | REQ-NF-023, 024, 044, 060…062, TGT-06 | M | M3.1, M3.2 |
| WP-3.6 | Releases 1.1 and 1.2 | 1.1: tag, signed desktop and Pi `.deb` as supported releases on GitHub; 1.2: Paid edition with Android Auto on Google Play (staged), update of the Free edition with sponsor slot and start screen, whose notes say so, F-Droid metadata update; announcements | WP-3.5; WP-3.7 (1.2) | — | S | M3.1, M3.2 |
| WP-3.7 | Store publishing and compliance | Google Play payments profile, EU DSA trader declaration, the Paid listing beside the Free listing of release 1.0 (shared app-signing key), the Free listing switched to monetised, "contains ads" and Data Safety per edition, Android Auto review for the Paid app, Paid price €6 and edition names, supporter (€5/year) and tip (€2/€5/€10) products in both listings, GitHub Sponsors profile and `.github/FUNDING.yml`, sponsor catalogue go-live with the *Become a sponsor* page, first funding data publication; TC-ED-12, TC-SU-05, 09, 10 | WP-2.16, 2.17, 3.5 | REQ-C-010, REQ-NF-060, REQ-NF-064, TGT-09 | S | M3.2 |

### Phase 4 (not planned in detail)

| WP | Title | Note |
|---|---|---|
| WP-4.1 | iOS shell | Starts from the skeleton of ADR-0010 (`app/ios-kit`, XcodeGen project `app/ios/`, Free and Paid targets), which CI has built and tested since WP-2.1, and from libraries tested on the iOS simulator (ADR-0009); run TC-IO-03 on the Mac (available since 2026-12-20, so it can run earlier); choose a Compose Multiplatform or a SwiftUI UI; decide how flows and `suspend` functions reach Swift (wrappers in `ios-kit` or Kotlin Swift export); needs Darwin HTTP engine, an MQTT implementation (CocoaMQTT via expect/actual or a pure-Kotlin client), Core Location source, `CoreGraphicsDrawTarget`; uses the Mac and the iPhone XR of doc 08 (I-11, I-12; the XR runs iOS 18 at most, newer versions in the simulator) and the Apple Developer Program (I-13, enrolled 2026-12-20) for App Groups, TestFlight and the App Store; Free and Paid editions per REQ-P-009 and REQ-NF-063 (App Group import, sponsor ads from common code); App Store distribution relies on additional permission (b) in license.md (route L-A, ADR-0007 D5) |
| WP-4.2 | Generic MQTT/JSON adapter | Proves TGT-08 |
| WP-4.3 | Multi-device sessions and device colouring | REQ-F-005 extension; several nodes, each with its own network source and upload targets (REQ-F-178, ADR-0014) |
| WP-4.4 | Android Automotive OS packaging | Same car module, AAOS target and Play AAOS review |
| WP-4.5 | Radio node on the Pi | After the trial of WP-4.7 (ADR-0015 D10). Settle the rest of OP-16; `node-socket` (TDS-3.28) and a node program on the Pi behind the node interface ([document 11](11-node-interface.md), TDS-6.4). The program lives outside this repository and chooses its stack; a second program on another stack proves the independence: the one in front of the LoStik (RN2483). FDS, GUI and test cases; REQ-F-177 |
| WP-4.6 | Proxy profile and link (app side) | ADR-0013: `proxy-client` (TDS-3.26), `source-tts-proxy` and `source-chirpstack-proxy` (TDS-3.18/3.19), the proxy profile and its connection test (FDS-1.8), long polling and catch-up (FDS-3.6), doc 10 pinning the proxy's contract version 1; TC-PR-18, TC-IN-17…19, TC-F-08 over a proxy; REQ-F-184, 185. Starts when the proxy repository has released its contract version 1, after release 1.0. *On hold (maintainer, 2026-12-22):* the proxy has lower priority; not continued until the maintainer asks |
| WP-4.7 | Controlled node | [ADR-0015](adr/ADR-0015-controlled-node.md) (OP-17), REQ-F-186…189, REQ-F-193…196, REQ-F-201. (1) Trial without app code: a node program on the Pi logs what it sends, compared with what the network heard; go/no-go. (2) `node-link` with a scripted test node against the contract of the node interface ([document 11](11-node-interface.md), version 0.3; TC-LB-08, TC-LB-09, REQ-NF-048), which becomes version 1.0 when two node programs on different stacks have passed; then WP-4.5, or firmware in a repository of its own with `node-usb`; its board is still to be chosen, not the LoStik. (3) `node-ble` on the phones. FDS, GUI, TDS and test cases before step 2 |
| WP-4.8 | Power supply of the kiosk | `power-status` (TDS-3.33) and the port `PowerSource`, battery symbol and banner (FDS-15.4), against [document 12](12-power-status.md); TC-KI-11; REQ-F-192. Starts when the UPS of the kiosk repository has run on its battery |
| WP-4.9 | Dimming of the kiosk at night | Setting, brightness through logind (FDS-15.5, TDS-9.3); TC-KI-13; REQ-F-199. Needs WP-3.1. The display of the Pi 3B follows `SetBrightness`: tried on 2026-12-23 (TDS-9.3) |

## 4. Sequencing

```mermaid
gantt
    title Things Mapper — indicative sequencing (weeks of focused effort, not calendar)
    dateFormat  X
    axisFormat  %s
    section M2.1 Foundation
    WP-2.1 Repo and build          :a1, 0, 3
    WP-2.2 Core domain and rules   :a2, after a1, 2
    WP-2.3 Adapters and fixtures   :a3, after a2, 3
    WP-2.5 Storage and outbox      :a5, after a2, 2
    WP-2.6 Pipeline and session    :a6, after a5, 2
    WP-2.7 MQTT link               :a7, after a6, 2
    WP-2.8 Upload workers          :a8, after a6, 2
    WP-2.9 Replay tool             :a9, after a7, 1
    section M2.2 Desktop MVP
    WP-2.4 Map renderer spike      :b4, after a1, 3
    WP-2.10 UI foundation          :b10, after a1, 2
    WP-2.11 Desktop shell          :b11, after a9, 3
    section M2.3 Android MVP
    WP-2.12 Android shell          :c12, after b11, 4
    section M2.4 Release 1.0
    WP-2.13 Sessions, stats, export:d13, after c12, 2
    WP-2.14 Alerts and polish      :d14, after d13, 2
    WP-2.15 Field validation       :d15, after d14, 2
    WP-2.18 Release 1.0 Android    :d18, after d15, 2
    section M3.1 Release 1.1
    WP-3.1 Kiosk shell             :e1, after d18, 3
    WP-3.2 Kiosk field test        :e2, after e1, 2
    WP-3.5 Hardening for 1.1       :e5, after e2, 1
    WP-3.6 Release 1.1             :e6, after e5, 1
    section M3.2 Release 1.2
    WP-3.3 Android Auto            :e3, after d18, 3
    WP-3.4 Car field test          :e4, after e3, 1
    WP-2.16 Editions and ad slot   :d16, after d18, 2
    WP-2.17 Costs and support      :d17, after d16, 2
    WP-3.5 Hardening for 1.2       :e5b, after e4 d17, 1
    WP-3.7 Store publishing        :e7, after e5b, 1
    WP-3.6 Release 1.2             :e6b, after e7, 1
```

Critical path to release 1.0: WP-2.1 → 2.2 → 2.5 → 2.6 → 2.7 → 2.9 → 2.11 →
2.12 → 2.13 → 2.14 → 2.15 → 2.18. Releases 1.1 (3.1 → 3.2 → 3.5 → 3.6) and
1.2 (3.3 → 3.4 and 2.16 → 2.17, then 3.5 → 3.7 → 3.6) follow on paths of
their own. The map spike (WP-2.4) runs in parallel with the core packages
and must conclude before WP-2.11 starts.

Indicative totals: ≈ 35 person-weeks up to release 1.0, ≈ 19 person-weeks
for releases 1.1 and 1.2, including WP-2.16 and WP-2.17, which ADR-0012
moved there.
At a part-time pace these are calendar quarters, not weeks; the milestones
are ordered so that something usable exists from M2.2 onwards.

## 5. Ways of working

- **Repository:** `main` is always releasable; work happens on short-lived
  branches (`feat/…`, `fix/…`, `docs/…`) merged by pull request with green
  CI. Commits and pushes are performed by the maintainer (never by the
  assistant); the assistant prepares staged changes and commit messages.
  Conventional Commits.
- **Tracking:** GitHub Issues with milestones M2.1…M3.2 and labels
  `area:*`, `platform:*`, `type:*`; work packages become epics; requirement
  IDs are referenced in issues and PRs.
- **Reviews:** every PR is reviewed against the checklist of test plan §9;
  design changes update the relevant document in the same PR; lasting
  decisions get an ADR.
- **Documentation:** developer documentation lives with the code
  (`lib/README.md`, `app/README.md`, module READMEs, adapter guide); user documentation in
  `documentation/`; the changelog is updated per PR.
- **Quality gates:** ktlint, detekt, Android Lint (hard-coded text as
  error), coverage ≥ 80 % for `core`, licence check, dependency updates via
  Dependabot with grouped PRs.
- **Clean implementation:** the `ttnmapper-android-v3` submodule is read as
  a reference only; no code is copied from it into `lib/` or `app/`
  (REQ-C-009, ADR-0007 D5). Pull requests confirm this in the checklist.
- **Release notes and funding data:** from release 1.2 on (ADR-0012),
  every release carries a *Why this update* line (REQ-F-164) and the
  funding data is refreshed at every release and at least quarterly (doc 08
  §6).
- **Secrets and signing:** never in the repository; GitHub Actions secrets
  for release signing; local `signing.properties` ignored by git.

## 6. Release strategy

| Channel | From | Notes |
|---|---|---|
| GitHub Releases (pre-release) | M2.2 | `.deb` x86_64; `freeFoss` APK from M2.3 (OP-9); arm64 `.deb` from M3.1; checksums |
| GitHub Releases (release) | M2.4 | `freeFoss` APK from 1.0; supported `.deb` (x86_64, arm64) from M3.1 (1.1); checksums |
| Google Play internal testing | M2.3 | Free listing (`freePlay`); Paid listing (`paidPlay`) from M3.2; small tester list |
| Google Play closed beta | M2.4 | community testers from the TTN Mapper user base; at least 12 testers for 14 days in a row when the condition in WP-2.18 applies to the account |
| Google Play production (staged) | M2.4 (1.0) | Free listing, not monetised; from M3.2 (1.2) the Paid listing with Android Auto after the WP-3.3 review, and the Free listing with sponsor ads |
| F-Droid | from 1.0 | `freeFoss` variant, reproducible build metadata — if OP-9 says yes; flagged "Ads" from 1.2 (sponsor ads) |
| App Store (Free and Paid) | phase 4 | under additional permission (b) (license.md) |
| Debian package repository | later | until then GitHub Releases |

Versioning: 0.x pre-releases per milestone (0.1 M2.2, 0.2 M2.3), then
1.0.0 at M2.4, 1.1.0 at M3.1 and 1.2.0 at M3.2 (ADR-0012); SemVer thereafter.

## 7. Risks and mitigations (project level)

| ID | Risk | Likelihood / impact | Mitigation |
|---|---|---|---|
| R-1 | Map renderer spike fails performance. *Closed 2026-12-23:* the phone and both Raspberry Pis meet their values | — | Time-boxed spike (3 weeks); fallback MapComposeMP (OP-6) |
| R-2 | ttnmapper.org maintainer declines or delays acceptance of a new client (OP-1) | L / H | Permission given 22–23 September 2026 on condition of a unique installation id (REQ-C-012); uploading, also of ChirpStack data, is approved orally, which is enough (maintainer, 2026-12-22); announce User-Agent and volumes before a release offers the ttnmapper.org target; custom endpoint and local storage keep the app useful; respect rate limits |
| R-3 | Google Play rejects POI category (OP-3) | M / M | IoT fallback built in WP-3.3; personal use via developer mode |
| R-4 | Single maintainer bandwidth | H / M | Small milestones, each shippable; strict scope (MoSCoW); phase 4 parking lot |
| R-5 | Compose Multiplatform / KMP tooling churn | M / L | Pin versions per milestone; upgrade at milestone boundaries only |
| R-6 | Hardware availability (head unit, Pi displays, GNSS) | L / L | Everything is available since 2026-12-22; DHU covers most car testing |
| R-7 | Battery consumption on Android above target | M / M | Measure early (M2.3), tune keep-alive/GPS cadence; document expectation |
| R-8 | TTS or ChirpStack JSON changes | L / M | Lenient parsers; fixtures updated per release; version pinning of tested stacks in docs |
| R-9 | Upstream code copied into `lib/` or `app/` would fall outside the additional permission | L / H | Route L-A chosen 2026-10-24; rule REQ-C-009 in the contributing guide and PR checklist; review at every milestone. The upstream author's permission (22–23 September 2026) may open route L-B: ask whether it covers the additional permission (OP-12) before relaxing REQ-C-009 |
| R-10 | Ad income negligible for a niche app | H / L | The Paid edition with Android Auto carries the cost coverage; sponsor catalogue with flat fees; costs are small (TGT-09) |
| R-11 | Store rejection over ad placement or the car category | M / M | Conservative placement (FDS-17.2), car only in the ad-free Paid app, IoT fallback (ADR-0004) |
| R-12 | The EU DSA trader declaration publishes the publisher's address and phone number | H / M | Decide the contact details before WP-3.7 (OP-10) |
| R-13 | Awareness measures perceived as nagging, hurting reviews | M / M | One start screen (Free only), at most one card a year, thank-you tone, no countdowns (ADR-0008 D7); watch reviews and adjust |
| R-14 | Hardware costs higher than estimated | M / L | Ranges in doc 08; refurbished hardware (the Mac and iPhone were bought second-hand below the estimate); OP-11 settled |
| R-15 | The iOS skeleton decays before anybody in the project has a Mac | L / M (a Mac is available since 2026-12-20) | macOS CI job on every pull request (TC-IO-01/02); Xcode version selected explicitly; toolchain upgrades at milestone boundaries (R-5); README verified on the Mac (TC-IO-03) |
| R-16 | ttnmapper.org closes or stays unavailable: its maintainer is considering shutting it down and has no successor or funding; on 2026-12-20 the heatmap did not show and the upload endpoint answered `404` (OP-1, EVAL-33); on 2026-12-24 the endpoint answered again | H / M | Upload is the only connection to ttnmapper.org (REQ-C-014); Things Mapper's own functions do not depend on it: measurements are stored, drawn and exported on the device (REQ-F-050…055), and the custom endpoint (REQ-F-085) takes the same JSON. The endpoint is checked before the beta and before each release (doc 09 obligation 8); if the service closes, a release leaves the ttnmapper.org target out (FDS-10.1, TDS-R-15). A vanished or silent endpoint pauses the target instead of rejecting each measurement (REQ-F-172). Successor services are re-assessed at each release; checked on 2026-12-20, neither alternative accepts phone uploads — both take only webhooks from The Things Stack with the position reported by the device (OP-1) |
| R-17 | Both phones for daily tests run Android 10; faults that occur only from Android 13 or 14 on (notification permission, foreground-service types, starts from the background) show up late | M / M | Emulators with API 34 and 36 from WP-2.12 on, in CI and on the Mac; acceptance on the Galaxy S23 already at the end of M2.3, not only before release 1.0 (test plan §4, §11) |
| R-18 | The Raspberry Pi 3B (1 GB, supported since 2026-12-22) is too small or too slow for the application | M / M | It is the primary target of the kiosk (REQ-P-004), and every later step is measured on it. Measured twice before the kiosk is built, in WP-2.1 and WP-2.4: within its values so far (OP-6, TDS-R-20); smaller caches, a lower frame rate or fewer points on this model; the maintainer decides on a lighter screen on the same libraries if that is not enough |

## 8. Entry criteria for phase 2

1. Design review of documents 01–07 completed; comments resolved or logged
   (done 2026-12-22: 55 findings, all decided by the maintainer and worked
   into 01–09, [review](reviews/2026-12-22-design-review.md)).
2. Decisions confirmed: package root / application id (TDS-OP-1, done
   2026-10-24: `nl.pe1mew.thingsmapper`), app name and icon (GUI-OP-1, done
   2026-12-22: *Things Mapper*, 04 §2.5).
3. OP-1 contact with the TTN Mapper maintainer (done 22–23 September 2026:
   permission given on condition of a unique installation id, REQ-C-012).
   Uploading is approved orally, also for ChirpStack data, and that is
   enough: neither phase 2 nor a release waits for a written confirmation
   (maintainer, 2026-12-22). OP-12 stays open only for reusing code of the
   original app.
4. Test accounts and hardware: TTS Sandbox application and API key,
   ChirpStack v4 test instance, one mapping node, one tracker with GPS
   (TC-F-09), Raspberry Pi 3B and 4 with display and GNSS receiver (done:
   all available, maintainer, 2026-12-22; the receiver is the GPS of a
   Dragino LoRa/GPS HAT).
5. Repository settings (done 2026-12-22): a ruleset on `main` refuses force
   pushes and deletion, Actions are enabled, Dependabot alerts and security
   updates are on. Version updates and required checks come with the first
   code (WP-2.1).
6. Clean-implementation rule (REQ-C-009) and the additional permission
   published in the contributing guide and license.md (done 2026-10-24).
7. Hardware for M2.1–M2.3 available (doc 08 I-1…I-4; done 2026-12-22, test
   plan §4).

All criteria are met since 2026-12-22: phase 2 can start, with WP-2.1.

## 9. Budget and purchases

Money is spent per milestone, not up front; price ranges and assumptions
are in [08 Costs and funding](08-costs-and-funding.md).

| When | Purchases (doc 08 ids) | Estimate |
|---|---|---|
| M3.1 | I-16 GNSS receiver on USB (TC-PO-19) | €30–60 |
| M3.2 | I-6 12 V supply and cables, only when the head unit is run on the desk and not in the car | €0–100 |
| Bought (recorded 2026-12-20) | I-11 MacBook Air and I-12 iPhone XR, both second-hand; I-13 first year of the Apple Developer Program | ≈ €800 spent |
| Available (recorded 2026-12-22) | I-1 Google Play registration (paid); already owned: I-2 and I-3 three Android phones, I-4 node, I-5 Android Auto, I-7 Raspberry Pi 500, I-8 Touch Display 2, I-9 Raspberry Pi 4 with its display, I-10 GPS HAT, I-14 tracker with GPS, I-15 Raspberry Pi 3B with its display | ≈ €23 spent |
| Available (recorded 2026-12-23) | already owned: I-17 PiUPS+, I-18 LoStik | €0 |
| Every year | R-1…R-8: Android only ≈ €95–155; with iOS ≈ €340–565 | — |

Hardware that is already owned enters the funding data at €0. The funding
data is first published in WP-3.7 (M3.2, release 1.2) and refreshed at every release and
at least quarterly.

