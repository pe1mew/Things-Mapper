# Memory index — Things Mapper

Reached from `AGENTS.md`. Shared through git by everyone who works on the
project; personal notes belong in your own agent's private memory, not here.
Topic files are read when their trigger applies. When this index and a
topic file disagree about current state, this index wins — then fix the
topic file.

| File | When to load | Key insight |
|---|---|---|
| `memory/ttnmapper-upstream.md` | Upload behaviour, licence, anything involving ttnmapper.org or the original app | Oral permission with one condition, which is enough; clean-implementation rule still holds; the server contract is reconstructed and pinned; the endpoint answered `404` on 2026-12-20 |
| `memory/gotcha-log.md` | Something behaves strangely, a merge conflicts, a check fails | Problem → Root cause → Fix, newest first |

## Current state (2026-12-22)

- Phase 1 (design) has reached its goal: the entry criteria for phase 2 are
  all met. **The next step is WP-2.1 on the MacBook** (below), and no
  decision has to be taken before it. No application code yet in this
  repository; `lib/` and `app/` hold READMEs only. The design documents are
  still marked *Draft*; the design review of 01–07 is done and worked in
  (below). `scripts/check-docs.py` passes. It checks only the Markdown files
  git would commit, so folders git ignores (`scratch/`, `secrets/`, a clone
  excluded in `.git/info/exclude`) are skipped; without git it walks the
  tree.
- Settled 2026-12-19…22:
  - The original author's permission and its one condition, a unique
    installation id per installed copy (REQ-C-012, FDS §3.8, TDS-5.5).
  - The `/android/v4` contract, written down and pinned to
    `ttnmapper-services` `27fd73d`, imported from ingress-api `4e93ff6`
    (doc 09).
  - The on-device upload check: a measurement the server would reject is
    stored but *withheld*, never sent (REQ-F-089, FDS-10.5, TC-UP-16).
  - The resource-economy principle (REQ-NF-007): data that cannot serve its
    purpose is not sent. The only override is a deliberate per-target
    switch with a brief warning. The custom endpoint has one, *Send
    measurements that fail the upload check* (default off; the desktop/Pi
    provisioning file may set it). ttnmapper.org has none, because the
    server rejects such data anyway.
  - Shared libraries (ADR-0009), the iOS setup (ADR-0010), the Paid
    application id `nl.pe1mew.thingsmapper.paid` (TDS-OP-4 closed).
  - Agent context: `AGENTS.md`, this folder, `scripts/check-docs.py` in CI.
  - The GUI of TTN Mapper 2024.10.25 evaluated hands-on on a phone
    (01 §9, EVAL-33…42). From the maintainer's verdicts: compact gateway
    markers below the points (REQ-F-168/169, a diamond, GUI-OP-8) and
    secret fields hidden by default with an eye icon, untouched by the
    keyboard (REQ-F-170/171).
  - **ADR-0012 (Accepted 2026-12-20): a standalone survey tool.** Uploads
    are optional and nothing waits for ttnmapper.org or any operator.
    Release 1.0 = Free build on Android, no money features, at M2.4
    (WP-2.18); 1.1 = kiosk and supported desktop/Pi (M3.1); 1.2 = Android
    Auto, Paid edition, ADR-0007/0008 features (M3.2); M3.3 withdrawn.
    The custom endpoint gains The Things Stack uplink format with the phone
    position (REQ-F-173, FDS-10.6); no third-party presets without the
    operator's agreement (REQ-C-013, OP-14). **Upload gate**
    (07 §3): the custom endpoint is built for release 1.0 (maintainer
    2026-12-22); ttnmapper.org stays *open* until its endpoint answers.
  - **Upload is the only connection to ttnmapper.org** (maintainer
    2026-12-22, ADR-0012 D5, REQ-C-014). The app is a data collection tool:
    no coverage overlay (REQ-F-062 withdrawn) and no other data from that
    service. Nothing may depend on it, because it may end; a release can
    leave its upload target out (FDS-10.1). Do not propose features that
    read from it.
  - How upload answers are handled (FDS-10.2): a success rule per target
    (REQ-F-174) — ttnmapper.org needs a 2xx with its JSON and
    `success:true`, the custom endpoint any 2xx that is not a web page.
    Redirects are not followed. Three answers in a row of *endpoint not
    found* (404/405/410), *access refused* (401/403) or *unexpected answer*
    (any other 2xx, every 3xx) pause the target instead of rejecting each
    measurement (REQ-F-172); probes, *retry now* or a changed target end
    the pause. Lesson behind it: a catch-all server answers 200 for any
    path (gotcha log). A target that does not answer at all is tried with
    its oldest item only and paused after 24 h (2026-12-22).
  - OP-13, linking without a typed key: ADR-0011 accepted. A The Things
    Stack profile links with the cluster and the pasted API key alone —
    `auth_info` names the application and checks the right to read
    traffic (REQ-F-175), as with the maintainer's Balena gateways, no
    OAuth client needed; paste helper and *Nodes heard* (REQ-F-176);
    profile file or QR code may carry the key by explicit choice
    (REQ-F-006). Sign-in as The Things Stack's CLI rejected; *Sign in
    with The Things Network* deferred, off the critical path.
  - OP-11, the Apple investment: a MacBook Air (Apple silicon) and an
    iPhone XR, both second-hand (€700), and an Apple Developer Program
    membership. The XR runs iOS 18 at most, newer iOS in the simulator.
    iOS stays in phase 4; the yearly membership fee (R-1) runs from now.
  - The live view as a use case (the RF engineer, maintainer
    2026-12-20): every uplink is placed at its reception time on the
    session's track, not where the phone is when the message arrives
    (REQ-F-179…182, FDS-4.3/4.5/8.6). TTN Mapper v3 takes the position on
    arrival (`AppAggregate.kt` lines 327–333), so TGT-03 now lets the
    position differ. Interpolation only between fixes at most 2 s apart,
    else the nearest fix. Points still appear at once (provisional for at
    most 2 s); late points (after a gap) have a dashed outline and the
    delivery delay is shown (REQ-F-180/181). The track leaves the device
    only in a GeoJSON export that includes it. Looks:
    `design/gui/map-symbols.svg` (GUI-OP-9 settled 2026-12-22); risk: a
    wrong network-server clock (TDS-R-18).
  - Onboarding (2026-12-22, FDS-12.1, 04 §6, `design/gui/onboarding.svg`):
    four steps, permissions last; a refused notification permission does not
    prevent the start; a profile is kept as soon as its key is accepted,
    also without a node (*incomplete*).
  - The screens (04, `design/gui/`): every release 1.0 screen has a drawing,
    the *Map layers* sheet and About since 2026-12-22
    (`phone-screens-3.svg`). Settled with them: points of earlier sessions
    are smaller with a grey outline (GUI-OP-11); the *Standard* map turns
    dark with the app's dark theme (GUI-OP-12). Screens say *node*, never
    *device*; identifiers and documents keep *device* (GUI-OP-10, 04 §9).
    The drawings of release 1.2 (`free-edition-ads.svg`,
    `support-and-costs.svg`) still have the old look; nothing before 1.2
    needs them.
  - **Two position modes per node** (maintainer 2026-12-22, REQ-F-190/191,
    FDS-4.6): a node without GPS takes the app's position; a node with GPS
    sends its own in the decoded payload (FDS §3.2.3) and the app's position
    is never used for it, not even when a message has none. The first uplink
    with a decoded payload sets the mode; the app corrects a mode it chose
    itself when a position arrives, never one the user chose. With such nodes
    only: no location permission, no position source, no track; the Android
    service type `connectedDevice` is to be accepted by Google Play
    (TDS-R-19).
  - Nodes of an application (maintainer 2026-12-21, REQ-F-183, FDS-1.7): the
    app cannot limit the devices of an application, so it shows the devices
    it hears and maps (statistics *Nodes*, table `device_heard`) and a help
    sheet on setting up an application for mapping: nodes that travel with
    the phone or send their own position, an application of their own, duty
    cycle and fair use; several such nodes add points and resolution.
  - **Design review of 01–07** (2026-12-22,
    `design/reviews/2026-12-22-design-review.md`): 55 findings, each with the
    maintainer's decision and where it went. Look there before asking about
    any of these again. Decisions that are not what one would expect:
    - *Stop* clears the upload queue; nothing is uploaded after it unless the
      user presses *Upload again*. Only a crash or power cut keeps the queue.
    - *Wi-Fi only* means Wi-Fi or cable, never "unmetered": the maintainer's Pi
      gets its internet from the Wi-Fi hotspot of an Android phone.
    - No demo or replay data in the app, in no build (REQ-C-015). Tests bring
      their own in test source sets; the replay tool is separate.
    - An uplink without a gateway in its metadata is a good reception: stored
      and uploaded.
    - The kiosk always uses the app's own touch keyboard and has a *Shut down*
      button.
    - The network name of a ChirpStack profile has no default from the broker's
      address.
  - **ADR-0014 (Accepted): every interface a module of its own** — network
    sources, nodes, upload targets and position sources (TDS-3.16…3.31 with
    their building blocks), chosen by the build's interface list and created
    per binding; nothing assumes a single instance (REQ-NF-046/047). A radio
    node on the Pi (REQ-F-177) and several nodes with their own network
    servers and targets (REQ-F-178) are *Could*. Position sources (D6,
    maintainer): the phone's own GPS; on the Pi and the desktop a receiver on
    a shield or on USB, both a serial port with NMEA. No gpsd. The replay tool
    is outside the applications, in `tools/replay/` (not built yet).
  - **ADR-0016 (accepted 2026-12-22): the mapper is independent of the node.**
    The maintainer's foundation principle. The base case is a node that
    travels along without a connection, on the phone first and on the kiosk
    too; no function may come to need a connection. A connected node is an
    addition, reached through one node interface whatever its stack, radio and
    connection (REQ-NF-048); never put a stack, a radio driver or LoRaWAN keys
    into `lib/` or `app/`. The contract is `design/11-node-interface.md`,
    interface version 0.1, built on neither side yet; the RadioLib test node
    of the kiosk repository does not speak it. Its example lines are test
    data. Accepted with it (maintainer, 2026-12-22), so do not ask again:
    - An uplink carries one byte; the position only when the user switches
      that on.
    - The node sends at once or refuses; there is no queue.
    - The node keeps the region's radio rules; the mapper plans the fair use
      policy, because only the mapper knows the network.
    - After 90 s without a message from the mapper the node may send by
      itself again.
    - Bluetooth LE uses the Nordic UART service.
    - Version 1.0 follows when two node programs on different stacks have
      passed the tests.
  - **ADR-0013 (Accepted 2026-12-22, OP-15 closed): the Things Mapper
    proxy.** Optional and self-hosted by network operators, in its own
    repository, which owns the contract (pinned here as doc 10, not yet
    written); inbound on TTN Mapper's paths; uplinks only; one process and
    one store behind a web server that ends TLS (PX-ADR-0002); HTTPS long
    polling with a cursor, MQTT optional and not in the first version.
    Transparent, with the least admin work: one stream code in the
    integration's header and in the app, filtered on the full code with
    allow and deny lists as in `lorawan-multiplexer-converter`, but closed
    by default; no answer at all to a message without an allowed code
    (security measure). The proxy reads nothing from the uplinks; the app
    keeps its own devices from the stream. App side, phase 4 after release
    1.0: REQ-F-184/185, FDS-1.8 and FDS-3.6, `proxy-client`, TC-PR-18 and
    TC-IN-17…19, WP-4.6. Stream codes generated by the proxy, with a QR
    code, are a *maybe* for the proxy's FDS.
- Open points that block or shape work — full lists in
  `design/02-requirements.md` §10 (OP), `design/04-gui-design.md` §11
  (GUI-OP) and `design/05-tds.md` §14 (TDS-OP):
  - **OP-1** — the oral permission and approval are enough (maintainer,
    2026-12-22). Still to announce: User-Agent and expected volumes; the TTN
    Mapper maintainer has not yet reviewed doc 09 (its §13 lists the
    questions).
  - **OP-1, new 2026-12-20** — `integrations.ttnmapper.org` answered `404`
    to every request on the day of the GUI walkthrough, the original app's
    uploads included (EVAL-33). The ingress API moved to
    `ttnmapper-services`; doc 09 is re-pinned to it (compared 2026-12-20:
    unchanged for what Things Mapper sends). The service itself may close
    (maintainer's forum thread, heatmap down): risks R-16 and TDS-R-15.
    Neither community alternative accepts phone uploads (verified
    2026-12-20). Since ADR-0012 OP-1 is off the critical path.
  - **OP-14** — no community service has agreed to a preset, and whether
    `ttnmapper.live` or `ttn-mapper.org` accepts the uplink-message format
    from the app is untested. Nothing waits for it. Do not draft or send
    messages to their operators (maintainer, 2026-12-22).
  - **OP-12** — only for reusing code of the original app: whether the
    permission also covers the additional permission in `license.md`.
    REQ-C-009 (no upstream code in `lib/` or `app/`) stays in force until
    then; nothing else waits for it.
  - Early in phase 2: TDS-OP-2 exact Compose/Kotlin/AGP versions (WP-2.1),
    OP-6 Pi 3B and Pi 4 performance (WP-2.1, WP-2.4), OP-5 The Things Stack
    endpoints.
  - Before release 1.0 (WP-2.18, M2.4): OP-9 F-Droid.
    Before store publishing of the editions (WP-3.7, release 1.2 at
    M3.2): OP-10 / GUI-OP-5 edition names.
- **The Raspberry Pi kiosk is developed in a repository of its own**
  (maintainer, 2026-12-22): `pe1mew/Things-Mapper-rpi3b-draginoshield`,
  public. State at its commit `e5e23a2`, the same day:
  - Hardware: Raspberry Pi 3 Model B Rev 1.2, 800×480 DSI touch display,
    Dragino LoRa/GPS HAT (RFM95, Quectel L80), Raspberry Pi OS on Debian 13,
    64-bit. The GPS is on `/dev/ttyAMA0`; the LoRa pins are in its README.
  - There: scripts that strip the system and start one app full screen in
    labwc (`pi/`), and test code, "not the app": a GPS screen in C with GTK3
    and a movable keypad, and a LoRaWAN node with RadioLib (`preliminary/`).
  - Proven according to its READMEs: GPS fix, LoRaWAN join, position uplink
    decoded by the network, a downlink in the first receive window, a restart
    without a new join. Not proven: the second receive window, where ADR-0015
    expects losses with RadioLib on this radio unless DIO0 and DIO1 are wired
    together; range; touch with a real finger.
  - **The radio side there is independent of the mapper** (maintainer,
    2026-12-22, ADR-0016 above), and the mapper on the kiosk is a variant of
    the one modular application (ADR-0014), not an app of its own. **The Pi 3B
    is a supported kiosk** (REQ-P-004). With 1 GB it is the tightest target:
    400 MB for the application (REQ-NF-004), measured as early as the first
    package of WP-2.1 (OP-6, R-18); nothing has been measured with the
    application yet.
  - That repository has no licence file and no `AGENTS.md`; the rules here
    (installation id, resource economy, no upstream code) are therefore not
    visible there.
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
  - OP-16, the RFM95 on the Pi: open are only its keys, its registration and
    the regions. The maintainer's study of LoRaWAN stacks is the input, and
    since 2026-12-22 the results in the kiosk repository; read both before
    researching stacks or the receive-window timing. WP-4.5 waits for the
    result of the trial. LoRaMac-node, the study's first choice, is archived
    since 2026-11-02; alternatives are compared in ADR-0015.
- Next phase: phase 2 starts with WP-2.1 (two Gradle builds, CI, packaging
  check, iOS skeleton) — `design/07-implementation-plan.md`.
  - **Entry criteria** (07 §8): all met since 2026-12-22. The app icon is
    chosen (04 §2.5) and stands in the README: make every icon from
    `design/gui/app-icon-master.svg`, never draw it again. The ruleset on
    `main` refuses force pushes and deletion for everybody, so a pushed commit
    is never amended.
  - **Test hardware** (test plan §4, doc 08 §2): Galaxy S9 and Huawei Mate
    20 Lite, both Android 10, for daily tests; the Galaxy S23 is for
    acceptance only, do not plan daily work on it (maintainer). Newer
    Android versions: emulators (R-17). Raspberry Pi 4 with the Touch
    Display 2 connected and a 7" 800×480 display, Pi 500, two Dragino
    LoRa/GPS HATs as GNSS receiver. The Pi 3B of the kiosk repository is
    LAB-Pi3. A GNSS receiver on USB is not there and is bought for M3.1
    (I-16, €30–60); until then the GPS of the shield serves the Pi. The map
    must reach 15 fps on the Pi 4 on both displays (REQ-NF-003), measured in
    WP-2.4.
  - **Where:** Android and iOS are developed on the maintainer's MacBook Air
    (maintainer, 2026-12-22), with WP-2.1; tools: `app/ios/README.md`. The
    kiosk is developed in its own repository (above), on the Windows PC and
    the Pi. In this repository the Windows PC is used for the design only:
    install no build tools for the apps and start no app code there.
  - Proposed order, one commit each: (1) `lib/` with one tested function
    and `lib.yml`; (2) the bare desktop window and its `.deb` packages, in
    CI; (3) the iOS skeleton; (4) the interface-module check (ADR-0014)
    and the remaining checks. Step 1 pins the versions (TDS-OP-2).

## Key paths

| Path | What |
|---|---|
| `design/README.md` | Document index, ID scheme, traceability conventions |
| `design/02-requirements.md` | Requirements, targets (TGT), open points (OP) |
| `design/03-fds.md` | Functional design: what the system does |
| `design/05-tds.md` | Technical design: how it is built |
| `design/06-test-plan.md` | Test cases traced to requirements |
| `design/09-ttnmapper-v4-contract.md` | Upload contract, pinned to a server commit (`ttnmapper-services`) |
| `design/11-node-interface.md` | Contract with a connected node: messages, times, duties of both sides |
| `design/adr/README.md` | Decision records index |
| `license.md` | GPL-3.0-only, additional permission, the author's permission |
| `scripts/check-docs.py` | Document consistency checks (also run in CI) |

Last audit: never
