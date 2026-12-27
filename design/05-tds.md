# 05 — Technical design specification (TDS)

Status: **Draft**

| Rev | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-09-11 | R. Welling (with Claude) | First complete version |
| 0.2 | 2026-10-24 | R. Welling (with Claude) | Project renamed to Things Mapper; editions (ADR-0007): build variants `free`/`paid` × `foss`/`play`, `ads` module, `AdPolicy`, edition transfer, car service Paid-only |
| 0.3 | 2026-10-24 | R. Welling (with Claude) | Sponsor catalogue is the only ad source (OP-7); licence route L-A (OP-8); no ad consent |
| 0.4 | 2026-10-24 | R. Welling (with Claude) | Free start screen; cost awareness and voluntary support (ADR-0008); budget per milestone |
| 0.5 | 2026-10-24 | R. Welling (with Claude) | Package root `nl.pe1mew.thingsmapper` confirmed (TDS-OP-1 closed) |
| 0.6 | 2026-10-25 | R. Welling (with Claude) | Linux fixes: `.deb` built in a `debian:12` container with install tests (TDS-9.3, TDS-11, TDS-R-10); kiosk unit started by the graphical session (TDS-9.3, TDS-R-11); JVM settings in `settings.properties` with atomic writes instead of `Preferences` (TDS-5.3); secret-file owner/mode check (TDS-5.4); provisioning-file precedence and `--version` (TDS-9.3) |
| 0.7 | 2026-10-25 | R. Welling (with Claude) | Shared code as libraries in their own build `lib/`, shells in `app/` (ADR-0009): drivers, dependency rule, module structure with build column and iOS simulator target, contract suites, `lib.yml`/`app.yml`, TDS-R-12 |
| 0.8 | 2026-10-25 | R. Welling (with Claude) | iOS development setup (ADR-0010): TDS-9.7 iOS shell, module `ios-kit` (TDS-3.12) in `app/` instead of `lib/ios-umbrella`, iOS node in §2.1, macOS app job in CI, XcodeGen, TDS-R-13 |
| 0.9 | 2026-12-19 | R. Welling (with Claude) | TDS-5.5 installation id store (REQ-C-012): Android file excluded from backup and device-to-device transfer, desktop file with machine fingerprint, iOS outside the keychain; `session.installation_id` column; edition transfer without the id; threat-model row; TDS-R-14 |
| 0.10 | 2026-12-19 | R. Welling (with Claude) | TDS-R-5: `/android/v4` contract pinned in doc 09, conformance test TC-UP-15 |
| 0.11 | 2026-12-20 | R. Welling (with Claude) | Paid application id / bundle id `nl.pe1mew.thingsmapper.paid` confirmed (TDS-OP-4 closed) |
| 0.12 | 2026-12-20 | R. Welling (with Claude) | Upload check (FDS-10.5): `IngressCheck` in TDS-4.5, `WITHHELD` outbox rows written by `storeUplink` (TDS-5.1, TDS-5.2), TDS-R-5 |
| 0.13 | 2026-12-20 | R. Welling (with Claude) | Upload check (REQ-F-089, FDS-10.5) applies to the custom endpoint as well: same verdict as for ttnmapper.org |
| 0.14 | 2026-12-20 | R. Welling (with Claude) | Custom-endpoint override of the upload check (REQ-NF-007): TDS-5.2 writes the custom row `PENDING` when it is on; resource-economy row in TDS-13 |
| 0.15 | 2026-12-20 | R. Welling (with Claude) | `outbox.check_result` keeps the upload-check verdict (no longer in `last_error`); switching the override off withholds queued custom rows; provisioning key `send_failing_check` (TDS-5.1, TDS-5.2, TDS-13) |
| 0.16 | 2026-12-20 | R. Welling (with Claude) | TDS-5.4: a refused secret file of the provisioned custom endpoint leaves the endpoint off; ttnmapper.org uploads are not affected |
| 0.17 | 2026-12-20 | R. Welling (with Claude) | From the GUI walkthrough (01 §9): `MarkerLayer` draws compact gateway symbols below the points, spreads or groups overlapping gateways (REQ-F-168/169); TDS-8 `SecretField` (REQ-F-170/171); traceability |
| 0.18 | 2026-12-20 | R. Welling (with Claude) | TDS-4.5 upload check and TDS-R-5 refer to the server commit pinned in doc 09 §11, now `ttnmapper-services` `27fd73d` |
| 0.19 | 2026-12-20 | R. Welling (with Claude) | New TDS-R-15: ttnmapper.org closes or its endpoint disappears (R-16) |
| 0.20 | 2026-12-20 | R. Welling (with Claude) | `UploadWorker` pauses a target whose endpoint is not found (FDS-10.2, REQ-F-172); TDS-R-15 mitigation follows |
| 0.21 | 2026-12-20 | R. Welling (with Claude) | ADR-0012: `UplinkMessagePayloadBuilder` and `CustomEndpointConfig` (FDS-10.6, REQ-F-173, REQ-C-013); TDS-9.5 and TDS-9.6 built for release 1.2 |
| 0.22 | 2026-12-20 | R. Welling (with Claude) | TDS-R-13: a Mac is available (doc 08 I-11) |
| 0.23 | 2026-12-20 | R. Welling (with Claude) | `UploadWorker` classifies answers by the success rule of FDS-10.2 and sends uploads without following redirects (REQ-F-174) |
| 0.24 | 2026-12-20 | R. Welling (with Claude) | `UploadWorker` pauses on 401/403 too and ends a pause when the target's settings change (FDS-10.2, REQ-F-172) |
| 0.25 | 2026-12-20 | R. Welling (with Claude) | ADR-0011 accepted: `TtsKeyLookup` (`auth_info`), `ProfileFieldSpec` paste rule, `ProfileService` export with the key by explicit choice and the devices heard |
| 0.26 | 2026-12-20 | R. Welling (with Claude) | ADR-0014: every interface a module of its own — §2.1, §3 interface modules TDS-3.13…3.25 with selection by the build and instances per binding, §4.2 `InterfaceModule` and `NodeSource`, §4.4 adapters in the format libraries, new §6.4 radio node (RFM95), TDS-R-16/17 |
| 0.27 | 2026-12-20 | R. Welling (with Claude) | Position at the reception time and live view (REQ-F-179…182): `GeoTagger` and `TrackStore` (TDS-4.3), `PositionAt` and `DeliveryDelay` rules (TDS-4.5), `fix` table and `position_method`/`delivery_delay_ms` (TDS-5.1), settling writes the outbox rows (TDS-5.2), `PointLayer` live and late looks (TDS-7.3), arrival on the GNSS time scale (TDS-10.5), TDS-R-18 |
| 0.28 | 2026-12-20 | R. Welling (with Claude) | Review of rev 0.27: `Exporters` stream the optional track from the `fix` table into GeoJSON (FDS §3.6); §13 a provisional position settles in a second transaction |
| 0.29 | 2026-12-21 | R. Welling (with Claude) | Nodes of an application (REQ-F-183, FDS-1.7): `DevicesHeard` counts every uplink per device before the device filter; table `device_heard`; `Statistics` lists the devices heard; traceability |
| 0.30 | 2026-12-22 | R. Welling (with Claude) | ADR-0013 accepted: new building block `proxy-client` (TDS-3.26); `source-tts-proxy` and `source-chirpstack-proxy` described, from WP-4.6; build matrix; traceability |
| 0.31 | 2026-12-22 | R. Welling (with Claude) | TDS-9.7: Android is developed on the same Mac as iOS, which needs the Android SDK there |
| 0.32 | 2026-12-22 | R. Welling (with Claude) | Consistency review: `proxy-client` in the layer diagram and module range, with a 45 s timeout (TDS-6.2) and *Error* only before the proxy's first answer; `UplinkAdapter.deviceOf`, since proxy items have no topic (TDS-4.4); stream code masked in logs (TDS-10.2); threat table follows ADR-0011 D3 (*Include key*) |
| 0.33 | 2026-12-22 | R. Welling (with Claude) | TDS-9.2: a refused notification permission does not prevent the start; coarse and fine location requested together; clipboard read only on *Paste* (FDS-2.1, FDS-12.1) |
| 0.34 | 2026-12-22 | R. Welling (with Claude) | TDS-6.4: relation to the controlled node of ADR-0015 (*Proposed*); traceability REQ-F-186…189 |
| 0.35 | 2026-12-22 | R. Welling (with Claude) | ADR-0015 accepted: TDS-6.4 and traceability |
| 0.36 | 2026-12-22 | R. Welling (with Claude) | Upload is the only connection to ttnmapper.org (REQ-C-014): `OverlayTileLayer` removed (TDS-7), TDS-5.2 rows of a target the build does not have, `UploadWorker` with a target that does not answer, TDS-R-15; custom-endpoint targets decided for release 1.0 |
| 0.37 | 2026-12-22 | R. Welling (with Claude) | Position per node (FDS-4.6, REQ-F-190/191): `PayloadPosition` (TDS-4.4), `GeoTagger`, `SessionController`, `ProfileService`, `Statistics` and `AlertEngine` (TDS-4.3), `profile.position_modes` and `measurement.no_position_reason` (TDS-5.1), service type `connectedDevice` for sessions without the app's position (TDS-9.1), TDS-R-19 |
| 0.38 | 2026-12-22 | R. Welling (with Claude) | Design review of 2026-12-22 ([review](reviews/2026-12-22-design-review.md)): recovery step at start-up, rows under way are sent again, `discard` and *Upload again* (TDS-4.3, TDS-5.2); upload workers in the application scope; one writer, SQL for SQLite 3.18, pragmas per connection, `auto_vacuum` (TDS-2.3, TDS-5.1); schema completed (`target_state`, `binding_id`, `reception_time`, quality in `fix`, profile and session fields); port for upload targets, two targets with two modules each (TDS-3, TDS-4.2); connectivity without a probe host and with the kind of network (TDS-6.3); redaction of whole keys and known secrets (TDS-10.2); nothing moves to a new phone, unreadable secret = not set (TDS-5.4, TDS-5.5); certificates on Linux and the TLS interface of the MQTT library (TDS-6.1); looks in the renderer (TDS-7.3); touch keyboard, QR code, session bar (TDS-8); `ACCESS_SURFACE`, sound switch and GNSS tile (TDS-9.2); kiosk exit, shut down, export folder, watchdog, repacking (TDS-9.3); replay only in `testing` and the developer tool (REQ-C-015); API 26 in CI |
| 0.39 | 2026-12-22 | R. Welling (with Claude) | TDS-9.2: start from the car while the phone is locked (REQ-F-120) |
| 0.40 | 2026-12-22 | R. Welling (with Claude) | §13, TDS-R-1: 15 fps on both displays of the Raspberry Pi 4 (REQ-NF-003) |
| 0.41 | 2026-12-22 | R. Welling (with Claude) | ADR-0016: the LoRaWAN stack and the radio stay outside the mapper — TDS-3.21 `node-rfm95` withdrawn, new TDS-3.27 `node-link` and TDS-3.28 `node-socket`, §6.4 rewritten as the node interface, TDS-R-16 moves to the node program |
| 0.42 | 2026-12-22 | R. Welling (with Claude) | Position sources are interface modules (ADR-0014 D6): new TDS-3.29 `position-android`, TDS-3.30 `position-fused`, TDS-3.31 `position-serial` for a receiver on a shield or on USB; gpsd dropped (TDS-6.4, 9.3, 9.4). Raspberry Pi 3B: memory budget, TDS-R-20. The replay tool stands outside `app/` (TDS-2.1, TDS-3.8) |
| 0.43 | 2026-12-22 | R. Welling (with Claude) | The node interface is a contract of its own, document 11: TDS-3.27, §6.4 |
| 0.44 | 2026-12-22 | R. Welling (with Claude) | WP-2.1, step 1: versions of Kotlin, AGP and Gradle pinned (§11, TDS-OP-2); the ABI check needs an Android SDK (§3) |
| 0.45 | 2026-12-22 | R. Welling (with Claude) | WP-2.1, step 2: Compose Multiplatform 1.13.0, `compileSdk` 37.1 with the first Compose library (TDS-9.1, TDS-OP-2 closed); command, menu entry and icon of the desktop package (TDS-9.3); convention plugins (§3) |
| 0.46 | 2026-12-22 | R. Welling (with Claude) | WP-2.1, step 3: iOS 15.0 as deployment target, build script, icon and runner of the iOS skeleton (TDS-9.7); jpackage's own menu entry removed from the package (TDS-9.3) |
| 0.47 | 2026-12-23 | R. Welling (with Claude) | WP-2.1, step 4: naming rule for interface modules, what the check of the dependency graph covers (§3), first form of `InterfaceModule` with `InterfaceKind.prefix` (TDS-4.2) |
| 0.48 | 2026-12-23 | R. Welling (with Claude) | First measurements on the Raspberry Pi 3B: rendering, memory, start time, and the wait for D-Bus after booting (TDS-9.3, TDS-R-20) |
| 0.49 | 2026-12-23 | R. Welling (with Claude) | The package contains class archives of the JVM (TDS-9.3, TDS-R-20) |
| 0.50 | 2026-12-23 | R. Welling (with Claude) | WP-2.2: ports and rules as built (TDS-4.2, TDS-4.5): `build` of an upload target gets the session, for the installation id of the recording; class archives are made at the place of installation (TDS-9.3) |
| 0.51 | 2026-12-23 | R. Welling (with Claude) | WP-2.3: adapters as built (TDS-4.4): `JsonFields` instead of generated classes, `ProfileFieldSpec`; `fieldSpec` and `create` of `InterfaceModule` come with WP-2.7 |
| 0.52 | 2026-12-23 | R. Welling (with Claude) | WP-2.4, first step (TDS-7.3): lines, gateways and points are one picture, drawn in the background and moved by each frame; frame rates of the Raspberry Pi 3B and 4; the Pi 4 draws with its graphics chip by default |
| 0.53 | 2026-12-23 | R. Welling (with Claude) | Raspberry Pi 3B primary target: frame rates on the kiosk with shared memory, now part of the design (TDS-7.3, 9.3); one kiosk layout; TDS-R-1 updated |
| 0.54 | 2026-12-23 | R. Welling (with Claude) | New `tools/map-trial` (TDS-3.32), which measures the map on a phone; `compileSdk` 37.2 (TDS-9.1, TDS-OP-2); TDS-7.3: a draft picture while the map moves, because points and lines were missing on much of a moving map; frame rates measured again on the phone and the Pi 4 |
| 0.55 | 2026-12-23 | R. Welling (with Claude) | TDS-7.3: the draft picture leaves out lines above 5 000 and is drawn in strips; the Pi 4 and the Raspberry Pi 3B measured again, both within REQ-NF-003 |
| 0.56 | 2026-12-23 | R. Welling (with Claude) | New module `power-status` (TDS-3.33) and port `PowerSource` for the UPS of a kiosk (ADR-0014 D7, document 12) |
| 0.57 | 2026-12-23 | R. Welling (with Claude) | TDS-7.3: replaced pictures give their memory back at once (155 MB instead of 278 on the Raspberry Pi 3B), changed gateways are drawn on top, the sharp picture is drawn less often, a draft again when zooming ends; measured on the phone and both Pis |
| 0.58 | 2026-12-23 | R. Welling (with Claude) | TDS-6.4: set-up of a node, how a key passes through, content and state, node program for the LoStik (document 11, interface version 0.2); TDS-9.3: ending on `SIGTERM`; TDS-5.3: `DetailLevel` of settings and profile fields (REQ-F-197, *Proposed*) |
| 0.59 | 2026-12-23 | R. Welling (with Claude) | TDS-5.3: `DetailLevel` accepted (REQ-F-197) |
| 0.60 | 2026-12-23 | R. Welling (with Claude) | TDS-4.1: `Dbm` is the power as reported (REQ-F-198) |
| 0.61 | 2026-12-23 | R. Welling (with Claude) | TDS-8 *Theme*: how *Auto* is resolved, `isNight` in `core` for the kiosk (FDS-12.3) |
| 0.62 | 2026-12-23 | R. Welling (with Claude) | TDS-9.3: dimming the display of the kiosk through logind (REQ-F-199) |
| 0.63 | 2026-12-23 | R. Welling (with Claude) | TDS-9.3: dimming tried on the Raspberry Pi 3B, it works (REQ-F-199) |
| 0.64 | 2026-12-23 | R. Welling (with Claude) | TDS-11: caches, retries and triggers of CI |
| 0.65 | 2026-12-23 | R. Welling (with Claude) | TDS-7.2 as built: loading and keeping map tiles, new port `TilePort` (TDS-4.2) and library `net` with `HttpTiles` (TDS-3.3, 6.2); the draft alone while the map moves at another zoom (TDS-7.3); measured with tiles from the disk; `TieredStopAtLevel` and `MALLOC_MMAP_THRESHOLD_` on the desktop (TDS-9.3); Okio |
| 0.66 | 2026-12-23 | R. Welling (with Claude) | TDS-7.2 and 7.3: the greyscale and night styles as built, applied once per tile instead of at draw time; the attribution is part of `MapView` |
| 0.67 | 2026-12-23 | R. Welling (with Claude) | TDS-7.3: the night style and the attribution cost no speed on the Pi 3B and the Galaxy S9; a light edge along blue and black lines at night |
| 0.68 | 2026-12-23 | R. Welling (with Claude) | TDS-7.3: gateways that overlap, their ids and taps, as built |
| 0.69 | 2026-12-23 | R. Welling (with Claude) | TDS-7.3: zoom buttons, and two fingers on the kiosk; TDS-9.3 refers to it |
| 0.70 | 2026-12-24 | R. Welling (with Claude) | TDS-7.3: the own position and following, as built; the map keeps within its edges |
| 0.71 | 2026-12-24 | R. Welling (with Claude) | TDS-7.3: following measured on the phone and both Raspberry Pis; the next picture begins earlier |
| 0.72 | 2026-12-24 | R. Welling (with Claude) | TDS-7.3: swipe, double tap and the slide of a settling point, as built; the Pi 3B measured again full-screen |
| 0.73 | 2026-12-24 | R. Welling (with Claude) | TDS-7.3: approved pictures of the map |
| 0.74 | 2026-12-24 | R. Welling (with Claude) | TDS-7.3: the map in the direction of travel (REQ-F-200) |
| 0.75 | 2026-12-24 | R. Welling (with Claude) | WP-2.5, the storage as built: ports for sessions, track and profiles (TDS-4.2); index with the id, `gateway.accuracy`, stored words and flag bits, the drivers (TDS-5.1); switching the override off also withholds given-up rows (TDS-5.2); settings in one file of our own on every platform, without `multiplatform-settings` (TDS-5.3, TDS-12); one file form for the installation id (TDS-5.5) |
| 0.76 | 2026-12-24 | R. Welling (with Claude) | TDS-7.3, *Follow rotation* as built: from 10 degrees on; the last sharp picture stands in after a bend; turned tiles overlap by a pixel; measured on the Galaxy S9 |
| 0.77 | 2026-12-24 | R. Welling (with Claude) | TDS-3.31, §9.1, §9.3: the serial receiver by document 13: only read, with the lock on, `IN_USE`; height above mean sea level on Android |
| 0.78 | 2026-12-24 | R. Welling (with Claude) | TDS-9.1: controls and texts take the `safeDrawing` insets |
| 0.79 | 2026-12-24 | R. Welling (with Claude) | TDS-6.4: the channels of a connected node come from its last *state* (REQ-F-201) |
| 0.80 | 2026-12-24 | R. Welling (with Claude) | WP-2.6 built: `CurrentPosition`, `SessionEvent`, `UploadControl`, `EventStore`, `merge` and `update` (TDS-2.3, 4.2, 4.3); `messages` ends after `disconnect` (TDS-6.1); which fixes set the GNSS time scale (TDS-10.5) |
| 0.81 | 2026-12-24 | R. Welling (with Claude) | WP-2.7 built: `ReconnectingLink` in `core` on the new port `LinkTransport`, which `MqttTransport` in `net` implements with HiveMQ (was `MqttLink`; TDS-3.3, 3.16, 3.17, 6.1); `NetworkSourceModule`, `NodeModule` and `NodeSource` instead of `fieldSpec` and `create` (TDS-4.2); `ConnectionTest` (TDS-4.3); the tests have a small broker of their own and in CI a Mosquitto, without Testcontainers (TDS-11) |
| 0.82 | 2026-12-24 | R. Welling (with Claude) | WP-2.8 built: the ports of the uploads (`UploadTargetPort`, `UploadTargetModule`, `HttpPort.release`, `OutboxStore`, new `TargetStateStore`, TDS-4.2), `UploadWorkers`, `UploadChoices` and `CustomEndpoint` (TDS-4.3), `silent_in_a_row` (TDS-5.1), the names of the settings and secrets (TDS-5.3), a socket timeout for uploads (TDS-6.2), connectivity without confirmation by a connection, with a LAN without default route and on other desktops (TDS-6.3); the ttnmapper.org target is built (upload gate, TDS-3) |
| 0.83 | 2026-12-24 | R. Welling (with Claude) | New tool `tools/ingress-conformance` (TDS-3.34) for TC-UP-15 |
| 0.84 | 2026-12-24 | R. Welling (with Claude) | WP-2.9: the replay tool as built (TDS-4.6, TDS-9.4): `Timeline`, a broker of its own for `local` instead of Mosquitto in a container; `FakeBroker` moves to `testing` |
| 0.85 | 2026-12-24 | R. Welling (with Claude) | WP-2.10: TDS-8 as built: `AppLayout` and `AppFrame` instead of `WindowSizeClass`, `Phrase`, `SunTheme`, `ScreenModel`, a check of its own for texts in the code, approved pictures of the screens; dependency for tests PDFBox |
| 0.86 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, first step: TDS-3.31 and §9.3 as built; §4.2: `PositionSourceModule`, `faulty`, `InterfaceDeps.builtAt`; TDS-7.3: the 10 degrees of *Follow rotation* confirmed by a real drive |
| 0.87 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, second step, as built: TDS-5.3 more keys, `tomlj` instead of `tomlkt`; TDS-5.4 when the keyring is used and what happens when it fails; TDS-9.3 the module `jdk.security.auth`; TDS-10.2 log files of our own instead of Kermit on the desktop; §12 |
| 0.88 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, third step, as built: TDS-10.1 wiring by hand with `Mapper` instead of Koin; TDS-9.3 the order of the start, one copy, the window of the kiosk without a frame; TDS-5.3 two notes of the app; TDS-5.4 only a session bus that the system names; §12 Java modules, without Koin |
| 0.89 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step, as built: TDS-8 the map screen, its model and what it costs on both Raspberry Pis; TDS-2.3 a read after the end of the database |
| 0.90 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step: the drive view as built (TDS-8), dark at night on every platform by `sunThemeOf`; `HomeModel` instead of `DriveViewModel`; `MeasurementStore.newestPlace` for the place of the sun |
| 0.91 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step: the profiles as built: `ProfileService` split from `ProfileLinking`, `KeyLookup` with its answers, `HttpPort.get`, `NetworkSourceModule.keyLookup` (TDS-4.2, 4.3); `ProfileForm`, `KeyCheck`, `NodeSearch` and `ProfileEditor` (TDS-8); the frame leaves room for the keyboard |
| 0.92 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step, transfer of profiles as built: `ProfileJson`, `CertificateReader` (TDS-4.3), `ProfileTransfer`, `AuthorityFile`, `qrCode` in place of `QrEncoder`, the port `UserFiles` (TDS-8), the dialogs of the desktop (TDS-9.3); ZXing 3.5.4 |
| 0.93 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step, the settings as built: `SettingsModel`, its pages and forms (TDS-8); `OwnMap`, `OwnMapStore`, the limit of `TileStore` can change (TDS-7.2); more keys (TDS-5.3) and the secret `map.own.address`; `Mapper` gives the receivers, the secrets and the endpoint |
| 0.94 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step: `AlertWatch` and `NodeHints` in `core` (TDS-4.3), `SessionEvent.SendsPosition` names the session and the profile; `Ways`, `EndedSession`, the events of the banners (TDS-8) |
| 0.95 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step, About and diagnostics as built: `EventType`, `bugReport` in `core` (TDS-4.3), `DiagnosticsModel`, `AboutScreen` and the list of libraries (TDS-8), `UserFiles.savePacked` (TDS-9.3) |
| 0.96 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fifth step: TDS-9.3 opens the files while the window comes, start times of the whole app on both Pis, the class archive from a kiosk start, and a map of the build computer for scripts that start the app |
| 0.97 | 2026-12-26 | R. Welling (with Claude) | TDS-7.3: the track of the session, `SessionEvent.Moved` (REQ-F-202). TDS-9.3: the class archive without the network classes, start time with the package of CI, response time and memory of the whole app on both Pis |
| 0.98 | 2026-12-26 | R. Welling (with Claude) | WP-2.12, first step, as built: TDS-3.29, §4.2 `hasPorts`, TDS-5.4 `KeystoreSecrets`, TDS-8 the step of the permissions, `SessionStatus`, `SystemParts` and what stops while nothing can be seen, TDS-9.1 with the build type `trial` and the rules for R8, TDS-10.2 `LogFiles` for Android too |
| 0.99 | 2026-12-26 | R. Welling (with Claude) | WP-2.12, second step, as built: TDS-8 *First start* and the port `CodeCamera`, TDS-9.1 `PhoneCamera`, `CAMERA` |
| 0.100 | 2026-12-26 | R. Welling (with Claude) | WP-2.12, third step, as built: new building block `phone-position` (TDS-3.35), module `position-fused` (TDS-3.30), the dimension `services` with `foss` and `play` (TDS-9.1, TDS-9.5), and a module for one variant only (`interfacesOf`) |
| 0.101 | 2026-12-26 | R. Welling (with Claude) | WP-2.12, fourth step, as built: `PacketCue` and `cuePackets` in `core`, `PhoneCue` on Android (TDS-9.1) |
| 0.102 | 2026-12-26 | R. Welling (with Claude) | WP-2.12, fifth step, as built: `DisplaySettings.keepScreenOn` and `Modifier.keepScreenOn` of Compose (TDS-9.1); the desktop needs a default of its own (TDS-9.3) |
| 0.103 | 2026-12-27 | R. Welling (with Claude) | WP-2.12, sixth step, as built: `FileSharing`, `PhoneSharing` and `SharedFiles` (TDS-9.1) |
| 0.104 | 2026-12-27 | R. Welling (with Claude) | WP-2.12, seventh step, as built: `NetworkProviderSource` and `approximatePosition` (TDS-3.29, TDS-9.1, TDS-10.1) |

Related: [02 Requirements](02-requirements.md), [03 FDS](03-fds.md),
[04 GUI design](04-gui-design.md), [06 Test plan](06-test-plan.md),
[07 Implementation plan](07-implementation-plan.md), decisions in
[adr/](adr/).

Identifiers: **TDS-n.m** = design element (module, component, mechanism).

---

## 1. Introduction

### 1.1 Purpose and scope

This document describes *how* Things Mapper is built: the module structure,
the interfaces between layers, the data model, the protocol adapters, the
map renderer, the platform shells, the cross-cutting mechanisms (security,
logging, configuration) and the build and release pipeline. It is the
blueprint for phase 2 and 3 of the implementation plan.

### 1.2 Design drivers

| Driver | Source | Architectural answer |
|---|---|---|
| One core for phone, car, desktop, kiosk — and iOS later | REQ-NF-040, REQ-P-005 | Kotlin Multiplatform; all logic in common code behind ports ([ADR-0002](adr/ADR-0002-technology-stack.md)) |
| No measurement lost; an upload not sent is shown as such | REQ-NF-010, REQ-F-082 | Store-first pipeline, transactional outbox, recovery step at start-up ([ADR-0005](adr/ADR-0005-storage-and-outbox.md), TDS-5.2) |
| Ordered, bounded processing | REQ-F-045 | Single pipeline actor with a bounded channel |
| Same map on Compose and on a car `Surface` | REQ-F-120, REQ-F-064 | Own raster-tile renderer drawing through a `DrawTarget` abstraction ([ADR-0003](adr/ADR-0003-map-rendering.md)) |
| TLS by default, secrets never leak | REQ-NF-020, REQ-NF-021 | Secure-storage port, redaction at the logging sink, TLS-first clients |
| Runs on a Raspberry Pi 3B with 1 GB, and on a Pi 4 without a GPU driver stack | REQ-P-004, REQ-C-008 | Compose for Desktop with Skia software rendering fallback; no OpenGL-only libraries |
| Testable without hardware | REQ-F-140, REQ-NF-041, REQ-C-015 | Ports have test implementations in the module `testing`, which no app package contains; separate replay tool |
| No proprietary SDK in the core | REQ-C-003 | GMS only in the `play` variants, under additional permission (a); no ad, analytics or tracking SDK in any variant |
| Free edition with ads, Paid edition without ads and with Android Auto, otherwise identical | REQ-F-150…162 | Edition as build-time constant; ads behind the `AdProvider` port in module `ads`; car service in the `paid` source set only (TDS-9.5, [ADR-0007](adr/ADR-0007-editions-and-monetisation.md)) |
| Cost awareness and voluntary support without tracking | REQ-F-163…167, REQ-C-011 | Signed funding file with the sponsor-catalogue verifier; module `support` with store billing only in the `play` variants (TDS-9.6, [ADR-0008](adr/ADR-0008-cost-awareness-and-support.md)) |
| Shared parts developed and tested as libraries, reused by every shell | REQ-NF-045 | Libraries in a Gradle build of their own (`lib/`), shells in `app/` joined as a composite build; contract test suites per port ([ADR-0009](adr/ADR-0009-shared-libraries.md)) |
| iOS development possible on a Mac from phase 2, proved in CI | REQ-P-010 | iOS shell in `app/ios-kit` (Kotlin) and `app/ios/` (XcodeGen project); direct framework integration; skeleton built and tested on every pull request ([ADR-0010](adr/ADR-0010-ios-development-setup.md), TDS-9.7) |

### 1.3 Decisions

| ADR | Decision |
|---|---|
| [ADR-0001](adr/ADR-0001-license.md) | GPL-3.0-only for the repository |
| [ADR-0002](adr/ADR-0002-technology-stack.md) | Kotlin Multiplatform + Compose Multiplatform; Android Auto via Car App Library |
| [ADR-0003](adr/ADR-0003-map-rendering.md) | Own lightweight raster map renderer with `DrawTarget` abstraction; MapComposeMP as fallback for Compose shells |
| [ADR-0004](adr/ADR-0004-car-platform.md) | Android Auto first, POI category with app-drawn map, IoT fallback |
| [ADR-0005](adr/ADR-0005-storage-and-outbox.md) | SQLDelight database, transactional outbox for uploads |
| [ADR-0006](adr/ADR-0006-mqtt-client.md) | MQTT port with HiveMQ MQTT Client as JVM/Android implementation |
| [ADR-0007](adr/ADR-0007-editions-and-monetisation.md) | Free (ads) and Paid (no ads, Android Auto) editions; sponsor catalogue as the only ad source; licence route L-A with a GPLv3 §7 additional permission |
| [ADR-0008](adr/ADR-0008-cost-awareness-and-support.md) | Cost page, *Why this update* release notes, yearly thank-you card, voluntary support (store billing or GitHub Sponsors), Paid price €6, no commercial services |
| [ADR-0009](adr/ADR-0009-shared-libraries.md) | Shared code as libraries in the Gradle build `lib/`, tested on every target; the shells in `app/` include it as a composite build; Xcode links one Kotlin framework |
| [ADR-0010](adr/ADR-0010-ios-development-setup.md) | iOS shell as `app/ios-kit` + XcodeGen project `app/ios/`; direct integration via `embedAndSignAppleFrameworkForXcode`; Free and Paid targets; signing outside the repository; skeleton in CI from WP-2.1 |
| [ADR-0014](adr/ADR-0014-interfaces-as-modules.md) | Every interface — network source, node, upload target, position source — a module of its own, selected by the build's interface list; instances per binding, so several nodes can run at once later |
| [ADR-0016](adr/ADR-0016-node-interface.md) | The mapper is independent of the node: an unconnected node is the base case, a connected one is reached through one node interface; no LoRaWAN stack or radio driver in the mapper |

## 2. Architecture overview

### 2.1 Layers

```mermaid
flowchart TB
    subgraph Shells["Shells (platform code)"]
        AND[android: phone app,<br/>foreground service,<br/>Car App service]
        DESK[desktop: Compose for Desktop,<br/>kiosk, systemd]
        IOS[ios: Xcode app + ios-kit,<br/>skeleton from WP-2.1]
    end
    subgraph UI["ui (Compose Multiplatform, common)"]
        SCREENS[screens · view models · theme · adaptive layouts]
    end
    subgraph Core["core (common Kotlin)"]
        DOM[domain model]
        UC[use cases: SessionController,<br/>MeasurementPipeline, UploadWorker,<br/>GatewayRegistry, Statistics]
        PORTS[ports: LinkPort, PositionSource,<br/>MeasurementStore, OutboxStore,<br/>SecretStore, SettingsStore, Clock, Log]
        ADAPT[adapter port and registry,<br/>GenericJson]
        RULES[rules: level, gateway, normalisation]
    end
    subgraph Infra["infrastructure modules (common + expect/actual)"]
        DATA[data: SQLDelight, settings, secrets]
        NET[net: MQTT (HiveMQ), HTTP (Ktor),<br/>connectivity, TLS]
        MAP[map: model, tiles, cache, renderer]
    end
    subgraph IF["interface modules (one per interface, chosen by the build, ADR-0014)"]
        SRC[network sources:<br/>TTS MQTT, ChirpStack MQTT,<br/>TTS proxy, ChirpStack proxy]
        NODE[nodes:<br/>unconnected; later connected<br/>over a socket, USB, Bluetooth LE]
        POS[position sources:<br/>the phone's own GPS,<br/>serial port: shield or USB]
        TGT[upload targets:<br/>TTN Mapper TTS, TTN Mapper ChirpStack,<br/>custom v3, custom v4]
        BB[building blocks:<br/>format-tts, format-chirpstack,<br/>format-ingress-v4, proxy-client,<br/>node-link]
    end
    REPLAY[replay tool: a program of its own<br/>for developers, no part of the applications]
    AND --> UI
    DESK --> UI
    AND --> Core
    DESK --> Core
    IOS --> Core
    REPLAY --> Core
    UI --> Core
    UI --> MAP
    Core --> PORTS
    DATA -. implements .-> PORTS
    NET -. implements .-> PORTS
    MAP --> NET
    IF -. implements .-> PORTS
    IF --> NET
```

Dependency rule: arrows point inwards. `core` depends on nothing but the
Kotlin standard library, `kotlinx.coroutines`, `kotlinx.serialization`,
`kotlinx.datetime` and `kotlinx.io`. Infrastructure modules implement the
core's ports. Shells wire everything together (dependency injection) and own
the platform lifecycle.

Interface rule ([ADR-0014](adr/ADR-0014-interfaces-as-modules.md)): every
interface to the outside is a module of its own that only the shells' build
lists name; nothing else depends on an interface module (§3, *Interface
modules*).

Build rule ([ADR-0009](adr/ADR-0009-shared-libraries.md)): `core`, the
infrastructure modules, `ui`, `ads`, `support` and `testing` are libraries
in the Gradle build `lib/`; the shells form the build `app/`, which includes
`lib/` as a composite build. `app/` depends on `lib/`, never the reverse, so
every library builds and is tested without any shell.

### 2.2 Runtime views

**Android phone.** One process. `MainActivity` hosts the Compose UI.
`MappingService` (foreground, type `location`) keeps the process alive while
a session runs; the `SessionController` and the upload workers live in the
application scope (TDS-10.1); the UI observes the same singleton state
through the DI graph, so the activity can be destroyed and recreated freely.
The Car App `Session`/`Screen`s run in the same process and observe the same
state.

**Linux desktop / Raspberry Pi.** One JVM process started by the user or —
on the kiosk — by a systemd user unit that the graphical session starts
(TDS-9.3); the Compose window is the only UI; the session lives as
long as the process. Optional embedded status HTTP server.

**Replay tool.** A program of its own for developers, outside the data
collection applications: it stands in `tools/`, not in `app/`, and uses
`core`, `net` and `testing` without `ui`. To the applications it looks like
a broker and a GPS receiver; no app package contains it (REQ-C-015).

### 2.3 Threading and concurrency model (TDS-2.3)

- Everything is `kotlinx.coroutines`. Blocking I/O (SQLite, sockets) runs on
  `Dispatchers.IO`; UI state is exposed as `StateFlow` and collected on the
  main dispatcher.
- **Pipeline actor:** `MeasurementPipeline` owns a
  `Channel<RawMessage>(capacity = 1000, onBufferOverflow = DROP_OLDEST)`
  with an `onUndeliveredElement` hook that increments the *dropped* counter;
  a single coroutine consumes it, so processing is strictly ordered. A
  session has one pipeline for all its bindings.
- **Fix selection** (`CurrentPosition`) runs in a coroutine of its own and
  publishes an immutable `PositionState` via `StateFlow`. The sources run
  while somebody collects its fixes: a session, or the map with the own
  position. The session puts them in the `TrackStore` (FDS-4.5), which the
  pipeline reads. Provisional measurements settle inside the pipeline actor,
  woken by a new fix or a 2 s timer.
- **One writer:** every write transaction of the process — pipeline, track,
  upload results, devices heard, profiles, recovery — runs on one dispatcher
  with a parallelism of 1 (`DbWriter`). With a single writer a transaction
  never meets a database that changed since it began, so SQLite has no
  reason to answer *busy*; reads use their own connections (WAL) and never
  turn into writes. A read that meets the closed database, because a window still
  shows while the app ends, ends like a cancellation. A *busy* that comes from outside (a copy tool on the Pi)
  is waited for up to 5 s and tried once more; after that the session ends
  in *Error* (FDS §6).
- **Upload workers:** one per target, in the application scope, because they
  also send what an interrupted session left and what *Upload again*
  releases (FDS-10.2). Each is a coroutine with a semaphore of 2 in-flight
  requests, woken by a `Channel<Unit>` (conflated) on new outbox rows,
  backoff timers and network events. A worker has work only while such rows
  exist; on *Stop* the `SessionController` asks it to finish the requests
  under way and sets the rest to `DISCARDED` (TDS-5.2).
- **Map rendering:** the renderer is pure and synchronous; Compose calls it
  from the draw phase; the car surface renderer calls it from a dedicated
  render thread at ≤ 30 fps.
- No global mutable singletons: state lives in objects created by the DI
  graph with explicit scopes (application, session).

## 3. Module structure (TDS-3)

Gradle builds (ADR-0009): **`lib/`** holds the libraries — modules
TDS-3.1…3.5, 3.9…3.11 and the interface modules with their building blocks,
TDS-3.13…3.31 (ADR-0014) — and **`app/`** holds the shells TDS-3.6, 3.7 and
3.12. The replay tool (TDS-3.8) is no shell and has a small build of its
own, **`tools/replay/`** (convention `thingsmapper.jvm-tool`), that includes `lib/` in the same way; the map
trial (TDS-3.32) stands in `tools/` too and is built with `app/`;
`tools/ingress-conformance` (TDS-3.34) is a script without a build. The
Xcode project of the iOS shell, `app/ios/`, is not a Gradle module
(TDS-9.7). Every library builds for `jvm` (Linux desktop and Pi), `android`,
`iosArm64` and `iosSimulatorArm64`. Apple targets build on macOS hosts only;
the Android target is enabled where an Android SDK is configured. CI has
both, so every pull request covers every target.

| Module (TDS id) | Build | Type | Targets | Contents |
|---|---|---|---|---|
| `core` (TDS-3.1) | lib | KMP library | android, jvm, iOS | Domain, ports (including `InterfaceModule`, `NodeSource` and `UploadTargetPort`), use cases, adapter registry and `GenericJsonAdapter`, rules, statistics, exporters (CSV/GeoJSON) |
| `data` (TDS-3.2) | lib | KMP library | android, jvm, iOS | SQLDelight schema and repositories, settings, secret store expect/actual |
| `net` (TDS-3.3) | lib | KMP library | android, jvm, iOS (HTTP only until WP-4.1) | MQTT port implementation (HiveMQ on JVM/Android), Ktor HTTP client, TLS helpers, connectivity monitor. So far it holds the tile client `HttpTiles` (WP-2.4) and `MqttTransport` (WP-2.7), in a source set that the JVM and Android share |
| `map` (TDS-3.4) | lib | KMP library | android, jvm, iOS | Map model, projection, tile source/cache, renderer, `DrawTarget` implementations (Compose, Android Canvas) |
| `ui` (TDS-3.5) | lib | Compose Multiplatform library | android, jvm, iOS | Screens, view models, theme, navigation, resources (strings), icons, touch keyboard of the kiosk, QR code for display (`qrCode`) |
| `android` (TDS-3.6) | app | Android application | android | `Application`, `MainActivity`, `MappingService`, notifications, permissions, position from the car (`paid` only), packet sound and vibration, QR scanner, keep screen on, Car App service and screens (`paid` source set only), build variants `free`/`paid` × `foss`/`play` (TDS-9.5) |
| `desktop` (TDS-3.7) | app | JVM application | jvm | `main()`, window/kiosk, config file, systemd unit, packaging, status server, export folder and USB volume, exit and shut down |
| `tools/replay` (TDS-3.8) | tools | JVM application | jvm | The commands `record`, `publish`, `track` and `local` (TDS-9.4); a developer tool, outside the applications and distributed apart from them (REQ-C-015) |
| `tools/map-trial` (TDS-3.32) | tools | Android application | android | Measures the map renderer on a phone (WP-2.4, TC-P-03): the same scene and movements as the task `mapTrial` of `desktop`, which uses its folder `src/common`; tiles made up, or from `tile-server.py` on the computer at the cable, for which it has the network permission; a developer tool, outside the applications (REQ-C-015). Built and checked with `app/`, where an Android SDK is configured |
| `tools/ingress-conformance` (TDS-3.34) | tools | Python script, no build | any computer with Docker | Asks the real ingress API, built from its source in a container, what it answers to our uploads (TC-UP-15); reaches this computer only, and nothing of the server's code is in the repository; a developer tool, outside the applications (REQ-C-015) |
| `testing` (TDS-3.9) | lib | KMP library (test fixtures) | all | Fixture messages, recordings, fake ports, `ReplayLink` and `ReplayPositionSource`, golden files, contract test suites per port (ADR-0009 D5); only test source sets and `tools/replay` depend on it (TC-DS-08) |
| `ads` (TDS-3.10) | lib | KMP library | android, jvm, iOS | `AdProvider` port, `AdPolicy`, `NoAdProvider`, `SponsorAdProvider` (TDS-9.5) |
| `support` (TDS-3.11) | lib | KMP library | android, jvm, iOS | `FundingRepository`, `StartScreenPolicy`, `YearlyCardPolicy`, `SupportPort`; providers: Play Billing (Android `play` variants), external link (`foss`, desktop), StoreKit (iOS later) (TDS-9.6) |
| `ios-kit` (TDS-3.12) | app | KMP module (Apple framework) | iOS | Kotlin side of the iOS shell: builds the one static framework `ThingsMapperKit` that the Xcode project links; exports the library API for Swift and/or provides the Compose entry `MainViewController()`; iOS wiring and iOS-only port implementations (phase 4) (TDS-9.7, ADR-0010) |
| `format-tts` (TDS-3.13) | lib | KMP library (building block) | android, jvm, iOS | `TtsV3Adapter` with the Packet Broker rules, its `ProfileFieldSpec` and paste rule, `TtsKeyLookup` on the `net` HTTP client (FDS §3.2.1, FDS-1.2) |
| `format-chirpstack` (TDS-3.14) | lib | KMP library (building block) | android, jvm, iOS | `ChirpStackV4Adapter`, its `ProfileFieldSpec`, v3 detection and the optional `ChirpStackV3Adapter` (FDS §3.2.2) |
| `format-ingress-v4` (TDS-3.15) | lib | KMP library (building block) | android, jvm, iOS | `IngressPayloadBuilder`, `IngressCheck` (FDS-10.3, FDS-10.5), golden files |
| `phone-position` (TDS-3.35) | lib | KMP library (building block) | android (the common part everywhere) | What `position-android` and `position-fused` share: waiting for the permission (`WhileAllowed`), a thread of its own (`PhoneSource`), the height above sea level (`PhoneHeight`), a `Location` as `Fix`, and the `Context` of the app, which a provider in its manifest supplies |
| `source-tts-mqtt` (TDS-3.16) | lib | interface: network source | android, jvm (iOS from WP-4.1) | The Things Stack over MQTT: profile type `tts_v3`, topics; `ReconnectingLink` on the `LinkTransport` of the shell, `format-tts`. The module itself is common code; what iOS lacks is an MQTT client in `net` |
| `source-chirpstack-mqtt` (TDS-3.17) | lib | interface: network source | android, jvm (iOS from WP-4.1) | ChirpStack v4 over MQTT: profile type `chirpstack_v4`, topics; `ReconnectingLink` on the `LinkTransport` of the shell, `format-chirpstack` |
| `source-tts-proxy` (TDS-3.18) | lib | interface: network source | android, jvm, iOS | The Things Stack through the Things Mapper proxy (ADR-0013): profile type `tts_v3_proxy`, `proxy-client`, `format-tts` (FDS-1.8, FDS-3.6); from WP-4.6 |
| `source-chirpstack-proxy` (TDS-3.19) | lib | interface: network source | android, jvm, iOS | ChirpStack through the Things Mapper proxy (ADR-0013): profile type `chirpstack_v4_proxy`, `proxy-client`, `format-chirpstack` (FDS-1.8, FDS-3.6); from WP-4.6 |
| `node-unconnected` (TDS-3.20) | lib | interface: node | android, jvm, iOS | `NodeSource` for a node without a link to the app: one that travels with the mapper, or one with GPS: identity from the profile (device ids, EUIs) with the position mode of each (FDS-4.6); no live data |
| `node-rfm95` (TDS-3.21) | — | *withdrawn 2026-12-22* | — | The app drives no radio itself (ADR-0016); see TDS-3.27 and TDS-3.28 |
| `target-ttnmapper-tts` (TDS-3.22) | lib | interface: upload target | android, jvm, iOS | ttnmapper.org `/android/v4` for measurements from The Things Stack networks (network id `NS_TTS_V3://…`, doc 09 §10), `format-ingress-v4` |
| `target-ttnmapper-chirpstack` (TDS-3.23) | lib | interface: upload target | android, jvm, iOS | ttnmapper.org `/android/v4` for measurements from ChirpStack networks (`NS_CHIRP://{network name}` with the name from the profile, doc 09 §10), `format-ingress-v4` |
| `target-custom-v3` (TDS-3.24) | lib | interface: upload target | android, jvm, iOS | The uplink-message format of the custom endpoint, `UplinkMessagePayloadBuilder` (FDS-10.6); `format-ingress-v4` for the upload check |
| `target-custom-v4` (TDS-3.25) | lib | interface: upload target | android, jvm, iOS | The TTN Mapper v4 format of the custom endpoint (FDS-10.4), `format-ingress-v4` |
| `proxy-client` (TDS-3.26) | lib | KMP library (building block) | android, jvm, iOS | Long-polling loop on the `net` HTTP client with the stream code in the header `Things-Mapper-Stream`, the cursor per binding, catch-up after a gap, the backoff of the link state machine; its own request timeout of 45 s (TDS-6.2); three connections closed without an answer in a row end in *Error* only while the proxy has not answered in the session, after that it keeps retrying with a warning (FDS-3.6); contract version 1 of the proxy (doc 10) |
| `node-link` (TDS-3.27) | lib | KMP library (building block) | android, jvm, iOS | The mapper's side of the node interface ([document 11](11-node-interface.md), TDS-6.4): messages, version and abilities, turning ages into times; `NodeSource` for every controlled node, on top of a byte stream that a connection module supplies; with WP-4.7 |
| `node-socket` (TDS-3.28) | lib | interface: node | jvm (Linux) | Connection to a node program on the same computer over a Unix domain socket, `node-link`; with WP-4.5. `node-usb` and `node-ble` follow with WP-4.7 |
| `position-android` (TDS-3.29) | lib | interface: position source | android | The phone's own GNSS receiver through Android (`gps`), and about where the phone is from the mobile network (`network`), for the map only (FDS-4.1, TDS-9.1) |
| `position-fused` (TDS-3.30) | lib | interface: position source | android | The position that Google Play services make (`fused`), without satellites; only in the build variants `play`, and the only module with a library that is not free software |
| `position-serial` (TDS-3.31) | lib | interface: position source | jvm (Linux) | A receiver that sends NMEA on a serial port, on a shield or on USB (`nmea`) ([document 13](13-gnss-receiver.md), FDS-4.1, TDS-9.3) |
| `power-status` (TDS-3.33) | lib | interface: power source | jvm (Linux) | Reads the status file of a power service ([document 12](12-power-status.md)) and offers it as `PowerSource`; no access to a bus or a pin; with WP-4.8 |

#### Interface modules (ADR-0014)

- **One module per interface.** Network sources, nodes, upload targets,
  position sources and the power supply are the modules TDS-3.16…3.25,
  TDS-3.28…3.31 and TDS-3.33 in `lib/interfaces/`; code that several of them
  share sits in the building blocks TDS-3.13…3.15, TDS-3.26 (`proxy-client`,
  ADR-0013), TDS-3.27 (`node-link`, ADR-0016) and TDS-3.35
  (`phone-position`), which lie beside `core` in
  `lib/`. An interface module depends on `core`, `net`, `data` ports and
  building blocks only. The fixed position is no interface to a device and
  stays in `core`; the position from the car exists only with the car
  screens and stays with them.
- **Registration.** Each interface module exports one object implementing
  `InterfaceModule` (TDS-4.2): its id, kind (network source, node, upload
  target, position source, power source), field spec and a factory for
  instances.
- **Selection by the build.** A shell's build lists its interface modules in
  the convention plugin's block, for example `thingsmapper {
  interfaces("source-tts-mqtt", "node-unconnected", "target-custom-v3",
  "position-serial") }`. A module can be listed for one build variant only,
  as `interfacesOf("play", "position-fused")`; it comes after the others, so
  that the phone's own GPS stays the first. A module's name starts with its
  kind (`source`, `node`, `target`, `position` or `power`); `source-tts-mqtt` exports
  the object `SourceTtsMqttModule` from the package
  `nl.pe1mew.thingsmapper.source.tts.mqtt`. The plugin (`build-logic/`) adds the
  dependencies and generates `InstalledInterfaces`, the list of their
  `InterfaceModule` objects, which the dependency wiring reads — Kotlin
  Multiplatform has no `ServiceLoader` on iOS. No source file names an
  interface module; the task `checkModuleGraph`, part of `check` in every
  module, fails when `core`, `ui`, another library or another interface
  module depends on one, directly or through others, when a shell reaches one
  that is not in its list, and when anything reaches a LoRaWAN stack or a
  library for SPI or GPIO (REQ-NF-048) (TC-LB-06).
- **Generic UI.** Profile types, upload targets and their forms come from
  `InstalledInterfaces` and the field specs, so leaving a module out needs
  no code change. A profile file, QR code or provisioning file that names an
  interface the build lacks is refused with a message naming it.
- **Targets and formats.** There are two upload targets with a queue each:
  `TTNMAPPER` and `CUSTOM`. The modules TDS-3.22 and TDS-3.23 both serve
  `TTNMAPPER`, one per network type; TDS-3.24 and TDS-3.25 both serve
  `CUSTOM`, one per payload format. An outbox row carries the target, never
  the format: the format is chosen when the row is sent, from the setting at
  that moment (FDS-10.4).
- **Instances per binding** (REQ-NF-047). A *binding* is one node, its
  network source and its upload targets, each an instance with its own id.
  Release 1.0 creates one binding (REQ-F-007); measurements carry their
  binding id (`measurement.binding_id`), the outbox keeps state per target
  instance, and no link or target is a global, so several bindings can run
  side by side (REQ-F-178, TC-LB-07). The position source belongs to the
  installation, not to a binding: all bindings take their positions from the
  same one.
- **Tests.** Each module carries its own tests and fixtures; the contract
  suites of `testing` run against every module that implements a port.

Interfaces per build (the ttnmapper.org target is built since the outcome of
the upload gate, 07 §3, and can be left out of a release again):

| Build | Network sources | Nodes | Position sources | Upload targets |
|---|---|---|---|---|
| Android, release 1.0 | `source-tts-mqtt`, `source-chirpstack-mqtt` | `node-unconnected` | `position-android`; in the variants `play` also `position-fused` | `target-custom-v3`, `target-custom-v4`; `target-ttnmapper-tts` and `target-ttnmapper-chirpstack` as long as the endpoint answers (07 §3) |
| Desktop and Pi, release 1.1 | as Android | as Android; `node-socket` when WP-4.5 is done | `position-serial` | as Android |
| Any build, from WP-4.6 (ADR-0013, phase 4) | adds `source-tts-proxy`, `source-chirpstack-proxy` | — | — | — |
| iOS (phase 4) | with WP-4.1 | `node-unconnected` | a module for the iPhone's own GNSS | with WP-4.1 |
| Any build, from WP-4.7 (ADR-0015) | — | adds `node-ble`; `node-usb` not on iOS, where apps reach wired accessories only through Apple's MFi programme | — | — |

The kiosk also gets `power-status` with WP-4.8. A phone needs no such module:
it shows its own battery.

Package root: `nl.pe1mew.thingsmapper` (confirmed by the maintainer on
2026-10-24, TDS-OP-1 closed). Android `applicationId` = package root for the Free
edition and package root + `.paid` for the Paid edition (TDS-9.5, TDS-OP-4
closed); desktop
package name `thingsmapper`.

Gradle: Kotlin DSL; one wrapper, one version catalogue
(`gradle/libs.versions.toml`) and the convention plugins in `build-logic/`
(KMP library, Compose library, JVM application, Apple framework, and the lint rules they share) at the repository root, shared
by `lib/` and `app/`; the root settings file includes both builds for the
IDE. `app/` includes `lib/` with `includeBuild("../lib")` and depends on the
coordinates `nl.pe1mew.thingsmapper:<library>`, which Gradle substitutes with
the library projects. `kotlin { compilerOptions { allWarningsAsErrors } }`
for `core`; explicit API mode for `core`, `data`, `net`, `map`; a checked-in
ABI dump per library, compared in CI. The dump covers all targets, so on a
host without an Android SDK the ABI check is skipped with the Android target.

## 4. Core (TDS-4)

### 4.1 Domain model (TDS-4.1)

Immutable Kotlin data classes mirroring FDS §3.1; value classes for
identifiers and units to prevent unit mix-ups:

```kotlin
@JvmInline value class Hz(val value: Long)
@JvmInline value class EpochNanos(val value: Long)
@JvmInline value class Dbm(val value: Double)
@JvmInline value class Db(val value: Double)

data class Measurement(
    val id: MeasurementId, val sessionId: SessionId, val bindingId: BindingId, val receivedAt: EpochNanos,
    val networkId: String?, val device: DeviceIds, val time: EpochNanos, val receptionTime: EpochNanos?,
    val fPort: Int?, val fCnt: Long?, val radio: RadioParams,
    val position: Position?, val positionAgeMs: Long?, // position.method: INTERPOLATED, NEAREST, PROJECTED, ARRIVAL, NODE
    val noPositionReason: NoPositionReason?,
    val deliveryDelayMs: Long?,
    val receptions: List<Reception>, /* may be empty (REQ-F-044) */ val bestLevel: Dbm?, val pbOnly: Boolean,
    val experiment: String?, val flags: Set<MeasurementFlag>, // DUPLICATE, LATE, TIME_ESTIMATED, TIME_AT_ARRIVAL, TIME_UNSYNCED
)
```

`Level.of(rssi, snr)` and `LevelClass.of(level)` implement REQ-F-040
(`LevelClass` = RED, ORANGE, YELLOW, GREEN, CYAN, BLUE, UNKNOWN with the
legend colours as constants). `Dbm` holds a power as the gateway or the
node's radio reports it (REQ-F-198); `core` has no type and no setting for
antenna gain or cable loss.

### 4.2 Ports (TDS-4.2)

```kotlin
interface LinkPort {                       // implemented by net (MQTT) and proxy-client (HTTPS)
    val state: StateFlow<LinkState>
    val messages: Flow<RawMessage>          // topic (null from a proxy), payload bytes, receivedAt; ends after disconnect, when all that arrived is handed over
    suspend fun connect(config: LinkConfig, secret: Secret)
    suspend fun disconnect()
}
interface PositionSource {                 // position-android, position-fused, position-serial; manual in core; car
    val fixes: Flow<Fix>; val status: StateFlow<SourceStatus>
    val faulty: StateFlow<Long>                      // messages left out because of a fault, for the diagnostics
    suspend fun start(); suspend fun stop()
}
interface PowerSource {                    // power-status, with WP-4.8 (document 12)
    val status: StateFlow<PowerStatus>               // supply, battery since and charge, shutting down with its reason, unknown
}
interface MeasurementStore {               // data (SQLDelight)
    suspend fun storeUplink(tx: StoredUplink)      // measurement + receptions + gateway upserts + outbox rows, one transaction
    suspend fun settle(m: Measurement, outbox: List<OutboxItem>)   // final position + outbox rows, once
    suspend fun merge(m: Measurement, gateways): Boolean   // more receptions (FDS-3.5); false once an upload has begun
    fun measurements(id: SessionId): Flow<Measurement>   // streaming, for export/map
    suspend fun provisional(id: SessionId): List<Measurement>; suspend fun gateways(): List<Gateway>
}
interface SessionStore {                   // data
    suspend fun start(session: Session); suspend fun end(id, at, by: SessionEnd)
    fun sessions(): Flow<List<Session>>; fun summary(id: SessionId): Flow<SessionSummary?>   // counts, uploads by target and state
    suspend fun unfinished(): List<UnfinishedSession>    // with the time of the last record
    suspend fun delete(ids: Set<SessionId>)
}
interface FixStore { suspend fun append(id: SessionId, fix: Fix); suspend fun between(id, from, to): List<Fix> }   // data
interface ProfileStore { fun profiles(): Flow<List<Profile>>; suspend fun save(profile: Profile); suspend fun update(id, change); suspend fun delete(id) }   // data; update reads and writes in one transaction
interface EventStore { suspend fun append(event: DiagnosticsEvent); fun events(): Flow<List<DiagnosticsEvent>> }   // data; the last 500
interface InstallationIdStore { suspend fun get(): InstallationId }   // data (TDS-5.5)
interface OutboxStore {
    suspend fun nextBatch(target: TargetId, limit: Int): List<OutboxItem>   // marks them IN_FLIGHT
    suspend fun waiting(target: TargetId): Waiting   // how many, and when the next one is due
    suspend fun save(item: OutboxItem)               // after its answer, in the state the worker gives it
    suspend fun hasten(target: TargetId)             // what waits for its next attempt is due now
    suspend fun discard(scope: DiscardScope): Int    // stop, switch off, Discard, a format that cannot carry them; returns the number of measurements
    suspend fun wouldDiscard(scope: DiscardScope): Int   // the same number, for the question before it
    suspend fun release(session: SessionId, targets: Set<TargetId>, states: Set<OutboxState>): Int   // Upload again and retry now, for the targets that are on
    suspend fun withhold(target: TargetId): Int      // the override of the upload check is switched off
    suspend fun recover(targets: Set<TargetId>): Int // at start-up; returns the number given up
}
interface TargetStateStore { suspend fun state(target: TargetId): TargetState; suspend fun save(state: TargetState) }   // pauses and counts (FDS-10.2)
interface UploadTargetPort {               // one per upload target module (TDS-3.22…3.25)
    val target: TargetId                             // TTNMAPPER or CUSTOM: names the queue
    val format: PayloadFormat                        // INGRESS_V4 or TTS_UPLINK
    val networks: String?                            // how the network ids begin that this module carries; null: any, also none
    val address: String?                             // of the service; null: the user gives it
    fun check(m: Measurement): CheckResult           // FDS-10.5: Pass or Withheld(rule, reason, value)
    fun build(m: Measurement, session: Session, config: TargetConfig): HttpRequest   // session: installation id of the recording
    fun classify(answer: HttpAnswer): UploadResult   // success rule of FDS-10.2
}
interface UploadTargetModule : InterfaceModule { val port: UploadTargetPort }
interface TilePort { suspend fun get(url: String, validators: TileValidators): TileAnswer }   // implemented by net (TDS-7.2)
interface HttpPort {                       // implemented by net; no redirects for uploads
    suspend fun send(request: HttpRequest): HttpAnswer
    suspend fun get(url: Secret, headers: List<HttpHeader>): HttpAnswer   // on a connection of its own: a question of a form does not touch the uploads
    suspend fun release()                            // closes every connection, after a Stop
}
interface SecretStore { suspend fun put(ref: SecretRef, value: Secret); suspend fun get(ref): Secret?; suspend fun delete(ref) }
interface SettingsStore { fun <T> observe(key: SettingKey<T>): StateFlow<T>; suspend fun <T> set(key, value) }
interface Clock { fun now(): EpochNanos; fun monotonicNanos(): Long }
interface Log { fun log(level, tag, message: () -> String, throwable: Throwable? = null) }
interface Connectivity { val network: StateFlow<NetworkState> }   // online, kind: WIFI, WIRED, CELLULAR, OTHER (TDS-6.3)
interface LinkTransport {                  // implemented by net for MQTT (TDS-6.1); ReconnectingLink builds on it
    suspend fun open(config: LinkConfig, secret: Secret, receive: (RawMessage) -> Unit): LinkConnection   // throws LinkFailure(LinkError)
}
interface LinkConnection { suspend fun subscribe(topics); suspend fun unsubscribe(topics); suspend fun awaitLoss(): LinkError.Transient; suspend fun close() }
interface InterfaceModule { val id: InterfaceId; val kind: InterfaceKind }   // one per interface module (TDS-3.16…3.25, 3.28…3.31, 3.33); NETWORK_SOURCE, NODE, UPLOAD_TARGET, POSITION_SOURCE, with WP-4.8 POWER_SOURCE; its prefix starts the id
interface NetworkSourceModule : InterfaceModule {
    val adapter: UplinkAdapter; val fields: ProfileFieldSpec   // of one profile type; the fields drive the generic form (TDS-4.4)
    fun config(profile: Profile): LinkConfig
    fun keyLookup(http: HttpPort): KeyLookup? = null           // for a server that can say what a key is for (FDS-1.2)
    fun link(deps: InterfaceDeps): LinkPort                    // a new one for each session or connection test
    fun bind(id, profile, secret, outbox, deps): Binding       // its part of a session
}
interface PositionSourceModule : InterfaceModule {
    val label: PositionLabel
    val hasPorts: Boolean get() = false                        // false: the receiver is part of the device, and `Mapper` chooses it by itself
    fun ports(): List<String>                                  // for the form of FDS-4.1; empty when there is nothing to choose
    fun source(port: ReceiverPort?, deps: InterfaceDeps): PositionSource
}
interface NodeModule : InterfaceModule { fun nodes(profile: Profile): NodeSource }
interface NodeSource { val nodes: List<NodeIdentity> }         // device id or EUI and position mode; what a connected node reports follows with WP-4.5
```

The ports stand in `core` since WP-2.2, those of the storage since WP-2.5,
except what comes with the work package that first uses it: the queries for
statistics and devices heard (WP-2.13).

Each kind of interface module has an interface of its own, because their
factories make different things. An upload target needs nothing from a shell, so its module
only holds its port. `InterfaceDeps` holds what a shell
hands to its modules, so far the `Clock`, the `LinkTransport` and the date on
which the mapper was built (document 13 §4). An expected
send interval, planned for `NodeIdentity`, is left out: no function uses it.

Test doubles for every port live in `testing` (`MemoryStorage`, which passes
the same contracts as the database, `ScriptedLink`, `ScriptedTransport`,
`ScriptedPositionSource`, `ScriptedHttp`, `ScriptedConnectivity`,
`MemorySettings`, `MemorySecrets`, `VirtualClock`, `ReplayLink`,
`ReplayPositionSource`); the app has no such implementation (REQ-C-015).

### 4.3 Use cases (TDS-4.3)

| Component | Responsibility | FDS |
|---|---|---|
| `SessionController` | State machine FDS §5.1; owns the session scope; starts and stops link, position source and pipeline; publishes `SessionState`; *Stopping* runs the steps of FDS-2.1 within 10 s: disconnect, drain the channel, `settle` with the fixes at hand, let the upload workers finish what is under way, discard the rest, close the session; an error closes the session without discarding; when closing fails too, because the database cannot be written, the session keeps no end and `SessionRecovery` closes it at the next start; it asks the upload workers through `UploadControl` (`wake`, `pause`), runs one or more `Binding`s side by side and stops them one by one (ADR-0014); on the kiosk tries again after 10 minutes (FDS-2.4); starts the position source and the track only while a mapped device is in mode `APP` or not set (FDS-4.6), and re-evaluates this when a mode changes | FDS-2 |
| `ReconnectingLink` | The `LinkPort` of a session: the state machine of FDS §5.2 on a `LinkTransport`. Refuses to connect without TLS unless the profile acknowledges it; waits 1, 2, 4 … 60 s ± 20 % after a failure, and starts again at 1 s only after a connection that lasted 5 s, so that a server that accepts and closes at once is not asked every second; changes the topics while connected, the new ones first | FDS-3.1, FDS-1.1 |
| `ConnectionTest` | Runs such a link with the edited values and all nodes of the application, and publishes how far it is: the state of the link, the first failure (then it ends), the nodes heard with uplinks, gateways and `NodePosition`, a message that cannot be read, *nothing heard yet* after 60 s; stores nothing | FDS-1.4 |
| `SessionRecovery` | The start-up step of FDS-2.5, before anything else uses the database: upload rows (TDS-5.2), `settle` for provisional measurements, open sessions closed with the time of their last record and `ended_by = INTERRUPTED`; returns what the notice says. The kiosk then starts a new session | FDS-2.5 |
| `StorageMonitor` | Compares the pages in use (`page_count − freelist_count`, times the page size) with the limit at start-up and once an hour in a session; raises the hint | FDS-6.3 |
| `MeasurementPipeline` | Actor of TDS-2.3: parse (adapter registry) → dedupe → geo-tag (`GeoTagger`) → rules → `storeUplink` → emit `SessionEvent`. Also sets a node's position mode from its uplinks, with `ProfileStore.update` (FDS-4.6) | FDS-3.2–3.5, FDS-5 |
| `AlertWatch` | `Mapper.alerts`: what goes wrong in the running session, as `SessionAlerts`: the link down, a refused certificate, silence and no position, each with the moment since when (`Since`, on the monotonic clock), and messages that cannot be read. In `core`, so that banners, sounds (WP-2.14), the notification of Android and the car tell the same | FDS-11, FDS-3.4 |
| `cuePackets(PacketCue)` | One cue for every new packet, by `CueSettings` (`alerts.packetSound`, `alerts.packetVibration`), at least 0.5 s apart. `PacketCue` is what the device can do, handed to the screens in `SystemParts`; without one the settings show no such page | FDS-11 |
| `NodeHints` | `Mapper.hints`: the nodes that turned out to send their position, with `undo`, and those that should and do not; from the `SessionEvent`s, each once per session, until the next one begins | FDS-4.6 |
| `CurrentPosition` | Follows one or more `PositionSource`s and applies the rule `FixSelector` (TDS-4.5); publishes `PositionState` (no source with its problem, searching, current, stale) and the fixes for the `TrackStore`; keeps the GNSS time scale (TDS-10.5) | FDS-4.2, FDS-4.4 |
| `GeoTagger` | Inside the pipeline actor. For a device in mode `NODE` it takes the `NodePosition` of the parsed uplink, or stores the reason why there is none, and looks up no fix (FDS-4.6). Else FDS-4.3: the reception time per source (from the adapter), the arrival on the GNSS time scale (TDS-10.5), the rule table (interpolate, project, nearest, at arrival), settling of provisional measurements on the next fix or after 2 s (`settle`, TDS-5.2), live or late; the pipeline emits a `SessionEvent` for each new and settled point | FDS-4.3, FDS-4.6, FDS-8.6 |
| `TrackStore` | FDS-4.5: appends the current fix at most once per second; the last 10 minutes in a ring in memory, the whole session in the `fix` table; finds the nearest fixes before and after a time | FDS-4.5 |
| `GatewayRegistry` | In-memory cache of the gateway table for the session; validation; *moved* detection | FDS-5.3 |
| `UploadWorkers`, with a `TargetWorker` for each target | Implements `UploadControl`; made after `SessionRecovery` and started once. Per target: batch, choose the `UploadTargetPort` for the row (by the network id of the measurement or by the format set now), build the request, send it through `HttpPort`, let the port classify the answer by the success rule of FDS-10.2 and apply the FDS §5.3 state machine with backoff schedule; pause a target after three consecutive 404/405/410, 401/403 or unexpected answers, record the kind of the last one for the notice, probe it; while a target gives no answer at all, send only its oldest item, and pause the target after 24 h of that; 429 counts as no answer; count these 24 h and the 24 h until *expired* only while sending is possible — a usable network (with *Wi-Fi only*: `WIFI` or `WIRED`) and no pause — and store them as elapsed time, so that a restart or a clock jump does not change them; end the pause when the target's settings change (FDS-10.2: `TargetState` with count, silent-since, paused-since and next probe, stored through `TargetStateStore`); keep an answer that the database could not store and store it later, instead of sending again; after a *Stop* close the connections (`HttpPort.release`); write a pause, its end and every rejected item to the diagnostics (kind `UPLOAD`), without the address of the custom endpoint beyond scheme and host | FDS-10 |
| `UploadChoices` | What the user decides about uploads: a change of a switch, the format or the override, with the number for the question before it, *Discard*, *retry now* and *Upload again*; changes the setting or profile first and the queue after it, so that nothing is queued in between | FDS-10.1, FDS-10.2, FDS-10.4 |
| `CustomEndpoint` | Reads and stores the address, authorisation and headers of the custom endpoint; says what is wrong with an input; gives nothing, so nothing is sent, while a secret cannot be read | FDS-10.4 |
| `UplinkMessagePayloadBuilder` | In `target-custom-v3`. Builds the uplink-message body of FDS-10.6 from the stored measurement for the custom endpoint; `CustomEndpointConfig`, in `core` because both formats use it, holds `url: SecretRef`, `format: PayloadFormat` (`INGRESS_V4`, `TTS_UPLINK`) and `headers: List<HeaderSpec>` (name, `valueRef: SecretRef`), expands `{experiment}` at send time, and has no service presets (REQ-C-013) | FDS-10.4, FDS-10.6 |
| `Statistics` | Session statistics, per-gateway aggregates and the devices heard (`device_heard`) from the store; the distance per group of FDS-9.2: the devices in mode `APP` together, each device in mode `NODE` by itself | FDS-9.2 |
| `Exporters` | Streaming CSV (RFC 4180) and GeoJSON writers over `kotlinx.io` sinks; GeoJSON with the optional track per session, streamed from the `fix` table in time order (FDS §3.6) | FDS-7 |
| `Importer` | Legacy TTN Mapper CSV and Things Mapper CSV → imported session | FDS-7.3 |
| `AlertEngine` | Evaluates alert conditions from `SessionState`, `PositionState`, `LinkState`, last packet, and the uplinks in a row without a position per device in mode `NODE` (FDS-4.6) | FDS-11, FDS-4.6 |
| `Diagnostics` | Events in the `EventStore`; counters of REQ-NF-050 with the delay figures, the late uplinks and the reasons of what was withheld per target, for the session that runs or ran last; the last 20 redacted samples and the last 20 messages of mapped nodes, in memory. An event is an `EventType` with a detail; the database keeps the words of the type, and `DiagnosticsEvent.type` finds it again (null for an event of another version) | FDS-13 |
| `Mapper.bugReport` | The files of a bug report as texts (`ReportFile`): `report.txt`, `events.log` and, when asked, `messages.json`. The settings come from the caller, who knows all keys. Everything passes the redactor again | FDS-13.2 |
| `ProfileService` | The stored profiles: new, duplicate (without the secret), delete (the secret first; refused for a profile that is being mapped or that the provisioning file sets), activate. `effectOf` tells what `save` would do beside it: end the session, or give up measurements that wait; `save` does it, switches uploads off through `UploadChoices` and keeps the position modes that the session has found in the meantime. The secret is stored before the profile that names it. A secret that cannot be read counts as *not set*. Import, export and the QR code (`secret` only on explicit *Include key*, never the installation id) follow | FDS-1, FDS-4.6 |
| `ProfileLinking` | One for each editing: asks a `KeyLookup` once per key and host, and again only after `NoAnswer`; runs `ConnectionTest`; gives the topics of a profile, and the subjects of its certificates. It hands every key to the redactor before it is used | FDS-1.2, FDS-1.4 |
| `ProfileJson` | Writes and reads the profile of FDS §3.7, used by `ProfileService.export` and `read`. Reading gives a `ProfileReading`: `Found(profile, secret)`, not stored yet, or why not (`NoProfile`, `Newer`, `NotInBuild`, `Wrong` with the names of the members). It judges every text with the rules of the `ProfileFieldSpec`, as the editor does | FDS-1.5, §3.7 |
| `CertificateReader` | Port of `core`: the subjects of the certificates in a PEM text; `PemCertificates` of `net` on the JVM and Android. `certificatesIn` keeps the certificate blocks of a file and nothing else, so that a private key beside them is never stored | FDS-1.2, §3.7 |
| `TtsKeyLookup` | The `KeyLookup` of `format-tts`: one `GET /api/v3/auth_info` on the profile's host with the key as bearer token through `HttpPort.get`, HTTPS only, 10 s timeout, no redirects; returns `Application(fields, canReadUplinks)`, `OtherOwner`, `Expired`, `Unknown` or `NoAnswer`. The body of an answer is never logged: that of a refusal holds the id of the key | FDS-1.2 |

### 4.4 Protocol adapters (TDS-4.4)

```kotlin
interface UplinkAdapter {
    val type: NetworkServerType
    fun topics(profile: Profile): List<String>
    fun deviceOf(raw: RawMessage): String?                       // id or EUI: from the topic, else from the payload
    fun accepts(profile: Profile, device: String): Boolean       // device filter for wildcards and proxy streams
    fun parse(raw: RawMessage, profile: Profile): ParseResult     // Parsed(uplink, malformed) | Ignored(reason) | Error(reason, sample)
}
```

- `TtsV3Adapter` (in `format-tts`) and `ChirpStackV4Adapter` (in
  `format-chirpstack`) implement FDS §3.2. They read the JSON tree of
  `kotlinx.serialization` through `JsonFields` (in `core`), not through
  generated classes: one unreadable value would make those refuse the whole
  message, while FDS-3.2 asks to leave out only that value. `JsonFields`
  accepts numbers in strings, skips unknown members and lists the paths of
  the values it could not read, which `Parsed` hands on for the diagnostics.
- Timestamps are read by `kotlin.time.Instant`, which keeps nanoseconds on
  every platform (`Rfc3339`). `Normalisation` (FDS-5.5) and `Redaction`
  (FDS-13.2) are shared, in `core`; the Packet Broker rules (FDS §3.3) are in
  `format-tts`, the only format that has them.
- The sample in `Error` is masked by `Redaction` first and cut off after, so
  that no part of a secret remains.
- `PayloadPosition` (in `core`, shared) implements FDS §3.2.3 as a pure
  function `find(JsonElement?): NodePosition`, with `Found(lat, lon, alt?,
  accuracyM?, hdop?, satellites?)` or `Missing(NOT_DECODED | NO_FIELDS |
  NO_FIX)`. Each adapter passes it the member that holds the decoded payload
  (`uplink_message.decoded_payload`, `object`) and puts the result in
  `Parsed`; the decoded payload itself is not kept. The names are constants
  annotated with the commits cited in FDS §3.2.3.
- `DevicesHeard` (in `core`) counts, per session, every uplink that
  reaches the link by device, before `accepts` decides; a refused uplink
  is then dropped and nothing else of it is kept (FDS-1.7). `deviceOf`
  gives the device: on MQTT from the topic; an item of a proxy stream has
  no topic, so there it reads only the device id (The Things Stack) or EUI
  (ChirpStack) from the network server's JSON. A message without a
  readable device goes on to `parse` and counts as a parse error
  (FDS-3.4). The tally is written to `device_heard` once a minute and when
  the session closes, and raises the hint once per session, at the first
  refused uplink.
- `AdapterRegistry` (in `core`) maps `NetworkServerType` → adapter and is
  filled from `InstalledInterfaces`; adding a network server is a new
  format library and source module plus one entry in the shells' interface
  lists (REQ-F-008, ADR-0014); the profile form is
  described by a small schema (`ProfileFieldSpec`) that the UI renders
  generically, so a new adapter does not need new UI code. It gives the
  fields in their order, defaults, presets, the paste rule and per field a
  check that returns a `FieldProblem`; the texts are in `ui`. The format
  modules export theirs, `ttsV3Fields` and `chirpStackV4Fields`.
- `GenericJsonAdapter` (priority C) evaluates user-supplied JSON pointers.
- The legacy ChirpStack v3 format is *detected* (top-level `devEUI`) and
  reported, and parsed only when the optional `ChirpStackV3Adapter` is
  registered.

### 4.5 Rules (TDS-4.5)

Pure functions with exhaustive tests: `Level`, `LevelClass`,
`GatewayLocation.isValid`, `Eui.fromGatewayId`, `NetId.format`,
`CodingRate.normalise`, `Freshness.isFresh(fix, at, window)`,
`PositionAt.interpolate(before, after, t)`, `PositionAt.project(fix, t)`,
`DeliveryDelay.isLate(delay, liveThreshold)`,
`FixSelector.choose(candidates, now, window)`; `Placement.onTrack`, the rule
table of FDS-4.3, and `Placement.byNode` (FDS-4.6), which `GeoTagger` calls;
`NodeMode.after`, the choice of the mode in FDS-4.6; `SuccessRule`, the table
of FDS-10.2, which every upload target uses; `TargetHealth`, when a target
pauses and when it is tried again; `Gateway.updatedBy`
(FDS-5.3); and `Measurement.of`, which joins a `ParsedUplink`, its placement
and the session. `IngressCheck.evaluate(payload)`, in the
building block `format-ingress-v4` (TDS-3.15), is the upload check of
FDS-10.5, returning `Pass` or `Withheld(rule, reason, value)`. It works on
the output of `IngressPayloadBuilder`, so it judges exactly the values that
would be sent; its thresholds and points are constants annotated with the
server commit pinned in doc 09 §11.

### 4.6 Replay and recording format (TDS-4.6)

JSON Lines: `{"t": <epoch ms>, "topic": "...", "payload": "<base64>"}` for
messages (`RecordedMessage`); GPX 1.1 or raw NMEA for tracks. `ReplayLink :
LinkPort` and `ReplayPositionSource : PositionSource` live in `testing` and are
used by tests only: they take a list of messages or fixes and a `Timeline`,
which says when what was recorded happens again, how fast, and whether the times
inside the messages move along. The replay tool uses the same format and
`Timeline`, and reads the track files.

A moved payload has every RFC 3339 timestamp in its text replaced. That serves
the JSON of both network servers; numbers such as `timeSinceGpsEpoch` and
Protobuf payloads stay as they are.

## 5. Data (TDS-5)

### 5.1 Database (TDS-5.1)

SQLDelight 2.x with the Android driver, the JVM SQLite driver (bundled
`sqlite-jdbc`, works on aarch64) and the native driver for iOS later. The
Android driver uses the phone's own SQLite, which on Android 8 is version
3.18; the SQLDelight dialect is therefore 3.18, the schema and every query
stay within it (no `ON CONFLICT DO UPDATE`: an upsert is insert-or-ignore
followed by an update in the same transaction), and CI runs the database
tests on an Android 8 emulator (TDS-11). `journal_mode=WAL`,
`synchronous=NORMAL`, `foreign_keys=ON` and `busy_timeout=5000` are set for
every connection, as connection properties on the JVM, because they do not
carry over from one connection to the next. `auto_vacuum=INCREMENTAL` is set
before the first table is created, since it cannot be switched on later
without rebuilding the file; after a deletion `incremental_vacuum` returns
the space.

As built (WP-2.5, module `data`):

- **JVM:** a driver of our own over `sqlite-jdbc`, `SqliteFile`. The one of
  SQLDelight opens and closes a connection for every query outside a
  transaction, and with its last connection SQLite clears the WAL each time.
  Ours keeps one connection per thread: one for the writer, two for reading.
  A write starts with `BEGIN IMMEDIATE`. The files have mode `0600`, because
  they hold where the user has been.
- **Android:** the system has made the table `android_metadata` before the
  application can set `auto_vacuum`; a new database is therefore rebuilt once
  with `VACUUM` while it is still empty.
- `incremental_vacuum` frees one page for every step of the statement: it is
  read to its end, or only one page is returned.
- SQLite 3.18 takes at most 999 values in a statement; measurements are read
  in pages of 500.
- A write that finds the file busy for more than the 5 s of `busy_timeout` is
  tried once more.
- A database of a newer version than the application is refused and left as it
  is.

Measured on the Raspberry Pi 3B with its SD card (2026-12-24, TC-ST-12): 3000
uplinks at 10 in a second, with the track, two upload workers and exports
without a pause: nothing lost, no *busy* error; half of the uplinks were stored
within 4 ms, 99 % within 0.7 s, the slowest took 2.0 s, and the run fell behind
the 10 in a second. With an export every 5 s (600 uplinks): 4 ms, 0.75 s and
0.9 s. The slow ones are probably those during which SQLite carries the WAL over
to the card. If they ever matter for REQ-NF-002, do that on a connection of its
own instead of the writer's.
Through the whole session — adapter, geo-tagging, settling, database — 600
uplinks at 10 in a second lost nothing on the same Pi, and at most 18 messages
waited (TC-IN-15, TC-P-05).

```sql
CREATE TABLE session (
  id TEXT PRIMARY KEY, profile_id TEXT, profile_name TEXT NOT NULL, installation_id TEXT NOT NULL,
  platform TEXT NOT NULL, app_version TEXT NOT NULL, user_agent TEXT NOT NULL,
  started_at INTEGER NOT NULL, ended_at INTEGER, ended_by TEXT, imported INTEGER NOT NULL DEFAULT 0, experiment TEXT, flags INTEGER NOT NULL DEFAULT 0);
CREATE TABLE measurement (
  id TEXT PRIMARY KEY, session_id TEXT NOT NULL REFERENCES session(id) ON DELETE CASCADE,
  binding_id TEXT NOT NULL, received_at INTEGER NOT NULL, network_id TEXT, app_id TEXT, dev_id TEXT, dev_eui TEXT,
  time INTEGER NOT NULL, reception_time INTEGER, f_port INTEGER, f_cnt INTEGER,
  frequency INTEGER, modulation TEXT, bandwidth INTEGER, spreading_factor INTEGER, bit_rate INTEGER, coding_rate TEXT,
  lat REAL, lon REAL, alt REAL, accuracy_m REAL, hdop REAL, satellites INTEGER, speed REAL, bearing REAL,
  fix_time INTEGER, position_source TEXT, position_age_ms INTEGER, position_method TEXT, no_position_reason TEXT, delivery_delay_ms INTEGER,
  best_level REAL, pb_only INTEGER NOT NULL DEFAULT 0, experiment TEXT, flags INTEGER NOT NULL DEFAULT 0);
CREATE INDEX measurement_session_time ON measurement(session_id, time, id);
CREATE INDEX measurement_provisional ON measurement(session_id) WHERE position_method = 'PROJECTED';
CREATE TABLE fix (
  session_id TEXT NOT NULL REFERENCES session(id) ON DELETE CASCADE, fix_time INTEGER NOT NULL,
  lat REAL NOT NULL, lon REAL NOT NULL, alt REAL, accuracy_m REAL, hdop REAL, satellites INTEGER,
  speed REAL, bearing REAL, source TEXT NOT NULL,
  PRIMARY KEY (session_id, fix_time));
CREATE TABLE device_heard (
  session_id TEXT NOT NULL REFERENCES session(id) ON DELETE CASCADE, device TEXT NOT NULL,
  mapped INTEGER NOT NULL, uplinks INTEGER NOT NULL, last_heard INTEGER NOT NULL,
  PRIMARY KEY (session_id, device));
CREATE TABLE reception (
  measurement_id TEXT NOT NULL REFERENCES measurement(id) ON DELETE CASCADE, idx INTEGER NOT NULL,
  network_id TEXT, gateway_id TEXT NOT NULL, gateway_eui TEXT, antenna INTEGER,
  time INTEGER, timestamp INTEGER, fine_timestamp INTEGER, enc_fine_ts TEXT, enc_fine_ts_key TEXT,
  channel INTEGER, rssi REAL, signal_rssi REAL, snr REAL, level REAL,
  gw_lat REAL, gw_lon REAL, gw_alt REAL, gw_accuracy REAL, gw_location_source TEXT, description TEXT,
  via_packet_broker INTEGER NOT NULL DEFAULT 0, PRIMARY KEY (measurement_id, idx));
CREATE INDEX reception_gateway ON reception(gateway_id);
CREATE TABLE gateway (
  network_id TEXT NOT NULL DEFAULT '', gateway_id TEXT NOT NULL, eui TEXT, description TEXT,
  lat REAL, lon REAL, alt REAL, accuracy REAL, location_source TEXT, moved INTEGER NOT NULL DEFAULT 0,
  first_seen INTEGER NOT NULL, last_seen INTEGER NOT NULL, receptions INTEGER NOT NULL DEFAULT 0, best_level REAL,
  PRIMARY KEY (network_id, gateway_id));
CREATE TABLE outbox (
  measurement_id TEXT NOT NULL REFERENCES measurement(id) ON DELETE CASCADE, target TEXT NOT NULL,
  state TEXT NOT NULL, attempts INTEGER NOT NULL DEFAULT 0, next_attempt_at INTEGER NOT NULL, sendable_ms INTEGER NOT NULL DEFAULT 0,
  check_result TEXT, last_error TEXT, last_response TEXT, created_at INTEGER NOT NULL, PRIMARY KEY (measurement_id, target));
CREATE INDEX outbox_due ON outbox(target, state, next_attempt_at);
CREATE TABLE target_state (
  target TEXT PRIMARY KEY, failures_in_a_row INTEGER NOT NULL DEFAULT 0, silent_in_a_row INTEGER NOT NULL DEFAULT 0, silent_ms INTEGER NOT NULL DEFAULT 0,
  paused_since INTEGER, pause_reason TEXT, last_status TEXT, last_attempt_at INTEGER, next_probe_at INTEGER);
CREATE TABLE profile (
  id TEXT PRIMARY KEY, name TEXT NOT NULL, type TEXT NOT NULL, host TEXT NOT NULL, port INTEGER NOT NULL,
  tls INTEGER NOT NULL, insecure_ack INTEGER NOT NULL DEFAULT 0, ca_pem TEXT, application_id TEXT, tenant_id TEXT, network_name TEXT,
  device_ids TEXT NOT NULL, all_nodes INTEGER NOT NULL DEFAULT 0, position_modes TEXT NOT NULL DEFAULT '{}',
  topic_prefix TEXT, topic_override TEXT, username TEXT, contribute INTEGER NOT NULL DEFAULT 1, send_to_custom INTEGER NOT NULL DEFAULT 1,
  secret_ref TEXT, source TEXT NOT NULL DEFAULT 'user', created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL);
CREATE TABLE diagnostics_event (id INTEGER PRIMARY KEY AUTOINCREMENT, at INTEGER NOT NULL, kind TEXT NOT NULL, message TEXT NOT NULL);
```

Measurement ids are UUIDv7 (time-ordered). Deleting a session cascades, its
track (`fix`, FDS-4.5) and its devices heard (`device_heard`, FDS-1.7)
included. `measurement.position_method` is `INTERPOLATED`, `NEAREST`,
`PROJECTED` (provisional, not yet settled), `ARRIVAL` or `NODE` (FDS-4.6;
`position_source` is then `node`, `position_age_ms` null); `fix_time` is the
time the position applies to, for `NODE` the reception time.
`measurement.time` is the network's time that uploads carry,
`reception_time` the time that decides the position (FDS §3.2.1); it is
stored so that a provisional measurement can settle after a restart, and
`fix` holds HDOP and satellites so that a point placed from the track passes
or fails the upload check like a live one. `no_position_reason` is set only
for a device in mode `NODE`. `profile.position_modes` is a JSON object from
device to mode and who set it, for example `{"tracker-7": {"mode": "NODE",
"by": "app"}}`; a device that is absent has no mode yet. Exports and
provisioning files carry the mode alone, and what they set counts as set by
the user (FDS §3.7). `outbox.state` is one of `PENDING`, `IN_FLIGHT`,
`DONE`, `RETRY`, `REJECTED`, `EXPIRED`, `DISCARDED`, `WITHHELD`.
`outbox.check_result` holds the reason code and value of a failed upload
check (FDS-10.5) and is null when the measurement passes; it is written
once, with the row, for `WITHHELD` rows and for custom-endpoint rows queued
under the override, and is never overwritten. `last_error` holds only
transport and server errors, redacted (TDS-10.2). `outbox.target` is
`TTNMAPPER` or `CUSTOM`. `sendable_ms` and `silent_ms` are elapsed times in
which sending was possible (FDS-10.2). `session.profile_name` and
`user_agent` are copies, so that a session stays complete when its profile
is deleted; `profile_id` is null for an imported session. The active profile
is the setting `profile.active`. `session.installation_id` is the
installation id (TDS-5.5) of the installation that recorded the session; the
payload builder and the exporters take `userid` / `UserId` from it, never
from the current installation (FDS §3.8). Migrations are numbered `.sqm`
files, verified by SQLDelight's schema verification task and by tests that
open a database of every released version. Until the first release the schema
is changed in place; that release adds its schema file, and from then on every
change is a migration.

`target_state` counts refusals (`failures_in_a_row`) and requests without an
answer (`silent_in_a_row`) apart, because they pause a target after three in a
row and after a day (FDS-10.2). After a restart a target that did not answer
gets one request at once.

The words of the enumerations are stored by name, and `measurement.flags` by
bits: 1 duplicate, 2 late, 4 time estimated, 8 time at arrival, 16 time
unsynchronised. `StoredFormTest` guards both: a change needs a migration.
`check_result` has the form `rule;REASON;value`, and `outbox.created_at` is
the time at which the measurement was received, so the oldest is sent first
also after it has settled.

### 5.2 Transactional outbox (TDS-5.2)

`storeUplink` writes measurement, receptions, gateway upserts and the outbox
rows (ttnmapper.org and/or custom, according to FDS-10.1) in **one**
transaction and then signals the upload workers. The ttnmapper.org and
custom-endpoint rows are written as `WITHHELD` when `IngressCheck` fails
(FDS-10.5), except that the custom-endpoint row is written `PENDING` while
the setting `upload.custom.sendFailingCheck` (default `false`) is on; both
rows record the verdict in `check_result`, so a sent row still shows why it
would have been withheld. Switching the setting off turns, in one
transaction, every custom-endpoint row with a `check_result` in state
`PENDING`, `RETRY`, `EXPIRED`, `DISCARDED` or `REJECTED` into `WITHHELD`, the
last two because *Upload again* would send them after all; an `IN_FLIGHT` row
completes, and when it fails while the setting is off, the worker saves it as
`WITHHELD` instead of `RETRY`. The provisioning key `send_failing_check` of `[upload.custom]`
(FDS §3.7) sets this setting as a read-only value (TDS-5.3). Workers select
only due `PENDING` and `RETRY` rows, so a withheld row is never sent.
Workers read `outbox_due`-indexed batches, mark `IN_FLIGHT` in a
transaction, send, and mark the result. A crash between send and mark leaves
the row `IN_FLIGHT`; the start-up step sets it back to `PENDING`, so the
measurement is sent once more: at most one duplicate per crash, which
ttnmapper.org tolerates, and never a lost one (REQ-NF-010). See
[ADR-0005](adr/ADR-0005-storage-and-outbox.md).

**Start-up** (`SessionRecovery`), before the workers start, in one transaction:

- rows `IN_FLIGHT` become `PENDING`;
- a `next_attempt_at` further ahead than the longest backoff (1 h) becomes
  now plus 1 h, because the clock of a Raspberry Pi may have been wrong when
  it was written;
- rows of a target that this build has no module for and that are not final
  (`PENDING`, `RETRY`, `EXPIRED`) become `DISCARDED`; their number goes into
  the notice of FDS-10.1 (REQ-C-014).

**Stop and switching off.** `discard(scope)` sets `PENDING` and `RETRY` rows
to `DISCARDED` in one transaction and returns their number. The scope is
everything at *Stop*, then also an `IN_FLIGHT` row whose request got no
answer within the 10 s (FDS §5.3); for a switch it is the target and, for
the switch of a profile, its sessions, and then `EXPIRED` and `REJECTED`
rows too (FDS-10.1). *Upload again* is `release(session, targets)`: `DISCARDED`,
`EXPIRED` and `REJECTED` rows of targets that are on become `PENDING` with
`attempts` and `sendable_ms` at 0. `WITHHELD` rows are touched by neither.

**After an interruption on Android** the rows are sent while the app's
process lives; there is no foreground service, no scheduled job and no
WorkManager for them (ADR-0005). Opening the app goes on with them.

A measurement whose position is still provisional (`position_method =
PROJECTED`, FDS-4.3) is stored without outbox rows. `settle` writes its
final position, runs `IngressCheck` and writes the outbox rows in one
transaction. At start-up `settle` runs first for every provisional
measurement, from the `fix` table (FDS-6.1).

### 5.3 Settings (TDS-5.3)

`FileSettings` in `data`, the same on every platform: a text file with a line
`name=value` per setting, read once at start and written on every change to a
temporary file in the same folder, then `fsync` and an atomic rename, so a
power cut on a Pi leaves either the old or the new file, never a truncated
one. Each value has a typed `SettingKey<T>` with its name and default; a value
that does not fit its key counts as not set, and names that this version does
not know are kept. (*Changed 2026-12-24 in WP-2.5*, was: the library
`multiplatform-settings` over `SharedPreferences` and `java.util.Properties`.
Its last release is of November 2024, on the JVM the atomic writing had to be
our own anyway, and every setting is short text.) The shell gives the path:

- **Android:** `settings.properties` in the app's private files.
- **Linux:** `$XDG_CONFIG_HOME/thingsmapper/settings.properties`.
  `java.util.prefs.Preferences` is not used: its Linux store is
  `~/.java/.userPrefs` and cannot follow the XDG paths.
- **iOS (phase 4):** in the app container's *Application Support* directory.

**Uploads** (`UploadSettings`): `upload.consent`, `upload.wifiOnly`,
`upload.custom.enabled`, `.format`, `.auth` (`NONE`, `BEARER`, `BASIC`),
`.headers` (the names, with a comma between them), `.insecureAcknowledged` and
`.sendFailingCheck`, all off or empty by default. The address, the credentials
and the value of each header are secrets (TDS-5.4): `upload.custom.url`,
`upload.custom.credentials`, `upload.custom.header.<name>`.

**Map** (`MapSettings` in `map`): the base map, the layers, the last view,
`map.followRotation`, `map.cacheMb` (0 is the usual size) and `map.own`. The
last one holds the user's own map in one value of five lines, so that it is
never half new: a fingerprint of the address, the zooms, whether `http` is
accepted, the subdomains and the attribution. The address itself is the secret
`map.own.address`. The fingerprint makes the setting change with the address.

**Two levels of detail** (REQ-F-197). Each `SettingKey` and each
`ProfileFieldRule` carries a `DetailLevel`, `BASIC` or `ALL` (`Level` in
`core` is the signal level). One pure function in `core` decides what is
shown: the level is `BASIC`, or *Show all settings* is on, or the value
differs from the default. The screens ask only this function, so a new
setting cannot be forgotten: without a level it does not compile.

**Other settings:** `AppSettings` (*Show all settings*, language, active
profile, log level, size limit, and two notes of the app itself: the warning
about keys in a file was closed, and which interruption was told last), `MappingSettings` (freshness window, live
threshold, accuracy warning, merging, experiment) and `ReceiverSettings` (source, port, baud
rate, fixed position). A number out of its range counts as the nearest one in
it.

The provisioning file (FDS §3.7) overlays settings and secrets as read-only
values: `FixedValues` in `core` lies over the two stores, and writing a fixed
value is a programming error, because the screens show it as read-only. The
file is a separate, human-written one that the application never writes.
`ProvisioningReader` in the desktop shell reads it with `tomlj`, which knows
the line of every key (*changed 2026-12-25 in WP-2.11*, was `tomlkt`, which
does not). A `Section` remembers which keys were asked for; what is left over
is reported as unknown. The fields of a profile are judged by the
`ProfileFieldSpec` of its module, as in the form. A problem is a value
(kind, line, key, detail), so that the screens can translate it. The profiles
get an id `file:<name>` and are written into the `ProfileStore` at start,
because sessions refer to them; their secrets stay in memory.

### 5.4 Secret store (TDS-5.4)

`expect class PlatformSecretStore : SecretStore`.

- **Android:** AES-256-GCM with a key generated in the Android Keystore
  (`setUserAuthenticationRequired(false)`, StrongBox when available),
  ciphertexts in a file in `noBackupFilesDir`, because the key never leaves
  the phone and a ciphertext on another phone is worthless; the deprecated
  `security-crypto` library is not used. `KeystoreSecrets` in `data` binds each
  ciphertext to its `SecretRef` (additional data of GCM), so one cannot be put in
  the place of another.
- **JVM (Linux):** if the Secret Service D-Bus API is reachable
  (`org.freedesktop.secrets`, via `dbus-java`) and its default collection
  exists and is unlocked, secrets go there; otherwise a file `secrets.json`
  under the config directory with mode `0600` (`PosixFilePermissions`) and a
  one-time warning in the UI. A locked keyring is not opened, because that
  asks the user a question that a kiosk cannot answer: a device that signs in
  without a password thus uses the file. The app asks only a session bus that
  the system names (`DBUS_SESSION_BUS_ADDRESS`, or `bus` in
  `XDG_RUNTIME_DIR`); without one, `dbus-java` would look up the name of the
  computer on the network, which can take very long. A call waits 5 s at most. When the
  keyring fails later, the secret goes to the file; the file is asked first
  and is emptied of a secret that the keyring takes, so the newest value
  counts. Kiosk
  provisioning secrets are read from `*_file`/`*_env` and cached in memory
  only. Before a `*_file` is read, `Files.getOwner` must equal the process
  user and `Files.getPosixFilePermissions` must contain no `GROUP_*` or
  `OTHERS_*` bit (FDS §3.7); otherwise the profile, or the custom endpoint
  of `[upload.custom]`, is refused with a diagnostic and the secret is not
  read. A refused custom endpoint stays off; ttnmapper.org uploads are not
  affected.
- `get` returns null when there is no value and also when the value cannot
  be decrypted or read (a restored phone, a changed Keystore, a removed
  keyring). The profile then shows the secret as *not set* and asks for it;
  it is never an exception that stops the app.
- The `Secret` type never implements `toString()` with its content; logging
  a `Secret` prints `«secret»`.

### 5.5 Installation id (TDS-5.5)

`InstallationIdStore` (port in `core`, `FileInstallationId` in `data`) with one
operation, `get(): InstallationId`, which creates the id on first use and
returns the stored value afterwards (FDS §3.8, REQ-C-012). The DI graph
resolves it during application start-up, before onboarding, settings
defaults (default experiment name) or the pipeline can read it. Creation is
idempotent and serialised (a mutex in the store), so two first-start code
paths cannot produce two ids. The id is kept apart from the settings store
so that no settings mechanism — backup, export, provisioning overlay,
Free → Paid transfer — can carry it. The file has the same form on every
platform (below, under JVM); the shell gives its path and, on Linux, the
machine id. A file that cannot be read gives a new id, which is recorded like
one of another machine; an id made while the machine was unknown takes the
first machine that is.

- **Android:** file `no_backup/installation.json` in the app's private
  storage, written with a temporary file and an atomic rename.
  `noBackupFilesDir` is never included in Auto Backup; on Android 12+
  device-to-device transfer ignores `android:allowBackup="false"`, so
  `res/xml/data_extraction_rules.xml` (referenced by
  `android:dataExtractionRules`) excludes every domain of the app from
  `<cloud-backup>` and `<device-transfer>`, and `full_backup_content.xml`
  does the same for Android 8–11: neither the id, nor sessions, profiles or
  settings move to a new phone by themselves; the user exports what they
  want to take along (REQ-NF-021, REQ-C-012). The Free and Paid editions
  have separate application ids and therefore separate files.
- **JVM (Linux desktop, Raspberry Pi):** file
  `$XDG_DATA_HOME/thingsmapper/installation.json`
  (`{"id": "<uuid>", "machine": "<fingerprint>", "created_at": "<ISO-8601>"}`),
  written atomically like `settings.properties` (TDS-5.3), mode `0600`. The
  fingerprint is the first 16 bytes, hex, of
  HMAC-SHA-256(key = the machine id from `/etc/machine-id`, message =
  `thingsmapper-installation`) — an application-specific value, so the
  machine id itself is not stored (as `machine-id(5)` recommends). At start
  the fingerprint is recomputed; on a mismatch a new id is created, the old
  file is replaced, and the diagnostics event `INSTALLATION_ID_RENEWED`
  (with old and new id) is recorded. An empty or missing `/etc/machine-id`
  disables the check and is reported once in the diagnostics.
- **iOS (phase 4):** a file in the app container's *Application Support*
  directory with `isExcludedFromBackup` set. Not in the keychain: keychain
  items survive an uninstall and can be restored to another device, which
  would make the id outlive its installation.

## 6. Network (TDS-6)

### 6.1 MQTT (TDS-6.1)

`MqttTransport : LinkTransport`, JVM/Android implementation on **HiveMQ MQTT Client**
(Apache-2.0, MQTT 3.1.1 and 5, TLS with a `TrustManagerFactory` of our own,
Netty based, works on Android API 24+ and on JVM;
[ADR-0006](adr/ADR-0006-mqtt-client.md)). Settings per FDS-3.1: MQTT 3.1.1
(the only version of The Things Stack, and every broker of ChirpStack knows it), clean session, keep-alive 30 s, QoS 0,
client id `thingsmapper-` + 8 random base32 chars, automatic reconnect
disabled in the library and implemented by the core's `ReconnectingLink` (so
that backoff, jitter and terminal errors are under test), 10 s each for the
connection, the TLS handshake and the answer to the login. A login under way
cannot be called back in this library: when it succeeds after a *Stop*, the
connection is closed at once. TLS: on Android the system's certificate authorities; on Linux those
of the bundled Java runtime and, when the file exists, those of the system
(`/etc/ssl/certs/ca-certificates.crt`), because the bundled runtime does not
read the system's list and an authority that the administrator installed
would otherwise be refused; plus the profile's own CA (PEM), all in one
trust manager. The name of the server is checked against its certificate. A refused certificate is reported as
`LinkError.Certificate(subject, issuer)`, which is transient (FDS-3.1); after
`disconnect` the flow `messages` hands over what had arrived and then ends,
because a *Stop* waits for that (at most 2 s); `LinkError.Transport` names the
step that failed (`HOST_NOT_FOUND`, `UNREACHABLE`, `TIMEOUT`, `TLS`,
`SERVER_UNAVAILABLE`, `LOST`; FDS-1.4);
plaintext only with `insecure_ack`. Message payloads are handed to the
pipeline as byte arrays without copying into strings until parsing.

### 6.2 HTTP (TDS-6.2)

Ktor client 3.x with the OkHttp engine on Android/JVM (Darwin later),
`HttpTimeout` (connect 10 s, request 30 s, and for uploads the socket 30 s
too: without it OkHttp gives up after 10 s of silence), `UserAgent` plugin with
`ThingsMapper/<version> (<platform>; <os>)`, for tiles the text of FDS-8.2, `ContentNegotiation` with
`kotlinx.serialization`. Used by `HttpUploads` (POST JSON; reads at most 64 000
characters of an answer, reports the kind of an error and never its text,
which could hold the address), the tile
fetcher (GET with `If-None-Match`/`If-Modified-Since`, `Cache-Control`
honoured, ≤ 2 concurrent per host through a per-host semaphore, no cookies,
redirects within the same host only, at most 1 MB per tile), the
optional gateway-details lookup and `proxy-client`. The latter sets its own
request and socket timeout of 45 s per request, because the proxy holds a
request for up to 30 s (FDS-3.6): with the default an idle stream would end
in a timeout each time.

### 6.3 Connectivity (TDS-6.3)

`AndroidConnectivity` and `DesktopConnectivity` in `net` implement the
`Connectivity` port. They never contact a
host to find out whether there is a network: a probe of ttnmapper.org would
reach that service without consent (REQ-C-014), and any other host would
learn when somebody maps.

- **Android:** `ConnectivityManager` callback for the default network;
  *online* with the capability `INTERNET`; the kind from its transport:
  `TRANSPORT_WIFI`, `TRANSPORT_ETHERNET`, `TRANSPORT_CELLULAR`; a VPN counts
  as the network below it.
- **JVM (Linux):** the interfaces and the default route, read from the
  system every 10 s (`NetworkInterface`, `/proc/net/route`,
  `/sys/class/net`): *online* when an interface that is up and has a carrier
  has a default route, or an address in a network without one, because a
  custom endpoint may stand in the same LAN; the kind from the interface
  (`wireless` → `WIFI`, Ethernet → `WIRED`, `wwan` → `CELLULAR`), for a VPN from
  the physical interface below it. On another desktop than Linux, which only
  developers use, the kind is `OTHER`. (*Changed 2026-12-24 in WP-2.8*, was
  also: a connected MQTT link and a successful upload confirm it at once. The
  system knows it as fast, and the port stays independent of its users.)

*Wi-Fi only* (FDS-10.2) lets the upload workers wait unless the kind is
`WIFI` or `WIRED`. Whether the network is *metered* is not looked at: a
mobile router (MiFi) is Wi-Fi. A change to a usable network wakes the
workers for an immediate attempt.

### 6.4 Node interface and radio node on the Raspberry Pi (TDS-6.4)

The mapper contains no LoRaWAN stack and drives no radio (REQ-NF-048,
[ADR-0016](adr/ADR-0016-node-interface.md)). A node that travels along needs
no connection at all (`node-unconnected`), and that stays the base case. A
connected node is reached through the node interface; its contract is
[document 11](11-node-interface.md), which holds the messages, the times and
the duties of both sides. This section says how the mapper is built around
it.

```mermaid
flowchart LR
  subgraph M["Mapper"]
    S["NodeSource"] --- L["node-link<br/>messages, version, abilities"]
    L --- C1["node-socket"]
    L --- C2["node-usb, node-ble (later)"]
  end
  C1 -- "local socket" --- N1["Node program on the Pi<br/>stack A or B, radio X or Y"]
  C2 -- "USB, Bluetooth LE" --- N2["Node with its own controller<br/>any stack, any radio"]
  G["GPS receiver<br/>on a shield or on USB"] -- "serial port" --> M
  N0["Unconnected node<br/>travels along"] -. "uplinks, by way of the network server" .-> M
```

- **Layers.** A connection module supplies a stream of bytes and nothing
  else. `node-link` reads and writes the messages, checks the version, and
  offers `NodeSource` to `core`. `NodeSource` gets commands besides its
  observations with WP-4.7 (ADR-0015): send, set up, change settings, join.
- **Node program on the Pi** (REQ-F-177, *Could*, OP-16, WP-4.5). A process
  of its own with the stack, the radio driver, the keys, the frame counters
  and the join counter, which it stores and never reuses. It keeps the
  region's limits, the duty cycle unless the user has switched it off
  (REQ-F-194), and, on The Things Network, the fair use policy. It lives
  outside this repository. The first one exists as a test: RadioLib on an
  RFM95 (ADR-0016, *Context*). A second one is planned in front of a LoStik
  (RN2483 on USB): it translates that module's text commands. A node program
  gets its keys through the mapper or from a file of its own (REQ-F-193).
- **Requests.** `node-link` has one request open at a time and gives it up
  after 30 s (*unknown*). It sends *hello* after connecting and every 30 s
  when it has nothing else to say. It turns the `age_ms` of a report into a
  time on the scale of the positions (TDS-10.5).
- **Channels** (REQ-F-201). `node-link` offers the list of the last *state*
  and nothing else; the mapper has no channel plans. The list is empty until
  the node has joined, and again when the node says *hello* without being
  asked.
- **Observations.** Per uplink what was sent (content, frame counter,
  frequency, data rate, power, airtime, age), per downlink what was received
  (content, port, receive window, RSSI, SNR), with each the state of the
  radio at that moment, and the margin and number of gateways of a link
  check. The pipeline joins these with the network source's view of the same
  frame by DevEUI, join session and frame counter (ADR-0015 D5).
- **Set-up and keys** (REQ-F-193). A key goes from the secret field straight
  into the message *commission* and is cleared after it; it never reaches
  the profile, the `SecretStore`, the database, the log or an export.
  `node-link` logs *commission* by its name only. The switch for the duty
  cycle limit is a setting of the node in the profile, and `node-link` sends
  it again after each *hello*.
- **Loss of the node.** When the connection breaks, the module tries again
  with the backoff of the link state machine; the session goes on, and
  Diagnostics shows the state. What was sent meanwhile is *unknown*.
- **GPS.** The mapper reads the receiver through its position source; a
  serial port has one reader. The mapper composes the payload; a node with a
  receiver of its own can be asked to send its own position (ADR-0016 D7).

## 7. Map (TDS-7)

### 7.1 Model and projection (TDS-7.1)

`Camera(centreLat, centreLon, zoom: Double, rotationDeg, viewportPx)`;
Web Mercator helpers convert lat/lon ↔ world coordinates at zoom 0 in
`[0,1)²` (doubles). Overlay geometry is stored in world coordinates once;
per frame only an affine transform (scale by `2^zoom·tileSize`, translate,
rotate) is applied — cheap enough for 20 k points (REQ-NF-003).

### 7.2 Tiles (TDS-7.2)

`TileSource` holds the address template, the zoom range and the `Attribution`
of a source: its text, and the page about its licence. It takes `https`, and
`http` only where the user has accepted it.

`BaseMap` holds the user's choices (*Standard*, *Grey*, *Night*, *Own map*) and
gives the `MapStyle` for the theme: with a dark theme *Standard* gets the night
style (FDS-8.2). The style is a colour matrix, and `TileLoader` applies it once
to each tile, when that enters the memory: a filter in every frame is slow
without a graphics chip. The disk keeps the tile as the server gave it. After a
change of style the tiles in view are read from the disk again, without a
request, and the old ones stay until then (TC-MA-16). The night style turns
light into dark and keeps every hue, so water stays blue. The style also gives
the ground, which shows where there is no tile, and the `MapColours` of the
outlines.

`TileLoader` gets the tiles through `TilePort`, which `net` implements
(`HttpTiles`, TDS-6.2). The map tells it which tiles it shows, those of the
centre first. For each of them:

1. **Memory:** the pictures in view and those used last, 64 or twice as many
   as the map shows if that is more.
2. **Disk:** `TileStore`, one file per tile with its validators and the time
   until which it is good, in a folder per address template. An old tile is
   shown at once and then asked for again.
3. **Server:** at most two at a time, with `If-None-Match` or
   `If-Modified-Since`. A tile is good for as long as `Cache-Control` or
   `Expires` says, 7 days when the server says nothing, and 5 minutes at least.

What spares the server and the data volume (REQ-NF-006, REQ-NF-007): a tile
that is in view for less than 150 ms, while the map zooms or is thrown, is not
downloaded; nothing is downloaded that is not in view; after a failure all
downloads pause for 1 s, then four times as long each time up to 5 minutes, or
as long as `Retry-After` says; a tile that the server does not have is asked
for again after a day.

The disk store has a limit (200 MB on a phone, 1 GB on desktop and Pi). When it
is full it deletes files down to 90 %, the oldest first, and those used since
the program started last. The time of the last use is not written down for
every tile, because each write wears the memory card of a Pi. The user can
change the limit (`map.cacheMb`): `MapCache` in `ui` sets it, and a smaller one
deletes at once.

`OwnMap` is the user's own source with its problems (no address, no `{z}`,
`{x}` or `{y}`, not encrypted, subdomains, attribution, zooms); `OwnMapStore`
keeps it (TDS-5.3). `MapModel` makes a `TileLoader` of its own for it and shows
the usual map when it cannot be read. An address that the HTTP client refuses
gives a missing tile, not an exception.

While a tile is missing, the map shows the part of a coarser tile (up to five
levels) or the four finer ones that are in memory, so it does not flash white.

### 7.3 Renderer (TDS-7.3)

**A frame does not draw the points and lines; it moves a picture of them.**
`OverlayPainter` draws lines, gateways and points into a picture in the
background. A frame draws the tiles, puts that picture where its content is
now, and draws on top what the picture does not have yet: provisional points,
new points with their lines, gateways whose colour changed (with the points
that lie on them, which stay on top), and the ring of the newest point. So a
new uplink shows on the next frame, and the frame rate does not depend on the
number of points. New lines lie over older points until the next picture.
There are two such pictures (`Overlay`):

- the **sharp** one, a fifth larger than the map on each side, drawn once the
  map has rested for 0.1 s; its drawing ends early when the map moves again.
  For new uplinks it is drawn again after ten times as long as it took to draw,
  so that it takes a tenth of one processor core at most, or at once when more
  than 30 points or lines are missing, or a settled point was moved.
  While the map moves at another zoom than that of this picture, only the draft
  shows, because scaling costs time in every frame;
- the **draft**, 1.5 to 3 times as wide and high as the map, with one pixel per
  dp and lines of one pixel that are not smoothed. It is drawn while the map
  moves, and only when the last one has less than half of its room left, is
  more than half a zoom level off, or misses as much as above; and once when
  zooming ends, because a scaled picture slows down every frame. Of more than
  5 000 lines it leaves some out, evenly. It shows around the sharp picture, in up
  to four strips because a clip with a hole is slow without a graphics chip,
  and alone where the zoom differs too much for that one.

A picture that is replaced gives its memory back two frames later
(`ImageBitmap.release`): it takes 3 to 6 MB on a Pi and up to 19 MB on a
phone, outside the Java heap, so the garbage collector sees no reason to hurry.

One sharp picture alone is not enough: it takes up to some seconds on a phone,
and a map that kept moving showed points and lines on 33 % of its area there
and on 64 % on the Pi 4, at 60 fps. So a frame rate says nothing without that
share (`MapState.covered`, TC-P-03).

Measured on the Raspberry Pi 3B, drawing by software, 800×480, 20 000 of each:

| What | Time |
|---|---|
| Lines drawn anew: smooth 2 px / 1 px / hairline without smoothing | 1 124 / 250 / 36 ms |
| Points drawn anew: as circles / as copies of a small picture | 361 / 130 ms |
| The finished picture moved / scaled | 3 / 21 ms |

Therefore lines are 1 dp wide, and points and gateways are copies of small
pictures that `Symbols` draws once per look.

The light edge of blue and black lines on the night map (04 §2.1) is a line of
twice the width below each of them. In a draft that takes too long, so there it
is the same line once more, one pixel to the side. `MapColours.edge` says which
levels have one.

```kotlin
internal interface DrawTarget {              // many shapes per call: each call into the library costs
    fun drawLines(segments: FloatArray, count: Int, argb: Int, widthPx: Float)
    fun drawSymbols(centres: FloatArray, symbols: ByteArray, count: Int, pictures: List<ImageBitmap>)
}
```

Implementations: `SkiaDrawTarget` (desktop and iOS, source set `skiko`) and
`AndroidDrawTarget` (over `android.graphics.Canvas`, also for the car's
`SurfaceCallback`); the calls of Compose itself draw shape by shape.

**Gateways that overlap.** `Markers` depends on the places of the gateways and
the zoom only, so symbols do not change while the map moves or turns. In the
order in which they were heard, each gateway joins the nearest symbol within
16 dp or gets one of its own; so a new gateway changes only what lies around
it. From zoom 15 a group is spread when it then touches no other symbol. The
other groups also take what lies within 26 dp, where the count would cover it.
200 gateways need no spatial index.

A picture keeps its `Markers`, and what is drawn on top uses the same ones. A
gateway that is not in the picture yet is drawn alone at its place, and the
sharp picture is drawn again at once. A tap finds the nearest symbol within
24 dp: `onGateway` for one gateway, and for a group the map zooms in, in steps
of half a level, until it falls apart.

`Texts` draws each id and count once, as a picture, on the thread of the
screen, because it shares the fonts with the rest of the screen; the drawing in
the background then only copies them. An id has an edge in the colour of the
surface, so that it can be read on a street or a line.

`MapScene` holds the track, points, lines and gateways in arrays of primitives, in
world coordinates; its order is that of FDS-8.1:

| Layer | Data structure | Technique |
|---|---|---|
| `TileLayer` | visible tile set from camera | the ground where a tile is missing; draw the tiles, which are in their style already (TDS-7.2) |
| `TrackLayer` | corners of the line, and where a part starts (`Track`); `TrackPen` makes them out of the fixes (below) | one `drawLines` call with round ends, 3 dp wide in the draft too |
| `LineLayer` | number of the point and of the gateway, and the `LevelClass`, so that the lines of a point that settles move with it | one `drawLines` call per class; optional "last N minutes" limit |
| `MarkerLayer` | gateways with valid location, their id and their state (latest uplink / earlier only); `Markers` has the symbols for one zoom | `MarkerPainter`: one small picture per state (no network logos); gateways closer than 16 dp are spread on a small circle with hairlines to their position, or drawn as one symbol with a count (below); label at zoom ≥ 11 where labels do not collide; drawn **below** `PointLayer` (FDS-8.1) |
| `PointLayer` | place, `LevelClass` and look (live, late, Packet Broker only, earlier session) of each point, by its number, so that a settled point moves in O(1) | copies of one small picture per class and look (late: dashed outline; Packet Broker only: a ring without fill, FDS-8.1; earlier session: 8 dp with a grey outline, below the others, GUI-OP-11); of the points in the same 2 dp only the newest is drawn, so 100 k points stay cheap; the ring of the newest live point drawn last (FDS-8.6) |
| `PositionLayer` | current fix, heading, accuracy; empty in a session that does not use the app's position (FDS-4.6) | `MapState.position`, drawn in every frame on top of all else: circle, and an arrow or, without a heading, a dot |
| attribution | text and page of the source in use | part of `MapView`, so no screen can leave it out; a strip along the lower edge, clear of the system bars. A tap opens the page in the browser, or calls `openPage`, with which the kiosk shows its `LinkCard`; a drag that starts there moves the map |
| legend | Compose overlay (not drawn by the renderer) | |

Incremental updates: `SessionEvent`s append to the arrays (O(1)).

**The track** (FDS-8.7). `TrackStore` reports every fix that it takes into the
track as `SessionEvent.Moved`; `MapModel` first reads the stored ones
(`FixStore.between`), then takes the events. `TrackPen` keeps the range of
directions in which the line from the last corner passes all fixes since then at
3 m at most: a fix in that range moves the end, another one starts at a new
corner. So 28 800 fixes of eight hours in a town, with a bend every 16 s, are 7 200
corners, and a straight road is one line. The fixes change `MapScene.steps` and not its version, so that
they alone cause no new picture: each frame draws the end that the picture misses,
*under* the picture, up to 30 corners; then the picture is drawn again. Measured
(2026-12-26, map trial with 20 000 points and lines): the frame rates with this track
and without it are the same, on the Pi 3B 12 to 36 fps, on the Pi 4 and the Galaxy S9 60 fps.

Gestures (`MapView`
composable): drag, pinch, wheel, double-tap, fling with decay; follow mode
per FDS-8.4. `ZoomButtons` has *plus* and *minus*, for the desktop and the kiosk. Performance is validated
by the spike in WP-2.4 (`app/desktop`, task `mapTrial`, and `tools/map-trial` on a phone); if the targets are
missed, `MapComposeMP` takes over for the Compose shells while
the car keeps the own renderer ([ADR-0003](adr/ADR-0003-map-rendering.md)).

**Following.** `Following` (`MapState.following`) sets the centre of the map at
every new fix, or in the modes `NEWEST_POINT` and `NEWEST_POINT_OUTSIDE` at a
new live point (FDS-8.4). The map steps and does not glide between two fixes: a
glide would draw every frame, all day, on a Pi that can hardly keep up. A step
does not begin a new picture as a drag does; the one there is reaches 20 % beyond
the edges. Otherwise a picture that takes longer than a second would never be
finished. The next one is begun when half of that edge is left, or a strip of the
draft shows for a moment; the draft itself is not drawn again. `isNew` tells a map without a
stored state, which the first position brings to zoom 16. What is still missing:
keeping the position in the part of the map that a sheet leaves free (SCR-02).

**Follow rotation** (FDS-8.4, REQ-F-200). With `Following.turns`, a step also
sets `Camera.rotationDeg` to minus the bearing of the fix, when that is 10
degrees or more from the direction the map has. The direction of a fix trembles
on a straight road too, and every turn needs a new picture, because a finished
one serves one direction only (`Overlay.suits`). The re-centre control and
switching the setting on turn the map exactly. A fix with a bearing but without a
speed is believed. The map turns in one step, as it moves.

Until the new picture is there, the last sharp one is drawn turned, with its
symbols for that moment; the draft may lie far behind a map that follows. Turned
tiles overlap by one pixel: their edges are smoothed, and the ground would shine
through as a thin line.

Measured on the Galaxy S9 (2026-12-24) with 20 000 points and lines, at 50 km/h,
with a bend of 90 degrees every 16 s and a bearing that trembles by 2 degrees:

| | Frames per second | Pictures per second | Processor |
|---|---|---|---|
| North up | 58 | 0.2 | 61 % of a core |
| The map turns | 58 | 0.9 | 95 % of a core |

On the straight parts the map did not turn. It is not measured on a Pi, which
does not offer the setting.

A real drive with the S9 confirms the 10 degrees (2026-12-24, 22 minutes, up to
73 km/h, in a town and outside it). The same directions with other limits:

| Limit | Turns | Of these without a bend | Map beside the direction, 95 % |
|---|---|---|---|
| 5° | 256 | 19 | 4.4° |
| 10° | 164 | 7 | 8.9° |
| 15° | 122 | 6 | 13.0° |
| 20° | 88 | 2 | 17.2° |

*Without a bend* means that the direction before and after differs by less than
5 degrees. A smaller limit turns the map for nothing more often; a larger one saves little
and leaves the map further behind.

The map draws only within its own edges (`clipRect`): the pictures are larger
than the map, and on the kiosk the indicators stand beside it.

**Swipe and double tap.** After a swipe the map glides on in a straight line and
loses speed by a factor e in 0.24 s; it ends at 30 dp/s, after which nobody sees
it move. The speed is that of the last 150 ms, because a Pi 3B that draws the map
sees a finger at 15 places a second only. Below 100 dp/s, and when the system's
animations are off, the map stays where it was left. A double tap zooms in to the
next whole level. The first tap does not wait for a second one: a gateway opens
at once.

**Settling points.** A provisional point is drawn on top of the pictures. When it
settles, `Slides` moves it to its final place in 200 ms, with its line and the
ring, and only then a picture gets it. The points go by the clock and not by
frames, so that with the display off, when nothing is drawn, they arrive too.
With the animations of the system off they jump.

**Approved pictures.** `GoldenTest` draws a fixed scene and compares it with ten
pictures that the maintainer has approved (TC-MA-11, 12, 15). Drawn on macOS and
on Linux (Raspberry Pi 4) they differ by up to 6 of 255 in a colour, along smooth
edges; 8 is allowed. Letters differ much more, as each system has its own font,
so the places of names and counts are left out, and other tests look there.

**Two fingers on the kiosk.** Compose for desktop passes on mouse events only,
so a window gets one finger. `TouchScreen` (JVM) therefore reads the fingers from
the kernel, `/dev/input/event*`, and `MapState.touched` moves and zooms the map
with two of them, if the window also got a mouse press on the map: what lies
over the map keeps its touches. For the 7-inch display, which reports the pixels
of the screen, and a map that is not turned or scaled by the desktop. The user
needs the group `input` (on both test Pis they have it); without it only the
buttons zoom. That group can read every keyboard and mouse, so the app
opens only the touch display.

**Frame rates** (2026-12-23, 20 000 points and lines, 200 gateways; panning at
360 dp a second, 30 s per phase). The tiles came from `tile-server.py`, on the
Pi 3B all of them from its memory card:

| | Pan | Zoom | Pan, 5 uplinks/s | Peak memory |
|---|---|---|---|---|
| Pi 3B, `SOFTWARE`, X server with shared memory (`Xwayland -shm`), 800×480 | 28 fps | 14 fps | 20 fps | 166 MB |
| The same with the JVM's usual compilers | 25 fps | 12 fps | 20 fps | 206 MB |
| Pi 4, graphics chip (`OPENGL`), 800×444 | 60 fps | 60 fps | 60 fps | 256 MB |
| Galaxy S9, Android 10, 1080×2220 | 60 fps | 60 fps | 60 fps | 408 MB (276 with tiles made up) |

Points and lines cover the whole map on average. On the Pi 3B a draft can come
late: while zooming they covered 63 % at the worst moment.

With the attribution, and tiles that still had to be downloaded, the Pi 3B
reaches 27, 13.5 and 20 fps with at most 189 MB, and the same in the night style
(193 MB); the Galaxy S9 stays at 60 fps in both (368 and 373 MB). The edge of
dark lines at night costs the Pi 3B about 1 fps: from the same temperature
(56 °C) and in phases of 20 s it reached 25, 13 and 20 fps in the standard
style, and 24, 13 and 19 at night. Heat costs more than that: started warm, it
panned at 23 fps. With the ids of 200 gateways it reaches 27, 13 and 20 fps
with at most 200 MB.

Following (2026-12-24) at 100 km/h and zoom 16, with a fix each second and 5
uplinks a second: 35 to 41 fps on the Pi 3B, 59 on the Pi 4 and 60 on the Galaxy
S9, without a strip that is missing. That counts every frame; a map that only
follows draws one a second. Without uplinks that takes 59 % of a core on the Pi 3B
(20 000 points and lines, half a minute after the start) and 9 % on the Pi 4
(2000). With a new uplink each second as well, whose point slides when it
settles, it is 31 % on the Pi 4.

Until 2026-12-24 the window of the trial hung over the right and lower edge of the
display of the Pi 3B by 48 pixels. Measured again on the whole display it is as
fast: 26.5, 13.1 and 19.7 fps, and 35.5 while following, with at most 199 MB.

**Warming up.** On the Pi 3B the usual compilers of the JVM take 60 to 125 % of
a core for the first minutes. With phases of 5 s, and tiles from the card, the
map then ran at 13 to 18 fps while panning and 8 to 10 while zooming, below
REQ-NF-003. With the quick compiler alone (row *Java* in §9.3) it is 25 and
14 fps from the start.

60 fps is the limit of the displays. The Pi 4 (4 GB, Debian 12, Wayfire) shows a panel of its
desktop above the window. All three meet REQ-NF-003. The Java heap stays below
30 MB. Before replaced pictures gave their memory back at once, the peaks in the
same run were 278 MB on the Pi 3B and 271 and 349 MB on the Pi 4 (software and
graphics chip), rising all the time.

On the Pi 3B a draft with all 20 000 lines took about a second, and zooming
was at 8.5 fps with it; the sharp picture takes 3.5 s.

On the Pi 3B nothing was swapped. Without shared memory the map was half as
fast there, and even an empty window reaches 15 fps only: most of a frame is
the way of the picture to the screen, through a socket to Xwayland and from
there to the graphics chip. With shared memory that way is short. So the
kiosk on a Pi 3B needs it: labwc starts the program named in `WLR_XWAYLAND`,
a script that calls Xwayland with `-shm` added (row *Kiosk* in §9.3).

## 8. UI (TDS-8)

- **Compose Multiplatform** (Material 3), `androidx.lifecycle` `ViewModel`
  and `androidx.navigation` in their multiplatform artefacts; one
  `NavHost` with the destinations of GUI design §3.
- **State:** each screen has a `ViewModel` (base `ScreenModel`) exposing a single immutable
  `UiState` `StateFlow` built from core flows (`SessionState`,
  `PositionState`, `LinkState`, `OutboxState`, `SessionSnapshot`); events go
  back as sealed `UiEvent`s. `HomeModel` holds what the map and the drive
  view share (`HomeState`: indicators, primary control, session, banners and the
  figures of the last packet); the car screens reuse it.
- **Adaptive layout:** `AppLayout` selects phone (bottom navigation),
  desktop (rail + side panel, from 840 × 480 dp) or kiosk (`AppMode.KIOSK` from
  config); the kiosk has one layout, 800×480. Two numbers do that, so the
  library with `WindowSizeClass` is not needed. `AppFrame` draws what stands
  around every screen and hands the screen the room that the bars, the buttons
  of the system and the camera leave free (TC-MA-20); only the map draws beyond it.
- **Theme:** tokens of GUI design §2.1 as `ColorScheme`s; `LevelColors`
  constant object; `Measures` holds what the kiosk has larger: touch targets
  (≥ 64 px), the letters, icons and the indicator bar. *Auto* (FDS-12.3) is resolved in one place, from
  a flow the shell supplies: the system's setting, in the car
  `CarContext.isDarkMode`, on the kiosk `isNight(position, time)`. That is a
  pure function in `core`: the centre of the sun lower than 0.833° below the
  horizon, the usual definition of sunset. The kiosk evaluates it once a
  minute, on the GNSS time scale (TDS-10.5), and stores the last result (`SunTheme` in `core`). It
  asks no desktop portal for its theme, so WP-3.1 can leave the portal out
  of the session (TDS-9.3).
  The drive view uses the same calculation on every platform (`SunModel`,
  `sunThemeOf` in `core`): the place is the current fix, else that of the last
  packet, else of the newest measurement in the database, which is asked for
  only while nothing else is known. While the drive view is open at night the
  whole window takes the dark tokens, with the navigation; the shell has to give the
  bars of the system the same look (WP-2.12).
- **Profiles:** `ProfilesModel` belongs to the application and not to the
  screen, so that a form that is half filled in is still there after a look at
  the map. It holds a `ProfileEditor` while one is open, which has three parts:
  `ProfileForm` (a `TextFieldState` for each field of the `ProfileFieldSpec`, and
  from them the profile and what is wrong with it), `KeyCheck` (when the key is
  looked up: 400 ms after it came to rest, at once when a preset host is chosen,
  else on request) and `NodeSearch` (the connection test, for as long as its
  screen shows). The secret lives in a `TextFieldState` of the model and is never
  saved with the state of the screen. `EditorPage` draws the fields in the order
  of the description; a new network server needs texts only for a field that is
  new. Counted things have two texts, for one and for many, which is all that
  English and Dutch need.
- **Keyboard of a phone:** `AppFrame` keeps clear of the bars and the camera, not
  of the keyboard, which covers the navigation. It tells the content how high the
  part below it is, so that `imePadding` leaves room for the rest only. The
  activity needs `adjustResize` in the manifest (WP-2.12); else Android 10
  shifts the whole window up.
- **Resources:** Compose Multiplatform resources for strings (`values/`,
  `values-nl/`), ICU plurals, no hard-coded user-facing strings. The decimal
  sign is one of the texts, because Kotlin has no number format on iOS. A view
  model hands over a `Phrase`, the key of a text with its values, and only the
  screen turns it into words. Android Lint does not see texts in
  composables, so `scripts/check-texts.py` looks for them (TC-SO-04).
- **Accessibility:** semantics on every control; content descriptions from
  resources; focus order set explicitly on the map screen.
- **Secret fields:** one `SecretField` composable for every secret
  (FDS-1.1): hidden by default (`OutlinedSecureTextField`, which also
  refuses to copy or cut the hidden text),
  a trailing eye icon toggles it (content description *Show* / *Hide*),
  hidden again when the screen leaves composition; keyboard type
  *password* with auto-correction and capitalisation off, which keyboards
  treat as a password field (no suggestions, no learning); pasted text is
  stored as it is. The check of a The Things Stack API key (FDS-1.2) and
  the paste rule `{application}@{tenant}` → application id and tenant are
  pure functions in `ProfileFieldSpec`.
- **Touch keyboard:** `SoftKeyboard`, a composable of the app (letters,
  digits and symbols, digits only), shown for every text field when
  `AppMode.KIOSK`, also when the system has an on-screen keyboard; key
  events of a connected keyboard keep working (REQ-F-130).
- **Links and QR codes:** `LinkCard` shows an address as a QR code in the
  kiosk and opens the browser elsewhere; `qrCode` (`expect`/`actual`:
  ZXing core on Android and JVM, Core Image on iOS) gives the squares of a code,
  or nothing when the text is too long, and `QrPicture` draws them, also for
  *Show QR code* (FDS-1.5). Core Image draws only in a simulator that is started
  and on an iPhone, not in the bare process of an iOS test.
- **Diagnostics:** `DiagnosticsModel` joins the counters, the summary of the
  newest session since the start of the app, the state of every target and the
  events; the receiver works for the page only while it is open. `LongPage` makes
  only the rows in sight. `Ways` leads there from a banner or an indicator with
  an `EventFilter`, and from About with the sheet of the report open.
  `SettingsStore.reportLines` writes the settings that differ from their default.
- **About:** `AboutScreen` with an `AboutPage` for each page behind it. The texts
  of the licences and `libraries.txt` are resource files of `ui`. `AboutTest`
  compares the GPL and the additional permission with `LICENSE` and `license.md`;
  `LibrariesTest`, which both shells run (`app/common`), compares the Maven groups of
  the list with those of the package.
- **Permissions:** `RightsModel` holds what is missing (`LOCATION`,
  `LOCATION_SWITCH`, `NOTIFICATIONS`) and goes on with the start when nothing is;
  `RightsPage` lies over the whole application. The phone comes in through the
  port `PhoneRights` of the `SystemParts`; without one, as on the desktop, nothing
  is asked. `Mapper.sessionStatus()` gives the two lines of the notification and
  a new value only when a word of them changes.
- **First start:** `ThingsMapperApp` shows `Onboarding` in place of the navigation
  until the setting `app.onboarding` is `DONE`; before that no screen is composed
  that asks for the map or the position. `OnboardingModel` holds the step
  (`OnboardingStep` in `core`) and `OnboardingSteps` says which ones there are: none
  on the kiosk or with a profile already, and none that the provisioning file
  answers (FDS §3.7). `Connecting` joins the form of a profile (`ProfileEditor`), the
  question about the key and `NodeSearch`, and stores and activates the profile as
  soon as the server accepts it. The step stands in the settings after each change;
  `app.onboardingDraft` keeps what is typed, without the key, until the profile is
  stored. `RightsModel.introduce` shows the permissions as the last step.
- **Scanner:** the camera comes in through the port `CodeCamera` of the
  `SystemParts`: whether it is allowed, the question, and a picture that gives the
  text of each code. `ScanPage` draws around it, and `ProfileTransfer` reads the text
  as it reads a file; what the camera sees after a valid code changes nothing. The
  camera is asked for when the page opens, never before.
- **Out of sight:** the screens read their state with `whileShown`,
  and `MapView` draws only while the lifecycle is
  `STARTED`. *Found on the Galaxy S9 (2026-12-26):* without it a session with the
  screen off took 13 % of one core, part of it for models and drawing that nobody saw; with it 6 %,
  and the thread that draws rests.
- **Transfer of profiles:** `ProfileTransfer`, a part of `ProfilesModel`, goes
  from one `TransferStep` to the next (export, code, import, refused);
  `TransferSheets` and `ImportSheet` draw them. *Include key* starts off each
  time. The files of the user come through the port `UserFiles` of the `SystemParts`
  (`open`, `save`); a shell without it, as the kiosk, has no *Import* and no
  *Export*. `AuthorityFile` in the editor uses the same port.
- **Settings:** `SettingsModel` holds the open page (`SettingsPage`, with its
  keys and where *Back* leads), what is typed (`PageForm`: `MappingForm`,
  `ServerForm`, `OwnMapForm`) and the question that is asked. `SettingValues` is
  all values at one moment; it alone says what is shown, what is fixed and how
  many are hidden, with the function of TDS-5.3. A switch goes to the store at
  once; one that has a meaning for the queue goes through `UploadChoices`, which
  counts first what would be given up. `SettingsFactsSource` brings what is no
  setting: the ports, the status of the position, the room of the tiles. It asks
  for the position and looks at the names of the ports only while the page
  *Mapping* is open. `plainText` (`expect`/`actual`) fills the clipboard.
- **Indicator bar:** `IndicatorBar` measures the texts and the pure function
  `shown` decides what each indicator says (04 §2.4). Widths count in steps of 12 dp,
  so that the bar does not change its texts with every digit of an age.
- **Session bar and banners:** `SessionBar` in the scaffold, shown on every
  destination without the primary control (04 §3); `BannerHost` with one
  queue (`BannerQueue`) ordered by the kinds of 04 SCR-13. `HomeModel` makes the
  banners from `SessionAlerts`, `NodeHint` and `UploadStatus`. A button holds a
  `HomeEvent`; `Ways` leads the ones of the kind `Leads` to the profile, a page of
  the settings or the help on nodes, and `HomeModel` does the others.
  `BannerQueue.atTheWheel` leaves the leading ones out in the drive view.
- **Summary after *Stop*:** `Mapper.endedSession` follows the `SessionSummary` of the
  session that `SessionState.Idle` names, and the number for *Upload again*
  (`UploadChoices.againCount`) with every change of the uploads and their switches.
- **Pictures:** the tests draw the parts of the screens in memory, by day and
  by night, and compare them with pictures that the maintainer has approved
  (`lib/ui/src/jvmTest/resources/golden`), with the comparison of the map
  (`Golden` in `testing/src/pictureTest`, TDS-7.3). The letters are those of
  Liberation Sans, taken from the test library PDFBox, on every computer. Each system
  still smooths them in its own way: where a second drawing with a coloured
  ground shows letters, squares of 8 × 8 pixels are compared by their mean
  colour, so that an absent or wrongly coloured word is found.
- **Map screen:** `MapScreen` puts the indicator bar, the controls, the legend and
  the banner on the `MapView` of the module `map`, in one arrangement for each
  layout (`PhoneMap`, `DesktopMap`, `KioskMap`). What a sheet covers goes to the map
  as `Margins`, so that following keeps the position in the part that is left.
  `MapModel` lives as long as the window and not only while the map shows: it
  reads the measurements of the session from the store, then takes the events of
  the session, and `SessionOnMap` turns both into points, lines and gateways. Each
  session gets a `MapScene` of its own with the view of the one before. The
  layers and the last view are settings (`MapSettings`); the view is stored 2 s
  after the map came to rest, and while the map follows every 5 minutes at most.
  A view that nobody moved is not stored, so that the first position still brings
  the map to street level. `SessionRoute` in `core` adds up the distance. The shell
  supplies a `TileSupply`: the port and the store of the tiles.
- **Measured (2026-12-25)** on the kiosk with a made-up drive, a fix each second
  and an uplink with three gateways every 4 s, half a minute after the start:
  following on the map takes 42 % of one core on the Pi 3B and 22 % on the Pi 4;
  the process has 311 and 332 MB in memory. The limits are checked with the
  package, in the last step of WP-2.11.

## 9. Platform shells (TDS-9)

### 9.1 Android application (TDS-9.1)

| Element | Design |
|---|---|
| `ThingsMapperApplication : Application` | Makes the one `Mapper` (TDS-10.1) with the stores and ports of Android (`PhoneStart`), away from the main thread; creates notification channels; starts the service when a session starts. Settings and log in `filesDir`, secrets and installation id in `noBackupFilesDir`, tiles in `cacheDir` |
| `MainActivity` | Single activity, `setContent { App() }`, edge-to-edge (the map runs under the bars of the system; controls and texts take the `safeDrawing` insets, TC-MA-20), handles permission results |
| QR scanner | `PhoneCamera`, the `CodeCamera` of the phone (TDS-8), with the `BarcodeView` of `zxing-android-embedded` (Apache-2.0, no ML Kit), for QR codes only and only while the page is in front. The window of that library is taken out of the manifest, because the app draws its own page. Null on a device without a camera |
| `MappingService : Service` | Foreground service, `foregroundServiceType="location\|connectedDevice"` in the manifest; `startForeground()` names the type of the session: `location` when it uses the app's position, else `connectedDevice` (FDS-2.3), and is called again with the other type when a mode changes; started with `startForegroundService()` from the UI or the car session; calls `startForeground()` in `onCreate` with the status notification; `onStartCommand` returns `START_NOT_STICKY`, so Android does not start it again by itself after the process died — a `location` service may not be started from the background — and the next start of the app runs `SessionRecovery` instead; posts the notification again only when its content changes; holds a `PARTIAL_WAKE_LOCK` while `SessionState.Running`; stops itself on session end; `onTaskRemoved` keeps running; notification actions *Stop* via `PendingIntent` to a `BroadcastReceiver` |
| Position sources | Module `position-android`: `LocationManagerSource` (GPS provider, 1 s, 0 m, `GnssStatus` callback for satellites, `Location.hasAccuracy/hasSpeed/hasBearing`), `NetworkProviderSource` (network provider, every 20 s, for the map only), module `position-fused`: `FusedSource` (`FusedLocationProviderClient`, `PRIORITY_HIGH_ACCURACY`, 1 s; looks every 2 s whether location is on, because the service does not say so), in the variants `play` only. `alt` is above mean sea level ([document 13](13-gnss-receiver.md) §5): from Android 14 on through `android.location.altitude.AltitudeConverter`, before that `getAltitude()` minus the geoidal separation in the `GGA` sentences of `OnNmeaMessageListener`, else null |
| Permissions | `ACCESS_FINE_LOCATION` (+ `ACCESS_COARSE_LOCATION`), `POST_NOTIFICATIONS` (33+), `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION`, `FOREGROUND_SERVICE_CONNECTED_DEVICE` with `CHANGE_NETWORK_STATE` (a normal permission that Android accepts as the prerequisite of that type), `INTERNET`, `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, `VIBRATE`, `CAMERA` (QR, optional feature, asked when the scanner opens for the first time). Android ends the process when the user withdraws a permission or a one-time permission runs out, so there is no callback to wait for: the next start finds the interrupted session (FDS-2.5). No `AD_ID` (no edition uses an advertising id), no background-location permission (the service is started while the app is visible). `ACCESS_FINE_LOCATION` is required for a start, except when every node of the profile sends its own position (FDS-4.6); a refused `POST_NOTIFICATIONS` is not an obstacle, the foreground service runs without it (FDS-2.1). Coarse and fine location are requested together. The clipboard is read only on the *Paste* action (FDS-12.1). Battery optimisation: the app does **not** call `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`; a diagnostics hint links to `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` when drop-outs are detected. Doze is rarely entered while moving (significant-motion), so no exemption is needed for the normal use case |
| Sounds, vibration | `PhoneCue`, started by the application and not by the window, so that it works while `MappingService` keeps the process. `SoundPool` with `res/raw/packet.wav`, a tone of 0.16 s made by `app/android/packet-sound.py`, with `USAGE_ASSISTANCE_SONIFICATION`, so at the volume of the sounds of the system; not when `ringerMode` or the audio mode is other than normal. `VibrationEffect` of 80 ms through `Vibrator` (`VibratorManager` from API 31) with the usage *notification*, because Android ignores others from an app that is not in front. The classes of Android 12 and 13 stand in objects of their own, as with the `AltitudeConverter`. The `RingtoneManager` picker for the choice of the user comes with WP-2.14 |
| Screen | `Modifier.keepScreenOn()` of Compose on the whole screen while a session starts, runs or stops and `display.keepScreenOn` is on (FDS-2.3). It sets the flag of the view, which Android heeds only while the window can be seen. The same function serves iOS |
| Export | `ActivityResultContracts.CreateDocument("text/csv")` and share sheet via `FileProvider`. *As built (WP-2.12):* `UserFiles.sharing` is a `FileSharing`, null where the system has none. `PhoneSharing` puts the file in `cacheDir/shared/`, the only folder that the provider knows (`<application id>.shared`, not exported), each in a folder of its own, and starts `ACTION_SEND` with a chooser and a right to read that one address. `SharedFiles` deletes what is older than an hour, an hour after sharing and at each start; not younger ones, as Android starts the app again for an app that reads late. The exports of WP-2.13 need a streamed variant |
| Build variants | Dimension `services`, built: `foss` (default, no Google dependencies, F-Droid friendly), `play` (adds the module `position-fused` with `play-services-location`). Both have the same application id, so one takes the place of the other and keeps its data. The tests run for each of them, on the libraries and the merged manifest of its release. Dimension `edition`, with WP-2.16: `free` (ad slots, upgrade entry, transfer provider), `paid` (car service, import client) — matrix in TDS-9.5 |
| `minSdk` 26, `targetSdk` 36, `compileSdk` 37.2, because Compose Multiplatform 1.13.0 requires 37.1 or later to build an application; that changes neither the supported nor the targeted Android version; R8 enabled with rules in `app/android/rules.pro`: names stay as they are, because the source is public and a bug report has to name the code; the rest is for Netty, which looks up methods of its own by name | |
| Build types | `release` (shrunk, no signature of its own yet), `debug`, and `trial`: the release signed with the key of the computer that builds it, to try on a phone. `debug` and `trial` have ids of their own (`.debug`, `.trial`), so they stand beside the app of a store with an installation id of their own (REQ-C-012). Only `trial` has `TrialMapReceiver`, which lets `adb` point the map to a tile server on the computer. CI builds the release at every push |
| As built, first step (WP-2.12) | Tried on the Galaxy S9 with Android 10, the shrunk package of 2.9 MB: first picture 0.7 s after the start, the permissions refused and allowed, a session with position, uplinks and notification, turned, in the background, 21 min with the screen off, 10 of them in the deep sleep of Android, without a missing uplink, *Stop* from the notification, a server with TLS and login, and the permission taken away during a session (Android ends the application, which says at the next start that the session was interrupted and asks again). Two faults showed only there: R8 merged the class with the `AltitudeConverter` of Android 14 into another one, which then stopped at the first fix on Android 10 (such code stands in a class of its own now), and without its rule for Netty no connection came about. The onboarding and the scanner came with the second step; the scanner is tested with a stand-in for the phone and not yet tried on one. The third step brought the variants `foss` (3.0 MB) and `play` (3.2 MB) and `position-fused`. Tried on the same phone, shrunk and indoors: the four steps of the onboarding with the window of Android for the location, the position of Google Play services after the choice, 8 to 13 m, renewed every second and stopped while the app is hidden, and `foss` installed over `play`, which takes the receiver of the phone again. The fourth step brought the sound and the vibration for a packet: one of each for every packet, also behind another app and with the screen off. The fifth step brought keep screen on. The sixth step brought the share sheet. The seventh step brought `NetworkProviderSource` |

### 9.2 Android Auto (TDS-9.2)

| Element | Design |
|---|---|
| Edition | Paid edition only: the service, its manifest entries, `automotive_app_desc.xml` and the car screens live in the `paid` source set (REQ-F-160) |
| `ThingsMapperCarAppService : CarAppService` | `createHostValidator()` = `ALLOW_ALL_HOSTS_VALIDATOR` in debug, Google's host validator in release; `onCreateSession()` returns `MappingCarSession` |
| Manifest | `<category android:name="androidx.car.app.category.POI"/>`, `androidx.car.app.minCarApiLevel = 7`, `<uses-permission android:name="androidx.car.app.MAP_TEMPLATES"/>` and `<uses-permission android:name="androidx.car.app.ACCESS_SURFACE"/>` (without the second the host gives no surface to draw on), `automotive_app_desc.xml` with `<uses name="template"/>`; the IoT fallback swaps the category and drops both permissions via a build flag (`carCategory=poi\|iot`) |
| `MapCarScreen` | `MapWithContentTemplate` with a `Pane`/`ItemList` of the five indicator rows (from `HomeModel`), `ActionStrip` with Start/Stop and Profiles; `MapController` with `SurfaceCallback`: on `onSurfaceAvailable` a render thread draws with `MapRenderer` + `AndroidCanvasDrawTarget` at ≤ 30 fps only while visible (`onVisibleAreaChanged` sets the stable area for the camera centre), dark mode from `CarContext.isDarkMode`; `onScroll`/`onScale` disable follow temporarily and it re-engages after 10 s |
| `ProfilesCarScreen` | `ListTemplate` of saved profiles; selecting one activates it (stops a running session with a confirmation `MessageTemplate`); last row: *Sound for each packet* with a `Toggle` |
| Fallback screens | `GridCarScreen` (`GridTemplate`, six tiles: RSSI, SNR, gateways, age, GNSS, link) and `RecentPacketsCarScreen` (`ListTemplate`), same view model |
| Session coupling | Start from the car → `MappingService` starts; the car screen observes the same `SessionState`; the phone UI shows a "controlled from car" hint. A start while the phone is locked works too (REQ-F-120; confirmed by the maintainer 2026-12-22, not yet measured with this app): WP-3.3 proves it first (TC-CA-07). A refused start of the `location` service is caught, and the car screen says "Start on the phone" |
| Location | `CarHardwareLocation` via `CarSensors` when `CarAppPermission` granted, wrapped as `CarPositionSource` and fed to `CurrentPosition` with the same gating |
| Testing | Desktop Head Unit (DHU) with the `car-app-testing` library; distraction rules checked against the car app quality checklist |

### 9.3 Desktop / Raspberry Pi (TDS-9.3)

| Element | Design |
|---|---|
| Entry | `main()` parses `--config`, `--kiosk`, `--headless-status`, `--version` (prints the version and git SHA and exits without opening a window — used by the package install test); loads the provisioning file (`tomlj`, precedence of FDS §3.7); an argument it does not know ends it with a message and exit code 2; `application { Window(...) }` shows the icon while `DesktopApp.open` works in the background; that begins before the window is made, because one after the other takes a Raspberry Pi 3B 1.8 s longer. In this order: the lock of the only copy (`thingsmapper/lock` in the data folder, a file lock that the system releases when the process ends), settings, provisioning file, log, keyring, installation id, database, `Mapper`. What was opened is closed again when a later part fails, and the window tells why. The kiosk has a window without a frame (`undecorated`) that fills the screen: a full-screen window with a frame gets a content that is too small by the size of that frame (labwc, both Pis, 2026-12-25). Closing the window runs *Stop* first |
| Rendering | Skiko default (OpenGL) with automatic fallback to software (`skiko.renderApi=SOFTWARE`) when GL is unavailable; the default on the Pi follows from WP-2.4 (§7.3): the graphics chip on the Pi 4, where it is two to three times as fast, and `SKIKO_RENDER_API=SOFTWARE` on the Pi 3B, set by the systemd unit on that model only. On the Pi 3B under labwc the default fails with *Cannot create surface* (Skiko 0.156.1); the window still appears, but takes about 60 MB more than with `SOFTWARE` |
| Java | `-XX:TieredStopAtLevel=1`: only the quick compiler of the JVM, because the application draws mostly in native code; on the Pi 3B that is faster in every phase and takes 40 MB less (§7.3). `MALLOC_MMAP_THRESHOLD_=131072` in the menu entry, and with WP-3.1 in the unit of the kiosk: the memory of large pictures goes back to the system at once. Without it the C library keeps it: 253 to 288 MB instead of 201 to 217 on the Pi 4 with `SOFTWARE` |
| Memory on the Raspberry Pi 3B | 1 GB for everything; the kiosk's system with its test screen used about 217 MB (maintainer's measurement, 2026-12-22, kiosk repository at `e5e23a2`). Budget for the application: 400 MB of resident memory (REQ-NF-004). The heap limit in the launcher and the size of the tile cache in memory follow from the measurements of WP-2.1 and WP-2.4. Measured with the bare window of `9369fab` and `SOFTWARE` (2026-12-23): 112 MB, and 84 MB for Xwayland, which starts with the first X11 window; no swapping |
| Start time on the Raspberry Pi 3B | Same measurement, from the start of the program to the first picture: 12.0–12.2 s with the files of the application read from the SD card, 8.5 s when they are still in memory; the window itself appears after 9.5 s and 6.3 s. With the class archives that the package contains since then (*Packaging*, below) 6.7–7.1 s and 3.7 s, and 103 MB. **The first start after booting took 37–41 s**, with either rendering: for 25 s the application waits for D-Bus. Skiko asks for the light or dark theme (`SystemThemeHelper.getCurrentSystemTheme`), which starts `xdg-desktop-portal`; under labwc that starts its wlroots part, which fails because the kiosk's session has stopped PipeWire. Without access to the session bus the application starts in 12.2 s in the same state. WP-3.1 therefore sees to it that the kiosk starts without this wait: no portal in its session, or the unit without the session bus, which then also excludes the Secret Service (TDS-5.4). Taking the address away is not enough for that: on X11 the question of Skiko then starts a bus of its own (`dbus-launch --autolaunch`), with the portal on it, and both stay after the application has ended (both Pis, 2026-12-25). **The whole application** (`4eff483`, 2026-12-25), from the start of the program until the map with tiles from the store is on the screen, with the files read from the SD card: 15.0 s on the Pi 3B and 7.8 s on the Pi 4. With the class archive of a kiosk start and the files opened while the window comes: 11.6 s and 6.4 s, within REQ-NF-001. When the kiosk also starts mapping by itself: 12.6 to 13.3 s on the Pi 3B, just over it, and 6.8 s on the Pi 4. Where the time goes on the Pi 3B: 4 s reading 65 MB of archives and libraries with the processor idle, then one thread that composes and draws. Tried without gain: `-XX:ArchiveRelocationMode=0`, lambdas compiled as classes, mapping only after the first drawing. The network classes do not belong in the archive: they cost a start without mapping 0.6 s and save one with mapping 0.3 s. The package of CI of `3d1deb8` still had them, because its archive came from a start that fetched the map: 12.2 s on the Pi 3B and 6.6 s on the Pi 4. `make-class-archive.sh` therefore starts the application twice, first to store the map, then for the archive (53.9 instead of 59.6 MB). Run on the Pi 3B itself that gives 11.8 to 12.3 s, so just on the limit of 12 s, 12.5 to 12.8 s while a banner shows, and with mapping 13.8 to 14.0 s (2026-12-26); the package of CI has yet to show the same. Not measured again: the first start after booting |
| Response time and memory on the Raspberry Pi | The whole application as a kiosk with a broker on the same Pi and made-up uplinks (2026-12-26). From sending an uplink until the picture of the screen shows its colour (REQ-NF-002), 25 uplinks: median 0.09 s and 95 % within 0.14 s on the Pi 4, 0.22 and 0.32 s on the Pi 3B; the longest, the first uplink of the session, 0.44 and 0.77 s. With 150 uplinks a second the Pi 3B stores about 30 a second and the Pi 4 about 80; the queue drops the rest and says so in the log and in *Diagnostics*. **Memory with 50 000 measurements** (REQ-NF-004), 25 uplinks a second for 33 minutes, following on the map: on the Pi 3B all are stored, none is dropped, nothing is swapped, but the application ends at 404 MB, at most 416, **over its 400 MB**; it had 250 MB at 10 000 measurements and 348 at 35 000. On the Pi 4, at 75 a second, at most 547 MB, with 48 903 stored. *Open:* bring the Pi 3B under its limit; how much of it is the heap of Java, which has no limit of its own yet, is not measured |
| Position source | Module `position-serial`: `NmeaSerialSource` (jSerialComm) reads GGA, RMC and GSA from the port of the settings, for a shield `/dev/serial0`, for USB the lasting name under `/dev/serial/by-id/`; the list for the form of FDS-4.1 holds just these and is made without opening a port. The rules for the sentences are in [document 13](13-gnss-receiver.md), as a parser without a port of its own, so that TC-PO-20 needs none. It never writes to the port and leaves the lock of jSerialComm on (`disableExclusiveLock` stays off); a port locked by another program is a value of its own in `SourceProblem`, `IN_USE`, told by the error number of the system. After an error it tries the same port again every 5 s, and tells `NO_PERMISSION` after the port has worked only at the second refusal in a row, because a session ends on it. jSerialComm unpacks its native library into the folder for temporary files. The user of the app needs the group `dialout`; without it the form says that the port may not be read. `ManualSource` in `core`, also used on the phone, repeats the fixed position every 4 s, within the shortest freshness window |
| Files | Provisioning: the first existing of `--config`, `$XDG_CONFIG_HOME/thingsmapper/config.toml`, `/etc/thingsmapper/config.toml` (one file, never merged, FDS §3.7); settings `$XDG_CONFIG_HOME/thingsmapper/settings.properties` (TDS-5.3); secret fallback `$XDG_CONFIG_HOME/thingsmapper/secrets.json` (TDS-5.4); data `$XDG_DATA_HOME/thingsmapper/thingsmapper.db`, cache `$XDG_CACHE_HOME/thingsmapper/tiles/`, logs `$XDG_STATE_HOME/thingsmapper/log/` (rotating 10 MB × 5, `thingsmapper.0.log` is the newest). An `XDG_…` value that is not an absolute path is ignored, as its specification says |
| Files of the user | `DesktopFiles`: the file dialogs of the system through AWT, at most 500 kB, UTF-8. A file with a key gets `rw-------` before the text is in it. `savePacked` writes a bug report as one ZIP file, with the same rights. Not on the kiosk |
| Kiosk | `thingsmapper-kiosk.service`, a systemd user unit installed to `/usr/lib/systemd/user/` and **not enabled** by the package (no `[Install]` section): `PartOf=graphical-session.target`, `After=graphical-session.target`, `ExecStart=… --kiosk`, `Restart=on-failure`, `RestartSec=5`, `WatchdogSec=120` and `NotifyAccess=all` with a heartbeat that the app sends through `systemd-notify` every 30 s while its window and its pipeline answer, `StartLimitIntervalSec=120`, `StartLimitBurst=10`, on the Pi 3B `SKIKO_RENDER_API=SOFTWARE` (row *Rendering*) and, in the environment of labwc, `WLR_XWAYLAND` for an X server with shared memory (§7.3). A user manager started at login has no `WAYLAND_DISPLAY`/`DISPLAY`, so the unit is started **by the graphical session**, not by `default.target`: the kiosk user's compositor autostart (labwc: `~/.config/labwc/autostart`) runs `systemctl --user import-environment WAYLAND_DISPLAY DISPLAY XAUTHORITY` and then `systemctl --user start thingsmapper-kiosk.service`; the package ships these two lines as `/usr/share/thingsmapper/kiosk/autostart`. systemd supervises restarts inside the session; `PartOf` stops the unit with sessions that run `graphical-session.target`, and the start limit ends a restart loop after the display is gone in sessions that do not. Autologin, the labwc session and the X11 equivalent are documented in `documentation/raspberry-pi-kiosk.md`; one finger works through the toolkit's pointer events, two through `TouchScreen` (§7.3); screen rotation via the display stack, not the app |
| Status server | Optional Ktor CIO server on `127.0.0.1:8787` serving `/status` (JSON, HTML) read-only |
| Packaging | `compose.desktop { nativeDistributions { targetFormats(Deb) } }` with a bundled JRE (jlink). jpackage puts files only in the application's own directory; a Gradle task after `packageDeb` (`debPackage`, `app/desktop/packaging/complete-deb.sh`) therefore unpacks the package, adds the command `/usr/bin/thingsmapper`, the menu entry with its icon and, with WP-3.1, the systemd unit and `/usr/share/thingsmapper/kiosk/`, and packs it again (`dpkg-deb`). Before that, `make-class-archive.sh` makes two class archives of the JVM (CDS): one of Java's own classes, which jpackage leaves out, and one of the classes that a kiosk with a fixed position loads until its map is drawn, for which it starts the application once in Xvfb with a settings file. That start and those of the install test get their map from the same computer (`local-map.sh`), because the application shows the whole world at first and would load it from the public tile server. Java finds the jar files again by path, size and time, so both are made in a copy at `/opt/thingsmapper`, the place of installation; a build without the right to write there leaves them out with a warning. They nearly halve the start time and make the package 8 MB larger, 41 MB when installed. An archive that does not fit the jar files or the JVM is ignored without harm, so the install test checks that they are used. Not yet checked: a kernel with memory pages of 16 KB, the default on a Raspberry Pi 5. The menu entry is a file of the package. jpackage's own is taken out: its install scripts call `xdg-desktop-menu`, which fails, and the installation with it, on a system without a desktop. The icon is drawn from the master (04 §2.5) during the build. jpackage derives the package's `Depends:` from the packages of the build host that own the libraries the bundled runtime links against, so a package only installs on releases that use the same package names, and a library that is absent on the build host is silently left out of `Depends:`. Ubuntu 24.04 and Debian 13 renamed several libraries in the 64-bit `time_t` transition (`libasound2` → `libasound2t64`); the new packages declare `Provides:` for the old names but not the other way round. Rule: **build on the oldest supported release** — in a `debian:12` container (the base of Raspberry Pi OS Bookworm, with names that also exist on Ubuntu 22.04), natively per architecture: x86_64 on `ubuntu-24.04` runners, aarch64 on `ubuntu-24.04-arm` runners (jpackage cannot cross-build). The container also decouples the build from GitHub's runner-image retirements; when the oldest supported release changes, the container image changes with it. Every package passes the install test TC-PK-01/02. AppImage may follow |
| Exit and Shut down | In the settings sheet of the kiosk (FDS-15.1), each with a confirmation. Both run *Stop* first. *Exit* ends the process with code 0, which `Restart=on-failure` does not restart. *Shut down* then runs `systemctl poweroff`; logind allows that to the user of the active local session by default, and when it refuses, the kiosk shows the reason. *Ended by the system* (FDS-2.5): on `SIGTERM` a shutdown hook of the JVM closes the session in order within 10 s; the unit has `TimeoutStopSec=15` |
| Dimming at night | After release 1.1 (REQ-F-199, FDS-15.5). The kernel lists a display that can be dimmed in `/sys/class/backlight/`, with its range in `max_brightness`. The kiosk sets it as the ordinary user through logind: `busctl call org.freedesktop.login1 /org/freedesktop/login1/session/auto org.freedesktop.login1.Session SetBrightness ssu backlight <name> <value>`. logind allows that to the owner of the active session, and `auto` finds that session for a user unit as well (systemd `v257`, `logind-session-dbus.c`, `logind-dbus.c`). The driver of the 7-inch display has 0 to 255 and starts at 255 (`rpi-panel-attiny-regulator.c`, `raspberrypi/linux` at `73f9ff1`). Tried on LAB-Pi3 on 2026-12-23 with this call from a systemd user service, without root: the display followed, 10 % was still readable and 30 % right for the night (maintainer). From an SSH session logind refuses it (*Your session has no seat*). `actual_brightness` proves nothing here: the driver returns the value it was given, so only looking at the display does. The value is written only when it changes, and never below 10 % |
| Export folder | The folder of the settings, else the first writable volume mounted under `/media` or `/run/media` (from `/proc/mounts`); written with a temporary file, `fsync` and rename, then the kiosk says that the stick can be removed |
| Screen | Desktop: `org.freedesktop.ScreenSaver.Inhibit` over D-Bus while a session runs; kiosk: the guide switches the compositor's idle blanking off. *2026-12-26:* not built yet (WP-2.14): off by default there, while `display.keepScreenOn` is on by default for the phones, so the desktop needs a default of its own. The Pi 3B with its GNSS demo, looked at that day, runs no `swayidle` and has no `ScreenSaver` service on its bus |

### 9.4 Replay tool (TDS-9.4)

`thingsmapper-replay record|publish|track|local`, built with `clikt`:

- `record` uses `ReconnectingLink` on `MqttTransport`, as the app does, and
  writes JSON Lines, each line at once, so that Ctrl-C loses nothing. The time
  is that of arrival.
- `publish` has a small publisher of its own on the same MQTT client (QoS 0), so
  that `net` keeps no code that the app does not use.
- `track` writes `RMC`, `GGA` and `GSA` (document 13 §3) from GPX to stdout,
  which `socat` turns into a serial port that the app opens like a receiver's.
  Speed and course follow from the neighbouring point when the file has none.
  The log of a receiver is passed on line by line, wrong lines too; only its
  times change, when they have to.
- `local` publishes and writes the track on one timeline. Its broker is the
  `FakeBroker` of the MQTT tests, which stands in `testing` for that and listens
  on `127.0.0.1` only. A Mosquitto in a container, as planned before, would ask
  for Docker and add nothing for one app on one computer; for another computer
  there is `publish`.

`--speed`, `--loop`, `--rewrite` and `--now` as in FDS-16. A password comes from
the environment or is typed, never from the command line. The tool stands outside
the applications: it has its own build (`tools/replay/`) and distribution
(`installDist`) and is in no app package (REQ-C-015). Its checks run in the CI
job of the libraries, with Mosquitto.

### 9.5 Editions and advertising (TDS-9.5)

Realises FDS-17 and [ADR-0007](adr/ADR-0007-editions-and-monetisation.md).
*Timing* ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md)): built for
release 1.2 (WP-2.16, M3.2). Releases 1.0 and 1.1 distribute only the
`free` variants, bound to `NoAdProvider` and without `SponsorAdProvider`,
start screen, upgrade entry and `support` module (TDS-9.6), so they contain
no advertising or billing code; the `paid` variants are built in CI only.

#### Build variants (Android)

Two flavour dimensions: `edition` (`free`, `paid`) × `services` (`foss`,
`play`). Until WP-2.16 there is only `services`, and the variants are called
`foss` and `play`.

| Variant | Application id | Ads | Car | Google Play Services | Distributed |
|---|---|---|---|---|---|
| `freePlay` | `nl.pe1mew.thingsmapper` | sponsor catalogue | no | location (fused) | Google Play (Free listing) |
| `paidPlay` | `nl.pe1mew.thingsmapper.paid` | none | yes | location (fused) | Google Play (Paid listing) |
| `freeFoss` | `nl.pe1mew.thingsmapper` | sponsor catalogue only | no | none | F-Droid / GitHub Releases (OP-9) |
| `paidFoss` | `nl.pe1mew.thingsmapper.paid` | none | yes | none | not distributed (CI, local builds) |

All variants contain the `support` module (TDS-9.6): the `play` variants with
the Google Play Billing Library, the `foss` variants with the external-link
provider.

- `BuildConfig.EDITION` (`FREE`/`PAID`) is the only edition switch in
  Kotlin code; common code receives it as `Edition` through DI.
- Source sets: `src/free/` contains the ad wiring (`AdProvider` bindings,
  start screen, upgrade entry, the `EditionTransferProvider`); `src/paid/`
  contains the Car App service, its manifest entries and
  `automotive_app_desc.xml`, and the import client. Neither edition contains
  the other's source set, so the Paid APK holds no ad code and the Free APK
  no car service (verified by TC-ED-02/13).
- No variant contains an ad-network, analytics or tracking SDK; a CI check
  fails the build if any merged manifest contains
  `com.google.android.gms.permission.AD_ID` (REQ-NF-060).
- Both editions share `versionCode`/`versionName` and are released
  together.

#### Ad module (`ads`, TDS-3.10)

```kotlin
interface AdProvider {                         // port, common code
    val availability: StateFlow<AdAvailability> // NONE, LOADING, READY
    fun bannerFor(slot: AdSlotSpec): Flow<AdContent?>   // null = collapse
    fun onClick(content: AdContent)              // opens target externally
}

object AdPolicy {                              // pure, exhaustively unit-tested (TC-ED-03)
    fun isSlotVisible(edition: Edition, screen: Screen, session: SessionState,
                      modalOpen: Boolean, online: Boolean): Boolean
}
```

- `NoAdProvider` — Paid edition, desktop and kiosk; always `NONE`.
- `SponsorAdProvider` — common Kotlin: fetches the catalogue of FDS-17.3 via
  the shared Ktor client (no cookies, no identifiers), verifies the Ed25519
  signature with a built-in public key (`cryptography-kotlin`), stores the
  catalogue and images in the cache directory (≤ 2 MB), selects and rotates
  banners locally, opens targets through the platform URL opener. The
  catalogue is produced by a small signing script in `tools/ads/` and
  published from the `gh-pages` branch.
- `AdSlot(spec)` composable (module `ui`) renders the slot of GUI §5a and
  collapses when `AdPolicy` or the provider says so; screens contain only
  `AdSlot(...)` calls, never provider code (REQ-F-159).
- Requests are made only while the slot is composed and visible, at most one
  refresh per 60 s; nothing runs in the background or in the foreground
  service.

#### Edition transfer (Free → Paid)

- Both apps are signed with the same key (Play App Signing: "use the same
  app signing key as another app in this developer account"; local and
  F-Droid builds with the same release key where possible).
- Free edition: `EditionTransferProvider` (`exported`, protected by the
  custom permission `nl.pe1mew.thingsmapper.permission.EDITION_TRANSFER`
  with `protectionLevel="signature"`) offers a consistent read-only snapshot
  — an empty database with the same schema is attached and filled with
  `INSERT … SELECT` in one transaction, since `VACUUM INTO` needs a newer
  SQLite than Android 8 to 10 have — of the database without the outbox rows
  of other targets, and the settings as JSON — **not** the installation id
  (sessions carry their own `installation_id`, TDS-5.1), plus a
  `call("markTransferred", ids)` method that flags the pending outbox items
  taken over by the Paid edition.
- Paid edition: on first start queries the package
  (`<queries><package android:name="nl.pe1mew.thingsmapper"/></queries>`),
  offers the import (FDS-17.5), merges sessions by id, re-creates pending
  outbox items, calls `markTransferred`, and lists profiles needing secrets.
- iOS (phase 4): shared App Group `group.nl.pe1mew.thingsmapper`; the Free
  app writes the snapshot on request, the Paid app imports it.

#### iOS (phase 4)

Two bundle ids (`nl.pe1mew.thingsmapper`, `nl.pe1mew.thingsmapper.paid`),
edition from build configuration — two Xcode targets, TDS-9.7; `SponsorAdProvider` is common code; no
App Tracking Transparency prompt (no tracking); App Store distribution
relies on additional permission (b) in license.md (ADR-0007 D5).

#### Store setup

Two Play listings (Free, Paid) under one developer account with a payments
profile, "contains ads" declared for Free only, Data Safety per edition,
the Android Auto review for the Paid app only; EU DSA trader declaration;
on Apple two App Store records with the Paid Applications agreement
(phase 4). Details and checklists in WP-3.7.

### 9.6 Cost awareness and support (TDS-9.6)

Realises FDS-17.5 (start screen) and FDS-18; decision record
[ADR-0008](adr/ADR-0008-cost-awareness-and-support.md); figures in
[08 Costs and funding](08-costs-and-funding.md). *Timing* ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md)):
built for release 1.2 (WP-2.17, M3.2).

Module `support` (TDS-3.11), common Kotlin:

```kotlin
class FundingRepository(http: HttpPort, verifier: SignatureVerifier, cache: FileCache, clock: Clock)
    // fetch on demand, at most once per 24 h; Ed25519 check (shared verifier with the sponsor catalogue); cache with `updated`

object StartScreenPolicy {                      // pure, unit-tested (TC-ED-15)
    fun shouldShow(edition: Edition, launch: LaunchSource, session: SessionState, firstStart: Boolean): Boolean
}                                               // LaunchSource = LAUNCHER, NOTIFICATION, RESUME, RESTORE

object YearlyCardPolicy {                       // pure, unit-tested (TC-SU-03)
    fun shouldShow(now: Instant, installedAt: Instant, sessions: Int, lastShown: Instant?,
                   supporterUntil: Instant?, lastSpeedKmh: Double?, carScreen: Boolean, dialogOpen: Boolean): Boolean
}

interface SupportPort {
    val products: StateFlow<List<SupportProduct>>   // store products with localised prices, or one external link
    val supporterUntil: StateFlow<Instant?>
    suspend fun purchase(product: SupportProduct): PurchaseResult
    suspend fun restore()
}
```

- `PlayBillingSupportProvider` (Android `play` variants of both editions):
  Google Play Billing Library; products `support_yearly` (subscription) and
  `tip_small`/`tip_medium`/`tip_large` (consumables, consumed after the thank-
  you is granted); purchases acknowledged within the library's deadline;
  `supporterUntil` = subscription expiry, or tip date + 12 months; restore via
  the library's purchase query; *Manage subscription* opens the Play
  subscriptions page.
- `ExternalLinkSupportProvider` (`foss` variants, desktop, kiosk): a single
  entry opening the maintainer's GitHub Sponsors page in the browser; the tap
  date is stored locally.
- `StoreKitSupportProvider` (iOS, phase 4): StoreKit 2 behind expect/actual.
- The card's year figures come from SQLDelight queries over the last 12
  months (sessions, distance from the statistics engine, packets, unique
  gateways).
- Start screen: the Free edition's `MainActivity` derives the `LaunchSource`
  from the intent (launcher vs. the notification's `PendingIntent` extra)
  and from `savedInstanceState` (restore); the composable lives in the `free`
  source set, so the Paid edition contains none of it. The price line comes
  from the funding data's `paid_price` for the user's currency.
- Release notes: store changelog files in fastlane format per `versionCode`
  (also read by F-Droid) with a mandatory *Why this update* line, checked in
  CI; the same text feeds *About → What's new*.
- Store setup (WP-3.7): the four products in both Play listings, license
  testers for TC-SU-05, Data Safety "purchase history" for the `play`
  variants.

### 9.7 iOS shell (TDS-9.7)

The full iOS shell is phase 4 (WP-4.1). From WP-2.1 on, the repository
holds a skeleton that a developer can run on a Mac and that CI builds and
tests on every pull request ([ADR-0010](adr/ADR-0010-ios-development-setup.md),
REQ-P-010).

| Element | Design |
|---|---|
| Kotlin side | `app/ios-kit` (TDS-3.12): targets `iosArm64` and `iosSimulatorArm64`; depends on the libraries of `lib/`; builds the static framework `ThingsMapperKit` — the only Kotlin framework in the app |
| Xcode side | `app/ios/`: `project.yml` (XcodeGen — the only project definition), `ThingsMapper/` (Swift sources with the `@main` SwiftUI app, asset catalogue, `Info.plist`), `ThingsMapperTests/` (XCTest), `Configuration/` (xcconfig files). The `.xcodeproj` is generated with `xcodegen generate` and not committed |
| Framework integration | A build phase of each app target runs before compilation (`Configuration/build-kit.sh`). It sets `JAVA_HOME` with `/usr/libexec/java_home -v 21`, or keeps the one of CI when no JDK 21 is registered, then the root Gradle wrapper runs `ios-kit`'s `embedAndSignAppleFrameworkForXcode` with `-Pthingsmapper.edition=$THINGSMAPPER_EDITION` and draws the icon from the master (04 §2.5; git ignores the PNG). Both editions use the same framework folder, so they are built one after the other. `ENABLE_USER_SCRIPT_SANDBOXING = NO` for these targets, because the script reads the repository. No CocoaPods; Swift package dependencies, if ever needed, are declared in `project.yml` |
| Editions | Two app targets from the same sources: `ThingsMapper` (Free, `nl.pe1mew.thingsmapper`) and `ThingsMapperPaid` (Paid, `nl.pe1mew.thingsmapper.paid`). `THINGSMAPPER_EDITION` (`free` / `paid`) becomes Kotlin's build-time `Edition` constant (TDS-9.5). The App Group for the Free → Paid import (FDS-17.5) is added in WP-4.1 |
| Signing | Not in the repository. `Configuration/Base.xcconfig` ends with `#include? "Local.xcconfig"`; each developer copies `Local.xcconfig.example` to the git-ignored `Local.xcconfig` and sets `DEVELOPMENT_TEAM`; signing is automatic. CI builds for the simulator with `CODE_SIGNING_ALLOWED=NO`; release signing in phase 4 comes from CI secrets |
| Skeleton (WP-2.1) | One SwiftUI screen with the version and a value computed by `core`, which proves the Swift → Kotlin link; an XCTest target calling into `ThingsMapperKit` that also checks the edition constant per target |
| Toolchain on the Mac | macOS on Apple silicon; Xcode (the current release that the pinned Kotlin version supports); JDK 21; Homebrew; XcodeGen (version pinned in `app/ios/README.md` and CI); IntelliJ IDEA or Android Studio with the Kotlin Multiplatform plugin for the Kotlin code. For iOS alone no Android SDK is needed (ADR-0009 D4); the maintainer develops Android on the same Mac, which needs Android Studio with its SDK |
| Deployment target | iOS 15.0, set in `project.yml`: the lowest version that Kotlin 2.5.0 supports (Compose Multiplatform supports iOS 14 and newer); reviewed in WP-4.1 |
| CI | job of `app.yml` on GitHub's `xcode-27` runner: install the pinned XcodeGen, select the Xcode version, `xcodegen generate`, `xcodebuild build` of both targets and `xcodebuild test` on an iOS simulator (TC-IO-01/02) |
| Phase 4 (WP-4.1) | Choice between a Compose Multiplatform and a SwiftUI UI; Darwin HTTP engine, MQTT client, Core Location source, `CoreGraphicsDrawTarget`, Keychain secret store; App Group; App Store signing and listings |

## 10. Cross-cutting mechanisms (TDS-10)

### 10.1 Dependency injection
By hand, through constructors (*changed 2026-12-25 in WP-2.11*, was Koin: all
objects of the application are made in two places, so a library would add a
second way to do it and find a missing part only while running).

- `Mapper` in `core` is the application without its screens. It takes the
  modules of the build and what the platform offers (`MapperStores`,
  `MapperNetwork`, `MapperDevice`) and makes the rest: `CurrentPosition`,
  `UploadWorkers`, `UploadChoices`, `Diagnostics`, `SessionController`. `open()`
  first repairs what an interruption left (TDS-5.2) and then starts the
  uploads. `start()` begins a session with the active profile or returns a
  `StartProblem`. Everything lives in one scope that the shell cancels.
- `ChosenSource` in `core` is the position source of the settings (FDS-4.1). It
  follows them while it runs. After a change it waits half a second, because
  the parts of a choice are stored one by one: a fixed position never gets the
  old longitude with a new latitude.
- `Mapper.approximate` is the approximate position of FDS-4.1. It does not pass through
  `CurrentPosition`, so that it can never reach a session; `TrackStore` refuses a fix
  from the network as well. A module offers it with
  `PositionSourceModule.approximate`, which is null where nothing can. The flow asks the
  phone only while it is collected, which `MapModel` does between the two
  `MapEvent.Look` of a map that can be seen.
- What belongs to a session (link, pipeline, fixes) is made at its start by the
  `SessionController` and ends with it.
- Each shell makes one `Mapper`: the desktop in `DesktopApp`. Tests make it with
  the stand-ins of `testing` (`ScriptedNetwork`, `ScriptedReceivers`).

### 10.2 Logging and redaction
The `Log` port is implemented in the shells. On the desktop `LogFiles` does it
over `java.util.logging.FileHandler`, which already rotates files (*changed
2026-12-25 in WP-2.11*, was Kermit, whose file writer would be a second
library for the same). Android has the same class of Java, so since WP-2.12 `LogFiles`
and `LoggedEvents` stand in `data` and serve both. A line break inside a
message is indented, so that a text from outside cannot pass for a line of the
app. Every line, every
error text stored with an upload row and every sample passes `Redactor` (in
`core`) first. It replaces by `***`:

- the values of keys matching
  `(?i)(api[_-]?key|password|token|secret|authorization|stream[_-]?code|things-mapper-stream)`
  in structured fields, JSON and HTTP headers;
- API keys of The Things Stack as a whole: `NNSXS\.[A-Z2-7]+\.[A-Z2-7]+`,
  and, for a key that is cut off or mistyped, everything from `NNSXS` up to
  a space, quote, comma or bracket (`(?i)NNSXS[^\s"',;<>)}\]]*`);
- every known secret value wherever it stands, also in the text of an
  exception: the secrets of the profiles in use, all header values of the
  custom endpoint, and the part of its URL that follows the host. HTTP
  libraries put the URL into their error messages.

`Secret` never reaches a log. Levels: `verbose` off in release; `debug`
toggle in diagnostics; file sinks on desktop.

### 10.3 Error handling policy
Domain errors are sealed results (`ParseResult`, `LinkError`,
`UploadResult`); exceptions are reserved for programming errors and are
caught at coroutine scope boundaries with a diagnostics event. User-facing
messages come from the FDS §6 table via resource ids.

### 10.4 Security threat model (summary)

| Threat | Control |
|---|---|
| Credential interception on the wire | TLS default, certificate validation, plaintext only with acknowledgement and visible warning (REQ-NF-020) |
| Credential extraction from device/backups | Keystore-encrypted store (Android), 0600 files or Secret Service (Linux), `allowBackup=false` and extraction rules that exclude everything, secrets file in `noBackupFilesDir` (TDS-5.4, TDS-5.5), no secrets in bug reports, in exports only the secret of a profile exported with *Include key* (REQ-F-006, REQ-NF-021) |
| Secrets in logs | `Redactor` before every sink and before storing error texts (TDS-10.2), `Secret` type, review checklist |
| Malicious broker/server input | Lenient but bounded parsing (payload cap 64 kB, string caps), no code paths that interpret payload content, JSON pointers of the generic adapter cannot escape the document |
| Malicious tile/config URLs | URL scheme allow-list (`https`, `http` with acknowledgement), no redirects to other hosts for tiles |
| QR provisioning abuse | Profile JSON only; before saving, the import shows the fields, the source and whether a key is included; an included key goes only to the secret store (FDS-1.5, ADR-0011 D3) |
| Supply chain | Pinned versions, Maven Central/Google only, licence report, Dependabot |
| Ad content as attack or privacy vector | Sponsor catalogue signature-verified (Ed25519), https only, image size and format caps, no WebView, targets open in the external browser; ad requests carry no identifiers; ad code absent from the Paid edition; no ad-network SDK in any edition |
| Installation id shared between installations (breaks the filtering condition of REQ-C-012) | Id kept outside settings, backups and device-to-device transfer (TDS-5.5); not in profile files, provisioning files or the edition transfer; no reset; machine fingerprint on desktop/Pi; CI checks of the Android backup and extraction rules (TC-UP-13) |
| Fake or replayed purchases | Supporter status only changes a badge and the thank-you card, so local verification through the store library suffices; no server and no entitlement worth attacking |

### 10.5 Time
`Clock` port; wall-clock for measurement receipt time (`receivedAt`) and
monotonic time for freshness and backoff (so that a clock jump — common on a
Pi without RTC — does not invalidate fixes or reset backoff). What has to
survive a restart is stored as elapsed time (`sendable_ms`, `silent_ms`) or
as wall-clock time that the start-up step limits (`next_attempt_at`,
TDS-5.2). On the kiosk, the GNSS time is compared with the system clock and
a `TIME_UNSYNCED` flag is set on measurements when they differ by > 5 s
(REQ-F-132). The arrival of a message (FDS-4.3) is put on the GNSS time
scale: the latest fix's time plus the monotonic time since that fix (without
a fix, the wall clock), so that a phone or Pi clock that is off does not
shift positions. GPS, the fused source, a serial receiver and the car set
this scale; the mobile network and a position set by hand do not, because
they take their time from the phone. A fix with an earlier time than the
latest one counts only after 10 s without a later one, so that a fix that was
long under way changes nothing and a receiver that began with a wrong date
recovers. Reception times come from the network server's clock, which is
assumed to be NTP-synchronised (TDS-R-18).

### 10.6 Versioning
SemVer for the software (`MAJOR.MINOR.PATCH`), Android `versionCode` =
`MAJOR*10000 + MINOR*100 + PATCH`, git tags `vX.Y.Z`, `useragent` and
`report.txt` carry the version and git SHA.

## 11. Build, CI and release (TDS-11)

| Item | Design |
|---|---|
| Toolchain | JDK 21 (Temurin), Kotlin and Compose Multiplatform latest stable at WP-2.1, AGP and Gradle the newest that Kotlin version supports (Kotlin 2.5.0, Compose Multiplatform 1.13.0, AGP 9.4.1, Gradle 9.8.1), pinned in `gradle/libs.versions.toml` and the wrapper; Gradle wrapper with checksum and configuration cache |
| Static analysis | `ktlint` (Gradle plugin), `detekt` with the project rule set, Android Lint (`warningsAsErrors` for `HardcodedText`, `MissingPermission`, `UnusedResources`), a custom detekt rule forbidding `println`/`Log` outside the logging sink |
| Tests | Library tests in `commonTest`, run on every target — JVM, Android host and iOS simulator (`kotlin.test`, Turbine for flows, `kotest-assertions`); contract suites from `testing` run by every implementation of a port (ADR-0009 D5); SQLDelight verification, Android instrumentation for the service and secret store, Compose UI tests (desktop runner), integration tests of the MQTT client with a small broker in the tests themselves, on the JVM and on Android, and with a real Mosquitto where it is installed, as in CI, screenshot tests for the wireframe screens |
| CI (GitHub Actions) | `lib.yml` (ADR-0009 D6): ktlint, detekt, ABI check, coverage gate, JVM and Android host tests of the libraries on `ubuntu-latest`, iOS simulator tests on `macos-latest`; `app.yml`: lint and tests of the shells against the library source on `ubuntu-latest`, plus a job on the `xcode-27` runner that generates the Xcode project and builds and tests the iOS app for the simulator, both editions (TDS-9.7); `lib.yml` also runs the database tests on an emulator with API 26, which has the oldest SQLite (TDS-5.1); `android.yml`: assemble the `freeFoss` and `paidFoss` debug APKs, run instrumentation for both editions on an emulator (API 26, 30, 34), check merged manifests (no `AD_ID` and no ad classes in `paid*`, no `CarAppService` in `free*`) and the packages for test code and recordings (none, REQ-C-015, TC-DS-08); `desktop.yml`: `packageDeb` in a `debian:12` container on `ubuntu-24.04` (x86_64) and `ubuntu-24.04-arm` (aarch64) runners (TDS-9.3), then the install test in clean containers — x86_64: `debian:12`, `debian:13`, `ubuntu:22.04` and the newest Ubuntu LTS (TC-PK-01); arm64: `debian:12` and `debian:13`, the bases of Raspberry Pi OS Bookworm and Trixie (TC-PK-02). A push that changes only Markdown files starts none of these; a pull request always does. Every job keeps the downloaded libraries in a cache of its own, and Gradle tries a refused download for a minute |
| Release | Tag → `release.yml` builds signed APK/AAB (the `freePlay` AAB and, from release 1.2 (ADR-0012), the `paidPlay` AAB for the Play listings, `freeFoss` APK for GitHub/F-Droid per OP-9) with signing material from repository secrets, `.deb` x86_64 and arm64, `SHA256SUMS`, licence report (`licensee`), CycloneDX SBOM; changelog section becomes the release notes, which must contain a *Why this update* line (store changelog files in fastlane format per `versionCode`, also read by F-Droid; CI fails without it) |
| Distribution | GitHub Releases (desktop/Pi `.deb`; Android `freeFoss` per OP-9), Google Play Free and Paid listings (internal → closed → production tracks), F-Droid (reproducible `freeFoss` build, later, OP-9), App Store Free and Paid (phase 4), `.deb` repository (later) |

## 12. Dependencies (planned)

| Dependency | Module(s) | Licence | Note |
|---|---|---|---|
| Kotlin stdlib, kotlinx.coroutines, serialization, datetime, io | all | Apache-2.0 | |
| Compose Multiplatform (+ Material 3, resources), androidx.lifecycle, androidx.navigation (multiplatform) | ui, shells | Apache-2.0 | |
| Skiko | desktop | Apache-2.0 | linux-arm64 artefacts available |
| SQLDelight + drivers, sqlite-jdbc, androidx.sqlite | data | Apache-2.0 | aarch64 native lib bundled in sqlite-jdbc; androidx.sqlite on Android only |
| HiveMQ MQTT Client | net | Apache-2.0 | Netty transitively |
| Ktor client (OkHttp engine), Ktor server CIO (status page) | net, desktop | Apache-2.0 | OkHttp is Apache-2.0 as well |
| Okio | map, data | Apache-2.0 | files of the tile store, settings and installation id; OkHttp needs it too |
| Kermit | Android | Apache-2.0 | behind the `Log` port, if WP-2.12 needs it; the desktop does without (TDS-10.2) |
| tomlj | desktop | Apache-2.0 | provisioning file; contains the ANTLR 4 runtime (BSD-3-Clause) |
| XcodeGen | build tool (`app/ios`) | MIT | generates the Xcode project from `project.yml`; not shipped in the app |
| jSerialComm | `position-serial` (desktop, Pi) | LGPL-3.0 / Apache-2.0 (dual) | dynamically linked, GPL-compatible |
| dbus-java | desktop | MIT | Secret Service; needs the Java module `jdk.security.auth` in the packaged runtime |
| Java modules of the packaged runtime | desktop | GPL-2.0 with Classpath Exception | besides the usual ones `java.sql` (sqlite-jdbc), `jdk.unsupported` (Netty) and `jdk.security.auth` (dbus-java); `suggestRuntimeModules` of Compose lists what the code asks for |
| zxing-android-embedded | android | Apache-2.0 | QR import |
| ZXing core | ui (Android, JVM) | Apache-2.0 | QR code for display (`qrCode`) |
| AndroidX Car App Library (`app`, `app-projected`, `app-testing`) | android | Apache-2.0 | |
| clikt | tools | Apache-2.0 | |
| Test: kotlin.test, Turbine, kotest-assertions, MockK, `okhttp-tls` (certificates for the tests), PDFBox (only for the letters it holds, Liberation Sans, OFL-1.1) | tests | Apache-2.0 / MIT | |
| Fallback: MapComposeMP | ui (only if ADR-0003 fallback is triggered) | Apache-2.0 | |
| cryptography-kotlin (Ed25519 verification) | ads | Apache-2.0 | sponsor catalogue signature |
| Google Play services location (`play-services-location`) | `position-fused` (android `play` variants) | proprietary (Google terms) | under additional permission (a); absent from `foss`. Its archives carry the notices of the free software inside them (`third_party_licenses.txt`): the licence report of WP-2.18 has to show them |
| Google Play Billing Library | android `play` variants | proprietary (Google terms) | supporter subscription and tips, under additional permission (a); absent from `foss` |

All GPL-3.0-compatible except Google Play services in the `play` variants,
which are covered by additional permission (a) in license.md (REQ-C-001). A generated report per release lists the
exact versions.

## 13. Performance budgets and how they are met

| Budget | Mechanism | Verified by |
|---|---|---|
| Start ≤ 3 s phone / ≤ 8 s Pi 4 / ≤ 12 s Pi 3B (REQ-NF-001) | Lazy DI, no network on the critical path, database opened asynchronously, map shows cached tiles first | TC-P-01 |
| Message → point ≤ 500 ms phone / 1 s Pi (REQ-NF-002) | Single pipeline hop, one transaction per message (a second when a provisional position settles, drawn as an in-place update), incremental layer append, no full redraw | TC-P-02 |
| ≥ 30 fps phone / Pi 3B 15 fps panning, 10 fps zooming / 15 fps Pi 4, with 20 k points + 20 k lines (REQ-NF-003) | Points and lines as a picture, drawn in the background and moved by each frame, with a draft while the map moves (§7.3); on the Pi 3B an X server with shared memory | TC-P-03, spike WP-2.4 |
| Raspberry Pi 3B: 1 GB, 800×480 (REQ-P-004, REQ-NF-004) | Application ≤ 400 MB, no swapping; bounded caches; fewer frames before fewer functions | TC-P-01, 03, 04 on LAB-Pi3; bare window in WP-2.1, map in WP-2.4 (OP-6) |
| 50 k measurements, heap ≤ 256 MB (REQ-NF-004) | Streaming queries for export, layer buffers as primitive arrays (≈ 24 B/point, 32 B/segment), tile memory cache bounded | TC-P-04 |
| Battery ≤ 8 %/h (REQ-NF-005) | One socket, keep-alive 30 s, GPS at 1 Hz only while running, no wakeful polling, batched DB writes | TC-F-05 (field) |
| Tile traffic (REQ-NF-006) | Disk cache with validators, per-host semaphore 2, no prefetch | TC-N-06 |
| Nothing useless sent (REQ-NF-007) | `IngressCheck` before queueing (TDS-4.5, TDS-5.2); withheld rows never selected by workers; the only override is the per-endpoint setting `upload.custom.sendFailingCheck`, default `false`, or its provisioning key; switching it off withholds the rows not yet sent | TC-UP-16, TC-KI-03 |

## 14. Risks, technical debt and open points

| ID | Item | Mitigation |
|---|---|---|
| TDS-R-1 | Own map renderer underperforms on the Pi or on the phone. *2026-12-23:* the phone and both Pis meet their values (§7.3) | Spike WP-2.4 with go/no-go; fallback MapComposeMP (ADR-0003) |
| TDS-R-2 | HiveMQ/Netty size and Android battery behaviour | Measure in TC-F-05; alternative Paho Java (EPL-2.0) behind the same port |
| TDS-R-3 | Compose for Desktop on Wayland-only Pi sessions | Require X11/XWayland (REQ-C-008); document `labwc` XWayland setup |
| TDS-R-4 | Google Play POI category refusal | Build flag for IoT fallback (TDS-9.2), decision at WP-3.3 |
| TDS-R-5 | ttnmapper.org contract changes or rate limits | OP-1 coordination; contract written down and pinned to a server commit (doc 09 §11), re-checked before each release; on-device upload check mirrors the pinned validation rules (FDS-10.5), so a server rejection signals drift; conformance test against the ingress API (TC-UP-15); payload builder isolated and versioned; server messages surfaced |
| TDS-R-6 | Secret Service absent on kiosk images | 0600 file fallback with warning; documented |
| TDS-OP-1 | *Closed 2026-10-24:* package root and Free application id `nl.pe1mew.thingsmapper` confirmed | — |
| TDS-OP-2 | *Closed 2026-12-22:* Kotlin 2.5.0, Compose Multiplatform 1.13.0, AGP 9.4.1, Gradle 9.8.1; `compileSdk` rises to 37.1 or later with the first Compose library for Android (TDS-9.1; *done 2026-12-23:* 37.2) | — |
| TDS-OP-3 | Whether to ship `armeabi-v7a` (older phones) | Maintainer, WP-2.12 |
| TDS-R-7 | Sponsor income stays low | The Paid edition carries the cost coverage; no ad-network fallback by design (ADR-0007 D4) |
| TDS-R-8 | Two near-identical apps drift apart | One code base, edition only as build constant, CI builds and tests both editions on every PR (TC-ED-01) |
| TDS-R-9 | Funding data goes stale or wrong | `updated` date shown, outdated note after 120 days, ledger script with checks, refresh at every release and at least quarterly |
| TDS-OP-4 | *Closed:* Paid application id / bundle id `nl.pe1mew.thingsmapper.paid` confirmed by the maintainer; edition names remain under OP-10 | — |
| TDS-R-10 | Package dependency names differ between distribution releases (64-bit `time_t` renames such as `libasound2t64`): a `.deb` built on a newer release does not install on an older one | Build in a container of the oldest supported release (TDS-9.3); install test on every supported release (TC-PK-01/02) |
| TDS-R-11 | The kiosk unit starts without the display environment (started at login instead of by the session) and fails or loops | Unit not enabled for `default.target`; started from the compositor autostart after `import-environment`; start limit; boot test TC-KI-08 |
| TDS-R-12 | Composite-build configuration (two builds, shared `build-logic/` and catalogue) confuses tooling, or a library change breaks a shell | Root settings includes both builds so the IDE sees one project; `app.yml` runs on every pull request, so breakage shows in the same pull request; iOS job moves to nightly if the repository becomes private (macOS minutes) |
| TDS-R-13 | The iOS skeleton breaks while nobody has a Mac: Xcode on the CI runner and the pinned Kotlin version drift apart, or `project.yml` errors go unseen | macOS job on every pull request with an explicitly selected Xcode version; toolchain upgrades at milestone boundaries; TC-IO-03 on the Mac, available since 2026-12-20 (doc 08 I-11) |
| TDS-R-14 | A Raspberry Pi SD-card image cloned with its `/etc/machine-id` and data directory gives several boxes the same installation id, which the fingerprint cannot detect (REQ-C-012) | Pi guide: before cloning, remove `installation.json` and empty `/etc/machine-id` (systemd creates a new one at the next boot); kiosk images published by the project never contain either file |
| TDS-R-15 | ttnmapper.org closes or its endpoint disappears (R-16, OP-1): every request fails | Upload is the only connection to ttnmapper.org (REQ-C-014), so nothing else is affected. After three consecutive `404`/`405`/`410`, or 24 h without any answer, the target pauses (FDS-10.2, REQ-F-172): no further requests, nothing rejected, a probe at session start and at most once a day, and uploads resume by themselves when the endpoint returns. Each upload target has its own queue and `target_state`, so the pause — or a release built without the ttnmapper.org target modules (TDS-3.22, TDS-3.23) — does not touch the custom endpoint (REQ-F-085); measurements stay stored and exportable; the endpoint is checked before each release (doc 09 obligation 8) |
| TDS-R-16 | A node program misses the receive windows, so joins and downlinks fail; with RadioLib on an RFM95 this is expected for the second window unless DIO0 and DIO1 are wired together (ADR-0015), and only the first window has been tested (maintainer, 2026-12-22) | A matter of the node program, not of the mapper (ADR-0016): the stack or the radio is exchanged, and nothing in the mapper changes. Measured in the trial of WP-4.7; the node is *Could* and outside every release so far |
| TDS-R-17 | One module per interface (ADR-0014) adds build configuration and slows builds | Convention plugins for interface modules; generated registration; configuration cache; modules stay small and depend only on ports and building blocks |
| TDS-R-18 | The network server's clock is wrong (a self-hosted server without NTP), so positions taken at the reception time (FDS-4.3) shift along the track | A clock ahead falls back to the position at arrival (flag `TIME_AT_ARRIVAL`); a clock behind makes every point late, which the diagnostics report after 5 minutes; delivery-delay statistics per session |
| TDS-R-19 | Google Play does not accept the foreground service type `connectedDevice` for a session with GPS nodes only (FDS-2.3), as the node is reached through the network server and not directly | Declare and test the type with the first internal-track upload (WP-2.12); fallback: the type `location` for every session, which then needs the location permission also with GPS nodes only; the position itself stays unused |
| TDS-R-20 | The Raspberry Pi 3B is too small for a JVM application with Compose: 1 GB of memory, and the slowest processor of the supported models | Measured before the kiosk is built: memory and start time of the bare window in WP-2.1, the map in WP-2.4 (OP-6): at most 169 MB, frame rates in TDS §7.3. The bare window needs 103 MB and starts in 7 s, with the class archives in the package (TDS-9.3). If the map asks for more, in this order: a tighter heap and smaller caches, rendering by the GPU, a lower frame rate or fewer points on this model; if that is not enough, the maintainer decides on a lighter screen on the same libraries |

## 15. Traceability (requirements → design)

| Requirement group | Design elements |
|---|---|
| REQ-P-001…010 | TDS-3 (targets), TDS-9.1, 9.2, 9.3, 9.5, 9.7, TDS-8 (adaptive layouts), TDS-11 (arm64 build, macOS jobs), variant `foss` |
| REQ-F-001…009, 170, 171, 175, 176 | TDS-4.3 `ProfileService`, `ProfileLinking`, `ProfileJson`, `CertificateReader`, `TtsKeyLookup`, TDS-4.4 `ProfileFieldSpec`, TDS-5.4, TDS-8 (`SecretField`) |
| REQ-F-010…015 | TDS-4.3 `SessionController`, `SessionRecovery`, TDS-9.1 `MappingService` and screen, TDS-9.3 kiosk, TDS-8 (`SessionBar`) |
| REQ-F-020…028 | TDS-4.4, TDS-6.1, TDS-2.3 |
| REQ-F-030…036 | TDS-3.29…3.31 `position-*`, TDS-4.3 `CurrentPosition`, TDS-4.5 `FixSelector`, TDS-9.1/9.2/9.3, document 13 |
| REQ-F-179, 182 | TDS-4.3 `GeoTagger`, `TrackStore`, `Exporters`, TDS-4.5 `PositionAt`, TDS-5.1 (`fix`), TDS-10.5 |
| REQ-F-190, 191 | TDS-4.4 `PayloadPosition`, TDS-4.3 `GeoTagger`, `MeasurementPipeline`, `ProfileService`, `SessionController`, `AlertEngine`, TDS-5.1 (`position_modes`, `no_position_reason`), TDS-9.1 (service types, permissions) |
| REQ-F-180, 181 | TDS-4.3 `GeoTagger`, TDS-5.2 (`settle`), TDS-7.3 `PointLayer`, TDS-8 view models |
| REQ-F-183 | TDS-4.4 `DevicesHeard`, TDS-5.1 (`device_heard`), TDS-4.3 `Statistics`, TDS-8 view models |
| REQ-F-184, 185 | TDS-3.18, 3.19, TDS-3.26 `proxy-client`, TDS-4.4 (adapters, `accepts` on each item), TDS-4.3 `GeoTagger` |
| REQ-F-040…047, REQ-F-198 | TDS-4.1, TDS-4.5, TDS-4.3 `MeasurementPipeline`, `GatewayRegistry` |
| REQ-F-050…056 | TDS-5.1, 5.2, TDS-4.3 `Exporters`, `Importer`, `StorageMonitor` (055) |
| REQ-F-060…069, 168, 169 | TDS-7 (`MarkerLayer` for 168, 169) |
| REQ-F-200 | TDS-7.3 (*Follow rotation*), TDS-5.3 |
| REQ-F-202 | TDS-7.3 (*The track*), TDS-4.3 |
| REQ-F-070…073 | TDS-8 view models, TDS-4.3 `Statistics` |
| REQ-F-080…089, 172…174 | TDS-4.2 `UploadTargetPort`, TDS-4.3 `UploadWorkers`, `UplinkMessagePayloadBuilder`, TDS-4.5 `IngressCheck`, TDS-5.2, TDS-6.2, TDS-6.3 |
| REQ-F-090…092 | TDS-4.3 `AlertEngine`, TDS-9.1 sounds, vibration, notification |
| REQ-F-100…103, REQ-F-197 | TDS-8 (onboarding, resources), TDS-5.3 |
| REQ-F-110…112 | TDS-4.3 `Diagnostics`, TDS-10.2 |
| REQ-F-120…124 | TDS-9.2 |
| REQ-F-130…135 | TDS-9.3, TDS-8 (touch keyboard, `LinkCard`), TDS-10.5 (132) |
| REQ-F-192 | TDS-3.33 `power-status`, TDS-4.2 (`PowerSource`), document 12 |
| REQ-F-199 | TDS-9.3 (*Dimming at night*), TDS-8 (`isNight`) |
| REQ-F-140, REQ-C-015 | TDS-4.6, TDS-3.9 (`testing`), TDS-9.4 |
| REQ-F-150…162 | TDS-9.5, TDS-9.6 (start screen), TDS-3.10 (`ads`), TDS-9.1 build variants, TDS-9.2 (car Paid-only), TDS-10.4 |
| REQ-F-163…167 | TDS-9.6, TDS-3.11 (`support`), TDS-11 (release notes) |
| REQ-NF-001…007 | TDS-13 |
| REQ-NF-010…013 | TDS-5.2, TDS-2.3, TDS-4.3 `SessionRecovery`, TDS-9.3 supervision, TDS-5.1 migrations |
| REQ-NF-020…024 | TDS-5.4, TDS-6.1, 6.2, TDS-10.2, 10.4, TDS-11 |
| REQ-NF-030…034 | TDS-8 |
| REQ-NF-040…045 | TDS-2.1, TDS-3, TDS-11, ADR-0009 |
| REQ-NF-046, 047 | TDS-2.1, TDS-3 (*Interface modules*), TDS-4.2 (`InterfaceModule`), ADR-0014 |
| REQ-NF-048 | TDS-3.27 `node-link`, TDS-3.28 `node-socket`, TDS-6.4, ADR-0016, document 11 |
| REQ-F-177 | TDS-3.27 `node-link`, TDS-3.28 `node-socket`, TDS-4.2 (`NodeSource`), TDS-6.4 |
| REQ-F-178 | TDS-3 (*Interface modules*: instances per binding), TDS-4.2 |
| REQ-F-186…189, REQ-F-193…196, REQ-F-201 | TDS-6.4, document 11 (the interface); the rest with WP-4.7, after its trial (ADR-0015; port TDS-4.2 `NodeSource`) |
| REQ-NF-050 | TDS-4.3 `Diagnostics`, TDS-10.2 |
| REQ-NF-060…062 | TDS-9.1 permissions, TDS-7.2, TDS-8 privacy page |
| REQ-C-001…011 | TDS-12, TDS-9.1 build variants, TDS-9.5, TDS-9.6, TDS-11, TDS-7.2 |
| REQ-C-012 | TDS-5.5, TDS-5.1 (`session.installation_id`), TDS-9.5 edition transfer, TDS-10.4 |
| REQ-C-013 | TDS-4.3 `CustomEndpointConfig` (no service presets) |
| REQ-C-014 | TDS-3.22 and TDS-3.23 target modules (left out of a build), TDS-4.3 `UploadWorkers`, TDS-5.2 |
