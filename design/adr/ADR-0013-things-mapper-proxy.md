# ADR-0013 — Things Mapper proxy for network servers that are not built for it

Status: **Accepted** (maintainer decision, 2026-12-22; closes OP-15) · Date:
2026-12-20 (the maintainer's proposal and scope choices — self-hosted only,
uplinks only, ChirpStack and The Things Stack, its own repository; revised
the same day: delivery through the proxy's own MQTT server instead of
Server-Sent Events, after the maintainer asked to consider any MQTT broker;
revised again: delivery over HTTPS, MQTT optional, because the proxy shall
be simple and self-contained; the ways to deliver weighed for the live view
(REQ-F-180); 2026-12-21: transparent, with the least admin work — one
stream code in the integration's header and in the app; the operator
enters the stream codes to relay and everything else is dropped silently;
the app keeps its own devices from the stream; replaces the pairing of
mappers; 2026-12-22: as a security measure the proxy answers only messages
with an allowed stream code and gives no answer at all to any other).
Amended 2026-12-22 by the proxy repository's
[PX-ADR-0002](https://github.com/pe1mew/Things-Mapper-proxy/blob/main/design/adr/PX-ADR-0002-web-server-in-front.md):
a web server in front of the proxy ends TLS (D1, *Consequences*)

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

On 2026-12-21 the maintainer added how a stream is named and how the
proxy is run. The network server's webhook adds a header with a code
that identifies the stream (for example `97AAF8DDACC2AE47435A735CEF1D9`),
and the app uses the same code to name the stream it wants the proxy to
pass on. The proxy shall be as transparent as possible, so that its
operator has the least admin work. It filters on the full stream code
with an allow list and a deny list, as `lorawan-multiplexer-converter`
filters its traffic, but closed by default: everything is dropped
silently until the operator enters a stream code. A proxy that
generates stream codes, with a QR code that simplifies enrolling the
app, is a *maybe* for the proxy's FDS (D4). This replaces the pairing of
mappers with tokens of the earlier D4, and the per-mapper read keys
weighed the same day (open question 6).

## Findings

ChirpStack `chirpstack/chirpstack` at commit `fbdd5bf` (master, read
2026-12-20); `ttnmapper/ttnmapper-services` at `27fd73d` (the commit doc 09
pins); Eclipse Mosquitto at tag `v2.0.22`; Moquette at `f605d75`, HiveMQ
Community Edition at `1d21583` and Mochi MQTT at `5b7f94b` (default
branches, read 2026-12-20); `pe1mew/lorawan-multiplexer-converter` at
`8ca1ac0` (MIT, master, read 2026-12-21), the maintainer's fork of
`1rabbit/lorawan-multiplexer-converter`, which derives from ChirpStack's
packet multiplexer by Orne Brocaar.

| Item | Finding | Source |
|---|---|---|
| HTTP integration | ChirpStack posts every event to the configured URL with the query parameter `event` (`up`, `join`, `status` …), as JSON or protobuf (`Content-Type` `application/json` or `application/octet-stream`), with headers the operator configures | `chirpstack/src/integration/http.rs` lines 51–70 |
| The Things Stack webhook headers | A webhook sends the HTTP headers the operator sets for it; webhook templates may set headers too | `api/ttn/lorawan/v3/applicationserver_web.proto` lines 82–83 and 177–178 (lorawan-stack `8647e9f`, read 2026-12-21) |
| Integrations per application | A The Things Stack webhook is identified by its application and a webhook id; a ChirpStack HTTP integration belongs to one application. A stream code in the integration's header therefore names an application, never a device | lorawan-stack `api/ttn/lorawan/v3/applicationserver_web.proto` lines 31–36 (`8647e9f`); ChirpStack `api/proto/api/application.proto` lines 583–585 |
| Filtering in `lorawan-multiplexer-converter` | Allow and deny lists set directly on each output in a TOML file: deny wins, an empty allow list passes everything. Gateway ids, DevAddrs and JoinEUIs match as prefixes with a bit length (`0102030400000000/32`), input names exactly; an input without a name passes a deny list but not an allow list. Values may come from environment variables (`$ENV_VAR`) | `README.md` lines 21, 226–266; `src/filters.rs` lines 3–43, 128–155 |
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
- **One stream code** (maintainer, 2026-12-21): the code that the network
  server's webhook sends in a header identifies the stream, and the app
  names the stream it wants with the same code.
- **Transparent, with the least admin work** (maintainer, 2026-12-21):
  the proxy relays what it receives; the operator enters stream codes,
  not accounts — an allow list and a deny list as in
  `lorawan-multiplexer-converter`, but closed by default.
- **The live view** (REQ-F-180, the RF engineer's use case): an uplink
  reaches the app one network trip after it reaches the proxy. The delay
  no longer moves the point — the app places it at its reception time
  (REQ-F-179) — but it decides when the point appears.
- The app reuses what it already has where it can — its HTTP client, its
  parsers and the profile code of REQ-F-006.
- The network's operator decides what the proxy relays: by what the
  integration posts and by the proxy's filters.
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
| **P3 Self-hosted proxy, delivery over HTTPS** | One small server per network, run by its operator; the network server posts to it, the app asks it for uplinks; works for every network server that can post; keeps uplinks while the phone is offline. One port, one protocol and one store for both sides; the app adds a request loop on its existing HTTP client and a cursor. A second product to build and maintain. **Chosen**, with long polling (D5). |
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
| **Long polling** | The proxy holds the request until an uplink arrives or the wait ends (30 s, below the 60 s read timeout common in reverse proxies); near real-time with plain requests and answers. **Chosen** (D5). |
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

### Long polling over time

One request is always waiting at the proxy: an uplink answers it at once,
and the app asks again straight away. Times in seconds; the cursor is the
id of the last uplink the app has.

```mermaid
sequenceDiagram
    participant App as App (phone)
    participant P as Proxy
    participant NS as Network server
    App->>P: 0.0 s GET /v1/uplinks?after=41&wait=30
    Note over P: nothing newer than 41, the request is held
    NS->>P: 12.3 s POST uplink 42 with the stream code
    P-->>App: 12.3 s 200 [uplink 42], next=42
    App->>P: 12.4 s GET ?after=42&wait=30
    Note over App,P: 30 s without uplinks
    P-->>App: 42.4 s 200 [], next=42 (wait over)
    App->>P: 42.5 s GET ?after=42&wait=30
    Note over App: 50 s connection lost (tunnel)
    NS->>P: 50.0 s POST uplink 43
    NS->>P: 55.0 s POST uplink 44
    Note over P: 43 and 44 kept (retention, D3)
    App->>P: 61.0 s GET ?after=42&wait=30
    P-->>App: 61.1 s 200 [43, 44], next=44 (catch-up)
    App->>P: 61.2 s GET ?after=44&wait=30
```

- An uplink reaches the app one network trip after it reaches the proxy
  (12.3 s). One that arrives between an answer and the next request waits
  at most that round trip: the next request finds it at once.
- Without uplinks a request ends empty after 30 s (42.4 s) — under 1 kB
  per 30 s — and the app asks again; 30 s stays below the 60 s timeout
  common in reverse proxies.
- After a gap the cursor makes the catch-up exact (61.0 s), as far as the
  retention reaches (D3); the app places those uplinks at their reception
  time and draws them as late (D6, REQ-F-181).
- Every request carries the stream code in the header
  `Things-Mapper-Stream` (D4, D5), never in the URL.

## Decision

- **D1 — An optional, self-hosted proxy.** The project ships the proxy as
  software (a container image), not as a service: each network operator,
  or a community that runs a network, hosts its own. The project runs no
  public instance. It is one component: one process with one port for the
  network servers and the app (D2, D5) and one store. *Amended 2026-12-22
  (PX-ADR-0002; was: one HTTPS port):* the proxy speaks plain HTTP on its
  host, behind the operator's web server, which ends TLS. For the network
  servers and the app nothing changes: they use HTTPS. The proxy
  does not parse uplinks and passes the JSON on unchanged, so it needs none
  of the libraries in `lib/`. Its filter is on the stream code in the
  header alone (D2, D4), and it reads nothing from the uplinks
  (maintainer, 2026-12-21). A stream code names an application, since
  both network servers set up their integrations per application
  (§ Findings), so an app receives every uplink of its stream and keeps
  the devices of its profile itself, by DevEUI or device id — as it does
  on MQTT with the application wildcard (REQ-F-005, D5).
- **D2 — Inbound: the network servers' own integrations, on TTN Mapper's
  paths,** so that an operator who knows TTN Mapper's integrations sets up
  the same one with another host:
  - ChirpStack v4 HTTP integration: `POST /chirp/v4/events?event=up`,
    JSON (protobuf later if needed);
  - The Things Stack webhooks: `POST /tts/v3/uplink-message`;
  - each integration sends the header `Things-Mapper-Stream` with its
    stream code (D4), for example
    `Things-Mapper-Stream: 97AAF8DDACC2AE47435A735CEF1D9`;
  - *security measure* (maintainer, 2026-12-22): every message the proxy
    receives without a stream code is dropped silently, before anything
    else is done with it, and so is a message whose stream code is not
    allowed (D4). The proxy answers only a message with an allowed
    stream code, because any answer is information. *Dropped silently*
    means no answer at all: once it has read the header, the proxy closes
    the connection without sending a status, a header or a body; it
    does not read the body and stores nothing. It is the same for a
    missing, unknown or denied code. The sender sees a delivery that
    failed without an answer — the sign that the proxy or the
    integration does not work as intended. TLS has to be set up before
    the header can be read, so a sender can tell that a server listens,
    but nothing more. The proxy counts such messages instead of writing
    a log line for each. Events other than uplinks with an allowed
    stream code are answered `200` and not kept.
- **D3 — Keep only what mappers need.** The proxy keeps the uplinks that
  pass its filters (D4) and drops all others on arrival; it keeps them at
  most 24 hours by default (configurable, at most 7 days) so that a mapper
  can catch up after a gap (D5), and nothing else. It never receives the
  phone's position.
- **D4 — Transparent: one stream code, entered by the operator**
  (maintainer, 2026-12-21; replaces the pairing of mappers with tokens).
  The proxy relays what it receives and keeps no record of devices or
  mappers; its one list is the stream codes its operator entered. A
  *stream* is what one integration posts, usually one application, and is
  named by its stream code — a long random string like
  `97AAF8DDACC2AE47435A735CEF1D9`, set in the integration's header (D2) and
  in the app. The operator's whole work is to enter each stream code in the
  proxy's configuration file, to set it in the integration, and to give it
  with the proxy's address to the mappers. The app takes both as a *proxy*
  profile (type `tts_v3_proxy` or `chirpstack_v4_proxy`), pasted or from a
  profile QR code (REQ-F-006) that one mapper can show another from the
  app; the code goes to secure storage (REQ-NF-021). No accounts, no keys
  to issue, no web admin.

  The filter is on the full stream code, with an allow list and a deny
  list — the method of `lorawan-multiplexer-converter` (§ Findings) — with
  two differences the maintainer set: it is closed by default, and a code
  matches only in full, never by its beginning. What does not pass is
  dropped silently (D2, D5). The deny list sets single codes aside, for a
  while or for good, without taking them off the allow list. Values may
  come from environment variables; the proxy refuses to start with a
  configured code shorter than 16 characters.

  ```toml
  stream_code_allow = ["97AAF8DDACC2AE47435A735CEF1D9"]  # empty: nothing passes
  stream_code_deny  = []                                  # takes precedence
  ```

  | Stream code of a post or request | What happens |
  |---|---|
  | None, or in neither list | Dropped silently: no answer, nothing stored (D2; the default) |
  | In the allow list | Relayed |
  | In the deny list | Dropped silently: no answer, nothing stored — also when it is in the allow list |

  *Maybe, for the proxy's FDS* (maintainer, 2026-12-21): the proxy may
  generate stream codes — a command that creates a code, adds it to the
  allow list and prints it for the integration's header and as a QR code
  with the *proxy* profile, so that enrolling the app is one scan. Not
  part of this decision; the proxy's FDS decides (D9).
- **D5 — Outbound to the app: HTTPS; MQTT optional.**
  - *HTTPS, always (P3, long polling).* The app asks
    `GET /v1/uplinks?after={cursor}&wait=30` with the header
    `Things-Mapper-Stream` and the stream code — the same code the network
    server sends, so the app names the stream it wants passed on. The code
    never goes in the URL, which ends up in logs. A request without a
    stream code, or whose stream code is not allowed (D4), is dropped
    silently as in D2: the proxy closes the connection without an answer,
    and the app says that the proxy does not answer for its stream code.
    The answer holds every uplink of the stream; the app keeps those of its
    profile's devices, by DevEUI or device id, and drops the rest, as on
    MQTT (REQ-F-005). The app cannot limit the devices of an application: it
    shows which devices it hears and maps, and explains how to set up an
    application for mapping (REQ-F-183, REQ-NF-007). The proxy answers at
    once with the uplinks newer than the cursor, oldest first and in pages,
    or holds the request until one arrives or the wait ends. Each item
    carries the network server's JSON unchanged, its source (`tts_v3`,
    `chirpstack_v4`) and its id; the answer names the next cursor, and says
    when the proxy holds nothing for an allowed stream code
    (`seen: false`), so the app can say that no uplink has arrived for it
    — for example because the integration lacks the header. After a
    gap the app asks with its last cursor and receives what it missed, as
    far as the retention reaches (D3). Same port and certificate as the
    inbound side (D2); the app uses its existing HTTP client.
  - *MQTT, optional — not in the first version.* A separable part of the
    proxy, off by default; the proxy builds and runs without it. If it is
    added, the built-in server of P6 keeps the proxy self-contained: the
    stream code is the MQTT password, topics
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
  for phase 4 (WP-4.6), after release 1.0.
- **D9 — Its own repository, which owns the contract.** The proxy lives in
  a repository of its own,
  [`pe1mew/Things-Mapper-proxy`](https://github.com/pe1mew/Things-Mapper-proxy) (created
  2026-12-22), with its
  own design documents, releases, issues and security policy; its users
  are network operators, not mappers. That repository owns the contract
  between proxy and app — the profile code, the HTTPS endpoint and its
  payload, the stream code and its header, the answers, the cursor and
  retention rules, and the MQTT topics if D5's option is built —
  versioned in the path (`/v1/…`). Things-Mapper pins a released version
  of that contract in a consumer document (doc 10), as doc 09 does for
  ttnmapper.org, and the app says which contract versions it supports.
  Its licence is AGPL-3.0-only (maintainer, 2026-12-22; open question 4)
  and its identifiers carry the prefix `PX-`. Two rules of this
  repository carry over: clean implementation (REQ-C-009) and resource
  economy (REQ-NF-007).

## Consequences

- Done on acceptance (2026-12-22): 02 §4.2 (the proxy is the one
  server-side component; downlinks stay out), REQ-F-184 (proxy profile)
  and REQ-F-185 (catch-up), OP-15 closed; FDS-1.8 (proxy profile), FDS-3.6
  (proxy link and catch-up), §3.1 and §3.7 (profile types); SCR-07 and
  SCR-08; TDS `proxy-client` (TDS-3.26) and the sources TDS-3.18 and 3.19;
  TC-PR-18 and TC-IN-17…19; WP-4.6; doc 10 entered in the document list.
  Late uplinks are already placed at their reception time (FDS-4.3,
  FDS-4.5), and the device filter of the protocol adapters (TDS-4.4)
  applies to each item.
- The maintainer created the proxy repository on 2026-12-22,
  [`pe1mew/Things-Mapper-proxy`](https://github.com/pe1mew/Things-Mapper-proxy); its requirements, design,
  tests, packaging and security policy live there, not here. Its FDS
  carries stream codes generated by the proxy, with a QR code for the
  app, as a *may* (D4). Its released contract version 1 is the entry
  condition of WP-4.6, which writes doc 10.
- 09 stays the contract with ttnmapper.org; doc 10 will pin the proxy
  contract. Doc 08 is unchanged for the project: each operator pays for
  its own host.
- Security, in the proxy repository: the proxy is reachable from the
  internet through the web server in front of it, which ends TLS with its
  certificate (PX-ADR-0002; was: the proxy's own certificate). Secrets only
  in the proxy's configuration. Stream codes are long and random and handled like
  passwords: sent only in a header, never in a URL, and kept in the store
  only as a hash. Whoever knows an allowed stream code can read that
  stream and post into it. Closed by default, the proxy relays only the
  codes its operator entered; posts and requests with any other code, or
  none, are dropped unread and get no answer at all; rate limits on both
  sides.
- Personal data: the operator who runs a proxy is responsible for the
  uplinks it keeps; the proxy keeps no phone positions and nothing its
  filters refuse.

## Open questions

All are settled: 1 and 4 here; 2, 3, 5 and 6 in the proxy repository
(PX-OP-1…4 in its requirements, maintainer, 2026-12-22). Doc 10 records
what reaches the app.

1. *Settled on acceptance (2026-12-22): long polling, as D5 decides.*
   Was: long polling or Server-Sent Events for HTTPS delivery (D5)? Long
   polling was proposed: plain requests and answers, nothing streamed
   through reverse proxies. With positions taken at the reception time
   (REQ-F-179), the difference — at most one round trip, and rarely —
   moves no point; it only delays its appearance.
2. *Settled 2026-12-22 (PX-OP-1): 24 hours, and at most 50 000 uplinks per
   stream.* Was: retention: 24 hours enough for a day of mapping
   without mobile data, and a cap on the number of uplinks per stream (D3)?
3. *Settled 2026-12-22 (PX-OP-2): no, JSON only.* Was: protobuf
   for the ChirpStack HTTP integration from the start (D2)?
4. *Settled 2026-12-22 (maintainer): AGPL-3.0-only.* Was: licence of the
   proxy repository, GPL-3.0-only like the app, or AGPL-3.0-only, which
   obliges an operator who runs a changed proxy to offer its source to its
   users (D9)?
5. *Settled 2026-12-22 (PX-OP-3): not in version 1; looked at again when an
   operator asks for it.* Was: MQTT to the app (D5): add it later
   at all, and if so as the built-in server (P6: self-contained, but a second server inside the proxy) or by
   publishing to an external broker (P5: a simpler proxy, but not
   self-contained, and for ChirpStack little more than direct MQTT)? With
   MQTT, would WebSocket on port 443 be needed for networks that block
   8883?
6. *Settled 2026-12-22 (PX-OP-4): acceptable, no read keys.* Was:
   per-mapper read keys were weighed on 2026-12-21 and are not proposed:
   each mapper would be an entry for the operator to manage, against D4.
   With one stream code, whoever holds it can also post into the stream, and
   leaving out one mapper means a new stream code in the network server and
   in every other app. Acceptable for the networks the proxy is meant
   for, or add read keys later as an option?

## Links

[02 Requirements §4.2, REQ-F-002, REQ-F-003, REQ-F-176, REQ-F-179…185, OP-15](../02-requirements.md),
[03 FDS §3.2, FDS-1, FDS-3.6, FDS-4, FDS-8.6](../03-fds.md),
[07 WP-4.6](../07-implementation-plan.md),
[09 Interface contract §10](../09-ttnmapper-v4-contract.md),
[ADR-0009](ADR-0009-shared-libraries.md),
[ADR-0011](ADR-0011-linking-without-typed-key.md),
[ADR-0012](ADR-0012-standalone-survey-tool.md),
[ADR-0014](ADR-0014-interfaces-as-modules.md).
