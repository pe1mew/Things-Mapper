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
| Position source | Delivers fixes: platform GNSS, gpsd, serial NMEA, car, manual, replay |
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
    CM --> F16[FDS-16 Replay tool]
    CM --> F17[FDS-17 Editions and advertising]
    CM --> F18[FDS-18 Cost awareness and support]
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
    S->>P: stop source
    S->>DB: close session
```

## 3. Data contracts

### 3.1 Domain model

```mermaid
classDiagram
    class Profile {
      id, name, type: TTS_V3, CHIRPSTACK_V4, TTS_V3_PROXY or CHIRPSTACK_V4_PROXY
      host, port, tls, insecureAcknowledged
      applicationId, tenantId, deviceIds[]
      positionMode per device: APP, NODE or not set
      topicOverride?, contribute: Boolean
      secretRef (never the secret itself)
    }
    class Session {
      id, profileId, platform, appVersion
      startedAt, endedAt?, experimentName?
      counters (derived)
    }
    class Measurement {
      id, sessionId, receivedAt, networkId?
      device: appId, devId, devEui?
      time (ns), fPort?, fCnt?
      radio: frequencyHz, modulation, bandwidthHz?, spreadingFactor?, bitRate?, codingRate?
      position?: Position, noPositionReason?, deliveryDelayMs?
      bestLevel?, pbOnly, experimentName?
      uploadState (derived from outbox)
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
      state, attempts, nextAttemptAt, lastError?, lastResponse?
    }
    Profile "1" --> "*" Session
    Session "1" --> "*" Measurement
    Measurement "1" --> "1..*" Reception
    Measurement --> "0..1" Position
    Measurement "1" --> "0..2" OutboxItem
    Reception --> Gateway : updates
```

Field semantics follow TTN Mapper's `Link` table (evaluation EVAL-21) so
that exports remain comparable. Times are stored as UTC nanoseconds since the
Unix epoch; frequencies and bandwidths in Hz; EUIs as 16 upper-case hex
characters.

### 3.2 Protocol field extraction

Rules for both adapters: unknown members are ignored; members may be absent;
numbers may arrive as JSON numbers or as decimal strings (protobuf JSON
mapping emits 64-bit integers as strings); timestamps are RFC 3339 with up to
nanosecond precision. A message without any usable reception (empty
`rx_metadata`/`rxInfo`, or only the Packet Broker pseudo-gateway) is still a
measurement with zero receptions.

#### 3.2.1 The Things Stack v3 — `ApplicationUp` (topic `v3/{app}@{tenant}/devices/{dev}/up`)

| Measurement field | JSON path | Notes |
|---|---|---|
| appId | `end_device_ids.application_ids.application_id` | |
| devId | `end_device_ids.device_id` | |
| devEui | `end_device_ids.dev_eui` | hex string; kept only if 16 hex chars |
| time | `received_at` | network receive time → ns |
| fPort | `uplink_message.f_port` | absent for MAC-only uplinks → null (not 0) |
| fCnt | `uplink_message.f_cnt` | |
| frequencyHz | `uplink_message.settings.frequency` | string of Hz |
| modulation, bandwidthHz, spreadingFactor | `uplink_message.settings.data_rate.lora.{bandwidth, spreading_factor}` → `LORA` | |
| modulation, bitRate | `uplink_message.settings.data_rate.fsk.bit_rate` → `FSK` | |
| modulation, bandwidthHz, codingRate | `uplink_message.settings.data_rate.lrfhss.{operating_channel_width, coding_rate}` → `LR_FHSS` | |
| codingRate | `uplink_message.settings.data_rate.lora.coding_rate`, else `uplink_message.settings.coding_rate` | newer stacks moved it into `lora` |
| networkId | `NS_TTS_V3://{network_ids.tenant_id}@{network_ids.net_id}` | net_id 6 hex chars upper-case, zero-padded |
| simulated | `simulated` | if true the message is counted but **not** stored as a measurement |
| **per reception** (`uplink_message.rx_metadata[]`) | | |
| gatewayId | `gateway_ids.gateway_id` | `packetbroker` → see §3.3 |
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
| time | `time` (event time), else first `rxInfo[].gwTime`/`rxInfo[].time`, else receipt time | |
| fPort, fCnt | `fPort`, `fCnt` | |
| frequencyHz | `txInfo.frequency` | Hz |
| modulation, bandwidthHz, spreadingFactor, codingRate | `txInfo.modulation.lora.{bandwidth, spreadingFactor, codeRate}` → `LORA` | `CR_4_5` → `4/5` |
| modulation, bitRate | `txInfo.modulation.fsk.datarate` → `FSK` | |
| modulation, bandwidthHz, codingRate | `txInfo.modulation.lrFhss.{operatingChannelWidth, codeRate}` → `LR_FHSS` | |
| dr (informational) | `dr` | stored for diagnostics only; **no regional table lookup** |
| networkId | proposal `NS_CHIRP://{network name}`, the convention of ttnmapper.org's `chirp/v4` integration ([09](09-ttnmapper-v4-contract.md) §10, open point OP-2); until settled: absent | tenant is available in `deviceInfo.tenantId` |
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
| crcStatus | `crcStatus` | receptions with a CRC status other than `CRC_OK` are dropped |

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

1. A reception whose `gateway_ids.gateway_id` equals `packetbroker` is
   discarded (it is the hub, not a gateway).
2. A reception with `packet_broker` metadata is *forwarded*:
   - `gatewayId` = `packet_broker.forwarder_gateway_id` when present, else the
     original id; `gatewayEui` = `packet_broker.forwarder_gateway_eui` when
     present, else derived from the id;
   - reception `networkId` = `thethingsnetwork.org` when
     `forwarder_tenant_id == "ttnv2"`, otherwise
     `NS_TTS_V3://{forwarder_tenant_id}@{forwarder_net_id}`;
   - `viaPacketBroker = true`.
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
| `gateways` | array | one object per reception | |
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
| `latitude`, `longitude`, `altitude` | number | position | required for upload |
| `accuracy_meters` | number | position.accuracyM | |
| `satellites` | integer | position.satellites | when known |
| `hdop` | number | position.hdop | when known |
| `accuracy_source` | string | position.source | `gps`, `fused`, `gpsd`, `nmea`, `node`, … |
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
PositionAgeMs, UploadState, PositionMethod, DeliveryDelayMs
```

`Session` is the ISO-8601 UTC start time of the session (as in TTN Mapper);
`Time` and `GatewayTime` are ns since epoch (as stored), `Level` the computed
signal level, `UserId` the session's installation id (§3.8), `UploadState`
the state of the measurement's ttnmapper.org outbox item (`pending`, `done`,
`retry`, `rejected`, `expired`, `discarded`, `withheld:<reason>` per FDS-10.5,
or empty when no item exists). `PositionMethod` says how the position was
taken (FDS-4.3; `NODE`: sent by the node itself, FDS-4.6) and
`DeliveryDelayMs` is the delivery delay (FDS-4.3).

### 3.6 GeoJSON export

A `FeatureCollection` containing, in this order: one `Point` feature per
geo-tagged measurement (`properties`: `kind: "measurement"`, `id`, `session`,
`time` (ISO-8601), `dev_id`, `f_cnt`, `frequency`, `sf`, `bw`, `best_level`,
`best_rssi`, `best_snr`, `gateways` (count), `pb_only`, `colour` (hex),
`position_method`, `delivery_delay_ms`),
optionally one `LineString` per reception with a valid gateway location
(`kind: "reception"`, `measurement_id`, `gateway_id`, `rssi`, `snr`,
`level`), and one `Point` per gateway with a valid location
(`kind: "gateway"`, `gateway_id`, `eui`, `network_id`, `description`,
`receptions`, `best_level`), and optionally one `LineString` per session
for its track (`kind: "track"`, `session`, `start` and `end` (ISO-8601),
`fixes` (count); the fixes in time order, FDS-4.5). Coordinates are
`[lon, lat, alt?]`.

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
  "topic_override": null,
  "contribute": true
}
```

`type` is `tts_v3`, `chirpstack_v4`, `tts_v3_proxy` or `chirpstack_v4_proxy`;
ChirpStack profiles carry `application_id` (UUID), `device_ids` (EUIs) and
optional `username`. Proxy profiles (FDS-1.8) carry the proxy's address in
`host` and `port` (default 443, always TLS) and `device_ids` (device ids
for `tts_v3_proxy`, EUIs for `chirpstack_v4_proxy`), and no
`application_id`, `tenant_id` or `topic_override`: the stream code names
the application. `position_modes` gives the position mode per device
(`app` or `node`, FDS-4.6); for a device that is not in it the first uplink
decides. With *Include key* the member `"secret"` holds the API
key (The Things Stack), the password (ChirpStack) or the stream code
(proxy profiles).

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

[display]
orientation = "landscape" # landscape | portrait
keep_screen_on = true

[gnss]
source = "gpsd"          # gpsd | nmea | manual | replay
gpsd_host = "localhost"
gpsd_port = 2947
# nmea_device = "/dev/ttyACM0"
# nmea_baud = 9600

[upload]
consent = true           # explicit; false disables ttnmapper.org upload
experiment = ""          # non-empty marks all sessions as experiment

[upload.custom]          # optional custom endpoint (FDS-10.4)
enabled = true
url = "https://mapper.example.org/ingest"
auth = "bearer"          # none | bearer | basic
secret_file = "secrets/custom-endpoint.key"  # token, or "user:password" for basic; or secret_env = "…"
send_failing_check = false  # true: override of the upload check (FDS-10.5)

[[profiles]]
name = "TTN eu1"
type = "tts_v3"
host = "eu1.cloud.thethings.network"
port = 8883
tls = true
application_id = "my-app"
tenant_id = "ttn"
device_ids = ["mapper-01"]
position_modes = { mapper-01 = "app" }  # app | node (FDS-4.6); optional
api_key_file = "secrets/ttn-eu1.key"   # relative to this file; or api_key_env = "THINGSMAPPER_TTN_KEY"
active = true
```

Secrets are read from `*_file` or `*_env`; they are never written back. A
relative `*_file` path is resolved against the directory of the
provisioning file. A secret file is accepted only when it is a regular file
**owned by the user the application runs as** and grants **no permission
to group or others** (mode `0600` or `0400`); any other file is refused
with a diagnostic naming the path, its owner and mode, and the expected
owner and mode. The application never runs as root — the kiosk runs as its
autologin user — so a secret under `/etc/thingsmapper/` must be owned by
that user (`chown <kiosk-user>: …; chmod 0600 …`); a root-owned `0600` file
would be unreadable.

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
| Lifetime | Unchanged for the life of the installation. The app offers no reset (REQ-F-087). *Delete all data* removes sessions and measurements but keeps the id. A new id exists only for a new installation: uninstall and reinstall, the platform's *clear app data*, or removal of the desktop data directory |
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
*Purpose.* Keep the connection settings for one or more mapping devices.
*Behaviour.* Create, edit, duplicate, delete; a profile has the fields of
§3.1. Deleting the active profile is refused while a session runs. A profile
may be saved without a device; it is then *incomplete*: it is kept with its
secret, because a network server's console shows a new key only once, but it
cannot be started until a device is chosen (FDS-12.1). Secrets are stored
through the secure-storage port; the profile record holds only a reference.
Every secret — API key, password, authorisation header, stream code — is
edited in a *secret field*: its content is hidden by default, a reveal
control shows it and hides it again, and it is hidden again when the screen
is left; keyboard suggestions, autocorrection, automatic capitals and spaces
and keyboard learning are off, and pasted text is kept as it is. Outside the
editor a secret appears only as *set* or *not set*. *Realises* REQ-F-001,
REQ-F-007, REQ-F-170, REQ-F-171, REQ-NF-021.

#### FDS-1.2 The Things Stack v3 profile
*Fields.* Host (presets `eu1`, `nam1`, `au1` `.cloud.thethings.network`;
free text), application id, tenant id (default `ttn`; empty allowed for
single-tenant), API key (secret), device ids (≥ 1 to start), TLS (default on, port
8883; off → port 1883 and the *insecure acknowledged* flag must be set by the
user in the editor), contribute (default on), optional topic override.
*Derived.* MQTT username = `{application_id}@{tenant_id}` (or
`{application_id}` when tenant empty); topics = one
`v3/{username}/devices/{device_id}/up` per device, or
`v3/{username}/devices/+/up` with filtering when the user selects *all
nodes of the application*. *Validation.* Ids match TTS id rules
(`^[a-z0-9](?:[-]?[a-z0-9]){2,}$`), key non-empty, host resolvable format.
An API key that does not have the known form — `NNSXS.` followed by two
dot-separated parts of base32 characters (`A`–`Z`, `2`–`7`), 39 and 52
long, 98 characters in all — is reported before saving with what differs
(for example a space or a missing dot); the user may still save it, because
the form is not guaranteed by The Things Stack.
*Linking with the key* (ADR-0011 D1). The editor asks for the host first and
the API key second. After the key is pasted (or entered) and passes the form
check, the editor sends one `GET https://{host}/api/v3/auth_info` with the
key as bearer token — only to the chosen host, only over HTTPS, at most once
per key value — and reads the answer:

| Answer | Editor |
|---|---|
| An application key with `RIGHT_APPLICATION_TRAFFIC_READ` (directly or implied) | fills the application id, keeps or sets the tenant (`ttn` for The Things Network hosts; for The Things Stack Cloud the tenant in the host name), shows "Key of application *x* — may read uplinks" |
| An application key without that right | fills the application id, shows that the key cannot read uplinks and names the right to add in the console |
| A key of a user, gateway or organisation | shows that an application key is needed; fills nothing |
| `401` with the error `api_key_expired` | shows that the key has expired and a new one is needed |
| Any other `401` (`api_key_not_found`, `invalid_authorization`) | shows that the key is not known on this host and suggests the other cluster presets; the key is not sent there |
| Transport failure, timeout (10 s) or another answer | shows that the host could not be asked; application id and tenant are entered by hand or with the paste helper |

The answer fills fields the user can still edit; nothing is saved before
*Save*. *Paste helper.* Pasting text of the form `{application}@{tenant}`
into the application id field fills application id and tenant.
*Realises* REQ-F-002, REQ-F-005, REQ-F-027, REQ-F-171, REQ-F-175, REQ-F-176.

#### FDS-1.3 ChirpStack v4 profile
*Fields.* Host, port (default 8883 with TLS, 1883 without), TLS (default on),
username/password (optional secret), application id (UUID), device EUIs
(≥ 1 to start, 16 hex), optional topic prefix, contribute. *Derived.* Topics
`{prefix}application/{applicationId}/device/{devEui}/event/up`, or `+` for all
devices with filtering. *Realises* REQ-F-003, REQ-F-005.

#### FDS-1.4 Test connection
*Behaviour.* From the editor, run the link state machine (§5.2) once with
the edited values: resolve → connect → authenticate → subscribe → wait up to
60 s for a message → parse it. Report the first failing step with its cause
(DNS, TCP refused/timeout, TLS handshake/certificate, authentication
refused, authorisation refused on subscribe, message received but not
parseable), or success with device/gateway summary. No message within the 60
s is an outcome of its own, *connected, nothing heard yet*, and not a
failure, because many nodes send only once every few minutes: the test keeps
listening while its screen is shown, and the device ids can be entered by
hand. The test subscribes to all devices of the application (`+`) while it
listens; after a successful test the editor offers the device ids (The
Things Stack) or EUIs (ChirpStack) it received uplinks from, for selection,
and only those selected are saved. The list shows with each node whether its
messages hold a position of its own (§3.2.3), which sets its position mode
(FDS-4.6); it asks to select the nodes that travel with the phone and those
that send their own position, and links to the help sheet of FDS-1.7. The
test never stores anything and never uploads. *Realises* REQ-F-004,
REQ-F-176, REQ-F-183, REQ-F-190.

#### FDS-1.5 Import, export, QR
*Behaviour.* Export writes the profile JSON of §3.7 as a file or shows it
as a QR code (compact JSON). By default it carries no secret. An *Include
key* option adds the secret (`secret` member) after a brief warning that
anyone with the file or a photo of the code can use the key; it is off
again for the next export. Import — from a file, or on Android by scanning
the code — shows the profile, whether it carries a key, and its source (file
name, or *QR code*) before saving; a carried key goes to secure storage,
and without one the editor asks for the secret. The installation id is
never part of the JSON (REQ-C-012). *Realises* REQ-F-006 (ADR-0011 D3).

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

*Overview.* A session counts the uplinks of every device it hears,
mapped or not (TDS-4.4); the session statistics list them (FDS-9.2). Of
an unselected device's uplinks nothing is kept but the count and the
time it was last heard. *Hint.* The first uplink of an unselected device
in a session raises a banner, once per session: "Your application also sends
uplinks of nodes you do not map — they use data for nothing." with
*How to set up an application* (opens the help sheet) and *Dismiss*.
*Realises* REQ-F-183, REQ-F-190.

#### FDS-1.8 Proxy profile
*Fields.* Proxy address (host, port default 443; always TLS), stream code
(secret field, FDS-1.1), device ids (*The Things Stack via proxy*) or EUIs
(*ChirpStack via proxy*), at least one to start, contribute. No application id,
tenant or topic: the stream code names the application (ADR-0013 D4).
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
profile with at least one device exists. Unless every node of the profile
sends its own position (FDS-4.6), also: on Android the precise location
permission is granted and location is switched on in the phone's settings
(otherwise the permission step of FDS-12.1 runs first, and once it is
satisfied the start continues without a second action); a position source is
configured. The notification permission (API 33+) is asked in the same step,
but a refusal does not prevent the start: Android runs the foreground
service without it and then lists it only in its Task Manager. *Behaviour.*
Start creates a session, starts the position source — not when every node
sends its own position — and the link; the state machine of §5.1 governs the
rest. Stop disconnects, stops the source (unless another consumer needs it),
closes the session, flushes pending database writes; queued uploads
continue. *Realises* REQ-F-010, REQ-F-012, REQ-F-191.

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
current without new posts. A session in which every node sends its own
position (FDS-4.6) has no use for the location: its service has the type
`connectedDevice`, which Android describes as "interactions with external
devices" over, among others, a network connection. The type `dataSync` does
not fit, because Android 15 stops it after 6 hours a day in the background.
*Sources.* Android developer documentation, read 2026-12-22: "Foreground
service types" and "Foreground service timeouts".
Desktop/Pi: the process runs as long as the window or the systemd unit
lives. *Realises* REQ-F-011, REQ-F-015, REQ-F-092, REQ-F-191, REQ-NF-060.

#### FDS-2.4 Auto-start and resume (kiosk)
With `auto_start_mapping = true` a session starts as soon as the active
profile and, where the session needs it (FDS-4.6), the position source are
available at launch; after a crash or
power loss the supervisor restarts the process and a new session starts
(the previous one is closed with its last known time). *Realises*
REQ-F-013, REQ-NF-012.

### FDS-3 Ingest

#### FDS-3.1 Link management
*Behaviour.* One MQTT connection per session (MQTT 3.1.1, clean session,
QoS 0 subscriptions, keep-alive 30 s, client id `thingsmapper-<random>`),
TLS per profile, credentials from secure storage. On loss the link
reconnects with exponential backoff 1, 2, 4 … 60 s (± 20 % jitter) for as
long as the session is active; each attempt and outcome is a diagnostic
event. Authentication (`CONNACK` not authorised / bad credentials) and
subscribe refusal are **terminal**: the session goes to *Error* with an
explanation and a link to the profile editor. Every other failure is
transient. Messages arriving while the pipeline is busy are queued (bounded,
see FDS-5.1). *Realises* REQ-F-020, REQ-F-025, REQ-F-027, REQ-NF-011,
REQ-NF-020.

#### FDS-3.2 Parsing
The adapter selected by the profile type applies §3.2 and produces a parsed
uplink or a parse error. Parsing is lenient: unknown members are ignored,
absent optional members are null, malformed values in optional members are
nulled with a diagnostic. *Realises* REQ-F-021, REQ-F-022.

#### FDS-3.3 Packet Broker and network id
§3.3 applied to every reception. *Realises* REQ-F-023, REQ-F-024.

#### FDS-3.4 Malformed messages
A parse error increments the *parse errors* counter, stores a redacted
sample (payload with any member named like `*key*`, `*password*`,
`*token*`, `*secret*` masked, truncated to 4 kB) in the diagnostics ring
buffer (last 20), and leaves the session running. Ten consecutive parse
errors raise the *format mismatch* warning ("Messages arrive but cannot be
read — check the profile type"). *Realises* REQ-F-022, REQ-F-112.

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
| `network` | Android | coarse; used only as last resort for display, never for geo-tagging when accuracy > 50 m |
| `gpsd` | Linux/Pi | TPV/SKY reports: lat, lon, alt, epx/epy → accuracy, hdop, satellites used, speed, track |
| `nmea` | Linux/Pi (serial/USB) | GGA/RMC/GSA: lat, lon, alt, hdop, satellites, speed, course; accuracy estimated from HDOP × 5 m |
| `car` | Android Auto | host location when granted |
| `manual` | all | fixed lat/lon/alt with a nominal accuracy, flagged |
| `replay` | all | positions from a GPX/NMEA file in step with the replay tool |
*Realises* REQ-F-030, REQ-F-032.

#### FDS-4.2 Fix selection
The *current fix* is the most recent fix whose accuracy is not worse than
the best fix received in the last freshness window by more than a factor 3;
a coarser fix replaces a finer one only when the finer one has expired.
Source priority breaks ties: `gps`/`gpsd`/`nmea`/`car` > `fused` >
`network` > `manual`. *Realises* REQ-F-033.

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
§3.2.1; for ChirpStack the measurement time of §3.2.2;
for the local nodes and replay the time they report. The Things Stack
documents `uplink_message.received_at` as "Server time when the Network
Server received the message" and the top-level `received_at` as the
Application Server's (`api/ttn/lorawan/v3/messages.proto` lines 242–243
and 691–692, lorawan-stack `8647e9f`). The **arrival** `t_a`
is when the raw message enters the pipeline, on the GNSS time scale
(TDS-10.5). The **delivery delay** is `d = t_a − t_r`.

*Rule.* The first matching row applies. The fixes are those of the session
track (FDS-4.5); the freshness window (default 10 s, setting 5–30 s)
counts from `t_r`. Interpolation needs fixes close together: across a
longer gap — a tunnel, lost reception — the path between them is unknown,
so the nearest fix is taken instead, under the freshness window as before.

| Case | Position | Method |
|---|---|---|
| No usable `t_r`: absent, or later than `t_a` by more than 2 s (the network's clock is ahead) | The current fix if its fix time lies within the freshness window of `t_a`, as in TTN Mapper; flagged `TIME_AT_ARRIVAL` | `ARRIVAL` |
| A fix before and a fix after `t_r`, at most 2 s apart | Linear interpolation in time between the two; accuracy the larger of the two | `INTERPOLATED` |
| A fix before `t_r` within the window, none after it yet | Provisional: at once the position projected from that fix with its speed and bearing (at most 2 s ahead; without speed the fix itself). It settles when the next fix arrives or after 2 s, and then takes the interpolation row if it applies, else the nearest fix | `PROJECTED` until settled |
| Otherwise, a fix within the window of `t_r` | The nearest fix | `NEAREST` |
| No fix within the window of `t_r`, also when `t_r` lies before the session's track | None: stored as *no position* | — |

Only a settled position is stored as final, checked (FDS-10.5) and
uploaded (FDS-6.1). `positionAgeMs` records the time from `t_r` to the
nearest fix used. A measurement with `d` at most the **live threshold**
(default 10 s, setting 5–60 s) is *live*, otherwise *late* (FDS-8.6). The
diagnostics keep the median and 95th percentile of `d` per session; when
every uplink is late for 5 minutes while the link stays connected, a
warning says that the network server's clock may be wrong.
*Realises* REQ-F-031, REQ-F-044, REQ-F-179, REQ-F-181.

#### FDS-4.4 GNSS status
Published every second: state (`no source`, `searching`, `fix`, `stale`),
accuracy, satellites (if known), age, source. Warnings: accuracy > 10 m
(ttnmapper.org's documented quality guideline; uploads are withheld only above
the server's 15 m, FDS-10.5), stale > freshness window. In a session that
does not use the app's position (FDS-4.6) the status comes from the last
uplink instead: state `node` with the accuracy and the satellites the node
gave, or `node: no position` with the reason. *Realises* REQ-F-034,
REQ-F-091, REQ-F-191.

#### FDS-4.5 Session track
The fix selection (FDS-4.2) adds the current fix, at most once per second,
to the session's track: the last 10 minutes in memory for geo-tagging, the
whole session in storage. The stored track places uplinks that arrive late
after a gap (ADR-0013 D6) and, after a restart, settles the measurements
left provisional. It is deleted with its session (FDS-6.2), leaves the device
only in a GeoJSON export that includes it (§3.6, FDS-7.2) and is never
uploaded. *Realises* REQ-F-182, REQ-NF-062.

#### FDS-4.6 Position per node
Each node of a profile has one of two *position modes*, by what the node can
do:

| Mode | For | Position of its measurements |
|---|---|---|
| `APP`, *the app's position* | a node without GPS; it has to travel with the phone, or with the receiver of the desktop or the Pi | the app's own position at the reception time (FDS-4.3) |
| `NODE`, *the node's position* | a node with GPS whose messages hold its position | the position in the decoded payload (§3.2.3); the app's position is never used for it |

*Choosing the mode.* As long as a node's mode is not set, the first uplink
that the app reads of it sets it, in the connection test (FDS-1.4), the
onboarding (FDS-12.1) or a session: `NODE` when the decoded payload has a
latitude and a longitude, also when they are not valid because the node has
no fix yet, else `APP`. The profile shows the mode with every node, and the
user can change it. A mode that is set changes only by the user's hand:
otherwise a tracker that loses its fix would jump to the phone's place.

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
- a valid position in a message of a node in mode `APP`: "*tracker-7* sends
  its own position. Use it for its points?" with *Use it* and *Keep mine*.
  After either answer, and for a mode the user or a profile file has set, the
  hint does not come back.

*What a session needs* follows from the modes of its nodes:

| Nodes of the profile | Session |
|---|---|
| all `NODE` | does not use the app's position: no location permission, no position source, no session track (FDS-4.5). The GNSS indicator shows the nodes' state (FDS-4.4); follow mode follows the newest point (FDS-8.4) |
| at least one `APP`, or not set yet | uses the app's position as described in FDS-2 and FDS-4.1–4.5, for the nodes in mode `APP` only |

A mode changed during a session applies from the next uplink; stored
measurements keep their position. When the change makes the app's position
necessary, the location permission is asked first where the platform needs
it, and then the position source starts. *Realises* REQ-F-190, REQ-F-191,
REQ-F-044, REQ-NF-007.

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
measurement `bestLevel = max(level)`; colour by the table of REQ-F-040.
*Realises* REQ-F-040, REQ-F-041.

#### FDS-5.3 Gateway validation and registry
A gateway location is valid when present, not on null island
(`|lat| < 1 ∧ |lon| < 1`), `|lat| ≤ 90`, `|lon| ≤ 180`. The registry entry
(key `networkId + gatewayId`) is created or updated with EUI, description,
location (a valid location replaces an invalid or absent one; a changed valid
location is recorded as *moved*), first/last seen, count and best level.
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
`4/5LI` kept as delivered. *Realises* REQ-F-047.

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
measurements (with/without position), receptions, upload state
(`n pending / m done / k rejected / w withheld`). Actions: open detail, export, delete
(confirmation), delete all (confirmation with count), select several for
export or map display. *Realises* REQ-F-051, REQ-F-065.

#### FDS-6.3 Retention
When the database exceeds the configured size (default 1 GB desktop/Pi,
512 MB phone) a warning appears with a shortcut to export and delete the
oldest sessions; nothing is deleted automatically. *Realises* REQ-F-055.

### FDS-7 Export and import

#### FDS-7.1 CSV
Streams the rows of §3.5 for the selected sessions to the destination chosen
through the platform (Android: `ACTION_CREATE_DOCUMENT` with MIME
`text/csv`, plus share sheet; desktop: save dialog; kiosk: export folder or
first mounted removable volume). File name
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
layers: base tiles → reception lines → gateway markers →
measurement points → own position → attribution, so that no gateway hides a
point or the own position. Points: filled circle in the
level colour with a thin outline in the text colour; late points: dashed outline
(FDS-8.6); PB-only: ring; without position: not drawn. Lines: from measurement to each gateway with valid location, colour of
the reception's level. Gateway markers: a compact symbol, never a network
logo, in two looks — the gateway received the latest uplink, or only earlier
ones of the session. Gateways whose symbols would overlap at the current
zoom are spread around their common position; below the zoom at which that
fits they are drawn as one symbol with a count. The gateway id is drawn
beside the symbol from the zoom at which labels no longer overlap. Tap target
≥ 48 dp; tapping opens the gateway sheet (`SCR-12`); a tap on a group zooms
in on it. Layer toggles: measurement points, lines, gateways, legend,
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
shipped. While the app shows its dark theme, the *standard* preset is drawn
in the night rendering; the other choices stay as they are (04 GUI-OP-12).
*Realises* REQ-F-061, REQ-F-069, REQ-NF-006, REQ-NF-031, REQ-NF-061,
REQ-C-007.

#### FDS-8.3 Coverage overlay
*Withdrawn 2026-12-22* with REQ-F-062 (ADR-0012 D5).

#### FDS-8.4 Follow mode
*Follow* keeps the current fix centred (with an optional heading-up
rotation on phone/car); any manual pan disables follow and shows the
re-centre control; the control re-enables it. Zoom does not disable follow.
Map state persists (REQ-F-067). While no map state is stored yet (first
run), the first fix centres the map at zoom 16, so that the first
measurements are visible without zooming. In a session that does not use the
app's position (FDS-4.6) *Follow* follows the newest point instead of the
fix, and the map shows no own position; with several such nodes it moves
only when the newest point lies outside the visible part of the map.
*Realises* REQ-F-060, REQ-F-191.

#### FDS-8.5 Gateway sheet
Shows id, EUI, network, description, location source, distance and bearing
from the current fix (from the newest point in a session that does not use
the app's position, FDS-4.6), receptions in this session, best level,
first/last seen; action *show on map*. *Realises* REQ-F-073.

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

### FDS-9 Indicators and statistics

#### FDS-9.1 Live indicators
| Indicator | Value | States |
|---|---|---|
| Link | profile name, state | `off`, `connecting`, `connected`, `reconnecting (n)`, `error` |
| GNSS | accuracy m, satellites, age | `none`, `searching`, `ok (≤ 10 m)`, `poor (> 10 m)`, `stale`; in a session that does not use the app's position (FDS-4.6): `node`, or *warning* `node: no position` |
| Last packet | age (s / min), best RSSI dBm, best SNR dB, gateway count, PB-only flag, delivery delay | `—` before first packet; *warning* when age > alert threshold; `late` with the delay when the last packet was late (FDS-4.3) |
| Session | packets (with / without position), duration, distance | |
| Upload | consent state; queue depth; last result | `off`, `idle`, `sending (n)`, `retrying (n, next in s)`, `rejected (k)`, `paused` |
Indicators update within 1 s of the underlying change. Withheld measurements
(FDS-10.5) do not count in the Upload indicator and never turn it to a
warning; the last-packet detail marks a withheld packet *not uploaded* with
its reason (e.g. *accuracy 23 m*). It also says where the position came
from, *this phone* or *the node*, or why there is none (FDS-4.6). *Realises*
REQ-F-070, REQ-F-083, REQ-F-089, REQ-F-181, REQ-F-190.

#### FDS-9.2 Session statistics
Computed from stored data on demand: packets, packets without position (for
nodes that send their own position with the reason, FDS-4.6), unique
gateways, distance (sum of great-circle distances between successive
geo-tagged measurements, ignoring jumps > 1 km within 1 s; the nodes that
take the app's position travel together and count as one, every node that
sends its own position counts by itself, and the session shows the largest),
best and worst level, histogram of levels in the six legend classes,
per-gateway table (receptions, best level, maximum distance
measurement↔gateway), uploads by state (done, pending, rejected, expired,
withheld by reason), and the devices heard, each with its uplinks, *mapped*
or *not mapped* (FDS-1.7). *Realises* REQ-F-071, REQ-F-089, REQ-F-183,
REQ-F-190.

#### FDS-9.3 Drive view
The indicators of FDS-9.1 in large type with the primary control; no map
interaction; automatically dark at night. *Realises* REQ-F-072, REQ-NF-030.

### FDS-10 Upload

#### FDS-10.1 Eligibility
An outbox item for ttnmapper.org is created when: upload consent is on
**and** the profile's *contribute* is on **and** the measurement has a
position **and** the session is not *imported*. Such an item is created in
state *pending* when the measurement passes the upload check (FDS-10.5) and in
state *withheld* when it fails; a withheld item is never sent. An item for the
custom endpoint is created when the endpoint is enabled and the measurement
has a position, likewise in state *pending* or *withheld* by the same upload
check, except that it is *pending* while the endpoint's override is on
(FDS-10.5). Consent changes apply
to future measurements only; turning consent off also discards pending
ttnmapper.org items after confirmation.

**A release without the ttnmapper.org target** (REQ-C-014), after the
service has ended: the question of the onboarding, the switch in the
profiles and the target's settings are absent. At the first start after the
update, items that still wait for the target become *discarded*, and one
notice says that this version no longer uploads to ttnmapper.org, how many
measurements were still waiting, and that they stay on the device and can be
exported. Nothing else changes; the custom endpoint keeps its queue.
*Realises* REQ-F-081, REQ-F-086, REQ-F-089, REQ-C-014.

#### FDS-10.2 Queue and retry
A worker per target sends items in order (per session), at most 2 in
flight. Each answer is classified by the success rule below. *Retry* waits
with backoff 5 s, 30 s, 2 min, 10 min, 30 min, 1 h (then hourly) up to 24 h
of attempts, after which the item is *expired* (kept, visible, manually
retryable). *Rejected* items keep the server message and are not retried
automatically. The queue survives restarts; a network-available signal
triggers an immediate attempt.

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
with the backoff above and count against the target, in any mix; any other
answer resets the count. After **three in a row** the target is *paused*:

- the worker sends no requests to it; its items keep their state and do not
  expire; new measurements are queued as usual;
- a notice says once per pause that uploads to the target are paused, and
  why, after the last answer: its endpoint was not found or does not answer
  as an upload endpoint, or it refuses access — then the notice asks to
  check the URL, the authorisation and the headers and, for the custom
  endpoint, offers *Edit endpoint*. It also says that the measurements are
  kept on the device. The Upload indicator shows `paused`, and the
  diagnostics show the status, the content type, for a redirect its target,
  the URL and the time;
- the oldest waiting item is sent as a **probe** when a mapping session
  starts and at most once every 24 h. A 404, 405, 410, 401, 403 or an
  unexpected answer keeps the pause; a transport failure or an HTTP 5xx
  leaves it until the next probe; any other answer ends it, after which the
  queue is sent in order as usual. The user's *retry now* also ends the
  pause, and so does a change of the target's URL, authorisation or headers;
- the pause, its start and the count are stored with the target and survive
  restarts.

**No answer at all.** A timeout, a connection error (name not found,
connection refused, TLS failure) or an HTTP 5xx says nothing about the
measurement either. After three in a row, while the device has a network,
the worker holds back the other items of the target and tries only the
oldest one, with the backoff above; any other answer releases the queue.
After 24 h without another answer the target is *paused* as above, so that
its items do not expire one by one; the notice then says that the service
has not answered for a day. Time without a network does not count. So a
service that is switched off costs about one small request an hour on the
first day and one a day after it, however many measurements wait.

Each target pauses on its own: a paused ttnmapper.org target does not stop
the custom endpoint, and the other way round. *Realises* REQ-F-082,
REQ-F-083, REQ-F-088, REQ-F-172, REQ-F-174, REQ-NF-007, REQ-NF-010.

#### FDS-10.3 Payload
§3.4, built from the stored measurement at send time (so that a later fix of
the payload builder can re-send). `useragent` per OP-1. *Realises* REQ-F-080,
REQ-F-084, REQ-F-087.

#### FDS-10.4 Custom endpoint
Same payload to a user-configured HTTPS URL with optional `Authorization`
header (bearer token or basic credentials from secure storage); plain HTTP
only with acknowledgement. Its items pass the same upload check as
ttnmapper.org items (FDS-10.5), unless the user has switched on *Send
measurements that fail the upload check* for this endpoint (FDS-10.5,
override). Its results are shown separately; which answers count as success
is set by the success rule of FDS-10.2.

Settings of the endpoint ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md) D3):

- **Payload format:** *TTN Mapper* (`/android/v4` JSON, default) or *The
  Things Stack uplink with position* (FDS-10.6). With the second
  format only measurements of The Things Stack profiles are queued for the
  endpoint; others are not.
- **Headers:** any number of name/value pairs sent with every request. A
  value may contain `{experiment}`, replaced by the session's experiment
  name (empty when there is none) — the way TTN Mapper's webhook passes it.
- **Secrets:** the URL (some services put a token in its path) and the
  header values are kept in secure storage and shown as secret fields
  (REQ-F-170).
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
to the queue: custom-endpoint items of failing measurements that are not yet
sent (*pending*, *retry* or *expired*) become *withheld*; an item already in
flight completes. Settings show the override as on with a warning icon.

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
| `received_at`, `uplink_message.received_at` | the network's receive time (FDS §3.2), RFC 3339 |
| `uplink_message.f_port`, `.f_cnt` | measurement |
| `uplink_message.settings.frequency`, `.settings.data_rate` (`lora`: `bandwidth`, `spreading_factor`, `coding_rate`; `fsk`: `bit_rate`) | measurement |
| `uplink_message.rx_metadata[]`: `gateway_ids.gateway_id`, `gateway_ids.eui`, `time`, `timestamp`, `rssi` and `channel_rssi` (both the stored RSSI), `signal_rssi`, `snr`, `channel_index`, `location` (`latitude`, `longitude`, `altitude`, `source`) | one entry per stored reception |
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
automatically when the condition ends. Sounds respect the platform's audio
focus and silent mode. *Realises* REQ-F-090, REQ-F-091.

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
starts mapping. Onboarding runs once; every step is reachable again from
settings.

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
  the same test. A proxy profile (FDS-1.8, phase 4) joins the choice when it
  is built.
- **Listen.** The profile is saved as soon as the key or the login is
  accepted, still incomplete (FDS-1.1), so that a key the console shows only
  once is not lost; it gets the application's name, to be changed later. The
  devices heard are offered for selection, none of them selected, each with
  *sends its own position* where that is so (FDS-4.6); the choice completes
  the profile. After *Choose the node later* the map offers *Choose your
  node*, which returns to this step.
- **Skip.** *Skip for now* in step 3 goes on to the permissions without a
  profile; the map then offers *Add a profile* (04 §10).
- **Interruption.** The step and the values entered survive a rotation, a
  change to the browser and the end of the process. Only a key that is not
  yet accepted is kept in memory alone and must be pasted again after the
  end of the process.

*Permissions on Android.* The step explains both permissions before the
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
(FDS-4.1) instead of the permissions, and is left out when every chosen node
sends its own position. On desktop/kiosk with a provisioning file the steps
that the file answers are skipped. iOS (phase 4) follows the same steps with
its own dialogs.

No edition has an ad-consent step (FDS-17.4). In the Free edition the
*Welcome* step also carries the start-screen notice (FDS-17.5). *Realises*
REQ-F-100, REQ-F-081, REQ-NF-023.

#### FDS-12.2 Settings catalogue
| Group | Settings |
|---|---|
| Profiles | list, add, edit, import, export, active |
| Mapping | freshness window (5–30 s), live threshold (5–60 s, default 10 s), accuracy warning threshold (default 10 m), duplicate merge, experiment (flag, name) |
| Map | base map preset, custom source, measurement points, lines, gateways, legend, follow rotation, tile cache size + clear |
| Upload | consent, installation id (show, copy — no reset, §3.8), custom endpoint (URL, auth, enabled, *send measurements that fail the upload check* — default off, brief warning when switched on, FDS-10.5), Wi-Fi only |
| Alerts & sounds | packet sound (+ picker on Android), vibration, alert thresholds |
| Display | theme light/dark/auto, keep screen on, units |
| Diagnostics | open diagnostics, export bug report, log level |
| About | version, edition, installation id (show, copy), copyright, no warranty and licence (GPL-3.0) with the TTN Mapper author's permission, third-party notices, privacy page, user guide, report a problem, source code |
| Edition | Free: *Get the ad-free edition with Android Auto*; Paid: *Import from Things Mapper (Free)* (FDS-17.5); both editions: *Become a sponsor* and *About sponsor banners* in About |
| Support | *Support Things Mapper* (FDS-18.5), *What Things Mapper costs* (FDS-18.2), supporter status, *Restore purchases* and *Manage subscription* (store builds), *What's new* with *Why this update* (FDS-18.3) |
*Realises* REQ-F-101, REQ-F-102, REQ-F-103, REQ-F-087, REQ-F-157, REQ-F-158, REQ-F-163…166.

### FDS-13 Diagnostics

#### FDS-13.1 Event log and counters
Ring buffer of the last 500 events (link, GNSS source, uploads, parse
errors, queue drops) with timestamps and the counters of REQ-NF-050;
persisted logs on desktop/Pi rotate at 10 MB × 5. *Realises* REQ-F-110,
REQ-NF-050.

#### FDS-13.2 Bug-report bundle and redaction
A ZIP with `report.txt` (versions, platform, settings without secrets,
counters), `events.log` (redacted), optionally `messages.json` (last 20 raw
messages, redacted, only when the user ticks the option). Redaction masks
values of members and headers whose names match
`key|password|token|secret|authorization|stream[_-]?code|things-mapper-stream`
and any string that matches the shape of a TTS API key (`NNSXS.` prefix).
Profiles appear with host and ids only. *Realises* REQ-F-111, REQ-F-112,
REQ-NF-021.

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
profiles, selection only). Fallback (IoT category): `GridTemplate` with the
same indicators as tiles and a *Start/Stop* action; a `ListTemplate` with the
last 10 packets. *Realises* REQ-F-120, REQ-F-121, REQ-F-122.

#### FDS-14.2 Behaviour
The car session is the phone session: starting from the car starts the
foreground service on the phone; stopping in either place stops both. No
text entry, no settings other than profile choice and sound on/off. Position
from the car host is used when granted and more accurate than the phone's
(REQ-F-123). *Realises* REQ-F-120, REQ-NF-032.

### FDS-15 Kiosk mode (Raspberry Pi and desktop)

#### FDS-15.1 Shell
Full-screen window without decorations, layouts `SCR-30`/`SCR-31`,
on-screen keyboard (in-app, alphanumeric + symbols) for the text fields of the
profile editor and settings, long-press (3 s) on the app title for the
*exit/shut down* dialog. *Realises* REQ-F-130, REQ-F-134.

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
that is started by the kiosk user's graphical session after autologin —
not at login of the user manager — because the application needs that
session's display; it stops with the session. The app writes a heartbeat; session resume per FDS-2.4; connectivity loss is
handled by FDS-3.1 and FDS-10.2; tiles come from the cache. Optional status
page (`http://localhost:8787/status`, read-only JSON and HTML) when enabled.
*Realises* REQ-F-133, REQ-F-135, REQ-NF-012.

### FDS-16 Replay tool
Command-line tool `thingsmapper-replay` with: a *recording* mode that
subscribes to a profile's topics and writes messages with receipt timestamps
to a JSON-lines file (redacting nothing — recordings are the user's own
data, but the tool warns that they contain device ids); a *publish* mode that
replays a recording to a broker (topic rewrite option, speed factor,
loop); a *track* mode that serves a GPX/NMEA track as a gpsd-compatible
TCP stream (`TPV`/`SKY` JSON) in step with the recording. The in-app
`replay` position source and a *demo* profile (local broker) use the same
files. *Realises* REQ-F-140, REQ-F-141.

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
| SCR-02 Map (phone) | banner directly below the indicator chips, full width | **no** — collapses on *Start* |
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
    Starting --> Error : terminal link error
    Running --> Running : messages, fixes, reconnects
    Running --> Stopping : stop
    Running --> Error : terminal link error
    Error --> Idle : acknowledge
    Stopping --> Idle : session closed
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

### 5.2 Link

```mermaid
stateDiagram-v2
    [*] --> Disconnected
    Disconnected --> Connecting : start
    Connecting --> Subscribing : CONNACK ok
    Connecting --> Backoff : transport or TLS failure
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
    Pending --> InFlight : worker picks (≤ 2)
    InFlight --> Done : success rule (FDS-10.2) says done
    InFlight --> Retry : transport error, 5xx, 429, 404/405/410 (endpoint not found), 401/403 (access refused), unexpected answer
    InFlight --> Rejected : other 4xx (not 401/403), or success false
    Retry --> Pending : backoff elapsed
    Retry --> Expired : 24 h of attempts
    Expired --> Pending : manual retry
    Rejected --> Pending : manual retry
    Pending --> Discarded : user discards / consent withdrawn / release without the target
    Retry --> Discarded : release without the target
    Expired --> Discarded : release without the target
```

A target paused because its endpoint was not found, answered unexpectedly,
refused access or did not answer for 24 h (FDS-10.2) holds each of
its items in *Pending* or *Retry*, except the probe, and stops their 24 h
expiry.

## 6. Error handling

| Situation | Detection | User-facing behaviour | Recovery |
|---|---|---|---|
| Wrong credentials | CONNACK not authorised | Session → Error: "The network server refused the credentials of profile *X*." Button: edit profile | User edits, restarts |
| TLS certificate invalid | handshake failure | Error with certificate subject and issuer; option to configure a custom CA in the profile | Profile edit |
| Proxy gives no answer, none yet in this session | three connections in a row closed without an answer (FDS-3.6) | Session → Error: "The proxy does not answer for this stream code". Button: edit profile | User checks the code with the proxy's operator, restarts |
| Proxy no longer answers | as above, after an earlier answer in this session | Link `reconnecting (n)`, warning "The proxy no longer answers — still trying", session continues | Automatic backoff; catch-up from the last cursor |
| Broker or proxy unreachable | DNS/TCP/timeout | Link `reconnecting (n)`, session continues | Automatic backoff |
| Messages not parseable | 10 consecutive parse errors | Warning banner "format mismatch", diagnostics show sample | User checks profile type |
| No fix | no position within 60 s of start, in a session that uses the app's position | GNSS indicator `searching`, banner after 60 s | Automatic |
| A node with GPS sends no valid position | three uplinks in a row of a node in mode `NODE` (FDS-4.6) | Measurements stored without position; banner with the reason: not decoded, no known fields, or no fix yet | Payload formatter or codec on the network server; automatic once the node has a fix |
| Fix too old / inaccurate | FDS-4.3 / 4.4 | Measurement stored without position; indicator `stale`/`poor` | Automatic |
| Queue overflow | FDS-5.1 | Counter + warning "n messages dropped" | Reduce uplink rate; report |
| Upload withheld | FDS-10.5 upload check | Not an error: upload state *withheld* with reason in statistics, last-packet detail and exports; the GNSS indicator already shows poor accuracy | None needed; better GNSS reception for the next measurements |
| Upload rejected | `success:false` | Indicator `rejected (k)`; diagnostics show server message. Not expected in normal use because of FDS-10.5: it signals that the server's rules differ from the pinned contract | Check doc 09 against the current server (§9 obligation 8); manual retry after fix |
| Upload endpoint not found | three consecutive HTTP 404/405/410 or unexpected answers (a web page, another body from ttnmapper.org, a redirect) from one target (FDS-10.2) | Upload indicator `paused`; one notice per pause; diagnostics show the status, the content type, a redirect's target, the URL and the time | Probe at session start and at most once every 24 h; *retry now*; check the endpoint (OP-1) or the custom endpoint's URL |
| Upload access refused | three consecutive answers of FDS-10.2 that pause a target, the last one HTTP 401 or 403 | Upload indicator `paused`; one notice per pause asking to check the URL, the authorisation and the headers, with *Edit endpoint* for the custom endpoint; diagnostics as above | Correct the target's settings (ends the pause); probe at session start and at most once every 24 h; *retry now* |
| Upload target does not answer | timeout, connection error or HTTP 5xx three times in a row while the device has a network (FDS-10.2) | Indicator `retrying`; after 24 h `paused`, with one notice that the service has not answered for a day and that the measurements are kept | Only the oldest item is tried until the pause, then the probe at session start and at most once every 24 h; *retry now* |
| Upload expired | 24 h of attempts for one item while the target answers others | Indicator; sessions screen shows count | Manual retry |
| Storage full / DB error | write failure | Session → Error with reason; export offered | Free space |
| Permission revoked (Android) | callback | Session stops with notification; main screen explains | Re-grant |
| Provisioning file error | parse at start | Start screen with line number | Fix file |
| Ad cannot be loaded (Free) | catalogue unavailable, expired or signature invalid; offline | slot collapses; nothing is shown | automatic at the next visible period |
| Import from Free fails (Paid) | provider unavailable or data error | dialog with reason; nothing partially imported for a session | retry from settings; fallback export/import files |
| Purchase cancelled or failed | store billing result | store's own message; nothing changes in the app | user retries |
| Funding data unavailable or invalid | fetch/signature failure | cost page shows cached figures with their date, or the explanation without amounts; card without numbers | automatic at the next fetch |

## 7. Traceability (function → requirements)

| Function | Requirements |
|---|---|
| FDS-1.1–1.8 | REQ-F-001…008, REQ-F-027, REQ-F-170, 171, 175, 176, 183, 184, 190, REQ-NF-021 |
| FDS-2.1–2.4 | REQ-F-010…015, REQ-F-092, REQ-F-191, REQ-NF-012, REQ-NF-060 |
| FDS-3.1–3.6 | REQ-F-020…027, REQ-F-112, 184, 185, REQ-NF-011, REQ-NF-020 |
| FDS-4.1–4.6 | REQ-F-030…034, REQ-F-044, REQ-F-091, REQ-F-179, REQ-F-181, REQ-F-182, REQ-F-190, REQ-F-191, REQ-NF-007, REQ-NF-062 |
| FDS-5.1–5.5 | REQ-F-040…047, REQ-NF-002, REQ-NF-010 |
| FDS-6.1–6.3 | REQ-F-050, 051, 055, 056, 065, 180, REQ-NF-010, REQ-NF-013 |
| FDS-7.1–7.3 | REQ-F-052…054, REQ-F-182 |
| FDS-8.1–8.6 | REQ-F-060…069, 073, 168, 169, 180, 181, 191, REQ-NF-002, REQ-NF-006, REQ-NF-031, REQ-NF-061, REQ-C-007 |
| FDS-9.1–9.3 | REQ-F-070…072, 083, 181, 183, 190, REQ-NF-030 |
| FDS-10.1–10.6 | REQ-F-080…089, REQ-F-172, REQ-F-173, REQ-F-174, REQ-C-013, REQ-C-014, REQ-NF-007, REQ-NF-010 |
| FDS-11 | REQ-F-090, 091 |
| FDS-12.1–12.2 | REQ-F-087, 100…103, REQ-NF-023 |
| §3.8 Installation id | REQ-C-012, REQ-F-087, REQ-F-046, REQ-F-158 |
| FDS-13.1–13.2 | REQ-F-110…112, REQ-NF-021, REQ-NF-050 |
| FDS-14.1–14.2 | REQ-F-120…123, REQ-F-160, REQ-NF-032 |
| FDS-15.1–15.3 | REQ-F-130…135, REQ-NF-012 |
| FDS-16 | REQ-F-140, 141 |
| FDS-17.1–17.6 | REQ-F-150…162, REQ-NF-022, REQ-NF-060, REQ-NF-063, REQ-NF-064 |
| FDS-18.1–18.5 | REQ-F-163…167, REQ-C-011, REQ-NF-060 |

Requirements not realised by a function: REQ-P-* (platforms — GUI design and
TDS), REQ-NF-001/003/004/005 (performance — TDS and test plan),
REQ-NF-024/040…044 (engineering — TDS and implementation plan), REQ-C-*
(except REQ-C-012, realised by §3.8).
