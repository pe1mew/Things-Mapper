# 09 — Interface contract: ttnmapper.org `POST /android/v4`

Status: **Draft** — reconstructed from source code, to be confirmed by the
TTN Mapper maintainer (OP-1)

| Rev | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-19 | R. Welling (with Claude) | First version, reconstructed from ingress-api `4e93ff6` and ttnmapper-android-v3 `be325ba` |
| 0.2 | 2026-12-20 | R. Welling (with Claude) | Things Mapper checks §6 on the device and withholds failing measurements (obligation 9, FDS-10.5) |
| 0.3 | 2026-12-20 | R. Welling (with Claude) | §1: the ingress API moved to `ttnmapper-services` (`ingress-api` archived); the endpoint answered `404` on 2026-12-20 (EVAL-33, OP-1) |
| 0.4 | 2026-12-20 | R. Welling (with Claude) | Re-pinned to `ttnmapper-services` `27fd73d` after comparing it with ingress-api `4e93ff6`: `/android/v4` unchanged for what Things Mapper sends; §4 the legacy members `network_type` and `network_address` are parsed again, §5 new reception member `name`; §11 TC-UP-15 keeps building the MIT-licensed `ingress-api`; §13 two questions added |
| 0.5 | 2026-12-20 | R. Welling (with Claude) | §11: the risk that ttnmapper.org closes (OP-1, R-16, TDS-R-15) |
| 0.6 | 2026-12-20 | R. Welling (with Claude) | §9 obligation 5: `404`, `405` and `410` mean *endpoint not found* — the target pauses after three in a row (FDS-10.2, REQ-F-172) |
| 0.7 | 2026-12-20 | R. Welling (with Claude) | §8 and §9 obligation 5: a 2xx without the JSON body, and every 3xx, is an *unexpected answer* — retried and counted towards the pause (FDS-10.2, REQ-F-174) |
| 0.8 | 2026-12-20 | R. Welling (with Claude) | §9 obligation 5: `401` and `403` → *access refused*, counted towards the pause (FDS-10.2, REQ-F-172) |
| 0.9 | 2026-12-22 | R. Welling (with Claude) | §9 obligation 6: only the oldest item is tried while the server does not answer, pause after 24 h (FDS-10.2, REQ-F-172) |
| 0.10 | 2026-12-22 | R. Welling (with Claude) | §4: the position may be the node's own, with `accuracy_source` `node` (REQ-F-190) |
| 0.11 | 2026-12-22 | R. Welling (with Claude) | Design review of 2026-12-22 ([review](reviews/2026-12-22-design-review.md)): network id for ChirpStack settled, name from the profile, no default (§10, OP-2); `time` is the top-level `received_at`; `gateways` may be empty; `accuracy_source` `manual`; obligations 1, 5, 6 and 7: switching off and *Stop* discard, 429 counts as no answer, no demo or replayed data |
| 0.12 | 2026-12-22 | R. Welling (with Claude) | `accuracy_source` no longer lists `gpsd` (ADR-0014 D6) |
| 0.13 | 2026-12-24 | R. Welling (with Claude) | §1, §13: the endpoint answered again on 2026-12-24 (`405` to a `GET` on `/android/v4`, as the code answers it) |
| 0.14 | 2026-12-24 | R. Welling (with Claude) | TC-UP-15 has run: §6 and §7 are confirmed with the server at `4e93ff6`; new §7.3, what reaches the queue; §11, its tool and result |

Related: [03 FDS](03-fds.md) §3.3 (network id), §3.4 (field mapping), §3.8
(installation id), FDS-10 (upload); [02 Requirements](02-requirements.md)
REQ-F-080…089, REQ-C-002, REQ-C-012, OP-1, OP-2; [01 Evaluation](01-evaluation.md)
EVAL-24; [06 Test plan](06-test-plan.md) TC-UP.

---

## 1. Purpose, sources and status

Things Mapper uploads its measurements to ttnmapper.org through the endpoint
`/android/v4` of the TTN Mapper ingress API — the endpoint the original
TTN Mapper Android app uses. **The endpoint has no published
specification:** the ingress API's README documents `/android/v2` and
`/android/v3` only. This document writes the contract down from the code on
both sides of the interface:

| Side | Source | Version | Files |
|---|---|---|---|
| Server | [ttnmapper/ttnmapper-services](https://github.com/ttnmapper/ttnmapper-services), directory `internal/ingressapi`, imported from the archived [ttnmapper/ingress-api](https://github.com/ttnmapper/ingress-api) at `4e93ff6` (MIT; the notice is kept in `LICENSES/ingress-api.txt`; the repository as a whole states no licence) | commit `27fd73d` (2026-11-08); compared with ingress-api `4e93ff6` (2024-01-31) on 2026-12-20 | `internal/ingressapi/android.go` (`PostAndroidV4`), `pkg/types/ttnmapper_message.go` (`TtnMapperUplinkMessage`, `TtnMapperGateway`; aliased in `internal/ingressapi/types`), `internal/ingressapi/utils/data_validator.go` (`CheckData`, `SanitizeData`, `SanitizeFrequency`), `pkg/utils/utils.go` (`IsZeroOfUnderlyingType`), `internal/ingressapi/routes.go`, `internal/ingressapi/main.go` |
| Client | ttnmapper-android-v3 (submodule) | commit `be325ba` (2024-10-25) | `model/TtnMapperUplinkMessage.kt`, `model/TtnMapperGateway.kt`, `aggregates/NetworkAggregate.kt` (`postPacket`), `aggregates/AppAggregate.kt` (`processMessage`) |

**Status of the sources (2026-12-20).** `ttnmapper/ingress-api` is archived
(last push 2024-01-31). Its code lives on in `ttnmapper/ttnmapper-services`,
whose README records the import from `4e93ff6`; since revision 0.4 this
document is pinned to `ttnmapper-services`. The comparison with `4e93ff6`
found the routes, the `/android/v4` handler, the validation rules, the
clean-up, the frequency normalisation and the queueing unchanged apart from
package paths and shared helpers, and two changes in the message types: the
legacy members `network_type` and `network_address` are parsed again (§4),
and a reception has a new member `name` (§5). Neither changes how the server
handles what Things Mapper — or the original app — sends. The service
documentation (`docs/ingress-api.md`) still describes `/android/v2` and
`/android/v3` only. On the same day `integrations.ttnmapper.org` answered
`404` to every request, the uploads of the original app included
([01 Evaluation](01-evaluation.md) EVAL-33); the question is with the TTN
Mapper maintainer (OP-1). On 2026-12-24 a `GET` on `/android/v4` got `405`
again, as this code answers it, and an unknown path `404`; whether it accepts
an upload has not been tried.

How to read it:

- Sections marked **server behaviour** describe what the server code at the
  pinned commit does. They are observations, not promises: the operator can
  change the server, and a proxy in front of it may add behaviour that is not
  in the code (rate limits, size limits, other status codes).
- Sections marked **Things Mapper** are normative for Things Mapper
  (*shall* / *should*, as in the requirements).
- The two version numbers are unrelated: *ttnmapper-android-v3* is the third
  rewrite of the app; *`/android/v4`* is the fourth upload format. The older
  formats `/android/v2` and `/android/v3` (and `/ios/v2`) use other field
  names and force `network_id` to `thethingsnetwork.org`; Things Mapper does
  not use them.

Changes to this contract are made only in agreement with the TTN Mapper
maintainer (REQ-C-002) and recorded in the revision table above.

## 2. Endpoint and transport

| Item | Value |
|---|---|
| URL | `https://integrations.ttnmapper.org/android/v4/` — the server strips trailing slashes, so `/android/v4` is equivalent |
| Method | `POST` |
| Request body | One JSON object, UTF-8 — exactly **one measurement** (§4) per request |
| `Content-Type` | Not checked by the server. Things Mapper sends `application/json` |
| `User-Agent` header | Not read by the server. Things Mapper sends the same value as the `useragent` member (§4) |
| Authentication | None |
| Request size | No limit in the server code. A measurement with ten receptions is about 3 kB |
| Response | Always a JSON object `{"success": bool, "message": string}` (§8); compressed when the request offers `Accept-Encoding: gzip` |
| Transport | HTTPS only |

## 3. Processing on the server (server behaviour)

`PostAndroidV4` handles a request in this order:

1. **Read the body.** Failure → `success:false`, `Can not read POST body`.
2. **Parse** the body into `TtnMapperUplinkMessage` with Go's
   `encoding/json`:
   - members the struct does not know are **ignored**;
   - member names match **case-insensitively**;
   - a value that does not fit the Go type fails the **whole request** —
     for example a fraction in an integer field, a negative number in an
     unsigned field, a number beyond the type's range, or invalid base64 in
     `fine_timestamp_encrypted` → `success:false`, `Can not parse json
     body`;
   - a missing member gets its type's zero value (`0`, `""`, empty list).
3. **Validate and clean** — only when `experiment` is empty or absent:
   the validation rules of §6 (the first failing rule rejects the request
   with its message), then the clean-up of §7.1.
4. **Normalise the frequency** — always, also for experiments (§7.2).
5. **Queue** the measurement in an in-memory buffer (100 messages) that is
   published, persistently, to the platform's message broker. The response
   is `success:true`, `New packet accepted into queue`.

Consequences for clients:

- `success:true` means *queued*, not *stored* or *shown on the map*. Later
  stages of the platform — not part of the ingress API — process the data
  and may filter it further, for example per `userid`.
- `network_id` is stored **as sent**. Unlike `/android/v2` and `/android/v3`,
  the server does not override it.
- `userid` and `useragent` are **not checked**: the server accepts a request
  without them. Filtering per installation depends on clients sending a
  `userid` (REQ-C-012).
- A request without receptions (`gateways` empty or absent) is accepted.
- When the message broker is unavailable the buffer fills and further
  requests wait until the client gives up — a timeout is a temporary error.
- The server logs every request body.

## 4. Request body — the measurement object

Column *Go type* is the type the server parses into; it decides which JSON
values are accepted (§3 step 2). Column *TM* states what Things Mapper sends:
**R** — always; **K** — when known (otherwise the member is omitted);
**—** — never. Things Mapper omits a member rather than sending `null`.

| Member | JSON type | Go type | Unit / format | TM | Notes |
|---|---|---|---|---|---|
| `network_id` | string | `string` | network id, FDS §3.3 and §10 below | K | Stored as sent |
| `app_id` | string | `string` | application id on the network server | R | |
| `dev_id` | string | `string` | device id on the network server | R | |
| `dev_eui` | string | `string` | EUI-64, 16 upper-case hex characters | K | |
| `time` | integer | `int64` | ns since 1970-01-01 UTC; for The Things Stack the top-level `received_at`, as TTN Mapper v3 takes it (`ObjectCopy.kt` line 185 at `be325ba`), for ChirpStack the event's `time` (FDS §3.2) | R | Must be a JSON integer. Not the time that decides the position (FDS-4.3) |
| `port` | integer | `uint8` | LoRaWAN FPort, 0–255 | K | Omitted for uplinks without FPort |
| `counter` | integer | `int64` | LoRaWAN FCnt | K | |
| `frequency` | integer | `uint64` | Hz | R | Must be an integer (a value in MHz such as `868.1` fails the request); normalised by the server (§7.2) |
| `modulation` | string | `string` | `LORA`, `FSK` or `LR_FHSS` | R | |
| `bandwidth` | integer | `uint64` | Hz | K | LoRa and LR-FHSS |
| `spreading_factor` | integer | `uint8` | 5–12 | K | LoRa |
| `bit_rate` | integer | `uint64` | bit/s | K | FSK |
| `coding_rate` | string | `string` | `4/5` form (FDS-5.5) | K | |
| `gateways` | array | `[]TtnMapperGateway` | one object per reception (§5) | R | Empty when the network names no gateway; the server accepts that (§3), and such an uplink is valid (REQ-F-044) |
| `latitude` | number | `float64` | WGS84 degrees | R | Things Mapper uploads geo-tagged measurements only (FDS-10.1), at the app's position or, for a node with GPS, the node's (FDS-4.6) |
| `longitude` | number | `float64` | WGS84 degrees | R | |
| `altitude` | number | `float64` | metres | K | |
| `accuracy_meters` | number | `float64` | metres, horizontal | K | Validated (§6 rule 2) |
| `satellites` | integer | `int32` | satellites used in the fix | K | Validated (§6 rule 1) |
| `hdop` | number | `float64` | horizontal dilution of precision | K | Validated (§6 rule 3) |
| `accuracy_source` | string | `string` | position source: `gps`, `fused`, `nmea`, `node` (the node's own GPS, FDS-4.6), `manual` (a fixed position, FDS-4.1), … | K | The original sent Android provider names (`gps`, `network`) |
| `experiment` | string | `string` | experiment name | K | Non-empty → no validation, no clean-up (§3 step 3); kept out of the main coverage map |
| `userid` | string | `string` | installation id: UUID v4, lower case, 36 characters (FDS §3.8) | R | The session's installation id — the condition of the TTN Mapper author's permission (REQ-C-012) |
| `useragent` | string | `string` | `ThingsMapper/<version> (<platform>; <os>)` | R | Format subject to OP-1. The original sent `Android<release> App<versionCode>:<versionName>` |

Things Mapper does not send speed, bearing, position age or local flags;
the contract has no members for them. The server type also has the legacy
members `network_type` and `network_address` — disabled in `ingress-api`
`4e93ff6`, optional strings again since `ttnmapper-services`. The
`/android/v4` handler does not read them, and Things Mapper does not send
them: `network_id` replaces them. Because they are typed now, a value
other than a string in either would fail the whole request (§3 step 2).

## 5. Gateway object (one reception)

| Member | JSON type | Go type | Unit / format | TM | Notes |
|---|---|---|---|---|---|
| `gtw_id` | string | `string` | gateway id on its network; `eui-` + lower-case EUI when the network has no other id | R | |
| `gtw_eui` | string | `string` | EUI-64, 16 upper-case hex characters | K | |
| `network_id` | string | `string` | network that received the uplink (FDS §3.3; differs from the measurement's for Packet Broker receptions) | K | |
| `antenna_index` | integer | `uint8` | 0–255 | K | |
| `time` | integer | `int64` | gateway receive time, ns since epoch UTC | K | |
| `timestamp` | integer | `uint32` | concentrator counter, µs, 0–4294967295 | K | |
| `fine_timestamp` | integer | `uint64` | ns | K | |
| `fine_timestamp_encrypted` | string | `[]byte` | standard base64 with padding, as delivered by the network server | K | Invalid base64 fails the whole request |
| `encrypted_fine_timestamp_key_id` | string | `string` | | K | |
| `channel` | integer | `uint32` | concentrator channel index | K | |
| `rssi` | number | `float32` | dBm (channel RSSI) | K | |
| `signal_rssi` | number | `float32` | dBm | K | |
| `snr` | number | `float32` | dB | K | |
| `latitude` | number | `float64` | WGS84 degrees, gateway location | K | |
| `longitude` | number | `float64` | WGS84 degrees | K | |
| `altitude` | integer | `int32` | metres | K | **Must be an integer** — Things Mapper rounds; a fraction fails the whole request |
| `location_accuracy` | integer | `int32` | metres | K | **Must be an integer** — Things Mapper rounds |
| `location_source` | string | `string` | `gps`, `config`, `registry`, `ip_geolocation`, `unknown`, … as delivered | K | |
| `description` | string | `string` | gateway description | K | |
| `name` | string | `string` | gateway name | — | Known to the server since `ttnmapper-services`; not sent, like in the original app |
| `attributes` | object | `map[string]interface{}` | free-form | — | Known to the server; not sent |

The server does not validate receptions.

## 6. Validation rules (server behaviour)

Applied only to measurements **without** an `experiment` name, in this
order. The first rule that matches rejects the request: HTTP 200 with
`success:false` and the message shown. A value of exactly `0` counts as
*not set* for rules 1–3, so those rules are skipped when the member is
absent.

| # | Rejected when | Message |
|---|---|---|
| 1 | `satellites` is set and < 4 | `less than 4 satellites` |
| 2 | `accuracy_meters` is set and > 15 | `accuracy too low` |
| 3 | `hdop` is set and > 5 | `hdop is too high` |
| 4 | `latitude` is absent or 0 | `latitude not set` |
| 5 | `latitude` ≥ 89 or ≤ −89 | `latitude out of range` |
| 6 | `longitude` is absent or 0 | `longitude not set` |
| 7 | `longitude` ≥ 180 or ≤ −180 | `longitude out of range` |
| 8 | −1 < `latitude` < 1 and −1 < `longitude` < 1 | `not accepting coordinates on null island` |
| 9 | `latitude` = `longitude` = 24.35 | `Dragino LGT-92 fallback location` |
| 10 | `latitude` = `longitude` | `lat=lon very unlikely. Normally Dragino LGT-92` |
| 11 | `latitude` = −39.096433 and `longitude` = −27.514306 | `invalid point in south atlantic` |

Notes:

- Rule 2 accepts 15 m exactly; the comment in the server code says 10 m.
  Things Mapper's local accuracy warning (default 10 m, FDS-12.2) is
  stricter than the server and only informs the user; what is withheld from
  upload follows the server's 15 m (obligation 9).
- The server code also has the checks `latitude is exactly zero` and
  `longitude is exactly zero`; they cannot trigger because rules 4 and 6
  come first.

## 7. Clean-up (server behaviour)

### 7.1 Measurement clean-up (non-experiment only)

| Step | Effect |
|---|---|
| Altitude overflow | An `altitude` between 64536 and 65536 (exclusive) is taken as a 16-bit overflow and has 65536 subtracted: 65500 → −36 |
| Coordinates | Null-island and out-of-range coordinates would be zeroed — no effect in practice, because §6 has already rejected them |

### 7.2 Frequency normalisation (always)

1. A value below 1000 is taken as MHz and multiplied by 1 000 000.
2. A value above 1 000 000 000 is divided by 1 000 000.
3. The result is rounded to the nearest kHz: 868099976 → 868100000.

Because `frequency` must be a JSON integer (§4), step 1 helps only whole
MHz values. Things Mapper always sends Hz (REQ-F-047).

### 7.3 What reaches the queue (always)

The server does not pass on the request but writes the measurement anew
(`TtnMapperUplinkMessage` in `types/ttnmapper_message.go` at `4e93ff6`; seen
in the queue on 2026-12-24, TC-UP-15):

- Nearly all members are marked `omitempty`, so a member with the value `0`
  or an empty text is left out. Behind the queue nobody can tell `counter`
  0, or a gateway at longitude 0, from a member that was never sent.
- Every gateway gets `attributes: null`, because that member is not marked
  so.
- Members that the server does not know are gone (§3 step 2).

Apart from this and from §7.1 and §7.2 all values arrive as they were sent.
Things Mapper sends a `0` all the same: it is the correct value, and leaving
it out would make no difference to the server.

## 8. Response

The handler never sets an HTTP status, so every response it produces is
**HTTP 200** with `Content-Type: application/json`:

```json
{"success": true, "message": "New packet accepted into queue"}
```

| `success` | `message` | Cause |
|---|---|---|
| `true` | `New packet accepted into queue` | Accepted and queued (§3 step 5) |
| `false` | `Can not read POST body` | Body unreadable (§3 step 1) |
| `false` | `Can not parse json body` | Not JSON, or a value that does not fit its type (§3 step 2) |
| `false` | one of the messages of §6 | Validation rule (non-experiment only) |

Other responses come from outside the handler: `404` or `405` for a wrong
path or method, `500` when the server recovers from a crash, and any status
a proxy or load balancer in front of the server may return (`429`, `502`,
`503`, `504`), as well as timeouts and connection errors. A web server in
front may also answer a path it does not route with `200` and an HTML page;
the client treats that as an *unexpected answer* (§9 obligation 5).

## 9. Client obligations (Things Mapper)

| # | Obligation | Where |
|---|---|---|
| 1 | Send one measurement per request, only geo-tagged measurements with upload consent, an enabled *contribute* switch and, for ChirpStack, a network name (§10). Switching one of them off discards what still waits | FDS-10.1 |
| 2 | Always send `userid` (the session's installation id, never empty) and `useragent` | REQ-C-012, FDS §3.8 |
| 3 | Send integers for every member with an integer Go type, within its range: `time`, `port`, `counter`, `frequency`, `bandwidth`, `spreading_factor`, `bit_rate`, `satellites`, and in receptions `antenna_index`, `time`, `timestamp`, `fine_timestamp`, `channel`, `altitude`, `location_accuracy` | §4, §5 |
| 4 | Omit unknown values instead of sending `null` or `0`; never send NaN or infinite numbers | FDS §3.4 |
| 5 | Map responses: HTTP 2xx with a JSON body and `success:true` → *done*; `success:false` → *rejected*, message kept and shown, not retried; any other 2xx body and every `3xx` → *unexpected answer* (redirects are not followed): retry, counted like *endpoint not found* (FDS-10.2, REQ-F-174); timeout, connection error, `5xx` or `429` → *no answer*: retry with backoff, obeying `Retry-After`; `404`, `405` or `410` → *endpoint not found*, `401` or `403` → *access refused* (the handler sends neither; a proxy in front may): retry, and after three in a row, in any mix with unexpected answers, the target pauses and is probed (FDS-10.2, REQ-F-172); other `4xx` → *rejected* | FDS-10.2 |
| 6 | At most 2 requests in flight per installation; retry schedule 5 s, 30 s, 2 min, 10 min, 30 min, 1 h, then hourly, up to 24 h; while the server gives no answer at all, only the oldest item is tried, and after 24 h the target pauses (REQ-F-172). Only time in which sending is possible counts for both. When the user stops the session, what still waits is discarded, not sent later (REQ-F-082); a paused target is probed with the first item of a session and at most once every 24 h | FDS-10.2 |
| 7 | Send no demo, replayed or simulated data: the app contains none, automated tests upload to a stub server only, and a trial on the real server carries an `experiment` name, so it stays out of the main coverage map | REQ-C-015, REQ-F-046 |
| 8 | Before each release, compare the pinned server commit with the current one; update this document, the upload check and the tests when the handler, the types or the validator changed | §11 |
| 9 | Check every non-experiment measurement against the rules of §6 before sending, in the server's order, and do not send one that fails: it is *withheld* on the device with the rule and value. A `success:false` is then an anomaly that points to a changed server (obligation 8) | FDS-10.5, REQ-F-089 |

## 10. Network id

| Network | `network_id` of the measurement | `network_id` of a reception |
|---|---|---|
| The Things Stack v3 | `NS_TTS_V3://{tenant}@{net_id}` (FDS §3.3) | As the measurement, or the forwarding network for Packet Broker receptions (FDS §3.3) |
| ChirpStack v4 | `NS_CHIRP://{network name}`, the name from the profile (REQ-F-024) | As the measurement |

**ChirpStack v4** (settled 2026-12-22, OP-2). ttnmapper.org's own ChirpStack
integrations, `/chirp/v3` and `/chirp/v4`, store `NS_CHIRP://` + a network
name that the network operator chooses and sends in the HTTP header
`TTNMAPPERORG-NETWORK`
(`internal/ingressapi/chirpstack_v3/chirp_handlers.go` and
`chirpstack_v4/chirp_handler_v4.go` at `27fd73d`; the version 4 code notes
that a UUID and NetID based id may follow). The server requires only that
the name is not empty (`ValidateChirpNetworkAddress` in
`internal/ingressapi/utils/data_validator.go`); it has no list of names.
Gateways and devices are stored per network id, so an upload from Things
Mapper and an upload from the network's own integration end up in the same
network only when both use the **same** name.

Things Mapper therefore sends `NS_CHIRP://{network name}` with the *network
name* of the profile. The user fills it in; the hint says to use the name
the network already has at ttnmapper.org, if it has one. There is no default
from the MQTT host: `192.168.1.10` would put unrelated networks together,
and an internal address would be published. Without a name `network_id` is
absent and the profile cannot contribute to ttnmapper.org. TTN Mapper v3 is
no example here: it reads only ChirpStack version 3 messages and sets no
network id for them (`ObjectCopy.kt`, `ChirpStackUplinkToTtnMapperUplink`,
at `be325ba`).

## 11. Versioning and change control

- **Pinned server version:** `ttnmapper-services` `27fd73d` (2026-11-08),
  directory `internal/ingressapi`. Until revision 0.3 this document was
  pinned to ingress-api `4e93ff6` (2024-01-31), from which that code was
  imported; the comparison of 2026-12-20 is summarised in §1. Checks
  against a newer commit are recorded in the revision table.
- **Contract changes** only in agreement with the TTN Mapper maintainer
  (REQ-C-002, OP-1); this document is offered to the maintainer for review.
- **Tests:** golden payloads (TC-UP-01), equality with TTN Mapper v3
  payloads (TC-UP-02) and a conformance test against the ingress API itself
  (TC-UP-15). The conformance test builds the archived, MIT-licensed
  `ingress-api` at `4e93ff6`, because `ttnmapper-services` states no licence
  for the repository as a whole. That stays valid while the server at the
  pinned commit handles what Things Mapper sends in the same way, as §1
  records for `27fd73d`; when a later check finds a difference, TC-UP-15
  follows the pinned commit once its licence allows it. Its tool is
  `tools/ingress-conformance/conformance.py`. *Last run 2026-12-24:* the
  server accepted all 49 golden payloads and followed §6 and §7 in all other
  cases; of §8 the messages for *accepted* and *can not parse* were seen. It
  was `ingress-api`, not the code that serves ttnmapper.org now.
- **Risk:** the contract exists only as code and can change without notice
  (TDS-R-5), and the service itself may close: its maintainer is considering
  shutting it down (OP-1, R-16, TDS-R-15).

## 12. Example

Request (synthetic values):

```json
{
  "network_id": "NS_TTS_V3://ttn@000013",
  "app_id": "my-mapper-app",
  "dev_id": "mapper-01",
  "dev_eui": "70B3D57ED0000001",
  "time": 1766170800123456789,
  "port": 1,
  "counter": 4711,
  "frequency": 867100000,
  "modulation": "LORA",
  "bandwidth": 125000,
  "spreading_factor": 7,
  "coding_rate": "4/5",
  "gateways": [
    {
      "network_id": "NS_TTS_V3://ttn@000013",
      "gtw_id": "eui-0016c001ff000001",
      "gtw_eui": "0016C001FF000001",
      "antenna_index": 0,
      "time": 1766170800120000000,
      "timestamp": 2840124011,
      "channel": 3,
      "rssi": -97,
      "snr": 6.25,
      "latitude": 52.0907,
      "longitude": 5.1214,
      "altitude": 12,
      "location_source": "registry"
    }
  ],
  "latitude": 52.0861,
  "longitude": 5.1187,
  "altitude": 4.2,
  "accuracy_meters": 3.8,
  "satellites": 11,
  "hdop": 0.9,
  "accuracy_source": "gps",
  "userid": "3f2504e0-4f89-41d3-9a0c-0305e82c3301",
  "useragent": "ThingsMapper/0.3.0 (android; Android 15)"
}
```

Responses:

```json
{"success": true, "message": "New packet accepted into queue"}
```

```json
{"success": false, "message": "accuracy too low"}
```

## 13. Open questions for the TTN Mapper maintainer

Sent with the message of OP-1:

1. Is there a specification of `/android/v4`, or is the ingress API code
   (now in `ttnmapper-services`) the reference? Is this document a correct
   description?
2. *Settled 2026-12-22 (OP-2, §10): `NS_CHIRP://{network name}`, no answer
   needed.* Was: network id for ChirpStack v4.
3. User-Agent format (§4, OP-1).
4. Rate limits or size limits in front of the server (§2, §8).
5. Is `success:true` followed by further filtering that clients should know
   about, for example per `userid`?
6. Where is `/android/v4` served now? `integrations.ttnmapper.org` answered
   `404` on 2026-12-20 (EVAL-33) and serves the route again on 2026-12-24.
   Will it stay?
7. Under which licence is `ttnmapper-services` published? Only the MIT
   notice of the imported `ingress-api` code is in the repository (§11,
   TC-UP-15).
