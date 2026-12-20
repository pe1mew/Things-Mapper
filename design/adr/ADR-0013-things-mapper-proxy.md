# ADR-0013 — Things Mapper proxy for network servers that are not built for it

Status: **Proposed** (maintainer's proposal and scope choices — self-hosted
only, uplinks only, ChirpStack and The Things Stack, its own repository —
2026-12-20; revised the same day: delivery through the proxy's own MQTT
server instead of Server-Sent Events, after the maintainer asked to
consider any MQTT broker; awaits the maintainer's decision; OP-15) · Date:
2026-12-20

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

The maintainer then asked to consider letting the proxy send the data to
any MQTT broker, because the app already speaks MQTT and would stay
simpler — and noted that a broker as an extra component may complicate
the implementation.

## Findings

ChirpStack `chirpstack/chirpstack` at commit `fbdd5bf` (master, read
2026-12-20); `ttnmapper/ttnmapper-services` at `27fd73d` (the commit doc 09
pins); Eclipse Mosquitto at tag `v2.0.22`; Moquette at `f605d75`, HiveMQ
Community Edition at `1d21583` and Mochi MQTT at `5b7f94b` (default
branches, read 2026-12-20).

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
| MQTT persistent session | With *Clean Session* set to 0 the server keeps a disconnected client's session and the QoS 1 and 2 messages for its subscriptions, and delivers them when the client reconnects | OASIS MQTT 3.1.1, §3.1.2.4 |
| Broker queue limit | Mosquitto holds at most `max_queued_messages` QoS 1 or 2 messages per client beyond those in flight, 1000 by default | Mosquitto `man/mosquitto.conf.5.xml` line 676 |
| Broker users and access rules | Mosquitto's dynamic security plugin takes JSON commands on `$CONTROL/dynamic-security/v1`; roles carry the access rules and apply to clients or groups. Other brokers manage users differently | Mosquitto `plugins/dynamic-security/README.md` lines 1–27 |
| Embeddable MQTT brokers | Moquette (Java, Apache-2.0) and HiveMQ Community Edition (Java, Apache-2.0, artifact `hivemq-community-edition-embedded`) run inside another program; so does Mochi MQTT (Go, MIT) | Moquette `README.md` line 26; HiveMQ CE `README.adoc` lines 9, 131; Mochi MQTT `README.md` line 20 |

## Decision drivers

- Linking a ChirpStack device as simply as a The Things Stack device, with
  nothing typed by hand and no gRPC in the app.
- The app reuses what it already has — its MQTT link, its parsers and the
  profile code of REQ-F-006 — rather than a second transport (maintainer,
  2026-12-20).
- No extra component beside the proxy for the operator to install, secure
  and keep running (maintainer, 2026-12-20).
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
| P3 Self-hosted proxy, delivery over HTTPS (Server-Sent Events) | One small server per network, run by its operator; the network server posts to it, the app fetches from it; works for every network server that can post; buffers uplinks while the phone is offline. One component, but the app needs a second transport (an SSE client), its own pairing protocol and a catch-up cursor next to MQTT. A second product to build and maintain. |
| P5 Self-hosted proxy that publishes to any MQTT broker | As P3 on the inbound side. The app reuses its MQTT link and parsers; the operator picks the broker or keeps the one already running; the broker queues uplinks for a persistent session (Mosquitto: 1000 per client by default). But the broker is an extra component to install, secure and keep running, a user and access rules per mapper must be set in each kind of broker (Mosquitto's dynamic security can be driven over MQTT, others differ), and a broker outage stops delivery. |
| **P6 Self-hosted proxy with a built-in MQTT server** | As P5 for the app — MQTT, the existing parsers, the profile code — without the extra component: the proxy embeds a broker library and is itself the MQTT server, as The Things Stack is. It creates the mappers' credentials, lets each see only its devices and queues for persistent sessions. Cost: the proxy carries a broker library and its settings (TLS, limits). **Proposed.** |
| P4 A proxy run by the project for everyone | Hosting costs, operation, availability expectations and responsibility for other people's device data — the burden that is ending TTN Mapper. Rejected. |

## Proposed decision

- **D1 — An optional, self-hosted proxy.** The project ships the proxy as
  software (a container image), not as a service: each network operator,
  or a community that runs a network, hosts its own. The project runs no
  public instance. The proxy does not parse uplinks: it reads only the
  device id (`end_device_ids.device_id`, The Things Stack) or EUI
  (`deviceInfo.devEui`, ChirpStack) to decide who may see an uplink, and
  passes the JSON on unchanged — so it needs none of the libraries in
  `lib/`. It is one component: it is also the MQTT server the app
  connects to (D5).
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
  arrival; it holds them only in the queues of mappers that are offline
  (D5), at most 24 hours by default (configurable, at most 7 days), and
  nothing else. It never receives the phone's position.
- **D4 — Pairing like the maintainer's Balena gateways.** The operator adds
  a mapper with the proxy's command line (`thingsmapper-proxy mapper add`):
  a name and the devices it may see. The proxy creates the mapper's MQTT
  user name and password (stored hashed) and prints a QR code with a
  Things Mapper profile in the format of REQ-F-006, password included: the
  proxy's host and port, the user name, the devices and the type
  `tts_v3_proxy` or `chirpstack_v4_proxy`. The app imports it like any
  profile; the password goes to secure storage (REQ-NF-021). `mapper
  remove` deletes the credentials and ends the session. No web admin in the
  first version.
- **D5 — Outbound to the app: the proxy's own MQTT server (P6).** The
  proxy embeds an MQTT broker library (for example Moquette or HiveMQ
  Community Edition on the JVM, Mochi MQTT in Go) and listens with TLS on
  port 8883. It publishes each kept uplink unchanged — the network
  server's JSON — at QoS 1 on `v1/tts/{application}/{device}/up` or
  `v1/chirpstack/{applicationId}/{devEui}/up`; a mapper may subscribe only
  to the topics of its devices and may not publish. The app connects with
  a persistent session (*clean session* off) and QoS 1, so uplinks that
  arrive while the phone is offline wait in the proxy and come in on
  reconnect (MQTT 3.1.1 §3.1.2.4); the app parses them with the adapters it
  already has. Publishing to an external broker (P5) is not in the first
  version (open question 5).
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
  between proxy and app — the profile code, the topics and their payload,
  authentication and session rules — versioned in the topic root
  (`v1/…`). Things-Mapper pins a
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
- 04: importing the proxy's profile code (REQ-F-006); the proxy profile in
  SCR-07/08.
- 05: `source-tts-proxy` and `source-chirpstack-proxy` (ADR-0014) reuse
  `MqttLink` and the format libraries; TDS-6.1 adds a persistent session
  with QoS 1 for them; no `proxy-client` building block and no SSE client
  are needed.
- 06: tests of the app against a stub proxy (an embedded broker that
  publishes fixtures); the catch-up after a gap; revoked credentials.
- 07: app-side work packages in phase 3 or later; doc 08 unchanged for the
  project (each operator pays for its own host).
- 09 stays the contract with ttnmapper.org; a new doc 10 pins the proxy
  contract.
- Security, in the proxy repository: the proxy is reachable from the
  internet. TLS with its own certificate; secrets only in its
  configuration; mapper passwords hashed; each mapper reads only its
  devices' topics; rate limits on both sides.
- Personal data: the operator who runs a proxy is responsible for the
  uplinks it keeps; the proxy keeps no phone positions and no data of
  devices that no mapper uses.

## Open questions

1. MQTT over WebSocket on port 443 as well, for networks that block port
   8883 (D5)? The app's `MqttLink` would then need the WebSocket transport.
2. Queue limit per offline mapper: 24 hours enough for a day of mapping
   without mobile data, and a cap on the number of messages (D3)?
3. Protobuf for the ChirpStack HTTP integration from the start (D2)?
4. Licence of the proxy repository: GPL-3.0-only like the app, or
   AGPL-3.0-only, which obliges an operator who runs a changed proxy to
   offer its source to its users (D9)?
5. Should the proxy later also publish to an external broker that an
   operator already runs (P5), as an optional output next to its own
   server?

## Links

[02 Requirements §4.2, REQ-F-002, REQ-F-003, REQ-F-176, OP-15](../02-requirements.md),
[03 FDS §3.2, FDS-1, FDS-4](../03-fds.md),
[09 Interface contract §10](../09-ttnmapper-v4-contract.md),
[ADR-0009](ADR-0009-shared-libraries.md),
[ADR-0011](ADR-0011-linking-without-typed-key.md),
[ADR-0012](ADR-0012-standalone-survey-tool.md),
[ADR-0014](ADR-0014-interfaces-as-modules.md).
