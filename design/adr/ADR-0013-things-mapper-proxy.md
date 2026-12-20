# ADR-0013 — Things Mapper proxy for network servers that are not built for it

Status: **Proposed** (maintainer's proposal and scope choices — self-hosted
only, uplinks only, ChirpStack and The Things Stack, its own repository —
2026-12-20; awaits the maintainer's decision; OP-15) · Date: 2026-12-20

## Context

Things Mapper reads uplinks over MQTT. On The Things Stack that is simple:
the MQTT server belongs to the network server and an application API key
is the MQTT password, so one pasted key links a profile (ADR-0011,
REQ-F-175). ChirpStack v4 is built differently, and not for this purpose:

- MQTT access belongs to the broker that runs beside ChirpStack (usually
  Mosquitto). ChirpStack issues no broker passwords, and its API keys open
  its API, not the broker.
- A key cannot tell what it belongs to: only an admin API key may list
  tenants, so a tenant key cannot find its own tenant.
- Per-application MQTT client certificates exist only where the operator
  has given ChirpStack a certificate authority, and requesting one needs a
  key that may change the application.
- Its API is gRPC; the web interface uses gRPC-web, and a REST interface
  exists only as a separate proxy project.

A second gap applies to every network server: the app receives an uplink
only while it is online. Uplinks that arrive while the phone has no mobile
data are lost, also where LoRaWAN coverage is good.

The maintainer proposed a **Things Mapper proxy**, in a repository of its
own with its contracts: the network server posts its uplinks to it, and
the app fetches them there. TTN Mapper itself works
the same way on the server side: its ingress takes the network servers'
integrations on separate endpoints (`/tts` for The Things Stack webhooks,
`/chirp/v3` and `/chirp/v4` for ChirpStack HTTP integrations, `/helium`)
next to the app's `/android/v4`.

## Findings

ChirpStack `chirpstack/chirpstack` at commit `fbdd5bf` (master, read
2026-12-20); `ttnmapper/ttnmapper-services` at `27fd73d` (the commit doc 09
pins).

| Item | Finding | Source |
|---|---|---|
| HTTP integration | ChirpStack posts every event to the configured URL with the query parameter `event` (`up`, `join`, `status` …), as JSON or protobuf (`Content-Type` `application/json` or `application/octet-stream`), with headers the operator configures | `chirpstack/src/integration/http.rs` lines 51–70 |
| Listing tenants | Only an admin API key may list tenants | `chirpstack/src/api/auth/validator.rs` (`ValidateTenantsAccess::validate_key`) |
| MQTT client certificates | With `[integration.mqtt.client] ca_cert` and `ca_key` set, `GenerateMqttIntegrationClientCertificate` returns a certificate (common name = application id), its key, the CA and an expiry; it needs update access to the application | `api/proto/api/application.proto` lines 421–423, 1026–1042; `chirpstack/src/api/application.rs` lines 1796–1828; `chirpstack/src/cmd/configfile.rs` lines 575–592 |
| API transport | The web interface talks gRPC-web; REST is the separate project `chirpstack/chirpstack-rest-api` | `ui/package.json` line 18 |
| Web interface addresses | Hash routes `/#/tenants/{tenant}/applications/{application}/devices/{devEUI}` | `ui/src/history.ts`; `ui/src/views/tenants/TenantLoader.tsx` line 76; `ui/src/views/applications/ApplicationLoader.tsx` line 62 |
| TTN Mapper's integration endpoints | Mounted separately: `/ttn`, `/tts`, `/android`, `/ios`, `/chirp/v3`, `/chirp/v4`, `/helium`. The Things Stack webhooks: `POST /tts/v3/uplink-message`. ChirpStack v4: `POST /chirp/v4/events?event=up`, JSON or protobuf, network name in the header `TTNMAPPERORG-NETWORK`, also `TTNMAPPERORG-USER` and `TTNMAPPERORG-EXPERIMENT` | `internal/ingressapi/routes.go`; `internal/ingressapi/tts/tts.go` line 20; `internal/ingressapi/chirpstack_v4/chirp_v4.go` line 17, `chirp_handler_v4.go` lines 36–129 |
| Position on the integration endpoints | `/chirp/v4` takes the position from the decoded payload (`Object`), so the device must report its own; the phone's position goes only through the app endpoint `/android/v4`, which Things Mapper uses for both network servers (doc 09) | `internal/ingressapi/chirpstack_v4/chirp_v4_utils.go` line 16 |
| Same JSON as MQTT | ChirpStack's HTTP integration serialises the same `UplinkEvent` as its MQTT integration; The Things Stack's webhooks post the same `ApplicationUp` as MQTT — so the app's adapters of FDS §3.2 parse what the proxy passes on | `chirpstack/src/integration/http.rs` lines 94–105 |

## Decision drivers

- Linking a ChirpStack device as simply as a The Things Stack device, with
  no broker credentials and no gRPC in the app.
- The network's operator decides which devices a mapper may see.
- The project runs no service: no hosting costs (doc 08 has none besides
  GitHub Pages), no responsibility for other people's device data
  (02 §4.2, ADR-0012).
- Resource economy (REQ-NF-007): only what a mapper needs is kept, and only
  briefly.
- One maintainer (R-4): a small server that does not parse uplinks.
- The app stays a standalone survey tool; release 1.0 does not wait for
  this (ADR-0012).

## Options

| Option | Assessment |
|---|---|
| P1 Direct MQTT only, with paste helpers | Works today (REQ-F-003, REQ-F-176); needs broker credentials from the operator; no buffer. |
| P2 ChirpStack API in the app | Application names, device lists and, where configured, client certificates; needs gRPC-web and protobuf in the app, a key that may change the application, and certificate renewal. |
| **P3 Self-hosted Things Mapper proxy** | One small server per network, run by its operator; the network server posts to it, the app fetches from it; works for every network server that can post; buffers uplinks while the phone is offline. A second product to build and maintain. **Proposed.** |
| P4 A proxy run by the project for everyone | Hosting costs, operation, availability expectations and responsibility for other people's device data — the burden that is ending TTN Mapper. Rejected. |

## Proposed decision

- **D1 — An optional, self-hosted proxy.** The project ships the proxy as
  software (a container image), not as a service: each network operator,
  or a community that runs a network, hosts its own. The project runs no
  public instance. The proxy does not parse uplinks: it reads only the
  device id (`end_device_ids.device_id`, The Things Stack) or EUI
  (`deviceInfo.devEui`, ChirpStack) to decide who may see an uplink, and
  passes the JSON on unchanged — so it needs none of the libraries in
  `lib/`.
- **D2 — Inbound: the network servers' own integrations, on TTN Mapper's
  paths,** so that an operator who knows TTN Mapper's integrations sets up
  the same one with another host:
  - ChirpStack v4 HTTP integration: `POST /chirp/v4/events?event=up`,
    JSON (protobuf later if needed);
  - The Things Stack webhooks: `POST /tts/v3/uplink-message`;
  - each integration authenticates with a secret header that the operator
    sets in the network server and in the proxy's configuration (compared
    in constant time); other events are answered `200` and dropped.
- **D3 — Keep only what mappers need.** The proxy keeps the uplinks of
  devices that are assigned to at least one mapper and drops all others on
  arrival; it keeps them 24 hours by default (configurable, at most 7
  days) and nothing else. It never receives the phone's position.
- **D4 — Pairing like the maintainer's Balena gateways.** The operator adds
  a mapper with the proxy's command line (`thingsmapper-proxy mapper add`):
  a name and the devices it may see. The proxy prints a QR code with the
  proxy's address and a mapper token; the app scans it and creates a
  *proxy* profile (the token in secure storage, REQ-NF-021). Tokens are
  stored hashed, can be revoked, and see only their devices. No web admin
  in the first version.
- **D5 — Outbound to the app: HTTPS only.** Live delivery as Server-Sent
  Events; each event carries the network server's uplink JSON unchanged,
  with its source (`tts_v3`, `chirpstack_v4`), so that the app parses it
  with the adapters it already has. The event id is a cursor: after a gap
  the app reconnects with `Last-Event-ID` and receives what it missed, as
  far as the retention reaches.
- **D6 — Late uplinks get their position from the track.** An uplink that
  reaches the app after a gap is placed with the GNSS track the app
  recorded at the uplink's receive time, under the fix-age and accuracy
  rules of FDS-4; without a fitting fix it is stored without position, as
  today.
- **D7 — Uplinks only.** The first version passes no downlinks: they stay
  out of scope (02 §4.2) until there is a concrete mapping use, and the
  proxy needs no write access to the network server.
- **D8 — After release 1.0.** Direct MQTT stays for both network servers
  (REQ-F-002, REQ-F-003). The proxy and the *proxy* profile are planned
  when this ADR is accepted, not before release 1.0.
- **D9 — Its own repository, which owns the contract.** The proxy lives in
  a repository of its own (proposed name `Things-Mapper-proxy`), with its
  own design documents, releases, issues and security policy; its users
  are network operators, not mappers. That repository owns the contract
  between proxy and app — the pairing code, the delivery stream, errors,
  authentication — versioned in the path (`/v1/…`). Things-Mapper pins a
  released version of that contract in a consumer document (doc 10), as
  doc 09 does for ttnmapper.org, and the app says which contract versions
  it supports. The rules of this repository carry over: GPL-3.0-only
  unless the maintainer decides otherwise (open question 4), clean
  implementation (REQ-C-009), resource economy (REQ-NF-007).

## Consequences

If accepted:

- The maintainer creates the proxy repository; its requirements, design,
  tests, packaging and security policy live there, not here.
- 02: §4.2 changes (a self-hosted proxy, in its own repository, is the one
  server-side component; downlinks stay out); new requirements for the
  *proxy* profile, pairing and the catch-up; OP-15 closed.
- 03: a *proxy* profile in FDS-1, the catch-up and the positioning of late
  uplinks in FDS-4/FDS-5.
- 04: scanning the pairing code; the proxy profile in SCR-07/08.
- 05: the SSE client and pairing in `net`, the proxy profile adapter.
- 06: tests of the app against a stub of the contract; the catch-up;
  a revoked token.
- 07: app-side work packages in phase 3 or later; doc 08 unchanged for the
  project (each operator pays for its own host).
- 09 stays the contract with ttnmapper.org; a new doc 10 pins the proxy
  contract.
- Security, in the proxy repository: the proxy is reachable from the
  internet. TLS through a reverse proxy or its own certificate; secrets
  only in its configuration; tokens hashed; rate limits on both sides.
- Personal data: the operator who runs a proxy is responsible for the
  uplinks it keeps; the proxy keeps no phone positions and no data of
  devices that no mapper uses.

## Open questions

1. Server-Sent Events or WebSocket for live delivery (D5)?
2. Default retention: 24 hours enough for a day of mapping without mobile
   data (D3)?
3. Protobuf for the ChirpStack HTTP integration from the start (D2)?
4. Licence of the proxy repository: GPL-3.0-only like the app, or
   AGPL-3.0-only, which obliges an operator who runs a changed proxy to
   offer its source to its users (D9)?

## Links

[02 Requirements §4.2, REQ-F-002, REQ-F-003, REQ-F-176, OP-15](../02-requirements.md),
[03 FDS §3.2, FDS-1, FDS-4](../03-fds.md),
[09 Interface contract §10](../09-ttnmapper-v4-contract.md),
[ADR-0009](ADR-0009-shared-libraries.md),
[ADR-0011](ADR-0011-linking-without-typed-key.md),
[ADR-0012](ADR-0012-standalone-survey-tool.md).
