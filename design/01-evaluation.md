# 01 — Evaluation of TTN Mapper Android v3

Status: **Draft**

| Rev | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-09-11 | R. Welling (with Claude) | First complete evaluation |
| 0.2 | 2026-12-19 | R. Welling (with Claude) | EVAL-32: installation id and the first-run experiment-name defect |
| 0.3 | 2026-12-20 | R. Welling (with Claude) | New §9 hands-on walkthrough of the GUI on a phone: method, navigation map, screens, earlier findings confirmed, new findings EVAL-33…EVAL-42 with the maintainer's verdicts; §1, §6 and §8 follow |
| 0.4 | 2026-12-22 | R. Welling (with Claude) | The ttnmapper.org coverage overlay is dropped (§6, EVAL-19; ADR-0012 D5) |
| 0.5 | 2026-12-22 | R. Welling (with Claude) | Design review of 2026-12-22 ([review](reviews/2026-12-22-design-review.md)): EVAL-03 (a profile file can carry the key by choice) and EVAL-22 (nothing is fetched from ttnmapper.org) follow later decisions |
| 0.6 | 2026-12-22 | R. Welling (with Claude) | § on what is new: GNSS on a serial port or USB, without gpsd |

Related: [02 Requirements](02-requirements.md) (uses the `EVAL-nn` findings as
rationale), [license.md](../license.md), [ADR-0001](adr/ADR-0001-license.md).

---

## 1. Scope and method

**Object of evaluation.** `ttnmapper-android-v3`, the third rewrite of the TTN
Mapper "Phone Surveyor" app by JP Meijers, at commit `be325ba`
(2024-10-25, `versionName 2024.10.25`, `versionCode 36`), included in this
repository as a git submodule. This is the version that is on Google Play
(listing updated 2025-03-30).

**Method.** Static review of the complete hand-written source (58 Kotlin
files, 5,487 lines), the Android resources, manifest and Gradle build, the
Room schema files, the unit and instrumentation tests, and the git history
(102 commits, 2018-12 → 2024-10). The generated The Things Stack API models
(425 files, 41,118 lines under `model/ttnV3/models/`) were inspected for
role and size only. The public ttnmapper.org documentation and the
`ingress-api` repository were consulted for the server-side contract. The
static review did not execute or profile the app; statements about runtime
behaviour in §5 are derived from the code and are marked as such where it
matters. §9 adds a hands-on walkthrough of the GUI on a phone
(2026-12-20), which confirms several of those statements on the device and
adds the findings EVAL-33…EVAL-42.

**Severity of findings.** *High* — prevents correct, safe or publishable
operation today; *Medium* — degrades reliability, maintainability or user
experience; *Low* — hygiene. Each finding ends with its consequence for the
remake (**Keep**, **Change**, **Drop**, **New**), which feeds the
requirements.

## 2. The application in brief

TTN Mapper is a *coverage surveyor*: a LoRaWAN node carried by the user
transmits periodically; the phone subscribes over MQTT to the node's uplink
stream on the network server, takes the reception metadata (which gateways
heard the packet, with which RSSI/SNR) and pairs it with the phone's GNSS
position. Every such measurement is drawn on a map, stored in a local
database and — by default — uploaded to ttnmapper.org, which aggregates the
community's measurements into the public coverage map.

Feature inventory as found:

| Area | Features |
|---|---|
| Linking a mapping device | Choice of network: The Things Stack v3 (host, `app@tenant`, API key, device id), ChirpStack (host, credentials, application id, device EUI); TTN v2 (form, OAuth login through a WebView, handler discovery, deep link `https://app.ttnmapper.org/?appid=…&accesskey=…`) — v2 UI is hidden but the code is present |
| Mapping session | Start/stop FAB; foreground service (type `location`) that owns the MQTT connection and the location listener; persistent notification with status text; "keep screen on" |
| Map | osmdroid map with OSM Mapnik (colour / greyscale / inverted "night"), Esri terrain and satellite; own-location arrow with accuracy circle; auto-centre with a "centre" FAB; measurement points coloured by signal level, Packet-Broker-only points as rings; gateway markers and reception lines ("LoRdrive mode"); ttnmapper.org coverage tile overlay |
| Statistics | Totals (packets, gateways seen, gateways mapped) and last packet (time, gateway ids, max RSSI/SNR, frequency, data rate) |
| Data | Room database (one row per gateway reception); session list with per-session export to CSV and delete; export all |
| Upload | POST of every geo-tagged measurement to `https://integrations.ttnmapper.org/android/v4/`; "experiment" flag with name; optional second POST to a custom server |
| Settings | Linked device (read-only MQTT fields), recorded data, upload, map, general (screen on, sound on packet, sound picker), about (bug report by e-mail with logcat dump, version) |

## 3. Metrics

| Metric | Value |
|---|---|
| Hand-written Kotlin | 58 files, 5,487 lines (incl. tests) |
| Generated TTS OpenAPI models | 425 files, 41,118 lines |
| Activities / fragments | 12 activities, 3 fragments |
| Largest classes | `MapFragment` 488, `AppAggregate` 480, `MainActivity` 415, `MyService` 392, `ObjectCopy` 392 lines |
| Tests | `TestJsonParsing.kt` (228 lines, recorded messages for TTN v2, TTS v3, ChirpStack v3), `MigrationTest.kt` (Room 1→2), 2 example tests |
| Android | `minSdk 21`, `targetSdk 34`, `compileSdk 34`, AGP 8.7.1, Kotlin 2.0.21, view binding, no Compose |
| Key dependencies | osmdroid 6.1.18, `com.github.hannesa2:paho.mqtt.android:4.3.beta5` (JitPack), Moshi 1.15.1 (+KSP codegen), OkHttp 4.12.0, Room 2.6.1, Material 1.12.0 |
| Licence | GPL-3.0 (LICENSE file only, no per-file headers) |
| Activity | Last functional change 2021-12; 2024 commits are SDK/Gradle updates; 16 open issues upstream |

## 4. Architecture as found

```mermaid
flowchart LR
    subgraph UI
        MA[MainActivity<br/>bottom nav, FAB, permissions, Room init]
        MF[MapFragment<br/>osmdroid overlays]
        SF[StatsFragment]
        ST[SettingsFragment]
        LK[Link*Activity / TtnLogin* / DeepLink*]
        SL[SessionListActivity<br/>CSV export]
    end
    subgraph Singletons["Kotlin objects (global mutable state)"]
        AA[AppAggregate<br/>mainActivity ref, db, prefs,<br/>service binding, processMessage]
        MAg[MapAggregate<br/>points, lines, gateways,<br/>map centre → prefs]
        NA[NetworkAggregate<br/>OkHttp POST]
        TA[TtnLoginAggregate<br/>TTN v2 OAuth]
    end
    subgraph Service
        MS[MyService<br/>Paho MqttAndroidClient,<br/>LocationManager listener]
    end
    DB[(Room: Link, Gateway)]
    NS[(MQTT broker<br/>TTS / ChirpStack)]
    ING[ttnmapper.org<br/>/android/v4]
    MS -- "thread { processMessage(json) }" --> AA
    MS -- phoneLocation --> AA
    AA -- insert --> DB
    AA -- postPacket (sync) --> NA --> ING
    AA -- "mainActivity?.drawPointOnMap()" --> MA --> MF
    MA -- "AppAggregate.mainActivity = this" --> AA
    NS --> MS
    LK -- SharedPreferences --> MS
```

The structure is a classic "activity + service + global singletons" Android
app. The singletons are the glue: the service pushes messages into
`AppAggregate.processMessage`, which parses, enriches, stores, uploads and
finally calls back into `MainActivity` (held as a static reference) to draw.
There is no view model, no repository layer, no dependency injection and no
abstraction over Android APIs; the "domain" objects are the Moshi JSON
classes.

## 5. Findings

### 5.1 Architecture and code structure

| ID | Sev. | Finding | Evidence | Consequence |
|---|---|---|---|---|
| EVAL-01 | High | Business logic lives in global singletons that hold Android objects, including a strong static reference to the running activity (`AppAggregate.mainActivity`), the database, preferences and the bound service. Processing code calls UI methods directly. Nothing can run outside an Android process; nothing can be unit-tested without instrumentation. | `aggregates/AppAggregate.kt` (`mainActivity`, `db`, `sharedPref`, `processMessage()` → `mainActivity?.drawLineOnMap`), `ui/MainActivity.kt` (`AppAggregate.mainActivity = this`) | **Change** — the remake needs a platform-independent core with explicit ports (network, position, storage, upload, presentation). Root cause of the multi-platform requirement. |
| EVAL-02 | Med | No layering: JSON DTOs (Moshi-annotated) double as domain model and as upload payload; per-protocol mapping (`ObjectCopy`) is a 392-line companion object; a reflection-based `copyPropsFrom` helper (kotlin-reflect) is present. | `model/*`, `utils/ObjectCopy.kt`, `utils/CommonFunctions.kt` | **Change** — separate wire models (per protocol), domain model and upload contract. |
| EVAL-03 | Med | Dead features and dead code: TTN v2 is still the *default* network type (`PREF_NETWORK_SERVER` default `NS_TTN_V2`) although TTN v2 was shut down in December 2021; the v2 form, the OAuth login (`account.thethingsnetwork.org` in a WebView), handler discovery over cleartext `http://discovery.thethingsnetwork.org:8080`, the app/device pickers and the `app.ttnmapper.org` deep link (which carries the access key in the URL) are all unreachable or non-functional; `Permissions.kt` is empty, `AppConstants.FOO` is a placeholder, `StrictMode` import unused. | `res/xml/preferences.xml`, `ui/LinkTtnV2Activity.kt`, `ui/TtnLoginActivity.kt`, `aggregates/TtnLoginAggregate.kt`, `ui/DeepLinkConfigureActivity.kt`, `ui/IntentConfigureActivity.kt`, `AndroidManifest.xml` | **Drop** — no TTN v2, no OAuth-with-WebView, no discovery, no credential-bearing deep links. A *new* provisioning mechanism replaces the deep link (see requirements): a file or QR code, which carries the key only when the user chooses so (REQ-F-006; *corrected 2026-12-22*, was: credential-free). |

### 5.2 Concurrency and lifecycle

| ID | Sev. | Finding | Evidence | Consequence |
|---|---|---|---|---|
| EVAL-04 | High | Every MQTT message spawns an unbounded raw thread that runs the whole pipeline: JSON parsing, Room insert, *synchronous* HTTP POST(s) and UI callbacks. Shared mutable state — `numberOfPacketsRx`, `seenGateways` (`HashMap`), `MapAggregate.pointList` / `lineList` (`ArrayList`) — is mutated from these threads while the UI thread iterates the same lists in `redrawMap()`. Consequences: possible `ConcurrentModificationException`, lost counter increments, out-of-order processing, and under bursty traffic a thread per packet each blocking on network I/O. | `services/MyService.kt` (`messageArrived` → `thread(start = true) { AppAggregate.processMessage(...) }`), `aggregates/AppAggregate.kt`, `aggregates/MapAggregate.kt`, `ui/MapFragment.kt` (`redrawMap`) | **Change** — single ordered processing pipeline with bounded queue; UI observes immutable snapshots; I/O off the pipeline. |
| EVAL-05 | Med | Deprecated or fragile concurrency primitives: `GlobalScope.launch` for database work in the session list, `AsyncTask` to build the foreground notification, `Handler()` without a `Looper` for status count-up loops, `startActivityForResult`, `ActivityManager.getRunningServices` to detect the own service. | `ui/SessionListActivity.kt`, `utils/Notifications.kt`, `services/MyService.kt`, `ui/SettingsFragment.kt`, `aggregates/AppAggregate.kt` | **Change** — coroutines with structured scopes; explicit service state instead of process inspection. |

### 5.3 Network server protocol support

| ID | Sev. | Finding | Evidence | Consequence |
|---|---|---|---|---|
| EVAL-06 | High | ChirpStack support targets the **v3** JSON (`applicationName`, `devEUI`, `rxInfo[].gatewayID`, `loRaSNR`, `txInfo.dr`). ChirpStack **v4** (2022) publishes `deviceInfo{applicationName, deviceName, devEui, tenantId…}`, `rxInfo[].gatewayId`, `snr`, `txInfo.modulation.lora{bandwidth, spreadingFactor, codeRate}`. A v4 event therefore fails to parse and is silently discarded (`"Chirp can't parse received json"`). The data-rate decoding hard-codes the EU868 DR table (`// Assume EU868`), wrong for every other region. Practically: **the app does not work with a current ChirpStack.** | `model/chirpstack/*.kt`, `utils/ObjectCopy.kt` (`ChirpStackUplinkToTtnMapperUplink`) | **Change** — ChirpStack v4 adapter using the modulation fields from the event; no regional DR tables; v3 optional legacy adapter at most. |
| EVAL-07 | Med | TTS v3 parsing depends on 425 generated OpenAPI model classes (41 k lines) for the ~25 fields used; ties parsing to Moshi + KSP, bloats the APK and the build, and makes protocol updates a regeneration exercise. LR-FHSS is only partly mapped (`TODO: grid step, code rate`); an absent `f_port` is mapped to `0`; `received_at` (network time) is used as the measurement time. | `model/ttnV3/models/**`, `utils/ObjectCopy.kt` (`ttnV3UplinkToTtnMapperUplink`) | **Change** — hand-written minimal, lenient wire model (ignore unknown keys) covering the used fields, with fixtures. |
| EVAL-08 | — | **Good:** Packet Broker handling is correct and non-trivial: the pseudo-gateway `packetbroker` is skipped; for forwarded receptions the forwarder's gateway id/EUI and `forwarder_tenant_id@forwarder_net_id` become the reception's `network_id`; legacy `ttnv2` maps to `thethingsnetwork.org`; the home network id is `NS_TTS_V3://{tenant}@{net_id}`; EUIs are derived from `eui-xxxxxxxxxxxxxxxx` ids. These conventions are what ttnmapper.org expects. | `utils/ObjectCopy.kt`, `utils/CommonFunctions.kt` (`toEuiString`, `toNetIdString`) | **Keep** verbatim (semantics), covered by tests. |
| EVAL-09 | Low | One device per configuration; topics are built as `v3/{app@tenant}/devices/{dev}/up` and `application/{app}/device/{eui}/event/up`; the raw topic can be edited only in a disabled preference. No wildcard subscription, no device filter, no second device. | `ui/LinkTtsV3Activity.kt`, `ui/LinkChirpActivity.kt`, `res/xml/preferences.xml` | **Change** — profiles with one or more devices; optional wildcard with filter. |

### 5.4 MQTT connectivity and security

| ID | Sev. | Finding | Evidence | Consequence |
|---|---|---|---|---|
| EVAL-10 | High | **TLS is impossible.** `sanitiseMqttUri()` strips `mqtts://` and `mqtt://` and forces `tcp://`; no port is added, so Paho connects to 1883 in cleartext. API keys and passwords travel unencrypted. `network_security_config.xml` explicitly whitelists cleartext to `thethings.network` and the discovery host. | `utils/CommonFunctions.kt` (`sanitiseMqttUri`), `res/xml/network_security_config.xml`, `ui/MainActivity.kt` (`onSharedPreferenceChanged`) | **Change** — TLS by default (TTS: 8883), certificate validation, plaintext only after explicit acknowledgement. |
| EVAL-11 | High | **Secrets are logged.** `connect()` logs `"Using MQTT password: …"` at error level; the "Email & Copy Log Output" function dumps the last 100 kB of `logcat -d` into an e-mail *and* the clipboard — password included. | `services/MyService.kt` (`connect`), `ui/SettingsFragment.kt` (`bugreport`) | **Change** — no secrets in logs, redaction in diagnostics bundles. |
| EVAL-12 | Med | Credentials are stored in plain `SharedPreferences` (generic `PREF_MQTT_PASSWORD` plus per-network copies) and echoed as preference summaries in the settings screen. `allowBackup="false"` at least keeps them out of cloud backups. | `ui/Link*Activity.kt`, `ui/SettingsFragment.kt`, `AndroidManifest.xml` | **Change** — platform secure storage, masked display. |
| EVAL-13 | Med | The upstream repository contains the release keystore (`keystore.jks`) and the signing configuration with the store and key passwords in `app/build.gradle` (`storePassword 'ttnmapper'`, absolute path in the developer's home). | `app/build.gradle` (`signingConfigs`), repository root | Upstream concern, not a remake defect. **Lesson** — signing material and secrets never enter this repository (`.gitignore`, CI secrets). |
| EVAL-14 | Med | MQTT client is a community fork of the abandoned Paho Android service (`hannesa2:paho.mqtt.android:4.3.beta5`, a beta from JitPack). Settings: auto-reconnect, clean session, QoS 0, default keep-alive. Any failure during the first connect or subscribe **stops the whole service** (`selfStop = true; AppAggregate.stopService()`), so a transient broker or network problem at start ends the session with a dialog; after a mid-session loss the app relies on Paho's opaque reconnect. Auth failures are recognised by reason code and explained. | `services/MyService.kt` (`connect`, `subscribeToTopic`, `connectionLost`) | **Change** — maintained client, explicit reconnect state machine with backoff that never gives up while a session is active; only credential errors are fatal and are reported as such. |

### 5.5 Positioning

| ID | Sev. | Finding | Evidence | Consequence |
|---|---|---|---|---|
| EVAL-15 | Med | `LocationManager` is registered for both the GPS and the NETWORK provider at maximum rate; every fix, from either provider, overwrites the single `AppAggregate.phoneLocation`. A coarse network fix (hundreds of metres) arriving after a good GPS fix is used for the next packet. Accuracy is recorded, so ttnmapper.org can filter, but the local map and export contain the coarse point. `satellites` and `hdop` fields exist in the model but are never populated. The 10-second staleness check before geo-tagging is good practice. | `services/MyService.kt` (`startLocationTracking`, `locationListener`), `aggregates/AppAggregate.kt` (`processMessage`) | **Change** — accuracy/provider gating; fill satellites/HDOP where available; keep the freshness rule (configurable). |
| EVAL-16 | Low | GNSS status is a text line refreshed by 1-second handler loops ("GPS accuracy low (>10m)", "location too old"); no numeric accuracy, satellite count or age at a glance. | `services/MyService.kt` (`setGPSCountupStatus`) | **Change** — structured status indicator. |

### 5.6 Measurement processing rules

| ID | Sev. | Finding | Evidence | Consequence |
|---|---|---|---|---|
| EVAL-17 | — | **Good — the rules are right and match ttnmapper.org:** signal *level* = RSSI + SNR when SNR < 0; colour thresholds > −100 red, > −105 orange, > −110 yellow, > −115 green, > −120 cyan, > −140 blue, else/unknown black (semi-transparent); point colour is the best level over all receptions; gateway locations are validated (null island `\|lat\|<1 ∧ \|lon\|<1`, `\|lat\|>90`, `\|lon\|>180`); a measurement is stored even without a position but neither drawn nor uploaded without a fresh one; experiment name defaults to `experiment_<installation-id>`; the user agent is `Android<release> App<code>:<name>`; a random installation UUID is created at first run. | `utils/CommonFunctions.kt` (`getColorForSignal`), `aggregates/AppAggregate.kt` (`processMessage`, `isGatewayLocationValid`), `ui/MainActivity.kt` (`onCreate`) | **Keep** — these are requirements of the remake, with tests. |
| EVAL-32 | Low | **Installation id.** At every start `MainActivity.onCreate` checks the preference `PREF_MAPPER_IID`; when it is missing or empty it puts `UUID.randomUUID().toString()` (random UUID v4, lower case, 36 characters) into the preferences editor. It is never changed afterwards, cannot be shown or reset, and is lost only with the app's data (uninstall, *clear data*); `allowBackup="false"` keeps it out of cloud backups. `AppAggregate.processMessage` sends it as `userid` with every upload (next to `useragent` = `Android<release> App<versionCode>:<versionName>`) and stores it per row (`Link.UserId`), so CSV exports carry it. **Defect:** the default experiment name `"experiment_" + PREF_MAPPER_IID` is built in the same `onCreate` before `editor.apply()` saves the new id; editor changes are not readable before they are applied, so on a fresh install the default is stored as the bare `experiment_`, which is not empty and is therefore never corrected. Every fresh install shares that default experiment name. | `ui/MainActivity.kt` (`onCreate`, lines 134–154), `aggregates/AppAggregate.kt` (lines 343–349), `model/TtnMapperUplinkMessage.kt` (`userid`), `res/values/preference_constants.xml` (`PREF_MAPPER_IID`) | **Keep** the id (same format, sent as `userid`) — a unique id per installation is the condition of the TTN Mapper author's permission (REQ-C-012); **Change** — create and store the id before anything reads it; show it; never copy it between installations (FDS §3.8). |

### 5.7 Map and rendering

| ID | Sev. | Finding | Evidence | Consequence |
|---|---|---|---|---|
| EVAL-18 | Med | One overlay object per drawn item: each measurement becomes a `SimpleFastPointOverlay` containing a single point, each reception line a `Polyline`. Overlay count grows linearly with the session; `redrawMap()` clears and recreates all overlays on every fragment (re)creation. Long drives degrade rendering (inferred from the code, not measured). | `ui/MapFragment.kt` (`drawPointOnMap`, `drawLineOnMap`, `redrawMap`) | **Change** — layer-based renderer with batched geometry. |
| EVAL-19 | Med | Tile sources: OSM tile servers are called directly with osmdroid's default User-Agent (the OSMF tile usage policy requires an identifying UA and limits use); Esri World Imagery / Shaded Relief are used without attribution or terms check; **no OSM attribution is shown on the map** (osmdroid's `CopyrightOverlay` is not added — ODbL/OSMF require it). The ttnmapper.org coverage overlay is hard-coded to network `NS_TTS_V3://ttn@000013` regardless of the linked network. Map centre/zoom are written to preferences on every scroll event. | `ui/MapFragment.kt` (`onCreate`, `onCreateView`), `aggregates/MapAggregate.kt` | **Change** — identifying UA, attribution, tile cache, configurable sources whose terms the user accepts; the coverage overlay is dropped (ADR-0012 D5). |
| EVAL-20 | Low | The own-location marker uses osmdroid's `GpsMyLocationProvider` (a second GNSS consumer) independent of the service's listener, so the marker and the recorded position can differ. | `ui/MapFragment.kt` (`redrawMap`) | **Change** — one position source feeds both. |

### 5.8 Storage, sessions and export

| ID | Sev. | Finding | Evidence | Consequence |
|---|---|---|---|---|
| EVAL-21 | Med | Data model is sound: Room v2 with `Link` (one row per gateway reception, 41 columns, indexed by session) and `Gateway`; sessions are keyed by the ISO-8601 start time; migration 1→2 is implemented and tested. The **CSV export is defective**: the last column is skipped (`for (i in 0 until columnCount - 1)`), the header keeps a trailing comma (the result of `dropLast(1)` is discarded), values are neither quoted nor escaped, the whole file is concatenated in a `String` in memory, the MIME type is `text/plain`, and the export runs on the UI thread. | `room/*.kt`, `ui/SessionListActivity.kt` (`writeFileContent`) | **Keep** the per-reception data model and column semantics (for compatibility of exports); **Change** the exporter (correct, streamed, RFC 4180, GeoJSON added). |
| EVAL-22 | Low | The `Gateway` table was once filled from ttnmapper.org's `gwdetails` API; the insert is now commented out, the table is only cleared. `NetworkAggregate.getGatewayFromTtnMapper()` is unused. | `aggregates/AppAggregate.kt`, `aggregates/NetworkAggregate.kt`, `room/Gateway.kt` | **Change** — gateway registry built from receptions, optional enrichment from ttnmapper.org. *Changed 2026-12-22:* no enrichment, nothing is fetched from ttnmapper.org (REQ-C-014, ADR-0012 D5). |

### 5.9 Upload

| ID | Sev. | Finding | Evidence | Consequence |
|---|---|---|---|---|
| EVAL-23 | High | Uploads are synchronous `OkHttp` calls inside the per-message thread. A failure (no network, timeout, 5xx) is logged and the measurement is **lost for ttnmapper.org** — there is no queue, no retry, no offline buffering. The server's `{"success": false, "message": …}` is parsed but the message is discarded (commented out). The custom-server POST repeats the same flow. | `aggregates/NetworkAggregate.kt` (`postPacket`), `aggregates/AppAggregate.kt` | **Change** — persistent store-then-forward queue with retry and visible state; server messages surfaced. |
| EVAL-24 | — | **Good — the upload contract is the de-facto phone API of ttnmapper.org** and must be kept byte-compatible: `POST https://integrations.ttnmapper.org/android/v4/` with the JSON of `TtnMapperUplinkMessage` / `TtnMapperGateway` (snake_case keys, times in nanoseconds since epoch, frequency and bandwidth in Hz, `gateways[]` per reception, `experiment`, `userid`, `useragent`), response `{"success": bool, "message": string}`. Server-side `CheckData`/`SanitizeData` validation is applied to non-experiment packets (ingress-api `android.go`). | `model/TtnMapperUplinkMessage.kt`, `model/TtnMapperGateway.kt`, `res/values/configuration_constants.xml`, ingress-api repository | **Keep** — specified field by field in the FDS; new user agent to be agreed with the TTN Mapper maintainer. |

### 5.10 User experience and UI

| ID | Sev. | Finding | Evidence | Consequence |
|---|---|---|---|---|
| EVAL-25 | Med | No onboarding: linking a device is a preference entry under *Settings*; upload to ttnmapper.org is on by default without an explicit consent step; permissions are requested when the FAB is pressed, with a rationale only for the battery-optimisation exemption. Fragments are replaced (and rebuilt) on every bottom-navigation tap. Errors from background code surface as `AlertDialog`/`Toast` through the static activity reference. Status texts are drawn over the map without background. All strings are hard-coded in layouts and code (English only, not localisable). No dark theme apart from the inverted map, no landscape/tablet layout, no accessibility labels. The stats screen is a static two-column list. | `ui/*`, `res/layout/*`, `res/xml/preferences.xml`, `res/values/strings.xml` (7 strings) | **Change** — onboarding with consent and permission rationale; state-driven UI; responsive layouts; theming; localisation; accessibility. |
| EVAL-26 | Low | The network selection screen carries Patreon/PayPal donation buttons for the TTN Mapper project; branded TTN/TTS/ChirpStack logos are shipped as drawables. | `ui/LinkSelectNetworkActivity.kt`, `res/drawable/ic_*_logo.xml` | **Drop** (donation buttons belong to the original project); no third-party logos in the remake. |

### 5.11 Platform compliance (Android / Google Play)

| ID | Sev. | Finding | Evidence | Consequence |
|---|---|---|---|---|
| EVAL-27 | High | `targetSdkVersion 34`: Google Play has required API 35 for updates since 31 Aug 2025 and requires API 36 from 31 Aug 2026 — the app cannot be updated on Play as is. `com.google.android.gms.permission.AD_ID` is declared without any advertising use (a Data-Safety liability). The foreground service is started with `startService()`, and `startForeground()` is called later from an `AsyncTask` after binding — fragile against the 5-second foreground rule and impossible from the background on Android 12+. The battery-optimisation exemption is requested with `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, which Play policy restricts to core-function cases. Positive: service type `location`, `FOREGROUND_SERVICE_LOCATION` and `POST_NOTIFICATIONS` are declared; `exported` flags are set. | `app/build.gradle`, `AndroidManifest.xml`, `aggregates/AppAggregate.kt`, `utils/Notifications.kt`, `ui/MainActivity.kt` (`setupPermissions`) | **Change** — target current API, minimal permissions, correct foreground-service start, policy-conformant background justification. |

### 5.12 Build, dependencies and repository hygiene

| ID | Sev. | Finding | Evidence | Consequence |
|---|---|---|---|---|
| EVAL-28 | Med | Groovy Gradle with both `kotlin-kapt` and `ksp` applied; `kotlin-stdlib-jdk7`; `androidx.legacy:legacy-support-v4`; Jetifier enabled; `fileTree(libs)`; `minifyEnabled false` although Moshi codegen was adopted *because* reflection broke under R8; MQTT client from JitPack; no lint/format configuration; no CI. | `build.gradle`, `app/build.gradle`, `gradle.properties`, git history (`b85b3b6`) | **New** — Kotlin DSL, version catalogue, static analysis, CI from day one, pinned and licence-checked dependencies. |
| EVAL-29 | Low | Upstream README is five lines; issues (16 open) include help-wanted items; the `.idea` folder is committed. | repository | **New** — documentation as a deliverable (this design set, user docs). |

### 5.13 Testing

| ID | Sev. | Finding | Evidence | Consequence |
|---|---|---|---|---|
| EVAL-30 | Med | Automated tests cover JSON parsing of the three protocols with recorded messages (valuable fixtures: a TTN v2 message, TTS v3 messages including Packet Broker metadata, a ChirpStack v3 event) and the Room migration. Nothing covers the processing rules, colour scale, gateway validation, CSV export, upload payload or connection handling; no UI tests. | `app/src/test/…/TestJsonParsing.kt`, `app/src/androidTest/…/MigrationTest.kt` | **Keep** the fixtures (GPL, re-used with attribution); **New** — rule and pipeline tests, replay-based integration tests. |

### 5.14 Licensing, branding and third-party terms

| ID | Sev. | Finding | Evidence | Consequence |
|---|---|---|---|---|
| EVAL-31 | — | Licence is GPL-3.0 (LICENSE file, no per-file notices, no "or later" grant). Dependencies are GPL-compatible (Apache-2.0; Paho EPL-2.0/EDL). Third-party logos are shipped (trademark exposure for a fork). OSM attribution is missing (see EVAL-19). "TTN Mapper" is the identity of the upstream project and ttnmapper.org. | `LICENSE`, `res/drawable/*`, `ui/MapFragment.kt` | **Constraint** — the remake is GPL-3.0-only ([ADR-0001](adr/ADR-0001-license.md)), uses its own name and no third-party logos, shows map attribution. |

## 6. Feature disposition

| Feature of TTN Mapper v3 | Disposition | Note |
|---|---|---|
| Link The Things Stack v3 device | **Keep / Change** | TLS default, tenant guidance, test connection, several devices; secret hidden with a reveal icon and safe from keyboard changes; simpler import under evaluation (EVAL-36, OP-13) |
| Link ChirpStack device | **Change** | ChirpStack v4 JSON; v3 at most as legacy adapter |
| TTN v2 form, OAuth login, handler discovery, credential deep link | **Drop** | Network gone since 2021; deep link carried secrets |
| Start/stop with one control, foreground operation | **Keep** | Correct foreground-service start, notification with actions |
| Map: OSM base maps, greyscale, night | **Keep / Change** | Attribution, identifying UA, cache, configurable XYZ source |
| Map: Esri terrain / satellite | **Change** | Only as user-configured source with accepted terms |
| ttnmapper.org coverage overlay | **Drop** | *Changed 2026-12-22 (maintainer):* Things Mapper collects data; what ttnmapper.org makes of it is shown there (ADR-0012 D5) |
| LoRdrive lines, coloured points, PB rings | **Keep** | Batched layer rendering |
| Gateway markers (network logo per gateway) | **Change** | Compact, distinct symbols that do not hide points; details on tap (EVAL-37) |
| Auto-centre + centre FAB, own position arrow | **Keep** | Single position source |
| Stats screen | **Keep / Change** | Live indicators, session statistics, per-gateway table, big-number drive view |
| Session list, delete, CSV export | **Keep / Change** | Correct CSV, GeoJSON, streamed, share sheet |
| Upload to ttnmapper.org, experiment flag/name | **Keep / Change** | Consent, persistent queue with retry, server messages visible |
| Custom server POST | **Keep** | With optional auth header |
| Sound on packet, sound picker | **Keep** | Plus optional alerts |
| Keep screen on | **Keep** | |
| Bug report by e-mail with logcat | **Change** | Redacted diagnostics bundle |
| Version in About | **Keep** | Plus licences / third-party notices |
| Donation buttons, third-party logos | **Drop** | |
| — | **New** | Desktop and Raspberry Pi shells, GNSS on a serial port or USB, Android Auto, profiles, offline queue, onboarding with consent, secure secret storage, dark/light themes, localisation, diagnostics, replay/simulator tool, CI and tests |

## 7. What is carried over from the original

Carried over as *semantics* (re-implemented in the remake, with tests, under
the same GPL-3.0 licence):

- The measurement model: one uplink, many receptions; the column set of the
  `Link` table as the baseline for exports.
- The processing rules of EVAL-17 (level, colour scale, best-level point,
  gateway location validation, storage-without-position, experiment naming,
  installation id).
- The Packet Broker and network-id conventions of EVAL-08.
- The upload contract of EVAL-24, field by field.
- The recorded protocol messages of `TestJsonParsing.kt` as test fixtures,
  complemented by ChirpStack v4 and current TTS messages.
- The UI concept: map first, status at a glance, start/stop as the single
  primary action, statistics and sessions one tap away.

Not carried over: any Android-specific structure (activities, singletons,
service wiring), the generated TTS models, the osmdroid overlay code, the
Paho Android service, the TTN v2 code paths.

## 8. Conclusions

1. The original app is small, focused and — for The Things Stack v3 — still
   functionally correct. Its domain rules and its upload contract are the
   valuable core and are adopted unchanged.
2. It is not maintainable as a multi-platform code base: the logic is fused
   to Android singletons (EVAL-01, EVAL-04). A remake with a
   platform-independent core is the only way to reach Linux, Raspberry Pi
   and the car, and it is also what makes the code testable.
3. Three defects would have to be fixed even for an Android-only successor:
   cleartext MQTT (EVAL-10), secrets in logs and bug reports (EVAL-11) and
   lost uploads (EVAL-23). Together with the outdated target SDK (EVAL-27)
   and the ChirpStack v3-only support (EVAL-06) they define the minimum bar
   for the remake.
4. The requirements in [02-requirements.md](02-requirements.md) reference
   these findings as their rationale; the traceability table in its appendix
   shows that every finding with a **Change**, **Drop** or **New**
   disposition is covered.
5. Using the app on a phone (§9) confirms the code review and adds what
   only use shows. The most serious: on the day of the test the upload
   endpoint answered `404` and the app said nothing (EVAL-33), and a
   98-character API key has to be typed or pasted into a plain-text field
   that the keyboard changes unnoticed (EVAL-36). The gateway markers hide
   the data they should explain (EVAL-37).

## 9. Hands-on walkthrough of the GUI (2026-12-20)

### 9.1 Method

| Item | Value |
|---|---|
| Date | 2026-12-20, around noon (CET) |
| Phone | Huawei Mate 20 Lite (SNE-LX1), Android 10 (API 29), EMUI, 1080 × 2340 px at 480 dpi, system language Dutch, keyboard SwiftKey, Google Play services present |
| App | TTN Mapper from Google Play, `versionName 2024.10.25`, `versionCode 36` — the version of commit `be325ba` |
| Start state | App data cleared (`pm clear`) so that the first start is a first run |
| Mapping device | A node on The Things Network (The Things Stack community cloud, cluster `eu1`), sending about one uplink per minute |
| Uploads | Experiment mode with the name `things-mapper-gui-eval`, so that test data stays off the main map |
| Situation | Phone indoors and not moving, several gateways nearby |

The phone was operated over `adb`: screenshots, dumps of the view
hierarchy and the app's log. The maintainer entered the API key and answered
the Android permission dialogs. No screenshot shows the key; key-like text
in dumps and logs was masked before anything was printed, and the log was
checked for the key by comparison only. Screenshots and dumps are kept
outside the repository, because they show the tester's location and
account.

Not covered: mapping while moving, linking a ChirpStack device (the form was
inspected only), the night map, landscape and tablet layouts, a screen
reader, and *Email & Copy Log Output* — deliberately not used, because it
copies the log, which holds the key (EVAL-11), to the clipboard.

### 9.2 Navigation

```mermaid
flowchart LR
    START([App start]) --> MAP[Map tab]
    MAP <--> SET[Settings tab]
    MAP <--> STATS[Stats tab]
    SET <--> STATS
    MAP -- first Start --> D1[[Location permission<br/>Android dialog]]
    D1 --> D2[[Run in background<br/>app dialog]]
    D2 --> D3[[Battery optimisation<br/>Android dialog]]
    D3 -- Start again --> MAP
    MAP -- tap gateway --> BUB[Bubble with<br/>gateway id]
    SET -- Link a new device --> NET[Choose network server<br/>with donation buttons]
    NET --> TTS[The Things Stack form]
    NET --> CS[ChirpStack form]
    TTS -- LINK DEVICE --> SET
    CS -- LINK DEVICE --> SET
    SET -- Experiment name --> EXP[[Text dialog]]
    SET -- Background map --> BG[[List of five maps]]
    SET -- Mapping sessions --> SES[Mapping Sessions]
    SES -- EXPORT --> SAVE[[Android save dialog]]
    SES -- DELETE --> CONF[[Confirmation]]
    SET -- Email & Copy Log Output --> MAIL[[E-mail app and clipboard]]
```

### 9.3 Screens

| Screen | Reached by | Shows | Observations |
|---|---|---|---|
| Map | App start; *Map* in the bottom navigation | Greyscale OSM map at country zoom; two status texts over the map (GPS, MQTT); round start/pause button bottom right; bottom navigation *Settings · Map · Stats* | Texts without background; zoom buttons and attribution overlap them (EVAL-38, EVAL-39) |
| Start dialogs | First tap on Start | Android location permission (*while using the app* or *deny*), the app's *Run in background* note, Android's battery-optimisation exemption | No explanation before the first system dialog; mapping does not start (EVAL-35) |
| Stats | *Stats* | *Total*: packets, seen gateways, mapped gateways; *Last packet*: time, gateway ids, maximum RSSI and SNR, frequency, data rate | Static list; time in UTC (EVAL-40) |
| Settings | *Settings* | *Linked device* (link a new device; network server, MQTT username, password, topic and broker as read-only rows), *Recorded Data*, *Data upload* (upload, experiment, experiment name, custom server and address), *Map settings* (LoRdrive mode, coverage, background map), *General* (keep screen on, sounds), *About* (log by e-mail, version) | Placeholders before linking (EVAL-34); key in plain text after linking (EVAL-12); the start button floats over the list |
| Choose network server | *Link a new device* | *The Things Stack (v3)*, *ChirpStack*; donation text with *Support on Patreon* and *Donate via PayPal* | No title bar or back arrow; donation buttons (EVAL-26) |
| The Things Stack form | *The Things Stack (v3)* | *Public address*, *Username*, *Password*, *End device ID* with example hints; *Link device* | Key in plain text, changed by the keyboard, saved unchecked (EVAL-36) |
| ChirpStack form | *ChirpStack* | *Application ID* (hint `1`), *Device EUI*, *Server IP or hostname*, optional MQTT username and password; *Link device* | Shaped for ChirpStack v3 (EVAL-06); password in plain text (EVAL-36) |
| Experiment name | *Experiment name* (after *Experiment* is on) | Text dialog, default `experiment_` | Misspelt title; the name is not shown afterwards (EVAL-40); bare default (EVAL-32) |
| Background map | *Background map* | *OSM Mapnik greyscale* (default), *OSM Mapnik*, *OSM Mapnik night mode*, *Terrain*, *Satellite* | No provider, terms or preview (EVAL-19) |
| Mapping Sessions | *Mapping sessions* | Number of sessions; *Export all*, *Delete all*; per session the start time, *Link count*, *Export*, *Delete* | Deleting asks for confirmation; export file name (EVAL-41) |
| Gateway bubble | Tap on a gateway marker | Gateway id | Nothing else (EVAL-37) |
| Notification | While mapping | "TTN Mapper running" and the MQTT state | No actions; posted very often (EVAL-42) |

The second start showed no dialog: mapping started at once, GPS and MQTT
were up within 8 seconds, and every uplink of the node appeared as a point
with lines to the gateways that received it.

### 9.4 Earlier findings confirmed on the device

| Finding | Seen on the device |
|---|---|
| EVAL-03 (§5.1) | Before a device is linked, *Settings* show the network type `NS_TTN_V2` and the broker `tcp://eu.thethings.network:1883` of The Things Network v2 |
| EVAL-06 (§5.3) | The ChirpStack form asks for a numeric application id, as in ChirpStack v3, and offers no port or TLS choice |
| EVAL-10 (§5.4) | The form suggests port 1883 and the stored broker is `tcp://eu1.cloud.thethings.network:1883`: the key travels unencrypted |
| EVAL-11 (§5.4) | After each MQTT connect the log holds the full API key once (tag `MyService`, level error, `Using MQTT password: …`) |
| EVAL-12 (§5.4) | After linking, the *MQTT Password* row shows the API key in plain text, and the form for linking again opens with the key visible |
| EVAL-19 (§5.7) | *Terrain* and *Satellite* are offered without naming the provider or its terms |
| EVAL-21 (§5.8) | Sessions are named by their ISO-8601 start time in UTC |
| EVAL-23 (§5.9) | A failed upload is written to the log only; the screen shows no message, counter or retry |
| EVAL-25 (§5.10) | No onboarding; the start button has no content description, so a screen reader announces an unlabelled button; the app is English only while the Android dialogs are Dutch |
| EVAL-26 (§5.10) | *Support on Patreon* and *Donate via PayPal* on the network screen |
| EVAL-27 (§5.11) | The installed app requests `com.google.android.gms.permission.AD_ID` and the battery-optimisation exemption through the system dialog |
| EVAL-32 (§5.6) | After the data was cleared, the default experiment name is the bare `experiment_` |

### 9.5 New findings

| ID | Sev. | Finding | Evidence | Consequence |
|---|---|---|---|---|
| EVAL-33 | High | **Uploads did not reach ttnmapper.org.** Each upload of the test got `404 page not found` from `https://integrations.ttnmapper.org/android/v4/`; the app then logged a `JSONException` and showed nothing (EVAL-23). The same day a plain `GET` on every path of the host tried — including `/metrics`, which the server code serves — also returned `404`, while the published code answers a `GET` on `/android/v4` with `405`: the host does not run the ingress API as published. The code has moved: `ttnmapper/ingress-api` is archived, and the ingress API now lives in `ttnmapper/ttnmapper-services` (`internal/ingressapi`, commit `27fd73d` of 2026-11-08) with the same routes `/android/v2`, `/v3` and `/v4`. The cause of the `404` is not known and may be temporary. | App log 2026-12-20 12:07 and 12:08 CET; `GET` requests the same day; both GitHub repositories | **Change** — measurements stay queued until the server accepts them, and the server's answer is visible (REQ-F-082, REQ-F-110); doc 09 re-pins its server source; the endpoint's status is a question for the TTN Mapper maintainer (OP-1). |
| EVAL-34 | Med | **Placeholders look like settings.** Before a device is linked, the *Linked device* rows show `NS_TTN_V2`, `mqtt_username`, `mqtt_password`, `#` and the v2 broker as if they were values; after linking the network row shows the raw value `NS_TTS_V3`. The first screen is a country map with "GPS stopped" and "MQTT disconnected" and no hint what to do first. | First start after clearing the data; `res/xml/preferences.xml`, `ui/SettingsFragment.kt` | **Change** — empty state with one action until a profile exists, plain labels (REQ-F-100, GUI §10). |
| EVAL-35 | Med | **The first Start is lost.** The first tap on Start opens three dialogs in a row without an explanation first: Android's location permission, the app's *Run in background* note and Android's battery-optimisation exemption. After them mapping has not started; the user must tap Start again, because `onRequestPermissionsResult` only logs the result and redraws the map. | `ui/MainActivity.kt` (`setupPermissions`, `onRequestPermissionsResult`); test on the device | **Change** — a rationale before each system dialog, and the start continues as soon as the permission is granted (REQ-F-010, REQ-F-100, FDS-2.1). |
| EVAL-36 | High | **Entering the API key is error-prone and unchecked.** The *Password* field of the The Things Stack form (`editTextPassword`, `inputType="text"`) shows the key in plain text and lets the keyboard treat it as prose: entered as key strokes, as typing does, SwiftKey put a space after every dot (in a test string it also changed the case of letters), so the stored key had 100 instead of 98 characters — twice — and nothing noticed. *Link device* saves without checking the form of the key or testing the connection. A The Things Stack API key has 98 characters (`NNSXS.` and two base32 parts of 39 and 52 characters); typing it by hand is not realistic. The password field of the ChirpStack form is plain text as well. Maintainer's verdict (2026-12-20): passwords are hidden by default and shown with a small eye icon; a simple way to import the settings, and The Things Stack's account server as a way to link without a typed key, must be evaluated. | `res/layout/activity_link_tts_v3.xml`, `res/layout/activity_link_chirp.xml`; test on the device | **Change** — secret fields hidden by default with an eye icon (REQ-F-170), protected from keyboard changes and with a check of the key's form (REQ-F-171); test connection before saving (REQ-F-004); import and account server: OP-13. |
| EVAL-37 | Med | **Gateway markers hide what they should explain.** Every gateway is drawn with the same network logo — for The Things Stack a stack of blue cards, about 45 × 25 dp on this phone — whatever its state. Gateways at almost the same place pile up into one blob that covers the measurement point, the ends of the reception lines and the own-position arrow; nothing shows which gateway received the latest uplink; tapping a marker opens a bubble with only the gateway id and pans the map. Maintainer's verdict (2026-12-20): "a disaster" — to be replaced by a less covering, more distinct and functional representation. | Map at street zoom during the test; `ui/MapFragment.kt` (gateway `Marker`) | **Change** — compact symbols that never hide points, co-located gateways recognisable (REQ-F-168); state visible, details on tap (REQ-F-169, SCR-12); symbol design GUI-OP-8. |
| EVAL-38 | Med | **The map does not help at first.** The map follows the position (auto-centre is on by default) but keeps the country zoom of the first start, at which a measurement point is a few pixels; neither the first fix nor the first packet zooms in. osmdroid's zoom buttons appear after a touch on top of the status texts, and the status text covers the map attribution. | `ui/MapFragment.kt` (`PREF_AUTO_CENTER`, `enableFollowLocation`); screenshots | **Change** — the first fix zooms to street level (FDS-8.4); controls and attribution never overlap (SCR-02). |
| EVAL-39 | Low | **The status texts change meaning.** The two texts over the map are the only status. The second shows the MQTT state until the first packet, then "Packet received n seconds ago" — from then on the connection state is no longer visible. Indoors the first switched every few seconds between "GPS location valid" and "GPS accuracy low (>10m)". There is no upload status. | Screenshots during the test | **Change** — separate indicators for link, position, last packet and upload (REQ-F-070, GUI §2.4). |
| EVAL-40 | Low | **Texts.** The experiment-name dialog is titled "Exepriment name"; once set, the name is not shown in its row; the network row shows raw values (`NS_TTS_V3`); the ChirpStack form says "Chirp Stack"; dialog buttons follow the system language (*Annuleren*, *Toestaan*) while the app's own texts are English; times are shown in UTC as ISO 8601 (`2026-12-20T11:08:18Z` on *Stats* and in session names); *Link count* is not explained. | `res/xml/preferences.xml:88`, `res/layout/activity_link_chirp.xml`; screenshots | **Change** — local time in the locale's format, plain labels, translated strings (REQ-F-102, GUI §9). |
| EVAL-41 | Low | **Export file names do not travel.** *Export* proposes `ttnmapper-<UTC start time>.csv`, for example `ttnmapper-2026-12-20T11:04:41Z.csv`, with MIME type `text/plain`; colons are not allowed in file names on Windows and on FAT or exFAT memory cards. | `ui/SessionListActivity.kt` (`exportSession`, *Export all*) | **Change** — the compact UTC form without colons in file names (FDS-7.1). |
| EVAL-42 | Low | **Notification.** While mapping, the notification has low importance, reads "TTN Mapper running" and the MQTT state, and has no actions — stopping needs the app. Android's notification statistics counted 324 posts of it on the test day, while mapping ran for about twelve minutes. | `dumpsys notification` during the test | **Change** — status notification with a *Stop* action (REQ-F-014), posted again only when its content changes (FDS-2.3). |
