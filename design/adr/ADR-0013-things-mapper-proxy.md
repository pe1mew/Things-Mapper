# ADR-0013 — Things Mapper proxy for network servers that are not built for it

Status: **Proposed** (maintainer's proposal and scope choices — self-hosted
only, uplinks only, ChirpStack and The Things Stack, its own repository —
2026-12-20; revised the same day: delivery through the proxy's own MQTT
server instead of Server-Sent Events, after the maintainer asked to
consider any MQTT broker; revised again: delivery over HTTPS, MQTT
optional, because the proxy shall be simple and self-contained; the ways
to deliver weighed for the live view (REQ-F-180); awaits the maintainer's
decision; OP-15) · Date: 2026-12-20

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
the implementation. After the built-in MQTT server was proposed, the
maintainer decided that MQTT to the app shall be optional and the proxy
simple and self-contained, preferred HTTPS that the app uses actively, and
asked for the pros and cons of both approaches (§ *HTTPS and MQTT
compared*).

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
- **The proxy is simple and self-contained** (maintainer, 2026-12-20): one
  process with one port, one protocol and one store, and no other component
  for the operator to install, secure and keep running.
- MQTT to the app is optional (maintainer, 2026-12-20): the proxy works
  fully without it.
- **The live view** (REQ-F-180, the RF engineer's use case): an uplink
  reaches the app one network trip after it reaches the proxy. The delay
  no longer moves the point — the app places it at its reception time
  (REQ-F-179) — but it decides when the point appears.
- The app reuses what it already has where it can — its HTTP client, its
  parsers and the profile code of REQ-F-006.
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
| **P3 Self-hosted proxy, delivery over HTTPS** | One small server per network, run by its operator; the network server posts to it, the app asks it for uplinks; works for every network server that can post; keeps uplinks while the phone is offline. One port, one protocol and one store for both sides; the app adds a request loop on its existing HTTP client and a cursor. A second product to build and maintain. **Proposed**, with long polling (D5). |
| P5 Self-hosted proxy that publishes to any MQTT broker | As P3 on the inbound side. The app reuses its MQTT link and parsers; the operator picks the broker or keeps the one already running; the broker queues uplinks for a persistent session (Mosquitto: 1000 per client by default). But the broker is an extra component to install, secure and keep running, a user and access rules per mapper must be set in each kind of broker (Mosquitto's dynamic security can be driven over MQTT, others differ), and a broker outage stops delivery. For ChirpStack the broker beside it already carries the same uplinks and for The Things Stack its own MQTT server does, so this adds little over direct MQTT (P1). Not self-contained. |
| P6 Self-hosted proxy with a built-in MQTT server | As P5 for the app — MQTT, the existing parsers, the profile code — without the extra component: the proxy embeds a broker library and is itself the MQTT server, as The Things Stack is. It creates the mappers' credentials, lets each see only its devices and queues for persistent sessions. Cost: the proxy carries a broker library and its settings (TLS, limits) — a second server inside the proxy. **Optional, later** (D5, open question 5). |
| P4 A proxy run by the project for everyone | Hosting costs, operation, availability expectations and responsibility for other people's device data — the burden that is ending TTN Mapper. Rejected. |

## HTTPS and MQTT compared

The proxy passes the same JSON either way; only the way to the app differs.
A server cannot start a connection to a phone, so with HTTPS the app asks
and the proxy answers.

| Aspect | HTTPS, the app asks (long polling) | MQTT, the proxy's built-in server (P6) |
|---|---|---|
| Proxy | One server, one port (443) and one TLS certificate for network servers and mappers; one store with one retention rule; an access check per request | A second server inside the proxy: a broker library, a second port (8883) and TLS set-up, hooks for authentication and topic access, session persistence and queue limits next to the store |
| App | A new link for the proxy sources: a request loop on the existing HTTP client (`net`), a cursor per binding, the backoff of the link state machine | Reuses `MqttLink`, but needs a stable client id per binding, a persistent session, QoS 1 and dedupe of redelivered messages (today: a random client id, clean session, QoS 0, TDS-6.1) |
| Operator | Opens port 443 only | Opens port 8883 as well; a second protocol to secure |
| Catch-up after a gap | Exact: the app asks from its cursor, as far as the retention reaches | The broker's queue per session; lost when the client id or session changes or the queue limit is hit; a message may arrive twice |
| Live delay | An uplink answers the held request at once | Immediate |
| Data while idle | A request and an empty answer every 30 s, under 1 kB together: roughly 100 kB per idle hour | A ping every 30 s: a few kB per hour |
| Networks | Port 443 passes almost everywhere, also on public Wi-Fi | Port 8883 is blocked on some networks; WebSocket on 443 would add another transport |
| iOS | Works with the HTTP client the iOS build already has (TDS-3.3) | Waits for MQTT on iOS (WP-4.1) |
| Tests | A stub HTTP server, on every target | An embedded broker or the Mosquitto container |
| Other tools | Anything that can make an HTTP request (curl, scripts) | MQTT tools (Node-RED, Home Assistant, MQTT Explorer) subscribe directly |

Ways to deliver over HTTPS:

| Variant | Assessment |
|---|---|
| Polling (`GET` every N seconds) | Simplest; a delay of up to N seconds and a request every N seconds while nothing happens. |
| **Long polling** | The proxy holds the request until an uplink arrives or the wait ends (30 s, below the 60 s read timeout common in reverse proxies); near real-time with plain requests and answers. **Proposed.** |
| Server-Sent Events | One open stream; real-time, but the app needs a stream client and reverse proxies may buffer streams. |
| WebSocket | One open, two-way connection on port 443; as fast as Server-Sent Events, but more protocol (upgrade, ping and pong) than uplinks need. Worth it only if downlinks come (D7). |
| HTTP/2 or HTTP/3 streams (gRPC server streaming, WebTransport) | As fast, but gRPC and protobuf with HTTP/2 end to end, or a young protocol. Rejected. |
| HTTP/2 server push | Not a message channel: it sends files along with an answer, and browsers dropped it. Not usable. |
| Push services (Firebase Cloud Messaging, Apple Push Notification service, UnifiedPush) | The only way for a server to start the contact with a phone; needs a push server and accounts (Google, Apple) or a distributor app (UnifiedPush); delivery is throttled and not guaranteed; meant to wake a sleeping app, which a running session is not. Not self-contained, not in the FOSS build. Rejected. |
| The proxy calls the phone | Impossible: a phone behind its carrier's address translation cannot be reached. |

How fast. Every way that keeps a connection open — long polling,
Server-Sent Events, WebSocket, and MQTT in each form (the built-in server
of P6, an external broker as in P5, MQTT over WebSocket on port 443) —
delivers an uplink one network trip after it reaches the proxy; long
polling adds at most one round trip when an uplink arrives just after an
answer. The larger delays lie elsewhere and hit every way alike, direct
MQTT included: the network server's wait for copies from other gateways
and the phone's mobile radio waking from idle (up to about 1.3 s, at most
2.56 s on LTE; general LTE behaviour, not measured here). Since the app
places each uplink at its reception time (REQ-F-179), these delays decide
when a point appears, not where (FDS-4.3).

## Proposed decision

- **D1 — An optional, self-hosted proxy.** The project ships the proxy as
  software (a container image), not as a service: each network operator,
  or a community that runs a network, hosts its own. The project runs no
  public instance. The proxy does not parse uplinks: it reads only the
  device id (`end_device_ids.device_id`, The Things Stack) or EUI
  (`deviceInfo.devEui`, ChirpStack) to decide who may see an uplink, and
  passes the JSON on unchanged — so it needs none of the libraries in
  `lib/`. It is one component: one process with one HTTPS port for the
  network servers and the app (D2, D5) and one store.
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
  arrival; it keeps them at most 24 hours by default (configurable, at
  most 7 days) so that a mapper can catch up after a gap (D5), and nothing
  else. It never receives the phone's position.
- **D4 — Pairing like the maintainer's Balena gateways.** The operator adds
  a mapper with the proxy's command line (`thingsmapper-proxy mapper add`):
  a name and the devices it may see. The proxy creates a mapper token
  (stored hashed) and prints a QR code with a Things Mapper profile in the
  format of REQ-F-006, token included: the proxy's address, the devices and
  the type `tts_v3_proxy` or `chirpstack_v4_proxy`. The app imports it like
  any profile; the token goes to secure storage (REQ-NF-021). `mapper
  remove` revokes the token. No web admin in the first version.
- **D5 — Outbound to the app: HTTPS; MQTT optional.**
  - *HTTPS, always (P3, long polling).* The app asks
    `GET /v1/uplinks?after={cursor}&wait=30` with its mapper token as
    bearer token. The proxy answers at once with the uplinks newer than the
    cursor, oldest first and in pages, or holds the request until one
    arrives or the wait ends. Each item carries the network server's JSON
    unchanged, its source (`tts_v3`, `chirpstack_v4`) and its id; the answer
    names the next cursor. After a gap the app asks with its last cursor and
    receives what it missed, as far as the retention reaches (D3). Same port
    and certificate as the inbound side (D2); the app uses its existing HTTP
    client.
  - *MQTT, optional — not in the first version.* A separable part of the
    proxy, off by default; the proxy builds and runs without it. If it is
    added, the built-in server of P6 keeps the proxy self-contained: the
    mapper token is the MQTT password, topics
    `v1/tts/{application}/{device}/up` and
    `v1/chirpstack/{applicationId}/{devEui}/up`, persistent sessions with
    QoS 1. Whether and how is open question 5.
- **D6 — Every uplink gets its position from the track.** The app places
  every uplink, live or caught up after a gap, at its reception time on the
  GNSS track it keeps for the session (REQ-F-179, REQ-F-182, FDS-4.3), under
  the fix-age and accuracy rules of FDS-4; without a fitting fix it is
  stored without position. Late uplinks are drawn as such (REQ-F-181), so
  the live view stays live (REQ-F-180).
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
  between proxy and app — the profile code, the HTTPS endpoint and its
  payload, authentication, the cursor and retention rules, and the MQTT
  topics if D5's option is built — versioned in the path (`/v1/…`).
  Things-Mapper pins a released version of that contract in a consumer
  document (doc 10), as doc 09 does for ttnmapper.org, and the app says
  which contract versions it supports. The rules of this repository carry over: GPL-3.0-only
  unless the maintainer decides otherwise (open question 4), clean
  implementation (REQ-C-009), resource economy (REQ-NF-007).

## Consequences

If accepted:

- The maintainer creates the proxy repository; its requirements, design,
  tests, packaging and security policy live there, not here.
- 02: §4.2 changes (a self-hosted proxy, in its own repository, is the one
  server-side component; downlinks stay out); new requirements for the
  *proxy* profile, pairing and the catch-up; OP-15 closed.
- 03: a *proxy* profile in FDS-1 and the catch-up; late uplinks are already
  placed at their reception time (FDS-4.3, FDS-4.5).
- 04: importing the proxy's profile code (REQ-F-006); the proxy profile in
  SCR-07/08.
- 05: `source-tts-proxy` and `source-chirpstack-proxy` (ADR-0014) share the
  building block `proxy-client` — the long-polling loop on the `net` HTTP
  client, the cursor per binding, the backoff of the link state machine —
  and use the format libraries.
- 06: tests of the app against a stub proxy (a test HTTP server serving
  fixtures); the catch-up after a gap; a revoked token.
- 07: app-side work packages in phase 3 or later; doc 08 unchanged for the
  project (each operator pays for its own host).
- 09 stays the contract with ttnmapper.org; a new doc 10 pins the proxy
  contract.
- Security, in the proxy repository: the proxy is reachable from the
  internet. TLS with its own certificate; secrets only in its
  configuration; mapper tokens hashed; each mapper receives only its
  devices' uplinks; rate limits on both sides.
- Personal data: the operator who runs a proxy is responsible for the
  uplinks it keeps; the proxy keeps no phone positions and no data of
  devices that no mapper uses.

## Open questions

1. Long polling or Server-Sent Events for HTTPS delivery (D5)? Long
   polling is proposed: plain requests and answers, nothing streamed
   through reverse proxies. With positions taken at the reception time
   (REQ-F-179), the difference — at most one round trip, and rarely —
   moves no point; it only delays its appearance.
2. Retention: 24 hours enough for a day of mapping without mobile data, and
   a cap on the number of uplinks per mapper (D3)?
3. Protobuf for the ChirpStack HTTP integration from the start (D2)?
4. Licence of the proxy repository: GPL-3.0-only like the app, or
   AGPL-3.0-only, which obliges an operator who runs a changed proxy to
   offer its source to its users (D9)?
5. MQTT to the app (D5): add it later at all, and if so as the built-in
   server (P6: self-contained, but a second server inside the proxy) or by
   publishing to an external broker (P5: a simpler proxy, but not
   self-contained, and for ChirpStack little more than direct MQTT)? With
   MQTT, would WebSocket on port 443 be needed for networks that block
   8883?

## Links

[02 Requirements §4.2, REQ-F-002, REQ-F-003, REQ-F-176, REQ-F-179…182, OP-15](../02-requirements.md),
[03 FDS §3.2, FDS-1, FDS-4, FDS-8.6](../03-fds.md),
[09 Interface contract §10](../09-ttnmapper-v4-contract.md),
[ADR-0009](ADR-0009-shared-libraries.md),
[ADR-0011](ADR-0011-linking-without-typed-key.md),
[ADR-0012](ADR-0012-standalone-survey-tool.md),
[ADR-0014](ADR-0014-interfaces-as-modules.md).
