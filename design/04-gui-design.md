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
   second: colour-coded chips, large numerals, strong contrast.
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
| `surface-2` | `#FFFFFF` | `#1C1F24` | cards, chips |
| `on-surface` | `#1B1F23` | `#E6E8EB` | text |
| `outline` | `#C7CCD1` | `#3A4048` | borders |
| `state-ok` | `#1E8E3E` | `#5BD37A` | connected, fix ok |
| `state-warn` | `#B26A00` | `#FFC24D` | reconnecting, poor accuracy, stale |
| `state-error` | `#B3261E` | `#FF7A70` | error, rejected |
| `state-off` | `#6B7280` | `#9AA1AA` | off, unknown |

Signal-level colours are fixed by the ttnmapper.org legend and are
**identical in both themes** (REQ-F-040): red `#FF0000` (> −100 dBm), orange
`#FF7F00`, yellow `#FFFF00`, green `#00FF00`, cyan `#00FFFF`, blue `#0000FF`
(> −140 dBm), black `#000000` (unknown). On the map points and gateways are
drawn opaque with a 1 px `on-surface` outline, so that yellow and cyan stay
visible on light tiles and blue on dark tiles, and so that every point has
the colour of the legend; a transparent red turns brown at night. PB-only
measurements are rings (3 px stroke, no fill) in the same colour.

Android uses these as a fixed Material 3 colour scheme (no dynamic colour,
so that the level colours never clash with a user's wallpaper palette).

### 2.2 Typography

System sans-serif (Roboto on Android, the platform default elsewhere), tabular
figures for all numerals.

| Style | Size | Use |
|---|---|---|
| Display | 56–96 sp | drive-view numerals (RSSI, SNR, age) |
| Headline | 28 sp | kiosk tiles, section titles |
| Title | 20 sp | screen titles, card titles |
| Body | 16 sp (min 14) | text |
| Label | 12–14 sp | chips, units, attribution (never below 12) |

### 2.3 Spacing, shape, icons

8 dp grid; touch targets ≥ 48 dp (kiosk: ≥ 64 dp; car: template-defined);
corner radius 12 dp for cards, full for chips and the primary control. Icons:
Material Symbols (Apache-2.0). No third-party logos (REQ-C-006); network
types are indicated by text badges `TTS` and `CS4`.

### 2.4 Indicator chips

A chip has an icon, a short label and a state colour dot; tapping it opens
the detail (diagnostics or the relevant setting).

| Chip | Text examples | Colour |
|---|---|---|
| Link | `TTS eu1 · connected`, `reconnecting 3`, `error` | ok / warn / error / off |
| GNSS | `4 m · 11 sat`, `23 m · 11 sat`, `stale 14 s`, `searching`; in a session that does not use the app's position (FDS-4.6): `node · 9 sat`, `no position` (with a pin icon; the drive view writes *GNSS* in full) | ok / warn / warn / off; ok / warn |
| Last packet | `12 s · −97 dBm · 3 GW`, `PB only · −118 dBm`, `late 45 s · −102 dBm`, `— no packet` | neutral; warn when older than the alert threshold or late |
| Upload | `queue 0`, `sending 4`, `retry in 30 s`, `rejected 2`, `paused`, `upload off` | ok / neutral / warn / error / warn / off |

Withheld measurements (FDS-10.5) are not counted in the Upload chip and never
colour it: they are not errors. They appear in the statistics, the session
list and the last-packet detail.

The last-packet detail shows the delivery delay of the packet. `late` means
that it arrived more than the live threshold after the network received it
(FDS-4.3), for example after a connection gap. It also shows where the
position came from: *this phone* or *the node*, or why there is none
(FDS-4.6).

`paused` means that a target's endpoint was not found, does not answer as an
upload endpoint, refuses access or has not answered for a day, and its
uploads wait (FDS-10.2). The chip's detail names
the target, the HTTP status (with the content type, or a redirect's target)
and the time of the last attempt and the next probe, says that the measurements are kept,
and offers *Retry now*. The notice that starts a pause appears once, as a
dismissible banner on the map screen. When access was refused (HTTP 401 or 403), the banner
and the detail ask to check the URL, the authorisation and the headers and,
for the custom endpoint, offer *Edit endpoint*, which opens its group in
SCR-09; saving a change there ends the pause.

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
  Drive, Sessions, More); the primary control floats above it.
- **Tablet / desktop:** navigation rail on the left, map in the centre, a
  persistent side panel with indicators and statistics on the right
  (`SCR-20`).
- **Raspberry Pi kiosk:** no navigation bar; the map plus an indicator
  column with the primary control (`SCR-30` landscape, `SCR-31` portrait);
  a settings gear opens the settings as a full-screen sheet.
- **Android Auto:** templates only (`SCR-40`, `SCR-41`); navigation is the
  host's.

## 4. Screen inventory

| ID | Screen | Purpose | Functions | Phone | Desktop/tablet | Kiosk | Car |
|---|---|---|---|---|---|---|---|
| SCR-01 | Onboarding | First run: purpose, data, consent, permissions, first profile | FDS-12.1 | ✔ | ✔ | ✔ (skipped by config file) | — |
| SCR-02 | Map | Home: map, chips, primary control, layer and re-centre controls | FDS-8, 9.1, 2.1 | ✔ | part of SCR-20 | part of SCR-30/31 | SCR-40 |
| SCR-03 | Drive view | Large indicators, primary control | FDS-9.3 | ✔ | ✔ | tiles in SCR-30/31 | pane in SCR-40 |
| SCR-04 | Statistics | Session statistics, per-gateway table | FDS-9.2 | ✔ | side panel tab | sheet | — |
| SCR-05 | Sessions | List, export, delete, select for map | FDS-6.2, 7 | ✔ | ✔ | sheet | — |
| SCR-06 | Session detail | Stats + map of one session + export | FDS-6.2, 7, 9.2 | ✔ | ✔ | sheet | — |
| SCR-07 | Profiles | List, active marker, import/export | FDS-1.1, 1.5, 1.6 | ✔ | ✔ | sheet | list template |
| SCR-08 | Profile editor | Type-specific form, TLS switch, test connection | FDS-1.2–1.4 | ✔ | ✔ | sheet + on-screen keyboard | — |
| SCR-09 | Settings | Catalogue of FDS-12.2 | FDS-12.2 | ✔ | ✔ | sheet | sound on/off only |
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
| SCR-31 | Kiosk portrait 720×1280 | Tiles + map + control | FDS-15.1 | — | — | ✔ | — |
| SCR-40 | Car map (Paid edition only) | MapWithContentTemplate: app-drawn map + indicator pane + actions | FDS-14 | — | — | — | ✔ |
| SCR-41 | Car fallback (Paid edition only) | GridTemplate indicators + ListTemplate packets | FDS-14 | — | — | — | ✔ |

Wireframes: [gui/phone-screens.svg](gui/phone-screens.svg) (SCR-02, 03, 04,
08), [gui/phone-screens-2.svg](gui/phone-screens-2.svg) (SCR-05, 06, 07, 09,
10, 12), [gui/phone-screens-3.svg](gui/phone-screens-3.svg) (map layers
sheet, SCR-11), [gui/node-position.svg](gui/node-position.svg) (SCR-08, SCR-02
with a node that has GPS), [gui/onboarding.svg](gui/onboarding.svg) (SCR-01),
[gui/map-symbols.svg](gui/map-symbols.svg) (symbols of the map),
[gui/desktop-main.svg](gui/desktop-main.svg) (SCR-20),
[gui/pi-kiosk.svg](gui/pi-kiosk.svg) (SCR-30, 31),
[gui/android-auto.svg](gui/android-auto.svg) (SCR-40, 41),
[gui/free-edition-ads.svg](gui/free-edition-ads.svg) (Free edition ad slots
and upgrade entry), [gui/support-and-costs.svg](gui/support-and-costs.svg)
(SCR-14…17).

## 5. Screen specifications

### SCR-02 Map (phone)

![phone wireframes](gui/phone-screens.svg)

| Element | Behaviour |
|---|---|
| Chips (top, two rows) | Link and Upload, below them GNSS and Last packet (§2.4), so that no state is hidden by scrolling; widths follow the longest text of each chip at 360 dp; with a larger system font each chip takes a row of its own; tap opens detail |
| Map | Layers of FDS-8.1; pinch/drag; long-press on a point shows its measurement summary; tap on a gateway opens SCR-12 |
| Re-centre control (right, above Layers) | Visible only when follow is off (FDS-8.4) |
| Layers control (right, above the session pill) | Within reach of the thumb and never covered by a banner. Opens the *Map layers* sheet (below) |
| Legend (bottom-left, optional) | Six colour swatches with dBm labels; collapsible |
| Attribution (strip along the lower edge of the map, always) | Source attribution text; nothing covers it; tap opens the source's page |
| Session pill (right of the primary control, while running) | Duration and distance, e.g. `42 min · 6.3 km`; tap opens SCR-04 |
| Primary control (bottom centre, 72 dp) | `Start` (primary colour, play icon) ⇄ `Stop` (stop colour, stop icon); long-press on Stop shows session summary before stopping |
| Bottom navigation | Map · Drive · Sessions · More |
| Banner (below chips) | Alerts of FDS-11 and errors of FDS §6; dismissible when the condition has cleared |

States: *no profile* (map with an empty-state card "Add a profile to start
mapping" and a button), *incomplete profile* (the card "Choose your node"),
*idle*, *running*, *error* (banner in `stop`
colour).

Controls, chips, legend and attribution never overlap one another; zoom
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

**Map layers** (FDS-8.1, FDS-8.2, REQ-F-061…067), the sheet of the layers
control:

![map layers sheet by day and by night, the map with these layers, About](gui/phone-screens-3.svg)

- *Behaviour.* The sheet leaves the upper part of the map visible and does
  not dim it, so that every change shows at once; while follow is on, the
  own position moves to the visible part. A swipe down, the cross or *Back*
  closes it. There is no *Apply*. Desktop: a card beside the map; kiosk: an
  overlay card.
- *Base map.* Four small pictures: *Standard*, *Grey*, *Night* and *Own
  map* (FDS-8.2); the chosen one has a tick. *Own map* opens the settings of
  the source as long as none is entered. While the app shows its dark
  theme, *Standard* is drawn like *Night*, so that the map does not dazzle
  at dusk; the tick stays on *Standard* (GUI-OP-12).
- *On the map.* Four toggles with a tick box, so that colour is not the only
  cue: *Points*, *Lines*, *Gateways*, *Legend*. As the choice survives a
  restart, a map without points could look broken: while *Points* is off, a
  line below the chips says "Your points are hidden" with *Show*.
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
as full-width bars with state colour. Primary control at the bottom, 96 dp
on phones. No map. Rotates with the device; in landscape the numerals form
two rows.

### SCR-04 Statistics

Cards: *Session* (packets with/without position, duration, distance, unique
gateways), *Signal* (best/worst level, histogram of six classes as
horizontal bars in legend colours with counts), *Gateways* (table: id or
description, receptions, best level, max distance; tap → SCR-12), *Upload*
(done/pending/rejected/expired with retry/discard actions, and *withheld*
with a count per reason — e.g. *accuracy over 15 m: 7* — without actions),
*Nodes* (each node heard: id or EUI, uplinks, *mapped* or *not mapped*, and
for a mapped node whose position its points take; with packets without
position the reason; with a node not mapped, the link *How to set up an
application*, FDS-1.7).

### SCR-05 / SCR-06 Sessions and session detail

![phone wireframes: sessions, profiles, settings, diagnostics, gateway sheet](gui/phone-screens-2.svg)

The session list shows the newest session first, a running one on top,
marked *mapping now*. A row has the start date and time (local), duration
and distance, the profile's name, the points and the packets without
position, and the upload state twice: as a compact bar (sent, waiting,
rejected, withheld as a neutral grey segment) and in words, so that colour
is never the only cue. A session that is not contributed shows *kept on this
phone* and no bar. Row overflow: export, delete. Holding a row starts the
selection of several for export, deletion and *show on map*.

Detail: a static map preview of the session's points with *Show on the map*,
a summary, the upload state with the reasons for withholding, and a link to
all statistics (SCR-04). The *Export* card has the choice CSV or GeoJSON.
GeoJSON shows the switch *Include the driven route* (off by default), which
adds the route as a line (FDS-7.2), with the caption "shows exactly where
you went". *Delete* and *Export* stand at the bottom; *Delete* asks for
confirmation.

### SCR-07 / SCR-08 Profiles and profile editor

Profiles list (see wireframe): name, type badge (`TTS`/`CS4`, with *proxy*
for proxy profiles), host, node count, active radio button, TLS lock icon
with *encrypted* (or an open-lock warning icon with *not encrypted* for
acknowledged plaintext). An incomplete profile (FDS-1.1) reads *no node yet*
and offers *Choose a node*, which opens the listening step of the onboarding
(§6). *Import* and *Add profile* stand at the bottom. Editor (see
wireframe): type selector at the top (disabled when editing), then the
type-specific fields of FDS-1.2/1.3; the secret field is hidden by default,
and a small eye icon at its end shows the content and hides it again
(content description *Show* / *Hide*); keyboard suggestions and
autocorrection are off in it; a key whose form differs from the known form
is flagged below the field without blocking *Save* (FDS-1.2, REQ-F-170,
REQ-F-171); outside the editor the secret shows only as *set* or *not set*;
the derived topic is shown read-only with an *edit topic* expert switch;
*Test connection* runs FDS-1.4 and shows a stepper (resolve → connect → TLS
→ authenticate → subscribe → message) with the failing step highlighted;
*Save* is enabled once required fields validate. Export and QR code are in
the overflow of each profile.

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
position, *Follow* follows the newest point, and the GNSS chip reads
`node · 9 sat`.

Proxy profiles (FDS-1.8, ADR-0013): the type selector offers *The Things
Stack via proxy* and *ChirpStack via proxy*. The form shows the proxy
address, the stream code in a secret field with the caption "Paste the
stream code from the proxy's operator, or import its QR code", and the
nodes; the *Test connection* stepper reads resolve → connect → TLS →
stream code → uplinks, and the outcomes of FDS-1.8 appear under it.

Export (SCR-07 overflow) offers *Save as file* and *Show QR code*, each
with an *Include key* checkbox, off by default; ticking it shows a brief
warning ("Anyone with this file or a photo of this code can read your
application's uplinks") with *Include* and *Cancel*. Import shows a
confirmation sheet with the profile's fields, *Key included: yes/no*, and
the source, before *Save*.

### SCR-09 Settings

The destination *More* of the bottom navigation: the groups of FDS-12.2,
*Statistics* and *Diagnostics*, one row each. Every row shows its current
state in a second line, so that most questions are answered without opening
it. Destructive items (clear tile cache, delete all data) sit in a separate
*Danger zone* group with confirmation dialogs stating the consequence. The
installation id is shown read-only in the *Upload* group (and in *About*) as
a monospace line with a *Copy* action and the caption "Marks the
uploads of this installation"; there is no reset (FDS §3.8). *Delete all
data* states that the installation id is kept. Under the custom endpoint,
the switch *Send measurements that fail the upload check* is off by default.
Switching it on opens a short dialog with the warning text of FDS-10.5 and
the actions *Send anyway* and *Cancel*; while it is on, the switch row
carries a warning icon and the caption "Sends measurements that
ttnmapper.org would reject" (REQ-NF-007).

The custom endpoint group also holds (FDS-10.4, [ADR-0012](adr/ADR-0012-standalone-survey-tool.md)):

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

### SCR-10 Diagnostics

Counters as a compact grid; event list newest first with filter chips (link,
GNSS, upload, parse), each event in words with its cause and local time;
*Export bug report* with a checkbox "include last raw messages (redacted)";
the redaction is explained on the same screen.

### SCR-11 About

One page (drawing: [gui/phone-screens-3.svg](gui/phone-screens-3.svg)), from
top to bottom:

- app icon, name, version and edition;
- the installation id with *Copy*, as in SCR-09;
- *Privacy*: what is stored, what is sent and to whom, on a page of the app
  that also reads without a connection (REQ-NF-023);
- *User guide* and *Source code*, which open the browser and carry an arrow
  pointing out instead of a chevron;
- *Report a problem*, which opens Diagnostics (SCR-10) with its bug report;
- *Libraries and map data*: the third-party notices, generated per release
  (REQ-NF-024);
- the licence: copyright, what the user may do, no warranty, the origin in
  TTN Mapper with its author's permission, and *Read the licence* with the
  full text and the additional permission. The GPL requires these notices in
  an interactive program (GPLv3 §5 d), so they stand on the page itself.

From release 1.2 the page also holds *What's new* (FDS-18.3), *What Things
Mapper costs* (§5b) and the entries of §5a.

### SCR-12 Gateway sheet

Bottom sheet (phone; the gateway stays visible above it and carries a ring),
side card (desktop), overlay card (kiosk): id with the symbol of the map,
EUI, network, description, distance and bearing (with an arrow rotated
relative to heading), the latest packet's level and SNR, receptions this
session, best level with colour swatch, first/last seen, location source;
*Show on map* centres the map on the gateway.

### SCR-20 Desktop / tablet main

![desktop wireframe](gui/desktop-main.svg)

Left rail (Map, Sessions, Profiles, Statistics, Diagnostics, Settings), map
in the centre with the same chips (in one row) and controls as SCR-02 plus
zoom buttons, right side panel (320–400 dp) with three tabs: *Live*
(last-packet card with all receptions — each with the symbol of its gateway
in the level colour, RSSI and SNR — and the packet's upload state — e.g.
*not uploaded: accuracy 23 m*; session card; position card), *Statistics*
(SCR-04 content), *Gateways* (sortable table). The primary control stands
below the tabs, so that it is visible on all three (principle 1). A status
bar at the bottom shows profile, database size, tile cache and version; the
attribution stays on the map. Keyboard: `Space` toggles start/stop (with
confirmation on stop), `F` follow, `L` layers, `+/-` zoom.

### SCR-30 / SCR-31 Raspberry Pi kiosk

![kiosk wireframes](gui/pi-kiosk.svg)

Landscape 800×480: map on the left (≈ 500 px), a 300 px column on the right
with four tiles (RSSI with the level as a colour bar, SNR, gateways, packet
age) in headline size, a Link row and a GNSS row with state colour, a
session row, and the primary control (full width, 84 px). A 24 px status
strip at the top shows profile, upload queue and clock; it has no controls,
because it is too low for a finger. The gear is a round control of 64 px at
the lower left of the map (opens settings as a full-screen sheet with an
in-app on-screen keyboard), the layers control one at the lower right.
Portrait 720×1280: tiles in two rows at the top, map in the middle,
Link/GNSS rows and the primary control at the bottom. All targets ≥ 64 px;
tiles and rows are displays, not controls. Night theme automatically between
sunset and sunrise (computed from the fix) or by setting.

### SCR-40 / SCR-41 Android Auto (Paid edition only)

![car wireframes](gui/android-auto.svg)

SCR-40 `MapWithContentTemplate`: the app draws the map (follow mode always
on, no manual pan; host-provided zoom/pan gestures where the host allows
them) with points, lines and gateway markers; the content pane (host-drawn
list) shows rows *Link*, *GNSS*, *Last packet*, *Session*, *Upload* with
their state colour as row icon (*Last packet*: a square in the level
colour); the action strip offers *Start/Stop* and *Profiles* (opens a
`ListTemplate` of saved profiles, selection only). Night mode and colours
follow the host (`isDarkMode`). SCR-41 fallback (IoT category):
`GridTemplate` with six tiles (RSSI, SNR, gateways, age, packets, link) and
*Start/Stop* action; a second screen, a `ListTemplate`, lists the last 10
packets ("−97 dBm · 3 GW · 12 s ago"). Both use the same view model as the
phone's drive view.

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
| SCR-02 Map (phone) | floating below the indicator chips, ≥ 48 dp away from Start and the map controls | **collapsed** — the map regains the space, the Start/Stop control does not move |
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
     *Use 1 node*.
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
   when every chosen node sends its own position (FDS-12.1).

The map then shows the card *Ready to map* with the name of the node (for a
node with GPS without the advice to take it along), until it is dismissed or
the first session starts. After *Skip for now* or *choose the node later*
the card is the empty state of §10. *Skip for now* is on the first two
screens of step 3; in steps 1 and 2 there is nothing to skip.

## 7. Theming

Light and dark colour schemes from §2.1; *auto* follows the system on
Android and desktop, and sunset/sunrise on the kiosk. The map has its own
base map as chosen in *Map layers*: *Standard* is drawn in the *Night*
rendering while the app shows its dark theme (GUI-OP-12), *Grey*, *Night*
and *Own map* stay as chosen. Level colours never change (§2.1).

## 8. Accessibility

- Every control has a content description (Android) / accessible name
  (desktop); the primary control announces "Start mapping" / "Stop mapping,
  running for 42 minutes".
- Minimum contrast 4.5:1 for text and 3:1 for chips and icons in both
  themes; the state colours were chosen to pass against both surfaces.
- Colour is never the only cue: chips carry text; PB-only points differ in
  shape; the legend shows dBm values; alerts have icons.
- Text scales with the system font size up to 200 % on phone; the drive
  view and kiosk tiles use their own fixed scale.
- Focus order: chips → map controls → primary control → navigation.

## 9. Localisation

All strings externalised (REQ-F-102); English source, Dutch first
translation; ICU plurals for counts; units and number formats from the
locale; layouts tolerate +30 % text length (chips scroll horizontally, tiles
shrink the label before the number). Dates and times appear in local time in
the locale's format; UTC appears only in exported files, file names and
diagnostics.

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

| ID | Item |
|---|---|
| GUI-OP-1 | Final app icon and name lock-up (must not resemble the TTN Mapper icon). |
| GUI-OP-2 | Whether the kiosk on-screen keyboard is in-app (default) or delegated to an OS keyboard (`squeekboard`/`onboard`) when present. |
| GUI-OP-3 | Heading-up rotation on the phone map: on by default in follow mode or opt-in (motion sickness reports from other apps suggest opt-in). |
| GUI-OP-4 | Exact car pane rows allowed by the host's row limit (6 on most hosts) — currently 5. |
| GUI-OP-5 | Edition names and icon badge (e.g. *Things Mapper* and *Things Mapper Pro* or *… Ad-free*), linked to OP-10. |
| GUI-OP-6 | Dutch wording of the banner label *Sponsor* and of *Become a sponsor*. |
| GUI-OP-7 | English and Dutch texts of SCR-14…17 (tone check: thank, explain, never blame). |
| GUI-OP-8 | Gateway symbol (REQ-F-168/169, EVAL-37): shape, size, the looks *latest uplink* and *earlier only*, the spread and the group symbol with count, in light and night colours. *Settled 2026-12-22 (maintainer)*, drawn in [gui/map-symbols.svg](gui/map-symbols.svg): a diamond of 14 dp; weighed against a square (as good, but heavier on the map) and a triangle (resembles the own-position arrow). |
| GUI-OP-9 | Looks of the live view (FDS-8.6, REQ-F-180/181). *Settled 2026-12-22 (maintainer)*, drawn in [gui/map-symbols.svg](gui/map-symbols.svg): a neutral 2 dp ring around the newest point, a dashed outline for late points, a slide of 200 ms for a provisional point. |
| GUI-OP-10 | One word for the LoRaWAN device in the app. *Settled 2026-12-22 (maintainer)*: *node* on every screen (§9). |
| GUI-OP-11 | Looks of the points of earlier sessions on the map. *Settled 2026-12-22 (maintainer)*, drawn in [gui/phone-screens-3.svg](gui/phone-screens-3.svg): 8 dp with a grey outline, below the running session's points, without lines or gateways. |
| GUI-OP-12 | Whether the base map *Standard* turns into *Night* by itself when the app shows its night theme. *Settled 2026-12-22 (maintainer)*: yes, so that the map does not dazzle at dusk; *Grey* and *Own map* stay as chosen. |
