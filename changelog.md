# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/), and
this project adheres to [Semantic Versioning](https://semver.org/) for the
software. Design documents carry their own revision table in their header.

---

## [Unreleased] — Phase 1: design

**Added**
- Repository scaffold for the Things Mapper remake of TTN Mapper: README,
  contributing guide, code of conduct, licence information, `.gitignore`.
- `ttnmapper-android-v3` added as a git submodule (study reference).
- `design/01-evaluation.md` — evaluation of the original TTN Mapper Android
  app (architecture, protocol support, security, UX, build, tests) with a
  keep / change / drop disposition per feature.
- `design/02-requirements.md` — stakeholders, scope, platform targets,
  functional and non-functional requirements with stable IDs, success
  targets.
- `design/03-fds.md` — functional design specification (functions, data
  contracts, rules, state machines, error handling).
- `design/04-gui-design.md` and `design/gui/*.svg` — GUI design and
  wireframes for phone, desktop, Raspberry Pi touch and Android Auto.
- `design/05-tds.md` — technical design specification (Kotlin Multiplatform
  layered architecture, modules, data model, protocol adapters, map
  renderer, platform shells, build and release).
- `design/06-test-plan.md` — test strategy, environments, test case
  catalogue traced to requirements, field test protocol.
- `design/07-implementation-plan.md` — phases, milestones, work packages,
  risks.
- `design/adr/` — architecture decision records (licence, technology stack,
  map rendering, car platform, storage and upload).
- Editions and monetisation (ADR-0007, 2026-10-24): Free edition with
  advertisements and Paid edition without, otherwise identical except that
  Android Auto is Paid-only; requirements §6.16 (REQ-F-150…161, REQ-P-009,
  REQ-NF-063/064, REQ-C-010, TGT-09), FDS-17, GUI §5a with wireframe
  `design/gui/free-edition-ads.svg`, TDS-9.5 (build variants, `ads`
  module, edition transfer), test cases TC-ED-01…14, work packages
  WP-2.16 and WP-3.7; open points OP-7 (ad source) and OP-8 (licence
  route for ad SDKs and the App Store).
- `design/08-costs-and-funding.md` — one-time investments (incl. the Mac
  and iPhone needed to start on iOS, Android test phones, an Android Auto
  bench and a Raspberry Pi kit), recurring costs, income per sale,
  break-even, published funding data.
- ADR-0008 cost awareness and voluntary support: cost page, *Why this
  update* in release notes, yearly thank-you card, voluntary yearly
  support (store billing or GitHub Sponsors), no commercial services;
  requirements §6.17 (REQ-F-163…167), REQ-C-011, OP-11, FDS-18, GUI §5b
  with wireframe `design/gui/support-and-costs.svg`, TDS-9.6, test cases
  TC-ED-15 and TC-SU-01…10, WP-2.17, budget per milestone.
- ADR-0009 shared code as libraries (2026-10-25). The code shared between
  the Linux, Android and iOS shells is developed as libraries in a Gradle
  build of its own, `lib/`. The shells form the build `app/`, which
  includes `lib/` as a composite build. The libraries are tested on every
  target (JVM, Android, iOS simulator on a macOS CI runner), and every
  platform implementation of a port runs the same contract suite. Changes:
  - new requirement REQ-NF-045;
  - TDS §2.1, §3 (build column), §11 (`lib.yml`, `app.yml`) and
    TDS-R-12;
  - test environment CI-iOS and test cases TC-LB-01…04;
  - WP-2.1 and WP-4.1;
  - new `lib/README.md`, and `app/README.md` now covers the shells only.
- ADR-0010 iOS development setup (2026-10-25). The repository is ready for
  iOS development on a Mac from phase 2 on:
  - The iOS shell consists of `app/ios-kit` (Kotlin; builds the one
    framework `ThingsMapperKit`) and `app/ios/` (an XcodeGen `project.yml`;
    the `.xcodeproj` is generated and not committed).
  - Xcode builds the Kotlin framework through Gradle's
    `embedAndSignAppleFrameworkForXcode`.
  - Free and Paid editions are two targets.
  - Signing data stays out of the repository (`Local.xcconfig`,
    git-ignored).
  - WP-2.1 creates a skeleton app that CI builds and tests on every pull
    request.

  New: requirement REQ-P-010, TDS-9.7, module `ios-kit` (TDS-3.12,
  replacing `lib/ios-umbrella` of the first ADR-0009 draft), test cases
  TC-IO-01…03, test environment LAB-Mac, risks TDS-R-13 and R-15,
  `app/ios/README.md` (guide for Mac developers), Xcode entries in
  `.gitignore`, and `.gitattributes` (LF line endings).
- Early packaging check (2026-10-25): WP-2.1 packages a bare desktop window
  as `.deb` for x86_64 and arm64 and runs the install tests TC-PK-01/02, so
  packaging problems surface in M2.1 instead of M2.2 and M3.1. WP-2.1 is
  now size L.
- Context for AI coding agents and contributors (2026-12-20), following the
  layered-memory method of
  [agent-ready-projects](https://github.com/ducroq/agent-ready-projects):
  `AGENTS.md` (hard constraints, *Before You Start* table, ripple checklist)
  with `CLAUDE.md` importing it; shared memory in `memory/` (index with
  current state and open points, a note on TTN Mapper and ttnmapper.org, a
  gotcha log); `scripts/check-docs.py` with a CI workflow
  (`.github/workflows/docs.yml`) checking tables, links and anchors,
  duplicate identifiers, revision tables, conflict markers and whitespace;
  a pull request template. `contributing.md` gains *Working with an AI
  agent* and the rule for identifier clashes between pull requests;
  `design/README.md` no longer repeats each document's revision.
- ADR-0011 *Proposed* (2026-12-20), the evaluation of OP-13 *Linking
  without a typed key*, from The Things Stack source and documentation:
  - paste helpers in the profile editor for every server;
  - *Sign in with The Things Network* in the system browser (PKCE), which
    creates an application API key with only traffic-read rights and keeps
    no OAuth token: deferred and outside the critical path, because it
    needs a client approved by The Things Industries and no aid from them
    is expected; its open questions are kept for completeness only;
  - transfer of a profile with its key by explicit choice, which would
    change REQ-F-006;
  - rejected: the OAuth token as MQTT password, and embedded web views.

  OP-13 points to it; requirements follow when the ADR is accepted.
- ADR-0012 *Accepted* (2026-12-20), maintainer decisions: Things Mapper is
  a standalone survey tool with a smaller first release.
  - Uploading is optional; ttnmapper.org is one target beside the custom
    endpoint, and no release waits for OP-1 or any operator. REQ-F-062 and
    REQ-F-080 become *should*.
  - Release 1.0 is the Free build on Android without money features (no
    advertising code, billing, support products or cost screens), at M2.4
    (new WP-2.18). Release 1.1 (M3.1) brings the kiosk and the supported
    desktop and Pi builds; release 1.2 (M3.2) brings Android Auto, the Paid
    edition and the features of ADR-0007 and ADR-0008. M3.3 is withdrawn.
  - New REQ-F-173 and FDS-10.6: the custom endpoint may send The Things
    Stack's uplink message with the phone's position as decoded payload and
    user-defined headers; URL and header values are secrets. New REQ-C-013:
    no preset for a third-party service without its operator's agreement
    (OP-14). TC-UP-18, TC-UP-19.
  - An upload gate before WP-2.8 decides which targets are built.

  Followed in 02, 03, 04 (SCR-09; §5a and §5b from 1.2), 05
  (`UplinkMessagePayloadBuilder`, `CustomEndpointConfig`; TDS-9.5 and 9.6
  from 1.2), 06 (§11 exit criteria), 07 (milestones, work packages,
  sequencing, release strategy, budget), 08 (§5: no income before 1.2),
  ADR-0004, ADR-0007 and ADR-0008
  (timing amended), the ADR index and `AGENTS.md`.
- ADR-0013 Things Mapper proxy (*Proposed*, OP-15): an optional,
  self-hosted server in its own repository, which owns the contract with
  the app. ChirpStack's HTTP integration and The Things Stack's webhooks
  post uplinks to it on TTN Mapper's paths; paired mappers fetch them over
  HTTPS and catch up after a gap. Uplinks only; no public instance; not
  before release 1.0.
- ADR-0014 every interface a module of its own (*Accepted*): network
  sources (The Things Stack and ChirpStack over MQTT and through the
  proxy), nodes (the unconnected node; an RFM95 driven by the Pi) and
  upload targets (TTN Mapper for The Things Stack and for ChirpStack
  networks, custom endpoint v3 and v4) are modules TDS-3.13…3.25, chosen
  by the build's interface list, created per binding. New REQ-NF-046,
  REQ-NF-047, REQ-F-177 (radio node on the Pi), REQ-F-178 (several nodes
  with their own network servers and targets), OP-16; TDS §3, §4.2, §4.4,
  §6.4; TC-LB-05…07; WP-2.1, 2.3, 2.6, 2.7, 2.8, 4.3, new WP-4.5.
- Live view kept as a use case (maintainer, 2026-12-20): the RF engineer
  relates each point to the surroundings where the uplink was sent, while
  still there. Every uplink is now placed at its reception time on the
  session's GNSS track (REQ-F-179, REQ-F-182, FDS-4.3, FDS-4.5) instead of
  where the phone is when the message arrives — 0.5–3 s of delivery delay
  moved a point 14–83 m at 100 km/h. Points still appear at once,
  provisional for at most 2 s; late points (after a gap) are drawn apart
  and the delivery delay is shown (REQ-F-180, REQ-F-181, FDS-8.6). TGT-03
  lets the position differ from TTN Mapper v3's. 02, 03, 04, 05, 06 and 07
  follow; ADR-0013 weighs the ways to deliver to the app for the live view.
- App icon, chosen by the maintainer: an outlined map pin rides a curved
  road like the needle of a record player, with three radio waves from its
  top (04 §2.5, GUI-OP-1 settled; drawings `design/gui/app-icon.svg` and
  `app-icon-master.svg`; new TC-SO-11); it stands at the top of the README.
  With it all entry criteria for phase 2 are met (07 §8).
- `design/11-node-interface.md` — interface contract between the mapper and
  a connected node, whatever its LoRaWAN stack, radio and connection
  (ADR-0016, now accepted in full): one JSON object per line over a local
  socket, USB or Bluetooth LE; seven messages; reports with their age
  instead of a time; no keys and no content of downlinks; interface version
  0.1. New TC-LB-09.
- Phase 2 started (WP-2.1, step 1): the Gradle build of the libraries.
  `lib/core` holds the first function, the signal level (`Level.of`,
  REQ-F-040), with the same tests on the JVM, Android and the iOS simulator.
  The convention plugin in `build-logic/` gives every library ktlint, detekt,
  the ABI check and the coverage gate (80 % for `core`). New workflow
  `lib.yml`; Kotlin 2.5.0, AGP 9.4.1 and Gradle 9.8.1 are pinned (TDS-OP-2).
- Desktop window (WP-2.1, step 2): `app/` is the build of the shells, with a
  bare `desktop` window and `--version`, on Compose Multiplatform 1.13.0. Its
  icon is drawn from the master during the build. New workflows: `app.yml`
  (lint and tests) and `desktop.yml`, which builds the `.deb` for amd64 and
  arm64 on Debian 12 and installs and starts it on every supported release
  (TC-PK-01, TC-PK-02).
- iOS skeleton (WP-2.1, step 3, ADR-0010): `app/ios-kit` builds the framework
  `ThingsMapperKit` and `app/ios` holds the XcodeGen project with a Free and a
  Paid app for iOS 15 and newer. One screen shows the version and a level
  computed by `core`; tests check both and the edition. `app.yml` builds and
  tests both editions on the simulator (TC-IO-01, TC-IO-02).
- Interface modules (WP-2.1, step 4, ADR-0014): a shell lists its interface
  modules in its build file; the build adds them and generates
  `InstalledInterfaces`. `checkModuleGraph` refuses any other dependency on an
  interface module, and every LoRaWAN stack or radio driver (TC-LB-06). First
  module `node-unconnected`, and `lib/testing` with the first contract suite.
- Dependabot, monthly and grouped, and two issue templates.
- First measurement on the Raspberry Pi 3B (OP-6): the bare window shows its
  first picture after 12 s and takes 112 MB; the first start after booting
  waits 25 s longer, for the desktop portal (TDS-9.3).
- The desktop packages contain class archives of the JVM: on the Raspberry
  Pi 3B the first picture comes after 7 s instead of 12 s.
- `AI-DECLARATION.md`: how far AI is involved in design, implementation,
  testing, documentation, review and deployment, in the format of
  ai-declaration.md, version 0.1.1.
- WP-2.2: the domain model, the ports and the rules in `lib/core`: level and
  colour, gateway locations and registry, choice of the fix, position at the
  reception time, position mode per node, normalisation (TC-RU-01…07, 09;
  TC-PO-01…03, 10, 13).
- WP-2.3: the adapters for The Things Stack v3 (`lib/format-tts`) and
  ChirpStack v4 (`lib/format-chirpstack`), the position a node sends in its
  payload, the checks of the profile fields, masking of secrets, and test
  messages (TC-IN-01…08, TC-PO-11, TC-PO-15, TC-PR-01…03, 13).
- Reception time of ChirpStack messages: when the network server received
  them, no longer the event time, which may be the clock of any gateway.
- Anonymised recordings of real nodes as test messages: 12 of The Things Stack
  (SF7 to SF12) and 10 of ChirpStack v4.
- WP-2.4, first step: the library `lib/map` with projection, tiles in view and
  the renderer for points, lines and gateways, and a program that measures the
  frame rate (`:desktop:mapTrial`). 20 000 points and lines run at 13 to
  20 fps on a Raspberry Pi 3B with an X server that uses shared memory, and
  at 60 fps on a Raspberry Pi 4 with its graphics chip: the own renderer stays
  (ADR-0003)
  (TC-MA-01, TC-MA-02, parts of TC-MA-11, 12, 15 and TC-P-03).
- Map tiles: `lib/net` downloads them, two at a time at most and under the name
  of the app, and `lib/map` keeps them on the disk up to a limit, shows them
  without a network and asks for an old one again only if the server has a
  newer one (TC-MA-03, TC-N-06, the User-Agent of TC-MA-04; TDS-7.2). Tried
  with a tile server of our own, `tools/map-trial/tile-server.py`.
- The map in grey and for the night, made from the same tiles without another
  download, and the name of the source on every map, with its licence page
  (REQ-F-061, TC-MA-04, TC-MA-16; TDS-7.2, 7.3). At night blue and black lines
  have a thin light edge, so that they stay visible (04 §2.1).
- Gateways that lie close together are spread around their place when zoomed in,
  and one symbol with a count otherwise; their ids stand beside them where there
  is room, and a tap on a group zooms in on it (REQ-F-168, 169; TC-MA-12, 13).
- The map shows the own position, with heading and accuracy, and follows it until
  it is dragged away; a re-centre control resumes that. Without an own position
  it follows the newest point (REQ-F-060, F-191; TC-MA-07, 14, 17).
- The map draws only within its own edges.
- The map can be zoomed on the kiosk: with *plus* and *minus*, and with two
  fingers, which the app reads from the touch display itself, because Compose
  for desktop passes on one finger only (REQ-F-060, new TC-KI-14).
- The map glides on after a swipe, and a double tap zooms in (REQ-F-060, new
  TC-MA-18). A provisional point slides to its final place (REQ-F-180; TC-MA-15).
- The map can turn with the direction of travel while it follows the own position,
  with symbols and ids upright; the switch comes with the settings (REQ-F-200,
  TC-MA-19).
- Controls on a phone keep clear of the buttons of the system, also in landscape
  (04 §3, new TC-MA-20); the map trial does so already.
- Tests compare the whole map with approved pictures, by day and by night
  (TC-MA-11).
- WP-2.5: the library `lib/data` keeps measurements, the track, the upload queue
  and the profiles in one database, and the settings and the installation id in
  files (REQ-F-050, F-056, F-182, F-101, C-012). An uplink is stored as a whole or
  not at all, and after a crash a session is closed, its last points settle and
  the queue goes on (REQ-NF-010, FDS-2.5; TC-ST-01, TC-ST-12, TC-UP-04, 14, 25,
  TC-RU-08). A process killed at 100 random moments loses nothing. The settings
  are one text file on every platform, without the library
  `multiplatform-settings` (TDS-5.3).
- WP-2.6: a session from its start to its end, in `lib/core`
  (`SessionController`): it takes the uplinks of one or more network servers,
  places them on the track at their reception time, settles provisional
  positions, keeps nodes with and without a position of their own apart,
  joins or marks copies, and stops within 10 seconds. Diagnostics events are
  kept in the database, the counters in memory. There is no link to a network
  server yet and nothing is uploaded.
- WP-2.7: the connection to The Things Stack and ChirpStack over MQTT, for
  Android and Linux (REQ-F-025, REQ-F-027, REQ-NF-011, REQ-NF-020). It comes back
  by itself after a loss, ends only when the server refuses the login or a topic,
  and never connects without TLS unless the user accepts that. A certificate that
  is not accepted is shown with its subject and issuer; a certificate authority of
  one's own can stand in the profile or, on Linux, in the list of the system. A
  profile can be tried before it is saved, which lists the nodes heard
  (REQ-F-004). There is no screen for it yet.
- WP-2.8: uploads to ttnmapper.org and to a server of the user's own, in the
  format of TTN Mapper or as uplinks of The Things Stack (REQ-F-080…089,
  172…174). A measurement that the server would refuse is not sent
  (REQ-F-089). What cannot be delivered is tried again, more and more slowly,
  for 24 hours in which sending was possible; a server that is not there or
  refuses gets three requests and after that one a day. *Stop* ends the
  uploads, *Wi-Fi only* waits for Wi-Fi or a cable, and switching an upload off
  gives up what waits. There is no screen for it yet, and nothing was uploaded
  to ttnmapper.org.
- WP-2.9: the replay tool for developers, `tools/replay` (REQ-F-140). It records
  the messages of a network server, sends them to a broker again at their own
  pace, and writes a track as the sentences of a GPS receiver; `local` does both
  at once on one computer. It is in no app (REQ-C-015).
- WP-2.10: the foundation of the screens, `lib/ui`: colours for day and night, the
  letters, the project's own icons, texts in English and Dutch, one low bar with
  the four live indicators that folds out for the details, the session bar, the banners one at a time in order of
  importance, the field that hides a key, and the navigation for phone, desktop
  and kiosk (REQ-F-010, 070, 102, 170, 171, 181; REQ-NF-030, 031). On a phone
  nothing lies under the bars, the buttons or the camera, upright or
  sideways. The kiosk has larger letters. *Auto* there turns dark at sunset. The screens themselves
  follow in WP-2.11 and WP-2.12.
- WP-2.11, first step: the module `position-serial` reads a GNSS receiver on a
  serial port, on a shield or on USB, by document 13, and `core` has the fixed
  position (REQ-F-030, REQ-F-032). The port is only read, and locked for
  other programs; a receiver that is unplugged is tried again every 5 s. No
  screen uses it yet.
- WP-2.11, second step: what the desktop application stands on. The
  provisioning file is read as FDS §3.7 says, with the line of every mistake,
  and a mistake in a profile leaves out that profile only (REQ-F-131). Secrets
  go into the keyring of the desktop, or into a file that only the user can
  read (REQ-NF-021). The log rotates and holds no secrets, the files stand
  where Linux expects them, and `--config`, `--kiosk` and `--version` are
  understood. Every setting and field of a profile now says whether it is
  shown always or only with *Show all settings* (REQ-F-197).
- WP-2.11, third step: the desktop application runs. It opens its files, says
  what is missing before the first session, starts and stops a session with
  the active profile and shows the four live indicators; on the kiosk it can
  start by itself. When the system ends it, the session is closed in order, and
  the next start says so once (REQ-F-010, REQ-F-012, REQ-F-013, REQ-NF-010).
  Only one copy runs for each user. The other screens, the map among them,
  still show only their name.
- WP-2.11, fourth step, the map: the running session shows on the map, with its
  points, lines and gateways, the own position and the legend (REQ-F-060…067).
  The sheet *Map layers* switches them and chooses the base map at once; the
  choice and the place of the map survive a restart. The desktop shows the
  last packet, the session and the position beside the map and has keys for
  the map; the kiosk shows four large figures. An application that is ended no longer reads from its closed database.
- WP-2.11, fourth step, the drive view: best RSSI and SNR, gateways, age and number of
  packets in figures as large as the display allows, with the link, the
  position, the session and the uploads in letters of 24 sp and a large *Start* and
  *Stop*, upright and sideways. From sunset to sunrise it is dark on every
  platform, whatever the theme. The duration of a session that ended with an error no
  longer counts on.
- WP-2.11, fourth step, the profiles: a list to add, change, duplicate, delete and
  choose profiles, and a form for The Things Stack and ChirpStack (REQ-F-001…005, 007).
  After an API key is pasted the app asks the server what it is for and fills in the
  application and the tenant (REQ-F-175); the key goes to another server only when the
  user chooses that. *Test connection* shows how far it gets and offers the nodes that
  it hears, each with whose position its points take (REQ-F-176, REQ-F-190). The card on
  the map leads to what is missing for a start.
- WP-2.11, fourth step, transfer of profiles: export to a file and import from one,
  a QR code to show, and a certificate authority from a file (REQ-F-006). The key goes
  along only by choice, after a warning, and never by default. An import shows what it
  holds before it is saved. The kiosk shows the code only. New library: ZXing 3.5.4.
- WP-2.11, fourth step, the settings: every setting has a page, and *Show all settings*
  brings the ones for engineers (REQ-F-197). The user chooses the receiver, its port and
  speed or a fixed position, and sees at once whether it works (REQ-F-030, 034); enters
  a map and a server of their own (REQ-F-061, 069, 086); and switches the uploads on and
  off, with a question when measurements would be given up. The installation id can be
  copied and not reset.
- WP-2.11, fourth step, banners and summary: while mapping, the app tells when the
  connection or the position is gone for 30 s, nothing was heard for 5 minutes, a
  certificate is not accepted, messages cannot be read or uploads are paused, each with
  the button that helps (REQ-F-091). It tells once when a node turns out to send its own
  position, with *Undo*, and when one that should does not (REQ-F-190). After *Stop* a
  summary shows, with *Upload again* for what was not sent (REQ-F-082).
- WP-2.11: the map shows the track of the session as a faint grey line below everything
  else, so that a road without reception can be told from one never driven; *Track* in
  *Map layers* hides it (REQ-F-202, FDS-8.7).
- WP-2.11, fifth step, packages and measuring: the map of the whole application is on the
  screen after about 12 s on a Raspberry Pi 3B and 6.6 s on a Pi 4, instead of 15.0 and
  7.8 s (REQ-NF-001). An uplink shows on the map within 0.4 s on both (REQ-NF-002). Making the packages and testing them loads no tiles from the public
  server any more, and the install test looks for test code in the package (TC-DS-08).
- WP-2.12, seventh step: while GPS searches, the map of a phone can show about where you
  are, from the mobile network and Wi-Fi. It is off by default, because Google or the
  maker of the phone may receive data for it, and it never places a measurement.
- WP-2.12, sixth step: a phone can share a profile or a bug report with another app. That app
  can read this one file only, and the copy it reads is deleted after an hour.
- WP-2.12, fifth step: a phone keeps its screen on while a session runs and the app is in
  front (REQ-F-015). It is on by default and can be switched off under *Display*.
- WP-2.12, fourth step: a phone can give a sound, a vibration or both for every packet,
  also with the screen off (REQ-F-090). Both are off until the user switches them on, and
  keep to the silent mode of the phone.
- WP-2.12, third step: the Android application comes in two variants. `foss` has free
  software only and is the usual one; `play` can also take the position that Google Play
  services make, when the user chooses that (REQ-F-030, REQ-C-003). The settings and the
  privacy page say what it means, and the overview of the settings names the source.
- WP-2.12, second step: the first start leads in four steps to a map on which one press of
  *Start* begins to map: what the app does, what leaves the device (nothing, until the user
  says yes), the key and the node, and the permissions or, on the desktop, the source of the
  position (REQ-F-100, REQ-F-081). Every step but the first two can be skipped, and the steps
  go on where they were after an interruption. On Android a profile can be read from a QR code
  with the camera (REQ-F-006), which is asked for only then.
- WP-2.12, first step: the Android application. It has the screens of the desktop, takes
  its position from the receiver of the phone, and goes on mapping with the screen off,
  with a notification that says how it goes and has *Stop* (REQ-F-011, REQ-F-014). It
  explains the permissions before Android asks, and goes on without what is refused
  (REQ-F-100). Keys are encrypted by the Keystore of Android (REQ-NF-040), and nothing of
  the app goes into a backup or to a new phone (REQ-C-012).
- WP-2.11, fourth step, diagnostics: counters, delays, the state of every upload target
  and of the position source, and the last 500 events with filters; the log level
  (REQ-F-110). *Export bug report* saves a ZIP file without keys and, unless the user
  asks for the last messages, without places (REQ-F-111, REQ-F-112). *Details* of a
  banner and the rows of the indicators lead there.
- WP-2.11, fourth step, About: version, installation id, privacy, source code, the
  libraries with their licences, and the licence of the app with its additional
  permission, all readable without a connection (REQ-F-101, REQ-NF-023).
- A measurement that waits for a new attempt after a failure now counts as *waiting* in
  the line on the uploads of a session. Coordinates on the screen are rounded, no longer cut off.
- `tools/ingress-conformance`: asks the archived ingress API of TTN Mapper, in
  a container on one's own computer, what it answers to the uploads of Things
  Mapper. All golden payloads are accepted, and the
  rules of document 09 are confirmed (TC-UP-15, 2026-12-24).
- The map runs faster on a Raspberry Pi 3B, 28, 14 and 20 fps (panning,
  zooming, panning with uplinks) with real tiles (TDS-7.3).
- The map takes less memory, 155 MB instead of 278 at most on a Raspberry Pi 3B
  with 20 000 points and lines, and less processor time while it rests: a new
  uplink is drawn on top of the finished picture.
- The map shows a quick draft of points and lines while it moves; before, they
  were missing on much of a moving map (TDS-7.3).
- The map trial for a phone (`tools/map-trial`), with the same scene as on the
  Raspberry Pi: 60 fps on a Galaxy S9. The build uses the Android platform 37.2, as Compose 1.13
  requires; the supported Android versions stay the same.
- Power supply and further devices as modules (ADR-0014 D7):
  `design/12-power-status.md`, the contract with the power service of a UPS,
  for REQ-F-192 after release 1.1.
- The messages of the node interface as a JSON schema and its example lines
  as a file; the socket of a node program has a folder of its own,
  `/run/things-mapper-node/` (document 11).
- Node interface version 0.2 after the maintainer's review (document 11):
  the content of uplinks and downlinks with the state of the radio, the
  payload composed by the mapper, set-up of a node through the mapper, a
  switch per radio for the duty cycle limit, and ADR by the way of measuring
  (REQ-F-193…196, ADR-0015 D11 to D13).
- Two levels of detail in the settings, with the switch *Show all settings*
  (REQ-F-197); the help sheet says to switch ADR off on a node that moves
  (FDS-1.7).
- Powers are shown, kept and passed on in dBm as the gateway or the node's
  radio reports them; antenna gain and cable loss are up to the engineer
  (REQ-F-198, document 11).
- Day and night on every platform: on the kiosk the theme changes at sunset
  and sunrise, also without a network, or by setting (REQ-NF-031, FDS-12.3).
- The kiosk may dim its display at night, off by default, after release 1.1
  (REQ-F-199, FDS-15.5).
- Drawings of the pages of the settings and of the sheet *Position*, which
  opens from the GNSS chip and says whether the position is good and what
  helps (`design/gui/phone-screens-4.svg`).
- The map may turn with the direction of travel, on a phone and in the car,
  off by default (REQ-F-200, FDS-8.4).
- Node interface version 0.3: the app can name the channel of an uplink and,
  after release 1.0, test the channels of a gateway one by one; the channels
  come from the node, because the network can change them (REQ-F-201,
  ADR-0015 D14, document 11 §5.13). A LoStik refuses the choice once the
  network has asked for repeats (document 11 §11).
- `design/13-gnss-receiver.md`, the contract with a GNSS receiver on a
  serial port: the sentences the mapper reads, one reader for each receiver,
  and height above mean sea level on every platform (FDS-4.1); GeoJSON gives
  the height as a property (FDS §3.6).
- How the app ends when the system asks for it, as when a UPS shuts the
  Raspberry Pi down (FDS-2.5, document 12).

**Changed**
- The Raspberry Pi 3B is the primary target of the kiosk (maintainer,
  2026-12-23), with values of its own: start in 12 s, 15 fps while panning and
  10 fps while zooming (REQ-NF-001, REQ-NF-003; OP-6 decided). The
  X server of the kiosk uses shared memory, which doubles its frame rate
  (TDS-7.3, 9.3).
- The Touch Display 2 (720×1280) is no longer supported: SCR-31 and the key
  `orientation` of the provisioning file are withdrawn.
- Consistency review of the nodes-of-an-application and proxy changes
  (2026-12-22):
  - Three connections closed without an answer end a session only while the
    proxy has not answered in it; after that the app keeps retrying with a
    warning, because a restarting proxy looks the same as a refused stream
    code (REQ-F-025, REQ-NF-011, FDS-3.6, §5.2, §6, TC-IN-19).
  - The app waits 45 s for the proxy, which holds a request for 30 s
    (TDS-6.2, TC-IN-17).
  - `UplinkAdapter.deviceOf` reads the device from the topic or, for a proxy
    item, from the payload (TDS-4.4).
  - TC-PR-17 and the banner for unselected devices move to WP-2.13 and
    M2.4; the banner appears once per session.
  - Stream codes are masked in logs and bug reports (FDS-13.2, TDS-10.2).
  - The proxy appears in 02 §3 and §4.1, FDS §2.1 and the TDS layer diagram.
  - ADR-0013 follows PX-ADR-0002 (a web server in front ends TLS), and its
    open questions are settled; WP-4.6 notes that the proxy is on hold.
- ADR-0013: the proxy repository is licensed under AGPL-3.0-only and its
  identifiers carry the prefix `PX-` (maintainer, 2026-12-22; settles open
  question 4).
- The proxy repository exists (maintainer, 2026-12-22):
  [`pe1mew/Things-Mapper-proxy`](https://github.com/pe1mew/Things-Mapper-proxy); ADR-0013 D9 and its
  consequences, the document list and the memory name it.
- ADR-0013 accepted (maintainer, 2026-12-22; closes OP-15): the Things
  Mapper proxy, self-hosted in its own repository, is the one server-side
  component (02 §4.2). New REQ-F-184 proxy profile and REQ-F-185 catch-up
  through the proxy (phase 4); FDS-1.8 and FDS-3.6, §3.1 and §3.7;
  SCR-07/08; TDS `proxy-client` (TDS-3.26) and the proxy sources;
  TC-PR-18, TC-IN-17…19; WP-4.6, which starts when the proxy repository
  has released its contract version 1 and writes doc 10. Open question 1
  is settled by D5 (long polling); questions 2–6 go to the proxy
  repository.
- ADR-0013 (2026-12-22, still *Proposed*): as a security measure, every
  message the proxy receives without an allowed stream code — a post from
  a network server or a request from an app — is dropped silently: the
  proxy closes the connection without any answer, because any answer is
  information; its body is not read and nothing is stored. The sender
  sees a delivery that failed without an answer, the sign that the proxy
  or the integration does not work as intended; the proxy counts such
  messages (D2, D4, D5).
- Nodes of an application (maintainer, 2026-12-21): new REQ-F-183. The app
  cannot limit which devices an application holds, so it shows which
  devices it hears and maps, with their uplinks, and explains how to set
  up an application for mapping: the nodes that travel with the phone in
  an application of their own, each within duty cycle and fair use;
  several such nodes add measurements and resolution. FDS-1.7 (help
  sheet, one-time banner), FDS-9.2 and SCR-04 (*Devices*), SCR-08, TDS
  `DevicesHeard` and table `device_heard`, TC-PR-17, WP-2.12 and WP-2.13,
  ADR-0013 D5.
- ADR-0013 (2026-12-21, still *Proposed*): the proxy is transparent, with
  the least admin work for its operator (maintainer). The network server's
  integration sends a stream code in the header `Things-Mapper-Stream`, and
  the app names the stream it wants with the same code. The filter is on the
  full stream code: an allow list and a deny list as in
  `lorawan-multiplexer-converter`, but closed by default — everything is
  dropped silently until the operator enters a stream code. This replaces
  the integration secret and the pairing of mappers with tokens (former D4);
  per-mapper read keys were weighed and are not proposed (open question 6).
  The proxy reads nothing from the uplinks: the app receives the whole
  stream and keeps its profile's devices itself, as on MQTT (REQ-F-005).
  Stream codes generated by the proxy, with a QR code for the app, are a
  *maybe* for the proxy's FDS. New section *Long polling over time* with a
  timeline of requests, uplinks and a catch-up.
- `scripts/check-docs.py` checks only the Markdown files git would commit
  (tracked, or untracked and not ignored), so local folders such as
  `scratch/`, `secrets/` or a clone excluded in `.git/info/exclude` no
  longer break it; without git it walks the tree as before.
- Live view, after review (2026-12-20): a position is interpolated only
  between fixes at most 2 s apart, so no point is placed across a tunnel
  or other GNSS gap (REQ-F-179, FDS-4.3); The Things Stack's
  `uplink_message.received_at` cited from its source; the session track
  may be included in the GeoJSON export (REQ-F-052, REQ-F-182, FDS §3.6).
- ADR-0013 revised again (2026-12-20, still *Proposed*): the proxy shall
  be simple and self-contained; delivery to the app over HTTPS with long
  polling (one port, one protocol, one store; catch-up by cursor), MQTT
  optional and not in the first version. New section comparing HTTPS and
  MQTT.
- ADR-0013 revised (2026-12-20, still *Proposed*): the proxy delivers to
  the app from its own, built-in MQTT server (P6), so the app reuses its
  MQTT link, parsers and the profile code of REQ-F-006 and the operator
  runs no extra component; publishing to any external MQTT broker (P5) is
  recorded as an option and an open question, and Server-Sent Events (P3)
  are no longer proposed.
- ADR-0012 and 02 §4.2 no longer cite ADR-0008 D6 for excluding a server:
  D6 excludes only commercial services; the exclusion rests on the scope.
- ADR-0011 accepted (2026-12-20), OP-13 closed: new REQ-F-175 (a The
  Things Stack profile links with the cluster and the pasted key; the app
  asks `auth_info` for the application and checks the right to read
  traffic) and REQ-F-176 (paste helper for `{application}@{tenant}`; the
  connection test offers the devices it heard); REQ-F-006 lets a profile
  file or QR code carry the key by explicit choice, after a warning.
  FDS-1.2, 1.4, 1.5 and §3.7, SCR-07/08, `TtsKeyLookup` and
  `ProfileFieldSpec` (05), TC-PR-14…16 (TC-PR-08 withdrawn), WP-2.11 and
  WP-2.12 follow.
- ADR-0011 revised (2026-12-20, still *Proposed*): D1 now links with the
  pasted key alone. The Things Stack's `auth_info` tells which application
  the key belongs to and which rights it has, so the app fills the rest; no
  OAuth client is needed, as with the maintainer's Balena gateways. Paste
  helpers stay as the fallback. Signing in as The Things Stack's CLI
  (client `cli`, code pasted from its code page) is considered and
  rejected (O7). OP-13, the ADR index and memory follow.
- Access refused pauses an upload target (2026-12-20): HTTP 401 and 403
  count towards the pause of REQ-F-172 like a missing endpoint, instead of
  rejecting every measurement one by one. The notice asks to check the URL,
  the authorisation and the headers and offers *Edit endpoint* for the
  custom endpoint; saving a change to the target ends the pause. FDS-10.2,
  §5.3 and §6, the `paused` chip (04), `UploadWorker`, TC-UP-21, WP-2.8 and
  doc 09 obligation 5 follow.
- Upload success rule (2026-12-20): new REQ-F-174. Which answer counts as
  success now depends on the target: ttnmapper.org needs a 2xx with its JSON
  and `success:true`; the custom endpoint any 2xx that is not a web page
  (JSON with `success:false` is rejected). Every other 2xx and every 3xx is
  an *unexpected answer* — redirects are not followed — that is retried and
  counts towards the pause of REQ-F-172, so a catch-all web server can
  neither swallow measurements nor reject them. FDS-10.2 (table), FDS-10.4,
  §5.3 and §6, the `paused` chip (04), `UploadWorker`, TC-UP-20, WP-2.8 and
  doc 09 §8 and obligation 5 follow; REQ-F-172 counts unexpected answers.
- README follows ADR-0012 (2026-12-20): a standalone survey tool, a new
  *Objectives* section with the release plan (1.0 Android Free, 1.1 kiosk
  and supported desktop, 1.2 Android Auto and editions, iOS in phase 4),
  first release per target, roadmap and the timing of editions and
  support; the status note's cut-off sentence about the rename is
  completed; the Mac and iPhone for the iOS app are ready.
- Apple investment made (2026-12-20): a MacBook Air with Apple silicon
  (€500) and an iPhone XR (€200), both bought second-hand, and enrolment in
  the Apple Developer Program. OP-11 settled; doc 08 I-11…I-13, subtotals,
  break-even and R-1 (from 2026-12-20); 07 phase 4, WP-4.1, R-14, R-15 and budget; 06 LAB-Mac;
  TDS-R-13; a note in ADR-0010. The XR runs iOS 18 at most, so newer iOS
  versions are tested in the simulator.
- Endpoint not found (2026-12-20): new REQ-F-172. An upload target that
  answers three requests in a row with `404`, `405` or `410` is paused
  instead of rejecting every measurement: no further requests, nothing
  rejected or expired, one notice, a probe when a session starts and at most
  once a day, and *retry now*. FDS-10.2, §5.3 and §6, the Upload chip
  (`paused`, 04), `UploadWorker` and TDS-R-15, TC-UP-17, WP-2.8, R-16 and
  doc 09 obligation 5 follow. OP-1 records the verified upload formats of
  the alternatives: both take only webhooks from The Things Stack with the
  position reported by the device, and neither accepts phone uploads.
- Risk that ttnmapper.org closes (2026-12-20): its maintainer asked on The
  Things Network forum whether to shut it down and looks for a successor
  and funding; on 2026-12-20 the heatmap did not show and the upload
  endpoint answered `404`. OP-1 records it with the community alternatives
  (LoRa NextGEN Mapper, a copy at `ttn-mapper.org`; neither is known to
  accept phone uploads); new risks R-16 (07) and TDS-R-15; REQ-F-085 names
  the custom endpoint as the target independent of ttnmapper.org; doc 09
  §11 follows.
- Upload contract re-pinned (2026-12-20): doc 09 now follows
  `ttnmapper/ttnmapper-services` `27fd73d`, the new home of the archived
  ingress API. Compared with ingress-api `4e93ff6`: `/android/v4` handles
  what Things Mapper sends unchanged; the legacy members `network_type` and
  `network_address` are parsed again, and a reception has a new member
  `name`. TC-UP-15 keeps building the MIT-licensed `ingress-api`, because
  `ttnmapper-services` states no licence for the repository as a whole;
  FDS §3.4, TDS-4.5, TDS-R-5 and `license.md` follow, and doc 09 §13 asks
  where the endpoint is served and under which licence.
- Hands-on evaluation of the original app's GUI (2026-12-20): TTN Mapper
  2024.10.25 used on a phone with a node on The Things Network, first run
  included. New §9 in `design/01-evaluation.md` with method, navigation
  map, screens, earlier findings confirmed on the device and new findings
  EVAL-33…42 — among them a `404` from the upload endpoint on the test
  day, an API key field that the keyboard alters unnoticed, and gateway
  markers that hide the measurements. Following the maintainer's verdicts:
  - New REQ-F-168/169: compact, distinct and functional gateway markers;
    FDS-8.1 draws them below the points; GUI-OP-8 settles the symbol.
  - New REQ-F-170/171: secret fields hidden by default with an eye icon,
    untouched by the keyboard, the form of a The Things Stack API key
    checked before saving.
  - New OP-13: linking without a typed key — The Things Stack's account
    server (OAuth in the system browser) and an import that carries the
    secret are to be evaluated. OP-1 adds the endpoint's `404`.
  - FDS-2.1 the start continues after the permission flow, FDS-2.3 the
    notification is posted only on change, FDS-7.1 file names without
    colons, FDS-8.4 the first fix zooms in; TDS `MarkerLayer` and
    `SecretField`, test cases TC-PR-11…13, TC-SE-08/09, TC-ST-11,
    TC-MA-12…14, WP-2.4/2.10/2.12/2.13 and doc 09 §1 (the ingress API
    moved to `ttnmapper-services`) follow.
  - `secrets/` is git-ignored for local test credentials.
- Resource economy as a design principle (2026-12-20): resources on the
  path are not unlimited, so data that cannot serve its purpose is held back
  by default; only a switch the user deliberately turns on, after a brief
  warning, overrides this for one target. New REQ-NF-007 and a third FDS
  principle. The custom endpoint gets that switch, *Send measurements that
  fail the upload check* (default off); ttnmapper.org gets none, because
  the server rejects such measurements anyway. TGT-03, TC-UP-02, TC-F-02
  and the field protocol compare only the measurements Things Mapper
  uploads and allow `userid` to differ (REQ-C-012). Switching the override
  off withholds the failing items still queued; on desktop and Raspberry Pi
  the provisioning file may set it (`[upload.custom]`
  `send_failing_check`), and Settings and the diagnostics then show the
  warning; a refused secret file leaves that endpoint off; the outbox
  keeps the check verdict in a column of its own (`check_result`), so it
  survives a send.
- On-device upload check (2026-12-20): before a measurement is queued for
  ttnmapper.org or the custom endpoint it is checked against the ingress API's validation rules
  of doc 09 §6 (satellites, accuracy over 15 m, HDOP, implausible
  position), except for experiments. A failing measurement is stored,
  drawn and exported but not sent; its upload state is *withheld* with the
  reason, it is not an error and is never retried, so the Upload indicator
  only reports real problems and the server receives no requests that are
  certain to fail. New REQ-F-089, FDS-10.5, TDS `IngressCheck`, test case
  TC-UP-16; REQ-NF-010, REQ-NF-050, TGT-02, TC-UP-11/15, TC-F-01, WP-2.8
  and doc 09 obligation 9 follow. REQ-F-034 and FDS-4.4 no longer call
  10 m ttnmapper.org's threshold: it is the FAQ guideline, the server
  rejects above 15 m.
- Interface contract for ttnmapper.org `POST /android/v4` written down
  (2026-12-19): new `design/09-ttnmapper-v4-contract.md`, reconstructed
  from the ingress API (commit `4e93ff6`) and TTN Mapper v3, because the
  endpoint has no published specification. It covers members and server
  types, the server's validation rules and messages, responses, network
  ids and Things Mapper's obligations. FDS §3.4 refers to it; OP-2 carries
  the proposal `NS_CHIRP://{network name}` for ChirpStack v4; new
  conformance test TC-UP-15 against the ingress API; TDS-R-5 and WP-2.8
  updated.
- Permission of TTN Mapper's author recorded (2026-12-19): at The Things
  Conference 2026 (22–23 September) JP Meijers permitted the rebuild and the
  reuse of everything from the original app, on one mandatory condition —
  a unique id per installation so that each installation's data can be
  filtered out on ttnmapper.org.
  - `license.md`, ADR-0001 and ADR-0007 D5 record the permission. Whether it
    also covers the additional permission for reused upstream code is open
    point OP-12; until it is answered the clean-implementation rule
    REQ-C-009 stays. OP-1 is partly settled.
  - New REQ-C-012 and FDS §3.8 *Installation id*: random UUID v4 created
    once per installation before first use, sent as `userid`, stored per
    session, never copied (backups, device-to-device transfer, profile
    files, provisioning files, Free → Paid import, cloned Pi images) and
    not resettable. REQ-F-087 (no reset) and REQ-F-158 (id not imported)
    changed.
  - TDS-5.5 installation id store per platform, `session.installation_id`,
    TDS-R-14; GUI SCR-09 without reset; test cases TC-UP-09 (changed),
    TC-UP-12…14, TC-RU-08; work packages updated.
  - Evaluation EVAL-32: how the original creates and sends the id, and its
    first-run defect that stores the default experiment name as
    `experiment_`.
- Linux design fixes (2026-10-25):
  - Desktop and Raspberry Pi `.deb` packages are built in a `debian:12`
    container, so their dependency names also resolve on Raspberry Pi OS
    Bookworm. Before, the arm64 package was built on Ubuntu 24.04 and would
    have required `libasound2t64`. Install tests TC-PK-01/02 run on every
    supported release (REQ-C-008, TDS-9.3, TDS-11).
  - The kiosk's systemd user unit is started by the graphical session, so
    it has the display environment (FDS-15.3, TDS-9.3, TC-KI-08).
  - Secret files must be owned by the user the application runs as and
    must not be accessible to group or others; relative paths resolve
    against the provisioning file (FDS §3.7, TDS-5.4).
  - Exactly one provisioning file is read, chosen in this order:
    `--config`, then the user file, then `/etc` (FDS §3.7, TC-KI-09).
  - JVM settings are stored in `settings.properties` with atomic writes
    instead of `java.util.prefs` (TDS-5.3, TC-SO-06).
- Package root `nl.pe1mew.thingsmapper` and the Paid edition's id
  `nl.pe1mew.thingsmapper.paid` (Android application id and iOS bundle id)
  confirmed (TDS-OP-1 and TDS-OP-4 closed).
- Prices: Paid edition €6 once, yearly supporter €5, tips €2 / €5 / €10; the Free edition starts with a start
  screen offering the Paid edition (REQ-F-157 adjusted, REQ-F-162).
- Decisions of 2026-10-24: the sponsor catalogue is the only ad source
  (no ad SDK, no consent step — REQ-F-155 and TC-ED-07 withdrawn);
  licence route L-A — clean implementation of `app/` plus a GPLv3
  section 7 additional permission for store/platform vendor libraries
  (never advertising or analytics libraries) and app-store distribution,
  now in `license.md`.
- Android Auto is part of the Paid edition only (ADR-0004 amended);
  ADR-0001 amended: GPL-3.0-only stays, an additional permission for ad
  libraries and app stores is pending (OP-8); rule "no upstream code in
  `app/`" added (REQ-C-009).
- Project renamed from **Chirp Mapper** to **Things Mapper** (2026-10-24):
  repository moved to `pe1mew/Things-Mapper` (GitHub redirects the old
  name); all identifiers follow the new name (`thingsmapper` package and
  binary names, `ThingsMapper/<version>` user agent,
  `nl.pe1mew.thingsmapper` package root, `thingsmapper_profile` JSON key,
  `/etc/thingsmapper/` paths).
- Licence set to GNU GPL v3.0 (`GPL-3.0-only`), inherited from the original
  TTN Mapper Android app of which this project is a derived work (was MIT in
  the copied scaffold).
- Android is developed on the same Mac as iOS (maintainer, 2026-12-22):
  the toolchain in TDS-9.7 and `app/ios/README.md` names the Android SDK
  for that case.
- GUI design (04, revision 0.20): the phone, desktop, kiosk and car drawings
  are redone to match the text, and the new sheet `gui/map-symbols.svg` settles the looks of
  gateways and live points (GUI-OP-8, GUI-OP-9; maintainer, 2026-12-22). Points are opaque, the
  count of a gateway group sits in a badge, the phone's chips take two
  rows, the desktop's Stop control stays visible on every tab, the kiosk's
  gear is large enough for a finger, and the Stop control has readable
  colours by day and by night.
- Onboarding elaborated (FDS-12.1, 04 §6, revision 0.21, with the drawings
  `gui/onboarding.svg`): four steps, the permissions last; every answer to a
  permission dialog has a way on; a refused notification permission no
  longer prevents the start; a node that is not heard within a minute is not
  an error, and a profile can be kept without a node. New drawings
  `gui/phone-screens-2.svg` of the sessions, profiles, settings, diagnostics
  and gateway screens. New TC-SO-07, TC-SO-08, TC-PR-19 and GUI-OP-10.
- The screens say *node* for the LoRaWAN device, never *device* (GUI-OP-10,
  04 §9; maintainer, 2026-12-22): texts of the profile editor, the
  statistics, the help sheet and the banner, and the phone drawings.
  Identifiers and file formats are unchanged.
- ADR-0015 a node controlled from the app (*Accepted*, 2026-12-22): it will
  record the uplinks the network did not hear, and the downlinks. New
  REQ-F-186…189 (*Could*, after release 1.0), OP-17 and WP-4.7; WP-4.5 waits
  for its trial.
- REQ-F-183 and the help sheet of FDS-1.7 explain that the fair use policy
  belongs to The Things Network: on a network server of one's own only the
  region's radio rules apply, such as the duty cycle in EU868.
- The last two screens of release 1.0 without a drawing: the *Map layers*
  sheet and the About page, both in `gui/phone-screens-3.svg` and specified
  in 04. The map says so while the points are switched off. The points of
  earlier sessions are smaller with a grey outline, and the standard map
  turns dark with the app's night theme (GUI-OP-11 and GUI-OP-12, settled by
  the maintainer 2026-12-22). New TC-SO-09 and TC-MA-16.
- Upload is the only connection to ttnmapper.org (maintainer, 2026-12-22;
  ADR-0012 D5, new REQ-C-014). The coverage overlay is dropped: REQ-F-062,
  A-2, FDS-8.3 and TC-MA-05 are withdrawn, and the drawings no longer show
  it. The app is prepared for the end of the service: a target that does not
  answer at all is tried with one item at a time and paused after 24 h
  (REQ-F-172, FDS-10.2), and a release can leave the target out (FDS-10.1).
  New TC-UP-22…24.
- The custom endpoint is part of release 1.0 (maintainer, 2026-12-22; upload
  gate, 07 §3), so that uploading does not depend on ttnmapper.org.
- Two position modes per node, by what the node can do (maintainer,
  2026-12-22; REQ-F-190, FDS-4.6): a node without GPS takes the app's
  position; a node with GPS brings its own in the decoded payload (FDS
  §3.2.3), and the app's position is not used for it, also not as a
  substitute. With only such nodes the app needs no location permission
  (REQ-F-191). New drawing `gui/node-position.svg`, FIX-POS, TC-PO-15…17,
  TC-PR-20, TC-SE-10, TC-MA-17, TC-F-09 and TDS-R-19.
- Design review of documents 01–07 (2026-12-22,
  [`design/reviews/2026-12-22-design-review.md`](design/reviews/2026-12-22-design-review.md)):
  55 findings, all decided by the maintainer and worked into 01–09, the
  drawings and the decision records. It meets entry criterion 1 for phase 2
  (07 §8). The main changes:
  - *Stop* is a stop: it ends uploading and clears the queue; the measurements
    stay on the device, and *Upload again* sends those of a stopped session
    when the user asks for it. After a crash the waiting uploads are still
    sent, also the one that was under way (REQ-F-010, REQ-F-082, new FDS-2.5,
    ADR-0005).
  - Switching an upload off, or withdrawing consent, reaches every item that
    still waits, after a question that names their number (FDS-10.1).
  - Two upload targets, ttnmapper.org and the custom endpoint, each with its
    own switch per profile, queue and status; *Wi-Fi only* looks at the kind
    of connection, not at whether it is metered (REQ-F-086, REQ-F-088).
  - The app holds no demo or replay data (new REQ-C-015; REQ-F-141 and
    TC-RT-03 withdrawn). The replay tool stays a separate tool for developers.
  - ChirpStack data can be uploaded: the profile has a *network name*, used as
    `NS_CHIRP://{network name}` (OP-2 settled, 09 §10). The oral approval of
    uploading is enough; nothing waits for a written confirmation (OP-1).
  - A node's position mode is set only by an uplink with a decoded payload,
    and the app corrects a mode it chose itself (FDS-4.6). An uplink whose
    metadata names no gateway is valid (REQ-F-044).
  - Every session state has a way out, an interrupted session is closed at the
    next start, and a kiosk starts a new one; a kiosk tries again 10 minutes
    after an error (FDS-2.4, FDS-2.5, §5.1).
  - The kiosk has *Sessions*, *Exit* and *Shut down* in its settings sheet,
    its own touch keyboard, and links as QR codes (REQ-F-130, REQ-F-134).
  - A form for the position source with a live status and a fixed position
    (FDS-4.1); a thin bar with the session's state on every screen; one banner
    at a time in a fixed order; *Delete all data* (new FDS-6.4).
  - No request to any server just to find out whether there is a network
    (TDS-6.3); whole API keys and all secrets of the custom endpoint are
    masked, also in stored error texts (TDS-10.2).
  - SQL within SQLite 3.18 for Android 8, one writer for the whole app, the
    missing state in the schema (TDS-2.3, TDS-5.1); a port for upload targets
    (TDS-4.2).
  - Desktop parity with TTN Mapper moves to release 1.1 (TGT-01). Every test
    case and every *Must* requirement has a work package; new TC-PR-21…23,
    TC-SE-11…13, TC-PO-18, TC-RU-09, TC-ST-12, TC-IS-07, TC-UP-25…29,
    TC-SO-10, TC-DS-08, TC-CA-07 and TC-KI-10. The field test stops the upload
    server instead of using airplane mode (06 §7).
  - The rule "no upstream code" names `lib/` beside `app/` in `license.md`,
    `contributing.md`, REQ-C-009 and ADR-0007. The licence itself is
    unchanged.
- A session can be started from the car while the phone is locked
  (maintainer, 2026-12-22; REQ-F-120, FDS-14.2, TC-CA-07); WP-3.3 proves it
  first.
- GitHub: a ruleset protects `main` against force pushes and deletion, and
  Dependabot alerts and security updates are on (entry criterion 5 of 07 §8,
  2026-12-22).
- Test accounts and hardware are available (maintainer, 2026-12-22): entry
  criteria 4 and 7 of 07 §8 are met. Daily tests run on two phones with
  Android 10, acceptance on a Galaxy S23 (test plan §4, new risk R-17). The
  investments still to make shrink to an optional bench supply (08 §2,
  README).
- The map must reach 15 frames per second on the Raspberry Pi 4 on both
  displays, 800×480 and 720×1280, not only on the smaller one; the map
  renderer spike measures both (REQ-NF-003, TGT-04, TC-P-03, WP-2.4,
  ADR-0003).
- Foundation principle: the mapper is independent of the node, its LoRaWAN
  stack and its radio (maintainer, 2026-12-22; ADR-0016, REQ-NF-048). A node
  that travels along without a connection stays the base case; a connected
  node is reached through one node interface, also a radio on the Raspberry
  Pi, which a program of its own drives. The module `node-rfm95` (TDS-3.21)
  is withdrawn; `node-link` and `node-socket` (TDS-3.27, 3.28) and TC-LB-08
  are new. The form of the interface is in document 11.
- The Raspberry Pi 3B (1 GB) is a supported kiosk (maintainer, 2026-12-22;
  REQ-P-004). The application may use 400 MB there (REQ-NF-004); its start
  time and frame rate are set after measuring in WP-2.1 and WP-2.4 (OP-6,
  R-18).
- Position sources are modules like the other interfaces (ADR-0014 D6): the
  phone's own GPS, and on the desktop and the Raspberry Pi a receiver on a
  shield or on USB, both read as a serial port. gpsd is dropped, and
  TC-PO-05 with it; new are TDS-3.29…3.31 and TC-PO-19.
- The replay tool stands outside the data collection applications, in
  `tools/replay/` instead of `app/` (ADR-0009).

**Fixed**
- While the application cannot be seen, it no longer draws the map nor asks for the
  position without a session (REQ-NF-007).
- The install test of the packages expects 85 % of the classes from the class archive, not
  90 %, since the archive leaves out those of the network.
- REQ-NF-021 and the threat table of TDS-10.4 still said that secrets are
  never exported and that key-like strings in a QR code are refused; both
  now follow ADR-0011 D3 (*Include key*).
- Three table rows that broke on GitHub, where an unescaped `|` inside a
  code span split the cell: EVAL-17 (01), REQ-F-042 (02) and the Android
  Auto manifest row of TDS-9.2 (05). The pipes are now escaped as `\|`;
  the content is unchanged.
