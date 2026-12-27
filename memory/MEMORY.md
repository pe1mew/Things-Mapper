# Memory index — Things Mapper

Last audit: 2026-12-22 (defects, fixed the same day)

Reached from `AGENTS.md`. Shared through git by everyone who works on the
project; personal notes belong in your own agent's private memory, not here.
Topic files are read when their trigger applies. Keep this index short:
settled decisions go to their own file. When this index and a topic file
disagree about current state, this index wins — then fix the topic file.

| File | When to load | Key insight |
|---|---|---|
| `memory/ttnmapper-upstream.md` | Upload behaviour, licence, anything involving ttnmapper.org or the original app | Oral permission with one condition, which is enough; clean-implementation rule still holds; the server contract is reconstructed and pinned; the endpoint answered `404` on 2026-12-20 and again as it should on 2026-12-24 |
| `memory/settled-decisions.md` | Before proposing a feature or a change, or asking the maintainer a question | What is decided, where it is recorded, and what one would not expect |
| `memory/kiosk-and-hardware.md` | Working on the Raspberry Pi kiosk, or testing on a real device | The kiosk has a repository of its own; which phones, Pis and displays exist |
| `memory/gotcha-log.md` | Something behaves strangely, a merge conflicts, a check fails | Problem → Root cause → Fix, newest first |

## Current state (2026-12-25)

- Phase 1 (design) has reached its goal and **phase 2 is under way on the
  MacBook: WP-2.1 to WP-2.3 are done, WP-2.4 is running, WP-2.5 to WP-2.10 are
  built** (below). In the code so far: `lib/core`, `lib/data`, `lib/testing`, `lib/format-tts`,
  `lib/format-chirpstack`, `lib/format-ingress-v4`, `lib/map`, `lib/net` (tiles,
  MQTT, uploads), ten modules in `lib/interfaces`, `lib/ui`, `tools/map-trial` and `tools/replay`; `app/desktop` starts and
  stops sessions and has its screens but for the sessions and the statistics, `app/ios` is a skeleton
  app of both editions; `app/android` runs on a phone (WP-2.12, below). The maintainer has
  reviewed all design documents: 01–07 on 2026-12-22, 08, 11 and 12 on
  2026-12-23. They keep the mark *Draft*. Only 09 still waits for a reader,
  the TTN Mapper maintainer (OP-1).
- **WP-2.12 has begun.** Its first step is built and tried on the S9 as the shrunk build type `trial` (TDS §9.1 says
  what was tried): `app/android`, `position-android`, `KeystoreSecrets`, the step of the permissions (`RightsModel`).
  Still to try on the phone: uplinks over TLS (the connection and the login work), a session with only GPS nodes
  (TC-SE-10), the bars of a dark drive view, 30 min with the screen off.
  Second step (2026-12-26): the onboarding on phone and desktop (`Onboarding`, `OnboardingModel`, `Connecting`; TDS-8
  *First start*) and the QR scanner (`CodeCamera`, `PhoneCamera`). A test or script that starts the app without a profile
  sets `app.onboarding=DONE`, or it meets the first step (`MapperOnScreen.isFirstStart`, `local-map.sh`).
  On the S9 the four steps work with the window of Android for the location, without a profile (2026-12-26). Not yet tried
  there: step 3 with a login and a node, the end of the process in the browser (TC-SO-08), and a scan with the real camera in the shrunk build (R8, `rules.pro`).
  Third step (2026-12-26): the variants `foss` (default) and `play`; `position-fused` only in the latter, through
  `interfacesOf("play", ...)`. Tasks have the name of the variant now: `installFossTrial`, `testPlayDebugUnitTest`.
  Tried on the S9, indoors and shrunk (TC-PO-21 says what). Open there: a session outdoors with `fused`, location
  switched off and on, a phone without Google Play services.
  Fourth step (2026-12-26): sound and vibration for a packet (`cuePackets` in `core`, `PhoneCue`), tried on the S9 (TC-AL-01).
  Fifth step (2026-12-26): keep screen on for the phone (`DisplaySettings.keepScreenOn`), tried on the S9 (TC-SE-07); the desktop needs D-Bus and its own default (WP-2.14).
  Sixth step (2026-12-27): share sheet for a profile and the bug report (`FileSharing`, `PhoneSharing`), tried on the S9 up to
  the choice of an app; receiving is open (TC-PR-07). WP-2.13 adds a streamed variant for the exports.
  The Huawei (LAB-Phone-B) works too, 30 min with the screen off (TC-SE-04); it has the `foss` trial with a map of the computer.
  Seventh step (2026-12-27): the approximate position from the mobile network (`approximatePosition` in `core`,
  `NetworkProviderSource`), a switch that is off by default, for the map only; tried on the S9 (TC-PO-22).
  Next: the tests by hand, then the internal track of Google Play and the emulators with API 34 and 36.
- **WP-2.11 is built but for its measurements.** Step 1 is built: `position-serial` and `ManualSource`, tested on the
  Mac and on both Pis with a simulated port (2026-12-25), not yet with a real receiver (TC-PO-19,
  M3.1). On the Pi 3B the GNSS demo of the kiosk repository holds `/dev/serial0` without a lock:
  do not open that port while it runs. Step 2 is built in `app/desktop` and tested on the Mac and
  both Pis (2026-12-25): `Options`, `Folders`, `LogFiles`, `DesktopSecrets` with the Secret Service,
  and `provisioning/`. Step 3 is built (2026-12-25): `Mapper` and `ChosenSource` in `core` (TDS-10.1, no
  Koin), `DesktopApp`, `Start` and `Main` in `app/desktop`, the main screen without the map in
  `lib/ui` (`HomeModel`). Tried on the Mac (connected to The Things Stack for 13 min
  without a window, but no node sent) and on both Pis with a server that is not there. The arm64 package with its own Java runtime
  is not tried yet (CI does that at the next push): on the Pis the modules `java.sql` and `jdk.unsupported` were lent from the Mac.
  Step 4, the screens, has begun: the map with the layers sheet is built for the three layouts
  (`MapScreen`, `MapModel`, `SessionOnMap`; TDS-8) and tried on both Pis with a made-up drive and made-up
  tiles. The drive view is built too (`DriveScreen`, `DriveFigures`, `DriveBars`; 2026-12-25), dark at night on
  every platform (`SunModel`). `PhoneFrameTest` passes on the S9 with the map screen and the drive view
  in the three positions (2026-12-25). Real uplinks of a ChirpStack node went through the whole
  app on the Mac (2026-12-25): five stored, three of them compared with a recording of `thingsmapper-replay`
  and equal in receptions, gateways, radio and the node's own position; not yet done with The Things Stack.
  `sats` and `hdop` of that test node count along with its frame counter: do not judge quality rules by it.
  The list of profiles and the editor are built (2026-12-25; TDS-8 *Profiles*): `ProfilesScreen`, `EditorPage`,
  `SearchPage`, `NodePositions`, over `ProfileService` and `ProfileLinking` in `core`. The Things Stack answers `auth_info` for a real key in the
  form that `TtsKeyLookup` reads (2026-12-25); the screens themselves are not tried with a real key.
  Transfer of profiles is built (2026-12-25): file, QR code, key by choice, certificate authority from a file. Not
  tried: the file dialogs of the system by hand, a scan by a real phone. For WP-3.1 the USB stick (`Shell.system.files` is null on the kiosk).
  The settings are built (2026-12-25; TDS-8 *Settings*): `SettingsModel`, `SettingsPage`, `PageForm`. `SettingValues` alone
  says what is shown and what the file fixes. Not tried: a real receiver, a real map of a provider, the kiosk itself. Left out
  until there is something behind them: *Storage*, *Alerts and sounds* and keep screen on on the desktop, units, language (04 SCR-09 *As built*).
  The banners of SCR-13 and the summary after *Stop* are built (2026-12-25): `AlertWatch` and `NodeHints` in `core`,
  `SessionBanners`, `EndedSession` and `Ways` in `ui`. Not tried in a real session or on the Pis and the S9. Buttons
  that wait: *Open session* and the database size (WP-2.13).
  Diagnostics and About are built (2026-12-25): `EventType` and `bugReport` in `core`, `DiagnosticsModel`, `AboutScreen` and
  `composeResources/files` in `ui`. A new library goes into `libraries.txt` there, else `LibrariesTest` fails. Not tried: a report of a
  real session, the pages on the Pis and the S9. **Step 4 is complete** but for what later packages bring. Later work packages
  bring the tabs of the desktop panel, the gateway sheet and earlier sessions on the map (WP-2.13, 2.14), and
  the clock and 22 px map letters of the kiosk (WP-3.1). Step 5, packages and measuring, is
  done but for this: the package of CI (`806083d`) starts in 12.3 to 12.4 s on the Pi 3B, 0.4 s over the limit; the
  first start after booting; and the memory on the Pi 3B: 416 MB with 50 000 measurements, limit 400 (TC-P-04). Start,
  response and memory: TDS §9.3. A kiosk that starts mapping by itself
  is 1 to 2 s too slow on the Pi 3B (WP-3.1). The track of the session is on the map (REQ-F-202, `Track.kt` in `map`).
  Seen on the Pi 3B: the track, About, Diagnostics.
- **Settled decisions** are in `memory/settled-decisions.md`: uploads and
  servers, nodes and positions, screens, the design review. Read it before
  proposing something or asking the maintainer.
- Open points that block or shape work — full lists in
  `design/02-requirements.md` §10 (OP), `design/04-gui-design.md` §11
  (GUI-OP) and `design/05-tds.md` §14 (TDS-OP):
  - **OP-1** — the oral permission and approval are enough (maintainer,
    2026-12-22). Still to announce: User-Agent and expected volumes; the TTN
    Mapper maintainer has not yet reviewed doc 09 (its §13 lists the
    questions).
  - **OP-1, the endpoint** — `integrations.ttnmapper.org` answered `404` on
    2026-12-20 and `/android/v4` again on 2026-12-24, so its target is built
    (07 §3); the service may still close (`memory/ttnmapper-upstream.md`).
    Since ADR-0012 OP-1 is off the critical path.
  - **OP-14** — no community service has agreed to a preset, and whether
    `ttnmapper.live` or `ttn-mapper.org` accepts the uplink-message format
    from the app is untested. Nothing waits for it. Do not draft or send
    messages to their operators (maintainer, 2026-12-22).
  - **OP-12** — only for reusing code of the original app: whether the
    permission also covers the additional permission in `license.md`.
    REQ-C-009 (no upstream code in `lib/` or `app/`) stays in force until
    then; nothing else waits for it.
  - Early in phase 2: OP-5 The Things Stack endpoints.
  - Before release 1.0 (WP-2.18, M2.4): OP-9 F-Droid.
    Before store publishing of the editions (WP-3.7, release 1.2 at
    M3.2): OP-10 / GUI-OP-5 edition names.
- **The Raspberry Pi kiosk is developed in a repository of its own**
  (maintainer, 2026-12-22), `pe1mew/Things-Mapper-rpi3b-draginoshield`. Its
  state, and all test hardware: `memory/kiosk-and-hardware.md`.
- **Two contracts with devices around the mapper** are reviewed and accepted
  by the maintainer (2026-12-23). The mapper speaks neither yet, and nothing
  of them is part of release 1.0 (ADR-0014 D7: every kind of device behind a
  port and a contract).
  - *Node* (`design/11-node-interface.md`, interface version 0.3, accepted
    2026-12-24): set-up through the mapper, content and radio state with
    every uplink and downlink, ADR off by default, the channel by choice
    (new in 0.3), powers in dBm at the radio without antenna and cable
    (REQ-F-198). Whoever changes a message changes the text,
    `design/node-interface.schema.json` and
    `design/node-interface.examples.txt` together; the examples are the
    lines of §10. Mapper side: WP-4.5 and WP-4.7. Node programs in the kiosk
    repository: for the LoStik and on RadioLib for the Dragino HAT, both
    speak 0.3; below 1.0 both sides need the same number.
  - *UPS* (`design/12-power-status.md`): the battery monitor of the kiosk
    repository already writes the file. Mapper side: WP-4.8, once the UPS has
    run on its battery.
  - *GNSS receiver* (`design/13-gnss-receiver.md`, accepted 2026-12-24):
    only the mapper reads the port; height is above mean sea level
    everywhere, also on the phone. Mapper side: WP-2.11 and WP-2.12.
- **On hold: the proxy** (ADR-0013; maintainer, 2026-12-22: lower
  priority). Do not continue it unless the maintainer asks.
  - It lives in `pe1mew/Things-Mapper-proxy`: AGPL-3.0-only, identifiers
    with the prefix `PX-`, design documents only.
  - Reached: requirements (01), functional design (02) and technical
    design (03) as drafts; a web server in front ends TLS (PX-ADR-0002);
    Rust (PX-ADR-0003, D1).
  - To resume: the maintainer reviews PX-ADR-0003 D2–D4 (hyper behind a
    gate, SQLite, packaging) and the limits in 02 §5; then the test plan
    (04) and the contract (05). Contract version 1 starts WP-4.6 and doc
    10; 02 §6 of the proxy lists what then changes in this repository.
- Waiting for the maintainer:
  - The trial of ADR-0015 (*Accepted* 2026-12-22), a node controlled from the
    app (WP-4.7, OP-17): it needs no app code, only a node program that logs
    what it sends, to compare with what the network heard. The rest of WP-4.7
    depends on its result. Firmware stack: RadioLib first, arduino-lmic
    second. The RadioLib node in the kiosk repository joins and sends, but the
    trial itself has not started; start it only when the maintainer asks.
  - OP-17, besides the trial: the first board for USB and Bluetooth LE (not
    the LoStik), the regions that come first, and how long the app waits
    before *not heard*.
  - OP-16, the RFM95 on the Pi: open are only the regions. The maintainer's
    study of LoRaWAN stacks is the input, and since 2026-12-22 the results in
    the kiosk repository; read both before researching stacks or the
    receive-window timing. WP-4.5 waits for the result of the trial.
    LoRaMac-node, the study's first choice, is archived since 2026-11-02;
    alternatives are compared in ADR-0015.
  - Whether the ruleset on `main` shall require the CI checks (WP-2.1): that
    also blocks a direct push of a commit that CI has not checked. Today it
    refuses only deletion and force pushes.
  - Two pull requests of Dependabot. The Gradle wrapper 9.9.4 has no failed
    check. `actions/checkout` 7 for `.github/workflows/docs.yml` failed its
    install tests only because its branch starts at `402f98d`, before the
    fix of the class archives (`6f60551`): comment `@dependabot rebase`,
    then merge.
- Phase 2, next WP-2.11 and WP-2.12, the shells — `design/07-implementation-plan.md`.
  - **Entry criteria** (07 §8): all met since 2026-12-22. Make every app icon
    from `design/gui/app-icon-master.svg` (04 §2.5), never draw it again. A
    pushed commit on `main` is never amended.
  - **Where:** Android and iOS are developed on the maintainer's MacBook Air
    (maintainer, 2026-12-22); tools: `app/ios/README.md`. The kiosk is
    developed in its own repository (above), on the Windows PC and the Pi. In
    this repository the Windows PC is used for the design only: install no
    build tools for the apps and start no app code there. Both computers push
    to `main`: fetch before the first edit.
  - **Done:** WP-2.1 (two Gradle builds with CI, desktop packages, iOS
    skeleton, check for interface modules; how to build and how to add a
    module: `lib/README.md`, `app/README.md`, `app/ios/README.md`), WP-2.2
    (domain model, ports, rules; TDS-4.2 names the three ports that come
    later) and WP-2.3 (adapters, tested on made-up messages and on anonymised
    recordings of real nodes, 12 and 10).
  - **WP-2.4 has started:** `lib/map` draws points, lines and gateways, and is
    measured on a Galaxy S9, the Pi 4 and the Pi 3B (the primary target): all
    meet REQ-NF-003 (TDS §7.3), so the own renderer stays (ADR-0003). Map
    tiles are downloaded and kept (TDS §7.2); never let a trial load a public
    tile server, use `tools/map-trial/tile-server.py`. The grey and
    night styles and the attribution, tried on the S9 and both
    Pis, are built. Compare two versions on the Pi 3B from the same temperature.
    Gateways that overlap are spread or counted, with their ids (TC-MA-12, 13);
    the maintainer tapped them on the S9. Zoom buttons and two-finger zoom on the
    kiosk (TC-KI-14) work on the Pi 3B, and without the group `input` the buttons
    do and nothing fails, both tried by the maintainer (2026-12-24); WP-3.1 puts
    them on its screen. Once the window of the trial started 48 pixels beside the
    corner for 5 s or more instead of 0.4 s; the cause is not known: watch it in WP-3.1.
    The own position and follow mode are built (TC-MA-07, 14, 17), and
    measured on the S9 and both Pis (TDS §7.3); drag and re-centre were tried with
    made-up touches on both Pis. Compare frame rates only between runs with phases
    of the same length: with 9 s instead of 30 the Pi 3B seems 5 fps slower.
    Swipe, double tap (TC-MA-18) and the slide of a settling point (TC-MA-15) are
    built, tried with made-up touches on both Pis and the S9; the maintainer tried
    swipe, stop, double tap and pinch on the S9 (2026-12-24). The map is
    compared with approved pictures (TC-MA-11; `lib/README.md` says how to change
    them). *Follow rotation* (REQ-F-200, TC-MA-19) is built and measured on the
    S9 with a made-up drive (TDS §7.3); while the phone stood still with its own
    receiver for 11 minutes the map did not turn. A real drive
    (2026-12-24, S9, up to 73 km/h) confirms the 10 degrees (TDS §7.3). At
    walking speed 10 degrees would turn the map 10 times a minute, and one turn
    in four back within 5 s; 20 degrees 3 times, hardly ever back. The switch
    comes with the settings (WP-2.12).
  - **WP-2.5 is built:** `lib/data`, tested on the JVM, the iOS simulator and a
    Galaxy S9 (Android 10), with its load also on the Pi 3B (TDS §5.1), and
    on Android 8 by a job in `lib.yml`. Still open: the
    queries for `device_heard` (WP-2.13) and the first released schema
    (`lib/README.md`).
    For the desktop shell: add `java.sql` to its `modules(...)`, the packaged
    runtime lacks it and `sqlite-jdbc` needs it.
  - **WP-2.6 is built:** `SessionController` with its pipeline (TDS-2.3, 4.3),
    tested with stores in memory and scripted links in virtual time
    (`SessionBed` in the tests of `core`), and with real messages on the real
    database (`SessionOnDatabaseTest` in `data`), its load also on the Pi 3B.
    For WP-3.1: the retry of the kiosk every 10 minutes is not built.
  - **WP-2.7 is built:** `ReconnectingLink` and `ConnectionTest` in `core`,
    `MqttTransport` in `net` (TDS-4.2, 4.3, 6.1), tested on the JVM, on the S9
    and with uplinks from the real servers of `secrets/`, The Things Stack and
    ChirpStack (2026-12-24). The tests with Mosquitto run in CI
    only: neither the MacBook nor the Pis have it.
    For the shells (WP-2.11, 2.12): make `InterfaceDeps` with one
    `MqttTransport`, find the `NetworkSourceModule` by its `adapter.type`, and
    start a session with its `bind`. HiveMQ needs R8 keep rules (ADR-0006) and,
    in the packaged desktop runtime, probably `jdk.unsupported` (WP-2.11).
    For the proxy (WP-4.6): `LinkPort.messages` ends after `disconnect`, once all
    that arrived is handed over; a proxy that never answers is
    `LinkError.NoAnswer`.
  - **WP-2.8 is built:** `UploadWorkers`, `UploadRules`, `UploadChoices` and
    `CustomEndpoint` in `core` (TDS-4.3), `HttpUploads` and the connectivity
    in `net`, four modules `target-…`; tested in virtual time (`UploadBed`)
    and with a real server and database (`UploadsOnDatabaseTest`), `net` and
    `data` also on the S9. TC-UP-15 against the real ingress API passed on
    2026-12-24 with `tools/ingress-conformance/conformance.py`; it needs
    Docker, which only the Windows PC has: run it there again when a golden
    payload or `IngressCheckTest` changes. Not done: TC-UP-25, the process
    killed while sending; and no upload went to ttnmapper.org: the first one
    needs the maintainer's word and an experiment name (doc 09, obligation
    7).
    For the shells (WP-2.11, 2.12): make `UploadWorkers` after
    `SessionRecovery`, in the scope of the application, then `start()`; the
    switches go through `UploadChoices`, which also gives the number for the
    question. The custom endpoint needs a `SecretStore`, of which there is only
    the port (TDS-5.4). Plain HTTP on Android needs a network security
    configuration.
  - **WP-2.9 is built:** the replay tool (`tools/replay/README.md`, TDS-9.4),
    a Gradle build of its own that the CI job `lib` checks. Not done: a run with
    Mosquitto on a developer's computer (CI has it), and the recordings TRACK-URBAN,
    TRACK-HIGHWAY, TRACK-WALK and REC-SESSION of 06 §5: they need real drives
    and must be anonymised before they are committed.
  - **WP-2.10 is built:** `lib/ui` (TDS-8), all of it `internal`: the public
    entry for the shells comes with the first screens. Tested on the JVM and the
    S9; its pictures also on the Pi 4 (`lib/README.md` says how to change them).
    Not built, as no screen uses them yet: `SoftKeyboard`, `LinkCard`, `QrEncoder`, plurals.
    The kiosk's shell can use `sunThemeOf` (`core`), but has to hold it back while the clock may be wrong (FDS-12.3).
    Not built yet for the kiosk: the clock at the right end of the indicator bar
    (SCR-30), and letters of 22 px for the map's own texts, which are fixed at
    12 sp (`Credit.kt`, `Texts.kt` in `lib/map`; 04 §2.2).
  - **For WP-2.11 and WP-2.12:** the settings come in two levels of detail
    (REQ-F-197, FDS-12.2). Every setting and profile field needs a
    `DetailLevel`, and `DetailLevel.isShown` is the only rule for showing it.
    The theme is *Light*, *Dark* or *Auto* (`DisplaySettings` in
    `core`; REQ-NF-031, FDS-12.3). The pages of the settings and the sheet
    behind the GNSS indicator are drawn in `design/gui/phone-screens-4.svg`; 04
    §2.4 has the texts.
  - TC-LB-05: the build with three modules works (WP-2.8); its screens and the
    refused import come with the shells.
  - For WP-3.1: the kiosk turns dark by sunset and sunrise and needs no
    desktop portal for its theme. That portal makes the first start after
    booting wait 25 s (TDS §9.3, gotcha log): leave it out of the session. The
    kiosk repository lacks a setting of its X server
    (`memory/kiosk-and-hardware.md`).
  - For WP-4.9, dimming the kiosk's display at night (REQ-F-199, optional):
    the way of TDS §9.3 works on the Pi 3B, tried with the maintainer on
    2026-12-23.

## Key paths

| Path | What |
|---|---|
| `design/README.md` | Document index, ID scheme, traceability conventions |
| `design/02-requirements.md` | Requirements, targets (TGT), open points (OP) |
| `design/03-fds.md` | Functional design: what the system does |
| `design/05-tds.md` | Technical design: how it is built |
| `design/06-test-plan.md` | Test cases traced to requirements |
| `design/09-ttnmapper-v4-contract.md` | Upload contract, pinned to a server commit (`ttnmapper-services`) |
| `design/11-node-interface.md` | Contract with a connected node: messages, times, duties of both sides; with a schema and example lines beside it |
| `design/12-power-status.md` | Contract with the power service of a UPS: the status file |
| `design/13-gnss-receiver.md` | Contract with a GNSS receiver on a serial port: sentences, one reader, height above sea level |
| `design/adr/README.md` | Decision records index |
| `license.md` | GPL-3.0-only, additional permission, the author's permission |
| `scripts/check-docs.py` | Document consistency checks (also run in CI) |
