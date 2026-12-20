# ADR-0011 — Linking a device without typing an API key

Status: **Proposed** (evaluation of OP-13; awaits the maintainer's
decision) · Date: 2026-12-20 (revised the same day: no aid from The Things
Industries is expected, so D2 and its questions are outside the critical
path)

## Context

To link a mapping device on The Things Stack, the user today enters the
cluster, the application id, the tenant, one or more device ids and an API
key of 98 characters (FDS-1.2). The walkthrough of the original app
(01 §9, EVAL-36) showed what that means on a phone: the key went into a
plain-text field, the keyboard changed it, and nothing noticed. REQ-F-170
and REQ-F-171 now protect the field, but the maintainer's verdict goes
further: "such a long password is terrible to submit by hand", a simple way
to import the settings is needed, and The Things Stack's account server
must be evaluated (OP-13).

Two existing decisions frame the options. REQ-F-009 excludes OAuth login
in an *embedded web view* — the original app logged in to TTN v2 that way
(EVAL-03) — but not OAuth in the system browser. REQ-F-006 keeps the secret
out of profile files and QR codes, so that a shared file or a photographed
screen does not leak it.

## Decision drivers

- No typing of long secrets; as few fields as possible.
- Least standing access: what Things Mapper keeps may read uplinks and no
  more; nothing stored that can manage the user's account.
- Works for The Things Network (community cloud), The Things Stack Cloud
  and private deployments, and for ChirpStack where it applies.
- No dependency that can block a release; the manual path always works.
- Resource economy (REQ-NF-007): no background calls, no token refreshing
  that serves no purpose.
- Platform rules: OAuth for native apps in the system browser (RFC 8252),
  secrets in secure storage (REQ-NF-021).

## Findings

The Things Stack source `TheThingsNetwork/lorawan-stack` at commit `8647e9f5aa`
(2026-12-17, branch `v3.38`), its OAuth library `openshift/osin` at
`0f4d38c6e53f`, the documentation on thethingsindustries.com (read
2026-12-20), and requests to the TTN clusters on 2026-12-20.

| Item | Finding | Source |
|---|---|---|
| Grant types | Authorization code, refresh token and password. No client credentials and no device authorization grant (RFC 8628). The documentation says the password grant should never be used. | `pkg/oauth/server.go` lines 85–100; docs *Adding OAuth clients* |
| PKCE | Supported by the library (`S256`, `plain`) and optional; The Things Stack does not require it for any client (`RequirePKCEForPublicClients` not set). The documentation does not mention it. | osin `authorize.go` lines 168–185; `pkg/oauth/server.go` |
| Client secret | Every client has one: the Identity Server generates a secret when none is given and stores it hashed. A public client without a secret cannot be registered the normal way. | `pkg/identityserver/client_registry.go` lines 109–120; `pkg/oauth/storage.go` lines 45–51 |
| Registration | A user may register a client when the server allows it; it stays *requested* ("admin approval required") until an administrator approves it. On The Things Network the network's administrators review it. | `client_registry.go` lines 86, 123; docs *Adding OAuth clients* |
| Redirect URIs | Scheme and host must match a registered URI; the path must be equal or a sub-path. A registered `http` loopback address matches any port (RFC 8252 §7.3). Several URIs per client are stored. | osin `urivalidate.go` lines 23–125; `storage.go` (`GetRedirectUri`) |
| Tokens | Authorization code valid 5 minutes, access token 1 hour; refresh tokens are replaced on every use. The rights are fixed by the client registration; the `scope` parameter is ignored. | `server.go` lines 86–100; docs *OAuth access tokens* |
| MQTT | The Application Server passes the MQTT password unchanged as a bearer token to the rights check, and the Identity Server accepts API keys *and* OAuth access tokens — so an access token works technically. The documentation names API keys only. | `pkg/applicationserver/io/mqtt/mqtt.go` lines 133–166; `pkg/identityserver/entity_access.go` lines 138–248; docs *MQTT* |
| API key by API | `POST /api/v3/applications/{application_id}/api-keys`; the caller needs `RIGHT_APPLICATION_SETTINGS_API_KEYS` and at least the rights it gives the key; an expiry is optional. | `api/ttn/lorawan/v3/application_services.proto` lines 112–117; `pkg/identityserver/application_access.go` (`createApplicationAPIKey`) |
| TTN host | OAuth for The Things Network runs on `eu1.cloud.thethings.network` only; its login page hands over to *The Things ID*. `nam1` and `au1` answer `404` for `/oauth/login`. | requests 2026-12-20 |
| Console | The console shows a new API key only once and gives the MQTT username as `{application id}@{tenant}`; the pages read describe no export of complete link settings. | docs *MQTT* |

## Options

| Option | Assessment |
|---|---|
| **O1** Manual entry only, with the protected secret field (REQ-F-170/171) | Works everywhere, no dependency. The user still copies the key from the console and fills five fields. |
| **O2** Manual entry with paste helpers | Pasting the console's MQTT username `app@tenant` fills application id and tenant; the cluster is a preset; the key is pasted from the console and checked (FDS-1.2); the connection test subscribes to all devices of the application and offers the device ids it sees. Works for every The Things Stack deployment, no dependency. Still a round trip to the console. |
| **O3** OAuth sign-in, then a narrow API key | *Sign in with The Things Network* in the system browser (authorization code with PKCE `S256`). The user picks application and devices from lists; Things Mapper creates an application API key with only `RIGHT_APPLICATION_TRAFFIC_READ`, stores it, and discards the OAuth tokens (no refresh-token grant). Nothing to type or copy; least standing access. Depends on the network's administrators approving a client whose secret cannot be kept secret in an open-source app; the consent screen asks for the right to manage API keys; private deployments need their own registration; every linking leaves a key in the user's application. |
| **O4** OAuth sign-in, access token as MQTT password | No key created, but relies on undocumented behaviour, needs a refresh and an MQTT reconnect every hour and keeps a refresh token with broad rights. Rejected. |
| **O5** OAuth in an embedded web view | Excluded by REQ-F-009 and RFC 8252: the app could read the user's password. Rejected. |
| **O6** Transfer a profile *with* its key between Things Mapper installations | Export file or on-screen QR code that includes the key by explicit choice; import shows the content before saving. Covers desktop → phone and phone → kiosk (USB file); the kiosk also keeps its provisioning file (FDS §3.7). A file or a photographed screen can leak the key; changes REQ-F-006. |

## Proposed decision

- **D1 — Paste helpers for every server (O2).** Part of the profile editor
  in WP-2.12 and the desktop editor in WP-2.11; no outside dependency.
  Manual entry with the protected secret field stays available everywhere.
- **D2 — *Sign in with The Things Network* (O3): deferred, outside the
  critical path.** It needs an OAuth client approved by the network's
  administrators, and no aid from The Things Industries is expected
  (maintainer, 2026-12-20). D2 is therefore planned in no work package,
  and no requirement, release or other decision waits for it; D1 and D3
  meet the need without it. It is recorded for completeness, so that it
  can be taken up if a client is ever approved. The design, for The
  Things Network (cluster `eu1`) and, where a client is registered, The
  Things Stack Cloud:
  - authorization code with PKCE `S256` in the system browser (Android
    Custom Tabs, iOS `ASWebAuthenticationSession`, the default browser on
    the desktop); redirect URIs: a reverse-domain custom scheme per edition
    (`nl.pe1mew.thingsmapper:/oauth`, `nl.pe1mew.thingsmapper.paid:/oauth`)
    on phones and `http://127.0.0.1/oauth` with a free port on the desktop;
  - rights requested: list the user's applications, read application
    information and devices, manage application API keys, read
    application traffic — the last two only to create the key;
  - after the user has chosen, one application API key with only
    `RIGHT_APPLICATION_TRAFFIC_READ`, named so that the user recognises it
    in the console (`Things Mapper – <profile name>`); then the OAuth tokens
    are discarded and no refresh token is requested;
  - not on the kiosk: there is no device authorization grant, so the kiosk
    uses its provisioning file or D3.
- **D3 — Profile transfer with the key by explicit choice (O6).** Export
  and QR code include the key only when the user ticks *Include key* after
  a brief warning; the import shows profile and source before saving; the
  installation id is never included (REQ-C-012). REQ-F-006 changes
  accordingly.
- **D4 — O4 and O5 are rejected.**

## Consequences

If accepted:

- REQ-F-006 is changed for D3 and new requirements cover D1; FDS-1.2,
  FDS-1.4, FDS-1.5, SCR-08, TDS (`ProfileFieldSpec` paste rules), test
  cases and WP-2.11/2.12 follow.
- D2 changes no document now. REQ-F-009 is clarified (OAuth in the system
  browser allowed) only when D2 is taken up; then D2 gets its own
  requirements, TDS part (`net`: OAuth client with PKCE, loopback receiver
  on the desktop) and work package.
- If D2 is ever taken up: the OAuth client secret ships in every build
  and is public in an open-source app. PKCE and fixed redirect URIs keep
  stolen authorization codes useless, but anyone can start a sign-in under
  Things Mapper's name, which the network's administrators would have to
  accept. Things Mapper keeps only an API key that can read uplinks;
  removing a profile cannot delete its key without a new sign-in, so the
  profile editor says so and names the key to delete in the console.
- OP-13 is closed when this ADR is accepted. The questions below stay
  open.

## Open questions for The Things Industries

Documented for completeness only. No answer is expected (maintainer,
2026-12-20), and nothing in this ADR or in the plan waits for one; they
matter only if D2 is ever taken up.

1. Will an OAuth client for an open-source native app (Android, iOS,
   desktop) be approved on The Things Network, knowing that its secret is
   public? Can it be a public client without a secret, with PKCE required?
2. Are a reverse-domain custom scheme and an `http` loopback redirect
   acceptable redirect URIs, and may one client carry both editions'
   schemes?
3. Is one client on `eu1` enough for all TTN users, and how do tenants of
   The Things Stack Cloud register one?
4. Is it acceptable that the client requests the right to manage
   application API keys, only to create one key with traffic-read rights?
5. Is a device authorization grant (RFC 8628) planned, for screens without
   a browser such as the kiosk?

## Links

[02 Requirements REQ-F-006, REQ-F-009, REQ-F-170, REQ-F-171, OP-13](../02-requirements.md),
[03 FDS FDS-1.2, FDS-1.4, FDS-1.5](../03-fds.md),
[04 GUI design SCR-08](../04-gui-design.md),
[01 Evaluation EVAL-03, EVAL-36](../01-evaluation.md),
[ADR-0006](ADR-0006-mqtt-client.md).
