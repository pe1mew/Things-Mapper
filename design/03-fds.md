# 03 — Functional design specification (FDS)

Status: **Draft**

| Rev | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-09-11 | R. Welling (with Claude) | First complete version |
| 0.2 | 2026-10-24 | R. Welling (with Claude) | Project renamed to Things Mapper; FDS-17 editions and advertising; car mode Paid-only; onboarding and settings additions |
| 0.3 | 2026-10-24 | R. Welling (with Claude) | Sponsor catalogue is the only ad source (OP-7); licence route L-A (OP-8); no ad consent |
| 0.4 | 2026-10-24 | R. Welling (with Claude) | Free start screen; cost awareness and voluntary support (ADR-0008) |
| 0.5 | 2026-10-25 | R. Welling (with Claude) | Linux fixes: provisioning-file precedence (one file, not merged), secret files owned by the running user with no group/other bits, relative secret paths; kiosk unit started by the graphical session (§3.7, FDS-15.2, FDS-15.3) |
| 0.6 | 2026-12-19 | R. Welling (with Claude) | New §3.8 installation id (REQ-C-012, condition of the TTN Mapper author's permission): no reset, never copied, per-session attribution; `userid` and CSV `UserId` from the session; provisioning file cannot set the id; FDS-5.4 created-before-use rule (EVAL-32); FDS-12.2 show/copy; FDS-17.5 id not imported |
| 0.7 | 2026-12-19 | R. Welling (with Claude) | §3.4 refers to the written contract (doc 09): pinned server version, integer members, server validation; §3.2.2 ChirpStack network-id proposal (OP-2) |
| 0.8 | 2026-12-20 | R. Welling (with Claude) | FDS-10.5 upload check: measurements that the ingress API would reject are withheld on the device (state *withheld*, never sent, not an error); §3.4, §3.5 `UploadState` values, FDS-4.4, FDS-6.2, FDS-9.1, FDS-9.2, FDS-10.1, §5.3 and §6 follow |
| 0.9 | 2026-12-20 | R. Welling (with Claude) | Upload check (REQ-F-089, FDS-10.5) applies to the custom endpoint as well: same verdict as for ttnmapper.org |
| 0.10 | 2026-12-20 | R. Welling (with Claude) | Third principle *send only what serves a purpose* (REQ-NF-007); FDS-10.4/10.5 and FDS-12.2: custom-endpoint override of the upload check, default off, with a brief warning |
| 0.11 | 2026-12-20 | R. Welling (with Claude) | Custom-endpoint override completed: FDS-10.1 and the FDS-10.5 list name it, §5.3 shows its transitions, switching it off withholds queued failing items, the provisioning file may set it (§3.7 `[upload.custom]`); principle 3; FDS-10.5 realises REQ-NF-007 |
| 0.12 | 2026-12-20 | R. Welling (with Claude) | From the GUI walkthrough (01 §9): FDS-1.1 secret fields (REQ-F-170/171), FDS-1.2 check of the API key's form; FDS-2.1 the start continues after the permission flow; FDS-2.3 notification posted only on change; FDS-7.1 file names without colons; FDS-8.1 compact gateway markers below the points (REQ-F-168/169); FDS-8.4 first fix zooms in |
| 0.13 | 2026-12-20 | R. Welling (with Claude) | §3.4: the upload contract is pinned to `ttnmapper-services` `27fd73d` (doc 09 rev 0.4) |
| 0.14 | 2026-12-20 | R. Welling (with Claude) | FDS-10.2: an upload target whose endpoint is not found (three consecutive 404/405/410) is paused and probed instead of rejecting each item (REQ-F-172); Upload indicator `paused`, §5.3 transitions and §6 error row follow |
| 0.15 | 2026-12-20 | R. Welling (with Claude) | ADR-0012: FDS-10.4 custom endpoint gains payload format, headers with `{experiment}`, URL and header values as secrets, no presets; new FDS-10.6 uplink-message format; FDS-17 and FDS-18 from release 1.2 |
| 0.16 | 2026-12-20 | R. Welling (with Claude) | FDS-10.2 success rule per target (REQ-F-174): unexpected answers (3xx, HTML pages, a non-JSON 2xx from ttnmapper.org) are retried and count towards the pause; redirects not followed; FDS-10.4, §5.3 and §6 follow |
| 0.17 | 2026-12-20 | R. Welling (with Claude) | FDS-10.2: HTTP 401 and 403 (*access refused*) count towards the pause, with their own notice; a change of the target's URL, authorisation or headers ends a pause; §5.3 and §6 follow (REQ-F-172) |
| 0.18 | 2026-12-20 | R. Welling (with Claude) | ADR-0011 accepted: FDS-1.2 linking with the pasted key (`auth_info`) and paste helper; FDS-1.4 offers the devices heard; FDS-1.5 and §3.7 profile transfer with the key by explicit choice |
| 0.19 | 2026-12-20 | R. Welling (with Claude) | Live view kept for the RF engineer (REQ-F-179…182): FDS-4.3 takes the position at the reception time (interpolated; provisional until settled; at arrival only without a usable time) and tells live from late; new FDS-4.5 session track and FDS-8.6 live view; FDS-6.1 a provisional measurement gets its outbox rows when settled; FDS-8.1 late points, FDS-9.1 delivery delay, FDS-12.2 live threshold; §2.3, §3.1 `method`, §3.5 `PositionMethod` and `DeliveryDelayMs` |
| 0.20 | 2026-12-20 | R. Welling (with Claude) | Review of rev 0.19: FDS-4.3 interpolates only between fixes at most 2 s apart (no position across a tunnel) and cites The Things Stack source for `uplink_message.received_at`; §2.3 provisional positions get their outbox rows when they settle; §3.1 `deliveryDelayMs`; §3.6, FDS-4.5 and FDS-7.2: the session track as an optional GeoJSON line, with `position_method` and `delivery_delay_ms` on measurement points |
| 0.21 | 2026-12-21 | R. Welling (with Claude) | New FDS-1.7 nodes of an application (REQ-F-183): help sheet *Setting up an application for mapping*, devices heard counted per session, one-time hint for unselected devices; FDS-1.4 links to it; FDS-9.2 lists the devices heard; traceability |
| 0.22 | 2026-12-22 | R. Welling (with Claude) | ADR-0013 accepted: new FDS-1.8 proxy profile (fields, creation, test outcomes) and FDS-3.6 proxy link and catch-up (long polling, cursor, start after the newest uplink, three closed connections without an answer end in *Error*); §3.1 and §3.7 profile types; traceability |
| 0.23 | 2026-12-22 | R. Welling (with Claude) | Consistency review: FDS-3.6 closed connections are terminal only while the proxy has not answered in the session, and the app waits 45 s for an answer; the proxy in §2.1, §5.2 and §6; FDS-1.1 and FDS-13.2 cover the stream code; FDS-1.7 banner once per session |
| 0.24 | 2026-12-22 | R. Welling (with Claude) | Onboarding elaborated (FDS-12.1): four steps, permissions last, answers to every permission outcome, interruption; FDS-1.1 incomplete profile (saved without a device); FDS-1.4 nothing heard within 60 s is not a failure; FDS-2.1 a refused notification permission does not prevent the start; FDS-8.1 outline in the text colour |
| 0.25 | 2026-12-22 | R. Welling (with Claude) | One word on the screens: *node* (GUI-OP-10): FDS-1.2, FDS-1.7 and FDS-1.8 name the list *Nodes heard*; help sheet and banner |
| 0.26 | 2026-12-22 | R. Welling (with Claude) | FDS-1.7: the help sheet explains the limits — the region's radio rules always, the fair use policy only on The Things Network, not on a network server of one's own |
| 0.27 | 2026-12-22 | R. Welling (with Claude) | FDS-8.1: measurement points can be switched off too (REQ-F-063), with a notice on the map; earlier sessions look different; FDS-8.2: the standard map turns dark with the app's theme; FDS-12.2: contents of About. Upload is the only connection to ttnmapper.org (REQ-C-014): FDS-8.3 coverage overlay withdrawn; FDS-10.1 a release without the target; FDS-10.2 a target that does not answer at all |
| 0.28 | 2026-12-22 | R. Welling (with Claude) | Position per node (REQ-F-190, REQ-F-191): new §3.2.3 position in the decoded payload and FDS-4.6 with the two modes, their choice, the hints and what a session needs; FDS-1.4, 1.7 (step 5), 2.1, 2.3, 2.4, 4.3, 4.4, 8.4–8.6, 9.1, 9.2, 11, 12.1, §3.1, §3.7 and §6 follow; the uplink-message format is called *with position* (FDS-10.4, 10.6) |
| 0.29 | 2026-12-22 | R. Welling (with Claude) | Design review of 2026-12-22 with the maintainer's answers ([review](reviews/2026-12-22-design-review.md)): *Stop* ends uploading and clears the queue, new FDS-2.5 interrupted session (FDS-2.1, FDS-10.2, §5.1, §5.3); *Upload again*, *Wi-Fi only*, what the 24 h count, HTTP 429 (FDS-10.2); switching an upload off, a switch per target and profile (FDS-10.1); indicator over two targets (FDS-9.1); position mode from the first decoded payload (FDS-4.6); *coarser* and the quality of an interpolated position (FDS-4.2, FDS-4.3); form for the position source (FDS-4.1); network name for ChirpStack (FDS-1.3); changes during a session, *all nodes*, own certificate (FDS-1.1, FDS-1.2); new FDS-6.4 delete all data; redaction of whole keys and of the custom endpoint (FDS-13.2); kiosk with *Sessions*, *Exit*, *Shut down*, own keyboard and QR codes for links (FDS-15.1); no demo or replay data in the app (FDS-16); an uplink without a gateway entry is uploaded; domain model, files, CSV columns and settings completed (§3, FDS-12.2) |
| 0.30 | 2026-12-22 | R. Welling (with Claude) | FDS-14.2: a session starts from the car while the phone is locked (REQ-F-120, maintainer); FDS-10.2: the hotspot of another phone counts as Wi-Fi |
| 0.31 | 2026-12-22 | R. Welling (with Claude) | Traceability: REQ-NF-048 (ADR-0016) |
| 0.32 | 2026-12-22 | R. Welling (with Claude) | FDS-4.1: on the desktop and the Raspberry Pi a receiver on a serial port, on a shield or on USB; no gpsd; the provisioning file, FDS-4.2 and FDS-16 follow; §2.2 shows the replay tool outside the applications |
| 0.33 | 2026-12-23 | R. Welling (with Claude) | FDS-4.2: a fix without accuracy; FDS-5.3: *moved* from 100 m on, as in TC-RU-04 |
| 0.34 | 2026-12-23 | R. Welling (with Claude) | WP-2.3: Packet Broker rules in the order TTN Mapper applies them (§3.3): the forwarder's gateway first, then `packetbroker` is dropped; members that are 0 are left out by both servers (§3.2), so the first uplink after a join has frame counter 0 |
| 0.35 | 2026-12-23 | R. Welling (with Claude) | Reception time of ChirpStack (§3.2.2, FDS-4.3): the earliest `nsTime`, unless a gateway has GPS time; found in recorded messages |
| 0.36 | 2026-12-23 | R. Welling (with Claude) | FDS-15.1 and the provisioning file: one kiosk layout, 800×480; the key `orientation` is dropped (REQ-P-004) |
| 0.37 | 2026-12-23 | R. Welling (with Claude) | New FDS-15.4: the kiosk shows that it runs on the battery of a UPS and that it is being shut down (REQ-F-192) |
| 0.38 | 2026-12-23 | R. Welling (with Claude) | FDS-2.5: how the app ends when the system asks for it; FDS-15.4: the UPS ends the mapper in order, *Shut down* is the user's way; FDS-1.7: step 6 of the help sheet, ADR off on a node that moves; FDS-12.2: two levels of detail (REQ-F-197, *Proposed*) |
| 0.39 | 2026-12-23 | R. Welling (with Claude) | FDS-12.2: two levels of detail accepted (REQ-F-197) |
| 0.40 | 2026-12-23 | R. Welling (with Claude) | FDS-5.5: powers stay as reported (REQ-F-198) |
| 0.41 | 2026-12-23 | R. Welling (with Claude) | New FDS-12.3: day and night, on the kiosk by the sun, and what happens without a fix or with a wrong clock (REQ-NF-031) |
| 0.42 | 2026-12-23 | R. Welling (with Claude) | New FDS-15.5: the kiosk dims its display at night, off by default (REQ-F-199) |
| 0.43 | 2026-12-23 | R. Welling (with Claude) | FDS-8.1: a light edge along blue and black lines on the night map |
| 0.44 | 2026-12-23 | R. Welling (with Claude) | FDS-8.1: when gateways are spread and when their ids show |
| 0.45 | 2026-12-24 | R. Welling (with Claude) | FDS-8.4: zooming while the map follows; what ends following; the look of the own position |
| 0.46 | 2026-12-24 | R. Welling (with Claude) | FDS-8.4: rules for *Follow rotation*, off by default (REQ-F-200); FDS-12.2 |
| 0.47 | 2026-12-24 | R. Welling (with Claude) | FDS-10.5, §5.3: switching the override off also withholds failing items that were discarded or rejected, which *Upload again* would otherwise send |
| 0.48 | 2026-12-24 | R. Welling (with Claude) | FDS-4.4: a tap on the GNSS indicator shows the details (04 §2.4) |
| 0.49 | 2026-12-24 | R. Welling (with Claude) | FDS-4.1: the serial receiver by the new document 13, read by the app alone; height is above mean sea level on every platform; §3.6: GeoJSON gives the height as a property |
| 0.50 | 2026-12-24 | R. Welling (with Claude) | REQ-F-201 (channel choice and channel test) is among the requirements without a function yet (WP-4.7) |
| 0.51 | 2026-12-24 | R. Welling (with Claude) | FDS-1.4: a Mosquitto with an access list does not refuse a topic, so a wrong right looks like *nothing heard yet* (WP-2.7) |
| 0.52 | 2026-12-24 | R. Welling (with Claude) | WP-2.8: which network id a measurement needs for each target (FDS-10.1); one request at a time after a first failure, `Retry-After` holds the target for at most a day, what counts as *in a row* (FDS-10.2); which headers can be set and how `{experiment}` is written in them (FDS-10.4); the location of a gateway in the uplink-message format (FDS-10.6) |
| 0.53 | 2026-12-24 | R. Welling (with Claude) | WP-2.9: FDS-16 describes the replay tool as built: four modes, `local` with a broker of its own, times as recorded or as if it happens now |
| 0.54 | 2026-12-24 | R. Welling (with Claude) | WP-2.10: FDS-9.1 also has the state *no network* of the Upload indicator, which the workers already knew (FDS-10.2), and counts a fix without accuracy as `poor` |
| 0.55 | 2026-12-25 | R. Welling (with Claude) | WP-2.11: FDS §3.7 says what the app does with a mistake in the provisioning file, and what happens to its profiles |
| 0.56 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, third step: FDS-2.5 closing the window of the desktop is *Stop*, an interruption that the app ended in order is told as well, one copy of the app for each user; FDS §3.7 where the mistakes are shown |
| 0.57 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step, the profiles: FDS-1.1 the name changes at once, a duplicate asks for its key, what *Save* and *Delete* ask; FDS-1.2 a host typed by hand gets the key only on request, `RIGHT_APPLICATION_LINK` also reads uplinks; FDS-1.4 nodes of the profile that were not heard stay in it |
| 0.58 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step, transfer of profiles: FDS-1.5 what an import refuses, a profile of the provisioning file is not exported, the kiosk; §3.7 how the members are read, limits, only certificates are kept |
| 0.59 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step, settings: FDS-4.1 when a fixed position counts, FDS-8.2 what the form of the own map asks and that its address is a secret, FDS-12.2 *Follow rotation* only on a phone, numbers from a list, what a build leaves out |
| 0.60 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step, banners and the summary after *Stop*: FDS-2.1 what the summary says, FDS-3.4 the words of the banner, FDS-11 when each alert begins and ends |
| 0.61 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step, diagnostics: FDS-13.1 which events there are, what is counted instead, and the detail in English; FDS-13.2 what the report has, what it leaves out, and its name |
| 0.62 | 2026-12-26 | R. Welling (with Claude) | New FDS-8.7: the track of the session on the map (REQ-F-202); FDS-8.1 its layer and its switch |
| 0.63 | 2026-12-26 | R. Welling (with Claude) | WP-2.12, first step: FDS-2.3 what the notification says, and that the app stops the receiver and the drawing while nobody sees it; FDS-4.1 a phone takes its own receiver without a question; FDS-12.1 the step of the permissions also opens from *Start* and from a banner |
| 0.64 | 2026-12-26 | R. Welling (with Claude) | WP-2.12, second step, as built: FDS-12.1 when the onboarding runs and when not, where its steps are found afterwards, a login that fails, what is kept over the end of the process; FDS-1.5 what the scanner does |
| 0.65 | 2026-12-26 | R. Welling (with Claude) | WP-2.12, third step: FDS-4.1 the choice *Google Play services* in the variants that have them, what it says, and what happens without them or in a build without this source |
| 0.66 | 2026-12-26 | R. Welling (with Claude) | WP-2.12, fourth step: FDS-11 the sound and the vibration for a packet as built: one for packets that come together, silent mode and calls, what a switch does |
| 0.67 | 2026-12-26 | R. Welling (with Claude) | WP-2.12, fifth step: FDS-2.3 *Keep screen on while mapping* as built on the phone, with *Starting* and *Stopping*; the kiosk leaves it to its compositor |
| 0.68 | 2026-12-27 | R. Welling (with Claude) | WP-2.12, sixth step: *Share* on a phone for a profile (FDS-1.5) and a bug report (FDS-13.2): what the other app can read, and how long |
| 0.69 | 2026-12-27 | R. Welling (with Claude) | FDS-4.1, FDS-8.4: the position from the mobile network is for the map only, switched on by the user, and drawn as a circle without a dot (maintainer; WP-2.12, seventh step) |

Related: [02 Requirements](02-requirements.md) (every function lists the
requirements it realises), [04 GUI design](04-gui-design.md) (screens
`SCR-nn`), [05 TDS](05-tds.md) (how the functions are built),
[06 Test plan](06-test-plan.md).

Numbering: **§n.m** refers to a section of this document; **FDS-n.m** is a
function identifier (all functions are in §4). Data contracts are in §3 and
are referenced from the requirements as "FDS §3.x".

---

## 1. Introduction

This document describes *what the system does* — its functions, rules, data
and behaviour — independent of the technology used to build it. It is
written for the reviewer who wants to check that the requirements are
covered and for the developer who wants to know the exact behaviour before
reading the technical design.

Three principles run through every function:

1. **Store first.** A received uplink is durably stored before anything else
   is done with it. Drawing, statistics and uploading are consequences of the
   stored record, never prerequisites.
2. **One core, several shells.** Every function below is defined once, in the
   core. Shells (phone, car, desktop, kiosk) differ only in how a function is
   presented or triggered, which is described in the GUI design.
3. **Send only what serves a purpose.** Battery, data, networks and the
   receiving servers are not unlimited. Data that cannot serve its purpose —
   such as a measurement the receiver is certain to reject — is kept on the
   device and not sent. Only a setting that the user deliberately switches on,
   after a brief warning, overrides this for one target (REQ-NF-007); on
   desktop and Raspberry Pi the owner may set it in the provisioning file
   instead.

## 2. Functional overview

### 2.1 Actors and external systems

| Actor / system | Role |
|---|---|
| Surveyor | Configures profiles, starts and stops sessions, looks at map and indicators, exports data |
| Network server (TTS v3, ChirpStack v4) | Publishes uplink events over MQTT, or posts them to the proxy |
| Things Mapper proxy (optional, phase 4) | Self-hosted by a network operator; keeps the uplinks of a stream for a short time and passes them to the app over HTTPS (ADR-0013, FDS-3.6) |
| Position source | Delivers fixes: the phone's GNSS, a receiver on a serial port or USB, the car, or a fixed position entered by hand |
| ttnmapper.org ingress | Accepts measurements (HTTP POST) |
| Custom endpoint | Optional second receiver of measurements |
| Tile servers | Base map tiles |
| Operating system | Background execution, notifications, secure storage, files |

### 2.2 Function tree

```mermaid
flowchart TB
    CM[Things Mapper]
    CM --> F1[FDS-1 Profiles and linking]
    CM --> F2[FDS-2 Session control]
    CM --> F3[FDS-3 Ingest]
    CM --> F4[FDS-4 Positioning]
    CM --> F5[FDS-5 Processing pipeline]
    CM --> F6[FDS-6 Storage and sessions]
    CM --> F7[FDS-7 Export and import]
    CM --> F8[FDS-8 Map and live view]
    CM --> F9[FDS-9 Indicators and statistics]
    CM --> F10[FDS-10 Upload]
    CM --> F11[FDS-11 Alerts and sounds]
    CM --> F12[FDS-12 Settings and onboarding]
    CM --> F13[FDS-13 Diagnostics]
    CM --> F14[FDS-14 Car mode]
    CM --> F15[FDS-15 Kiosk mode]
    CM --> F17[FDS-17 Editions and advertising]
    CM --> F18[FDS-18 Cost awareness and support]
    RT[Replay tool: a program of its own<br/>for developers, outside the applications]
    RT --> F16[FDS-16 Replay tool]
```

### 2.3 Main flow

```mermaid
sequenceDiagram
    autonumber
    participant U as Surveyor
    participant S as Session control (FDS-2)
    participant L as Link (FDS-3)
    participant P as Position (FDS-4)
    participant PL as Pipeline (FDS-5)
    participant DB as Storage (FDS-6)
    participant UI as Map / indicators (FDS-8, 9)
    participant Q as Upload queue (FDS-10)
    U->>S: Start
    S->>P: start source
    S->>L: connect + subscribe (active profile)
    L-->>UI: link state
    P-->>UI: GNSS state
    loop every uplink
        L->>PL: raw message (topic if MQTT, payload, t_recv)
        PL->>PL: parse (adapter), rules, position at reception time (FDS-4.3)
        PL->>DB: measurement + receptions + gateways + outbox (one transaction)
        Note over PL,DB: a provisional position gets its outbox rows when it settles (FDS-6.1)
        DB-->>UI: measurement event (delta)
        DB-->>Q: outbox entry (if consented, geo-tagged, contributing)
        Q->>Q: POST with retry/backoff
        Q-->>UI: queue state
    end
    U->>S: Stop
    S->>L: disconnect
    S->>PL: process what has arrived, settle positions
    S->>Q: finish running requests, discard what waits
    S->>P: stop source
    S->>DB: close session
```

## 3. Data contracts

### 3.1 Domain model

```mermaid
classDiagram
    class Profile {
      id, name, type: TTS_V3, CHIRPSTACK_V4, TTS_V3_PROXY or CHIRPSTACK_V4_PROXY
      host, port, tls, insecureAcknowledged, caCertificate?
      applicationId, tenantId?, username?, networkName?
      deviceIds[], allNodes: Boolean
      positionMode per device: APP, NODE or not set, and who set it
      topicPrefix?, topicOverride?
      contribute, sendToCustom: Boolean
      secretRef (never the secret itself)
    }
    class Session {
      id, profileId, profileName, installationId
      platform, appVersion, imported: Boolean
      startedAt, endedAt?, endedBy: STOP, ERROR or INTERRUPTED
      experimentName?
      counters (derived)
    }
    class Measurement {
      id, sessionId, bindingId, receivedAt, networkId?
      device: appId, devId, devEui?
      time (ns), receptionTime? (ns), fPort?, fCnt?
      radio: frequencyHz, modulation, bandwidthHz?, spreadingFactor?, bitRate?, codingRate?
      position?: Position, positionAgeMs?, noPositionReason?
      deliveryDelayMs?, bestLevel?, pbOnly, experimentName?
      flags: DUPLICATE, LATE, TIME_ESTIMATED, TIME_AT_ARRIVAL, TIME_UNSYNCED
      uploadState per target (derived from outbox)
    }
    class Reception {
      measurementId, index
      networkId?, gatewayId, gatewayEui?, antennaIndex?
      time?, timestamp?, fineTimestamp?, encFineTs?, encFineTsKeyId?
      channelIndex?, rssi?, signalRssi?, snr?
      gwLocation?: lat, lon, alt, accuracy, source
      description?, viaPacketBroker, level?
    }
    class Position {
      lat, lon, alt?, accuracyM?, hdop?, satellites?
      speed?, bearing?, fixTime, source
      method: INTERPOLATED, NEAREST, PROJECTED, ARRIVAL or NODE
    }
    class Gateway {
      key: networkId + gatewayId
      eui?, description?, location?, locationSource?
      firstSeen, lastSeen, receptions, bestLevel
    }
    class OutboxItem {
      measurementId, target: TTNMAPPER or CUSTOM
      state, attempts, nextAttemptAt, sendableMs
      checkResult?, lastError?, lastResponse?
    }
    class UploadTarget {
      target, enabled, failuresInARow, silentSince?
      pausedSince?, pauseReason?, nextProbeAt?
    }
    class TrackFix {
      sessionId, fixTime, lat, lon, alt?, accuracyM?
      hdop?, satellites?, speed?, bearing?, source
    }
    class DeviceHeard {
      sessionId, device, mapped, uplinks, lastHeard
    }
    Profile "1" --> "*" Session
    Session "1" --> "*" Measurement
    Session "1" --> "*" TrackFix
    Session "1" --> "*" DeviceHeard
    Measurement "1" --> "0..*" Reception
    Measurement --> "0..1" Position
    Measurement "1" --> "0..2" OutboxItem
    OutboxItem "*" --> "1" UploadTarget
    Reception --> Gateway : updates
```

Field semantics follow TTN Mapper's `Link` table (evaluation EVAL-21) so
that exports remain comparable. Times are stored as UTC nanoseconds since the
Unix epoch; frequencies and bandwidths in Hz; EUIs as 16 upper-case hex
characters.

### 3.2 Protocol field extraction

Rules for both adapters: unknown members are ignored; members may be absent;
numbers may arrive as JSON numbers or as decimal strings (protobuf JSON
mapping emits 64-bit integers as strings); timestamps are RFC 3339 with up
to nanosecond precision. Both servers leave out members that are 0: of a
gateway location one missing coordinate is 0, and it is absent when both are
missing. A message of a node that is no uplink, such as a join, is ignored. A
message without any usable reception (empty
`rx_metadata`/`rxInfo`, or only the Packet Broker pseudo-gateway) is still a
measurement, with zero receptions: the network has received it. It is
stored, drawn in black (level unknown) and uploaded like any other
(REQ-F-044).

#### 3.2.1 The Things Stack v3 — `ApplicationUp` (topic `v3/{app}@{tenant}/devices/{dev}/up`)

| Measurement field | JSON path | Notes |
|---|---|---|
| appId | `end_device_ids.application_ids.application_id` | |
| devId | `end_device_ids.device_id` | |
| devEui | `end_device_ids.dev_eui` | hex string; kept only if 16 hex chars |
| time | `received_at` | top level: when the Application Server received the message → ns. This is the `time` of uploads and exports, as in TTN Mapper v3 (`ObjectCopy.kt` line 185 at `be325ba`) |
| receptionTime | `uplink_message.received_at` | when the Network Server received it → ns; decides the position (FDS-4.3) |
| fPort | `uplink_message.f_port` | absent for MAC-only uplinks → null (not 0) |
| fCnt | `uplink_message.f_cnt` | absent for the first uplink after a join → 0 |
| frequencyHz | `uplink_message.settings.frequency` | string of Hz |
| modulation, bandwidthHz, spreadingFactor | `uplink_message.settings.data_rate.lora.{bandwidth, spreading_factor}` → `LORA` | |
| modulation, bitRate | `uplink_message.settings.data_rate.fsk.bit_rate` → `FSK` | |
| modulation, bandwidthHz, codingRate | `uplink_message.settings.data_rate.lrfhss.{operating_channel_width, coding_rate}` → `LR_FHSS` | |
| codingRate | `uplink_message.settings.data_rate.lora.coding_rate`, else `uplink_message.settings.coding_rate` | newer stacks moved it into `lora` |
| networkId | `NS_TTS_V3://{tenant_id}@{net_id}` from `uplink_message.network_ids` | net_id 6 hex chars upper-case, zero-padded; without it there is no network id |
| simulated | `simulated` | if true the message is counted but **not** stored as a measurement |
| **per reception** (`uplink_message.rx_metadata[]`) | | |
| gatewayId | `gateway_ids.gateway_id` | see §3.3 for `packetbroker` |
| gatewayEui | `gateway_ids.eui` | else derived from `eui-xxxxxxxxxxxxxxxx` id |
| antennaIndex | `antenna_index` | default 0 |
| time | `time` | ns; if absent, the measurement time is used and flagged |
| timestamp | `timestamp` | gateway µs counter |
| fineTimestamp | `fine_timestamp` | |
| encFineTs, encFineTsKeyId | `encrypted_fine_timestamp`, `encrypted_fine_timestamp_key_id` | opaque strings |
| channelIndex | `channel_index` | |
| rssi, signalRssi, snr | `rssi`, `signal_rssi`, `snr` | `channel_rssi` is read as fallback for `rssi` |
| gwLocation | `location.{latitude, longitude, altitude, accuracy, source}` | `source` passed through verbatim (e.g. `SOURCE_REGISTRY`, `SOURCE_GPS`) |
| packetBroker | `packet_broker.{forwarder_net_id, forwarder_tenant_id, forwarder_cluster_id, forwarder_gateway_eui, forwarder_gateway_id}` | see §3.3 |

#### 3.2.2 ChirpStack v4 — `UplinkEvent` (topic `application/{applicationId}/device/{devEui}/event/up`, JSON marshalling)

| Measurement field | JSON path | Notes |
|---|---|---|
| appId | `deviceInfo.applicationName` (fallback `deviceInfo.applicationId`) | TTN Mapper v3 used the name |
| devId | `deviceInfo.deviceName` | |
| devEui | `deviceInfo.devEui` | upper-cased |
| time | `time` (event time), else the first time of a reception, else receipt time | |
| receptionTime | the event time when an item of `rxInfo[]` has `timeSinceGpsEpoch`, else the earliest `rxInfo[].nsTime`, else the event time | decides the position (FDS-4.3) |
| fPort, fCnt | `fPort`, `fCnt` | |
| frequencyHz | `txInfo.frequency` | Hz |
| modulation, bandwidthHz, spreadingFactor, codingRate | `txInfo.modulation.lora.{bandwidth, spreadingFactor, codeRate}` → `LORA` | `CR_4_5` → `4/5` |
| modulation, bitRate | `txInfo.modulation.fsk.datarate` → `FSK` | |
| modulation, bandwidthHz, codingRate | `txInfo.modulation.lrFhss.{operatingChannelWidth, codeRate}` → `LR_FHSS` | |
| dr (informational) | `dr` | stored for diagnostics only; **no regional table lookup** |
| networkId | `NS_CHIRP://{network name}` with the name from the profile (FDS-1.3), the form of ttnmapper.org's `chirp/v4` integration ([09](09-ttnmapper-v4-contract.md) §10) | absent while the profile has no network name (REQ-F-024) |
| **per reception** (`rxInfo[]`) | | |
| gatewayId | `eui-` + lower-case `gatewayId` | TTN Mapper v3 convention, keeps uploads consistent with existing data |
| gatewayEui | upper-case `gatewayId` | |
| antennaIndex | `antenna` | |
| time | `gwTime`, else `time`, else `nsTime` | ns |
| timestamp | not available in v4 JSON (`context` is opaque) | null |
| channelIndex | `channel` | |
| rssi, snr | `rssi`, `snr` | |
| gwLocation | `location.{latitude, longitude, altitude, accuracy, source}` | source enum passed through (`GPS`, `CONFIG`, …) |
| description | not available | null |
| crcStatus | `crcStatus` | receptions with a CRC status other than `CRC_OK` are dropped; one without a status, as older versions send, is kept |

ChirpStack v3 JSON (`applicationName`, `devEUI`, `gatewayID`, `loRaSNR`)
is recognised by the presence of `devEUI` at the top level and rejected with
a distinct diagnostic ("ChirpStack v3 format — not supported"), unless the
optional legacy adapter is enabled (REQ-F-008, priority C).

#### 3.2.3 Position in the decoded payload

For a node in the mode *the node's position* (FDS-4.6). The app decodes no
payload itself: the network server does, with a payload formatter (The
Things Stack) or a payload codec (ChirpStack), and puts the result in
`uplink_message.decoded_payload` or `object`. The app looks for a latitude
and a longitude in these places, in this order, and takes the first place
that has both:

1. the top level;
2. the objects `location`, `gps` and `value`;
3. Cayenne LPP: `gps_{channel}` as The Things Stack writes it,
   `gpsLocation.{channel}` as ChirpStack writes it; the lowest channel first.

| Position field | Names in the payload | Notes |
|---|---|---|
| lat | `lat`, `latitude`, `latitudeDeg`, `gps_lat` | degrees |
| lon | `lon`, `lng`, `long`, `longitude`, `longitudeDeg`, `gps_lng` | degrees |
| alt | `alt`, `altitude`, `height`, `gpsalt`, `gps_alt` | metres |
| accuracyM | `acc`, `accuracy`, `hacc` | metres |
| hdop | `hdop`, `gps_hdop` | |
| satellites | `sats`, `satellites`, `numsat`, `numsats` | |

Names are compared without regard to upper and lower case; a value may be a
number or a string that holds one. Altitude, accuracy, HDOP and satellites
are read from the same place as the latitude, and when absent there from the
top level. Speed and course are not read, because payloads give them without
a common unit.

A position is **valid** when it passes the test for gateway locations
(FDS-5.3), is not one of the fallback points of a tracker without a fix (doc
09 §6 rules 9 and 11), and the payload does not mark the fix as failed
(`fixFailed` true, `gnss_fix` false).

*Sources.* The names and the two marks are those TTN Mapper's server reads
(`ttnmapper-services` commit `27fd73d`,
`internal/ingressapi/utils/payload_fields_parser.go`), so that a node that
works with TTN Mapper's integrations works here. The Things Stack infers a
location from a subset of them (`lorawan-application-payload` commit
`1198ff1`, `location.go`). `gpsLocation` is the output of ChirpStack's
Cayenne LPP codec (`chirpstack` commit `fbdd5bf`,
`chirpstack/src/codec/cayenne_lpp.rs`); TTN Mapper's server does not read it.

### 3.3 Network id and Packet Broker rules

1. A reception with `packet_broker` metadata is *forwarded*:
   - `gatewayId` = `packet_broker.forwarder_gateway_id` when present, else the
     original id; `gatewayEui` = `packet_broker.forwarder_gateway_eui` when
     present, else derived from the id;
   - reception `networkId` = `thethingsnetwork.org` when
     `forwarder_tenant_id == "ttnv2"`, otherwise
     `NS_TTS_V3://{forwarder_tenant_id}@{forwarder_net_id}`;
   - `viaPacketBroker = true`.
2. A reception whose gateway id is then still `packetbroker` is discarded: it
   is the hub, not a gateway. The Things Stack writes this name for every
   forwarded reception, so this comes after rule 1, as in TTN Mapper v3
   (`ObjectCopy.kt` lines 214–244 at `be325ba`).
3. A reception without `packet_broker` metadata inherits the measurement's
   `networkId`.
4. A measurement is **PB-only** when it has at least one reception and all
   of them are forwarded. It is drawn as a ring (§4.8) and uploaded normally
   (ttnmapper.org attributes the receptions to the forwarding networks).
5. EUI derivation: a gateway id of the form `eui-` + 16 hex characters yields
   the upper-cased hex as EUI when no explicit EUI is present.

### 3.4 Upload contract — ttnmapper.org `POST /android/v4`

`https://integrations.ttnmapper.org/android/v4/`, `Content-Type:
application/json`, one measurement per request. Members whose value is null
are **omitted** (Moshi default in the original app). Field order is not
significant. Response: `{"success": true|false, "message": "…"}`; HTTP 200 is
expected even for `success:false`.

The endpoint has no published specification. The full contract — server
types, accepted values, the server's validation rules and messages,
responses, the network-id rules and the client obligations — is written down
in [09 Interface contract](09-ttnmapper-v4-contract.md), reconstructed from
the ingress API at the commit pinned there (§11: `ttnmapper-services`
`27fd73d`, imported from ingress-api `4e93ff6`) and from TTN Mapper v3. This table maps
the domain model onto it. Members marked *integer* must be JSON integers:
the server rejects the whole request when such a member holds a fraction or
is out of range.

| JSON key | Type | Source | Notes |
|---|---|---|---|
| `network_id` | string | measurement.networkId | omitted when unknown |
| `app_id`, `dev_id`, `dev_eui` | string | device ids | |
| `time` | integer | measurement.time | ns since epoch, `int64` |
| `port`, `counter` | integer | fPort, fCnt | `port` 0–255, omitted when fPort is null |
| `frequency` | integer | frequencyHz | Hz |
| `modulation` | string | `LORA`, `FSK`, `LR_FHSS` | |
| `bandwidth` | integer | bandwidthHz | Hz |
| `spreading_factor` | integer | | |
| `bit_rate` | integer | FSK only | |
| `coding_rate` | string | `4/5` form | |
| `gateways` | array | one object per reception | an empty array when the metadata names no gateway; the server accepts that (doc 09 §3) |
| `gateways[].network_id` | string | reception.networkId | |
| `gateways[].gtw_id`, `gtw_eui` | string | | |
| `gateways[].antenna_index` | integer | | |
| `gateways[].time` | integer | ns | |
| `gateways[].timestamp`, `fine_timestamp` | integer | | |
| `gateways[].fine_timestamp_encrypted`, `encrypted_fine_timestamp_key_id` | string | | base64 as delivered |
| `gateways[].channel` | integer | channelIndex | |
| `gateways[].rssi`, `signal_rssi`, `snr` | number | | |
| `gateways[].latitude`, `longitude` | number | gwLocation | |
| `gateways[].altitude`, `location_accuracy` | integer | gwLocation (rounded) | |
| `gateways[].location_source` | string | verbatim NS enum | |
| `gateways[].description` | string | | |
| `latitude`, `longitude` | number | position | required for upload |
| `altitude` | number | position.alt | metres above mean sea level (FDS-4.1), when known |
| `accuracy_meters` | number | position.accuracyM | |
| `satellites` | integer | position.satellites | when known |
| `hdop` | number | position.hdop | when known |
| `accuracy_source` | string | position.source | `gps`, `fused`, `nmea`, `node`, … |
| `experiment` | string | session.experimentName | omitted when not an experiment |
| `userid` | string | session.installationId (§3.8) | id of the installation that recorded the measurement; never empty |
| `useragent` | string | `ThingsMapper/<version> (<platform>; <os>)` | format subject to OP-1 |

Speed and bearing are **not** part of the contract and are not sent.

The server validates measurements that carry no `experiment` name (doc 09
§6): for example fewer than 4 satellites, an accuracy worse than 15 m or an
HDOP above 5 are rejected with `success:false` and a message. Things Mapper
applies the same rules on the device before queueing (FDS-10.5) and does not
send a measurement that would fail them; it is *withheld* locally. A
`success:false` from the server is therefore not expected in normal use: it
means the server's rules differ from the pinned contract (doc 09 §11) and the
item becomes *rejected* with the server message (FDS-10.2).

### 3.5 CSV export columns

RFC 4180: comma separator, CRLF line ends, UTF-8 without BOM, header row,
fields containing separators/quotes/newlines quoted, empty for null. One row
per reception; a measurement without receptions yields one row with empty
gateway columns. The legacy TTN Mapper column names and order are kept
(EVAL-21) and new columns are appended, so existing scripts keep working:

```
MeasurementId, ReceptionIndex,
Session, AppID, DevID, DevEui, Time, FPort, FCnt, Frequency, Modulation,
Bandwidth, SpreadingFactor, Bitrate, CodingRate, GatewayId, GatewayEui,
AntennaIndex, GatewayTime, GatewayTimestamp, FineTimestamp,
FineTimestampEncrypted, FineTimestampEncryptedKeyId, ChannelIndex, Rssi,
SignalRssi, Snr, GatewayLatitude, GatewayLongitude, GatewayAltitude,
GatewayLocationAccuracy, GatewayLocationSource, Latitude, Longitude,
Altitude, AccuracyMeters, Satellites, Hdop, AccuracySource, Experiment,
UserId, UserAgent,
NetworkId, GatewayNetworkId, ViaPacketBroker, Level, Speed, Bearing,
PositionAgeMs, UploadState, PositionMethod, DeliveryDelayMs,
ReceptionTime, NoPositionReason, UploadStateCustom
```

`Session` is the ISO-8601 UTC start time of the session (as in TTN Mapper);
`Time`, `ReceptionTime` and `GatewayTime` are ns since epoch (as stored),
`Level` the computed signal level, `UserId` the session's installation id
(§3.8), `UploadState` the state of the measurement's ttnmapper.org outbox
item (`pending`, `done`, `retry`, `rejected`, `expired`, `discarded`,
`withheld:<reason>` per FDS-10.5, or empty when no item exists);
`UploadStateCustom` says the same for the custom endpoint. `PositionMethod`
says how the position was taken (FDS-4.3; `NODE`: sent by the node itself,
FDS-4.6) and `DeliveryDelayMs` is the delivery delay (FDS-4.3);
`NoPositionReason` is the reason of FDS-4.6.

### 3.6 GeoJSON export

A `FeatureCollection` containing, in this order: one `Point` feature per
geo-tagged measurement (`properties`: `kind: "measurement"`, `id`,
`session`, `time` (ISO-8601), `dev_id`, `f_cnt`, `frequency`, `sf`, `bw`,
`best_level`, `best_rssi`, `best_snr`, `gateways` (count), `pb_only`,
`colour` (hex), `position_method`, `delivery_delay_ms`, `altitude`),
optionally one `LineString` per reception with a valid gateway location
(`kind: "reception"`, `measurement_id`, `gateway_id`, `rssi`, `snr`,
`level`), and one `Point` per gateway with a valid location
(`kind: "gateway"`, `gateway_id`, `eui`, `network_id`, `description`,
`receptions`, `best_level`, `altitude`), and optionally one `LineString` per
session for its track (`kind: "track"`, `session`, `start` and `end`
(ISO-8601), `fixes` (count); the fixes in time order, FDS-4.5). Coordinates
are `[lon, lat]`. The height, in metres above mean sea level, is the property
`altitude` of a point, when known: GeoJSON reserves the third coordinate for
the height above the ellipsoid (RFC 7946 §4).

### 3.7 Profile file and provisioning file

**Profile JSON** (export, import, QR; never contains the installation id,
and contains the secret only when the user chose *Include key*, FDS-1.5):

```json
{
  "thingsmapper_profile": 1,
  "name": "My node on TTN eu1",
  "type": "tts_v3",
  "host": "eu1.cloud.thethings.network",
  "port": 8883,
  "tls": true,
  "application_id": "my-app",
  "tenant_id": "ttn",
  "device_ids": ["mapper-01", "tracker-7"],
  "position_modes": {"mapper-01": "app", "tracker-7": "node"},
  "all_nodes": false,
  "topic_override": null,
  "contribute": true,
  "send_to_custom": true
}
```

`type` is `tts_v3`, `chirpstack_v4`, `tts_v3_proxy` or
`chirpstack_v4_proxy`; ChirpStack profiles carry `application_id` (UUID),
`device_ids` (EUIs), and optional `username`, `topic_prefix` and
`network_name` (FDS-1.3). Proxy profiles (FDS-1.8) carry the proxy's address
in `host` and `port` (default 443, always TLS) and `device_ids` (device ids
for `tts_v3_proxy`, EUIs for `chirpstack_v4_proxy`), and no
`application_id`, `tenant_id` or `topic_override`: the stream code names the
application. `position_modes` gives the position mode per device (`app` or
`node`, FDS-4.6); for a device that is not in it the app decides (FDS-4.6).
`all_nodes` selects *all nodes of the application* (FDS-1.2).
`ca_certificate` holds the profile's own certificate authority (PEM), which
is not a secret. The acknowledgement of a connection without TLS is not
carried: an import with `"tls": false` asks for it. With *Include key* the
member `"secret"` holds the API key (The Things Stack), the password
(ChirpStack) or the stream code (proxy profiles).

An import trusts nothing in the file. Required are `thingsmapper_profile`,
`type` and what the form of that type requires, such as `host`; every text
passes the rules of its field in the editor and holds no control characters. A
member that is left out gets the value a new profile starts with; `null` or an
empty text means empty, so an export writes `"tenant_id": null` for a profile
without tenant. Without `port` it is the usual one, 8883 with and 1883 without
encryption. `contribute` counts for ChirpStack only with a `network_name`.
Unknown members are ignored. More than 65,536 characters are not read. Of
`ca_certificate`, of a file chosen in the editor and of `ca_file` below, only
the certificates are kept: a private key in the same file is never stored.

**Provisioning file** (kiosk and desktop). Exactly one file is read: the
first that exists of

1. the path given with `--config` (if that path does not exist, the start
   screen reports it — the search does not fall through to 2 and 3);
2. `$XDG_CONFIG_HOME/thingsmapper/config.toml` (default
   `~/.config/thingsmapper/config.toml`) — the user file;
3. `/etc/thingsmapper/config.toml` — the system file.

Files are never merged: a user file replaces the system file as a whole, so
the complete provisioning of a device is always visible in one file.
Command-line options (e.g. `--kiosk`) override the values of the file. A
missing file is not an error; the application then runs on its stored
settings alone. The provisioning file cannot set the installation id: an
`installation_id` key anywhere in it is ignored and reported in the
diagnostics (§3.8). `send_failing_check = true` switches on the override of
the upload check for the custom endpoint without a dialog; Settings and the
diagnostics show the warning instead (FDS-10.5).

```toml
[app]
kiosk = true
auto_start_mapping = true
theme = "auto"           # light | dark | auto
locale = "nl"
show_all_settings = false  # true: every parameter (FDS-12.2)

[display]
keep_screen_on = true
# night_brightness = 30   # percent: dim the kiosk at night (FDS-15.5, after 1.1)

[gnss]
source = "nmea"          # nmea | manual
nmea_device = "/dev/serial0"  # the shield; on USB: "/dev/serial/by-id/…"
nmea_baud = 9600
# latitude = 52.0861      # for manual: the fixed position (FDS-4.1)
# longitude = 5.1187
# altitude = 4.2

[upload]
consent = true           # explicit; false disables ttnmapper.org upload
wifi_only = false        # true: only over Wi-Fi or a wired network (FDS-10.2)
experiment = ""          # non-empty marks every session as experiment

[upload.custom]          # optional custom endpoint (FDS-10.4)
enabled = true
url = "https://mapper.example.org/ingest"
auth = "bearer"          # none | bearer | basic
secret_file = "secrets/custom-endpoint.key"  # token, or "user:password" for basic; or secret_env = "…"
format = "ttnmapper"     # ttnmapper | tts_uplink (FDS-10.6)
send_failing_check = false  # true: override of the upload check (FDS-10.5)

[[upload.custom.headers]]  # any number (FDS-10.4)
name = "X-Experiment"
value = "{experiment}"   # or value_file / value_env for a secret value

[storage]
limit_mb = 1024          # size warning (FDS-6.3)
export_dir = "/media/kiosk/USB"  # optional; default: first removable volume (FDS-7.1)

[status_page]
enabled = false          # FDS-15.3
port = 8787

[[profiles]]
name = "TTN eu1"
type = "tts_v3"
host = "eu1.cloud.thethings.network"
port = 8883
tls = true
application_id = "my-app"
tenant_id = "ttn"
device_ids = ["mapper-01"]
all_nodes = false        # true: every node that sends its own position (FDS-1.2)
position_modes = { mapper-01 = "app" }  # app | node (FDS-4.6); optional
contribute = true        # to ttnmapper.org
send_to_custom = true    # to the custom endpoint
# insecure_acknowledged = true   # needed with tls = false
# ca_file = "ca.pem"             # own certificate authority
api_key_file = "secrets/ttn-eu1.key"   # relative to this file; or api_key_env = "THINGSMAPPER_TTN_KEY"
active = true
```

A ChirpStack profile in the file has `username`, `password_file`,
`topic_prefix` and `network_name` instead of the members of The Things
Stack. Writing `insecure_acknowledged = true` is the owner's acknowledgement
of a connection without TLS; without it a profile with `tls = false` is
refused with a diagnostic. Secrets are read from `*_file` or `*_env`; they
are never written back. A relative `*_file` path is resolved against the
directory of the provisioning file. A secret file is accepted only when it
is a regular file **owned by the user the application runs as** and grants
**no permission to group or others** (mode `0600` or `0400`); any other file
is refused with a diagnostic naming the path, its owner and mode, and the
expected owner and mode. The application never runs as root — the kiosk runs
as its autologin user — so a secret under `/etc/thingsmapper/` must be owned
by that user (`chown <kiosk-user>: …; chmod 0600 …`); a root-owned `0600`
file would be unreadable.

A mistake costs no more than what it is about, and each is reported with its
line and key, never with a secret:

| Mistake | The application |
|---|---|
| the file cannot be read, or is not TOML | uses nothing of it; the profiles of its last right version stay |
| a key that is not known, or that this version does not use yet | goes on without that key |
| a wrong value in `[app]`, `[gnss]`, `[storage]` or `[upload]` | goes on without that value, as if it were not written |
| anything wrong in a profile, its secret included | leaves out that profile |
| anything wrong in `[upload.custom]`, its secret included | keeps the custom endpoint off; uploads to ttnmapper.org go on |

The profiles of the file stand beside those the user made, and only the file
changes them. One that is no longer in the file goes at the next start; the
position modes that the app found out itself (FDS-4.6) stay. Names in the file
are unique: of two profiles with the same name the second is left out.
`active` names the profile to start with; without it that is the first one.
The app tells the mistakes in a banner at every start until they are gone, and
in the diagnostics together with the file it used.

### 3.8 Installation id

The installation id identifies one installed copy of Things Mapper towards
ttnmapper.org: it is sent as `userid` (§3.4). It is the mandatory condition
of the TTN Mapper author's permission: the TTN Mapper maintainer must be able
to recognise, and filter out, the data of every single installation
(REQ-C-012).

| Aspect | Rule |
|---|---|
| Format | Random UUID version 4 in canonical lower-case form, 36 characters (`xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx`) — the format TTN Mapper v3 uses (`UUID.randomUUID()`, stored as `PREF_MAPPER_IID`, EVAL-17) |
| Creation | Once, at the first start of an installation, **before** any other first-run step reads it, and stored durably before it is used. (TTN Mapper v3 derived the default experiment name before its new id was saved and so stored `experiment_` without the id, EVAL-32.) |
| Scope | One id per installation: per edition and device on Android and iOS (the Free and Paid editions are separate installations), per user data directory and machine on desktop and Raspberry Pi |
| Lifetime | Unchanged for the life of the installation. The app offers no reset (REQ-F-087). *Delete all data* (FDS-6.4) keeps the id. A new id exists only for a new installation: uninstall and reinstall, the platform's *clear app data*, or removal of the desktop data directory |
| Never copied | Not in cloud backups or device-to-device transfer, profile files or QR codes (§3.7), provisioning files (§3.7), or the Free → Paid import (FDS-17.5) |
| Copied machine data (desktop, Raspberry Pi) | The id is stored with a fingerprint of the machine (derived from `/etc/machine-id`). When the fingerprint does not match at start-up — the data directory or an SD-card image was copied to another machine — a new id is created and a diagnostics event records the change. A clone that keeps the same `/etc/machine-id` cannot be detected, so the Raspberry Pi guide tells how to prepare an image for cloning (remove the id file and empty `/etc/machine-id`) |
| Attribution | Every session stores the id of the installation that recorded it (`session.installationId`). Uploads (§3.4) and exports (§3.5) of a measurement use that value, so a measurement is always attributed to the installation that recorded it. Sessions imported from another installation (FDS-17.5) keep their original id; sessions imported from CSV (FDS-7.3) keep the file's `UserId` and are never uploaded (FDS-10.1) |
| Visibility | Settings (*Upload*) and *About* show the id with a *Copy* action (FDS-12.2). It is not a secret and may appear in exports and bug reports |
| Other use | None: the id is not sent to the sponsor catalogue, the funding data host or any other party (REQ-F-154, REQ-NF-022) |

*Realises* REQ-C-012, REQ-F-087.

## 4. Functions

Each function lists: purpose, trigger, behaviour, rules, outputs, errors and
the requirements it realises.

### FDS-1 Profiles and linking

#### FDS-1.1 Manage profiles
*Purpose.* Keep the connection settings for the nodes to map. *Behaviour.*
Create, edit, duplicate, delete; a profile has the fields of §3.1. Every
MQTT profile can hold a certificate authority of its own (PEM file) for a
private server. A duplicate has every field but the secret, which the editor
asks for: it stays in one place. Deleting a profile deletes its secret too,
asks first, and is refused for the profile of a session that runs. A profile
of the provisioning file can only be duplicated (§3.7).
A profile may be saved without a device; it is then *incomplete*: it is kept
with its secret, because a network server's console shows a new key only
once, but it cannot be started until a device is chosen (FDS-12.1). Secrets
are stored through the secure-storage port; the profile record holds only a
reference. Every secret — API key, password, authorisation header, stream
code — is edited in a *secret field*: its content is hidden by default, a
reveal control shows it and hides it again, and it is hidden again when the
screen is left; keyboard suggestions, autocorrection, automatic capitals and
spaces and keyboard learning are off, and pasted text is kept as it is.
Outside the editor a secret appears only as *set* or *not set*; a secret
that can no longer be read — for example after the app's data was restored
on another phone — counts as *not set*, and the editor asks for it.
*Realises* REQ-F-001, REQ-F-007, REQ-F-170, REQ-F-171, REQ-NF-021.

*Changes during a session* (REQ-F-007):

| Change to the active profile | Effect while a session runs |
|---|---|
| Add or remove a node, switch *all nodes* | At once: the app subscribes to the topics of a new node and leaves those of a removed one; stored measurements stay |
| Position mode of a node | From the next uplink (FDS-4.6) |
| Name | At once |
| *Contribute*, *Send to my server* | At once; switching off discards what waits, and *Save* first says how much that is (FDS-10.1) |
| Anything else: host, key, TLS, certificate, application, topic, network name; or no node left | *Save* asks to stop the session first |

#### FDS-1.2 The Things Stack v3 profile
*Fields.* Host (presets `eu1`, `nam1`, `au1` `.cloud.thethings.network`;
free text), application id, tenant id (default `ttn`; empty allowed for
single-tenant), API key (secret), device ids (≥ 1 to start), TLS (default
on, port 8883; off → port 1883 and the *insecure acknowledged* flag must be
set by the user in the editor), own certificate authority (optional),
*contribute* and *send to my server* (both default on; they take effect only
while the consent, or the custom endpoint, is on), optional topic override.
*Derived.* MQTT username = `{application_id}@{tenant_id}` (or
`{application_id}` when tenant empty); topics = one
`v3/{username}/devices/{device_id}/up` per device, or
`v3/{username}/devices/+/up` with filtering when the user selects *all nodes
of the application*. With that choice every node heard that sends its own
position is mapped, in mode `NODE` (FDS-4.6); a node without a position is
listed as heard but mapped only when the user adds it, because one that
stays behind would be placed at the phone's position. *Validation.* Ids
match TTS id rules (`^[a-z0-9](?:[-]?[a-z0-9]){2,}$`), key non-empty, host
resolvable format. An API key that does not have the known form — `NNSXS.`
followed by two dot-separated parts of base32 characters (`A`–`Z`, `2`–`7`),
39 and 52 long, 98 characters in all — is reported before saving with what
differs (for example a space or a missing dot); the user may still save it,
because the form is not guaranteed by The Things Stack.
*Linking with the key* (ADR-0011 D1). The editor asks for the host first and
the API key second. After the key is pasted (or entered) and passes the form
check, the editor sends one `GET https://{host}/api/v3/auth_info` with the
key as bearer token — only to the chosen host, only over HTTPS, once per key
and host, and again only when the host could not be reached and the user
asks for it — and reads the answer. A preset host is asked as soon as the user
chooses it. When the user changes the host by hand after the key was filled in,
the editor asks only on *Look up this key on {host}*: half a name may be the
server of somebody else.

| Answer | Editor |
|---|---|
| An application key with `RIGHT_APPLICATION_TRAFFIC_READ`, directly or implied by `RIGHT_APPLICATION_LINK`, `RIGHT_APPLICATION_ALL` or `RIGHT_ALL` | fills the application id, keeps or sets the tenant (`ttn` for The Things Network hosts; for The Things Stack Cloud the tenant in the host name), shows "Key of application *x* — may read uplinks" |
| An application key without that right | fills the application id, shows that the key cannot read uplinks and names the right to add in the console |
| A key of a user, gateway or organisation | shows that an application key is needed; fills nothing |
| `401` with the error `api_key_expired` | shows that the key has expired and a new one is needed |
| Any other `401` (`api_key_not_found`, `invalid_authorization`) | shows that the key is not known on this host and suggests the other cluster presets; the key is sent there only when the user chooses one |
| Transport failure, timeout (10 s) or another answer | shows that the host could not be asked, with *Try again*; application id and tenant are entered by hand or with the paste helper |

The answer fills fields the user can still edit; nothing is saved before
*Save*. *Paste helper.* Pasting text of the form `{application}@{tenant}`
into the application id field fills application id and tenant.
*Realises* REQ-F-002, REQ-F-005, REQ-F-027, REQ-F-171, REQ-F-175, REQ-F-176.

#### FDS-1.3 ChirpStack v4 profile
*Fields.* Host, port (default 8883 with TLS, 1883 without), TLS (default on;
off as in FDS-1.2), own certificate authority (optional), username/password
(optional secret), application id (UUID), device EUIs (≥ 1 to start, 16 hex)
or *all nodes of the application* (FDS-1.2), optional topic prefix, optional
topic override, network name (optional), *contribute* and *send to my
server*. *Derived.* Topics
`{prefix}application/{applicationId}/device/{devEui}/event/up`, or `+` for
all devices with filtering.
*Network name.* The name under which the network is known at ttnmapper.org;
it becomes the network id `NS_CHIRP://{network name}` of the measurements
(REQ-F-024). The caption says: "Fill in the same name as in the header
`TTNMAPPERORG-NETWORK` when ChirpStack already sends to TTN Mapper;
otherwise choose a name that only your network uses." Any text that is not
empty is accepted, as on the server; spaces around it are removed. The app
proposes no name, least of all the broker's address: an address such as
`192.168.1.10` occurs in many networks, and it would be published. As long
as the name is empty *contribute* is off and cannot be switched on; a tap on
it leads to the field. Mapping, export and the custom endpoint work without
a name. *Realises* REQ-F-003, REQ-F-005, REQ-F-024, REQ-F-086.

#### FDS-1.4 Test connection
*Behaviour.* From the editor, run the link state machine (§5.2) once with
the edited values: resolve → connect → authenticate → subscribe → wait up to
60 s for a message → parse it. Report the first failing step with its cause
(DNS, TCP refused/timeout, TLS handshake, a certificate that is not accepted
with its subject and issuer, authentication refused, authorisation refused
on subscribe, message received but not parseable), or success with
device/gateway summary. No message within the 60 s is an outcome of its own,
*connected, nothing heard yet*, and not a failure, because many nodes send
only once every few minutes; a Mosquitto that keeps rights in an access list
(`acl_file`) also ends here, because it accepts the subscription and then
delivers nothing (`src/security_default.c` at tag `v2.0.22`): the test keeps listening while its screen is
shown, and the device ids can be entered by hand. The test subscribes to all
devices of the application (`+`) while it listens; after a successful test
the editor offers the device ids (The Things Stack) or EUIs (ChirpStack) it
received uplinks from, for selection, and only those selected are saved; nodes
of the profile that were not heard stay in it, because the test says nothing
about them. The
list shows with each node whether its messages hold a position of its own
(§3.2.3), which sets its position mode (FDS-4.6), or that the network server
does not decode them; it asks to select the nodes that travel with the phone
and those that send their own position, and links to the help sheet of
FDS-1.7. The test never stores anything and never uploads. *Realises*
REQ-F-004, REQ-F-176, REQ-F-183, REQ-F-190.

#### FDS-1.5 Import, export, QR
*Behaviour.* Export writes the profile JSON of §3.7 as a file or shows it
as a QR code (compact JSON). By default it carries no secret. An *Include
key* option adds the secret (`secret` member) after a brief warning that
anyone with the file or a photo of the code can use the key; it is off
again for the next export. Import — from a file, or on Android by scanning
the code — shows the profile, whether it carries a key, and its source (file
name, or *QR code*) before saving; a carried key goes to secure storage,
and without one the editor asks for the secret. The installation id is
never part of the JSON (REQ-C-012).

A file with a key can be read by its owner only, where the file system knows
such rights. A profile of the provisioning file is neither exported nor shown as
a code: whoever runs the computer has set it. A profile without a key has no
*Include key*. A profile that does not fit in a code says so and can go as a
file. An import is always a new profile and never replaces one. It is refused
as a whole, with the reason, when it holds no profile, comes from a newer
version, is of a kind that the build has no module for, or has members that are
missing or wrong; these are named. The kiosk has no dialog to choose a file: it
shows the code, and files go by the USB stick (FDS-15).

*Share.* On a phone a file can also go straight to another app, through the share
sheet of the system. The app that the user chooses there can read this one file and
nothing else. The copy it reads lies in the app's own storage and is deleted after an
hour, or at the next start after that, because it may hold a key. The app does not
learn whether, or with whom, the user shared it.

*Scanner.* On a device with a camera *Import* first asks: a code or a file.
Android asks for the camera when the scanner opens, and only then. A code that
holds no profile is named and scanning goes on. The camera runs only while the
scanner is in front, and nothing that it sees is kept or sent. *Realises* REQ-F-006
(ADR-0011 D3).

#### FDS-1.6 Active profile
Exactly one profile is active. Activating another while a session runs asks
to stop the session first. The active profile is shown on the main screen.
*Realises* REQ-F-007.

#### FDS-1.7 Nodes of an application
The app cannot limit which devices an application holds. With the
application wildcard (FDS-1.2, FDS-1.3, FDS-1.4) — and with a proxy
stream, which carries the whole application (ADR-0013) — every uplink of
the application reaches the phone, and the app keeps only those of the
profile's devices (REQ-F-005).

*Help sheet* "Setting up an application for mapping", opened from the
*Nodes heard* list (FDS-1.4), the nodes of the session statistics
(FDS-9.2) and the hint below:

1. Put the nodes you map in an application of their own:
   uplinks of other nodes in the application reach the phone too and
   use data for nothing (REQ-NF-007).
2. Select nodes that travel with you: a node without GPS that stays behind
   would be placed at your position. A node that sends its own position
   (step 5) may be anywhere.
3. More nodes along give more points: every node that travels with you
   is geo-tagged alike and adds measurements and detail to a campaign,
   as long as each keeps to the limits of step 4.
4. Know your limits. The radio rules of your region always apply: the
   duty cycle in Europe (EU868), other limits elsewhere, such as a
   maximum time per transmission. The Things Network adds its fair use
   policy, which limits each node's airtime and downlinks per day. On a
   network server of your own that policy does not apply, so your nodes
   may send more often; the map then shows the coverage of your own
   gateways.
5. A node with GPS places its own points. Your network server must decode
   its messages into fields such as `latitude` and `longitude`: with a
   payload formatter in The Things Stack, a payload codec in ChirpStack. The
   sheet lists the names the app reads (§3.2.3). If the application already
   has TTN Mapper's integration, TTN Mapper gets these points from there:
   switch *Contribute* off in the profile, or each point is sent twice
   (REQ-NF-007).
6. Switch ADR off on a node that travels with you and choose its data rate
   yourself. With ADR on, the network changes data rate and power on the
   way, and the points cannot be compared. At a fixed place ADR may stay on:
   the result then stands for a device installed there. This is set in the
   node, not in the app.

*Overview.* A session counts the uplinks of every device it hears, mapped or
not (TDS-4.4); the session statistics list them (FDS-9.2). Of an unselected
device's uplinks nothing is kept but the count and the time it was last
heard. *Hint.* Unless the profile maps *all nodes of the application*, the
first uplink of an unselected device in a session raises a banner, once per
session: "Your application also sends uplinks of nodes you do not map — they
use data for nothing." with *How to set up an application* (opens the help
sheet) and *Dismiss*. *Realises* REQ-F-183, REQ-F-190.

#### FDS-1.8 Proxy profile
*Fields.* Proxy address (host, port default 443; always TLS), stream code
(secret field, FDS-1.1), device ids (*The Things Stack via proxy*) or EUIs
(*ChirpStack via proxy*), at least one to start, *contribute* and *send to
my server*, and for ChirpStack the network name (FDS-1.3). No application
id, tenant or topic: the stream code names the application (ADR-0013 D4).
*Creation.* By pasting the stream code the proxy's operator gives, or by
importing a profile QR code that carries it (FDS-1.5). *Test connection.*
One request to the proxy (FDS-3.6) for the uplinks it holds for the stream,
waiting up to 30 s when it holds none; transport and TLS failures are
reported as in FDS-1.4, and:

| Outcome | Editor |
|---|---|
| The connection is closed without an answer | "The proxy does not answer for this stream code — check the code with the proxy's operator" (ADR-0013 D2) |
| The proxy holds nothing for the stream code (`seen: false`) | "No uplink has reached the proxy for this stream code yet — check that the network server's integration sends it in the header `Things-Mapper-Stream`" |
| Uplinks | *Nodes heard* (FDS-1.4) from the devices in the items |
| `404` on the app's contract path (`/v1/…`) | "This proxy no longer speaks the app's contract version — update the app" (doc 10) |

*Realises* REQ-F-184, REQ-F-176, REQ-F-183.

### FDS-2 Session control

#### FDS-2.1 Start and stop
*Trigger.* Primary control (`SCR-02`, `SCR-03`, `SCR-30`, `SCR-40`),
notification action, kiosk auto-start. *Preconditions to start.* An active
profile exists with at least one device, or with *all nodes of the
application* (FDS-1.2). Unless every node of the profile sends its own
position (FDS-4.6), also: on Android the precise location permission is
granted and location is switched on in the phone's settings (otherwise the
permission step of FDS-12.1 runs first, and once it is satisfied the start
continues without a second action); a position source is chosen (FDS-4.1).
The notification permission (API 33+) is asked in the same step, but a
refusal does not prevent the start: Android runs the foreground service
without it and then lists it only in its Task Manager. *Behaviour.* Start
creates a session, starts the position source — not when every node sends
its own position — and the link; the state machine of §5.1 governs the rest.
Start with a profile without a node or without a position source opens the
step that is missing.

*Stop* works in *Starting* and in *Running*. A stop is a stop: when it is
finished, nothing is received, measured or sent any more. In the state
*Stopping*, which takes at most 10 s, the app:

1. disconnects the link and processes the messages that have already arrived;
2. settles the measurements that still have a provisional position with the
   fixes at hand (FDS-4.3);
3. completes the upload requests that are already under way and records their
   answers; a request without an answer by then is broken off;
4. sets every other upload item that still waits, one of an earlier
   interrupted session (FDS-2.5) included, to *discarded* (FDS-10.2): the
   queue is empty, the measurements stay on the device;
5. stops the position source, unless the map still shows the own position,
   and closes the session with its end time.

While uploads still wait, the primary control asks nothing, but the summary
after the stop offers them: "What was not sent is kept on this phone." with
*Upload again (42)* (FDS-10.2). The summary also gives the duration, the
distance, the gateways, the packets with those without a position, and what
the uploads came to; this follows what happens after *Upload again*. It stays
until the user closes it or starts again. *Realises* REQ-F-010, REQ-F-012,
REQ-F-082, REQ-F-191.

#### FDS-2.2 Session state
States and transitions in §5.1. The state is published to all shells; the
notification (Android) mirrors it. *Realises* REQ-F-010, REQ-F-014.

#### FDS-2.3 Background operation
Android: the session runs inside a foreground service of type `location`,
started with `startForegroundService` and promoted with `startForeground`
immediately (within 5 s), holding a partial wake lock while a session is
active; the notification shows link, GNSS, packets and last-packet age and
offers *Stop*; it is posted again only when its content changes — the
last-packet age is the notification's own timestamp, which the system keeps
current without new posts. So it says in words how the position is (*position
good*, *poor*, *stale*, *searching*) and gives no metres, which change every
second. A session in which every node sends its own
position (FDS-4.6) has no use for the location: its service has the type
`connectedDevice`, which Android describes as "interactions with external
devices" over, among others, a network connection. The type `dataSync` does
not fit, because Android 15 stops it after 6 hours a day in the background.
*Sources.* Android developer documentation, read 2026-12-22: "Foreground
service types" and "Foreground service timeouts".

*Out of sight.* While no view of the app can be seen — the screen off, another
app in front, the window minimised — the screens ask for nothing and the map is
not drawn; the session goes on without them. Without a session the receiver then
stops after 5 s, so the app never follows a user who has pressed *Stop* and gone
on to something else (REQ-NF-007).
Desktop/Pi: the process runs as long as the window or the systemd unit
lives. *Keep screen on while mapping* (setting; default on for phones and
the kiosk, off on the desktop) keeps the display from switching off while a
session runs and a view of the app is in front. A session that starts or stops
counts too; one that ended in an error does not. On the kiosk the compositor does it
(TDS-9.3), so there is no such row. *Realises* REQ-F-011,
REQ-F-015, REQ-F-092, REQ-F-191, REQ-NF-060.

#### FDS-2.4 Auto-start and resume (kiosk)
With `auto_start_mapping = true` a session starts as soon as the active
profile and, where the session needs it (FDS-4.6), the position source are
available at launch. After a crash or power loss the supervisor restarts the
process, the interrupted session is closed (FDS-2.5) and a new one starts.
When a session ends in *Error*, the kiosk shows the reason and starts a new
session every 10 minutes until one runs, or until the user presses *Close*.
*Realises* REQ-F-013, REQ-NF-012.

#### FDS-2.5 Interrupted session
When the process ended without a stop — a crash, a power cut, or the system
closed the app — the next start finds a session without an end time. Before
anything else the app then: settles its provisional measurements from the
stored track (FDS-6.1); returns upload items that were under way to
*pending*, because it is unknown whether they arrived; and closes the
session with the time of its last record, marked *interrupted*. An
interruption is not a stop: what waited for upload is sent now, without a
session having to run, as long as the app is open; no background job is
scheduled for it. A phone or desktop says so once: "Mapping was interrupted
at 14:32. 42 points are still being sent." and does not start a new session
by itself; the kiosk does (FDS-2.4).

*Ended by the system.* When the system asks the app to end — the UPS or
somebody else shuts the Raspberry Pi down, or the user logs out — the app
uses at most 10 s to do it in order: steps 1–3 and 5 of *Stop* (FDS-2.1).
Step 4 is left out, so that the queue stays as it is, and the session is
marked *interrupted*. The next start goes on as above, and says so once as
well. Closing the window of the desktop app is no such request but the user's
own wish: it runs *Stop* first, as *Exit* does on the kiosk (FDS-15.1).

*One copy at a time.* On a computer only one copy of the app runs for each
user. A second one would take the session of the first for an interrupted one
and send its uploads again, so it only says "Things Mapper is already
running" and opens nothing. *Realises* REQ-F-012, REQ-F-082, REQ-NF-010,
REQ-F-192.

### FDS-3 Ingest

#### FDS-3.1 Link management
*Behaviour.* One MQTT connection per session (MQTT 3.1.1, clean session, QoS
0 subscriptions, keep-alive 30 s, client id `thingsmapper-<random>`), TLS
per profile, credentials from secure storage. On loss the link reconnects
with exponential backoff 1, 2, 4 … 60 s (± 20 % jitter) for as long as the
session is active; each attempt and outcome is a diagnostic event.
Authentication (`CONNACK` not authorised / bad credentials) and subscribe
refusal are **terminal**: the session goes to *Error* with an explanation
and a link to the profile editor. Every other failure is transient, a
certificate that is not accepted included: while the link keeps trying, a
warning shows the certificate's subject and issuer and offers *Edit
profile*, where a certificate authority can be added. A Raspberry Pi that
starts with a wrong clock so recovers when the clock is set. Messages
arriving while the pipeline is busy are queued (bounded, see FDS-5.1).
*Realises* REQ-F-020, REQ-F-025, REQ-F-027, REQ-NF-011, REQ-NF-020.

#### FDS-3.2 Parsing
The adapter selected by the profile type applies §3.2 and produces a parsed
uplink or a parse error. Parsing is lenient: unknown members are ignored,
absent optional members are null, malformed values in optional members are
nulled with a diagnostic. *Realises* REQ-F-021, REQ-F-022.

#### FDS-3.3 Packet Broker and network id
§3.3 applied to every reception; for ChirpStack the network name of the
profile (FDS-1.3). *Realises* REQ-F-023, REQ-F-024.

#### FDS-3.4 Malformed messages
A parse error increments the *parse errors* counter, stores a redacted
sample (masked as in FDS-13.2, truncated to 4 kB) in the diagnostics ring
buffer (last 20), and leaves the session running. Ten consecutive parse
errors raise the *format mismatch* warning ("Messages arrive that the app
cannot read. Check which network server the profile is for."). *Realises* REQ-F-022, REQ-F-112.

#### FDS-3.5 Duplicate merge (optional)
Two parsed uplinks with the same device, `fCnt` and `time` within 30 s are
merged: receptions of the second are appended to the first measurement if
it has not been uploaded yet, otherwise the second is stored as a separate
measurement flagged *duplicate*. Off by default. *Realises* REQ-F-026.

#### FDS-3.6 Proxy link and catch-up
*Behaviour.* For a proxy profile the link is a loop of long-polling
requests over HTTPS instead of an MQTT connection (ADR-0013 D5):
`GET /v1/uplinks?after={cursor}&wait=30` with the stream code in the header
`Things-Mapper-Stream`, never in the URL; the next request goes out as soon
as an answer has been handled. Each item carries the network server's JSON,
its source and its id; the adapter of the source parses it (FDS-3.2) and
the device filter keeps the profile's devices (FDS-1.7). A session starts
after the newest uplink the proxy holds (doc 10): uplinks from before the
session have no track to be placed on and are not fetched (REQ-NF-007).
*Catch-up.* The cursor of a binding is kept for the session; after a gap
the next request asks from it and receives what the app missed, as far as
the proxy's retention reaches. Those uplinks are placed at their reception
time on the session's track and drawn as late (FDS-4.3, FDS-8.6); an item
whose id is not newer than the cursor is ignored. *Failures.* Transport
failures and timeouts are transient and retried with the backoff of
FDS-3.1. The app waits 45 s for an answer, longer than the 30 s for which
the proxy holds a request, so a quiet stream is not a timeout. A connection
closed without an answer has two possible causes that look alike: the
proxy does not allow the stream code, or it is not running (ADR-0013 D2).
What the app does depends on whether the proxy has answered in this session:

- *Not yet:* three closed connections in a row are **terminal**: the
  session goes to *Error* with "The proxy does not answer for this stream
  code" and a link to the profile editor.
- *Answered before:* the code was allowed, so the proxy is probably
  restarting. The app keeps retrying with the backoff for as long as the
  session is active; from the third closed connection in a row it shows the
  warning "The proxy no longer answers — still trying", until an answer
  arrives.

*Realises* REQ-F-025, REQ-F-184, REQ-F-185, REQ-NF-011.

### FDS-4 Positioning

#### FDS-4.1 Sources
| Source | Platform | Delivers |
|---|---|---|
| `gps` | Android (platform GNSS, GPS provider) | lat, lon, alt, accuracy, speed, bearing, fix time, satellites (from GNSS status when available) |
| `fused` | Android with Play Services flavour | as `gps` without satellites |
| `network` | Android | about where the phone is, with an accuracy; shown on the map only, never used for a measurement; off by default (*Approximate position* below) |
| `nmea` | Desktop and Raspberry Pi: a receiver on a serial port, either on a shield (Dragino LoRa/GPS HAT) or on USB | GGA/RMC/GSA by [document 13](13-gnss-receiver.md): lat, lon, alt, hdop, satellites, speed, course; accuracy estimated from HDOP × 5 m |
| `car` | Android Auto | host location when granted |
| `manual` | all | a fixed position entered by hand (latitude, longitude, altitude optional), without accuracy, HDOP or satellites; for a fixed installation or a place without reception |

*Choosing the source.* One form, in the settings (FDS-12.2) and on the
desktop also in the onboarding (FDS-12.1): the source; the port and its
speed (`nmea`, from a list of the ports found) or the fixed position
(`manual`: fields, or *Use the centre of the map*); and below it the live
status of that source — state, position, accuracy, satellites, age — so that
the user sees at once whether it works. A phone offers *This phone's GPS*
(default, taken at the first start without a question), in the builds with
Google Play services also these (`fused`), and *Fixed position*. A measurement at a fixed position is
uploaded like any other, with `accuracy_source` `manual`; while the fixed
position is in use the GNSS indicator says so. There is no source that
replays a recording (REQ-C-015). Which sources a build offers follows from
its modules (REQ-NF-046).

*Google Play services* work the position out from GPS, Wi-Fi and the mobile
network. That can be quicker or steadier between tall buildings, and it is
never needed: the phone's own GPS stays the default and does the same work. It
is a choice of the user, because Google may receive data for it; the choice and
the privacy page say so, only in a build that has it. Without a working
version of these services on the phone the status says that, and the app asks
again every 30 s. When a build without this source takes the place of one that
used it, the phone's own GPS is the source again (REQ-C-003).

*Approximate position.* While the phone's own GPS searches, the map can show about
where the phone is, from the Wi-Fi and the mobile network nearby. A service of
Google or of the maker of the phone works that out, in every variant of the app, and
may receive data for it. So it is a switch of its own, off by default, and its text
and the privacy page say this (maintainer, 2026-12-27). The phone is asked only while
all of this holds: the switch is on, *This phone's GPS* is the source, the map can be
seen, and GPS has been searching for 5 s without a first position. It is asked every
20 s. This position goes to the map and nowhere else: the indicator keeps saying
*searching*, no measurement gets it and no session track keeps it, however exact it
claims to be. After a position is lost the last one stays on the map instead, since
that is nearer to the truth. The source of Google Play services has no such switch,
because it uses the network itself.

Choosing the receiver counts at once; when only one port is found, it is taken.
*Fixed position* counts from *Use this position* on: until then the source
stays what it was, so that no measurement gets half a position.

*A receiver on the desktop and the Raspberry Pi.* A shield and a USB
receiver are the same to the app: a serial port that delivers NMEA. The app
opens only the port the user or the provisioning file has chosen, because
opening a port can disturb another device behind it, such as a node on USB.
A USB receiver is remembered by its own name, not by the order in which it
was plugged in. When it is pulled out, the GNSS indicator says so; the app
tries the port again every 5 s and goes on when the receiver is back. No
other program reads the receiver while the app runs; [document
13](13-gnss-receiver.md) holds this rule and how sentences become a
position.

*Height.* `alt` is in metres above mean sea level, whatever the source. A
phone gives the height above the ellipsoid, which the app converts; when it
cannot, it leaves the height out (document 13 §5). The height a node sends
is kept as it is.
*Realises* REQ-F-030, REQ-F-032.

#### FDS-4.2 Fix selection
A fix is *coarser* than another when its accuracy is worse by more than a
factor 3. A new fix becomes the *current fix* unless it is coarser than the
best fix received in the last freshness window; a coarser fix is taken only
when that better one has expired. So the ordinary variation from fix to fix
— 4 m, 5 m, 4 m — never holds the position back. A fix without accuracy,
such as a fixed position, cannot be compared and is never coarser. The rule applies within one
source as between sources. Of two fixes with the same time the source
priority decides: `gps`/`nmea`/`car` > `fused` > `network` > `manual`.
*Realises* REQ-F-033.

#### FDS-4.3 Freshness and geo-tagging
This function places the measurements of nodes that take the app's position;
a node that sends its own position is placed by FDS-4.6.

A measurement takes the position the surveyor had when the network
received the uplink, not the position at the moment the message reaches
the app. Between the two typically 0.5–3 s pass: the time on air, the
gateway's backhaul, the network server's wait for copies from other
gateways (ChirpStack's `deduplication_delay`), the delivery to the app
(MQTT, or the proxy of ADR-0013) and, when the phone's mobile radio was
idle, the time it needs to wake. At 100 km/h that is 14–83 m. TTN Mapper
v3 takes the position at processing time (`AppAggregate.kt` lines 327–333
in the submodule at `be325ba`), so the delay became position error.

*Times.* The **reception time** `t_r` is taken from the message: for The
Things Stack `uplink_message.received_at`, else the measurement time of
§3.2.1; for ChirpStack the reception time of §3.2.2; for the local nodes
the time they report. ChirpStack's event time is exact only when a gateway has
GPS time. Else it is the clock of the first gateway that sends one, which may
give whole seconds only, or the end of the wait for copies (`get_rx_timestamp`
in `chirpstack/src/uplink/helpers.rs` at v4.20.2); recorded messages were
0.7 s early and 0.2 s late, while `nsTime` is when the network server received
the message. The Things Stack documents
`uplink_message.received_at` as "Server time when the Network Server
received the message" and the top-level `received_at` as the Application
Server's (`api/ttn/lorawan/v3/messages.proto` lines 242–243 and 691–692,
lorawan-stack `8647e9f`). The **arrival** `t_a` is when the raw message
enters the pipeline, on the GNSS time scale (TDS-10.5). The **delivery
delay** is `d = t_a − t_r`.

*Rule.* The first matching row applies. The fixes are those of the session
track (FDS-4.5); the freshness window (default 10 s, setting 5–30 s)
counts from `t_r`. Interpolation needs fixes close together: across a
longer gap — a tunnel, lost reception — the path between them is unknown,
so the nearest fix is taken instead, under the freshness window as before.

| Case | Position | Method |
|---|---|---|
| No usable `t_r`: absent, or later than `t_a` by more than 2 s (the network's clock is ahead) | The current fix if its fix time lies within the freshness window of `t_a`, as in TTN Mapper; flagged `TIME_AT_ARRIVAL` | `ARRIVAL` |
| A fix before and a fix after `t_r`, at most 2 s apart | Linear interpolation in time between the two. The quality is the worse of both: the larger accuracy, the larger HDOP, the fewer satellites; a value that only one of them has is taken from that one. Speed, bearing and source come from the nearer fix; the fix time is `t_r` | `INTERPOLATED` |
| A fix before `t_r` within the window, none after it yet | Provisional: at once the position projected from that fix with its speed and bearing (at most 2 s ahead; without speed the fix itself). It settles when the next fix arrives or after 2 s, and then takes the interpolation row if it applies, else the nearest fix | `PROJECTED` until settled |
| Otherwise, a fix within the window of `t_r` | The nearest fix | `NEAREST` |
| No fix within the window of `t_r`, also when `t_r` lies before the session's track | None: stored as *no position* | — |

Only a settled position is stored as final, checked (FDS-10.5) and uploaded
(FDS-6.1); at a stop provisional positions settle at once with the fixes at
hand (FDS-2.1). `positionAgeMs` records the time from `t_r` to the nearest
fix used. A measurement with `d` at most the **live threshold** (default 10
s, setting 5–60 s) is *live*, otherwise *late* (FDS-8.6). The diagnostics
keep the median and 95th percentile of `d` per session; when every uplink is
late for 5 minutes while the link stays connected, a warning says that the
network server's clock may be wrong. *Realises* REQ-F-031, REQ-F-044,
REQ-F-179, REQ-F-181.

#### FDS-4.4 GNSS status
Published every second: state (`no source`, `searching`, `fix`, `stale`),
accuracy, satellites (if known), age, source. Warnings: accuracy worse than
the warning threshold (setting, default 10 m, ttnmapper.org's documented
quality guideline; uploads are withheld only above the server's 15 m,
FDS-10.5), stale > freshness window. In a session that does not use the
app's position (FDS-4.6) the status comes from the last uplink instead:
state `node` with the accuracy and the satellites the node gave, or `node:
no position` with the reason. A tap on the indicator shows all of it, with
what the state means and what helps (04 §2.4). *Realises* REQ-F-034,
REQ-F-091, REQ-F-191.

#### FDS-4.5 Session track
The fix selection (FDS-4.2) adds the current fix, at most once per second,
to the session's track: the last 10 minutes in memory for geo-tagging, the
whole session in storage, each fix with its accuracy, HDOP and satellites,
so that a point placed later is judged by the same values as a live one. The
stored track places uplinks that arrive late after a gap (ADR-0013 D6) and,
after a restart, settles the measurements left provisional. It is deleted
with its session (FDS-6.2), leaves the device only in a GeoJSON export that
includes it (§3.6, FDS-7.2) and is never uploaded. *Realises* REQ-F-182,
REQ-NF-062.

#### FDS-4.6 Position per node
Each node of a profile has one of two *position modes*, by what the node can
do:

| Mode | For | Position of its measurements |
|---|---|---|
| `APP`, *the app's position* | a node without GPS; it has to travel with the phone, or with the receiver of the desktop or the Pi | the app's own position at the reception time (FDS-4.3) |
| `NODE`, *the node's position* | a node with GPS whose messages hold its position | the position in the decoded payload (§3.2.3); the app's position is never used for it |

*Choosing the mode.* The first uplink of a node with a decoded payload that
the app reads sets its mode, in the connection test (FDS-1.4), the
onboarding (FDS-12.1) or a session: `NODE` when that payload has a latitude
and a longitude, also when they are not valid because the node has no fix
yet, else `APP`. An uplink without a decoded payload — a MAC-only uplink, or
messages the network server does not decode — decides nothing; until a mode
is set the node is treated as in mode `APP`, which is right for most mapping
nodes, and the profile says with the node "not decoded: takes this phone's
position". The profile shows the mode with every node, and the user can
change it.

A mode the app has set to `APP` changes to `NODE` with the first message
that holds a valid position: a tracker may leave the fields out until it has
its first fix. The change is announced once — "*tracker-7* sends its own
position; its points now appear there." — with *Undo*. It never changes in
the other direction by itself, since otherwise a tracker that loses its fix
would jump to the phone's place, and a mode that the user or a profile file
has set never changes by itself at all.

*Placing.* A measurement of a node in mode `NODE` takes the position of its
own message, with the method `NODE` and the source `node`. No fix is looked
up, so there is no freshness window, no interpolation and no provisional
position; the point is final when it is stored. The position counts as that
of the reception time: a node that repeats an old fix without saying so
cannot be recognised. Delivery delay, live and late (FDS-4.3), the upload
check (FDS-10.5) and the uploads work as for any other measurement.

*No position.* When the message holds no valid position the measurement is
stored without one: counted, but not drawn and not uploaded. The phone's
position does not take its place. The reason is kept:

| Reason | When | Text of the hint |
|---|---|---|
| `NOT_DECODED` | the message has no decoded payload | "Your network server does not decode the messages of *tracker-7*." |
| `NO_FIELDS` | the decoded payload has no latitude and longitude the app knows (§3.2.3) | "The app finds no position in the messages of *tracker-7*." |
| `NO_FIX` | they are there but not valid | "*tracker-7* has no GPS position yet." |

*Hints*, as banners, each at most once per node and session:

- three uplinks in a row without a position from a node in mode `NODE`: the
  text above; the first two with *What to do*, which opens step 5 of the
  help sheet (FDS-1.7);
- the announcement of a mode that changed to `NODE` (above). For a node
  whose mode `APP` the user or a profile file has set there is no hint.

*What a session needs* follows from the modes of its nodes:

| Nodes of the profile | Session |
|---|---|
| all `NODE` | does not use the app's position: no location permission, no position source, no session track (FDS-4.5). The GNSS indicator shows the nodes' state (FDS-4.4); follow mode follows the newest point (FDS-8.4) |
| at least one `APP`, or not set yet | uses the app's position as described in FDS-2 and FDS-4.1–4.5, for the nodes in mode `APP` only |

A mode changed during a session applies from the next uplink; stored
measurements keep their position. When the change makes the app's position
necessary, the location permission is asked first where the platform needs
it, and then the position source starts; when it is refused, that node's
measurements are stored without a position and the GNSS indicator says why.
When the last node that needs the app's position is gone, the position
source stops. Withdrawing the location permission stops only a session that
uses the app's position. *Realises* REQ-F-190, REQ-F-191, REQ-F-044,
REQ-NF-007.

### FDS-5 Processing pipeline

#### FDS-5.1 Stages and ordering
```mermaid
flowchart LR
    R[raw message] --> Q[bounded queue<br/>FIFO, 1000]
    Q --> A[adapter parse]
    A -->|error| E[diagnostics]
    A --> D[duplicate merge<br/>optional]
    D --> P[attach position<br/>FDS-4.3, FDS-4.6]
    P --> RU[rules: level, PB-only,<br/>gateway validation]
    RU --> T[(transaction:<br/>measurement, receptions,<br/>gateway registry, outbox)]
    T --> EV[event to shells<br/>map delta, indicators]
    T --> UP[upload worker<br/>FDS-10.2]
```
A single worker processes the queue in order. Back-pressure: when the queue
is full the oldest raw message is dropped **and counted** (never silently);
at 10 messages/s sustained the queue must not fill on any target platform
(REQ-NF-002). *Realises* REQ-F-045, REQ-NF-010.

#### FDS-5.2 Level and colour
`level = rssi + min(snr, 0)` per reception (null when `rssi` is null);
measurement `bestLevel = max(level)`; colour by the table of REQ-F-040,
black when no level is known. *Realises* REQ-F-040, REQ-F-041.

#### FDS-5.3 Gateway validation and registry
A gateway location is valid when present, not on null island
(`|lat| < 1 ∧ |lon| < 1`), `|lat| ≤ 90`, `|lon| ≤ 180`. The registry entry
(key `networkId + gatewayId`) is created or updated with EUI, description,
location (a valid location replaces an invalid or absent one; a valid location
more than 100 m from the known one is recorded as *moved*), first/last seen, count and best level.
Marker and line are produced only for valid locations. *Realises*
REQ-F-042, REQ-F-043.

#### FDS-5.4 Experiment
The session's experiment name (if set) is copied to every measurement at
storage time and is immutable afterwards. Default name
`experiment_<installation-id>`, built from the stored installation id
(§3.8); the id is never empty when the default is built, so the default is
never the bare `experiment_` (EVAL-32). *Realises* REQ-F-046.

#### FDS-5.5 Normalisation
Units and formats of REQ-F-047. Coding rate forms `CR_4_5` → `4/5`;
`4/5LI` kept as delivered. Signal strengths and transmit powers stay as the
gateway or the node's radio reports them, in dBm: nothing is added or taken
off for antennas and cables, and no screen asks for these. *Realises*
REQ-F-047, REQ-F-198.

### FDS-6 Storage and sessions

#### FDS-6.1 Persistence
Entities of §3.1 in a local database; all writes of one uplink in one
transaction (outbox pattern: the upload items are written together with the
measurement so that no stored, consented measurement can miss the queue).
A measurement whose position is still provisional (FDS-4.3) is stored at
once without outbox rows; settling writes the final position and the
outbox rows in one transaction, and at start-up provisional measurements
settle from the stored track (FDS-4.5) first. So a provisional position
is never uploaded and no consented measurement misses the queue.
Migrations are versioned and tested. *Realises* REQ-F-050, REQ-F-056,
REQ-NF-010, REQ-NF-013, REQ-F-180.

#### FDS-6.2 Sessions screen
Lists sessions newest first with start time, duration, profile name,
measurements (with/without position), receptions, and the upload state per
target (`n pending / m done / k rejected / e expired / d discarded / w
withheld`). *Kept on this phone* is shown only when nothing was queued for
any target. Actions: open detail, export, delete, delete all sessions,
select several for export or map display; for a stopped session with items
that were not delivered also *Upload again* (FDS-10.2). The confirmation of
a deletion names the number of sessions and measurements and, when there are
any, the uploads still waiting, which are lost with them. The running
session cannot be deleted; *delete all sessions* leaves it out and says so.
*Realises* REQ-F-051, REQ-F-065, REQ-F-082.

#### FDS-6.3 Retention
When the database exceeds the configured size (default 1 GB desktop/Pi, 512
MB phone) a warning appears with a shortcut to export and delete the oldest
sessions; nothing is deleted automatically. The size is checked at start-up
and once an hour while a session runs. *Realises* REQ-F-055.

#### FDS-6.4 Delete all data
In the settings, only while no session runs. After a confirmation that names
what goes — sessions, measurements, waiting uploads, profiles with their
keys, the gateway registry, logs and the tile cache — the app removes them
and returns to the onboarding. Settings return to their defaults, so the
consent is *off* again. The installation id stays (§3.8): the app says so,
since otherwise deleting the data would escape the filtering of REQ-C-012.
Values from a provisioning file apply again at the next start. *Realises*
REQ-F-051, REQ-NF-023, REQ-NF-062, REQ-C-012.

### FDS-7 Export and import

#### FDS-7.1 CSV
Streams the rows of §3.5 for the selected sessions to the destination chosen
through the platform (Android: `ACTION_CREATE_DOCUMENT` with MIME
`text/csv`, plus share sheet; desktop: save dialog; kiosk: the export folder
of the settings, else the first mounted removable volume; without either the
kiosk says that no USB stick is found). File name
`thingsmapper-<session-start-UTC>.csv` or `thingsmapper-all-<now-UTC>.csv`,
with the UTC time in the compact ISO-8601 form without colons (for example
`thingsmapper-20261220T110441Z.csv`), which every file system accepts.
Progress and cancel for large exports. *Realises* REQ-F-052, REQ-F-053.

#### FDS-7.2 GeoJSON
As FDS-7.1 with §3.6; MIME `application/geo+json`. The export offers
*Include track* (off by default), which adds each session's track
(FDS-4.5). *Realises* REQ-F-052, REQ-F-182.

#### FDS-7.3 Import (optional)
Reads a CSV produced by TTN Mapper v3 (its 41 legacy columns, header
detected) or by Things Mapper, creates a session per distinct `Session`
value flagged *imported* (never uploaded), and shows it on the map.
*Realises* REQ-F-054.

### FDS-8 Map and live view

#### FDS-8.1 Map model and layers
The map is a viewport (centre, zoom 2–19, optional rotation) over ordered
layers: base tiles → track (FDS-8.7) → reception lines → gateway markers →
measurement points → own position → attribution, so that no gateway hides a
point or the own position. Points: filled circle in the
level colour with a thin outline in the text colour; late points: dashed outline
(FDS-8.6); PB-only: ring; without position: not drawn. Lines: from measurement to each gateway with valid location, colour of
the reception's level; on the night map a blue or black one has a thin light
edge, or it would be lost. Gateway markers: a compact symbol, never a network
logo, in two looks — the gateway received the latest uplink, or only earlier
ones of the session. Gateways whose symbols would overlap at the current
zoom are spread around their common position from zoom 15, where they stay
within about 40 m of it, and only if they touch no other symbol then; otherwise
they are drawn as one symbol with a count. At the largest zoom they are always
spread. The gateway id is drawn beside the symbol from zoom 11, where it covers
no other symbol or label. Tap target
≥ 48 dp; tapping opens the gateway sheet (`SCR-12`); a tap on a group zooms
in on it. Layer toggles: measurement points, lines, track, gateways, legend,
points of earlier sessions. While the measurement points are
switched off, the map says so and offers to show them. Points of earlier
sessions are drawn below those of the running session and look different
(04 SCR-02). *Realises* REQ-F-063…067, REQ-F-168, REQ-F-169.
The map shows what this app measured and nothing from ttnmapper.org
(REQ-C-014).

#### FDS-8.2 Base maps and attribution
Presets: OpenStreetMap standard (`https://tile.openstreetmap.org/{z}/{x}/{y}.png`),
greyscale (same tiles, desaturated at render time), night (same tiles,
inverted/darkened at render time), and *custom XYZ* (URL template with
`{z}/{x}/{y}` and `{s}` subdomains, attribution text, min/max zoom, terms
acknowledged). Every tile request carries
`User-Agent: ThingsMapper/<version> (+https://github.com/pe1mew/Things-Mapper)`;
at most 2 concurrent requests per host; tiles are cached on disk (LRU,
default 200 MB phone, 1 GB desktop/Pi, TTL 7 days honouring `Cache-Control`);
the attribution of the active source is always visible. No imagery preset is
shipped. The address of the custom source is a secret (REQ-F-170), because
many providers put a key in it. An address without encryption is taken only
after a question, and each new one asks again. Entering a source also chooses
it. When its address cannot be read any more, the map shows *standard*. While the app shows its dark theme, the *standard* preset is drawn
in the night rendering; the other choices stay as they are (04 GUI-OP-12).
*Realises* REQ-F-061, REQ-F-069, REQ-NF-006, REQ-NF-031, REQ-NF-061,
REQ-C-007.

#### FDS-8.3 Coverage overlay
*Withdrawn 2026-12-22* with REQ-F-062 (ADR-0012 D5).

#### FDS-8.4 Follow mode
*Follow* keeps the current fix centred; any manual pan disables follow and
shows the re-centre control; the control re-enables it. Zoom does not
disable follow: while the map follows, buttons, wheel and two fingers zoom
around what it follows. A tap on a group of gateways (FDS-8.1) leads the map
elsewhere, so it disables follow. The own position is an arrow in the
direction of travel, or a dot while that is unknown, in a circle as wide as
the reported accuracy. An approximate position (FDS-4.1) is that circle with an edge
and nothing in it, because a dot would look exact; a map that follows zooms out until
the whole circle can be seen, and goes back to its zoom with the first exact position,
unless the user has zoomed since. That wider view is not stored. Map state persists (REQ-F-067). While no map state is
stored yet (first run), the first exact fix centres the map at zoom 16, so that
the first measurements are visible without zooming. In a session that does
not use the app's position (FDS-4.6) *Follow* follows the newest point
instead of the fix, and the map shows no own position; with several such
nodes it moves only when the newest point lies outside the visible part of
the map.

**Follow rotation** (REQ-F-200) is a setting on the phone that also holds in
the car. It is off by default: north is up. When it is on:

- While the map follows the own position, it turns so that the direction of
  travel points up.
- While the direction is unknown, or the speed is below 1 m/s, the map keeps
  the direction it has. Otherwise it would turn at random while the user
  stands still.
- A pan ends following, and the map then keeps its direction until the
  re-centre control is used.
- Symbols and the ids of the gateways stay upright. The names in the map
  tiles turn along, because they are part of the picture.
- In a session that does not use the app's position, north stays up.
- Switching the setting off puts north up at once.

*Realises* REQ-F-060, REQ-F-191, REQ-F-200.

#### FDS-8.5 Gateway sheet and list
Shows id, EUI, network, description, location source, distance and bearing
from the current fix (from the newest point in a session that does not use
the app's position, FDS-4.6), receptions in this session, best level,
first/last seen; action *show on map*. The *list* of the session's gateways
shows the same distance and bearing for each, sorted by distance, and opens
the sheet: the *Gateways* tab on the desktop, the table of the statistics on
the phone (SCR-04). *Realises* REQ-F-073.

#### FDS-8.6 Live view
The live view is kept for the RF engineer (02 §2), who relates each point
to the surroundings where the uplink was sent while still there. Each
uplink appears the moment it arrives (REQ-NF-002), at its position of
FDS-4.3: a provisional point is drawn at its projected place and moves to
its final place when it settles — within 2 s, typically by a few metres.
The newest live point carries a ring until the next point arrives; the
gateway markers show which gateways received it (FDS-8.1), and the own
position shows how far the surveyor has moved since. Late points (FDS-4.3)
have a dashed outline and never take the ring; a catch-up that delivers
many at once draws them without moving the map. Follow mode follows the
own position, not the points (exception: FDS-8.4). A point of a node that
sends its own position (FDS-4.6) is final at once. *Realises* REQ-F-180,
REQ-F-181, REQ-NF-002.

#### FDS-8.7 Track on the map
The track of the session (FDS-4.5) is a faint line below everything else on the
map. It grows with every fix, whether uplinks arrive or not, and stays until the
next session begins. Without it a road without reception looks like one that
nobody drove.

- **The whole way**, not only the parts without uplinks: with an uplink every
  30 s there is always a distance between two points, so one that is missing
  shows only later, if at all.
- **A gap** where no position was known, as in a tunnel: the line ends when no fix
  came for the freshness window (FDS-4.3) and 5 s more, and a new part begins at
  the next fix. A line across would show a way that nobody took.
- **Few corners.** A fix on a straight part moves the end of the line; the line
  passes every fix at 3 m at most, and standing still adds nothing.
- It shows **where the user has been**, not that there is no coverage: the node
  may have been off. Nothing on the map says otherwise.
- Its switch *Track* (FDS-8.1) is on by default. It hides the line only; the
  track is stored all the same, because uplinks are placed on it.
- A session in which every node sends its own position has no track
  (REQ-F-191), and so no line.

Nothing more is stored or sent for it. *Realises* REQ-F-202.

### FDS-9 Indicators and statistics

#### FDS-9.1 Live indicators
| Indicator | Value | States |
|---|---|---|
| Link | profile name, state | `off`, `connecting`, `connected`, `reconnecting (n)`, `error`; always with the profile's name (texts in 04 §2.4) |
| GNSS | accuracy m, satellites, age | `none`, `searching`, `ok`, `poor` (worse than the warning threshold, default 10 m, or a fix without accuracy, FDS-4.2), `stale`, `fixed` (fixed position, FDS-4.1); in a session that does not use the app's position (FDS-4.6): `node`, or *warning* `node: no position` |
| Last packet | age (s / min), best RSSI dBm, best SNR dB, gateway count, PB-only flag, delivery delay | `—` before first packet; *warning* when age > alert threshold; `late` with the delay when the last packet was late (FDS-4.3) |
| Session | packets (with / without position), duration, distance | |
| Upload | over all targets that are switched on: queue depth, last result | `off` (no target is on), `idle`, `sending (n)`, `retrying (n, next in s)`, `waiting for Wi-Fi (n)`, *warning* `no network (n)`, `paused`, `rejected (k)` |

Indicators update within 1 s of the underlying change. With two upload
targets the indicator shows the more serious state of the two, in the order
*rejected*, *paused*, *no network*, *waiting for Wi-Fi*, *retrying*, *sending*, *idle*;
its detail lists each target by itself, with *Retry now* and *Discard*. The
number of rejections counts from the start of the session. Withheld
measurements (FDS-10.5) do not count in the Upload indicator and never turn
it to a warning; the last-packet detail marks a withheld packet *not
uploaded* with its reason (e.g. *accuracy 23 m*). It also says where the
position came from, *this phone* or *the node*, or why there is none
(FDS-4.6). *Realises* REQ-F-070, REQ-F-083, REQ-F-089, REQ-F-181, REQ-F-190.

#### FDS-9.2 Session statistics
Computed from stored data on demand: packets, packets without position (for
nodes that send their own position with the reason, FDS-4.6), unique
gateways, distance (sum of great-circle distances between successive
geo-tagged measurements, ignoring jumps > 1 km within 1 s; the nodes that
take the app's position travel together and count as one, every node that
sends its own position counts by itself, and the session shows the largest),
best and worst level, histogram of levels in the seven legend classes (the
seventh, black: −140 dBm and below, or unknown), per-gateway table
(receptions, best level, maximum distance measurement↔gateway), uploads per
target by state (done, pending, rejected, expired, discarded, withheld by
reason), and the devices heard, each with its uplinks, *mapped* or *not
mapped* (FDS-1.7). *Realises* REQ-F-071, REQ-F-089, REQ-F-183, REQ-F-190.

#### FDS-9.3 Drive view
The indicators of FDS-9.1 in large type with the primary control; no map
interaction; automatically dark at night (FDS-12.3). *Realises* REQ-F-072, REQ-NF-030.

### FDS-10 Upload

#### FDS-10.1 Eligibility
For every measurement with a position an outbox item is created per target
when:

| Target | Conditions |
|---|---|
| ttnmapper.org | the upload consent is on, the profile's *contribute* is on (for ChirpStack this needs the network name, FDS-1.3), the measurement has a network id (§3.3), without which the server could not tell the networks apart, and the session is not *imported* |
| Custom endpoint | the endpoint is switched on — that is its consent (REQ-F-081) — the profile's *send to my server* is on, the endpoint's format can carry the measurement (FDS-10.6), and the session is not *imported* |

The item is created in state *pending* when the measurement passes the
upload check (FDS-10.5) and in state *withheld* when it fails; a withheld
item is never sent. For the custom endpoint a failing measurement is
*pending* too while the endpoint's override is on (FDS-10.5). An uplink
whose metadata names no gateway counts like any other (REQ-F-044). Switching
an upload on applies to the measurements stored after that. The switches are
looked at again right before an item is sent; one of a profile that was
deleted since then counts as switched off.

**Switching an upload off** — the consent, *contribute* or *send to my
server* of a profile, or the custom endpoint — means that nothing more is
sent by it. Every item it concerns that is not sent yet (*pending*, *retry*,
*expired* or *rejected*) becomes *discarded*; a request already under way is
completed. When there are such items the app asks first: "42 measurements
are waiting and will not be sent. Switch off?" with *Switch off* and
*Cancel*; *Cancel* leaves the upload on and changes nothing. The same holds
for *Discard* in the detail of the Upload indicator, which empties the queue
of one target and leaves it on.

**A release without the ttnmapper.org target** (REQ-C-014), after the
service has ended: the question of the onboarding, the switch in the
profiles and the target's settings are absent. At the first start after the
update, items that still wait for the target become *discarded*, and one
notice says that this version no longer uploads to ttnmapper.org, how many
measurements were still waiting, and that they stay on the device and can be
exported. Nothing else changes; the custom endpoint keeps its queue.
*Realises* REQ-F-081, REQ-F-086, REQ-F-089, REQ-C-014.

#### FDS-10.2 Queue and retry
A worker per target sends items in order (per session), at most 2 in flight,
and one at a time from the first failure until the target answers as it
should, so that an endpoint that is not there gets three requests, not more.
Each answer is classified by the success rule below. *Retry* waits with
backoff 5 s, 30 s, 2 min, 10 min, 30 min, 1 h (then hourly); after 24 h the
item is *expired* (kept, visible, manually retryable). The 24 h count only
time in which the item could have been sent: with a usable network, its
target neither paused nor held back. *Rejected* items keep the server
message and are not retried automatically. The queue survives restarts: an
item that was under way when the process ended goes back to *pending*
(FDS-2.5), so that a measurement may arrive twice but is never forgotten. A
network-available signal triggers an immediate attempt. A failure while the
device has no network counts neither against the item nor against the target.

**When the workers send.** While a session runs; after an interruption, what
that session left (FDS-2.5); and after *Upload again*. *Stop* ends it: every
item still waiting becomes *discarded* (FDS-2.1).

**Upload again.** The detail of a stopped session, and the summary after a
stop, offer *Upload again (n)* when the session has items in state
*discarded*, *expired* or *rejected* for a target that is on now, with the
consent and the profile's switch. Only when the user presses it these items
become *pending* and are sent while the app is open. Withheld items and
imported sessions are never part of it. Nothing is sent again by itself.

**Wi-Fi only.** With this setting on, uploads use only Wi-Fi or a wired
network; on any other network the workers wait as if there were none, and
the indicator says *waiting for Wi-Fi*. The kind of the network counts, not
whether the system calls it metered: a mobile Wi-Fi router (MiFi) or the
hotspot of another phone in the car is Wi-Fi. A phone that shares its own
mobile data is itself on mobile data, so its own uploads wait. Mapping
itself, the base map included, uses any network. The Raspberry Pi and the
desktop have the same setting.

**Success rule** (REQ-F-174). The first matching row applies:

| Answer | ttnmapper.org (`/android/v4`) | Custom endpoint (either format) |
|---|---|---|
| Timeout, connection error, HTTP 5xx or 429 | *retry* | *retry* |
| HTTP 3xx | *unexpected answer* | *unexpected answer* |
| HTTP 404, 405, 410 | *endpoint not found* | *endpoint not found* |
| HTTP 401, 403 | *access refused* | *access refused* |
| Other HTTP 4xx | *rejected* | *rejected* |
| HTTP 2xx with `Content-Type: text/html` | *unexpected answer* | *unexpected answer* |
| HTTP 2xx, JSON body with `success: true` | *done* | *done* |
| HTTP 2xx, JSON body with `success: false` | *rejected* (its `message`) | *rejected* (its `message`, if any) |
| HTTP 2xx, any other body (empty, other JSON, text) | *unexpected answer* | *done* |

Upload requests do not follow redirects: a redirected POST may lose its
body or carry the measurement to a host the user did not choose. The
custom endpoint is the user's own receiver or a service that takes
webhooks, so any 2xx that is not a web page counts; ttnmapper.org always
answers with its JSON (doc 09 §8), so anything else did not come from it.

**Endpoint not found or access refused.** HTTP 404, 405 and 410 say that
the endpoint does not exist (any more), not that the measurement is wrong —
the ttnmapper.org handler answers every request it receives with HTTP 200
(doc 09 §8). An *unexpected answer* says the same in another way: something
answers at the URL, but not an upload endpoint — a web server's catch-all
page, a login page or a redirect. HTTP 401 and 403 (*access refused*) say
that the endpoint does not accept the request — a wrong or expired token,
a wrong header value (TTN Mapper's webhook answers `403` to an invalid
e-mail header), or a proxy that blocks the client — and the next
measurement would get the same answer. All three send the item to *retry*
with the backoff above and count against the target, in any mix; an answer from an upload endpoint (*done* or *rejected*)
resets the count, no answer at all (below) leaves it as it is. After **three in a row** the target is *paused*:

- the worker sends no requests to it; its items keep their state and do not
  expire; new measurements are queued as usual, until the session stops
  (FDS-2.1);
- a notice says once per pause that uploads to the target are paused, and
  why, after the last answer: its endpoint was not found or does not answer
  as an upload endpoint, or it refuses access — then the notice asks to
  check the URL, the authorisation and the headers and, for the custom
  endpoint, offers *Edit endpoint*. It also says that the measurements are
  kept on the device. The Upload indicator shows `paused`, and the
  diagnostics show the status, the content type, for a redirect its target,
  the URL and the time;
- the oldest waiting item is sent as a **probe**: with the first item of a
  mapping session, and after that at most once every 24 h. A 404, 405, 410,
  401, 403 or an unexpected answer keeps the pause; a transport failure, an
  HTTP 5xx or 429 leaves it until the next probe; any other answer ends it,
  after which the queue is sent in order as usual. The user's *retry now*
  also ends the pause, and so does a change of the target's URL,
  authorisation or headers;
- the pause, its start and the count are stored with the target and survive
  restarts.

**No answer at all.** A timeout, a connection error (name not found,
connection refused, TLS failure) an HTTP 5xx or an HTTP 429 (*too many
requests*) says nothing about the measurement either. After three in a row,
while the device has a network, the worker holds back the other items of the
target and tries only the oldest one, with the backoff above; any other
answer releases the queue. After 24 h without another answer the target is
*paused* as above, so that its items do not expire one by one; the notice
then says that the service has not answered for a day. Time without a usable
network does not count. HTTP 429 is on this list because a server that asks
for fewer requests must not get the whole queue as the answer; a
`Retry-After` header is respected: until then nothing goes to that target, at
most for 24 h, so that a server cannot end the uploads for good. So a service that is switched off costs
about one small request an hour on the first day and one a day after it,
however many measurements wait.

Each target pauses on its own: a paused ttnmapper.org target does not stop
the custom endpoint, and the other way round. *Realises* REQ-F-082,
REQ-F-083, REQ-F-088, REQ-F-172, REQ-F-174, REQ-NF-007, REQ-NF-010.

#### FDS-10.3 Payload
§3.4, built from the stored measurement at send time (so that a later fix of
the payload builder can re-send). `useragent` per OP-1. *Realises* REQ-F-080,
REQ-F-084, REQ-F-087.

#### FDS-10.4 Custom endpoint
One target with one queue, whatever its payload format: the same payload to
a user-configured HTTPS URL with optional `Authorization` header (bearer
token or basic credentials from secure storage); plain HTTP only with
acknowledgement. Its items pass the same upload check as ttnmapper.org items
(FDS-10.5), unless the user has switched on *Send measurements that fail the
upload check* for this endpoint (FDS-10.5, override). It receives the
measurements of every profile whose *send to my server* is on (FDS-10.1).
Its results are shown separately (FDS-9.1, FDS-9.2); which answers count as
success is set by the success rule of FDS-10.2.

Settings of the endpoint ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md) D3):

- **Payload format:** *TTN Mapper* (`/android/v4` JSON, default) or *The
  Things Stack uplink with position* (FDS-10.6). With the second format only
  measurements of The Things Stack profiles are queued for the endpoint;
  others are not. An item is built in the format that is set when it is
  sent, so a change applies to the waiting items too; those the new format
  cannot carry are discarded after the question of FDS-10.1.
- **Headers:** any number of name/value pairs sent with every request. A
  value may contain `{experiment}`, replaced by the session's experiment
  name (empty when there is none) — the way TTN Mapper's webhook passes it.
  A header carries plain ASCII only: other characters of the name are written
  as in a URL (`%C3%A9`), and a value with one is refused in the settings. A
  name can stand there once, and the headers of the connection itself
  (`Host`, `Content-Type`, `Content-Length`, `User-Agent` and the like) cannot
  be set.
- **Secrets:** the URL (some services put a token in its path) and the
  header values are kept in secure storage and shown as secret fields
  (REQ-F-170); logs and error texts show the scheme and the host only
  (FDS-13.2).
- **No presets:** the settings offer no list of services and no default
  URL (REQ-C-013).

*Realises* REQ-F-085, REQ-F-089, REQ-F-173, REQ-NF-007.

#### FDS-10.5 Upload check
Before an item for ttnmapper.org or the custom endpoint is queued (FDS-10.1),
the values that the payload
builder (FDS-10.3) produces for the measurement are checked against the
validation rules of the ingress API at the commit pinned in doc 09 §6. The
check is skipped for a measurement with an experiment name, exactly as the
server skips it. A value that is absent or exactly `0` counts as *not set*
and passes rules 1–3, as on the server. Both targets get the same verdict:
the custom endpoint receives the same payload as ttnmapper.org (FDS-10.4),
so by default it receives exactly the measurements that ttnmapper.org would
accept.

**Override (custom endpoint only).** The setting *Send measurements that
fail the upload check* (custom endpoint, default off) is the deliberate
exception of REQ-NF-007. Switching it on shows a brief warning that must be
confirmed: *"Measurements with a poor GNSS fix or an implausible position
will be sent to your endpoint. They use battery, data and your server's
capacity, and ttnmapper.org would reject them."* While it is on, the custom
endpoint item of a failing measurement is created *pending* instead of
*withheld*; the ttnmapper.org item stays *withheld*, because the server would
reject it anyway, so ttnmapper.org has no override. Like consent, switching
it on applies to measurements stored after the change; existing withheld
items stay withheld. Switching it off needs no confirmation and also applies
to the queue: custom-endpoint items of failing measurements that were not
delivered (*pending*, *retry*, *expired*, *discarded* or *rejected*) become
*withheld*, so that *Upload again* does not send them either; an item already
in flight completes, and becomes *withheld* when that fails. Settings show the override as on with a warning icon.

On desktop and Raspberry Pi the provisioning file may set the override
(`send_failing_check`, §3.7). The owner who writes the file makes the
deliberate choice, so no dialog is shown. The setting is then read-only in
Settings, shown as on with the warning icon and the caption *Set by the
provisioning file*, and the diagnostics record once per start that the
override is active, with the warning text above.

| Doc 09 §6 rule | Withheld when | Reason code | Shown as (example) |
|---|---|---|---|
| 1 | satellites set and < 4 | `SATELLITES` | *3 satellites (fewer than 4)* |
| 2 | accuracy set and > 15 m | `ACCURACY` | *accuracy 23 m (over 15 m)* |
| 3 | HDOP set and > 5 | `HDOP` | *HDOP 6.2 (over 5)* |
| 4–11 | latitude 0 or ≥ 89 / ≤ −89; longitude 0 or ≥ 180 / ≤ −180; within 1° of null island; latitude equal to longitude; the device fallback points 24.35, 24.35 and −39.096433, −27.514306 | `POSITION` | *implausible position* |

The rules are evaluated in the server's order and the first failing rule is
recorded; thresholds and points are constants tied to the pinned commit
(doc 09 §11), not user settings. A withheld measurement:

- is stored, drawn, included in statistics and exported like any other;
- gets its outbox items — ttnmapper.org and, when enabled, the custom
  endpoint unless its override is on (above) — in state *withheld* with the
  reason code and the value (CSV
  `UploadState` `withheld:ACCURACY`, §3.5), so its upload state is visible
  per measurement and per session;
- causes no request, is not retried, cannot be retried manually (its values
  never change) and is not an error: it does not count in the Upload
  indicator (FDS-9.1); diagnostics count withheld items per reason
  (REQ-NF-050).

When the pinned server version changes, the rules here change with it
(doc 09 §9 obligation 8); TC-UP-15 proves that the device withholds exactly
the payloads the pinned server rejects. *Realises* REQ-F-089, REQ-NF-007,
REQ-NF-010.

#### FDS-10.6 Uplink-message format
For the custom endpoint with the format *The Things Stack uplink with
position* (FDS-10.4). The body is built from the stored measurement at send
time, like the `/android/v4` payload (FDS-10.3), in the structure of The
Things Stack's uplink message, so that a service which takes uplinks from
The Things Stack's webhooks can read it. Types follow The Things Stack's
JSON (64-bit integers as strings, for example `frequency`); members whose
value is unknown are omitted.

| Member | Source |
|---|---|
| `end_device_ids.device_id`, `.dev_eui`, `.application_ids.application_id` | measurement and profile |
| `received_at` | `time` of the measurement (FDS §3.2.1), RFC 3339 |
| `uplink_message.received_at` | the reception time (FDS §3.2.1), RFC 3339 |
| `uplink_message.f_port`, `.f_cnt` | measurement |
| `uplink_message.settings.frequency`, `.settings.data_rate` (`lora`: `bandwidth`, `spreading_factor`, `coding_rate`; `fsk`: `bit_rate`) | measurement |
| `uplink_message.rx_metadata[]`: `gateway_ids.gateway_id`, `gateway_ids.eui`, `time`, `timestamp`, `rssi` and `channel_rssi` (both the stored RSSI), `signal_rssi`, `snr`, `channel_index`, `location` (`latitude`, `longitude`, `altitude` in whole metres, as The Things Stack writes it, `source`) | one entry per stored reception |
| `uplink_message.network_ids` (`net_id`, `tenant_id`, `cluster_id`) | when known (FDS §3.3) |
| `uplink_message.decoded_payload`: `latitude`, `longitude`, `altitude`, `hdop`, `sats`, `accuracy` | the measurement's position, from the app or from the node (FDS-4.3, FDS-4.6), always under these names; `accuracy` is the horizontal accuracy in metres |

Nothing else is sent: no raw payload, no decoded fields of the device, no
device version or correlation ids, no installation id (REQ-NF-007). Only
measurements with a position are queued; the upload check uses the verdict
of the `/android/v4` payload of the same measurement (FDS-10.5). Whether a
service accepts these messages from Things Mapper is for the user to
establish; Things Mapper names no service (REQ-C-013). *Realises* REQ-F-173,
REQ-NF-007.

### FDS-11 Alerts and sounds
Per-packet sound (and vibration on phones) when enabled; alert conditions
*GNSS lost > 30 s* (only in a session that uses the app's position,
FDS-4.6), *link down > 30 s*, *no packet for N min* (N default 5) raise a
visual banner and, when enabled, a distinct sound; alerts clear
automatically when the condition ends. The link counts as down from the start of
the session until the first connection, and trying again does not begin the count
anew. The position counts from the last fix, the silence from the last packet or
the start of the session. A certificate that is not accepted is told at once
instead of the link that is down, and stays while the link tries again. Only a
session that runs has alerts.

*For each packet.* The sound and the vibration are two switches, both off until
the user wants them. Switching one on gives it once, so that the user knows what to listen
for. They come with the screen off and with another app in front too. Packets
less than half a second apart share one, and what is learned about a packet
later, such as its settled position, gives none. A phone on silent gives
neither; one that only vibrates gives no sound, nor does one that is in a call.
The sound takes no audio focus: music and navigation go on below it, because
a pause at every packet would be worse than no sound. A device that cannot vibrate
does not show that switch. *Realises* REQ-F-090, REQ-F-091.

### FDS-12 Settings and onboarding

#### FDS-12.1 Onboarding
```mermaid
flowchart LR
    W[1 Welcome:<br/>purpose, what is needed] --> D[2 Your data:<br/>what is kept,<br/>contribute yes or no]
    D --> C[3 Connect:<br/>choose the network]
    C --> K[Get and paste the key,<br/>or enter the server]
    K --> H[Listen:<br/>choose the nodes heard]
    C -->|profile file or QR code| P
    C -->|skip| P
    K -->|skip| P
    H -->|choose later| P
    H --> P[4 Permissions:<br/>location, notifications]
    P --> M[Map, ready to start]
```
Four steps lead from the first start to a map on which one press of *Start*
starts mapping. Onboarding runs once; what its steps ask is found again in
the settings (contribute, privacy, position source), under *Profiles*, and in
the step of the permissions, which *Start* and the banners open. There is no
button to run it again.

- **When.** At the first start, in place of the application: until it is done
  the app asks for no position and loads no map. Not on the kiosk, and not on
  an installation that has a profile already, such as one from before there
  were steps. *Delete all data* (FDS-6.4) begins it again.

- **Order.** The permissions come last, directly before the map that uses
  the location: Android advises to ask for a permission when the user starts
  what needs it, and by then the user has seen what it is for.
- **Your data.** The question *Contribute to ttnmapper.org?* is answered
  with *No* until the user changes it (REQ-F-081). It is asked only by a
  build that contains the ttnmapper.org target (upload gate, 07 §3);
  otherwise the step only says that everything is kept on the device.
- **Connect, The Things Stack.** The user picks the server and gets the
  steps in the words of the console: *API keys*, *Add API key*, *Grant
  individual rights*, only "read application traffic (uplink and downlink)",
  *Create API key*. *Open the console* opens `https://{host}/console/` in
  the browser. *Paste* reads the clipboard only when it is pressed. A key
  that passes FDS-1.2 starts the test of FDS-1.4 without a further action;
  any other answer of FDS-1.2 is shown under the field.
- **Connect, ChirpStack.** The fields of FDS-1.3 without the devices, then
  the same test. When the user has answered *Yes* to contributing, the field
  *network name* is shown here with its caption; left empty, the profile is
  saved with *contribute* off and the step says so. A proxy profile
  (FDS-1.8, phase 4) joins the choice when it is built. *Connect* signs in
  with what is entered; when that fails the reason stands on the form and
  nothing is saved.
- **Listen.** The profile is saved as soon as the key or the login is
  accepted, still incomplete (FDS-1.1), so that a key the console shows only
  once is not lost; it gets the application's name, to be changed later. The
  devices heard are offered for selection, none of them selected, each with
  *sends its own position* where that is so (FDS-4.6); the choice completes
  the profile. As long as no node is selected the step also offers *Enter
  the node id by hand* and *Choose the node later*: the nodes heard may all
  be someone else's. After *Choose the node later* the map offers *Choose
  your node*, which opens the same search from the profile (FDS-1.4).
- **Skip.** *Skip for now* in step 3 goes on to the permissions without a
  profile; the map then offers *Add a profile* (04 §10).
- **Interruption.** The step and the values entered survive a rotation, a
  change to the browser and the end of the process. Only a key that is not
  yet accepted is kept in memory alone and must be pasted again after the
  end of the process. Whoever goes back from *Listen* finds the profile that
  is saved and goes on with it: its key is not asked again, and no second
  profile comes about.

*Permissions on Android.* The step is part of the onboarding, and it opens by
itself before a *Start* that lacks something, and from *Allow location* of a
banner. The step explains both permissions before the
first system dialog, then shows the two dialogs one after the other. A
permission that is already granted is not asked. When every chosen node
sends its own position (FDS-4.6) the step asks only for the notifications;
the location is asked later, if a node that needs it is added.

| Answer | Reaction |
|---|---|
| Precise location | on to the notification dialog (API 33+), then the map |
| Approximate location only | explains that an area of about 3 km² is not enough to place a measurement; *Switch to precise* asks again |
| Location refused | explains what does not work; *Allow location* asks again |
| Location refused more than once | Android shows no dialog any more: the button reads *Open the phone's settings*; on return the app checks the permission again |
| Location switched off in the phone | asks to switch it on, with a button to that setting |
| Notifications refused | says once that the status is not visible while the screen is off; mapping starts all the same (FDS-2.1) |
| *Go on without* | the map and the sessions can be used; *Start* returns to this step and continues once it is satisfied |

*Sources.* Android developer documentation, read 2026-12-22: "Request
location permissions" and "About location permissions" (precise,
approximate, 3 km²), "Request runtime permissions" (no dialog after a second
refusal; ask in context), "Notification runtime permission" (foreground
service without the permission). Texts of the console: `lorawan-stack`
commit `8647e9f`, `pkg/webui/locales/en.json` and `config/messages.json`.

*Other platforms.* On the desktop step 4 asks for the position source
instead of the permissions, with the form and the live status of FDS-4.1,
and is left out when every chosen node sends its own position. On
desktop/kiosk with a provisioning file the steps that the file answers are
skipped. iOS (phase 4) follows the same steps with its own dialogs.

No edition has an ad-consent step (FDS-17.4). In the Free edition the
*Welcome* step also carries the start-screen notice (FDS-17.5). *Realises*
REQ-F-100, REQ-F-081, REQ-NF-023.

#### FDS-12.2 Settings catalogue
| Group | Settings |
|---|---|
| Profiles | list, add, edit, duplicate, delete, import, export, active |
| Mapping | position source (form of FDS-4.1), on a phone the approximate position while GPS searches (off), freshness window (5–30 s), live threshold (5–60 s, default 10 s), accuracy warning threshold (default 10 m), duplicate merge, experiment (flag, name; for the next session only, off again after it) |
| Map | base map preset, custom source, measurement points, lines, gateways, legend, follow rotation (phone and car; off by default, FDS-8.4), tile cache size + clear |
| Upload | consent, installation id (show, copy — no reset, §3.8), custom endpoint (enabled, URL, authorisation, payload format, headers, *send measurements that fail the upload check* — default off, brief warning when switched on, FDS-10.5), Wi-Fi only (off by default) |
| Storage | size limit for the warning (FDS-6.3), export folder (kiosk, FDS-7.1), *Delete all data* (FDS-6.4) |
| Alerts & sounds | packet sound (+ picker on Android), vibration, alert thresholds |
| Display | theme light/dark/auto, keep screen on (default on for phone and kiosk), units; on the kiosk, after release 1.1, *Dim the display at night* and *Brightness at night* (FDS-15.5) |
| Kiosk | *Sessions*, *Exit*, *Shut down* (FDS-15.1), status page (FDS-15.3); values of the provisioning file are read-only |
| Diagnostics | open diagnostics, export bug report, log level |
| About | version, edition, installation id (show, copy), copyright, no warranty and licence (GPL-3.0) with the TTN Mapper author's permission, third-party notices, privacy page, user guide, report a problem, source code |
| Edition | Free: *Get the ad-free edition with Android Auto*; Paid: *Import from Things Mapper (Free)* (FDS-17.5); both editions: *Become a sponsor* and *About sponsor banners* in About |
| Support | *Support Things Mapper* (FDS-18.5), *What Things Mapper costs* (FDS-18.2), supporter status, *Restore purchases* and *Manage subscription* (store builds), *What's new* with *Why this update* (FDS-18.3) |

**Two levels of detail** (REQ-F-197). At the top of Settings stands the
switch *Show all settings*, off by default; the provisioning file has
`show_all_settings`. It works for the whole app at once.

| Where | Always shown | Only with *Show all settings* |
|---|---|---|
| Profile editor | everything outside *More options* | *More options*: certificate authority, username, topic prefix; editing the topic |
| Mapping | position source, approximate position, experiment | freshness window, live threshold, accuracy warning threshold, duplicate merge |
| Map | base map, points, lines, gateways, legend, follow rotation, clearing the tile cache | custom source, size of the tile cache |
| Upload | consent, installation id, Wi-Fi only, custom endpoint with URL, authorisation and format | headers, *send measurements that fail the upload check* |
| Storage | export folder, *Delete all data* | size limit |
| Kiosk | *Sessions*, *Exit*, *Shut down* | status page |
| Diagnostics | open diagnostics, export bug report | log level |
| Connected node (after release 1.0) | when it sends, data rate, position in the payload, identity and keys, region | ADR, power, confirmation, link check, port, sub-band, duty cycle limit |

The groups that are not in this table have one level. The rules:

- The switch only shows and hides. It changes no value, and the app works
  the same at both levels.
- A setting that is not at its default is shown at both levels, so that
  nothing works unseen; a duty cycle limit that is off, for example. The
  same holds for values from the provisioning file.
- A group with hidden settings ends with a line that says how many there
  are, such as "4 more settings", with *Show all*, which turns the switch
  on. So nobody has to know that the switch exists.
- Warnings and confirmations are the same at both levels.
- A setting that a build cannot use is not shown: *Follow rotation* only on a
  phone, a target only when its module is there.
- A number is chosen from a few that make sense. A value of the provisioning
  file that is not among them stands with them.

*Realises* REQ-F-101, REQ-F-102, REQ-F-103, REQ-F-197, REQ-F-087, REQ-F-157,
REQ-F-158, REQ-F-163…166.

#### FDS-12.3 Day and night
The setting *Theme* is *Light*, *Dark* or *Auto*, the default. It works at
once, also during a session: the screen that is open stays open and nothing
is interrupted. The level colours are the same in both (REQ-F-040), and the
base map *Standard* follows the theme (FDS-8.2).

| Where | What *Auto* follows |
|---|---|
| Android, iOS, desktop | The light or dark setting of the system; light when the system has none |
| Android Auto | The car (FDS-14.1), whatever the setting of the app |
| Kiosk | The sun: dark from sunset to sunrise |

*The sun* is calculated on the device, without a network, from place and
time:

- The place is the current fix or the fixed position, else that of the
  newest measurement stored. A few hundred kilometres make a difference of
  minutes only, so an old place will do.
- The time is that of the latest fix, else the clock of the system. A
  Raspberry Pi without a network and without a fix may have a wrong clock
  (FDS-15.3).
- As long as place or time is missing, or the clock is not known to be
  right, the kiosk keeps the theme it showed last; the very first time that
  is the light one.

The drive view is dark between sunset and sunrise on every platform,
whatever the theme (FDS-9.3), by the same calculation. *Realises*
REQ-NF-031, REQ-F-101.

### FDS-13 Diagnostics

#### FDS-13.1 Event log and counters
Ring buffer of the last 500 events (link, GNSS source, uploads, parse
errors, queue drops) with timestamps, and the counters of REQ-NF-050:
messages, parse errors, queue depth and drops, uploads done, failed and
withheld per reason and target, reconnects, delivery delay (FDS-4.3). The
screen shows local time; the bug report and the log files use UTC; persisted
logs on desktop/Pi rotate at 10 MB × 5.

An event is a change: of the connection, the position source or an upload
target, a message that cannot be read, a drop, a mistake in the settings file, an
error that ended a session. A single uplink, upload or withheld measurement is no
event, because 500 of them would push everything else out within hours; the
counters tell them, with the reasons of what was withheld. Every event has a type,
which the screen says in the language of the user, and a detail, such as the
answer of a server, which stays as it is. The database, the log and the report
have both in English. *Realises* REQ-F-110, REQ-NF-050.

#### FDS-13.2 Bug-report bundle and redaction
A ZIP with `report.txt` (versions, platform, settings without secrets,
counters), `events.log` (redacted), optionally `messages.json` (last 20 raw
messages, redacted, only when the user ticks the option).

The settings are those that differ from their default. The report says of the
fixed position, the last view of the map, the own map and the name of an
experiment only that they are set, of a profile everything but its name, and of
the position its quality but not the place. The messages do tell where the user
was: therefore the option is off each time, and says so. All times are in UTC. The
file is `thingsmapper-report-<time>.zip`, with the time as `20261220T110441Z`,
and only its owner can read it, where the file system knows such rights. The app
sends it to nobody; on a phone the user can share it (FDS-1.5).

*Redaction* masks, always the whole value:

- values of members and headers whose names match
  `key|password|token|secret|authorization|stream[_-]?code|things-mapper-stream`;
- every string that starts like an API key of The Things Stack: `NNSXS.`
  with all that follows up to a space, a quote or the end, so that both
  parts go, and also a key that is cut off or mistyped;
- for the custom endpoint every header value, whatever the header's name,
  and everything that follows the host in the URL.

It applies before anything is stored: to log lines, to the error texts kept
with an upload item and to the samples of FDS-3.4. Profiles appear with host
and ids only. *Realises* REQ-F-111, REQ-F-112, REQ-NF-021.

### FDS-14 Car mode (Android Auto)

Available in the **Paid edition only** (REQ-F-160, FDS-17.1). The Free
edition contains no car service and never appears on a car screen, so no
advertisement can reach the car.

#### FDS-14.1 Templates
Main screen: `MapWithContentTemplate` — the app draws the map (points,
lines, gateway markers, own position, follow mode always on, night colours
from the host) on the provided surface, the content pane lists the
indicators of FDS-9.1 as rows (link, GNSS, last packet, session, upload) and
the action strip offers *Start*/*Stop* and *Profiles* (list of saved
profiles, selection only). Fallback (IoT category): `GridTemplate` with six
tiles — best RSSI, best SNR, gateways, age of the last packet, GNSS and
link, so that a lost position or link is seen while driving — and the same
two actions; a `ListTemplate` with the last 10 packets. *Realises*
REQ-F-120, REQ-F-121, REQ-F-122.

#### FDS-14.2 Behaviour
The car session is the phone session: starting from the car starts the
foreground service on the phone; stopping in either place stops both. No
text entry, no settings other than profile choice and sound on/off, both in
the list *Profiles*. Position from the car host is used when granted and
more accurate than the phone's (REQ-F-123). The car can start a session
while the phone is locked (maintainer, 2026-12-22); WP-3.3 proves it first,
on Android 14, 15 and 16 (TC-CA-07). When a start is refused all the same,
for example because the location permission is missing, the car screen says
"Start on the phone". *Realises* REQ-F-120, REQ-NF-032.

### FDS-15 Kiosk mode (Raspberry Pi and desktop)

#### FDS-15.1 Shell
Full-screen window without decorations, layout `SCR-30`. The gear
opens the settings as a full-screen sheet; besides the groups of FDS-12.2 it
holds *Sessions* (list, detail and export of FDS-6.2 and FDS-7), *Exit*
(closes the app and leaves the desktop) and *Shut down* (switches the
Raspberry Pi off, so that the power can be cut without harm to the SD card).
*Exit* and *Shut down* ask for a confirmation; both stop a running session
first (FDS-2.1), and the confirmation then says so.

*Keyboard.* Wherever something has to be entered the kiosk shows its own
touch keyboard, part of the app: letters, digits and symbols, and a layout
with digits only for numbers. It is used always, also when the system has an
on-screen keyboard, so that no setup is needed; a connected keyboard works
too. *Links.* The kiosk opens no browser: every link is shown as a QR code
to be read with a phone. *Realises* REQ-F-130, REQ-F-134.

#### FDS-15.2 Configuration file
The provisioning file of §3.7 is read at start (one file, chosen by the
precedence in §3.7); the UI shows file-provided values as read-only with
the file path, and diagnostics lists the candidate paths and which one was
used; secrets from `*_file`/`*_env` with the ownership and mode check of
§3.7. Errors in the file — including a refused secret file — are shown on a
start screen with the line number; the app still starts without the faulty
profile. *Realises* REQ-F-131.

#### FDS-15.3 Supervision and resilience
Packaged with a systemd user unit (`Restart=on-failure`, `RestartSec=5`)
that is started by the kiosk user's graphical session after autologin — not
at login of the user manager — because the application needs that session's
display; it stops with the session. The app writes a heartbeat; session
resume per FDS-2.4; connectivity loss is handled by FDS-3.1 and FDS-10.2;
tiles come from the cache. Optional status page
(`http://localhost:8787/status`, read-only JSON and HTML) when enabled.
*Clock.* A Raspberry Pi has no battery-backed clock. When the system time
differs from the GNSS time by more than 5 s, measurements get the flag
`TIME_UNSYNCED`, and the diagnostics say so; positions do not depend on it
(FDS-4.3). *Realises* REQ-F-132, REQ-F-133, REQ-F-135, REQ-NF-012.

#### FDS-15.4 Power supply
With a UPS whose power service writes the status file ([document
12](12-power-status.md)), the kiosk shows where the power comes from.
Running on the supply it shows nothing. On battery the status strip shows a
battery symbol with the time on battery, and the charge when the UPS
measures it. When the power service shuts the computer down, a banner over
the whole width says so with the reason from the file: "The UPS is shutting
this Raspberry Pi down: battery low (3390 mV). Mapping goes on after the
next start." (The second sentence only with `auto_start_mapping`.)

The UPS switches the Raspberry Pi off by the normal way of the system, which
ends the app in order (FDS-2.5). That is no *Stop*, which would discard what
waits for upload: it is sent, and mapping goes on, after the next start
(FDS-2.4). The user switches the Raspberry Pi off with *Shut down*
(FDS-15.1), with or without a UPS; the kiosk offers no other way. A status
that is *unknown*, for example without contact with the UPS, is shown in
Diagnostics only. Nothing of the status is stored with the measurements or
sent. *After release 1.1.* *Realises* REQ-F-192.

#### FDS-15.5 Dimming at night
The dark theme changes the colours only; the light behind the display stays
as strong as by day. The setting *Dim the display at night*, off by default,
lowers it from sunset to sunrise, by the calculation of FDS-12.3 and
whatever the theme.

- *Brightness at night* is set from 10 to 100 %, 30 % at first. While the
  user moves it, the display shows the result, also by day.
- As long as place or time is missing, or the clock is not known to be
  right, the display is at full brightness. The theme keeps its last state
  in that case, but a dimmed display in daylight could not be read.
- The setting is shown only when the system has a display that can be
  dimmed; a monitor on HDMI, for example, has its own controls.
- When it is off, the app never touches the brightness. Switching it off,
  *Exit* and *Shut down* bring back full brightness. When the brightness
  cannot be set, Diagnostics says why, and mapping goes on.

*After release 1.1.* *Realises* REQ-F-199.

### FDS-16 Replay tool
Command-line tool `thingsmapper-replay` with four modes:

- *record* subscribes to the given topics of a network server and writes each
  message with its time of arrival to a JSON-lines file. It hides nothing —
  recordings are the user's own data — but warns that they contain the ids and
  positions of nodes and gateways, and never overwrites a file.
- *publish* sends a recording to a broker with its original timing. The start
  of the topics can be replaced, for another application.
- *track* writes a GPX or NMEA track as NMEA sentences, for a port that the app
  reads like a receiver.
- *local* does both in step, from a broker of its own that only this computer
  can reach, and starts when the app listens to the topics.

All three that replay have a speed factor and can go on in a loop. The messages
stay as they were recorded, unless the user asks for times as if it happens now;
*local* always does that, because the app refuses positions from before the day
it was built (document 13 §4).

The tool is for developers: it is built and distributed apart from the app, and
no app package contains it or recorded data. The app has no demo mode and no
source that replays a recording (REQ-C-015); it sees a replay as an ordinary
broker and an ordinary receiver. Because it cannot tell the difference,
tests with replayed data run without upload consent or against a stub server
(doc 09 §9 obligation 7); the tool says so each time. *Realises* REQ-F-140,
REQ-C-015.

### FDS-17 Editions and advertising

Decision record: [ADR-0007](adr/ADR-0007-editions-and-monetisation.md).
*Timing* ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md)): from release 1.2. Release 1.0 is the Free
build without advertising code — the reserved slots stay empty — and
without the upgrade entry.

#### FDS-17.1 Editions
The edition is a build-time constant; there is no runtime unlock.

| Aspect | Free | Paid | Desktop / kiosk |
|---|---|---|---|
| Functions FDS-1…13, 15, 16 | all | all | all of the platform |
| FDS-14 Car mode (Android Auto) | — (no car service) | ✔ | — |
| Advertisements (FDS-17.2–17.4) | ✔ | — | — |
| Start screen (FDS-17.5) | ✔ | — | — |
| Upgrade entry (FDS-17.5) | ✔ | — | — |
| Import from Free (FDS-17.5) | — | ✔ | — |
| Android application id | `nl.pe1mew.thingsmapper` | `nl.pe1mew.thingsmapper.paid` | — |

*Realises* REQ-F-150…152, REQ-F-160, REQ-F-161.

#### FDS-17.2 Ad slots and visibility
An ad slot is a reserved banner area on a screen. A slot is **visible** only
when all of the following hold:

1. the edition is Free;
2. the screen has a slot (table below);
3. on the map screen: the session state is *Idle* or *Error* (not
   *Starting*, *Running* or *Stopping*);
4. no dialog, bottom sheet or onboarding step is shown;
5. the sponsor catalogue has a valid banner for the slot (FDS-17.3);
6. the device is online.

An invisible slot takes no space (it collapses); it never shows a
placeholder, error text or progress indicator.

| Screen | Slot | Visible while a session runs |
|---|---|---|
| SCR-02 Map (phone) | banner directly below the indicator bar, full width | **no** — collapses on *Start* |
| SCR-03 Drive view | none | — |
| SCR-04 Statistics, SCR-05 Sessions, SCR-06 Session detail, SCR-07 Profiles, SCR-09 Settings, SCR-10 Diagnostics, SCR-11 About | banner at the bottom of the content, above the bottom navigation | yes |
| SCR-20 expanded layout (Android tablets) | banner at the top of the side panel on the *Statistics* and *Gateways* tabs; on the *Live* tab only while no session runs | as left |
| SCR-01 Onboarding, SCR-08 Profile editor, SCR-12 Gateway sheet, SCR-13 Alerts & dialogs, SCR-14 Free start screen, SCR-15 Cost page, SCR-16 Thank-you card, SCR-17 Support | none | — |
| Notifications, lock screen, widgets | none | — |
| Car screens SCR-40/41 | not present in the Free edition | — |

Spacing: a slot keeps ≥ 48 dp from the Start/Stop control and from the map
controls and never covers the map attribution. Formats: banners only
(320×50 dp phone, 728×90 dp tablet); no interstitial, full-screen, rewarded,
video or audio ads. *Realises* REQ-F-153, REQ-F-156.

#### FDS-17.3 Ad sources
**Sponsor catalogue — the only ad source (OP-7).** A JSON catalogue and a
detached signature are published on the project's static site:

```
https://pe1mew.github.io/Things-Mapper/ads/v1/catalogue.json
https://pe1mew.github.io/Things-Mapper/ads/v1/catalogue.json.sig   (Ed25519, public key built into the app)
```

```json
{
  "thingsmapper_ads": 1,
  "generated": "2026-11-01T00:00:00Z",
  "expires": "2026-12-31T23:59:59Z",
  "banners": [
    {
      "id": "vendor-x-2026q4",
      "sponsor": "Vendor X",
      "image_320x50": "https://pe1mew.github.io/Things-Mapper/ads/v1/img/vendor-x-320x50.webp",
      "image_728x90": "https://pe1mew.github.io/Things-Mapper/ads/v1/img/vendor-x-728x90.webp",
      "alt": { "en": "Vendor X LoRaWAN gateways", "nl": "Vendor X LoRaWAN-gateways" },
      "target": "https://vendor-x.example/lorawan",
      "languages": ["en", "nl"],
      "valid_from": "2026-11-01", "valid_to": "2026-12-31",
      "weight": 2
    }
  ]
}
```

Rules: the catalogue is fetched at most once per 24 h and only when a slot
becomes visible; a catalogue with an invalid signature or past `expires` is
discarded (no ads); images are static PNG/WebP ≤ 100 kB, fetched once and
cached; banners are chosen locally by language, validity and weight and
rotate every 60 s while a slot is visible; a tap opens `target` (https only)
in the external browser with `utm_source=thingsmapper&utm_medium=app`
appended. Requests carry no identifier (plain GET with the standard
User-Agent); impressions and clicks are not reported.

Sponsor content rules (published on the *Become a sponsor* page and checked
by the maintainer before a banner enters the catalogue): relevant to
LoRaWAN, IoT, radio, mapping or the open-source community; static image, no
animation, no tracking pixels or redirect chains; no political, gambling or
adult content; the target page is reachable over https. *About* links to
the *Become a sponsor* page.

*Realises* REQ-F-154, REQ-F-159.

#### FDS-17.4 Ad consent
No ad consent is needed and none is asked: the sponsor catalogue reads
and stores nothing on the device for advertising (the cached catalogue and
images are a functional cache without identifiers) and no request carries an
identifier. *About → About sponsor banners* explains this in two sentences.
REQ-F-155 is withdrawn (OP-7).

#### FDS-17.5 Start screen, upgrade entry and import
*Free — start screen (SCR-14):* shown when the app UI is started from the
launcher (cold start of the task). Not shown when the app returns from the
background, when it is opened from the mapping notification, after a
configuration change or process restore, or while a session runs. On the
very first start the onboarding's *Welcome* step (FDS-12.1) carries the same
notice instead. Content: *Things Mapper — Free*; what the Paid edition adds
(no sponsor banners, no start screen, Android Auto) and its price (€6 once,
from the funding data's `paid_price` in the user's currency, otherwise "a
one-time purchase"); the buttons *Buy the Paid edition* (opens the Paid
listing) and *Continue with Free*, both active immediately; a link to the
cost page (FDS-18.2). No sponsor or third-party content.

*Free — upgrade entry:* *Settings* and *About* contain *Get the ad-free
edition with Android Auto*, which opens the Paid edition's store listing.
Besides the start screen the Paid edition is promoted nowhere else — not on
the map, drive view, notifications or in other pop-ups.

*Paid:* at first start, if the Free edition is installed on the device, a
dialog offers *Import from Things Mapper (Free)*; the same action is in
*Settings*. The import copies, through a provider that only apps signed with
the same key can use:

| Data | Rule |
|---|---|
| Profiles | without secrets; the profile list marks profiles that need their API key or password re-entered |
| Sessions, measurements, receptions, gateways | complete; sessions keep their ids, so a repeated import skips what exists |
| Pending uploads | moved: the Paid edition re-creates them in its outbox, then tells the Free edition to mark them *transferred* so they are not sent twice |
| Settings, map state | copied |
| Installation id | **not** copied: the Paid edition creates its own at its first start, before the import (§3.8). Imported sessions keep the Free edition's id, so their measurements — including the pending uploads moved over — are still sent with the `userid` of the installation that recorded them; sessions recorded by the Paid edition use the Paid id |

A summary is shown at the end; the user is advised to uninstall the Free
edition. On iOS (phase 4) the same import uses a shared App Group
container. *Realises* REQ-F-157, REQ-F-158, REQ-F-162.

#### FDS-17.6 Parity guarantee
Every function of this document except FDS-14 and FDS-17 behaves
identically in both editions, including data formats, uploads, exports and
diagnostics. The system test suite runs against both editions (TC-ED-01).
*Realises* REQ-F-151.

### FDS-18 Cost awareness and support

Decision record: [ADR-0008](adr/ADR-0008-cost-awareness-and-support.md);
figures: [08 Costs and funding](08-costs-and-funding.md). *Timing*
([ADR-0012](adr/ADR-0012-standalone-survey-tool.md)): from release 1.2, like FDS-17.

#### FDS-18.1 Funding data
The signed funding file of doc 08 §6 is used by every build (Free, Paid,
desktop, kiosk). It is fetched at most once per 24 h and only when the cost
page, the start-screen price line or the thank-you card needs it; the
signature is verified with the built-in key (the same as for the sponsor
catalogue); the file is cached with its `updated` date; the request carries
no identifier. Figures older than 120 days are shown with the note
*figures may be outdated*. *Realises* REQ-F-167.

#### FDS-18.2 Cost page (SCR-15)
*What Things Mapper costs* shows: this year's costs as a total with the
recurring items and the year's share of investments; income so far by
source (Paid sales, supporters, sponsors) as one bar with the covered
percentage; investments still to recover; the note that development time is
volunteered; the date of the figures; the buttons *Support Things Mapper*
(FDS-18.5) and *Become a sponsor*; a link to doc 08. Offline without a
cached file it shows a static explanation of the cost items without
amounts. Reachable from *About*, the *Support* settings group, the Free start
screen and the thank-you card. *Realises* REQ-F-163.

#### FDS-18.3 Why this update
Every release note has a mandatory *Why this update* line naming the
mandatory platform work in the release, or "feature release" when there is
none (template in the release process; CI refuses a release whose store
changelog lacks it). *About → What's new in <version>* shows the notes of
the installed version including that line. There is no dialog after an
update. *Realises* REQ-F-164.

#### FDS-18.4 Yearly thank-you card (SCR-16)
Trigger: the user stops a session (FDS-2.1) while the app is in the
foreground. The card is shown when all of the following hold:

1. at least 30 days since installation and at least 3 sessions;
2. at least 12 months since the card was last shown (or since installation);
3. the user is not a supporter (FDS-18.5);
4. the speed of the last fix is below 5 km/h, or unknown;
5. it is not the car screen and no other dialog is open.

Content: *Thank you for mapping!*, the user's figures of the last 12 months
from the local database (sessions, distance, packets, unique gateways), one
line from the funding data (*Keeping Things Mapper in the stores costs about
€X this year; Y % is covered so far*; without numbers when no funding data is
available), and the buttons *Support* (opens SCR-17) and *Not now*. Either
button closes the card and restarts the 12-month timer. The card is never
shown while a session runs and never at app start. *Realises* REQ-F-165.

#### FDS-18.5 Voluntary support (SCR-17)
**Store builds** offer these products through the store's billing:

| Product id | Type | Price (decided 2026-10-24) |
|---|---|---|
| `support_yearly` | auto-renewing subscription, one year | €5 |
| `tip_small`, `tip_medium`, `tip_large` | consumable | €2, €5, €10 |

SCR-17 lists them with the store's localised prices; a purchase opens the
store's purchase sheet; on success the purchase is acknowledged (tips are
consumed), a thank-you message appears and the user becomes a supporter.
Supporter = an active subscription, or a tip within the last 12 months.
Effects: the badge *Supporter — thank you* in *About* and no thank-you card;
**nothing else changes** — no function is unlocked, and the Free edition
keeps its banners and start screen (the Paid edition removes those).
*Restore purchases* is in settings; *Manage subscription* opens the store's
subscription page. Purchases are verified locally through the store
library; there is no Things Mapper server.

**Other builds** (`foss` variants, desktop, kiosk): SCR-17 shows the same
explanation and one button that opens the maintainer's GitHub Sponsors page
in the browser; tapping it records a local date that keeps the thank-you
card away for 12 months.

Store builds never show a link to outside payment. *Realises* REQ-F-166,
REQ-C-011.

## 5. State machines

### 5.1 Session

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> Starting : start (preconditions ok)
    Starting --> Running : link connected or position available
    Starting --> Stopping : stop
    Starting --> Error : terminal error
    Running --> Running : messages, fixes, reconnects
    Running --> Stopping : stop
    Running --> Error : terminal error
    Error --> Idle : Close, or Edit profile
    Error --> Starting : kiosk, every 10 minutes
    Stopping --> Idle : settled, queue cleared, session closed
    state Running {
        [*] --> LinkConnecting
        LinkConnecting --> LinkUp : subscribed
        LinkUp --> LinkReconnecting : connection lost
        LinkReconnecting --> LinkUp : subscribed
        --
        [*] --> NoFix
        NoFix --> Fix : fix within window
        Fix --> Stale : window exceeded
        Stale --> Fix : new fix
    }
```

*Running* is entered as soon as the session can do something useful;
measurements without position are still stored while `NoFix`/`Stale`.

*Terminal errors* are: the network server refuses the credentials or the
subscription (FDS-3.1), a proxy that has never answered in the session
(FDS-3.6), a location permission withdrawn in a session that uses the app's
position (FDS-4.6), and a database that cannot be written (FDS-6.1). An
error closes the session: the link is disconnected, provisional positions
settle and the end time is stored. What waits for upload stays waiting,
since an error is not a stop, and goes on as after an interruption
(FDS-2.5). The screen shows the reason with *Edit profile* (where that
helps) and *Close*. A process that ends in any state leaves an interrupted
session, which the next start closes (FDS-2.5).

### 5.2 Link

```mermaid
stateDiagram-v2
    [*] --> Disconnected
    Disconnected --> Connecting : start
    Connecting --> Subscribing : CONNACK ok
    Connecting --> Backoff : transport or TLS failure (certificate shown)
    Connecting --> Failed : not authorised / bad credentials
    Subscribing --> Connected : SUBACK ok
    Subscribing --> Failed : subscribe refused
    Connected --> Backoff : connection lost
    Backoff --> Connecting : timer (1,2,4…60 s ± 20 %)
    Connected --> Disconnected : stop
    Backoff --> Disconnected : stop
    Failed --> [*]
```

A proxy link (FDS-3.6) uses the same states without a subscription: the
first answer leads from *Connecting* to *Connected*; a transport failure, a
timeout or a connection closed without an answer leads to *Backoff*; three
closed connections in a row lead to *Failed* only while the proxy has not
answered in this session.

### 5.3 Outbox item

```mermaid
stateDiagram-v2
    [*] --> Pending : passes the upload check, or fails it while the custom endpoint override is on (FDS-10.5)
    [*] --> Withheld : fails the upload check (FDS-10.5)
    Withheld --> [*] : never sent
    Pending --> Withheld : override switched off (custom endpoint, failing measurement)
    Retry --> Withheld : override switched off (custom endpoint, failing measurement)
    Expired --> Withheld : override switched off (custom endpoint, failing measurement)
    Discarded --> Withheld : override switched off (custom endpoint, failing measurement)
    Rejected --> Withheld : override switched off (custom endpoint, failing measurement)
    InFlight --> Withheld : not delivered, and the override was switched off meanwhile
    Pending --> InFlight : worker picks (≤ 2)
    InFlight --> Done : success rule (FDS-10.2) says done
    InFlight --> Retry : transport error, 5xx, 429, 404/405/410 (endpoint not found), 401/403 (access refused), unexpected answer
    InFlight --> Rejected : other 4xx (not 401/403), or success false
    InFlight --> Pending : at start-up, the process ended while sending
    InFlight --> Discarded : stop, no answer within 10 s
    Retry --> Pending : backoff elapsed
    Retry --> Expired : 24 h in which sending was possible
    Expired --> Pending : Retry now / Upload again
    Rejected --> Pending : Retry now / Upload again
    Discarded --> Pending : Upload again (stopped session)
    Pending --> Discarded : stop / switched off / Discard / release without the target
    Retry --> Discarded : stop / switched off / Discard / release without the target
    Expired --> Discarded : switched off / Discard / release without the target
    Rejected --> Discarded : switched off / Discard
```

*Switched off* stands for the four switches of FDS-10.1: the consent, a
profile's *contribute* or *send to my server*, and the custom endpoint. A
target paused because its endpoint was not found, answered unexpectedly,
refused access or did not answer for 24 h (FDS-10.2) holds each of its items
in *Pending* or *Retry*, except the probe, and stops their 24 h expiry.

## 6. Error handling

| Situation | Detection | User-facing behaviour | Recovery |
|---|---|---|---|
| Wrong credentials | CONNACK not authorised | Session → Error: "The network server refused the credentials of profile *X*." Button: edit profile | User edits, restarts |
| Secret cannot be read | secure storage has no readable value, for example after a restore on another phone (FDS-1.1) | The profile shows the key as *not set*; Start opens the field | User enters it again |
| TLS certificate not accepted | handshake failure | Link `reconnecting (n)`, warning with the certificate's subject and issuer and *Edit profile*, where a certificate authority can be added; the session continues | Automatic, for example once the clock of a Raspberry Pi is set; else profile edit |
| Proxy gives no answer, none yet in this session | three connections in a row closed without an answer (FDS-3.6) | Session → Error: "The proxy does not answer for this stream code". Button: edit profile | User checks the code with the proxy's operator, restarts |
| Proxy no longer answers | as above, after an earlier answer in this session | Link `reconnecting (n)`, warning "The proxy no longer answers — still trying", session continues | Automatic backoff; catch-up from the last cursor |
| Broker or proxy unreachable | DNS/TCP/timeout | Link `reconnecting (n)`, session continues | Automatic backoff |
| Messages not parseable | 10 consecutive parse errors | Warning banner "Messages arrive that the app cannot read", diagnostics show sample | User checks profile type |
| No fix | no position within 60 s of start, in a session that uses the app's position | GNSS indicator `searching`, banner after 60 s, with *Position source* on desktop and Pi | Automatic |
| A node with GPS sends no valid position | three uplinks in a row of a node in mode `NODE` (FDS-4.6) | Measurements stored without position; banner with the reason: not decoded, no known fields, or no fix yet | Payload formatter or codec on the network server; automatic once the node has a fix |
| Fix too old / inaccurate | FDS-4.3 / 4.4 | Measurement stored without position; indicator `stale`/`poor` | Automatic |
| Queue overflow | FDS-5.1 | Counter + warning "n messages dropped" | Reduce uplink rate; report |
| Upload withheld | FDS-10.5 upload check | Not an error: upload state *withheld* with reason in statistics, last-packet detail and exports; the GNSS indicator already shows poor accuracy | None needed; better GNSS reception for the next measurements |
| Upload rejected | `success:false` | Indicator `rejected (k)`; diagnostics show server message. Not expected in normal use because of FDS-10.5: it signals that the server's rules differ from the pinned contract | Check doc 09 against the current server (§9 obligation 8); *Retry now*, or *Upload again* after the session, once fixed |
| Upload endpoint not found | three consecutive HTTP 404/405/410 or unexpected answers (a web page, another body from ttnmapper.org, a redirect) from one target (FDS-10.2) | Upload indicator `paused`; one notice per pause; diagnostics show the status, the content type, a redirect's target, the URL and the time | Probe at session start and at most once every 24 h; *retry now*; check the endpoint (OP-1) or the custom endpoint's URL |
| Upload access refused | three consecutive answers of FDS-10.2 that pause a target, the last one HTTP 401 or 403 | Upload indicator `paused`; one notice per pause asking to check the URL, the authorisation and the headers, with *Edit endpoint* for the custom endpoint; diagnostics as above | Correct the target's settings (ends the pause); probe at session start and at most once every 24 h; *retry now* |
| Upload target does not answer | timeout, connection error, HTTP 5xx or 429 three times in a row while the device has a network (FDS-10.2) | Indicator `retrying`; after 24 h `paused`, with one notice that the service has not answered for a day and that the measurements are kept | Only the oldest item is tried until the pause, then the probe at session start and at most once every 24 h; *retry now* |
| Upload expired | 24 h in which sending was possible, while the target answers other items | Indicator; sessions screen shows count | *Retry now*, or *Upload again* after the session |
| Uploads waiting at a stop | FDS-2.1 | Summary after the stop: "What was not sent is kept on this phone." with *Upload again (42)* | *Upload again* in the summary or in the session's detail |
| Process ended during a session | session without an end time at start-up (FDS-2.5) | Notice with the time of the interruption and the number of points still being sent | Automatic; the kiosk starts a new session |
| Storage full / DB error | write failure | Session → Error with reason; export offered; the kiosk tries again every 10 minutes | Free space |
| Location permission revoked (Android) | callback | In a session that uses the app's position: Session → Error with the reason and *Allow location*; a session with GPS nodes only goes on (FDS-4.6) | Re-grant |
| Provisioning file error | parse at start | Start screen with line number | Fix file |
| Ad cannot be loaded (Free) | catalogue unavailable, expired or signature invalid; offline | slot collapses; nothing is shown | automatic at the next visible period |
| Import from Free fails (Paid) | provider unavailable or data error | dialog with reason; nothing partially imported for a session | retry from settings; fallback export/import files |
| Purchase cancelled or failed | store billing result | store's own message; nothing changes in the app | user retries |
| Funding data unavailable or invalid | fetch/signature failure | cost page shows cached figures with their date, or the explanation without amounts; card without numbers | automatic at the next fetch |

## 7. Traceability (function → requirements)

| Function | Requirements |
|---|---|
| FDS-1.1–1.8 | REQ-F-001…008, REQ-F-024, REQ-F-027, REQ-F-086, REQ-F-170, 171, 175, 176, 183, 184, 190, REQ-NF-021 |
| FDS-2.1–2.5 | REQ-F-010…015, REQ-F-082, REQ-F-092, REQ-F-191, REQ-NF-010, REQ-NF-012, REQ-NF-060 |
| FDS-3.1–3.6 | REQ-F-020…027, REQ-F-112, 184, 185, REQ-NF-011, REQ-NF-020 |
| FDS-4.1–4.6 | REQ-F-030…034, REQ-F-044, REQ-F-091, REQ-F-179, REQ-F-181, REQ-F-182, REQ-F-190, REQ-F-191, REQ-NF-007, REQ-NF-062 |
| FDS-5.1–5.5 | REQ-F-040…047, REQ-F-198, REQ-NF-002, REQ-NF-010 |
| FDS-6.1–6.4 | REQ-F-050, 051, 055, 056, 065, 082, 180, REQ-NF-010, REQ-NF-013, REQ-NF-023, REQ-NF-062, REQ-C-012 |
| FDS-7.1–7.3 | REQ-F-052…054, REQ-F-182 |
| FDS-8.1–8.6 | REQ-F-060…069, 073, 168, 169, 180, 181, 191, 200, REQ-NF-002, REQ-NF-006, REQ-NF-031, REQ-NF-061, REQ-C-007 |
| FDS-9.1–9.3 | REQ-F-070…072, 083, 181, 183, 190, REQ-NF-030 |
| FDS-10.1–10.6 | REQ-F-080…089, REQ-F-172, REQ-F-173, REQ-F-174, REQ-C-013, REQ-C-014, REQ-NF-007, REQ-NF-010 |
| FDS-11 | REQ-F-090, 091 |
| FDS-12.1–12.3 | REQ-F-087, 100…103, 197, REQ-NF-023, REQ-NF-031 |
| §3.8 Installation id | REQ-C-012, REQ-F-087, REQ-F-046, REQ-F-158 |
| FDS-13.1–13.2 | REQ-F-110…112, REQ-NF-021, REQ-NF-050 |
| FDS-14.1–14.2 | REQ-F-120…123, REQ-F-160, REQ-NF-032 |
| FDS-15.1–15.5 | REQ-F-130…135, REQ-F-192, REQ-F-199, REQ-NF-012 |
| FDS-16 | REQ-F-140, REQ-C-015 |
| FDS-17.1–17.6 | REQ-F-150…162, REQ-NF-022, REQ-NF-060, REQ-NF-063, REQ-NF-064 |
| FDS-18.1–18.5 | REQ-F-163…167, REQ-C-011, REQ-NF-060 |

Requirements not realised by a function: REQ-P-* (platforms — GUI design and
TDS), REQ-NF-001/003/004/005 (performance — TDS and test plan), REQ-NF-024,
REQ-NF-040…048 (engineering — TDS and implementation plan), REQ-C-* (except
REQ-C-012, realised by §3.8, REQ-C-007, REQ-C-013, REQ-C-014 and REQ-C-015,
realised above). Not built in the releases planned so far, or without a
function yet: REQ-F-028 (*Could*, WP-4.2), REQ-F-036 and REQ-F-068 (*Could*,
no work package), REQ-F-124 (*Could*), REQ-F-177 and REQ-F-178 (OP-16,
WP-4.3 and WP-4.5), REQ-F-186…189,
REQ-F-193…196 and REQ-F-201 (OP-17, WP-4.7).
