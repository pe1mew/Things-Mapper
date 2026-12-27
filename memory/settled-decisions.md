# Settled decisions — Things Mapper

Read before proposing a feature or a change, and before asking the maintainer
a question: it may be settled already. Each entry says what was decided, where
it is recorded, and what one would not expect. The documents named are the
source of truth; settled between 2026-12-19 and 2026-12-22 unless a date says
otherwise. New entries go under their heading, not into `memory/MEMORY.md`.

## The project

- The original author's permission and its one condition, a unique
  installation id per installed copy (REQ-C-012, FDS §3.8, TDS-5.5).
- Shared libraries (ADR-0009), the iOS setup (ADR-0010), the Paid
  application id `nl.pe1mew.thingsmapper.paid` (TDS-OP-4 closed).
- OP-11, the Apple investment: a MacBook Air (Apple silicon) and an
  iPhone XR, both second-hand (€700), and an Apple Developer Program
  membership. The XR runs iOS 18 at most, newer iOS in the simulator.
  iOS stays in phase 4; the yearly membership fee (R-1) runs from now.
- Agent context: `AGENTS.md`, this folder, `scripts/check-docs.py` in CI.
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

- **The Raspberry Pi 3B is the primary target of the kiosk** (maintainer,
  2026-12-23; REQ-P-004, OP-6): it decides whether something is fast enough,
  with values of its own (REQ-NF-001, 003, 004). Measure new work there first.
  The Touch Display 2 (720×1280) and its layout SCR-31 are withdrawn.

## Uploads and servers

- **ADR-0012 (Accepted 2026-12-20): a standalone survey tool.** Uploads
  are optional and nothing waits for ttnmapper.org or any operator.
  Release 1.0 = Free build on Android, no money features, at M2.4
  (WP-2.18); 1.1 = kiosk and supported desktop/Pi (M3.1); 1.2 = Android
  Auto, Paid edition, ADR-0007/0008 features (M3.2); M3.3 withdrawn.
  The custom endpoint gains The Things Stack uplink format with the phone
  position (REQ-F-173, FDS-10.6); no third-party presets without the
  operator's agreement (REQ-C-013, OP-14). **Upload gate**
  (07 §3): the custom endpoint is built for release 1.0 (maintainer
  2026-12-22), and so is ttnmapper.org, whose endpoint answers again since
  2026-12-24; it is checked before each release.
- **Upload is the only connection to ttnmapper.org** (maintainer
  2026-12-22, ADR-0012 D5, REQ-C-014). The app is a data collection tool:
  no coverage overlay (REQ-F-062 withdrawn) and no other data from that
  service. Nothing may depend on it, because it may end; a release can
  leave its upload target out (FDS-10.1). Do not propose features that
  read from it.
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

## Nodes, positions and interfaces

- **ADR-0016 (accepted 2026-12-22): the mapper is independent of the node.**
  The maintainer's foundation principle: `AGENTS.md`, hard constraint 9. It
  holds on the phone first and on the kiosk too.
  The contract is `design/11-node-interface.md`, now interface version 0.3;
  the mapper's side is not built yet. Its example lines are test data.
  Accepted with it (maintainer, 2026-12-22 and 2026-12-23), so do not ask
  again:
  - An uplink carries one byte; a position only when the user switches that
    on.
  - The mapper composes the payload, or asks the node to send the position of
    its own GNSS receiver.
  - Uplinks and downlinks are reported with their content and with the state
    of the radio at that moment.
  - A node that only the mapper reaches is set up through the mapper; keys
    pass through and are forgotten. A node program on the Pi may use a JSON
    file of its own instead and then does not offer it.
  - The duty cycle limit can be switched off per radio, with a warning; the
    maintainer wants this because the mapper is a tool for engineers.
  - ADR can be set: off is the default, because the mapper is made for drive
    tests and the app then controls the data rate; on, if the user wants, at
    a fixed place, so that the result stands for a device installed there.
  - The LoStik (RN2483) gets a node program in front of it; it is not the
    first USB node. USB stays in the contract, its first board is open.
  - Pairing over Bluetooth LE uses a six-digit number, as Meshtastic and
    MeshCore do, but not one number for all nodes.
  - The mapper can name the channel of an uplink and test the channels of a
    gateway (maintainer, 2026-12-24, REQ-F-201, ADR-0015 D14), after release
    1.0. The network can change the channels with any downlink, so the list
    comes from the node, never from a channel plan in the mapper. An uplink
    on a named channel is sent once, also when the network asks for repeats,
    and the uplinks of a test are not uploaded (both accepted 2026-12-24).
  - The node sends at once or refuses; there is no queue.
  - The node keeps the region's radio rules; the mapper plans the fair use
    policy, because only the mapper knows the network.
  - After 90 s without a message from the mapper the node may send by itself
    again.
  - Bluetooth LE uses the Nordic UART service.
  - Version 1.0 follows when two node programs on different stacks have passed
    the tests.
- **ADR-0014 (Accepted): every interface a module of its own** — network
  sources, nodes, upload targets and position sources (TDS-3.16…3.31 with
  their building blocks), chosen by the build's interface list and created
  per binding; nothing assumes a single instance (REQ-NF-046/047). A radio
  node on the Pi (REQ-F-177) and several nodes with their own network
  servers and targets (REQ-F-178) are *Could*. Position sources (D6,
  maintainer): the phone's own GPS; on the Pi and the desktop a receiver on
  a shield or on USB, both a serial port with NMEA. No gpsd. The replay tool
  is outside the applications, in `tools/replay/`.
- **ADR-0014 D7 (maintainer, 2026-12-23): various nodes, GNSS receivers, UPS
  boards and so on are welcome**, each kind behind a port and a contract,
  with the hardware side in a program outside the mapper. The contract with
  a UPS is `design/12-power-status.md` (accepted). The UPS ends the mapper
  in order when the battery is low; the user switches the Pi off with *Shut
  down* in the mapper, the only way the kiosk offers. Not expected: a
  shutdown by the UPS is no *Stop*, because *Stop* discards the upload
  queue.
- **The GNSS receiver belongs to the mapper alone, and height is above mean
  sea level** (maintainer, 2026-12-24, `design/13-gnss-receiver.md`): no
  node program or other program reads its port, and the mapper sends it
  nothing. Android's height is converted, or left out when that is not
  possible. Not expected: uploads therefore differ in height from the
  original app, and a GeoJSON track has no heights.
- **Power is what the radio reports** (maintainer, 2026-12-23, REQ-F-198):
  transmit power and RSSI in dBm, on every screen, in every export and in
  the node interface. Antenna gain and cable loss are the engineer's
  responsibility, not the mapper's: do not propose fields, corrections or
  radiated power (EIRP, ERP) for them.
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
- The live view as a use case (the RF engineer, maintainer 2026-12-20):
  every uplink is placed at its reception time on the session's track, not
  where the phone is when the message arrives (REQ-F-179…182,
  FDS-4.3/4.5/8.6). TTN Mapper v3 takes the position on arrival (lines
  327–333 of
  `ttnmapper-android-v3/app/src/main/java/org/ttnmapper/phonesurveyor/aggregates/AppAggregate.kt`),
  so TGT-03 now lets the position differ. Interpolation only between fixes
  at most 2 s apart, else the nearest fix. Points still appear at once
  (provisional for at most 2 s); late points (after a gap) have a dashed
  outline and the delivery delay is shown (REQ-F-180/181). The track leaves
  the device only in a GeoJSON export that includes it. Looks:
  `design/gui/map-symbols.svg` (GUI-OP-9 settled 2026-12-22); risk: a wrong
  network-server clock (TDS-R-18).
- The approximate position from the mobile network (maintainer, 2026-12-27,
  FDS-4.1) is a switch, off by default, also in the variants `foss`: on a phone
  with Google's services it is Google that works it out, so no variant is free
  of that. It is for the map only and never places a measurement, however exact.

## Screens

- **Two levels of detail** (maintainer, 2026-12-23, REQ-F-197, FDS-12.2):
  the app shows the settings most users need, and every parameter with *Show
  all settings*. The switch only shows and hides; a setting that is not at
  its default is always shown. New settings get a `DetailLevel` from the
  start.
- **The map keeps north up; turning is an option, off by default**
  (maintainer, 2026-12-24, GUI-OP-3, REQ-F-200, FDS-8.4). For the phone and
  the car only: the Raspberry Pi does not need it, and its display always
  stays in landscape (maintainer, 2026-12-24).
- **The map shows the track of the session** (maintainer, 2026-12-26, REQ-F-202,
  FDS-8.7): a faint line below everything, on by default, so that a road without
  reception differs from one never driven. It does not claim missing coverage.
- **No stored maps for now; a connection may be assumed** (maintainer,
  2026-12-24, REQ-F-068 on hold): OpenStreetMap forbids storing an area for
  offline use. Connectivity is mandatory for mapping, so sparing data is good
  but not a reason for much extra work. REQ-NF-007 stays (send nothing useless),
  and so does riding out a gap in the connection (REQ-F-133).
- **Day and night on every platform, the Pi included** (maintainer,
  2026-12-23, REQ-NF-031, FDS-12.3): *Light*, *Dark* or *Auto*. *Auto*
  follows the system, in the car the car, on the kiosk sunset and sunrise;
  without a place or a reliable clock the kiosk keeps the last theme.
  Dimming the display of the kiosk at night is an option, off by default,
  after release 1.1 (REQ-F-199, WP-4.9).
- The GUI of TTN Mapper 2024.10.25 evaluated hands-on on a phone
  (01 §9, EVAL-33…42). From the maintainer's verdicts: compact gateway
  markers below the points (REQ-F-168/169, a diamond, GUI-OP-8) and
  secret fields hidden by default with an eye icon, untouched by the
  keyboard (REQ-F-170/171).
- Onboarding (2026-12-22, FDS-12.1, 04 §6, `design/gui/onboarding.svg`):
  four steps, permissions last; a refused notification permission does not
  prevent the start; a profile is kept as soon as its key is accepted,
  also without a node (*incomplete*).
- The live indicators stand in one low bar at the top of the map that folds
  out, on every screen, because four chips took too much of the map; text on
  the kiosk's display is at least 22 px (maintainer, 2026-12-24, after trying
  both on the S9 and the Pis; 04 §2.2, §2.4).
  The maintainer assesses style and layout again during test use
  (2026-12-24), so keep sizes, colours and texts easy to change.
- The screens (04, `design/gui/`): every release 1.0 screen has a drawing,
  the *Map layers* sheet and About since 2026-12-22
  (`design/gui/phone-screens-3.svg`), the pages of the settings and the
  sheet behind the GNSS indicator since 2026-12-24
  (`design/gui/phone-screens-4.svg`); the details behind the other three
  indicators are in words only (04 §2.4). Settled with the layers: points of
  earlier sessions are smaller with a grey outline (GUI-OP-11); the
  *Standard* map turns dark with the app's dark theme (GUI-OP-12). Screens
  say *node*, never *device*; identifiers and documents keep *device*
  (GUI-OP-10, 04 §9). The drawings of release 1.2
  (`design/gui/free-edition-ads.svg`, `design/gui/support-and-costs.svg`)
  still have the old look; nothing before 1.2 needs them.
