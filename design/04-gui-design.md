# 04 — GUI design

Status: **Draft**

| Rev | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-09-11 | R. Welling (with Claude) | First complete version with wireframes |
| 0.2 | 2026-10-24 | R. Welling (with Claude) | Project renamed to Things Mapper; §5a editions (ad slots, upgrade entry, import), car screens Paid-only, wireframe `free-edition-ads.svg` |
| 0.3 | 2026-10-24 | R. Welling (with Claude) | Sponsor catalogue is the only ad source (OP-7); licence route L-A (OP-8); no ad consent |
| 0.4 | 2026-10-24 | R. Welling (with Claude) | Free start screen; cost awareness and voluntary support (ADR-0008) |
| 0.5 | 2026-12-19 | R. Welling (with Claude) | SCR-09/SCR-11: installation id shown with *Copy*, no reset (REQ-C-012) |
| 0.6 | 2026-12-20 | R. Welling (with Claude) | Withheld uploads (FDS-10.5): not counted in the Upload chip; shown in SCR-04, SCR-05 and the last-packet card |
| 0.7 | 2026-12-20 | R. Welling (with Claude) | SCR-09: custom-endpoint override of the upload check with a brief warning (REQ-NF-007) |
| 0.8 | 2026-12-20 | R. Welling (with Claude) | SCR-09: override caption in plain words; switching off without a dialog; read-only with *Set by the provisioning file* when provisioned |
| 0.9 | 2026-12-20 | R. Welling (with Claude) | From the GUI walkthrough (01 §9) and the maintainer's verdicts: SCR-02 gateway markers (REQ-F-168/169) and no overlapping controls; SCR-08 secret field hidden by default with an eye icon (REQ-F-170/171); §9 local time; new GUI-OP-8 gateway symbol |
| 0.10 | 2026-12-20 | R. Welling (with Claude) | Upload chip state `paused` with its detail and a one-time banner (FDS-10.2, REQ-F-172) |
| 0.11 | 2026-12-20 | R. Welling (with Claude) | SCR-09: custom endpoint URL as a secret field, payload format and headers (FDS-10.4, FDS-10.6, ADR-0012); §5a and §5b from release 1.2 |
| 0.12 | 2026-12-20 | R. Welling (with Claude) | Upload chip `paused` also for unexpected answers; its detail shows the content type or a redirect's target (FDS-10.2, REQ-F-174) |
| 0.13 | 2026-12-20 | R. Welling (with Claude) | Upload chip `paused` also for access refused (401/403), with *Edit endpoint* for the custom endpoint (FDS-10.2, REQ-F-172) |
| 0.14 | 2026-12-20 | R. Welling (with Claude) | SCR-08: key-first linking with lookup status and the *Devices heard* list; SCR-07: export as file or QR code with an *Include key* option, import confirmation (ADR-0011) |
| 0.15 | 2026-12-20 | R. Welling (with Claude) | Live view for the RF engineer (FDS-8.6, REQ-F-180/181): SCR-02 newest point with a ring, provisional points move to their final place, late points with a dashed outline; Last-packet chip `late` with the delivery delay; GUI-OP-9 |
| 0.16 | 2026-12-20 | R. Welling (with Claude) | SCR-05/06: the GeoJSON export offers *Include track* (FDS-7.2, REQ-F-182) |
| 0.17 | 2026-12-21 | R. Welling (with Claude) | Nodes of an application (FDS-1.7, REQ-F-183): SCR-08 *Devices heard* asks to select only the nodes that travel along and links to the help sheet; SCR-04 card *Devices*; one-time banner on SCR-02 for unselected devices |
| 0.18 | 2026-12-22 | R. Welling (with Claude) | ADR-0013 accepted: SCR-07/08 proxy profiles — type selector, proxy address, stream code in a secret field, test stepper with the outcomes of FDS-1.8; *proxy* on the type badge |
| 0.19 | 2026-12-22 | R. Welling (with Claude) | SCR-08: the hint for unselected devices appears once per session (FDS-1.7) |
| 0.20 | 2026-12-22 | R. Welling (with Claude) | Drawings redone to match the text, with a new sheet `map-symbols.svg` (settles GUI-OP-8 and GUI-OP-9); SCR-02: chips in two rows, map controls above the session pill, attribution strip; group count in a badge; points opaque; token `on-stop` and a darker `stop` by day; SCR-03: level shown as a colour bar beside the figure. Desktop, kiosk and car drawings redone alike; SCR-20: Stop below the tabs, on all three; SCR-30/31: the gear is a 64 px control on the map; SCR-41: the packet list is a second screen |
| 0.21 | 2026-12-22 | R. Welling (with Claude) | Onboarding elaborated (§6) with nine drawings `onboarding.svg`; new `phone-screens-2.svg` for SCR-05, 06, 07, 09, 10 and 12, their texts made more precise; §10 incomplete profile; new GUI-OP-10 *node* or *device* |
| 0.22 | 2026-12-22 | R. Welling (with Claude) | *Node* on every screen (GUI-OP-10 settled, rule in §9): SCR-04, SCR-07, SCR-08, §6 and the drawings `phone-screens.svg` and `onboarding.svg` |
| 0.23 | 2026-12-22 | R. Welling (with Claude) | New drawing `phone-screens-3.svg`: *Map layers* sheet (SCR-02) and About (SCR-11), both now specified; notice while points are hidden; looks of earlier sessions' points; help sheet of FDS-1.7 has four points; GUI-OP-11 and GUI-OP-12 settled, §7 follows; no coverage of ttnmapper.org on the map (REQ-C-014), also removed from `desktop-main.svg`; `paused` also when a target has not answered for a day |
| 0.24 | 2026-12-22 | R. Welling (with Claude) | Position per node (FDS-4.6, REQ-F-190): SCR-08 shows with each node whose position its points take, with a sheet to change it (new drawing `node-position.svg`); GNSS chip, last-packet detail, SCR-04 and §6 follow; `phone-screens.svg` and `onboarding.svg` updated; the custom endpoint's format is called *with position* |
| 0.25 | 2026-12-22 | R. Welling (with Claude) | Design review of 2026-12-22 ([review](reviews/2026-12-22-design-review.md)): one text per chip state, with the profile's name (§2.4); session bar on every screen without the primary control (§3); new section SCR-13 with the order and texts of banners and dialogs; way out of the error state; upload state per target and *Upload again* (SCR-04/05/06); network name, all nodes, own certificate, duplicate, delete, QR scanner (SCR-07/08); form for the position source (SCR-09, §6); kiosk with *Sessions*, *Exit*, *Shut down*, its own touch keyboard and QR codes for links (settles GUI-OP-2); sound switch and GNSS tile in the car; ways out while no node is selected (§6); black in the legend; text colours, 24 sp in the drive view, chips 48 dp apart; owners for the open points; drawings follow |
| 0.26 | 2026-12-22 | R. Welling (with Claude) | App icon (§2.5, GUI-OP-1 settled): new drawings `app-icon.svg` and `app-icon-master.svg`; About (SCR-11, `phone-screens-3.svg`) shows it |
| 0.27 | 2026-12-22 | R. Welling (with Claude) | §2.5: `app-icon-rounded.svg` for the README and other documents |
| 0.28 | 2026-12-22 | R. Welling (with Claude) | Position source: one choice *GPS receiver* for a shield or USB, no gpsd; the drawings of the onboarding, the desktop and the kiosk follow |
| 0.29 | 2026-12-23 | R. Welling (with Claude) | SCR-31 (kiosk portrait 720×1280) withdrawn with the Touch Display 2, also from the drawing |
| 0.30 | 2026-12-23 | R. Welling (with Claude) | SCR-30: battery symbol in the status strip while the kiosk runs on a UPS (FDS-15.4) |
| 0.31 | 2026-12-23 | R. Welling (with Claude) | SCR-09: switch *Show all settings*; SCR-08: *More options* and *Edit topic* follow it (REQ-F-197, *Proposed*) |
| 0.32 | 2026-12-23 | R. Welling (with Claude) | SCR-09: *Show all settings* accepted (REQ-F-197) |
| 0.33 | 2026-12-23 | R. Welling (with Claude) | SCR-30 and §7: day and night on the kiosk refer to FDS-12.3 |
| 0.34 | 2026-12-23 | R. Welling (with Claude) | SCR-30: dimming at night in the settings sheet (FDS-15.5) |
| 0.35 | 2026-12-23 | R. Welling (with Claude) | §2.1: a light edge along blue and black lines on the night map |
| 0.36 | 2026-12-23 | R. Welling (with Claude) | SCR-30: *plus* and *minus* on the map, and zooming with two fingers |
| 0.37 | 2026-12-24 | R. Welling (with Claude) | SCR-02, SCR-30: the re-centre control |
| 0.38 | 2026-12-24 | R. Welling (with Claude) | SCR-02, SCR-30: swipe and double tap on the map |
| 0.39 | 2026-12-24 | R. Welling (with Claude) | GUI-OP-3 settled: the map turns with the direction of travel only when the user switches that on; SCR-02 |
| 0.40 | 2026-12-24 | R. Welling (with Claude) | New drawing `phone-screens-4.svg`: SCR-09 with *Show all settings* and its pages, and the new sheet *Position* behind the GNSS chip (§2.4); SCR-10 without HDOP on a phone; *My server* also on the kiosk |
| 0.41 | 2026-12-24 | R. Welling (with Claude) | *Position source*: the text for a port that another program uses; the altitude is above sea level (document 13) |
| 0.42 | 2026-12-24 | R. Welling (with Claude) | §3, phone: controls keep clear of the buttons of the system, also in landscape (TC-MA-20) |
| 0.43 | 2026-12-24 | R. Welling (with Claude) | WP-2.10, with the maintainer's remarks on the S9 and both Pis: one indicator bar that folds out instead of four chips (§2.4, SCR-02, 20, 30), larger letters on the kiosk (§2.2); the drawings show both. Icons of the project's own instead of Material Symbols (§2.3); new texts `accuracy unknown` and `no network 4`; session bar on the kiosk and after an error, no movement between screens (§3) |
| 0.44 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, third step: SCR-13 three banners about the settings file and the keys, what the card says after a refused *Start*, and the window when the app cannot open |
| 0.45 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step, the map: SCR-02 where the *Map layers* sheet lies on each layout; SCR-13 a banner of one line; SCR-20 what the desktop shows so far |
| 0.46 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step, the drive view: SCR-03 sizes of the figures, what gives way when room is short, and the navigation dark with it at night; §2.2 follows |
| 0.47 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step: SCR-07 and SCR-08 as built: *Enter the key*, the button on the card of the map, the line *Still to fill in*, the questions of *Save* and *Back*, wide windows, large letters and the keyboard; *Port* stands under *More options* for The Things Stack |
| 0.48 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step: export, QR code and import as built (SCR-07, SCR-08): what the sheets say, *Save* stays in reach, what a refused file reads, the code on the kiosk, the certificate authority |
| 0.49 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step: the settings as built (SCR-09): the overview, the page *Own map*, clearing the tiles on *Map*, texts of the questions, what the kiosk leaves out, what follows later; *Map layers*: four small pictures, on the kiosk with the name beside the picture (SCR-02) |
| 0.50 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step: SCR-13 the banners as built, with a new one for messages that cannot be read, their buttons and what waits; the summary after *Stop* (SCR-02); a banner in the drive view has no button that leads away (SCR-03) |
| 0.51 | 2026-12-25 | R. Welling (with Claude) | WP-2.11, fourth step: Diagnostics (SCR-10) and About (SCR-11) as built; the rows of the indicators and *Details* of the banners lead there; the log level |
| 0.52 | 2026-12-26 | R. Welling (with Claude) | SCR-02: the track of the session, its look and its switch in *Map layers*, now three and two beside each other (REQ-F-202) |
| 0.53 | 2026-12-26 | R. Welling (with Claude) | SCR-01 step 4 as built (WP-2.12): title *Permissions*, where it opens, location switched off; SCR-13: *Allow location* and the notice about notifications |
| 0.54 | 2026-12-26 | R. Welling (with Claude) | SCR-01 and the scanner of SCR-07 as built (WP-2.12, second step): landscape and large letters, the way on without pasting again, the card on the map |
| 0.55 | 2026-12-26 | R. Welling (with Claude) | SCR-09, position source: *Google Play services* in the variants `play`, and what the status card says on a phone; the overview names the chosen source; SCR-11: the privacy page and the libraries of these variants (WP-2.12, third step) |
| 0.56 | 2026-12-26 | R. Welling (with Claude) | SCR-09: the page *Alerts and sounds* of a phone, with the sound and the vibration for a packet (WP-2.12, fourth step) |
| 0.57 | 2026-12-26 | R. Welling (with Claude) | SCR-09: *Keep on while mapping* on the page *Display* of a phone (WP-2.12, fifth step) |
| 0.58 | 2026-12-27 | R. Welling (with Claude) | SCR-07 and SCR-10: *Share* beside *Save as a file* on a phone (WP-2.12, sixth step) |
| 0.59 | 2026-12-27 | R. Welling (with Claude) | SCR-09, position source: the switch *Approximate position while GPS is searching* on a phone; SCR-02: its circle without a dot; SCR-11: the privacy page (WP-2.12, seventh step) |

Related: [02 Requirements](02-requirements.md) (REQ-P, REQ-NF-030…034),
[03 FDS](03-fds.md) (functions behind each screen), [05 TDS](05-tds.md)
(UI module), wireframes in [`gui/`](gui/).

---

## 1. Principles

1. **Map first, numbers second, everything else one tap away.** The map is
   the home screen on every platform; the indicators sit on top of it; the
   primary control is always visible.
2. **Glanceable.** Whether on a phone in a holder, a 7-inch screen behind
   the windscreen or a car display, the state must be readable in under a
   second: colour-coded states, large numerals, strong contrast.
3. **One action.** *Start* / *Stop* is the only primary action. Nothing that
   requires typing is needed once a profile exists.
4. **Honest states.** Every indicator has an explicit *unknown / searching /
   ok / degraded / error* state; nothing pretends to be fine.
5. **Same mental model everywhere.** Identical vocabulary, colours, icons and
   screen names on all shells; only layout and input change.
6. **Safe by default.** Consent before upload, secrets masked, destructive
   actions confirmed, night theme when it is dark,
   no advertising while mapping and never on the car screen; the only
   recurring notice is the Free edition's start screen, one tap to dismiss.

## 2. Design language

### 2.1 Colour tokens

| Token | Light | Dark / night | Use |
|---|---|---|---|
| `primary` | `#0E7C86` | `#5FD3D9` | brand, Start, active controls |
| `on-primary` | `#FFFFFF` | `#00363B` | text on primary |
| `stop` | `#C2410C` | `#FF9F6E` | Stop control, terminal errors |
| `on-stop` | `#FFFFFF` | `#3B1200` | text and icon on Stop |
| `surface` | `#FAFAFA` | `#121417` | backgrounds |
| `surface-2` | `#FFFFFF` | `#1C1F24` | cards, indicator bar |
| `on-surface` | `#1B1F23` | `#E6E8EB` | text |
| `on-surface-variant` | `#4B5563` | `#9AA1AA` | secondary text, icons in the indicator bar and lists |
| `outline` | `#C7CCD1` | `#3A4048` | borders |
| `state-ok` | `#1E8E3E` | `#5BD37A` | connected, fix ok: dots and icons |
| `state-ok-text` | `#187733` | `#5BD37A` | the same, as text |
| `state-warn` | `#B26A00` | `#FFC24D` | reconnecting, poor accuracy, stale: dots, icons and outlines |
| `state-warn-text` | `#8F5500` | `#FFC24D` | the same, as text |
| `state-error` | `#B3261E` | `#FF7A70` | error, rejected |
| `state-off` | `#6B7280` | `#9AA1AA` | off, unknown |

Signal-level colours are fixed by the ttnmapper.org legend and are
**identical in both themes** (REQ-F-040): red `#FF0000` (> −100 dBm), orange
`#FF7F00`, yellow `#FFFF00`, green `#00FF00`, cyan `#00FFFF`, blue `#0000FF`
(> −140 dBm), black `#000000` (−140 dBm and below, or unknown). Every level
colour is drawn opaque with a 1 dp `on-surface` outline — points and
gateways on the map, and also level bars, histogram bars and swatches — so
that yellow and cyan stay visible on a light and blue and black on a dark
background, and so that every point has the colour of the legend; a
transparent red turns brown at night. PB-only measurements are rings (3 dp
stroke, no fill) in the same colour. Lines are 1 dp wide without an outline;
only blue and black ones have an edge of 0.5 dp on each side in the night style
of the map, in the colour of the outlines there.

Android uses these as a fixed Material 3 colour scheme (no dynamic colour,
so that the level colours never clash with a user's wallpaper palette).

### 2.2 Typography

System sans-serif (Roboto on Android, the platform default elsewhere), tabular
figures for all numerals.

| Style | Size | Use |
|---|---|---|
| Display | 56–96 dp | RSSI and SNR in the drive view, as large as the room allows; the three figures below them 34–56 dp. In dp, because no setting for larger letters needs to enlarge these |
| Drive bar | 24 sp | link, GNSS, session and queue in the drive view (REQ-NF-030) |
| Kiosk tile | 46–50 px (SCR-30) | the four figures of the kiosk |
| Kiosk row | 22 px (SCR-30) | the indicator bar and the session of the kiosk |
| Kiosk | headline 34, title 28, body 24, label 22 px | every other text of the kiosk; never below 22, because smaller letters are hard to read on its display (the maintainer, 2026-12-24) |
| Headline | 28 sp | section titles |
| Title | 20 sp | screen titles, card titles |
| Body | 16 sp (min 14) | text |
| Indicator bar | 14 sp | the strip of §2.4 and its rows |
| Label | 12–14 sp | units, attribution (never below 12) |

### 2.3 Spacing, shape, icons

8 dp grid; touch targets ≥ 48 dp (kiosk: ≥ 64 dp; car: template-defined),
and targets do not overlap: a control drawn smaller, such as the indicator bar of 40
dp, has the space around it that makes up the difference; corner radius 12
dp for cards, full for the primary control. Icons: line
drawings of the project's own, as in the wireframes (`Symbol` in `lib/ui`), so
no icon library and no notice for one. No third-party logos (REQ-C-006); network types are
indicated by text badges `TTS` and `CS4`.

### 2.4 Indicator bar

The four live indicators of FDS-9.1 stand in one low strip along the upper edge
of the map, on every screen with a map, so that the map keeps the room (the
maintainer, 2026-12-24; before, they were four chips). The strip is 40 dp
high, on the kiosk 48 px; what can be touched reaches 8 or 16 below it. On a phone it also
colours the status bar above it.

- **In the strip** each indicator has its icon with a dot in the state colour, and
  as much text as fits: the short text of the table for all four, and the whole text where
  there is room, for the last packet first, then GNSS, Link and Upload. When even the
  short texts do not fit, those without a problem lose theirs first, Upload before Link, GNSS and the
  last packet. A problem keeps its words as long as it can, an error longest,
  and shows `!` after that, never the colour alone.
- **Folded out** by a tap on the strip, four rows below it say everything, with the name
  of the indicator; from 600 dp on in pairs. A tap on a row opens
  the detail (diagnostics or the relevant setting); another tap on the strip folds
  the rows in.

Every state of FDS-9.1 has one text; what the strip says when it is short stands behind the arrow:

| Indicator | State: text → short text | Colour |
|---|---|---|
| Link | `my-app · ready` (no session) → `my-app`, `my-app · connecting`, `my-app · connected` → `my-app`, `my-app · reconnecting 3` → `reconnecting 3`, `my-app · error` → `error`; `no profile`, `my-app · no node` (incomplete profile) | off; neutral; ok; warn; error; off |
| GNSS | `searching`, `4 m · 11 sat` → `4 m`, `23 m · 11 sat` (poor) → `23 m`, `accuracy unknown`, `stale 14 s`, `fixed position`, `no source`, `location off` (permission or location switched off); in a session that does not use the app's position (FDS-4.6): `node · 9 sat`, `no position` (with a pin icon; the drive view writes *GNSS* in full) | off; ok; warn; warn; warn; ok; off; warn; ok; warn |
| Last packet | `— no packet`, `12 s · −97 dBm · 3 GW` → `−97 dBm`, or `6 min` when it is too old, `12 s · no gateway` → `no gateway`, `PB only · −118 dBm` → `−118 dBm`, `late 45 s · −102 dBm` → `late 45 s` | neutral; warn when older than the alert threshold or late |
| Upload | `upload off`, `queue 0` → `0`, `sending 4` → `4`, `retry in 30 s`, `waiting for Wi-Fi 4`, `no network 4`, `paused`, `rejected 2` | off; ok; neutral; warn; neutral; warn; warn; error |

The Link indicator starts with the name of the profile, so that the user sees
which one *Start* uses; a long name is shortened with an ellipsis, never the
state. Server, cluster and encryption are in its detail.

The Upload indicator covers both targets, ttnmapper.org and the custom endpoint,
and shows the more serious state of the two (FDS-9.1). Its detail lists each
target that is switched on with its own numbers, *Retry now* and *Discard*.
Withheld measurements (FDS-10.5) are not counted in it and never
colour it: they are not errors. They appear in the statistics, the session
list and the last-packet detail.

The row *Position* opens the sheet *Position*
([gui/phone-screens-4.svg](gui/phone-screens-4.svg)), over the map and
without dimming it. It begins with one line that says whether the position
is good, then the source, satellites, age, place, height, speed and
direction. They change while the user looks (FDS-4.4). A value the source
does not give has no row: HDOP, for example, comes from a receiver on a
serial port, not from a phone. *Position source* opens the page *Mapping* of
SCR-09. Desktop: a card beside the map; kiosk: an overlay card.

| State | First line | Below it |
|---|---|---|
| ok | `4 m` | "Good enough to upload: 15 m or better." |
| poor, up to 15 m | `12 m` | "Good enough to upload, but not precise." |
| poor, over 15 m | `23 m` | "Not good enough to upload: 15 m or better is needed. The points are kept, not uploaded." |
| searching | "Searching for 20 s" | "The first position can take a few minutes.", and what helps |
| stale | "No position for 40 s" | "New points have no place on the map.", the last position with its age, and what helps |
| fixed position | "Fixed position" | the place, "for points without a position of their own" |
| no source | "No position source" | what is wrong, in the words of the form in SCR-09 |
| location off | "Location is off for this app" or "Location is off on this phone" | "Without it, nodes without GPS cannot be placed on the map. Nodes that send their own position can.", with *Allow location* or *Location settings* |
| `node` | "The node sends its position" | accuracy and satellites of its last message |
| `no position` | "The node sent no position" | the reason of FDS-4.6 |

The 15 m are the limit of the upload check (FDS-10.5). What helps: a free
view of the sky, for example behind the windscreen; after a tunnel or a car
park the position comes back by itself.

The last-packet detail shows the delivery delay of the packet. `late` means
that it arrived more than the live threshold after the network received it
(FDS-4.3), for example after a connection gap. It also shows where the
position came from: *this phone* or *the node*, or why there is none
(FDS-4.6).

`paused` means that a target's endpoint was not found, does not answer as an
upload endpoint, refuses access or has not answered for a day, and its
uploads wait (FDS-10.2). The detail of the Upload indicator names the target, the HTTP status
(with the content type, or a redirect's target) and the time of the last
attempt and the next probe, says that the measurements are kept, and offers
*Retry now*. The notice that starts a pause appears once, as a banner
(SCR-13) that can be dismissed while the pause lasts. When access was
refused (HTTP 401 or 403), the banner and the detail ask to check the URL,
the authorisation and the headers and, for the custom endpoint, offer *Edit
endpoint*, which opens its group in SCR-09; saving a change there ends the
pause.

### 2.5 App icon

![app icon: canvas and safe area, sizes and shapes, one colour, colours](gui/app-icon.svg)

Chosen by the maintainer on 2026-12-22 (GUI-OP-1). A map pin, drawn as an
outline only, rides a curved road like the needle of a record player in its
groove. The road behind it is mapped (solid amber), the road ahead is not
yet (dashed). Three waves leave the top of the pin, 16° to the right of
vertical, in the driving direction: the node's radio signal.

- **Master:** [gui/app-icon-master.svg](gui/app-icon-master.svg), drawn for
  this project, in the layers *background*, *foreground* and *monochrome*.
  The icons of all shells are made from it and never drawn again by hand:
  the adaptive icon of Android with these three layers, the square icon of
  iOS (its rounding is the system's), the icons of the Linux package. The
  README and other documents use
  [gui/app-icon-rounded.svg](gui/app-icon-rounded.svg), the same icon with
  rounded corners.
- **Notification** of a session on Android: the pin and the waves alone, in
  one colour; the road is too fine at 24 dp.
- **Colours** as in the drawing. They belong to the icon alone; the app
  keeps the tokens of §2.1.
- **Limits:** no cloud, no map sheet and no filled blue pin, which together
  make the TTN Mapper icon ([Google
  Play](https://play.google.com/store/apps/details?id=org.ttnmapper.phonesurveyor),
  seen 2026-12-22); no logo of a third party (REQ-C-006); no text in the
  icon.
- **With the name:** the icon at the left, *Things Mapper* beside it in the
  title style, as in SCR-11.

## 3. Information architecture and navigation

```mermaid
flowchart TB
    ON[SCR-01 Onboarding] --> MAP
    subgraph Bottom navigation / side rail
        MAP[SCR-02 Map]
        DRV[SCR-03 Drive view]
        SES[SCR-05 Sessions]
        MORE[SCR-09 Settings]
    end
    MAP --> GW[SCR-12 Gateway sheet]
    MAP --> LAY[Layers sheet]
    SES --> SD[SCR-06 Session detail]
    SD --> EXP[Export dialog]
    MORE --> PRO[SCR-07 Profiles] --> PE[SCR-08 Profile editor] --> TEST[Test connection]
    MORE --> STA[SCR-04 Statistics]
    MORE --> DIA[SCR-10 Diagnostics] --> BUG[Bug report]
    MORE --> ABT[SCR-11 About]
```

- **Phone (portrait):** bottom navigation with four destinations (Map,
  Drive, Sessions, More); the primary control floats above it. Upright and
  sideways, everything that can be read or tapped keeps clear of the system's bars,
  its navigation buttons and the camera; only the map itself runs on under them.
- **Tablet / desktop:** navigation rail on the left, map in the centre, a
  persistent side panel with indicators and statistics on the right
  (`SCR-20`).
- **Raspberry Pi kiosk:** no navigation bar; the map plus an indicator
  column with the primary control (`SCR-30`);
  a settings gear opens the settings as a full-screen sheet, which also holds
  *Sessions*, *Exit* and *Shut down*.
- **Android Auto:** templates only (`SCR-40`, `SCR-41`); navigation is the
  host's.

**Session bar** (REQ-F-010). While a session runs, every screen without the
primary control — Statistics, Sessions, More and all that opens from them —
shows a bar directly above the navigation, or at the lower edge where there
is no navigation (kiosk: at the top of the sheet; desktop: the primary
control stays in the side panel, or the bar takes its place): a dot in the
link's state colour, *Mapping* or the state when it is another one, the
duration, and *Open map*. A tap on it opens the map, where *Stop* is. It is
48 dp high (kiosk 64) and not shown during a dialog or in the onboarding. On the
kiosk *Back to the map* stands beside the bar, so it leaves *Open map* out. After
an error it says *Mapping stopped* in the error colour until the user closes the
error.

Screens change at once, without a movement: that costs the Raspberry Pi nothing
and suits a glance while driving.

## 4. Screen inventory

| ID | Screen | Purpose | Functions | Phone | Desktop/tablet | Kiosk | Car |
|---|---|---|---|---|---|---|---|
| SCR-01 | Onboarding | First run: purpose, data, consent, permissions or position source, first profile | FDS-12.1 | ✔ | ✔ | ✔ (skipped by config file) | — |
| SCR-02 | Map | Home: map, indicator bar, primary control, layer and re-centre controls | FDS-8, 9.1, 2.1 | ✔ | part of SCR-20 | part of SCR-30 | SCR-40 |
| SCR-03 | Drive view | Large indicators, primary control | FDS-9.3 | ✔ | ✔ | tiles in SCR-30 | pane in SCR-40 |
| SCR-04 | Statistics | Session statistics, per-gateway table | FDS-9.2 | ✔ | side panel tab | sheet | — |
| SCR-05 | Sessions | List, export, delete, upload again, select for map | FDS-6.2, 7 | ✔ | ✔ | sheet, from the settings | — |
| SCR-06 | Session detail | Stats + map of one session + export | FDS-6.2, 7, 9.2 | ✔ | ✔ | sheet | — |
| SCR-07 | Profiles | List, active marker, duplicate, delete, import/export, QR code | FDS-1.1, 1.5, 1.6 | ✔ | ✔ | sheet | list template |
| SCR-08 | Profile editor | Type-specific form, TLS switch, test connection | FDS-1.2–1.4 | ✔ | ✔ | sheet + the app's touch keyboard | — |
| SCR-09 | Settings | Catalogue of FDS-12.2 | FDS-12.2 | ✔ | ✔ | sheet | sound on/off only, in *Profiles* |
| SCR-10 | Diagnostics | Events, counters, bug report | FDS-13 | ✔ | ✔ | sheet | — |
| SCR-11 | About | Version, licence, notices, privacy | FDS-12.2 | ✔ | ✔ | sheet | — |
| SCR-12 | Gateway sheet | Details of a tapped gateway | FDS-8.5 | ✔ | ✔ | ✔ | — |
| SCR-13 | Alerts & dialogs | Banners, confirmations, errors | FDS-11, §6 FDS | ✔ | ✔ | ✔ | host alerts |
| SCR-14 | Free start screen (Free edition only) | Free edition notice, Paid offer, at every app start | FDS-17.5 | ✔ | ✔ (tablet) | — | — |
| SCR-15 | What Things Mapper costs | Cost transparency from funding data | FDS-18.2 | ✔ | ✔ | sheet | — |
| SCR-16 | Thank-you card | Yearly card after Stop with own figures and cost line | FDS-18.4 | ✔ | ✔ | ✔ | — |
| SCR-17 | Support Things Mapper | Supporter subscription, tips, or GitHub Sponsors link | FDS-18.5 | ✔ | ✔ | sheet | — |
| SCR-20 | Desktop main | Map + rail + side panel | FDS-8, 9 | — | ✔ | — | — |
| SCR-30 | Kiosk landscape 800×480 | Map + indicator column + control | FDS-15.1 | — | — | ✔ | — |
| SCR-31 | *Withdrawn 2026-12-23* (maintainer). Was: kiosk portrait 720×1280 | — | — | — | — | — | — |
| SCR-40 | Car map (Paid edition only) | MapWithContentTemplate: app-drawn map + indicator pane + actions | FDS-14 | — | — | — | ✔ |
| SCR-41 | Car fallback (Paid edition only) | GridTemplate indicators + ListTemplate packets | FDS-14 | — | — | — | ✔ |

Wireframes: [gui/phone-screens.svg](gui/phone-screens.svg) (SCR-02, 03, 04,
08), [gui/phone-screens-2.svg](gui/phone-screens-2.svg) (SCR-05, 06, 07, 10,
12), [gui/phone-screens-3.svg](gui/phone-screens-3.svg) (map layers sheet,
SCR-11), [gui/phone-screens-4.svg](gui/phone-screens-4.svg) (SCR-09 with its
pages, the *Position* sheet of §2.4),
[gui/node-position.svg](gui/node-position.svg) (SCR-08, SCR-02 with a node
that has GPS), [gui/onboarding.svg](gui/onboarding.svg) (SCR-01),
[gui/map-symbols.svg](gui/map-symbols.svg) (symbols of the map),
[gui/desktop-main.svg](gui/desktop-main.svg) (SCR-20),
[gui/pi-kiosk.svg](gui/pi-kiosk.svg) (SCR-30),
[gui/android-auto.svg](gui/android-auto.svg) (SCR-40, 41),
[gui/free-edition-ads.svg](gui/free-edition-ads.svg) (Free edition ad slots
and upgrade entry), [gui/support-and-costs.svg](gui/support-and-costs.svg)
(SCR-14…17). App icon: [gui/app-icon.svg](gui/app-icon.svg) (§2.5).

## 5. Screen specifications

### SCR-02 Map (phone)

![phone wireframes](gui/phone-screens.svg)

| Element | Behaviour |
|---|---|
| Indicator bar (top) | The strip of §2.4 along the whole width; a tap folds out its four rows over the map, and a tap on a row opens the detail |
| Map | Layers of FDS-8.1; pinch/drag; after a swipe the map glides on for about a second, a touch stops it; a double tap zooms in one level at that place, or around the own position while *follow* is on; long-press on a point shows its measurement summary; tap on a gateway opens SCR-12; north is up, unless *Follow rotation* is on in the settings (FDS-8.4) |
| Re-centre control (right, above Layers) | Visible only when follow is off (FDS-8.4); a tap brings the own position to the centre at once, without an animation |
| Layers control (right, above the session pill) | Within reach of the thumb and never covered by a banner. Opens the *Map layers* sheet (below) |
| Legend (bottom-left, optional) | Seven colour swatches with dBm labels, the last one black: *≤ −140, unknown*; collapsible |
| Attribution (strip along the lower edge of the map, always) | Source attribution text; nothing covers it; tap opens the source's page; the tap target reaches 48 dp up |
| Session pill (right of the primary control, while running) | Duration and distance, e.g. `42 min · 6.3 km`; tap opens SCR-04 |
| Primary control (bottom centre, 72 dp) | `Start` (primary colour, play icon) ⇄ `Stop` (stop colour, stop icon); both states work from the first moment, also while connecting; during *Stopping* it is disabled with a spinner. After the stop a short summary appears (below) |
| Bottom navigation | Map · Drive · Sessions · More |
| Banner (below the indicator bar) | One at a time, per SCR-13 |

States: *no profile* (map with an empty-state card "Add a profile to start
mapping" and a button), *incomplete profile* (the card "Choose your node"),
*idle*, *starting*, *running*, *stopping*, *error*. An error has ended the
session (FDS §5.1): a banner in the `stop` colour gives the reason with
*Edit profile* — or the button that helps, SCR-13 — and *Close*. The primary
control reads *Start*; pressing it closes the error and tries again.

**Summary after *Stop*** (FDS-2.1), in the place of the banners and below one if
there is one, on the map of every layout and in the drive view: the title *Mapping
stopped* with a cross, and "42 min · 12 km · 14 GW · 128 packets (3 without
position) · 86 sent". When something can be sent again, a row below it says "What
was not sent is kept on this phone" (or *computer*) with the button *Upload again
(42)*. When room is short, the words scroll; the row with the button stays in
sight. With letters larger than 1.3 times the button stands below its words.

Controls, indicator bar, legend and attribution never overlap one another; zoom
buttons, where shown, sit with the other map controls on the right.

**Gateway markers** (FDS-8.1, REQ-F-168/169) replace TTN Mapper's network
logo per gateway, which covered points and each other (EVAL-37): a small
symbol of about 14 dp with a 48 dp tap target, drawn below the measurement
points and shaped unlike them: a diamond, as points are round. *Received the
latest uplink*: filled with the level colour of that reception, outline in
the text colour. *Only earlier receptions*: outline only, neutral. Gateways
that would overlap are spread on a small circle around their position, each
joined to it by a hairline; at low zoom they become one symbol with the
count in a badge at its upper right corner, where a point on top of the
symbol does not hide it, and a tap on it zooms in. It takes the level colour
of the best latest reception among its gateways. The id label sits beside
the symbol from the zoom at which labels fit.

![map symbols by day and by night](gui/map-symbols.svg)

**Live view** (FDS-8.6, REQ-F-180/181), kept for the RF engineer, who
relates each point to the surroundings while still there: a new point
appears the moment its uplink arrives, at the place where it was sent —
usually a little behind the own position marker. A point whose position is
still provisional is drawn paler at its projected place and slides to its
final place in 200 ms, within 2 s of the uplink; it jumps when the system's
animations are switched off. The newest live point carries a neutral 2 dp
ring, 20 dp across, around the 12 dp point, until the next one arrives. Late
points have a dashed outline and never take the ring.

**Track** (FDS-8.7, REQ-F-202): a line of 3 dp with round bends, grey
(`#8a93a0`, on the night map `#79828e`), so that it is none of the level colours.
It lies below lines, gateways and points, and ends at the own position.

**Map layers** (FDS-8.1, FDS-8.2, REQ-F-061…067, REQ-F-202), the sheet of the layers
control:

![map layers sheet by day and by night, the map with these layers, About](gui/phone-screens-3.svg)

- *Behaviour.* The sheet leaves the upper part of the map visible and does
  not dim it, so that every change shows at once; while follow is on, the
  own position moves to the visible part. A swipe down, the cross or *Back*
  closes it, on the desktop also *Escape*. There is no *Apply*. Desktop: a card
  on the map beside the controls; kiosk: a card in place of the four tiles, so
  that the map and *Stop* stay free; phone on its side: a card at the right.
- *Base map.* Four small pictures: *Standard*, *Grey*, *Night* and *Own
  map* (FDS-8.2); the chosen one has a tick. On the kiosk they stand two by
  two, 44 px high (8 mm on its 7-inch display), with the name beside the
  picture: below a quarter of the width no name fits in its large letters,
  and at 64 px the sheet would not fit above *Stop*. *Own map* opens the settings of
  the source as long as none is entered. While the app shows its dark
  theme, *Standard* is drawn like *Night*, so that the map does not dazzle
  at dusk; the tick stays on *Standard* (GUI-OP-12).
- *On the map.* Five toggles with a tick box, so that colour is not the only
  cue: *Points*, *Lines* and *Track* beside each other, *Gateways* and *Legend*
  below them; a third row would not fit above *Stop* on the kiosk. As the choice survives a
  restart, a map without points could look broken: while *Points* is off, a
  line below the indicator bar says "Your points are hidden" with *Show*.
- *Earlier sessions.* Says how many are shown and opens the session list
  (SCR-05) in its selection, with *Show on map*. Their points are smaller
  than those of the running session (8 instead of 12 dp), with a grey
  outline, opaque, and lie below them; they bring no lines or gateways
  (GUI-OP-11).

### SCR-03 Drive view

Dark surface regardless of theme at night, light in daytime (auto). Grid of
numerals: best RSSI (dBm) and SNR (dB) of the last packet as the two largest
figures in the text colour, with the level colour as a bar beside the RSSI
(a blue figure is unreadable at night, and the colour stands for the level,
which also counts the SNR), gateway count, packet age (counting up every
second), packets in session, session duration, upload queue. Link and GNSS
stand at the top as full-width bars with state colour, session and queue in
a bar above the primary control, all in the style *Drive bar* (24 sp). A
banner covers the lower numerals, never the bars or the control; it has only
buttons that act at once, such as *Retry now*, and none that leads to another
screen, because nobody edits a profile at the wheel: the map has them. Primary
control at the bottom, 96 dp on phones. No map. Rotates with the device; in
landscape the numerals form two rows, link and GNSS stand side by side, and at
the right session and queue stand one above the other over the primary control.

- *Room.* A long number, such as −138 dBm or an age of 59 min, becomes smaller before
  anything is cut off. In a bar the profile's name gives way to the state, and is
  left out when nothing of it could be recognised. The letters follow the font
  size of the system up to 1.3 times, because they are nearly twice as large as those
  of the other screens already; a banner follows it wholly.
- *Before the first packet* a small dash stands in place of each figure, and what is
  missing for a start (*Add a profile to start mapping*) over the lower ones.
- *At night* (FDS-12.3) the navigation below is dark as well: a white bar would
  dazzle as much as a white screen.
- After an error the duration stands still at the end of the session.

### SCR-04 Statistics

Cards: *Session* (packets with/without position, duration, distance, unique
gateways), *Signal* (best/worst level, histogram of the seven classes of the
legend as horizontal bars in legend colours with counts), *Gateways* (table:
id or description, receptions, best level, max distance; sorted by distance
or level; tap → SCR-12), *Upload* (for each target that was used, under its
name — *ttnmapper.org*, *my server* — the counts sent, waiting, rejected,
expired and discarded, with *Retry now* and *Discard* while the session runs
and *Upload again* after it, and *withheld* with a count per reason — e.g.
*accuracy over 15 m: 7* — without actions), *Nodes* (each node heard: id or
EUI, uplinks, *mapped* or *not mapped*, and for a mapped node whose position
its points take; with packets without position the reason; with a node not
mapped, the link *How to set up an application*, FDS-1.7).

### SCR-05 / SCR-06 Sessions and session detail

![phone wireframes: sessions, profiles, diagnostics, gateway sheet](gui/phone-screens-2.svg)

The session list shows the newest session first, a running one on top,
marked *mapping now*. A row has the start date and time (local), duration
and distance, the profile's name, the points and the packets without
position, and the upload state twice: as a compact bar (sent, waiting,
rejected, and a neutral grey segment for what is not sent: expired,
discarded, withheld) and in words, so that colour is never the only cue.
When both targets were used each has its own line, with its name. *Kept on
this phone* without a bar means that nothing was queued for any target. An
interrupted session says *interrupted*. Overflow of a row: *Upload again
(n)* where it applies (FDS-10.2), *Export*, *Delete*; the running session
has no *Delete*. Holding a row starts the selection of several for export,
deletion and *show on map*.

Detail: a static map preview of the session's points with *Show on the map*,
a summary, the upload state per target with the reasons for withholding and
the button *Upload again (n)* when points were not sent (FDS-10.2), and a
link to all statistics (SCR-04). The *Export* card has the choice CSV or
GeoJSON. GeoJSON shows the switch *Include the driven route* (off by
default), which adds the route as a line (FDS-7.2), with the caption "shows
exactly where you went". *Delete* and *Export* stand at the bottom; *Delete*
asks for confirmation and names the uploads that are lost with it.

### SCR-07 / SCR-08 Profiles and profile editor

Profiles list (see wireframe): name, type badge (`TTS`/`CS4`, with *proxy*
for proxy profiles), host, node count, active radio button, TLS lock icon
with *encrypted* (or an open-lock warning icon with *not encrypted* for
acknowledged plaintext). An incomplete profile (FDS-1.1) reads *no node yet*
and offers *Choose a node*, which opens the listening step of the onboarding
(§6). The overflow of each profile holds *Edit*, *Duplicate*, *Export*,
*Show QR code* and *Delete*; the active profile cannot be deleted while a
session runs. *Import* and *Add profile* stand at the bottom. Editor (see
wireframe): type selector at the top (disabled when editing), then the
type-specific fields of FDS-1.2/1.3; the secret field is hidden by default,
and a small eye icon at its end shows the content and hides it again
(content description *Show* / *Hide*); keyboard suggestions and
autocorrection are off in it; a key whose form differs from the known form
is flagged below the field without blocking *Save* (FDS-1.2, REQ-F-170,
REQ-F-171); outside the editor the secret shows only as *set* or *not set*;
the derived topic is shown read-only with *Edit topic* when all settings are
shown; *Test connection* runs FDS-1.4 and shows a stepper (resolve → connect
→ TLS → authenticate → subscribe → message) with the failing step
highlighted; *Save* is enabled once required fields validate. The group
*More options*, open when all settings are shown (FDS-12.2) or one of its
fields is filled, else closed, holds the certificate authority (*Choose a
file*, then its subject and *Remove*), the username, the topic prefix and, for
The Things Stack, the port.
Below the nodes stand *Contribute to ttnmapper.org* and, when a custom
endpoint is set up, *Send to my server*. While a session runs, nodes and
these two switches can be changed at once; saving another field asks to stop
first (FDS-1.1).

A profile without its key reads "The key of this profile is missing" and offers
*Enter the key*; one of the provisioning file reads *set by the settings file*
and has only *Duplicate*. When something is missing for a start, the card on
the map (SCR-02) has a button that leads there: *Add profile*, *Choose a node*
or *Enter the key*. A profile that was opened with *Choose a node* is saved with
the choice, without passing the form.

The foot of the form stays in reach, also above the keyboard of a phone. While
*Save* waits for something it says so: "Still to fill in: API key, Application
id". A field shows what is wrong with it once the user has left it. *Save* asks
"Stop mapping and save?" where FDS-1.1 says so, and names the measurements that
will not be sent when an upload is switched off. *Back* asks "Discard your
changes?" after a change, because a console shows a new key only once. *TLS* off
asks "Connect without encryption?" first (FDS-1.2). On a wide window the list
and the form keep to a column of 640 dp, and the sheets stand in the middle. With
large letters the application id and the tenant id stand below each other.

**ChirpStack** (FDS-1.3) has one field more: *Network name*, directly above
*Contribute to ttnmapper.org*, with the caption "The name of this network on
ttnmapper.org. Fill in the same name as in the header TTNMAPPERORG-NETWORK
when ChirpStack already sends to TTN Mapper; otherwise choose a name that
only your network uses." While it is empty the switch is off, disabled, and
reads "First fill in the network name".

**All nodes.** The field *Nodes* ends with the switch *All nodes of the
application that send their own position* (FDS-1.2). Its caption says that
nodes without GPS are added by hand, since their points take the phone's
position. While it is on, the list below it shows the nodes added by hand.

Linking a The Things Stack profile (FDS-1.2, ADR-0011): the form shows the
host presets first and the API key field second, with the caption "Paste an
API key from the console — the app fills in the rest". After a paste a
status line under the key shows the lookup: a spinner, then for example "Key
of application *my-app* — may read uplinks" (ok) or one of the messages of
FDS-1.2 (warn); application id and tenant appear filled but stay editable.
After a successful *Test connection* a checklist "Nodes heard" offers the
ids or EUIs of the nodes that sent uplinks during the test, with the caption
"Select nodes that travel with you, or that send their own position" and the
link *How to set up an application*. It opens the help sheet of FDS-1.7, a
bottom sheet with its five points; the hint of FDS-1.7 is a dismissible
banner on the map (SCR-02), shown once per session, with the same link.

**Where a node's points go** (FDS-4.6, REQ-F-190). In the *Nodes heard* list
and in the *Nodes* field of the editor each node has a second line: *takes
this phone's position* or *sends its own position*. A tap on that line opens
a sheet with the two choices, each with one sentence that says when it fits:

![the position sheet, the map while only nodes with GPS are mapped, the hint when a node's position is missing](gui/node-position.svg)

- *This phone's position* — "For a node without GPS. It has to travel with
  you." On the desktop and the Pi: *this computer's position*.
- *The node's own position* — "For a node with GPS. It may be anywhere; your
  phone's position is not used." Under it the position of its last message,
  or the reason why there is none, and the link *What the node has to send*
  (step 5 of the help sheet).

The app has already set the choice that fits the messages, so most users
never open the sheet. The hints of FDS-4.6 are dismissible banners on the
map (SCR-02). While only nodes with GPS are mapped, the map shows no own
position, *Follow* follows the newest point, and the GNSS indicator reads
`node · 9 sat`.

Proxy profiles (FDS-1.8, ADR-0013): the type selector offers *The Things
Stack via proxy* and *ChirpStack via proxy*. The form shows the proxy
address, the stream code in a secret field with the caption "Paste the
stream code from the proxy's operator, or import its QR code", and the
nodes; the *Test connection* stepper reads resolve → connect → TLS →
stream code → uplinks, and the outcomes of FDS-1.8 appear under it.

*Export* and *Show QR code* (SCR-07 overflow) each have an *Include key*
checkbox, off by default; ticking it shows a brief warning ("Anyone with
this file or a photo of this code can read your application's uplinks") with
*Include* and *Cancel*. *Import* offers *Scan a QR code* (phone) and *Open a
file*. The scanner is a full screen with the camera's picture, a frame and
*Open a file instead*. Android's question about the camera comes when it
opens for the first time, with one line above it that says why; after a
refusal the screen says that scanning needs the camera and offers *Open a
file* and *Open the phone's settings*. A code or file that holds no profile
gives "This is not a Things Mapper profile" and scanning goes on. A device
without a camera has no choice there: *Import* opens a file at once. A valid
one shows a confirmation sheet with the profile's fields, *Key included:
yes/no*, and the source, before *Save*; a profile without encryption asks
for the acknowledgement of FDS-1.2 there.

Below *Include key* a line says what the choice means: "The key stays here" or,
as a warning, "Anyone who has this can use the key". The code is black on white
in every theme, with a white edge of four squares, and changes at once with the
choice; on the kiosk the text stands beside it. The confirmation reads "Save this
profile?"; its fields scroll and the buttons stay in reach. Above them stands what
happens with the key: "The app stores the key apart from the profile. Delete the
file when you no longer need it", "After saving, the app asks for the key" (the
editor then opens), or for ChirpStack "Fill in the password afterwards, if the
server asks for one". A refused file gives a question with the reason, the name of
the file, *Close* and *Open another file*. *Import* and *Export* are not on the
kiosk. The certificate authority of the editor reads "That file holds no
certificate" when nothing in the file can be used, and keeps the one it had.

On a phone *Share* stands before *Save as a file*, here and in the sheet of the bug
report (SCR-10). It opens the share sheet of the system and closes ours; when that
does not work it reads "The file could not be shared."

### SCR-09 Settings

![settings: the overview, its pages, and the position sheet](gui/phone-screens-4.svg)

The destination *More* of the bottom navigation: the groups of FDS-12.2,
*Statistics* and *Diagnostics*, one row each. Every row shows its current
state in a second line, so that most questions are answered without opening
it. At the top stands the switch *Show all settings* (FDS-12.2), with the
caption "Every parameter, for engineers"; a group with hidden settings ends
with "4 more settings" and *Show all*. Destructive items (clear tile cache,
delete all data) sit in a separate *Danger zone* group with confirmation
dialogs stating the consequence; it stands below the overview. The
installation id is shown read-only in the *Upload* group (and in *About*) as
a monospace line with a *Copy* action and the caption "Marks the uploads of
this installation"; there is no reset (FDS §3.8). *Delete all data* names
what goes, profiles and keys included, and states that the installation id
is kept (FDS-6.4); it is disabled while a session runs, with the caption
"possible after you stop mapping". On the page *My server*, the switch *Send
measurements that fail the upload check* is off by default. Switching it on
opens a short dialog with the warning text of FDS-10.5 and the actions *Send
anyway* and *Cancel*; while it is on, the switch row carries a warning icon
and the caption "Sends measurements that ttnmapper.org would reject"
(REQ-NF-007).

**Pages.** Each group opens a page of its own; *Profiles*, *Statistics*,
*Diagnostics* and *About* are the screens of that name. A setting has a
plain name and, where the name does not say it all, a line on what it does:

| On the screen | In this design |
|---|---|
| *Contribute to ttnmapper.org* | upload consent |
| *My server* | custom endpoint |
| *Oldest position to use* | freshness window |
| *Late after* | live threshold |
| *Warn about accuracy* | accuracy warning threshold |
| *Merge duplicate packets* | duplicate merge |
| *Nothing heard for* | *no packet for N minutes* |

On *Map* stand the choices of the *Map layers* sheet (SCR-02) again, with
*Follow rotation* (FDS-8.4). *Storage* shows how full the storage is. A
switch or a choice works at once. Only the fields of *My server* — URL,
authorisation, format and headers — are taken over together, with *Save*, so
that nothing is sent to a new address with the old key.

The page *My server* also holds (FDS-10.4,
[ADR-0012](adr/ADR-0012-standalone-survey-tool.md)):

- **URL** as a secret field (REQ-F-170), because some services put a token
  in the path;
- **Payload format** as two choices, *TTN Mapper* (default) and *The Things
  Stack uplink with position*, with the caption "Only measurements of The
  Things Stack profiles are sent in this format" (FDS-10.6);
- **Headers** as a list of name and value rows with *Add header*; values are
  secret fields; the caption explains that `{experiment}` in a value is
  replaced by the session's experiment name.

No list of services and no example URL of a real service is shown
(REQ-C-013).
Switching it off needs no dialog. When the provisioning file sets the switch
(desktop and Pi, FDS §3.7), the row is read-only, keeps the warning icon and
adds the caption "Set by the provisioning file".

**Position source** (FDS-4.1, REQ-F-030), one form for the settings and for
step 4 of the onboarding on the desktop:

- *Where does the position come from?* Phone: *This phone's GPS* or *Fixed
  position*; in the variants `play` (TDS-9.5) between them *Google Play
  services*, with "GPS together with Wi-Fi and the mobile network. What Google
  receives for it follows from the location settings of your phone." Desktop and Raspberry Pi: *GPS receiver* (on a shield or on
  USB) or *Fixed position*.
- The fields of the choice: the port, from a list with plain names (*Shield
  (GPIO)*, *USB: …* with the name of the device), and the speed (9600); or
  latitude, longitude and altitude (above sea level) with *Use the centre of
  the map*.
- A status card that follows the form at once: *4 m · 11 satellites · 1 s
  old* with the coordinates, or what is wrong — *receiver not connected*,
  *no right to read this port*, *port in use by another program*, *no data
  on this port at 9600 baud*, *connected, no position yet*; on a phone
  *location not allowed*, *location off*, and *Google Play services do not
  work on this phone*.
- On a phone whose own GPS is the source, below the card the switch *Approximate
  position while GPS is searching*, off by default, with "For the map only: a circle
  around where you are, from the Wi-Fi and the mobile network nearby. Google or the
  maker of your phone works it out and may receive data for it." On the map it is a
  circle with an edge, without the dot or arrow of an exact position.

**Uploads.** *Wi-Fi only* carries the caption "Waits until there is Wi-Fi or
a cable. A mobile router counts as Wi-Fi." Switching the consent, a
profile's switch or the custom endpoint off while measurements wait opens
the dialog of FDS-10.1: "42 measurements are waiting and will not be sent.
Switch off?" with *Switch off* and *Cancel*.

**Experiment.** The switch names the session it is for: "The next session is
an experiment". It is off again after that session. While it is on, a field
for the name stands below it; the help says which name an empty field gives.

**As built (WP-2.11).** The overview is *More* on the phone and *Settings* on
the desktop and the kiosk. *Profiles* is its first row on the phone and the
kiosk; the desktop has it in the navigation. A page has *Back*, and *Back* of
the phone and *Escape* do the same.

- *Map* also has the room that the stored tiles take, with *Clear*, which asks
  first, and with *Show all settings* how much room they may take and *Own map*.
- *Own map*: the address as a secret field, the subdomains when the address has
  `{s}`, the name of the source, the lowest and highest zoom, and the switch
  "I may use this map" for the terms of the provider. *Save* also chooses the
  map. No example of a real service is shown (REQ-C-013).
- *Port* and *Speed* are lists that open with a tap. The list of ports follows
  a receiver that is plugged in within 2 s. The status reads "4 m · 11 sat ·
  1 s ago".
- Leaving *My server*, *Own map* or a fixed position with something typed and
  not taken over asks "Discard your changes?".
- The question of FDS-10.1 reads "Switch the upload off?" with "Measurements
  that will not be sent any more: 42", and *Switch off*. Another payload format
  asks the same when waiting measurements do not fit it.
- *Alerts and sounds* (a phone only, WP-2.12) has below *For each packet* the switches
  *Sound*, "Not while your phone is on silent or in a call", and *Vibration*,
  "Not while your phone is on silent". The row of the overview reads "sound ·
  vibration", or "off".
- *Display* has on a phone, below the theme, the group *Screen* with the switch *Keep on
  while mapping*, "As long as the app is in front. Uses more battery."
- What the provisioning file sets is grey, with "set by the settings file".
- The kiosk has no *Copy* for the installation id, as there is no other program
  to paste it in. Its text fields need a keyboard until WP-3.1 brings the touch
  keyboard.

*Diagnostics* (phone and kiosk) and *About* are its last rows.

Still to come, each with the function behind it: *Statistics*; *Storage* with *Delete all data* and the *Danger
zone* (WP-2.13); the alerts, the choice of a sound and the desktop on *Alerts and sounds* (WP-2.14); keep screen on on the desktop (WP-2.14), units and the
language in *Display*. A row for something that does nothing yet is not shown.

### SCR-10 Diagnostics

Counters as a compact grid: received, parse errors, dropped, queue,
reconnects, and per target sent, failed and withheld (with the reason in the
detail). Card *Position source*: the source, its state, the coordinates,
accuracy, satellites and age, and HDOP when the source gives it. Card
*Delay*: median and 95th percentile of the delivery delay in this session,
and the number of late packets. Event list newest first with filter chips
(link, GNSS, upload, parse), each event in words with its cause and local
time. *Log level* is on the page itself, one of the settings that *Show all
settings* shows. *Export bug report* has a checkbox
"include last raw messages (redacted)"; the redaction is explained on the
same screen. The screen shows local time; the files of the report use UTC,
and say so.

**As built (WP-2.11).** The figures are those of the session that runs, or of the
last one since the app was started; before the first, the page says that there was
none. Each target has a card with sent, waiting, failed and withheld, the reasons
of the last, why it pauses, and its last answer. The filter chips are *All*,
*Connection*, *Position*, *Upload* and *Messages*; what concerns the app itself
or a whole session shows under *All* only. A day has its date above its events.
An event has its title in the language of the user, and below it the detail in
English, as it stands in the log (FDS-13.1). Single uplinks and uploads are
counted and are no events, so the list has fewer than a drawing may suggest.
*Log level* names the folder of the log, and is not there on a system where the
app keeps no log.

*Export bug report* opens a sheet: what is in the file, that the app sends it to
nobody, "Include the last raw messages" with "They tell where your nodes and
gateways are" (off each time), what is taken out, and *Save as a file*. The kiosk
has no place for a file until it writes to a USB stick (WP-3.1).

The rows of the indicators lead here: *Connection* and *Upload* with their
filter, *Packet* with *All*. *Connection* without a profile leads to the
profiles, and *Position* to the setting *Position source* on the desktop and the
kiosk, and here on the phone. So does *Details* of a banner (SCR-13).

### SCR-11 About

One page (drawing: [gui/phone-screens-3.svg](gui/phone-screens-3.svg)), from
top to bottom:

- app icon (§2.5), name, version and edition;
- the installation id with *Copy*, as in SCR-09;
- *Privacy*: what is stored, what is sent and to whom, on a page of the app
  that also reads without a connection (REQ-NF-023); in the variants `play`
  it has a part about Google Play services, and on a phone one about the
  approximate position;
- *User guide* and *Source code*, which open the browser and carry an arrow
  pointing out instead of a chevron;
- *Report a problem*, which opens Diagnostics (SCR-10) with its bug report;
- *Libraries and map data*: the third-party notices, generated per release
  (REQ-NF-024);
- the licence: copyright, what the user may do, no warranty, the origin in
  TTN Mapper with its author's permission, and *Read the licence* with the
  full text and the additional permission. The GPL requires these notices in
  an interactive program (GPLv3 §5 d), so they stand on the page itself.

**As built (WP-2.11).** About is the last row of the settings, on every
platform; *Back* leads there. The kiosk has no *Copy* and no *Report a problem*,
and shows *Source code* as a QR code with the address, as the other platforms do
when no browser opens. *Libraries and map data* lists what is in the app on that
platform, each with its authors and its licence; a tap opens the text. The texts of
licences are in English, as their makers wrote them. The list is kept by hand; a
test fails when a library in the package is missing in it. Still to come: *User
guide* and the generated notices (WP-2.18), the edition (WP-2.16).

From release 1.2 the page also holds *What's new* (FDS-18.3), *What Things
Mapper costs* (§5b) and the entries of §5a.

### SCR-12 Gateway sheet

Bottom sheet (phone; the gateway stays visible above it and carries a ring),
side card (desktop), overlay card (kiosk): id with the symbol of the map,
EUI, network, description, distance and bearing (with an arrow rotated
relative to heading), the latest packet's level and SNR, receptions this
session, best level with colour swatch, first/last seen, location source;
*Show on map* centres the map on the gateway.

### SCR-13 Alerts and dialogs

**Banners** share one place: below the indicator bar on the map (phone, desktop,
kiosk) and over the lower numerals in the drive view. One banner shows at a
time. When several apply, the first of this order shows, with the number of
the others (*1 of 3*); a tap on the number opens them as a list. Buttons
stand below the text, the cross at the upper right. A banner of one line, such
as *Your points are hidden*, has its button beside the text, and no cross where
the table names none.

| Order | Banner | Text | Buttons | Goes away |
|---|---|---|---|---|
| 1 Errors | The session ended | "Mapping stopped: the server refused the key.", "… the proxy does not answer.", "… location access was withdrawn.", "… the storage is full." | *Edit profile*, *Allow location* or *Sessions*, whichever helps; *Close* | with *Close* or *Start* |
| 2 Link | Link down > 30 s | "No connection to Van for 2 min" (the name of the profile), "The app keeps trying." | *Details* | by itself; the cross hides it until the next time |
| | Certificate not accepted | "The certificate of chirpstack.lab.example is not accepted", "It is for lab.example, issued by Home CA. The app keeps trying." In place of *Link down* | *Edit profile* | by itself; the cross hides it for this session |
| | Messages that cannot be read (FDS-3.4) | "Messages arrive that the app cannot read", "Check which network server the profile is for." | *Edit profile* | by itself; the cross hides it until the next time |
| | No packet for N min | "Nothing heard for 5 min" | *Details* | by itself; the cross hides it until the next time |
| 3 GNSS | GNSS lost > 30 s | "No position for 40 s", "New points have no place on the map." | *Position source* (desktop, kiosk) | by itself; the cross hides it until the next time |
| 4 Upload | A target pauses (FDS-10.2) | "Uploads to ttnmapper.org are paused" or "Uploads to your server are paused", with the reason and "Your measurements are kept." One for each target | *Retry now*, *Details*, *Edit endpoint* (own server) | when the pause ends, or with the cross |
| 5 Hints | Interrupted session (FDS-2.5) | "Mapping was interrupted at 14:32. 42 points are still being sent." | *Open session* | with the cross |
| | Database size (FDS-6.3) | "Sessions take 512 MB." | *Sessions* | with the cross, until the next start |
| | Node hints (FDS-1.7, FDS-4.6) | as there | as there | with the cross, once per node and session |
| | Points hidden | "Your points are hidden" | *Show* | when points show |
| | Mistakes in the settings file (FDS §3.7) | "The settings file has mistakes" with a line for each | | with the cross, until the next start |
| | Keys in a file (TDS-5.4) | "Keys are stored in a file" and why | | with the cross, for good |
| | The upload check is overridden in the settings file (FDS-10.5) | that failing measurements are sent as well | | with the cross, until the next start |

A time in a banner goes in steps of 10 s, and from a minute on in minutes. A
screen reader tells a banner once, not every step. A profile of the provisioning
file has no *Edit profile*. After an error of the storage no button helps. A node
that turned out to send its position reads "tracker-7 sends its own position", "Its
points now appear there." with *Undo*.

*As built (WP-2.11).* *Details* opens the diagnostics (SCR-10) with the events the banner
is about. On a phone *Allow location* opens the step *Permissions* (§6), and a notice says once
that mapping goes on without notifications (WP-2.12). Still to come: *Sessions*,
*Open session* and the banner on the database size with the sessions (WP-2.13).

The cards *Ready to map*, *Choose your node* and "Add a profile" (§6, §10)
are not banners: they show only on a map without a session, below a banner
if there is one. The same place tells after *Start* what else is missing: the
key of the profile, the position source, or a build without a module for this
kind of server.

When the app itself cannot open, the window says so in place of everything
else: that it is running already (FDS-2.5), or that its files cannot be opened,
with the reason of the system.

**Dialogs** ask before something that cannot be undone or that leaves the
phone: switching an upload off or *Discard* with measurements waiting
(FDS-10.1); deleting sessions, a profile or all data; exporting with a key;
the override of the upload check; a connection without encryption; *Exit*
and *Shut down* on the kiosk. The title is the question, the button names
the action (*Delete*, *Switch off*), never *Yes* or *OK*, and *Cancel*
changes nothing. *Stop* asks nothing, except with the `Space` key on the
desktop.

### SCR-20 Desktop / tablet main

![desktop wireframe](gui/desktop-main.svg)

Left rail (Map, Sessions, Profiles, Statistics, Diagnostics, Settings), map
in the centre with the same indicator bar and controls as SCR-02 plus
zoom buttons, right side panel (320–400 dp) with three tabs: *Live*
(last-packet card with all receptions — each with the symbol of its gateway
in the level colour, RSSI and SNR — and the packet's upload state — e.g.
*not uploaded: accuracy 23 m*; session card; position card), *Statistics*
(SCR-04 content), *Gateways* (sortable table). The primary control stands
below the tabs, so that it is visible on all three (principle 1). A status
bar at the bottom shows profile, database size, tile cache and version; the
attribution stays on the map. Keyboard: `Space` toggles start/stop (with
confirmation on stop), `F` follow, `L` layers, `+/-` zoom. So far (WP-2.11) the
panel shows *Live* without the upload state of the packet, and the status bar
the profile and the version; the tabs come with their content (WP-2.13,
WP-2.14).

### SCR-30 Raspberry Pi kiosk

![kiosk wireframes](gui/pi-kiosk.svg)

Landscape 800×480: map on the left (≈ 500 px), a 300 px column on the right
with four tiles (RSSI with the level as a colour bar, SNR, gateways, packet
age) in the style *Kiosk tile*, a session row in the style *Kiosk row*, and the
primary control (full width, 84 px). The indicator bar of §2.4 stands at the top over
the whole width, 48 px high, and folds out in pairs; it replaces the status strip of
24 px and the Link and GNSS rows of the column. At its right end stand the clock, and on
the battery of a UPS a battery symbol with the time
(FDS-15.4, after release 1.1). The gear is a round control of 64 px at the lower left of the map
(opens the settings sheet), the layers control one at the lower right. Above
that stand *plus* and *minus*, also of 64 px, which go to the next whole zoom
level; two fingers and a double tap zoom the map too (TDS-7.3). The re-centre control, when it
shows, stands above *plus*. All
targets ≥ 64 px; tiles and rows are displays, not controls. Night theme
automatically between sunset and sunrise or by setting (FDS-12.3); by day the
same layout in the light colours. After release 1.1 the group *Display* of
the settings sheet also has *Dim the display at night* with a slider from 10
to 100 % (FDS-15.5).

*Settings sheet* (FDS-15.1), full screen with a large *Back to the map* at
the top left: the groups of FDS-12.2 as rows of 64 px, *Sessions* first —
list, detail, *Upload again* and export to the USB stick, whose name is
shown, or "No USB stick found" — and at the bottom *Exit* and *Shut down*
side by side. Each asks for a confirmation: "Shut down this Raspberry Pi?
Mapping stops first." with *Shut down* and *Cancel*.

*Touch keyboard* (REQ-F-130): part of the app, shown as soon as a field is
chosen, over the lower half of the screen, with the field above it. Keys are
at least 64 px high and, in landscape, about 72 px wide: three rows of
letters, a row with *Shift*, *123*, space, delete and *Done*; the second
page has digits and the symbols that occur in keys, hosts and topics (`. - _
/ : @ + #`); a number field shows digits only. A secret shows the last
character for one second, or all while the eye is on.

*Links* — user guide, source code, the attribution — open a card with a QR
code and the address as text, because there is no browser. *Start error*
(FDS-15.2): a full-screen page with the file, the line number and the reason
in words, *Try again* and *Shut down*. *Error during a session*: the banner
of SCR-13 with "Next attempt in 9 minutes" and *Try now* (FDS-2.4).

### SCR-40 / SCR-41 Android Auto (Paid edition only)

![car wireframes](gui/android-auto.svg)

SCR-40 `MapWithContentTemplate`: the app draws the map (follow mode always
on, no manual pan; host-provided zoom/pan gestures where the host allows
them) with points, lines and gateway markers; the content pane (host-drawn
list) shows rows *Link*, *GNSS*, *Last packet*, *Session*, *Upload* with
their state colour as row icon (*Last packet*: a square in the level
colour); the action strip offers *Start/Stop* and *Profiles* (opens a
`ListTemplate` of saved profiles, selection only, with the switch *Sound for
each packet* as its last row). Night mode and colours follow the host
(`isDarkMode`). SCR-41 fallback (IoT category): `GridTemplate` with six
tiles (RSSI, SNR, gateways, age, GNSS, link) and the same two actions; the
GNSS tile is there because a lost position makes a whole drive worthless; a
second screen, a `ListTemplate`, lists the last 10 packets ("−97 dBm · 3 GW
· 12 s ago"). Both use the same view model as the phone's drive view.

## 5a. Editions: ad slots, upgrade entry and import (FDS-17)

Applies to the **Free** edition unless stated otherwise
([ADR-0007](adr/ADR-0007-editions-and-monetisation.md)). The Paid edition
shows the same screens without ad slots and without the upgrade entry, and
adds Android Auto (SCR-40/41). Desktop and kiosk builds never show ads.

*Timing* ([ADR-0012](adr/ADR-0012-standalone-survey-tool.md)): the screens of §5a and §5b come with release
1.2. Release 1.0 is the Free build without advertising code: the reserved
slots stay empty, and there is no start screen, upgrade entry, cost page,
yearly card or support screen.

![free edition wireframes](gui/free-edition-ads.svg)

### Ad slot appearance

- Container: `surface-2` background, 1 px `outline` border, 8 dp corner
  radius, full content width with 8 dp margin; height 50 dp (phone) or
  90 dp (tablet).
- A 12 sp label **Sponsor** in the top-left corner, so the banner can
  never be mistaken for app content or a control; banners never imitate app
  controls.
- Sponsor banners are static images; the content description is
  "Advertisement: <alt text>".
- A slot that has nothing to show collapses completely — no placeholder,
  spinner or error text (FDS-17.2).

### Positions (summary of FDS-17.2)

| Screen | Free edition slot | While a session runs |
|---|---|---|
| SCR-02 Map (phone) | floating below the indicator bar, ≥ 48 dp away from Start and the map controls | **collapsed** — the map regains the space, the Start/Stop control does not move |
| SCR-03 Drive view | none | — |
| SCR-04/05/06/07/09/10/11 secondary screens | bottom of the content, above the bottom navigation | shown |
| SCR-20 expanded layout (tablet) | top of the side panel on *Statistics* and *Gateways*; on *Live* only while idle | as left |
| Onboarding, profile editor, sheets, dialogs, notifications, SCR-14…17 | none | — |
| Car (SCR-40/41) | not present in the Free edition | — |

### Upgrade entry (Free)

The first row of *Settings* and a card in *About*: title *Get the ad-free
edition*, subtitle *Includes Android Auto · €6 once*, opening the
Paid edition's store listing. Apart from the start screen (SCR-14) the Paid edition is promoted nowhere
else — no other pop-ups or reminders, nothing on the map, drive view or in
notifications.

### Become a sponsor (both editions)

*About* contains *Become a sponsor* (opens the sponsoring page on the
project site) and *About sponsor banners* (two sentences: banners come from
the project's own sponsor list, nothing about you is shared).

### Paid edition specifics

- Edition badge on the launcher icon and the edition in *About*
  (name and badge: GUI-OP-5).
- First start with the Free edition installed: dialog *Import from Things
  Mapper (Free)?* listing what is transferred (profiles without keys,
  sessions, pending uploads, settings) and that API keys must be re-entered;
  buttons *Import* and *Not now*; the action stays available in *Settings*.
  After the import, profiles that need a key show a key icon in SCR-07.

## 5b. Start screen, costs and support (FDS-17.5, FDS-18)

![support and cost wireframes](gui/support-and-costs.svg)

### SCR-14 Free start screen

Full screen, light or dark theme, no sponsor content. From top to bottom:
app mark, *Things Mapper — Free* and one line *All mapping functions, free
of charge*; a card *The Paid edition — €6 once* with three check marks (no
sponsor banners, no start screen, Android Auto in your car) and a note that
data can be imported; the primary button *Buy the Paid edition* and the
secondary button *Continue with Free* (equal size, both active at once, no
countdown); a text link *What does Things Mapper cost to keep going?* to
SCR-15. The system back gesture equals *Continue with Free*.

### SCR-15 What Things Mapper costs

A scrollable page from *About*: date of the figures; card *This year: €X*
with the cost items; card *Covered so far: Y %* with one segmented bar
(Paid sales, supporters, sponsors) and *Investments still to recover*; a
card stating that development time is volunteered; buttons *Support Things
Mapper* and *Become a sponsor*; link to all figures (doc 08). Numbers use
tabular figures; the bar has a text equivalent for screen readers.

### SCR-16 Yearly thank-you card

A centred dialog over the screen the user is on after *Stop*: *Thank you
for mapping!*, four of the user's own numbers of the last 12 months, the
cost line, and two equal buttons *Support* and *Not now*. Shown at most once
a year, only while standing still (FDS-18.4).

### SCR-17 Support Things Mapper

Explanation paragraph (including the Dutch saying *voor niets gaat de zon
op*, translated in English builds), the yearly supporter option highlighted,
three tip options, the note that the store handles payment, and links
*Restore purchases*, *Manage subscription* and *What Things Mapper costs*.
In `foss`, desktop and kiosk builds the products are replaced by one button
*Support on GitHub Sponsors*.

### Tone

Thank, explain, never blame; no exclamation marks except in *Thank you for
mapping!*; no red colours, no countdowns, no "last chance" wording
(ADR-0008 D7). Texts are reviewed in English and Dutch (GUI-OP-7).

## 6. Onboarding (SCR-01)

![onboarding wireframes](gui/onboarding.svg)

Four full-screen steps with a progress bar, *Step n of 4* and a back arrow,
per FDS-12.1. Goal: after the last step one press of *Start* starts mapping.
In TTN Mapper the first press was lost behind three dialogs (EVAL-35), the
first screen gave no hint what to do (EVAL-34), and the key had to be
entered in a field that changed it (EVAL-36).

1. **Welcome** — a map with coloured points shows the result; two sentences
   say what the app does; *What you need* lists the node, its application
   and the key, so that nobody starts without them. In the Free edition it
   also carries the start-screen notice (SCR-14).
2. **Your data** — what is kept on the phone, then the question *Contribute
   to ttnmapper.org?* with what that service receives for each point, and
   two equal answers. *No, keep everything here* is set until the user
   changes it. *Yes, send my points* carries the line "Things Mapper cannot
   take back what was sent". Below them: where to change it, and the privacy
   page. Without the ttnmapper.org target the question is absent.
3. **Connect** — one question per screen:
   - *Where does your node send its data?* The Things Network (or another
     The Things Stack), ChirpStack, or *I have a profile* (QR code or file).
     One tap leads on.
   - *Get an API key* — server, four numbered steps in the words of the
     console, *Open the console*, and the secret field with a large *Paste*
     button. The check of the key's form and rights appears under the field
     (SCR-08). For ChirpStack this screen is the form of SCR-08 without the
     nodes.
   - *Now let your node send* — what works so far has a check mark; the
     nodes that are heard appear in a list, none of them selected, each with
     *sends its own position* where that is so (SCR-08). The button counts:
     *Use 1 node*. As long as none is selected, the button is replaced by
     the two ways out of the next screen: the nodes heard may all be someone
     else's.
   - *Connected, but nothing heard yet* (after 60 s) — no error colour: it
     says that this can be normal, gives three things to check, keeps
     listening, and offers *Enter the node id by hand* and *Continue, choose
     the node later*.
4. **Permissions** — two cards explain precise location and notifications
   before Android asks; the button names what comes next (*Allow location*).
   When the answer was not enough, the card says what does not work and the
   button offers the way out: *Switch to precise*, *Allow location* or *Open
   the phone's settings*; *Go on without* always works. The notification
   card says that mapping works without it. The location card is left out
   when every chosen node sends its own position (FDS-12.1). When the location
   is off in the whole phone, the button is *Location settings*. *As built
   (WP-2.12):* the step covers the screen, is called *Permissions*, and goes on
   to the start of the session by itself when it was opened by *Start*. On the desktop
   this step is *Position source* instead, with the form of SCR-09.

*As built (WP-2.12, second step).* The page scrolls under its title and the
buttons stay at the bottom, so that they are in reach on a phone on its side and
with letters of 200 %. On a wide window the page keeps the width of a form. The
picture of *Welcome* is drawn by the app, in the level colours, and is the same by
night. *Yes* and *No* are equal cards. When the key is stored already, step 3 has
*Continue* beside the field. *Listening* counts the time. A connection that fails
says why, with *Try again* and the two ways out.

The map then shows the card *Ready to map* with the name of the node (for a
node with GPS without the advice to take it along), until it is dismissed or
the first session starts. After *Skip for now* or *choose the node later*
the card is the empty state of §10. *Skip for now* is on the first two
screens of step 3; in steps 1 and 2 there is nothing to skip.

## 7. Theming

Light and dark colour schemes from §2.1; *auto* follows the system on
Android and desktop, and sunset and sunrise on the kiosk (FDS-12.3). The map
has its own base map as chosen in *Map layers*: *Standard* is drawn in the
*Night* rendering while the app shows its dark theme (GUI-OP-12), *Grey*,
*Night* and *Own map* stay as chosen. Level colours never change (§2.1).

## 8. Accessibility

- Every control has a content description (Android) / accessible name
  (desktop); the primary control announces "Start mapping" / "Stop mapping,
  running for 42 minutes".
- Minimum contrast 4.5:1 for text and 3:1 for state dots and icons in both
  themes; the state colours pass 3:1 on both surfaces, and their `-text`
  variants pass 4.5:1 for words in a state colour.
- Colour is never the only cue: an indicator that reports a problem has text or `!`; PB-only points differ in
  shape; the legend shows dBm values; alerts have icons.
- Text scales with the system font size up to 200 % on phone; the drive
  view and kiosk tiles use their own fixed scale.
- Focus order: indicator bar → map controls → primary control → navigation.

## 9. Localisation

All strings externalised (REQ-F-102); English source, Dutch first
translation; ICU plurals for counts; units and number formats from the
locale; layouts tolerate +30 % text length (the indicator bar shortens the profile's
name and then its texts, §2.4, tiles shrink the label before
the number). Dates and times appear in local time in the locale's format;
UTC appears only in files: exports, their names and the bug report.

**One word per thing.** The screens call the LoRaWAN device that is mapped a
*node*, never a *device*, and the machine the app runs on *this phone*,
*this computer* or *this Raspberry Pi*, so that the two are not confused.
Identifiers, exported files, the profile file and the design documents keep
*device* (`device_ids`, `DevicesHeard`), as the network servers do. Names of
other products, for example in the steps for the console, stay as those
products write them.

## 10. Empty, loading and error states

| Screen | Empty | Loading | Error |
|---|---|---|---|
| Map | "Add a profile to start mapping" card; with an incomplete profile (FDS-1.1) "Choose your node" | tiles show a subtle grid while loading | banner with reason and action |
| Sessions | "No sessions yet — press Start on the map" | skeleton rows | "Could not read the database" with *export logs* |
| Statistics | "Statistics appear after the first packet" | spinner in card | — |
| Profile editor test | — | stepper animating | failing step in `state-error` with explanation |
| Diagnostics | "No events yet" | — | — |

## 11. Open points

| ID | Item | Owner, by |
|---|---|---|
| GUI-OP-1 | Final app icon and name lock-up (must not resemble the TTN Mapper icon). *Settled 2026-12-22 (maintainer)*: §2.5, drawn in [gui/app-icon.svg](gui/app-icon.svg). | — |
| GUI-OP-2 | Whether the kiosk on-screen keyboard is in-app or delegated to an OS keyboard. *Settled 2026-12-22 (maintainer)*: always the app's own touch keyboard (SCR-30, REQ-F-130). | — |
| GUI-OP-3 | Heading-up rotation on the phone map: on by default in follow mode or opt-in (motion sickness reports from other apps suggest opt-in). *Settled 2026-12-24 (maintainer)*: off by default, a setting (FDS-8.4, REQ-F-200). | — |
| GUI-OP-4 | Exact car pane rows allowed by the host's row limit (6 on most hosts) — currently 5. | WP-3.3 |
| GUI-OP-5 | Edition names and icon badge (e.g. *Things Mapper* and *Things Mapper Pro* or *… Ad-free*), linked to OP-10. | Maintainer, release 1.2 (OP-10) |
| GUI-OP-6 | Dutch wording of the banner label *Sponsor* and of *Become a sponsor*. | Maintainer, release 1.2 |
| GUI-OP-7 | English and Dutch texts of SCR-14…17 (tone check: thank, explain, never blame). | Maintainer, release 1.2 |
| GUI-OP-8 | Gateway symbol (REQ-F-168/169, EVAL-37): shape, size, the looks *latest uplink* and *earlier only*, the spread and the group symbol with count, in light and night colours. *Settled 2026-12-22 (maintainer)*, drawn in [gui/map-symbols.svg](gui/map-symbols.svg): a diamond of 14 dp; weighed against a square (as good, but heavier on the map) and a triangle (resembles the own-position arrow). | — |
| GUI-OP-9 | Looks of the live view (FDS-8.6, REQ-F-180/181). *Settled 2026-12-22 (maintainer)*, drawn in [gui/map-symbols.svg](gui/map-symbols.svg): a neutral 2 dp ring around the newest point, a dashed outline for late points, a slide of 200 ms for a provisional point. | — |
| GUI-OP-10 | One word for the LoRaWAN device in the app. *Settled 2026-12-22 (maintainer)*: *node* on every screen (§9). | — |
| GUI-OP-11 | Looks of the points of earlier sessions on the map. *Settled 2026-12-22 (maintainer)*, drawn in [gui/phone-screens-3.svg](gui/phone-screens-3.svg): 8 dp with a grey outline, below the running session's points, without lines or gateways. | — |
| GUI-OP-12 | Whether the base map *Standard* turns into *Night* by itself when the app shows its night theme. *Settled 2026-12-22 (maintainer)*: yes, so that the map does not dazzle at dusk; *Grey* and *Own map* stay as chosen. | — |
