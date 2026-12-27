# 02 — Requirements and targets

Status: **Draft**

| Rev | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-09-11 | R. Welling (with Claude) | First complete set, derived from the evaluation |
| 0.2 | 2026-10-24 | R. Welling (with Claude) | Project renamed to Things Mapper; editions and monetisation (ADR-0007): Free with ads, Paid without ads, Android Auto Paid-only; new §6.16, REQ-P-009, REQ-NF-063/064, REQ-C-010, TGT-09, OP-7…OP-10 |
| 0.3 | 2026-10-24 | R. Welling (with Claude) | OP-7 decided (sponsor catalogue only), OP-8 decided (route L-A, additional permission in license.md); REQ-F-155 withdrawn, REQ-F-159 changed |
| 0.4 | 2026-10-24 | R. Welling (with Claude) | Free start screen (REQ-F-162); §6.17 cost awareness and voluntary support (REQ-F-163…167, ADR-0008); Paid price €6; REQ-C-011 payment rules; OP-11 Apple investment; hobby non-goal; doc 08 |
| 0.5 | 2026-10-25 | R. Welling (with Claude) | REQ-C-008: packages must install on the oldest and newest supported release |
| 0.6 | 2026-10-25 | R. Welling (with Claude) | REQ-NF-045: shared code as separately built and tested libraries (ADR-0009) |
| 0.7 | 2026-10-25 | R. Welling (with Claude) | REQ-P-010: repository ready for iOS development on Apple hardware from phase 2 (ADR-0010) |
| 0.8 | 2026-12-19 | R. Welling (with Claude) | Permission of TTN Mapper's author recorded (§1.3); new REQ-C-012 unique installation id (its condition); REQ-F-087 changed (no reset), REQ-F-158 changed (installation id not imported), REQ-C-009 note; OP-1 updated, new OP-12; EVAL-32 traced |
| 0.9 | 2026-12-19 | R. Welling (with Claude) | `/android/v4` contract written down (doc 09): REQ-C-002 and REQ-F-024 refer to it; OP-2 carries the `NS_CHIRP://{network name}` proposal |
| 0.10 | 2026-12-20 | R. Welling (with Claude) | REQ-F-089 on-device upload check against the ingress API rules (doc 09 §6); REQ-NF-010, REQ-NF-050 and TGT-02 follow; REQ-F-034 rationale corrected (10 m is the FAQ guideline, the server rejects above 15 m) |
| 0.11 | 2026-12-20 | R. Welling (with Claude) | Upload check (REQ-F-089, FDS-10.5) applies to the custom endpoint as well: same verdict as for ttnmapper.org |
| 0.12 | 2026-12-20 | R. Welling (with Claude) | New REQ-NF-007 resource economy (maintainer principle): useless data is held back by default, overridable only by a deliberate user switch with a brief warning; REQ-F-085 and REQ-F-089 add that switch for the custom endpoint; TGT-03 compares only what Things Mapper sends and allows `userid` to differ (REQ-C-012) |
| 0.13 | 2026-12-20 | R. Welling (with Claude) | REQ-F-085: switching the custom-endpoint override off withholds failing items not yet sent, and the provisioning file (REQ-F-131) may set it; REQ-NF-007: a provisioned switch shows its warning in the settings and diagnostics |
| 0.14 | 2026-12-20 | R. Welling (with Claude) | From the GUI walkthrough (01 §9) and the maintainer's verdicts: new REQ-F-168/169 gateway markers, REQ-F-170/171 secret fields; new OP-13 simpler linking (account server, import with secret); OP-1 adds the endpoint's `404` (EVAL-33); appendix A covers EVAL-33…42 |
| 0.15 | 2026-12-20 | R. Welling (with Claude) | OP-13 evaluated: points to the proposed ADR-0011 |
| 0.16 | 2026-12-20 | R. Welling (with Claude) | OP-13: *Sign in with The Things Network* deferred and outside the critical path, as no aid from The Things Industries is expected; its questions stay open for completeness |
| 0.17 | 2026-12-20 | R. Welling (with Claude) | OP-1 records the risk that ttnmapper.org closes (maintainer's forum thread, heatmap and endpoint down 2026-12-20) and the community alternatives; REQ-F-085 rationale names the custom endpoint as the target independent of ttnmapper.org (R-16) |
| 0.18 | 2026-12-20 | R. Welling (with Claude) | New REQ-F-172: an upload target whose endpoint is not found (three consecutive 404/405/410) is paused and probed instead of rejecting every measurement; OP-1: the alternatives verified — neither accepts phone uploads |
| 0.19 | 2026-12-20 | R. Welling (with Claude) | ADR-0012 standalone survey tool: §1.3, §4.1, §4.2; REQ-F-062 and REQ-F-080 M → S; REQ-F-085, REQ-C-002, TGT-02, TGT-09, OP-1 (off the critical path), OP-9, A-2; timing notes in §6.16 and §6.17 (from release 1.2); new REQ-F-173 uplink-message format, REQ-C-013 no third-party presets, OP-14 |
| 0.20 | 2026-12-20 | R. Welling (with Claude) | OP-11 settled: Mac and iPhone bought second-hand, Apple Developer Program enrolled (doc 08 I-11…I-13) |
| 0.21 | 2026-12-20 | R. Welling (with Claude) | New REQ-F-174 upload success rule (unexpected answers, no redirects); REQ-F-172 counts unexpected answers; REQ-F-173, REQ-C-013, OP-14 and REQ-F-174 added to the list of requirements not derived from the evaluation |
| 0.22 | 2026-12-20 | R. Welling (with Claude) | REQ-F-172: HTTP 401 and 403 (*access refused*) pause a target too; the notice says why; changing the target's URL, authorisation or headers ends the pause |
| 0.23 | 2026-12-20 | R. Welling (with Claude) | OP-13: ADR-0011 revised — link with the pasted key alone (`auth_info`), CLI sign-in rejected |
| 0.24 | 2026-12-20 | R. Welling (with Claude) | ADR-0011 accepted: new REQ-F-175 link with the pasted key (`auth_info`) and REQ-F-176 paste helpers and device offer; REQ-F-006 allows the key in a profile file or QR code by explicit choice; OP-13 closed |
| 0.25 | 2026-12-20 | R. Welling (with Claude) | OP-15 Things Mapper proxy (ADR-0013, proposed); §4.2 no longer cites ADR-0008 D6, which excludes only commercial services |
| 0.26 | 2026-12-20 | R. Welling (with Claude) | ADR-0014: new REQ-NF-046 (every interface a module, selected by the build) and REQ-NF-047 (no single-instance assumption); new REQ-F-177 (RFM95 radio node on the Pi) and REQ-F-178 (several nodes, each with its own network source and targets), both *Could*; OP-16. FDS and GUI follow when REQ-F-177 or REQ-F-178 is planned |
| 0.27 | 2026-12-20 | R. Welling (with Claude) | Live view kept as a use case (maintainer): new stakeholder *RF engineer*; new REQ-F-179 position at the reception time, REQ-F-180 live view, REQ-F-181 late points, REQ-F-182 session track; REQ-F-031 freshness counted from the reception time; REQ-NF-002 for every source; TGT-03 lets the position differ from TTN Mapper v3's; §1.4 reception time, arrival, delivery delay |
| 0.28 | 2026-12-20 | R. Welling (with Claude) | Review of rev 0.27: REQ-F-179 interpolates only between fixes at most 2 s apart, else takes the nearest fix; REQ-F-182 and REQ-F-052: the session track may be included in the GeoJSON export (the export of REQ-NF-062) |
| 0.29 | 2026-12-21 | R. Welling (with Claude) | New REQ-F-183 nodes of an application (maintainer): the app cannot limit the devices of an application (REQ-NF-007), so it shows which devices it hears and maps and explains how to set up an application for mapping; several nodes that travel with the phone raise measurements and resolution; appendix A |
| 0.30 | 2026-12-22 | R. Welling (with Claude) | ADR-0013 accepted (OP-15 closed): §4.2 names the proxy as the one server-side component; new REQ-F-184 proxy profile and REQ-F-185 catch-up through the proxy (phase 4); appendix A |
| 0.31 | 2026-12-22 | R. Welling (with Claude) | Consistency review: the proxy in the system context (§3, §4.1); REQ-F-025 and REQ-NF-011 cover the proxy (a proxy that restarts does not end a session); stream codes named as secrets (REQ-F-170, REQ-NF-021); REQ-NF-021 names the *Include key* exception of REQ-F-006; OP-15 done |
| 0.32 | 2026-12-22 | R. Welling (with Claude) | ADR-0015 (*Proposed*): new REQ-F-186…189 controlled node, uplinks not heard, downlink log and airtime budget, all *Could* and after release 1.0; new OP-17; §4.2 downlinks; REQ-F-183: on a network server of one's own only the region's radio rules apply, not the fair use policy |
| 0.33 | 2026-12-22 | R. Welling (with Claude) | ADR-0015 accepted: REQ-F-186…189 no longer *Proposed*; OP-17 keeps the trial and the firmware |
| 0.34 | 2026-12-22 | R. Welling (with Claude) | Upload is the only connection to ttnmapper.org (maintainer): REQ-F-062 coverage overlay and A-2 withdrawn, new REQ-C-014 prepared for the end of ttnmapper.org, §1.3, §2 and §3 follow; REQ-F-172 also covers a target that does not answer at all; REQ-F-085 custom endpoint is part of release 1.0 |
| 0.35 | 2026-12-22 | R. Welling (with Claude) | Position per node (maintainer): new REQ-F-190, a node without GPS takes the app's position, a node with GPS its own position from the decoded payload, and REQ-F-191, no position of its own needed when every node sends one; REQ-F-011, 031, 032, 034, 060, 071, 173, 179, 183, §3 and §4 follow |
| 0.36 | 2026-12-22 | R. Welling (with Claude) | Design review of 2026-12-22 with the maintainer's answers ([review](reviews/2026-12-22-design-review.md)): *Stop* ends uploading and clears the queue, *Upload again* (REQ-F-082, REQ-NF-010); switching an upload off reaches every unsent item (REQ-F-081); a switch per target in each profile (REQ-F-086); REQ-F-141 withdrawn, new REQ-C-015 no demo or replay data in the app; `NS_CHIRP://{network name}` with a field in the profile (REQ-F-024, OP-2 settled); an uplink without a gateway entry is valid (REQ-F-044); position mode from the first decoded payload (REQ-F-190); *coarser* defined (REQ-F-033); interpolated quality (REQ-F-179); kiosk *Sessions*, *Exit*, *Shut down* (REQ-F-134 C → M); REQ-F-005, REQ-F-013 and REQ-P-005 S → M; REQ-C-009 covers `lib/`; TGT-01 and TGT-03; oral approval is enough (OP-1); smaller corrections in REQ-F-007, 010, 012, 014, 025, 030, 046, 051, 060, 088, 100, 101, 151, 156, 172, 175, REQ-NF-004, 012, 013, 021, 022 |
| 0.37 | 2026-12-22 | R. Welling (with Claude) | REQ-F-120: a session can be started from the car while the phone is locked (maintainer) |
| 0.38 | 2026-12-22 | R. Welling (with Claude) | REQ-NF-003, TGT-04, OP-6: the frame rate on the Raspberry Pi 4 counts for both displays, 800×480 and 720×1280 (maintainer) |
| 0.39 | 2026-12-22 | R. Welling (with Claude) | ADR-0016: new REQ-NF-048 (the mapper is independent of the LoRaWAN stack and the radio, one node interface); REQ-F-177, REQ-F-186, REQ-NF-046 and OP-16 follow |
| 0.40 | 2026-12-22 | R. Welling (with Claude) | Raspberry Pi 3B supported (REQ-P-004, REQ-NF-004, TGT-04, OP-6); position sources are modules, a receiver on a shield or on USB, no gpsd (REQ-F-030, 032, 132, 140, REQ-NF-046, OP-4 closed) |
| 0.41 | 2026-12-22 | R. Welling (with Claude) | Node interface accepted and written down as document 11: REQ-NF-048, OP-16 |
| 0.42 | 2026-12-23 | R. Welling (with Claude) | OP-6: first figures of the bare window on the Raspberry Pi 3B |
| 0.43 | 2026-12-23 | R. Welling (with Claude) | OP-6: start time with class archives in the package |
| 0.44 | 2026-12-23 | R. Welling (with Claude) | OP-6: frame rates and memory of the map on the Raspberry Pi 3B and 4 |
| 0.45 | 2026-12-23 | R. Welling (with Claude) | Raspberry Pi 3B is the primary target of the kiosk, Touch Display 2 (720×1280) withdrawn (maintainer): REQ-P-004, REQ-P-006, REQ-F-130, TGT-04; its values set in REQ-NF-001 and REQ-NF-003; OP-6 decided |
| 0.46 | 2026-12-23 | R. Welling (with Claude) | OP-6: the Raspberry Pi 3B measured again with the draft picture of the map, within its values |
| 0.47 | 2026-12-23 | R. Welling (with Claude) | New REQ-F-192, the power supply of the kiosk; REQ-NF-046 names the power supply (ADR-0014 D7) |
| 0.48 | 2026-12-23 | R. Welling (with Claude) | OP-6: memory of the map on the Raspberry Pi 3B measured again, 155 MB |
| 0.49 | 2026-12-23 | R. Welling (with Claude) | The maintainer's review of documents 11 and 12: new REQ-F-193 (set-up of a connected node), REQ-F-194 (duty cycle switched off) and REQ-F-195 (payload); REQ-F-186, REQ-F-188 and REQ-NF-048 follow; keys in OP-16 and OP-17 settled; REQ-F-134, REQ-F-192; new REQ-F-196 (ADR by the way of measuring) and, *Proposed*, REQ-F-197 (two levels of detail); REQ-F-183: ADR off on a node that moves |
| 0.50 | 2026-12-23 | R. Welling (with Claude) | REQ-F-197 (two levels of detail) accepted by the maintainer |
| 0.51 | 2026-12-23 | R. Welling (with Claude) | New REQ-F-198: powers in dBm as the gateway or radio reports them; antenna gain and cable loss are up to the engineer |
| 0.52 | 2026-12-23 | R. Welling (with Claude) | REQ-NF-031: day and night on every platform, the kiosk by sunset and sunrise; a change interrupts nothing |
| 0.53 | 2026-12-23 | R. Welling (with Claude) | New REQ-F-199: the kiosk may dim its display at night, off by default |
| 0.54 | 2026-12-24 | R. Welling (with Claude) | REQ-F-068 on hold, with the reason |
| 0.55 | 2026-12-24 | R. Welling (with Claude) | New REQ-F-200: the map may turn with the direction of travel, off by default (GUI-OP-3) |
| 0.56 | 2026-12-24 | R. Welling (with Claude) | New REQ-F-201: channel choice and channel test for a connected node (*Could*, after release 1.0; ADR-0015 D14) |
| 0.57 | 2026-12-24 | R. Welling (with Claude) | REQ-F-201: the details proposed for the channel test are accepted by the maintainer; the requirement does not change |
| 0.58 | 2026-12-24 | R. Welling (with Claude) | OP-1: the endpoint of ttnmapper.org answered again on 2026-12-24 |
| 0.59 | 2026-12-26 | R. Welling (with Claude) | New REQ-F-202: the map shows the track of the session, so that the user sees where they were without reception (maintainer) |
| 0.60 | 2026-12-27 | R. Welling (with Claude) | REQ-F-030: Android may show an approximate position from the mobile network on the map, off by default (maintainer) |

Related: [01 Evaluation](01-evaluation.md) (rationale `EVAL-nn`),
[03 FDS](03-fds.md), [05 TDS](05-tds.md), [06 Test plan](06-test-plan.md),
[ADR-0002 stack](adr/ADR-0002-technology-stack.md),
[ADR-0004 car platform](adr/ADR-0004-car-platform.md),
[ADR-0007 editions](adr/ADR-0007-editions-and-monetisation.md),
[ADR-0008 cost awareness](adr/ADR-0008-cost-awareness-and-support.md),
[08 Costs and funding](08-costs-and-funding.md).

Conventions: see [README](README.md#conventions). *shall* = mandatory,
*should* = expected, *may* = optional; priority M/S/C/W (MoSCoW).

---

## 1. Introduction

### 1.1 Purpose

This document defines *what* Things Mapper has to do and how well, for all
target platforms, as the agreed basis for the functional design (FDS), the
GUI design, the technical design (TDS), the test plan and the implementation
plan. It is the single place where scope is decided.

### 1.2 Product vision

> Things Mapper turns a LoRaWAN mapping device plus any device with a GNSS
> receiver — a phone, a car display, a Raspberry Pi behind the windscreen —
> into a coverage surveyor that shows the network as it is heard, keeps every
> measurement safe, and contributes it to the community map when the user
> says so.

### 1.3 Relationship to TTN Mapper

Things Mapper is a remake of the TTN Mapper Android app (GPL-3.0) and a
*client* of the TTN Mapper platform in one respect only: when the user
wants, it uploads measurements to the ttnmapper.org ingress API in the
format that platform expects. It fetches and shows nothing from
ttnmapper.org: Things Mapper collects data, and what that platform makes of
it is shown there (REQ-C-014). It does not replace any server-side component
and does not change the semantics of the data it contributes.

**Permission.** At The Things Conference 2026 (22–23 September 2026) JP
Meijers, author of TTN Mapper, gave the maintainer permission to develop
Things Mapper as a rebuild of TTN Mapper and to reuse everything from the
original application. The one mandatory condition is that every installed
copy of Things Mapper carries a unique identifier, so that the TTN Mapper
maintainer can filter out each installation's data (REQ-C-012). See
[license.md](../license.md#permission-from-the-original-author).

**A standalone survey tool** ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md), 2026-12-20). ttnmapper.org may close
(OP-1, R-16), and no community service takes the phone's position.
Things Mapper is therefore useful on its own — live map, receiving
gateways, levels, statistics, sessions and exports on the device — and
uploading is optional: ttnmapper.org is one target beside the custom
endpoint. No requirement, work package or release waits for an upload
service or its operator.

### 1.4 Definitions

See the glossary in [README](README.md#glossary-short). "Level" is RSSI plus
SNR when SNR is negative; "measurement" is one uplink with its position,
when it has one, and its receptions, which may be none (REQ-F-044);
"profile" is the stored connection configuration for one application on one
network server, with the nodes of it that are mapped. The *reception time*
of an uplink is when the network received it, taken from the message; its
*arrival* is when the message reaches the app; the difference is the
*delivery delay*. A *live* point arrived within the live threshold, a *late*
point after it (REQ-F-181).

## 2. Stakeholders and users

| Stakeholder | Interest | Representative needs |
|---|---|---|
| **Walker / cyclist surveyor** (phone) | Map coverage while moving on foot or bike; phone in pocket | Works with the screen off, low battery use, glanceable status, sound cue |
| **Driver / passenger** (phone in a holder, Android Auto, Raspberry Pi box) | Map while driving, minimal attention | Big numbers, dark theme at night, no text entry while moving, auto-start, one-button operation |
| **RF engineer** (network planning, gateway siting, fault finding) | See live where each uplink is received, and by which gateways, and relate the point to the surroundings where it was sent — buildings, terrain, line of sight — while still there | The point on the map the moment the uplink arrives, at the place where it was sent rather than where the phone is when it arrives; live and late points told apart; the delivery delay visible (REQ-F-179…181) |
| **Community mapper** (The Things Network) | Contribute valid data to ttnmapper.org | Correct upload format, experiment mode, every point kept on the device, also offline |
| **Private network operator** (ChirpStack v4, private TTS tenant) | Survey own network, keep data local | ChirpStack v4 support, TLS, a switch per profile for each upload target, complete exports |
| **Fixed-installation builder** (Raspberry Pi + touch display + GNSS) | Dedicated device without keyboard | Kiosk mode, config file provisioning, GNSS on a serial port or USB, resilience to power/network loss |
| **Maintainer / contributor** | Sustainable, testable code base | Layered architecture, tests, CI, one core for all platforms, room for iOS |
| **Maintainer as publisher** (hobby, not a living) | Cover the money costs of development and publication — store accounts, Android and Apple test hardware, Android Auto bench, Raspberry Pi kit (doc 08) — and make users aware of them | Free edition with sponsor banners and a start screen, Paid edition (€6 once) without both and with Android Auto, cost page, yearly thank-you card, voluntary support; no paid services (ADR-0007, ADR-0008) |
| **TTN Mapper platform (JP Meijers)** — external | Data quality and server load | Contract compliance, identifying user agent, retry discipline; a unique id per installation so that each installation's data can be filtered out (condition of the permission, REQ-C-012) |
| **Map data providers** (OpenStreetMap) — external | Fair use | Attribution, caching, identifying user agent |

## 3. System context

```mermaid
flowchart LR
    subgraph Things Mapper
        CORE[Core: pipeline, rules, storage, queue]
        SH1[Phone shell]
        SH2[Car shell]
        SH3[Desktop / Pi shell]
    end
    NS[(Network server<br/>TTS v3 / ChirpStack v4<br/>MQTT over TLS)] -->|uplink events| CORE
    NS -.->|webhook / HTTP integration| PX[Things Mapper proxy<br/>optional, self-hosted, phase 4]
    PX -.->|uplinks over HTTPS| CORE
    GNSS[GNSS: phone, shield or USB receiver, car] -->|position| CORE
    CORE -->|measurements JSON| ING[ttnmapper.org<br/>ingress /android/v4]
    CORE -->|measurements JSON| CUST[Custom HTTPS endpoint]
    TILES[OSM / custom XYZ tiles] --> SH1 & SH2 & SH3
    USER((Surveyor)) --> SH1 & SH2 & SH3
    FILES[(CSV / GeoJSON / config files)] <--> CORE
```

External interfaces (detailed in the FDS): MQTT uplink streams of The Things
Stack v3 and ChirpStack v4; from phase 4 the optional Things Mapper proxy
(ADR-0013), which passes on the same uplinks over HTTPS; GNSS sources; the ttnmapper.org ingress API
(`POST /android/v4`); optional custom HTTPS endpoint; raster tile servers
(XYZ); local files for export, import and
provisioning. A node with GPS brings its own position in the uplink event
(REQ-F-190).

## 4. Scope

### 4.1 In scope (this design)

- Mapping client for LoRaWAN uplink metadata from The Things Stack v3 and
  ChirpStack v4 over MQTT, and later through the optional Things Mapper
  proxy (phase 4, ADR-0013).
- Positioning from the platform GNSS (Android), a receiver on a serial port
  or USB (Linux), a fixed position entered by hand; for a node with GPS from
  its own messages (REQ-F-190).
- Live map, indicators and statistics; local storage; export; optional
  upload to ttnmapper.org and to a custom endpoint (ADR-0012).
- Shells: Android phone/tablet, Android Auto, Linux desktop, Raspberry Pi
  touch kiosk.
- Developer tooling to replay recorded sessions to a broker, outside the app
  (REQ-F-140, REQ-C-015).

### 4.2 Out of scope (this design)

| Item | Reason |
|---|---|
| iOS shell | Deferred to phase 4; architecture keeps it possible (REQ-P-005); its editions are specified now (REQ-P-009); the repository is ready for iOS development on a Mac from phase 2, with a skeleton app built in CI (REQ-P-010) |
| Feature unlocks, paid features, commercial support or services | Hobby project: the editions differ only in ads, the start screen and Android Auto (§6.16); voluntary support (§6.17) unlocks nothing; no paid support, consultancy or custom builds (ADR-0008 D6) |
| TTN v2, Helium, other network servers | TTN v2 is gone; others via the adapter extension point later |
| Downlinks, device configuration, payload decoding | Not needed for coverage mapping. The app decodes no payloads; of a payload that the network server has decoded it reads only the position of a node with GPS (REQ-F-190). Exception for downlinks, after release 1.0: logging the downlinks that a controlled node receives ([ADR-0015](adr/ADR-0015-controlled-node.md)); the app sends no application downlinks Exception for device configuration, likewise after release 1.0: a connected node that is set up through the app (REQ-F-193). |
| Server-side components, own coverage backend | Things Mapper is a standalone survey tool and a client of upload services it does not run (ADR-0012); the one server-side component is the optional Things Mapper proxy, self-hosted by network operators and kept in its own repository (ADR-0013); downlinks stay out |
| User accounts, cloud sync between devices | Privacy and complexity; exports cover the need |
| Android Automotive OS build | Decided for Android Auto first ([ADR-0004](adr/ADR-0004-car-platform.md)); the car module is written so an AAOS build is a packaging task |

## 5. Platform requirements (REQ-P)

*Timing* ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md)): release 1.0
is the Android app. The desktop and Raspberry Pi builds (REQ-P-003,
REQ-P-004) are supported from release 1.1; the desktop build is a
pre-release until then.

| ID | Requirement | Prio | Rationale / source |
|---|---|---|---|
| REQ-P-001 | The Android application shall support Android 8.0 (API 26) and newer, target the API level required by Google Play at release (36 from 31 Aug 2026), and ship `arm64-v8a` and `x86_64` (emulator) ABIs; `armeabi-v7a` may be added. | M | EVAL-27; Play policy |
| REQ-P-002 | The Android Auto experience shall be built with the Android for Cars App Library (Car App API level 7 or higher) and run on current Android Auto hosts via projection from the phone. It is part of the Paid edition only (REQ-F-160). | M (phase 3) | ADR-0004, ADR-0007 |
| REQ-P-003 | The Linux desktop application shall run on x86-64 Debian 12 / Ubuntu 22.04 or newer (X11 or Wayland via XWayland) with a bundled Java runtime and be distributed as a `.deb` package. | M | Stakeholder "maintainer", development platform |
| REQ-P-004 | The Raspberry Pi build shall run on Raspberry Pi 3 Model B (1 GB), the primary target, Raspberry Pi 4 (≥ 2 GB) and 5, with 64-bit Raspberry Pi OS (Bookworm or newer) on the official 7" touch display (800×480 landscape), with a GNSS receiver on the serial port of a shield (Dragino LoRa/GPS HAT) or on USB, distributed as an arm64 `.deb` with kiosk autostart. | M | Stakeholder "fixed-installation builder". *Changed 2026-12-22 (maintainer):* the Raspberry Pi 3B is supported. *Changed 2026-12-23 (maintainer):* it is the primary target, and its values decide whether something is fast enough (REQ-NF-001, 003, 004); the Touch Display 2 (720×1280) is no longer supported |
| REQ-P-005 | The core, data, network, map and UI modules shall contain no JVM-only or Android-only API in common code so that an iOS shell can be added later; CI compiles and tests them for iOS to prove it (REQ-NF-045). | M | Vision; ADR-0002. *Changed 2026-12-22:* was S and for the core only; follows REQ-NF-040 and REQ-NF-045 |
| REQ-P-006 | Layouts shall adapt from 360×640 dp portrait (phone) through 800×480 (Pi display) to ≥ 1024×600 (tablet, desktop) and to the car host's template canvas. | M | GUI design |
| REQ-P-007 | Input shall work with touch alone (phone, Pi), with mouse and keyboard (desktop) and with the car host's rotary/touch controls through templates. | M | |
| REQ-P-008 | The Android application shall provide its core functionality without Google Play Services; Play-Services-dependent extras (if any) shall be isolated in a build flavour. | S | REQ-C-003, F-Droid distribution |
| REQ-P-009 | When the iOS shell is built (phase 4) it shall be published as a Free edition with advertisements and a Paid edition without, functionally identical and following REQ-F-150…159 (iOS has no car feature in scope; a future CarPlay feature would be Paid-only like Android Auto). | M (phase 4) | ADR-0007 |
| REQ-P-010 | The repository shall be ready for iOS development on Apple hardware from phase 2 on. On a Mac with the documented tools, a developer goes from a clean checkout to the iOS app running in the simulator by following `app/ios/README.md`, without restructuring the repository. CI builds and tests the iOS app on every pull request. No signing data is stored in the repository. | M | Maintainer decision 2026-10-25; [ADR-0010](adr/ADR-0010-ios-development-setup.md) |

## 6. Functional requirements (REQ-F)

### 6.1 Profiles and network linking

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-001 | The user shall be able to create, edit, duplicate and delete connection **profiles**; each profile has a name, a network server type and the type-specific settings. | M | EVAL-09 |
| REQ-F-002 | A **The Things Stack v3** profile shall capture: server host (cluster presets `eu1`, `nam1`, `au1` of The Things Stack Cloud/Sandbox and free text for private deployments), application id, tenant id (default `ttn` for The Things Network; empty for single-tenant Open Source), API key, one or more device ids, TLS on/off (default on, port 8883; plain 1883 only after acknowledgement). The subscribe topic `v3/{app}@{tenant}/devices/{device}/up` is derived, and editable for expert use. | M | EVAL-08, EVAL-10; TTS docs |
| REQ-F-003 | A **ChirpStack v4** profile shall capture: broker host and port, TLS on/off (default on), optional username/password, application id (UUID), one or more device EUIs, optional topic prefix, and the *network name* that an upload to ttnmapper.org needs (REQ-F-024). The subscribe topic `application/{applicationId}/device/{devEui}/event/up` is derived and editable. | M | EVAL-06 |
| REQ-F-004 | The user shall be able to **test a profile** before saving: connect, authenticate, subscribe, and report the outcome distinctly (DNS/TCP failure, TLS failure, authentication refused, subscribed but no message within a wait time, message received and parsed). | S | EVAL-14 |
| REQ-F-005 | A profile shall support **several devices**; the system subscribes per device or to the application wildcard (`+`) and filters on the configured devices. With *all nodes of the application* it maps every node that sends its own position (REQ-F-190); a node without GPS is mapped only when the user adds it, because one that stays behind would be placed at the phone's position. | M | EVAL-09. *Changed 2026-12-22:* was S, while REQ-F-002, REQ-F-003 and REQ-F-190 need it |
| REQ-F-006 | Profiles shall be importable and exportable as JSON files, and shown as and imported from a QR code with the same content (import by scanning on Android). The secret is left out unless the user ticks *Include key* after a brief warning that anyone with the file or a photo of the code can use it; an import shows the profile, whether it carries a key, and its source before saving, and the key goes to secure storage. The installation id is never included (REQ-C-012). | S | EVAL-03 (replaces the credential deep link), kiosk provisioning. *Changed 2026-12-20* ([ADR-0011](adr/ADR-0011-linking-without-typed-key.md) D3): was "without secrets; the secret is entered separately" |
| REQ-F-007 | Exactly one profile is **active**; changing the active profile while mapping stops the session first. While a session runs only the nodes of its profile, their position mode (REQ-F-190) and the upload switches (REQ-F-086) can be changed; any other change asks to stop the session first. | M | Maintainer 2026-12-22 |
| REQ-F-008 | Adding support for a further network server shall require a new protocol adapter and its profile form only; pipeline, storage, map and upload shall not change. | S | REQ-NF-043 |
| REQ-F-009 | TTN v2, OAuth login via embedded web views, handler discovery and credential-bearing deep links are **not** supported. | W | EVAL-03 |
| REQ-F-170 | **Secret fields** (API keys, passwords, authorisation headers, stream codes) shall hide their content by default; the user can show it on demand and hide it again, and it is hidden again when the screen is left. | M | EVAL-36, EVAL-12; maintainer 2026-12-20 |
| REQ-F-171 | Secret fields shall keep what the user typed or pasted unchanged: keyboard suggestions, autocorrection, automatic capitals and spaces, and learning by the keyboard are off. Before saving, a The Things Stack API key that does not have the known form is reported; the user may still save it. | M | EVAL-36 |
| REQ-F-175 | **Link with the pasted key:** for a The Things Stack profile, after the user pastes an API key the system shall ask the chosen cluster once per key and cluster (again only on the user's request, when it could not be reached) which entity the key belongs to and which rights it has (`GET /api/v3/auth_info`), fill the application id and derive the MQTT username, and say plainly when the key lacks the right to read application traffic, belongs to something other than an application, or is not known on that cluster (then suggest another cluster without sending the key there). The key is sent only to the chosen cluster, over HTTPS; when the cluster cannot be reached, the fields are filled by hand or with REQ-F-176. | S | EVAL-36; [ADR-0011](adr/ADR-0011-linking-without-typed-key.md) D1 |
| REQ-F-176 | **Paste helpers and device offer:** pasting The Things Stack's MQTT username (`{application}@{tenant}`) into the application field shall fill application id and tenant; a successful connection test (REQ-F-004) shall offer the device ids or EUIs it received uplinks from, for selection. | S | EVAL-36; [ADR-0011](adr/ADR-0011-linking-without-typed-key.md) D1 |
| REQ-F-177 | **Radio node on the Raspberry Pi:** a LoRa radio on the Raspberry Pi, first an RFM95 (SX1276), may be the node of a binding. A program of its own drives it as a LoRaWAN class A end device and is connected to the mapper through the node interface (REQ-NF-048); per uplink it reports what it sent and the downlinks it received, within the region's radio rules (exception: REQ-F-194) and the network's fair use policy. It may be set up through the mapper (REQ-F-193) or by a file of its own; a separate unconnected node stays possible. Details are open (OP-16). *Changed 2026-12-22:* the app does not drive the radio itself. | C | Maintainer 2026-12-20 and 2026-12-22; [ADR-0014](adr/ADR-0014-interfaces-as-modules.md) D4, [ADR-0016](adr/ADR-0016-node-interface.md) |
| REQ-F-178 | **Several nodes:** several nodes, each with its own network source and its own upload targets, may be mapped at the same time; REQ-F-007 (one active profile) changes when this is built. | C | Maintainer 2026-12-20; [ADR-0014](adr/ADR-0014-interfaces-as-modules.md) D3 |
| REQ-F-183 | **Nodes of an application:** the app cannot limit which devices an application holds, and where it receives a whole application — the wildcard of REQ-F-005, a proxy stream ([ADR-0013](adr/ADR-0013-things-mapper-proxy.md)) — the uplinks of every device reach the phone. The app shall therefore show which devices it hears and which of them it maps, with their uplink counts, and explain how to set up an application for mapping: the nodes to map in an application of their own; of the nodes without GPS only those selected that travel with the phone, since one that stays behind would be placed at the phone's position, while a node that sends its own position (REQ-F-190) may be anywhere; each node within the region's radio rules, such as the duty cycle in EU868, and, on The Things Network, its fair use policy, which does not apply on a network server of the user's own; ADR switched off, with a data rate of the user's choice, on a node that moves. Several nodes that travel with the phone are geo-tagged alike and raise the number of measurements and the resolution of a campaign. | S | Maintainer 2026-12-21; REQ-NF-007 |
| REQ-F-184 | **Proxy profile:** a profile of the type *The Things Stack via proxy* or *ChirpStack via proxy* shall capture the proxy's address, the stream code — a secret, edited in a secret field (REQ-F-170, REQ-F-171) and kept in secure storage (REQ-NF-021) — and the devices to map. It is created by pasting the stream code or from a profile QR code (REQ-F-006), receives the whole stream and keeps the uplinks of its devices (REQ-F-005, REQ-F-183). The connection test reports a proxy that gives no answer for the stream code and a stream code for which no uplink has arrived, each with what to check. The app names the versions of the proxy contract it supports (doc 10). | S (phase 4) | [ADR-0013](adr/ADR-0013-things-mapper-proxy.md) D4, D5, D9 |
| REQ-F-185 | **Catch-up through the proxy:** after a gap in the connection the app shall fetch from the proxy, from the last uplink it received, the uplinks it missed as far as the proxy's retention reaches, and place each at its reception time on the session's track (REQ-F-179, REQ-F-182), drawn as late (REQ-F-181). Uplinks from before the session are not fetched. | S (phase 4) | [ADR-0013](adr/ADR-0013-things-mapper-proxy.md) D5, D6 |
| REQ-F-186 | **Controlled node:** the app may control a node that travels along and is connected over USB, Bluetooth LE or, on the Raspberry Pi, a local connection, always through the node interface (REQ-NF-048): have it send an uplink after a distance, after a time or on demand, with a chosen data rate, power, confirmation and link check. The app composes the payload (REQ-F-195). A ready-made node with commands of its own, such as the LoStik, is connected through a node program that translates. *After release 1.0.* | C | Maintainer 2026-12-22 and 2026-12-23; [ADR-0015](adr/ADR-0015-controlled-node.md) D1–D4, D8; [ADR-0016](adr/ADR-0016-node-interface.md) |
| REQ-F-187 | **Uplinks not heard:** for a controlled node the app may record every uplink sent with its position and show whether the network *heard* it, did *not hear* it, or whether that is *unknown* because the app's own connection was interrupted. These records stay in the app and its exports. *After release 1.0.* | C | Maintainer 2026-12-22; [ADR-0015](adr/ADR-0015-controlled-node.md) D5, D9 |
| REQ-F-188 | **Downlink log:** for a controlled node the app may record the downlinks the node receives with their content and port, as far as the node reports them also receive window, frequency, data rate, RSSI and SNR, its joins and its link check answers, each with the position and the state of the radio at that moment. The records stay in the app and its exports. The app sends no application downlinks and needs no key that may. *After release 1.0.* | C | Maintainer 2026-12-22; content and state 2026-12-23; [ADR-0015](adr/ADR-0015-controlled-node.md) D6, D9 |
| REQ-F-189 | **Airtime budget:** for a controlled node the app shall plan its sending within the limits that apply and show what is left: the region's radio rules everywhere (the duty cycle in EU868, other limits elsewhere) and, on The Things Network, also its fair use policy. On a network server of the user's own only the region's radio rules apply. The duty cycle can be lifted (REQ-F-194). *After release 1.0.* | C | Maintainer 2026-12-22; REQ-NF-007; [ADR-0015](adr/ADR-0015-controlled-node.md) D7 |
| REQ-F-193 | **Set-up of a connected node:** for a node that can be set up through the node interface the app may give it its identity and keys, change its settings (region, ADR, data rate, power and what else the node offers) and have it join. The app shall offer only what the node says it can do, and say so when a node is set up in its own program. LoRaWAN keys are entered for this purpose only, passed on to the node over a guarded, wired or paired connection, and then forgotten: never stored, shown again, logged or exported. *After release 1.0.* | C | Maintainer 2026-12-23; [ADR-0015](adr/ADR-0015-controlled-node.md) D8, D11 |
| REQ-F-194 | **Duty cycle switched off:** for each connected node that allows it the user may switch the duty cycle limit off. It is on by default; switching it off shows a brief warning that the limit is part of the radio rules and that the user answers for it. As long as it is off the app shows this with the node, and stores it with the session. The other radio rules of the region and the fair use policy of The Things Network are not affected. *After release 1.0.* | C | Maintainer 2026-12-23 (the mapper is a tool for engineers); [ADR-0015](adr/ADR-0015-controlled-node.md) D12; REQ-NF-007 |
| REQ-F-195 | **Payload of a controlled node:** the app shall compose the payload of the uplinks it asks for: one byte by default, or its own position when the user has switched that on; for a node with a GNSS receiver of its own it may instead have the node send that position. *After release 1.0.* | C | Maintainer 2026-12-23; [ADR-0015](adr/ADR-0015-controlled-node.md) D3; REQ-NF-007 |
| REQ-F-196 | **ADR by the way of measuring:** for a connected node the user shall be able to switch ADR on and off, where the node allows it. By default it is off and the app controls the data rate, which a drive test needs so that all points are measured alike. At a fixed place it may be switched on, so that the network chooses data rate and power as it would for a device installed there. The app stores with every uplink the data rate, the power as far as known, and whether ADR was on. *After release 1.0.* | C | Maintainer 2026-12-23; [ADR-0015](adr/ADR-0015-controlled-node.md) D13 |

### 6.2 Session control and background operation

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-010 | Mapping shall start and stop with **one action** on the main screen; the mapping state shall be visible at all times on every screen. A start that first has to ask for a permission continues by itself once it is granted. *Stop* works in every state of a session. | M | EVAL-17 concept kept |
| REQ-F-011 | While mapping, the system shall keep the network connection and the position source running when the screen is off or the application is in the background — on Android through a foreground service with a persistent notification, of type `location`, or of type `connectedDevice` in a session that does not use the app's position (REQ-F-191); on desktop and Pi as a long-running process. | M | EVAL-27 |
| REQ-F-012 | Every start shall create a **session** with start time, active profile and platform; stop records the end time; sessions collect their measurements. A session that a crash or a power cut has interrupted is closed at the next start with the time of its last record, and the user is told. | M | EVAL-21 |
| REQ-F-013 | On the Raspberry Pi kiosk the system shall, when the owner has set it, start mapping automatically at boot, start a new session after a crash or power loss, and after an error try again every 10 minutes. | M (release 1.1) | Stakeholder "fixed-installation builder". *Changed 2026-12-22:* was S, while REQ-NF-012 needs it; the new attempt after an error is new |
| REQ-F-014 | The Android notification should show live status (link, GNSS, packets, age of the last packet) and offer a *Stop* action; it is posted again only when its content changes. | S | EVAL-25 |
| REQ-F-015 | A *keep screen on while mapping* option shall exist (default on for phones). | M | Kept feature |

### 6.3 Ingest and protocol adapters

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-020 | The system shall subscribe to the uplink topics of the active profile over MQTT 3.1.1 (QoS 0, clean session) and parse TTS v3 `ApplicationUp` messages and ChirpStack v4 `UplinkEvent` messages. | M | EVAL-06, EVAL-07; TTS supports QoS 0 only |
| REQ-F-021 | The adapters shall extract the fields listed in FDS §3.2 (device identifiers; time; FPort; FCnt; frequency; modulation with bandwidth/spreading factor or bit rate; coding rate; per reception: gateway id, EUI, antenna, time, timestamp, fine timestamps, channel, RSSI, signal RSSI, SNR, gateway location with accuracy and source, Packet Broker forwarder metadata). | M | EVAL-08, EVAL-24 |
| REQ-F-022 | Unknown JSON members shall be ignored; missing optional members tolerated; a message that cannot be parsed shall be counted, logged without secrets and skipped — the session continues. | M | EVAL-06 (silent failure), EVAL-11 |
| REQ-F-023 | **Packet Broker** receptions shall be handled as TTN Mapper does: the pseudo-gateway `packetbroker` is not a reception; forwarded receptions use the forwarder's gateway id/EUI and `forwarder_tenant_id@forwarder_net_id` as their network id (`ttnv2` → `thethingsnetwork.org`); a measurement whose receptions are all forwarded is marked *PB-only*. | M | EVAL-08 |
| REQ-F-024 | The measurement's network id shall be `NS_TTS_V3://{tenant}@{net_id}` for TTS and `NS_CHIRP://{network name}` for ChirpStack v4, the form of ttnmapper.org's `chirp/v4` integration ([09](09-ttnmapper-v4-contract.md) §10). The network name is a field of the profile that the user fills in — the name the network has at ttnmapper.org, if it is known there already. There is no default from the broker's address: an address such as `192.168.1.10` would mix up different networks and publish an internal address. Without a name the network id is absent and the profile cannot contribute to ttnmapper.org. | M | EVAL-08; OP-2, *decided 2026-12-22 (maintainer)* |
| REQ-F-025 | On connection loss the system shall reconnect automatically with exponential backoff (1 s … 60 s, jittered) for as long as a session is active; the reconnect state shall be visible. A certificate that is not accepted is retried like any other failure and shown with its subject and issuer, so that a Raspberry Pi that starts with a wrong clock recovers by itself. Only authentication and authorisation failures are terminal, and they are explained to the user; through the proxy (REQ-F-184) that is a stream code the proxy has not answered once in the session (FDS-3.6). | M | EVAL-14 |
| REQ-F-026 | Duplicate uplinks (same device and frame counter within 30 s) should be merged into one measurement. | C | Robustness |
| REQ-F-027 | MQTT 5 may be used where the broker offers it; TLS shall be the default (REQ-NF-020). | C / M | EVAL-10 |
| REQ-F-028 | A *generic MQTT/JSON* adapter with user-supplied JSON paths may be provided for network servers not natively supported. | C | REQ-F-008 |

### 6.4 Positioning

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-030 | Position sources, each a module of its own (REQ-NF-046): on Android the phone's own GNSS (GPS provider, with accuracy, altitude, speed, bearing and — where available — satellite count); on the desktop and the Raspberry Pi a receiver that sends NMEA on a serial port, either on a shield (Dragino LoRa/GPS HAT) or on USB; on all platforms a fixed position entered by hand, for a fixed installation or a place without reception. The user chooses the source and sees its live status in one form, in the settings and on the desktop also in the onboarding. Android may additionally offer the fused provider on builds with Play Services. While its receiver searches, a phone may show on the map about where it is, from the mobile network and Wi-Fi: only when the user has switched that on, and never for a measurement. | M | EVAL-15, REQ-P-004. *Changed 2026-12-22 (maintainer):* no replay file in the app (REQ-C-015); no gpsd ([ADR-0014](adr/ADR-0014-interfaces-as-modules.md) D6) |
| REQ-F-031 | A measurement placed by the app (REQ-F-190) shall be geo-tagged only when a fix lies within the **freshness window** (default 10 s, configurable 5–30 s) of its reception time (REQ-F-179); otherwise it is stored as *no position* and neither drawn nor uploaded. | M | EVAL-17. *Changed 2026-12-20:* the window counts from the reception time, no longer from the arrival in the app |
| REQ-F-032 | Each position shall record latitude, longitude, altitude, horizontal accuracy (m), HDOP and satellites when provided, fix time, speed and bearing when provided, and a source label (`gps`, `fused`, `network`, `nmea`, `car`, `manual`, and `node` for a position the node sent itself, REQ-F-190). | M | EVAL-15, ingress fields |
| REQ-F-033 | A fresh precise fix shall never be replaced by a coarser one. *Coarser* means that its accuracy is worse by more than a factor 3; such a fix is accepted only when the better one has expired. A fix whose accuracy is worse by less than that replaces the older one, since accuracy varies from fix to fix. Between sources a priority decides. | M | EVAL-15. *Changed 2026-12-22 (maintainer):* taken literally, the rule refused a 5 m fix after a 4 m fix for 10 s, about 280 m at 100 km/h |
| REQ-F-034 | A **GNSS indicator** shall show fix state, accuracy, satellites (if known) and fix age, and warn when accuracy exceeds 10 m (ttnmapper.org's documented quality guideline; the ingress API itself rejects only above 15 m, REQ-F-089) or the fix is stale. In a session that does not use the app's position (REQ-F-191) it shows the GPS state of the nodes instead. | M | EVAL-16; ttnmapper.org FAQ |
| REQ-F-035 | Speed and bearing should be stored per measurement for local analysis (not uploaded unless the ingress contract has fields for them). | S | |
| REQ-F-036 | The system may suggest enabling *experiment* mode when altitude or speed indicate a non-standard survey (e.g. > 200 km/h, or altitude far above the surrounding terrain). | C | ttnmapper.org FAQ |
| REQ-F-179 | **Position at the reception time:** a measurement placed by the app (REQ-F-190) shall be geo-tagged with the position the surveyor had at the uplink's reception time, taken from the message and derived from the session's fixes around that time (REQ-F-182): interpolated between a fix before and a fix after it that lie at most 2 s apart, else the nearest fix. An interpolated position takes the worse accuracy, the larger HDOP and the smaller number of satellites of the two fixes, so that the upload check (REQ-F-089) judges it no better than what was measured. It is not geo-tagged with the position at the moment the message reaches the app. Without a usable reception time (absent, or later than the arrival by more than 2 s) the position at arrival is used and the measurement is flagged. | M | Maintainer 2026-12-20 (RF engineer, §2): delivery takes typically 0.5–3 s, which moves a point 14–83 m at 100 km/h when the position is taken at arrival, as TTN Mapper v3 does (FDS-4.3) |
| REQ-F-182 | **Session track:** the fixes of a session (at most one per second) shall be kept with the session, so that uplinks — also those that arrive late after a gap — are geo-tagged at their reception time; the track is deleted with its session, may be included in the GeoJSON export (REQ-F-052) and is never uploaded. | M | REQ-F-179, ADR-0013 D6, REQ-NF-062 |
| REQ-F-190 | **Position per node:** each node of a profile shall have one of two position modes, according to what the node can do. *The app's position*, for a node without GPS: its measurements take the position of the phone (or of the receiver of the desktop or the Pi), as REQ-F-179 describes; such a node has to travel with the app. *The node's position*, for a node with GPS: its measurements take latitude, longitude and, when present, altitude, accuracy, HDOP and satellites from the payload that the network server has decoded, and never the app's position, also when a message holds no valid position; it is then stored as *no position*. The app shall recognise which mode fits from the node's first uplink with a decoded payload, show the mode with the node, and let the user change it; an uplink without a decoded payload decides nothing. When a node for which the app chose *the app's position* sends its first position, the app changes the mode to *the node's position*; a mode the user has set never changes by itself. Nodes of both modes may be mapped in one session. | M | Maintainer 2026-12-22. *Changed 2026-12-22:* a tracker whose first message holds no position no longer stays at the phone's place |
| REQ-F-191 | **No position of its own needed:** a session in which every mapped node sends its own position (REQ-F-190) shall not use the app's position: it starts without location permission and without a position source, and keeps no session track. | M | Maintainer 2026-12-22; REQ-NF-007, REQ-NF-062 |

### 6.5 Measurement processing rules

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-040 | Signal **level** and the colour scale shall be identical to TTN Mapper's: level = RSSI + min(SNR, 0); > −100 dBm red, > −105 orange, > −110 yellow, > −115 green, > −120 cyan, > −140 blue, otherwise/unknown black. | M | EVAL-17 |
| REQ-F-041 | A measurement's colour is the best level over its receptions; PB-only measurements are drawn as rings; a measurement without a known level is black. | M | EVAL-17 |
| REQ-F-042 | Gateway locations shall be validated (null island `\|lat\| < 1 ∧ \|lon\| < 1`, `\|lat\| > 90`, `\|lon\| > 180`); invalid locations produce no marker and no line but are kept in the data. | M | EVAL-17 |
| REQ-F-043 | The system shall maintain a **gateway registry** (per session and overall): id, EUI, network id, location and source, description, first/last seen, reception count, best level. | M | EVAL-22 |
| REQ-F-044 | Every successfully parsed uplink shall be stored, with or without position (flagged). An uplink whose metadata names no gateway is a good reception too: the network has received it. It is stored, drawn and uploaded like any other. | M | EVAL-17; maintainer 2026-12-22 |
| REQ-F-045 | Processing shall be **ordered and lossless**: messages are processed in arrival order through a bounded queue; bursts of at least 10 messages/s for 60 s shall not lose messages; queue depth is a diagnostic metric. | M | EVAL-04 |
| REQ-F-046 | **Experiment** mode is a per-session setting (flag and name, default `experiment_<installation-id>`) applied to stored and uploaded data. It is set before a session, applies to that session only and is off again after it; in a provisioning file (REQ-F-131) it applies to every session. | M | EVAL-17 |
| REQ-F-047 | Units and formats: frequency and bandwidth in Hz, times in UTC nanoseconds since epoch, EUIs as 16 upper-case hex characters, gateway ids as delivered (lower-case `eui-…` form kept), coding rate as delivered (`4/5`, `CR_4_5` normalised to `4/5`). | M | EVAL-24 |
| REQ-F-198 | **Power as reported:** the app shall show, store, export and upload every signal strength and every transmit power in dBm, as the gateway or the node's radio reports it. A transmit power, also one the user sets, is the output power of the radio. Antenna gain and the loss in cables and connectors are the responsibility of the engineer who set up the equipment: the app shall not ask for them, not correct for them, and not present a value as radiated power. The level of REQ-F-040 adds the SNR and nothing else. | M | Maintainer 2026-12-23: the mapper is a tool for engineers |
| REQ-F-201 | **Channel choice and channel test:** for a connected node that allows it the user may choose the channel of the uplinks, and may run a *channel test* at a fixed place: the same number of uplinks on each channel the network allows, in turn, with one data rate and one power. The app shows per channel, for one gateway of the user's choice, how many uplinks were sent and received, and RSSI and SNR. It takes the channels from the node, because the network may change them at any time, and says so when that happened during a test. The uplinks of a test count within the airtime budget (REQ-F-189); they stay in the app and its exports and are not uploaded. *After release 1.0.* | C | Maintainer 2026-12-24 (finding interference on single channels of a gateway; no upload and the order after release 1.0 proposed by Claude, accepted the same day); [ADR-0015](adr/ADR-0015-controlled-node.md) D14; REQ-NF-007 |

### 6.6 Storage, sessions, export and import

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-050 | Measurements, receptions, gateways, sessions and the upload queue shall be stored in a local database that survives application updates through versioned migrations. | M | EVAL-21 |
| REQ-F-051 | A **sessions screen** shall list sessions with start time, duration, profile, measurement count and upload status, and allow deleting one or all sessions after a confirmation that names the uploads still waiting. The running session cannot be deleted. *Delete all data* in the settings also removes profiles, keys and logs, and keeps the installation id (REQ-C-012). | M | Kept feature |
| REQ-F-052 | Sessions (one, several, all) shall be exportable as **CSV** (RFC 4180, UTF-8, header row, one row per reception with the complete column set of FDS §3.5) and as **GeoJSON** (one point feature per measurement with properties; optionally line features to gateways and a line feature for the session track, REQ-F-182). | M (CSV), S (GeoJSON) | EVAL-21. *Changed 2026-12-20:* the session track may be included |
| REQ-F-053 | Export shall use the platform's mechanism: Android storage access framework and share sheet; desktop file dialog; Pi a configurable export folder (e.g. a USB stick). Export is streamed and works for ≥ 100 000 rows. | M | EVAL-21 |
| REQ-F-054 | CSV files exported by TTN Mapper v3 or by Things Mapper may be imported for viewing on the map. | C | Continuity for existing users |
| REQ-F-055 | The system should warn when the database exceeds a configurable size and offer to export and delete old sessions. | S | Long-running kiosk |
| REQ-F-056 | The upload queue is part of the database (see REQ-F-082). | M | EVAL-23 |

### 6.7 Map and live view

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-060 | The map shall support pan and zoom (pinch, wheel, buttons), a *follow position* mode with auto-centre and a re-centre control, and shall show the own position with heading and accuracy circle from the same position source that geo-tags measurements. While no map state is stored (REQ-F-067) the first fix centres the map at street level. In a session that does not use the app's position (REQ-F-191) *follow* follows the newest point. | M | EVAL-20 |
| REQ-F-061 | Base maps: OpenStreetMap standard, greyscale and dark/night rendering, plus a user-configurable XYZ tile URL with attribution text. The map shall always show the attribution of the active source; tile requests shall carry an identifying User-Agent and go through a size-limited disk cache; at most two concurrent requests per host. | M | EVAL-19; OSMF tile usage policy |
| REQ-F-062 | *Withdrawn 2026-12-22* (maintainer). Was: the ttnmapper.org coverage overlay as a toggle with adjustable opacity. The app shows what it measured itself; see REQ-C-014. | — | EVAL-19; [ADR-0012](adr/ADR-0012-standalone-survey-tool.md) D5 |
| REQ-F-063 | Layers: measurement points (coloured, PB rings), reception lines to gateways (LoRdrive mode, toggle), gateway markers with id/description on tap, all toggleable. | M | Kept feature |
| REQ-F-064 | The map shall stay responsive with at least 20 000 measurement points, 20 000 lines and 200 gateway markers of the current session (see REQ-NF-003). | M | EVAL-18 |
| REQ-F-065 | Previously recorded sessions should be selectable for display on the map. | S | Stakeholder "private network operator" |
| REQ-F-066 | A legend (colour → level, black for −140 dBm and below or unknown) should be available as an overlay. | S | Accessibility |
| REQ-F-067 | Map state (centre, zoom, active layers, base map) shall persist across restarts. | M | Kept feature |
| REQ-F-068 | Pre-downloading tiles for an area for offline use may be offered, within the tile provider's policy. *On hold 2026-12-24* (maintainer): the public servers of OpenStreetMap, the source of the presets, forbid storing an area for offline use, and the app may count on a connection. The tile cache (REQ-F-061) stays. | C | Pi in areas without data; [OSMF tile usage policy](https://operations.osmfoundation.org/policies/tiles/), read 2026-12-24 |
| REQ-F-069 | Satellite or terrain imagery is available only as a user-configured source whose terms the user has accepted in the UI. | S | EVAL-19 |
| REQ-F-200 | **Map in the direction of travel:** while the map follows the own position, it may turn on a phone and in the car so that the direction of travel points up, as an option that is off by default. Without the option north is up. | C | Maintainer 2026-12-24: off by default (GUI-OP-3); users of other apps report motion sickness |
| REQ-F-202 | **Track on the map:** the map shall show the track of the session (REQ-F-182) as a faint line below everything else, with a gap where no position was known, and with a switch of its own that is on by default. It shows where the surveyor has been, with or without reception; it does not say that there is no coverage, because the node may not have sent. A session without a track (REQ-F-191) shows none. | S | Maintainer 2026-12-26: a road without reception could not be told from one that was never driven; REQ-C-014 |
| REQ-F-168 | **Gateway markers** shall be compact symbols that cover as little of the map as possible — no network logos — and shall never hide measurement points or the own position; gateways at almost the same place shall stay recognisable one by one (spread apart, or grouped with a count). | M | EVAL-37; maintainer 2026-12-20 |
| REQ-F-169 | Gateway markers shall be distinct and functional: a marker shows whether its gateway received the latest uplink or only earlier ones of the session, shows the gateway id beside it at zoom levels where the labels do not overlap, and opens the gateway's details when tapped (REQ-F-063). | M | EVAL-37; maintainer 2026-12-20 |
| REQ-F-180 | **Live view:** every uplink shall appear on the map as soon as it arrives (REQ-NF-002), at the place where it was sent (REQ-F-179), so that the surveyor — the RF engineer above all (§2) — can relate the point to the surroundings while still there. Until a fix later than the reception time has arrived, the point is drawn at the position projected from the last fix and moved to its final position within 2 s; storage and upload use only the final position. The newest point stands out until the next one arrives. | M | Maintainer 2026-12-20 (use case kept) |
| REQ-F-181 | **Late points:** an uplink that arrives more than the *live threshold* (default 10 s, configurable 5–60 s) after its reception time — for example one caught up after a connection gap — shall be drawn so that it is told apart from live points, and the last-packet indicator shall show the delivery delay. | M | Maintainer 2026-12-20; ADR-0013 D3, D6 |

### 6.8 Statistics and indicators

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-070 | Live **indicators** on the main screen: link state, GNSS state, age of the last packet, best RSSI/SNR and gateway count of the last packet, session packet count, session duration, upload queue length. | M | EVAL-16, EVAL-25 |
| REQ-F-071 | Session **statistics**: packets, packets without position, unique gateways, distance travelled (per node for nodes that send their own position, REQ-F-190), best/worst level, level histogram, per-gateway table (receptions, best level, maximum distance). | S | Kept feature, extended |
| REQ-F-072 | A **drive view** with large typography (readable at 1 m) showing the key indicators shall exist for car and Pi use. | M | Stakeholder "driver" |
| REQ-F-073 | A gateway list with distance and bearing from the current position should be available. | S | |

### 6.9 Upload and sharing

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-080 | The system shall upload geo-tagged measurements to the ttnmapper.org ingress API (`POST /android/v4`) with a JSON body byte-compatible with the TTN Mapper v3 contract (FDS §3.4), one measurement per request, with a User-Agent that identifies Things Mapper, its version and platform. | S | EVAL-24. *Changed 2026-12-20* ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md)): was M; ttnmapper.org is one optional target, built per the upload gate and offered while its endpoint answers (R-16) |
| REQ-F-081 | Upload to ttnmapper.org happens only after **explicit opt-in**, asked during onboarding by a build that contains this target, with a clear explanation of what is shared with whom. For the custom endpoint (REQ-F-085) switching it on is the opt-in. Both can be switched off at any time; the state is visible in the indicators. Switching an upload off — the consent, a target, or a profile's switch (REQ-F-086) — discards every item of it that has not been sent, after a confirmation that names their number; *Cancel* leaves the upload on. | M | EVAL-25; REQ-NF-023. *Changed 2026-12-22 (maintainer):* limited to the target it is about; reaches items that wait for a retry too |
| REQ-F-082 | Uploads shall use a **persistent queue**: store first, then upload; retry with exponential backoff; order preserved per session; survives restarts and network changes; queue length and last error are visible; the user can retry now or discard. An item that could not be delivered in 24 h, counting only time in which sending was possible, is *expired*. **Stop ends uploading:** when the user stops the session, a request already under way is completed and every other item that still waits is *discarded*, so that the queue is empty; the measurements stay on the device. In the detail of a stopped session *Upload again* puts its *discarded*, *expired* and *rejected* items in the queue once more, only when the user presses it. A crash or a power cut is not a stop: what waited then is sent after the next start. | M | EVAL-23. *Changed 2026-12-22 (maintainer):* "A stop shall be stop"; uploads used to go on after it |
| REQ-F-083 | The server response (`success`, `message`) shall be evaluated: non-success responses are recorded per measurement and surfaced in the diagnostics and — when repeated — as an indicator warning. | M | EVAL-23 |
| REQ-F-084 | The experiment flag and name shall be transmitted as `experiment`. | M | EVAL-17 |
| REQ-F-085 | An optional **custom endpoint** (HTTPS URL, optional bearer or basic authorisation header) shall receive the same JSON — or, for The Things Stack profiles, the uplink-message format of REQ-F-173 — subject to the same upload check (REQ-F-089); it is one target with one queue, whatever its format; an item is sent in the format that is set at that moment. A setting *Send measurements that fail the upload check* (default off) lets the user deliberately override the check for this endpoint only (REQ-NF-007); switching it on shows a brief warning; switching it off also withholds the items of failing measurements that are not yet sent. On desktop and Raspberry Pi the provisioning file (REQ-F-131) may set it. | S | Kept feature; REQ-NF-007; the one upload target that does not depend on ttnmapper.org (R-16, ADR-0012). *Decided 2026-12-22 (maintainer):* part of release 1.0 (07 §3) |
| REQ-F-086 | Each profile shall have a switch per upload target — *contribute to ttnmapper.org* and *send to my server* (the custom endpoint) — so that private networks can be surveyed without uploading. For a ChirpStack profile *contribute* can be switched on only when the network name is filled in (REQ-F-024). | S | Stakeholder "private network operator". *Changed 2026-12-22 (maintainer):* was for ttnmapper.org only |
| REQ-F-087 | The installation id (REQ-C-012, sent as `userid`) shall be shown in the settings and can be copied. It shall **not** be resettable by the user; a new id exists only for a new installation (reinstall, or the platform's *clear app data*). *Changed 2026-12-19:* was "shown and resettable"; a reset would let one installation escape the filtering that REQ-C-012 exists for. | M | REQ-C-012; transparency |
| REQ-F-088 | Upload concurrency shall be limited (≤ 2 parallel requests); a *Wi-Fi only* option may be offered: uploads then use only Wi-Fi or a wired network, and any other network counts as none. It asks for the kind of network, not whether it is metered, because Android can mark a mobile Wi-Fi router (MiFi) as metered. | M / C | Server load; maintainer 2026-12-22 |
| REQ-F-089 | **Upload check:** before an item for ttnmapper.org or the custom endpoint (REQ-F-085) is queued, the measurement shall be checked on the device against the validation rules of the ingress API at the commit pinned in [09](09-ttnmapper-v4-contract.md) §6 (satellites, accuracy, HDOP, position plausibility) — skipped for measurements with an experiment name, as the server skips them. A measurement that fails is stored, drawn and exported as usual but **not sent**: its upload state is *withheld* with the failed rule and value; it is counted separately from rejections, is not shown as an error and is never retried. The custom endpoint is treated the same way, so it receives exactly the measurements that ttnmapper.org would accept, unless the user has switched on its override (REQ-F-085). There is no override for ttnmapper.org: the server would reject the measurement anyway. | M | Doc 09 §6; REQ-NF-007; meaningful upload indicators |
| REQ-F-172 | **Endpoint not found or access refused:** when an upload target answers three consecutive requests with HTTP 404, 405 or 410, with HTTP 401 or 403 (*access refused*), or with an *unexpected answer* (REQ-F-174), in any mix — responses that say the endpoint does not exist or does not accept the request, not that the measurement is wrong — the system shall pause that target: it sends no further requests, the affected and later items stay queued (not rejected, not expired) for as long as the session runs (REQ-F-082), and the user is told once that uploads to that target are paused, why, and that the measurements are kept. A paused target is probed with the oldest waiting item, at the first item of a mapping session and at most once every 24 h; any other response except HTTP 429 ends the pause, as do the user's *retry now* and a change of the target's URL, authorisation or headers. The pause survives restarts and applies to each target on its own. **No answer at all:** while a target only fails to answer (timeout, connection error, HTTP 5xx, or HTTP 429, *too many requests*) although the device has a network, the system shall try only its oldest waiting item, and after 24 h without any other answer it shall pause the target in the same way; a probe without an answer keeps the pause. | M | EVAL-33; REQ-NF-007; R-16. *Changed 2026-12-20*: unexpected answers count too (REQ-F-174); then 401 and 403 too, and a changed target ends the pause. *Changed 2026-12-22*: a target that does not answer at all (REQ-C-014); then HTTP 429 no longer releases the queue |
| REQ-F-173 | **Uplink-message format:** for The Things Stack profiles the custom endpoint (REQ-F-085) shall offer, besides the `/android/v4` JSON, an uplink message in The Things Stack's structure that carries the measurement's position (REQ-F-190) as `decoded_payload` (`latitude`, `longitude`, and when known `altitude`, `hdop`, `sats`, `accuracy`) and only the members a mapping service needs (FDS-10.6), with user-defined request headers whose values may contain `{experiment}`. The endpoint URL and the header values are stored and shown as secrets (REQ-F-170). | S | [ADR-0012](adr/ADR-0012-standalone-survey-tool.md) D3; REQ-NF-007 |
| REQ-F-174 | **Upload success rule:** the system shall mark an upload *done* only on an answer from an upload endpoint: for ttnmapper.org an HTTP 2xx with a JSON body whose `success` is `true`; for the custom endpoint an HTTP 2xx whose body is not an HTML page and, when it is JSON with a `success` member, has `success: true`. Upload requests shall not follow redirects. Any other 2xx answer, and every 3xx, is an *unexpected answer*: the item is retried, neither *done* nor *rejected*, and the answer counts towards the pause of REQ-F-172 (FDS-10.2). | M | A web server's catch-all page answers HTTP 200 for any path (`memory/gotcha-log.md`, 2026-12-20); FDS-10.4 had no success rule; REQ-NF-007 |

### 6.10 Notifications and alerts

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-090 | An optional sound (and, on phones, vibration) on every received packet shall exist, with a sound picker on Android. | M | Kept feature |
| REQ-F-091 | Alerts for *GNSS lost > 30 s*, *link down > 30 s* and *no packet for N minutes* (N configurable) should be shown visually and optionally audibly. | S | Stakeholder "driver" |
| REQ-F-092 | Android shall show a persistent notification while mapping (REQ-F-011). | M | Platform rule |

### 6.11 Settings and onboarding

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-100 | A first-run **onboarding** shall explain the purpose, show what data is collected and shared, obtain the upload consent where the build contains the ttnmapper.org target (REQ-F-081), request permissions with a rationale — on the desktop choose the position source (REQ-F-030) — and create the first profile. | M | EVAL-25 |
| REQ-F-101 | Settings shall cover: profiles; position source (REQ-F-030); mapping (freshness window, accuracy warning threshold, experiment); map (base map, custom source, layers, legend); upload (consent, custom endpoint with its format and headers, Wi-Fi only); storage (size limit, export folder of the kiosk, *Delete all data*); alerts and sounds; display (theme light/dark/auto, keep screen on, units); diagnostics; about (version, licence, third-party notices, installation id). | M | |
| REQ-F-102 | All user-visible strings shall be externalised; English is the baseline and a Dutch translation should be provided. | M (infrastructure) / S (nl) | EVAL-25 |
| REQ-F-103 | Metric units by default; imperial distance/speed may be offered. | C | |
| REQ-F-197 | **Two levels of detail:** the app shall show by default only the settings most users need, and with one switch, *Show all settings*, every parameter it has. The switch changes what is shown, never a value or what the app does. A setting that differs from its default is always shown, and warnings are the same at both levels. | S | Maintainer 2026-12-23: the mapper is a tool for engineers, but not only for them (§2) |

### 6.12 Diagnostics and support

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-110 | A **diagnostics** screen shall show connection events, parse-error and queue counters, last upload results and the position source details. | M | EVAL-16, EVAL-23 |
| REQ-F-111 | A **bug-report bundle** (versions, platform, redacted logs, optional last raw messages with credentials removed) shall be exportable/shareable; secrets are masked wherever they could appear. | M | EVAL-11 |
| REQ-F-112 | Logging shall be structured with levels; no secret shall be logged at any level. | M | EVAL-11 |

### 6.13 Car mode (Android Auto)

Car mode is part of the **Paid edition only** (REQ-F-160).

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-120 | The Android Auto experience shall show an app-drawn map with the current session's measurements and gateways next to a pane with the large indicators, with *Start/Stop* as its action, using the Car App Library's `MapWithContentTemplate` in the POI category; night mode follows the host. A session can be started and stopped from the car, also while the phone is locked. | M (phase 3) | ADR-0004. *Changed 2026-12-22 (maintainer):* start with a locked phone |
| REQ-F-121 | A fallback set of map-less templates (list/grid of indicators and recent packets) shall be implemented so that the car experience can ship in the IoT category if the POI submission is refused. | S | Play review risk |
| REQ-F-122 | The car UI shall never require text entry; profile choice is limited to saved profiles; the packet sound can be switched on and off. | M | Car app quality guidelines |
| REQ-F-123 | The car-provided location (Car App Library `CarHardwareLocation`) may be used as position source when available and better than the phone's. | C | |
| REQ-F-124 | Audio cues in the car may be offered, respecting audio focus. | C | |

### 6.14 Kiosk / dedicated device mode (Raspberry Pi)

*Timing* ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md)): the
requirements of this section apply from release 1.1.

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-130 | A **kiosk mode** shall run full screen without window decorations, with a touch layout for 800×480, an on-screen touch keyboard of the app itself wherever something has to be entered, autostart via systemd and optional auto-start of mapping. | M | REQ-P-004 |
| REQ-F-131 | Headless **provisioning** through a configuration file (documented format) including profiles; secrets are read from a file with restricted permissions or from an environment variable and never written back in clear text. | M | Stakeholder "fixed-installation builder" |
| REQ-F-132 | GNSS from the receiver on the shield or on USB, with its status; if the system clock is not synchronised, local timestamps shall be flagged (measurement time comes from the network server). | S | |
| REQ-F-133 | The kiosk shall tolerate intermittent connectivity (mobile hotspot, LTE dongle): the session continues, uploads queue, tiles come from cache. | M | REQ-F-025, REQ-F-082 |
| REQ-F-134 | The settings of the kiosk shall offer *Sessions*, *Exit* and *Shut down*; the last two ask for a confirmation, and *Shut down* first stops a running session (REQ-F-082). *Shut down* is how the user switches the Raspberry Pi off; the kiosk offers no other way. The kiosk opens no browser: a link is shown as a QR code. | M | Maintainer 2026-12-22. *Changed:* was C and a long press on a title the kiosk does not show |
| REQ-F-135 | A local read-only status web page for headless monitoring may be offered. | C | |
| REQ-F-192 | **Power supply of the kiosk:** when the Raspberry Pi has a UPS, the kiosk may show that it runs on battery, since when and how full the battery is, and that the UPS is shutting the computer down, with the reason. The mapper is then ended in order. A program outside the mapper knows the UPS board and shuts the computer down; the kiosk reads its status through one documented contract ([document 12](12-power-status.md)), the same for every board. What is waiting for upload survives such a shutdown (REQ-F-082). Without a UPS nothing is shown or missing. *After release 1.1.* | C | Maintainer 2026-12-23; [ADR-0014](adr/ADR-0014-interfaces-as-modules.md) D7 |
| REQ-F-199 | **Dimming at night:** the kiosk may dim its display from sunset to sunrise, as an option that is off by default, with a brightness the user chooses. It never makes the display so dark that it cannot be read, and shows it at full brightness when it does not know whether it is night. The option is offered only where the display can be dimmed. *After release 1.1.* | C | Maintainer 2026-12-23; REQ-NF-031 |

### 6.15 Developer tooling

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-140 | A **replay tool** shall publish recorded uplink messages to an MQTT broker with their original timing and serve a matching position track (GPX/NMEA) as the NMEA sentences of a serial receiver, for integration tests and UI work without hardware. It is a tool for developers and part of no app package (REQ-C-015). | M (development) | EVAL-30 |
| REQ-F-141 | *Withdrawn 2026-12-22* (maintainer): no demo or replay data in the app, see REQ-C-015. Was: desktop and debug builds should offer an in-app *demo/replay* mode using the same mechanism. | — | |

### 6.16 Editions and monetisation

Maintainer decision of 2026-10-24, recorded in
[ADR-0007](adr/ADR-0007-editions-and-monetisation.md). Purpose: the apps pay
for their own store presence (Google Play registration 25 USD once, Apple
Developer Program 99 USD per year). The editions differ only in
advertisements and in the car experience; everything a surveyor does on the
phone, tablet, desktop or kiosk is the same.

*Timing* ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md), 2026-12-20): release 1.0 is the Free build on
Android without advertising code (empty ad slots), billing or upgrade
entry; the requirements of this section apply from release 1.2, which brings
the Paid edition with Android Auto.

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-150 | The mobile applications shall be published per store platform in two **editions**: *Free*, which shows advertisements, and *Paid*, which shows none. Android (Google Play) gets both editions; iOS (App Store) gets both when the iOS shell is built (REQ-P-009). | M | ADR-0007 D1 |
| REQ-F-151 | Both editions shall be functionally identical on phone and tablet: every profile, mapping, map, statistics, export, import, upload, alert, settings and diagnostics function is available in both. The only differences are: advertisements (Free), the start screen (Free, REQ-F-162), the upgrade entry (Free), the import from the Free edition (Paid), **Android Auto (Paid only, REQ-F-160)**, application id, name/icon badge and store listing. | M | ADR-0007 D1 |
| REQ-F-152 | Editions shall be built from the same source with the edition as a build-time setting; the Paid edition shall contain no advertising code, no ad SDK and no advertising permission; the Free edition shall contain no car service. There is no runtime unlock. | M | ADR-0007 D1 |
| REQ-F-153 | **Ad placement:** ads appear only as banners in reserved slots on secondary screens (sessions, session detail, statistics, profiles, settings, diagnostics, about) and on the map screen while no session is running. Never: on the map or drive view while a session runs, in notifications, on the lock screen, in widgets, in onboarding, permission or error dialogs; no interstitial, full-screen, rewarded, video or audio ads (the Free start screen of REQ-F-162 is a notice without sponsor or third-party content, not an ad); a slot keeps ≥ 48 dp distance from the Start/Stop control and the map controls and never covers the map attribution. | M | Driver safety; Google Play ads policy; ADR-0007 D2 |
| REQ-F-154 | **Ad privacy:** the ad source shall receive no location, measurement, gateway, device, profile or installation-id data; only non-personalised ads are requested; on iOS no tracking that requires App Tracking Transparency; the Paid edition makes no ad-related network request. | M | REQ-NF-022, REQ-NF-062; ADR-0007 D3 |
| REQ-F-155 | *Withdrawn 2026-10-24.* No ad consent step: the sponsor catalogue (REQ-F-159) reads and stores nothing on the device for advertising. To be re-instated only if an ad source that needs consent is ever adopted through a new ADR. | — | OP-7, ADR-0007 D4 |
| REQ-F-156 | Ads load only while a slot is visible, refresh at most once per 60 s, and collapse their slot silently on failure, no fill or offline state; ad traffic shall stay below 1 MB per hour of foreground use and must not keep the device awake. | M | REQ-NF-005 |
| REQ-F-157 | The Free edition shall promote the Paid edition only through the start screen (REQ-F-162) and a *Get the ad-free edition with Android Auto* entry in settings and about that opens the Paid edition's store listing; no other pop-ups, reminders or entries on the mapping screens. | S | ADR-0007 D2a, D6 |
| REQ-F-158 | The Paid edition shall offer a one-time (repeatable) import of profiles (without secrets), sessions with their data, pending uploads and settings from a Free edition installed on the same device, without double uploads. The installation id is **not** imported: the Paid edition has its own (REQ-C-012), and imported sessions keep the id of the installation that recorded them. *Changed 2026-12-19:* the id was imported before. | S | ADR-0007 D6, REQ-C-012 |
| REQ-F-159 | Advertisements shall come only from the project's signed **sponsor catalogue** (OP-7), behind a port so that the slot component is the only UI code involved; ad-network, analytics and tracking SDKs are not used (they are also outside the additional permission, REQ-C-001). *About* links to a *Become a sponsor* page. | M | ADR-0007 D4 |
| REQ-F-160 | The **Android Auto** experience (REQ-F-120…124) shall be available in the **Paid edition only**; the Free edition does not register with Android Auto and therefore never appears on a car screen. | M | Maintainer decision; car app quality guidelines AD-1, NA-1 |
| REQ-F-161 | Desktop and Raspberry Pi builds are distributed free of charge outside app stores, contain no advertisements and include all functions of their platform. | M | ADR-0007 D7 |
| REQ-F-162 | **Free start screen:** at every start of the app from the launcher the Free edition shall show a start screen stating that this is the Free edition and that the Paid edition (€6 once, shown in the buyer's currency where known) removes the banners and this screen and adds Android Auto, with *Buy the Paid edition* (opens its store listing) and *Continue with Free*, both available immediately (no countdown), and one line linking to the cost page (REQ-F-163). It is not shown when the app returns from the background, when it is opened from the mapping notification or while a session runs; at the very first start the onboarding's *Welcome* step carries the same notice. It contains no sponsor or third-party content. | M | Maintainer decision; ADR-0007 D2a |

### 6.17 Cost awareness and voluntary support

Maintainer decisions of 2026-10-24, recorded in
[ADR-0008](adr/ADR-0008-cost-awareness-and-support.md); the figures are in
[08 Costs and funding](08-costs-and-funding.md). *Timing* ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md)):
the requirements of this section apply from release 1.2, like §6.16.

| ID | Requirement | Prio | Rationale |
|---|---|---|---|
| REQ-F-163 | **Cost page:** *About* shall contain *What Things Mapper costs*, showing this year's costs, the share covered, open investments, the date of the figures and the note that development time is volunteered, taken from the signed funding data (REQ-F-167); offline it shows the last cached figures with their date. | M | ADR-0008 D1 |
| REQ-F-164 | **Why this update:** every release note (store *What's new*, GitHub release, changelog) and the in-app *What's new* in *About* shall contain a *Why this update* line naming the mandatory platform work in the release (or "feature release" when there is none); no pop-up is used for it. | M | ADR-0008 D2 |
| REQ-F-165 | **Yearly thank-you card:** at most once per 12 months — and only after ≥ 30 days and ≥ 3 sessions since installation — when the user stops a session while not moving (last speed < 5 km/h or unknown), the app shall show a card with the user's own figures of the last 12 months (sessions, distance, packets, gateways; computed on the device), one line on the yearly costs and their coverage, and the buttons *Support* and *Not now*. Never while a session runs, never on the car screen, never at app start, not while the user is a supporter (REQ-F-166). All editions and builds. | M | ADR-0008 D3 |
| REQ-F-166 | **Voluntary support:** store builds shall offer an optional yearly supporter subscription and one-off tips through the store's billing — yearly supporter €5 per year, tips €2, €5 and €10 (decided 2026-10-24) — with restore and a link to manage or cancel the subscription; `foss`, desktop and Raspberry Pi builds shall open the maintainer's GitHub Sponsors page instead. Support unlocks no function and removes neither banners nor the start screen; it shows a thank-you badge in *About* and suppresses the yearly card while active (store builds) or for 12 months after tapping *Support* (other builds). | M | ADR-0008 D4 |
| REQ-F-167 | **Funding data:** cost figures shall come from a signed funding file published with the sponsor catalogue (doc 08 §6): fetched at most once per 24 h and only when a screen needs it, signature-verified, without identifiers, cached with its date; the Paid edition fetches the funding file but never the sponsor catalogue. | M | ADR-0008 D1 |

## 7. Non-functional requirements (REQ-NF)

### 7.1 Performance

| ID | Requirement | Prio |
|---|---|---|
| REQ-NF-001 | Cold start to interactive map: ≤ 3 s on a 2022-class mid-range phone, ≤ 8 s on Raspberry Pi 4, ≤ 12 s on Raspberry Pi 3B. *Changed 2026-12-23:* value for the Pi 3B (OP-6). | M |
| REQ-NF-002 | Latency from the arrival of an uplink in the app, from any source, to its point being visible — provisional points included (REQ-F-180): ≤ 500 ms (p95) on phone, ≤ 1 s on Pi 4. *Changed 2026-12-20:* was "from MQTT receipt". | M |
| REQ-NF-003 | Map interaction: ≥ 30 fps on phone, on the Raspberry Pi 3B ≥ 15 fps while panning and ≥ 10 fps while zooming, ≥ 15 fps on the Pi 4, both at 800×480; with 20 000 points, 20 000 lines and 200 gateway markers loaded. *Changed 2026-12-23 (maintainer):* values for the Pi 3B (OP-6); 720×1280 dropped. | M |
| REQ-NF-004 | A session of 50 000 measurements shall not exhaust memory (heap ≤ 256 MB on phone; on the Raspberry Pi 3B the whole application ≤ 400 MB of resident memory, so that it fits beside the system in 1 GB without swapping); the writes of one uplink are one transaction. | M |
| REQ-NF-005 | Battery: a one-hour phone session, screen off, one uplink per 10 s, shall consume ≤ 8 % of a 4 500 mAh battery (target, verified in field test). | S |
| REQ-NF-006 | Tile traffic: cache hits never re-download; ≤ 2 concurrent downloads per tile host; no bulk download without explicit user action (REQ-F-068). | M |
| REQ-NF-007 | **Resource economy** (maintainer principle, 2026-12-20): resources on the path — the device's battery and data, the networks and the receiving servers — are not unlimited, and sending for the sake of sending wastes all of them. Data that cannot serve its purpose, such as a measurement the receiver is certain to reject, shall be held back by default. The only exception is a switch with which the user deliberately overrides this for one target; switching it on shows a brief warning. Where the switch is set in a provisioning file, writing the file is the deliberate act and the warning is shown in the settings and diagnostics instead. Where the receiver discards the data in any case (ttnmapper.org, REQ-F-089), there is no such switch. | M |

### 7.2 Reliability

| ID | Requirement | Prio |
|---|---|---|
| REQ-NF-010 | **Nothing received is lost.** Every uplink the app has parsed is stored on the device, except at most the one in flight when the process is killed, and stays there until the user deletes it. Every stored measurement that was meant for an upload target is either uploaded at least once or shows why not: *withheld* by the upload check (REQ-F-089), *rejected* by the server, *expired* after 24 h of attempts, or *discarded* — by the user, by *Stop* (REQ-F-082), by switching the upload off (REQ-F-081) or because the target is gone (REQ-C-014). *Changed 2026-12-22:* was "is eventually uploaded", which discard and expiry contradict. | M |
| REQ-NF-011 | Sessions survive network changes (Wi-Fi ↔ mobile), restarts of the broker or the proxy and device sleep; reconnection is automatic and indefinite (REQ-F-025). | M |
| REQ-NF-012 | Crash-free session rate ≥ 99.5 %; the kiosk process is supervised (systemd restart) and goes on with a new session (REQ-F-013). | M |
| REQ-NF-013 | Database migrations are tested from every released schema version; where the import of REQ-F-054 is built, a CSV export comes back through it without loss of the exported columns. | M |

### 7.3 Security and privacy

| ID | Requirement | Prio |
|---|---|---|
| REQ-NF-020 | TLS is the default for MQTT and HTTP; certificates are validated against the platform trust store; a custom CA can be configured per profile; plaintext connections require a per-profile acknowledgement and are marked in the UI. | M |
| REQ-NF-021 | Secrets (API keys, passwords, stream codes) are stored in platform secure storage (Android Keystore-backed encryption; Linux: Secret Service/libsecret when available, otherwise a file with mode 0600 and a warning), masked in the UI, never logged, never included in bug reports — not in part either, and for the custom endpoint also not the header values and what follows the host in its URL — and never exported, except the secret of one profile when the user ticks *Include key* after the warning (REQ-F-006). The platform's backup and device transfer take nothing along: neither secrets nor recorded data move to another device by themselves; the user exports them (REQ-F-006, REQ-F-052). A secret that can no longer be read shows as *not set*. | M |
| REQ-NF-022 | Data minimisation: uploads contain only the contract fields; the installation id is a random UUID; no analytics or crash-reporting SDK that sends data to third parties; advertising exists only in the Free edition and only under REQ-F-153, 154, 156 and 159 (no location or measurement data reaches an ad source). | M |
| REQ-NF-023 | Transparency: a privacy page in the app and in the documentation describes stored and shared data; the Google Play Data Safety declaration matches it; the user can export and delete all data. | M |
| REQ-NF-024 | Supply chain: dependencies are pinned, come from Maven Central or Google's repository (no JitPack in release builds), and a licence report is generated per release. | S |

### 7.4 Usability and accessibility

| ID | Requirement | Prio |
|---|---|---|
| REQ-NF-030 | The primary action and the indicators are reachable without navigation; touch targets ≥ 48 dp; body text ≥ 14 sp, indicators ≥ 24 sp in the drive view; colour is never the only carrier of information (legend labels, ring shape for PB-only). | M |
| REQ-NF-031 | **Day and night:** a high-contrast light theme for sunlight and a dark theme for night driving, on every platform, the Raspberry Pi included (maintainer, 2026-12-23). The user chooses *Light*, *Dark* or *Auto*, the default. *Auto* follows the setting of the system, in the car that of the car, and on the kiosk, which has no such setting, sunset and sunrise. A change during a session interrupts nothing. | M |
| REQ-NF-032 | The car UI meets the Android for Cars app quality guidelines (driver distraction, no manual text entry, template use). | M (phase 3) |
| REQ-NF-033 | All Android controls carry accessibility labels (TalkBack); focus order is logical. | S |
| REQ-NF-034 | Dates, numbers and units follow the device locale; text expansion of 30 % (translations) does not break layouts. | S |

### 7.5 Portability and maintainability

| ID | Requirement | Prio |
|---|---|---|
| REQ-NF-040 | Core, data, network, map and UI modules are common Kotlin without platform APIs; platform code sits behind interfaces in dedicated modules (REQ-P-005). | M |
| REQ-NF-041 | Unit-test line coverage of the core ≥ 80 %; every mapped protocol field is covered by at least one recorded fixture. | M |
| REQ-NF-042 | Static analysis (ktlint, detekt) and all tests run in CI on every pull request; the default branch is always green. | M |
| REQ-NF-043 | A new network-server adapter is added without modifying pipeline, storage, map or upload code (REQ-F-008); proven by the generic adapter (REQ-F-028) or a review checklist. | S |
| REQ-NF-044 | Developer documentation (module overview, adapter guide, build and release) and user documentation per platform are maintained with the code. | M |
| REQ-NF-045 | Code shared between the Linux, Android and iOS shells (core, data, network, map, UI, ads, support) shall be developed as libraries in a build of their own that depends on no application shell; each library shall be tested as a library on every target (JVM for Linux, Android, iOS on a macOS CI runner), and the shells shall reuse the libraries without modification ([ADR-0009](adr/ADR-0009-shared-libraries.md)). | M |
| REQ-NF-046 | Every interface to the outside shall be a module of its own behind a port — each network source (The Things Stack over MQTT, ChirpStack over MQTT, The Things Stack and ChirpStack through the proxy), each kind of node (the unconnected node, and the node interface over each connection), each position source (the phone's own receiver; a receiver on a serial port or USB), the power supply (the status of a UPS) and each upload target (TTN Mapper for The Things Stack networks, TTN Mapper for ChirpStack networks, custom endpoint in the uplink-message format *v3* and in the TTN Mapper *v4* format). A build includes or leaves out an interface by its list of interface modules alone; no other module names an interface module ([ADR-0014](adr/ADR-0014-interfaces-as-modules.md)). | M |
| REQ-NF-047 | No module shall assume a single active profile, node, network source or upload target: interfaces are created per configured instance, so that several nodes, each with its own network source and upload targets (REQ-F-178), need no restructuring ([ADR-0014](adr/ADR-0014-interfaces-as-modules.md)). | M |
| REQ-NF-048 | The mapper software shall be independent of the node, its LoRaWAN stack and its radio hardware. The base case is a node that travels along without any connection to the mapper; every build supports it, the kiosk on the Raspberry Pi included, and no function that works with it may come to need a connection. The mapper contains no LoRaWAN stack and no radio driver, keeps no LoRaWAN keys — it only passes them on when it sets a node up (REQ-F-193) — and knows a connected node only through one documented *node interface*, the same for every stack, radio and connection. Exchanging the stack or the hardware needs no change in the mapper ([ADR-0016](adr/ADR-0016-node-interface.md); the contract is [document 11](11-node-interface.md)). | M |

### 7.6 Observability

| ID | Requirement | Prio |
|---|---|---|
| REQ-NF-050 | Counters (messages, parse errors, queue depth, uploads ok/failed/withheld per reason, reconnects) and structured logs with levels are available in the diagnostics screen; on desktop/Pi logs rotate with a size cap. | M |

### 7.7 Compliance

| ID | Requirement | Prio |
|---|---|---|
| REQ-NF-060 | Google Play: current target API, minimal permissions (no `AD_ID` in any edition), declared foreground-service type with justification, accurate Data Safety form per edition (advertising for Free; purchase history where store billing is used) and "contains ads" declaration for Free, no restricted battery-exemption prompt unless policy-compliant. | M |
| REQ-NF-061 | OpenStreetMap: attribution displayed, OSMF tile usage policy respected (UA, caching, concurrency); other tile providers only under their terms. | M |
| REQ-NF-062 | GDPR: location traces linked to an installation id are personal data — consent, export and deletion are provided; no server-side storage by Things Mapper itself. | M |
| REQ-NF-063 | App Store (phase 4): privacy nutrition label per edition, privacy manifests of all included SDKs, no App Tracking Transparency prompt because nothing is tracked. | M (phase 4) |
| REQ-NF-064 | Before monetised publication the trader status (EU Digital Services Act) is declared on each store, and the Data Safety / privacy declarations match each edition's actual behaviour. | M |

## 8. Constraints (REQ-C)

| ID | Constraint | Source |
|---|---|---|
| REQ-C-001 | Licence GPL-3.0-only for the whole repository; all runtime dependencies GPL-3.0-compatible, except store and platform vendor libraries covered by the additional permission in license.md (never advertising, analytics or tracking libraries); SPDX headers in sources. | [ADR-0001](adr/ADR-0001-license.md), EVAL-31 |
| REQ-C-002 | The upload contract of ttnmapper.org (`/android/v4`), written down in [09 Interface contract](09-ttnmapper-v4-contract.md), is external and fixed; changes are coordinated with the TTN Mapper maintainer; the new User-Agent and expected volumes are announced before a release offers the ttnmapper.org target (OP-1); no release waits for it ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md)). | EVAL-24 |
| REQ-C-003 | Core functionality must not depend on Google Play Services; an F-Droid-compatible Android build must be possible; Play-Services libraries are limited to the `play` variants and their absence must not affect any function. | REQ-P-008, ADR-0007 |
| REQ-C-004 | Technology stack: Kotlin Multiplatform with Compose Multiplatform for all shells except the car templates. | [ADR-0002](adr/ADR-0002-technology-stack.md) |
| REQ-C-005 | The car experience is built with the Android for Cars App Library for Android Auto; an Android Automotive OS build is a packaging variant, not a separate design; the car experience is part of the Paid edition only (REQ-F-160). | [ADR-0004](adr/ADR-0004-car-platform.md) |
| REQ-C-006 | No third-party logos or trademarks in the product; own name and icon. | EVAL-26, EVAL-31 |
| REQ-C-007 | Tile providers' terms (OSMF, any user-configured provider) are respected; imagery providers are not shipped as presets. | EVAL-19 |
| REQ-C-008 | Raspberry Pi packages must be reproducible in CI (arm64 runner, cross-build container or documented on-device build); desktop and Raspberry Pi packages must install on every supported release of REQ-P-003 and REQ-P-004, from the oldest to the newest (package dependency names differ between releases); Compose for Desktop needs an X11/XWayland session on the Pi. | REQ-P-003, REQ-P-004 |
| REQ-C-009 | No source code from ttnmapper-android-v3 is copied into `lib/` or `app/`; behaviour, protocols, the upload contract and the rules are implemented from the design documents. Upstream test fixtures are kept, with attribution, in a marked test-only directory that never becomes part of a distributed binary. This is the basis of licence route L-A (ADR-0007), chosen 2026-10-24. No code is copied from projects with incompatible licences. *Note 2026-12-19:* TTN Mapper's author has permitted reuse of the original (§1.3); this constraint stays until OP-12 confirms that the permission also covers the additional permission in license.md. *Changed 2026-12-22:* `lib/` named too; most code lives there since ADR-0009. | [license.md](../license.md), ADR-0007 D5 |
| REQ-C-010 | Monetised store publication requires a Google Play payments profile, the Apple Paid Applications agreement and the EU Digital Services Act trader declaration on both stores (the stores display the publisher's contact details); the Paid edition costs €6 once, the yearly supporter €5 per year, tips €2 / €5 / €10 (nearest store price points; other currencies as converted by the stores). | ADR-0007 D8, ADR-0008 D5 |
| REQ-C-011 | Payment rules: in store builds every purchase (Paid edition, supporter subscription, tips) goes through the store's billing, and no link to outside payment appears inside the app; external payment links (GitHub Sponsors) appear only in the `foss`, desktop and Raspberry Pi builds and on the project website. | Google Play payments policy, App Store guidelines; ADR-0008 D4 |
| REQ-C-012 | **Unique installation id** — the mandatory condition of the TTN Mapper author's permission (§1.3). Every installed copy of Things Mapper (each edition on each device, each desktop or Raspberry Pi installation) shall create one random identifier on its first start and send it as `userid` with every measurement it uploads to ttnmapper.org. The identifier shall never be shared between installations: it is not copied by backups or device-to-device transfer, profile export or QR codes, provisioning files, the Free → Paid import or a cloned Raspberry Pi image, and it cannot be reset (REQ-F-087). Measurements keep the id of the installation that recorded them. Format and rules: FDS §3.8. | Permission of JP Meijers, 22–23 September 2026 |
| REQ-C-013 | Things Mapper shall ship no preset, default or example that points uploads to a service of a third party unless its operator has agreed (OP-14); ttnmapper.org is covered by OP-1. The user may configure any endpoint. | [ADR-0012](adr/ADR-0012-standalone-survey-tool.md) D3 |
| REQ-C-014 | **Prepared for the end of ttnmapper.org:** the optional upload (REQ-F-080) is the only connection between Things Mapper and ttnmapper.org. The app shall fetch no coverage, gateway or other data from it and show none. Every other function shall work unchanged when the service is gone. A release shall be able to leave the upload target out without changes elsewhere; the user is then told once, items still waiting for it are *discarded*, and the measurements stay on the device. | [ADR-0012](adr/ADR-0012-standalone-survey-tool.md) D5; maintainer 2026-12-22; R-16 |
| REQ-C-015 | **No demo or replay data in the app:** the app collects data. What it stores as a measurement comes from a network server while a session runs, with a position measured by a position source, sent by the node or entered by the user as a fixed position. It contains no demo mode, no replay source and no sample data. Recordings are replayed only by the developer tool (REQ-F-140) and in automated tests, which upload to a stub server only. Imported sessions (REQ-F-054) are marked as such and never uploaded. | Maintainer 2026-12-22 ("the app is a data collector"); 09 §9 obligation 7 |

## 9. Success targets (TGT)

| ID | Target | Measured how |
|---|---|---|
| TGT-01 | Feature parity: every "Keep" item of the evaluation's disposition table works on Android in release 1.0 and on the Linux desktop in release 1.1; the upload to ttnmapper.org counts only while that service accepts uploads (ADR-0012). | Test plan, parity checklist |
| TGT-02 | Field validity: in a one-hour drive test, ≥ 99 % of the uplinks received by the app are stored, ≥ 99 % of the geo-tagged ones that pass the upload check (REQ-F-089) are uploaded within 5 min of connectivity while the session runs, and they appear on ttnmapper.org within 24 h (while ttnmapper.org accepts uploads, ADR-0012). | Field test protocol (TC-F) |
| TGT-03 | Side-by-side equivalence: with one node and two phones side by side, Things Mapper and TTN Mapper v3 store the same measurements (± duplicates), counted over the uplinks that both apps received. For every measurement that Things Mapper uploads, its JSON differs from v3's only in these members: `useragent`; `userid` (each installation has its own id, REQ-C-012); the position with `altitude`, `accuracy_meters` and `accuracy_source`, because the phones measure for themselves and Things Mapper takes the position at the reception time (REQ-F-179), on the track, earlier by about speed × delivery delay; `satellites` and `hdop`, which v3 never fills; `port`, which v3 sends as 0 when the uplink has none; `time`, which v3 cuts to whole milliseconds; and `network_id` for ChirpStack, which v3 leaves out (REQ-F-024). Measurements that fail the upload check are withheld by Things Mapper by design (REQ-F-089, REQ-NF-007) while v3 sends them; they do not count against this target. *Changed 2026-12-22:* the list of differences is complete now. | Comparison test |
| TGT-04 | Raspberry Pi 3B with the kiosk at 800×480: cold start ≤ 12 s, with 20 000 points ≥ 15 fps while panning and ≥ 10 fps while zooming, full session over 4 h without restart and without swapping. Raspberry Pi 4: the same session, cold start ≤ 8 s and ≥ 15 fps. | Bench test |
| TGT-05 | Android Auto in the Paid edition passes the car app quality checklist on the Desktop Head Unit and on at least one real head unit. | Checklist, DHU test |
| TGT-06 | Quality gate: core coverage ≥ 80 %, static analysis clean, zero open High-severity defects at each release. | CI, issue tracker |
| TGT-07 | Battery: ≤ 8 % per hour (REQ-NF-005). | Field test |
| TGT-08 | Extensibility: a further adapter (the generic MQTT/JSON one) is implemented by following the adapter guide without touching pipeline, storage, map or upload code. | Review |
| TGT-09 | Cost coverage: within 12 months after release 1.2, the first with income (ADR-0012), income (Paid sales, supporter purchases and sponsor fees, after store fees) covers the recurring costs of doc 08 §3 for each platform the app is published on. | Funding data (doc 08 §6) |

## 10. Assumptions and open points

| ID | Item | Owner | Needed by |
|---|---|---|---|
| OP-1 | Agreement with the TTN Mapper maintainer on Things Mapper's use of `/android/v4`, its User-Agent string and acceptable request rates. *Partly settled 2026-12-19:* permission to rebuild and reuse was given in person on 22–23 September 2026, with the unique installation id as the only mandatory condition (REQ-C-012). *Settled 2026-12-22 (maintainer):* the oral approval of the upload is enough; no release waits for a written confirmation. Still to do: announce the User-Agent and the expected volumes. *New 2026-12-20:* on the day of the GUI walkthrough the endpoint answered `404` to every request, uploads of the original app included (EVAL-33); ask whether and where `/android/v4` is served since the ingress API moved to `ttnmapper-services`. *2026-12-24:* the endpoint answers again, a `GET` got `405` (doc 09 §1). *Risk 2026-12-20:* the service itself may close. Its maintainer asked on The Things Network forum whether to shut ttnmapper.org down ([thread](https://www.thethingsnetwork.org/forum/t/ttn-mapper-time-to-shut-down/72749), opened 2025-12-04): is looking for a skilled successor and a way to fund the service, declines offers of free hosting alone, and would not release the collected data; the last post from the TTN Mapper maintainer there is from 2026-01-16. On 2026-12-20 the coverage heatmap did not show and the endpoint answered `404`. The community alternatives in a second [thread](https://www.thethingsnetwork.org/forum/t/ttn-mapper-alternatives/73697) — LoRa NextGEN Mapper (`ttnmapper.live`, since 2026-05) and a copy of the TTN Mapper code at `ttn-mapper.org` (test phase, 2025-12) — take uplinks from the network server. *Verified 2026-12-20* from their documentation and read-only requests: both accept only a webhook from The Things Stack — `ttnmapper.live` per application after registering (or an MQTT connection with an API key the user hands over), `ttn-mapper.org` with the settings of TTN Mapper's webhook and only the base URL changed — and both need the device to report its position in the uplink; neither documents or routes `/android/v4` or any other upload for phone positions. TTN Mapper's own webhook (`integrations.ttnmapper.org/tts/v3`) failed on 2026-12-20 too. Recorded as risk R-16 (07) and TDS-R-15. *Off the critical path since 2026-12-20* ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md)): the coordination continues, but no release waits for it. | Maintainer | before a release offers the ttnmapper.org target |
| OP-2 | Network-id convention for ChirpStack v4 measurements as expected by ttnmapper.org (`chirp/v4` integration); fallback: omit `network_id` for ChirpStack. *Update 2026-12-19:* the ingress API's `chirp/v4` integration stores `NS_CHIRP://{network name}`, with the name chosen by the network operator; proposal: the same form, with a per-profile network name defaulting to the MQTT host (doc 09 §10) — to be confirmed by the TTN Mapper maintainer. *Settled 2026-12-22 (maintainer):* `NS_CHIRP://{network name}` with a name the user fills in, no default from the MQTT host and no wait for a confirmation (REQ-F-024). The server accepts any non-empty name (`ttnmapper-services` `27fd73d`, `internal/ingressapi/utils/data_validator.go`). | Maintainer | done |
| OP-3 | Google Play acceptance of the POI category for an app whose "points of interest" are gateways; fallback IoT category (REQ-F-121). | Maintainer | phase 3 |
| OP-4 | Reference GNSS hardware for the Pi. *Decided 2026-12-22:* the GPS of a Dragino LoRa/GPS HAT (Quectel L80) on the serial port, or an external receiver on USB; both send NMEA, and gpsd is not used. | Maintainer | done |
| OP-5 | The Things Stack Sandbox/Cloud MQTT endpoints and TLS ports are as documented (`<cluster>.cloud.thethings.network`, 1883/8883); to be verified against the console at implementation. | Developer | phase 2 |
| OP-6 | Performance of Compose for Desktop on the Raspberry Pi. *Decided 2026-12-23 (maintainer), after measuring (TDS §7.3, §9.3):* on the Pi 3B a cold start ≤ 12 s, ≥ 15 fps while panning and ≥ 10 fps while zooming (REQ-NF-001, REQ-NF-003), within the 400 MB of REQ-NF-004. Measured so far: the bare window starts in 7 s; the map with 20 000 points and lines reaches 20 fps while panning and 13 fps while zooming with at most 155 MB, on a kiosk whose X server uses shared memory; without that it was half as fast. The Pi 4 reaches 60 fps with its graphics chip. The start until the map shows is measured when the application has its map (TC-P-01). | Maintainer | done |
| OP-7 | *Decided 2026-10-24:* sponsor catalogue without SDK is the only ad source (ADR-0007 D4). | Maintainer | done |
| OP-8 | *Decided 2026-10-24:* route L-A — clean implementation of `lib/` and `app/` (REQ-C-009) plus the GPLv3 §7 additional permission now in license.md (ADR-0007 D5). | Maintainer | done |
| OP-9 | Whether the Free FOSS variant (no ads until release 1.2, then sponsor ads) is published on F-Droid too; on GitHub Releases it is (ADR-0012). | Maintainer | M2.4 (release 1.0, ADR-0012) |
| OP-10 | Edition names and icon badge; contact details for the EU DSA trader declaration; GitHub Sponsors profile. (Prices decided 2026-10-24: Paid €6 once, supporter €5 per year, tips €2 / €5 / €10.) | Maintainer | WP-3.7 |
| OP-11 | Go/no-go for the Apple investment (Mac, iPhone, Apple Developer Program; doc 08 I-11…I-13). Recommended when the Android editions have covered their recurring costs for 12 months (TGT-09) and iOS demand is visible. *Settled 2026-12-20:* the maintainer bought a second-hand MacBook Air with Apple silicon (I-11, €500) and a second-hand iPhone XR (I-12, €200) and enrolled in the Apple Developer Program (I-13). The iPhone XR runs iOS 18 at most, so newer iOS versions are tested in the simulator. When phase 4 starts is planned in 07. | Maintainer | before phase 4 |
| OP-12 | Whether the TTN Mapper author's permission also covers the additional permission in license.md (store and platform vendor libraries, app-store distribution) for reused upstream code — licence route L-B (ADR-0007 D5). If yes, REQ-C-009 can be relaxed; until then it stays in force. | Maintainer | before upstream code is copied into `lib/` or `app/`; nothing else waits for it |
| OP-13 | **Linking without a typed key** (maintainer, 2026-12-20: "such a long password is terrible to submit by hand"). Evaluate (a) The Things Stack's account server — OAuth 2.0 in the system browser with PKCE, which REQ-F-009 does not exclude — to obtain the access for a profile without typing an API key: client registration on The Things Network, the rights granted, token lifetime and refresh, storage under REQ-NF-021; and (b) a simple import of the link settings *including* the secret, for example a QR code or file that carries the key by the user's explicit choice, which REQ-F-006 excludes today. Outcome: an ADR, and REQ-F-006/009 changed if adopted. *Evaluated 2026-12-20:* [ADR-0011](adr/ADR-0011-linking-without-typed-key.md) (*Proposed*) recommends linking with the pasted key alone — the app asks the cluster which application the key belongs to (`auth_info`) and fills the rest — with paste helpers as the fallback, and a profile transfer with the key by explicit choice; signing in as The Things Stack's CLI is rejected. *Sign in with The Things Network*, creating an API key with only `RIGHT_APPLICATION_TRAFFIC_READ`, is deferred and outside the critical path: it needs an OAuth client approved by The Things Industries, and no aid from them is expected (maintainer, 2026-12-20). Its questions stay open in the ADR for completeness; nothing waits for them. *Closed 2026-12-20:* ADR-0011 accepted by the maintainer — REQ-F-175 and REQ-F-176 (D1), REQ-F-006 changed (D3). | Maintainer, developer | before WP-2.12 |
| OP-14 | Agreement with the operators of community mapping services (LoRa NextGEN Mapper at `ttnmapper.live`, the copy at `ttn-mapper.org`, or a successor of ttnmapper.org) before Things Mapper offers a preset for their service in the uplink-message format (REQ-F-173, REQ-C-013). Nothing waits for it. | Maintainer | never blocks a release |
| OP-15 | Things Mapper proxy ([ADR-0013](adr/ADR-0013-things-mapper-proxy.md)): a self-hosted server in its own repository that takes uplinks from ChirpStack's HTTP integration and The Things Stack's webhooks and serves them to the apps that name the stream with its stream code, with a contract owned by that repository. Accept, change or reject; nothing before release 1.0 waits for it. *Settled 2026-12-22:* ADR-0013 accepted; the app side is REQ-F-184 and REQ-F-185, in WP-4.6 (phase 4). | Maintainer | done |
| OP-16 | Radio node on the Pi (REQ-F-177, [ADR-0014](adr/ADR-0014-interfaces-as-modules.md)): which regions first. *Settled 2026-12-22 (maintainer):* its stack runs in a program of its own behind the node interface, not in the app ([ADR-0016](adr/ADR-0016-node-interface.md)); the interface is written down in [document 11](11-node-interface.md). Settled with it: what the node delivers, and that it sends when the mapper asks. *Settled 2026-12-23 (maintainer):* it is keyed through the mapper or by a file of its own, as the node program chooses (REQ-F-193). | Maintainer, developer | before WP-4.5 |
| OP-17 | Controlled node (REQ-F-186…189, REQ-F-193…196, [ADR-0015](adr/ADR-0015-controlled-node.md)): the result of the trial, the firmware's stack and board (not the LoStik, which gets a node program), the regions, the waiting time before *not heard*, and the firmware's repository. ADR-0015 accepted 2026-12-22; keys and pairing settled 2026-12-23. Nothing in release 1.0 waits for this. | Maintainer | trial first; the rest before step 2 of WP-4.7 |
| A-1 | Users provide their own mapping device and network-server credentials. | — | — |
| A-2 | *Withdrawn 2026-12-22* with REQ-F-062. Was: ttnmapper.org continues to serve coverage tiles per network id. | — | — |

## Appendix A — Traceability: evaluation findings → requirements

| Finding | Covered by |
|---|---|
| EVAL-01, EVAL-02 | REQ-NF-040, REQ-P-005, REQ-C-004 |
| EVAL-03 | REQ-F-009 (drop), REQ-F-006 (replacement) |
| EVAL-04 | REQ-F-045, REQ-NF-010 |
| EVAL-05 | REQ-NF-040, REQ-NF-042 |
| EVAL-06 | REQ-F-003, REQ-F-020, REQ-F-022 |
| EVAL-07 | REQ-F-020, REQ-F-021, REQ-NF-041 |
| EVAL-08 | REQ-F-023, REQ-F-024 |
| EVAL-09 | REQ-F-001, REQ-F-005 |
| EVAL-10 | REQ-F-002, REQ-F-027, REQ-NF-020 |
| EVAL-11 | REQ-F-111, REQ-F-112, REQ-NF-021 |
| EVAL-12 | REQ-NF-021 |
| EVAL-13 | REQ-NF-024, repository `.gitignore` |
| EVAL-14 | REQ-F-004, REQ-F-025, REQ-NF-011 |
| EVAL-15 | REQ-F-030, REQ-F-032, REQ-F-033 |
| EVAL-16 | REQ-F-034, REQ-F-070 |
| EVAL-17 | REQ-F-031, REQ-F-040, REQ-F-041, REQ-F-042, REQ-F-044, REQ-F-046, REQ-F-087, REQ-C-012 |
| EVAL-18 | REQ-F-064, REQ-NF-003 |
| EVAL-19 | REQ-F-061, REQ-F-062 (withdrawn), REQ-F-069, REQ-NF-006, REQ-NF-061, REQ-C-007 |
| EVAL-20 | REQ-F-060 |
| EVAL-21 | REQ-F-050, REQ-F-052, REQ-F-053, REQ-NF-013 |
| EVAL-22 | REQ-F-043 |
| EVAL-23 | REQ-F-082, REQ-F-083, REQ-NF-010 |
| EVAL-24 | REQ-F-080, REQ-F-047, REQ-C-002 |
| EVAL-25 | REQ-F-100, REQ-F-101, REQ-F-102, REQ-NF-030, REQ-NF-031, REQ-NF-033 |
| EVAL-26 | REQ-C-006 |
| EVAL-27 | REQ-P-001, REQ-F-011, REQ-NF-060 |
| EVAL-28 | REQ-NF-024, REQ-NF-042 |
| EVAL-29 | REQ-NF-044 |
| EVAL-30 | REQ-F-140, REQ-NF-041, REQ-C-009 |
| EVAL-31 | REQ-C-001, REQ-C-006, REQ-NF-061 |
| EVAL-32 | REQ-F-046, REQ-C-012 |
| EVAL-33 | REQ-F-082, REQ-F-110, REQ-F-172, REQ-C-002, OP-1 |
| EVAL-34 | REQ-F-100, REQ-F-102 |
| EVAL-35 | REQ-F-010, REQ-F-100 |
| EVAL-36 | REQ-F-004, REQ-F-006, REQ-F-170, REQ-F-171, REQ-F-175, REQ-F-176, REQ-NF-021, OP-13 |
| EVAL-37 | REQ-F-168, REQ-F-169, REQ-F-063 |
| EVAL-38 | REQ-F-060, REQ-F-061 |
| EVAL-39 | REQ-F-070 |
| EVAL-40 | REQ-F-102 |
| EVAL-41 | REQ-F-052, REQ-F-053 |
| EVAL-42 | REQ-F-014 |

Not derived from the evaluation: REQ-F-150…167, REQ-P-009, REQ-NF-063/064,
REQ-C-010/011 and TGT-09 implement the maintainer's monetisation and
cost-awareness decisions (ADR-0007, ADR-0008). REQ-C-012 is the condition of
the TTN Mapper author's permission (§1.3). REQ-F-173, REQ-C-013, REQ-C-014
and OP-14 follow from ADR-0012; REQ-F-174 from checking the servers of the
community alternatives (2026-12-20); OP-15 from the maintainer's proposal of
a proxy (ADR-0013), REQ-F-184 and REQ-F-185 from its acceptance
(2026-12-22); REQ-F-177, REQ-F-178, REQ-NF-046, REQ-NF-047 and OP-16 from
the maintainer's decision on interface modules (ADR-0014). REQ-F-179…182
keep the maintainer's live-view use case of the RF engineer (2026-12-20);
REQ-F-183 follows from the maintainer's note on resource economy with whole
applications (2026-12-21). REQ-F-186…189 and OP-17 follow from the
maintainer's question about a node controlled from the app (2026-12-22,
ADR-0015), REQ-F-193…198 from the maintainer's review of document 11
(2026-12-23), REQ-F-199 from the day and night mode of the kiosk
(2026-12-23), REQ-F-200 from the open point GUI-OP-3 (2026-12-24), REQ-F-201
from the maintainer's question about interference on single channels
(2026-12-24), REQ-F-202 from the maintainer's question whether the map leaves a
track where no packets come in (2026-12-26); REQ-F-190 and REQ-F-191 from the maintainer's two position
modes, by what the node can do (2026-12-22); REQ-C-015 from the maintainer's
answers to the design review of 2026-12-22
([review](reviews/2026-12-22-design-review.md)).
