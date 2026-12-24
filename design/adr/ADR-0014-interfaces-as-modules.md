# ADR-0014 — Every interface a module of its own

Status: **Accepted** (maintainer decision, 2026-12-20) · Date: 2026-12-20.
Amends [ADR-0009](ADR-0009-shared-libraries.md) D1: the interface modules
and their building blocks are further libraries in `lib/`.
*Amended 2026-12-22* by [ADR-0016](ADR-0016-node-interface.md): the app does
not drive the RFM95 itself (D4); a node program does, behind the node
interface. The same day the maintainer added D6, the position sources, and
on 2026-12-23 D7, the power supply and further devices.

## Context

Things Mapper talks to the outside world through several kinds of interface,
and the list keeps growing:

- **Network sources** — where uplinks come from: The Things Stack over MQTT,
  ChirpStack over MQTT, and through the Things Mapper proxy (ADR-0013)
  The Things Stack and ChirpStack.
- **Nodes** — the LoRaWAN device that sends the uplinks: an *unconnected*
  node that travels with the mapper and has no link to the app (on the
  phone and on the Raspberry Pi), and later a *connected* node: on the Pi,
  the app drives an RFM95 radio module (SX1276) directly.
- **Upload targets** — where measurements go: TTN Mapper for measurements
  from The Things Stack networks and from ChirpStack networks (the two
  differ in network id, doc 09 §10; TTN Mapper itself takes the network
  servers' integrations on separate endpoints), and a custom endpoint in
  the uplink-message format (FDS-10.6, *v3*) or the TTN Mapper v4 format
  (FDS-10.4, *v4*).

The maintainer decided that every one of these interfaces is a modular
build, and that later several nodes, each connected to its own network
server and its own upload targets, can be mapped at the same time.

Today the TDS keeps the protocol adapters in `core` (TDS-4.4), one MQTT link
in `net` and the upload targets in the `UploadWorker`: an interface can be
added without touching the pipeline (REQ-F-008, REQ-NF-043), but not left
out of a build, and the design assumes one active profile (REQ-F-007).

## Decision drivers

- A build contains exactly the interfaces it needs: a target that is not
  ready or not wanted (the upload gate, 07 §3) is left out, not switched
  off; the RFM95 node exists only in the Pi build.
- One interface can change, be tested and be released on its own.
- Nothing has to be restructured when several nodes run at once.
- Kotlin Multiplatform: no `ServiceLoader` on iOS, so registration cannot
  rely on the JVM.
- One maintainer (R-4): a module per interface must stay cheap.

## Options

| Option | Assessment |
|---|---|
| M1 Interfaces as classes in shared libraries, selected by settings (today) | Simplest; every build carries every interface; leaving one out means code changes. |
| M2 One library per interface kind (`sources`, `targets`, `nodes`) | Fewer modules, but the same problem one level down. |
| **M3 One module per interface, shared code in building-block libraries, selected by the build's interface list** | Exactly what each build needs; a module per interface to maintain, kept cheap by convention plugins and generated registration. **Chosen.** |

## Decision

- **D1 — One module per interface.** Every network source, node and upload
  target listed above is a library module of its own in `lib/interfaces/`
  (TDS-3.16…3.25). Code that several interfaces share is a building-block
  library, not an interface: the wire formats of The Things Stack and
  ChirpStack (used by the MQTT and the proxy sources), the TTN Mapper v4
  payload with the upload check (used by all upload targets) and, with
  ADR-0013, the proxy client (TDS-3.13…3.15).
- **D2 — Selected by the build alone.** Each shell's build lists its
  interface modules; a convention plugin adds them as dependencies and
  generates the registration that the dependency wiring reads. No other
  module names an interface module — `core`, `ui`, the other libraries and
  the other interface modules depend only on ports — and a CI check fails
  when one does. The UI builds its choices (profile types, upload targets)
  and forms from what is installed (`ProfileFieldSpec`, TDS-4.4), so leaving
  a module out needs no code change; a profile or provisioning file that
  names a missing interface is refused with a message naming it.
- **D3 — Instances, not singletons.** An interface module is a factory. The
  app creates instances per configured *binding*: one node, its network
  source and its upload targets. Release 1.0 runs one binding (REQ-F-007),
  but nothing in `core`, `data` or the modules assumes one: measurements
  carry their binding, the outbox keeps its state per target instance (the
  custom endpoint is one target with one queue, whatever its payload format,
  TDS-3), and no link or target is a global. Several nodes, each with its
  own network source and its own upload targets (REQ-F-178), then need no
  restructuring.
- **D4 — Nodes are sources.** A node module implements the port
  `NodeSource`. The unconnected node supplies its identity (device id, EUI)
  and its expected send interval; it delivers nothing live, because its
  uplinks reach the app through a network source. The RFM95 node on the Pi
  (REQ-F-177, later) sends its own uplinks and reports what it sent and the
  downlinks it received; its details and the timing approach are open
  (OP-16, TDS-6.4).
- **D5 — Targets per module.** Each module declares its Kotlin targets:
  the RFM95 node builds for `jvm` only (Linux on the Pi); the MQTT sources
  for `jvm` and `android` until WP-4.1 adds MQTT on iOS.
- **D6 — Position sources are interfaces too** (maintainer, 2026-12-22).
  Where the position comes from is a module like any other, chosen by the
  build:

  | Build | Receiver | Module |
  |---|---|---|
  | Android | the phone's own GPS | `position-android` (TDS-3.29), in the variants `play` also `position-fused` (TDS-3.30) |
  | Desktop, Raspberry Pi | the GPS on a shield (Dragino LoRa/GPS HAT) or an external one on USB | `position-serial` (TDS-3.31) |

  A shield and a USB receiver are the same to the app: a serial port that
  delivers NMEA. gpsd is not used; it would be a second service to install and
  look after, for one receiver with one reader.

  The fixed position entered by hand stays in `core`: it is no interface to a
  device, and every build has it. The position from the car exists only with
  the car screens and stays with them. A position source belongs to the
  installation, not to a binding (D3). The replay tool is outside the
  applications; to them it looks like a receiver on a serial port.
- **D7 — Power supplies and further kinds of device** (maintainer,
  2026-12-23). Several nodes, GNSS receivers, UPS boards and so on are
  welcome, because the modules carry them. Each kind of device follows the
  same pattern:

  | Kind | What the mapper knows | What is behind it |
  |---|---|---|
  | Node | the node interface ([document 11](../11-node-interface.md)), modules `node-…` | any LoRaWAN stack and radio, in a node program or a node of its own |
  | Position | NMEA on a serial port ([document 13](../13-gnss-receiver.md)), or the phone's own positions, modules `position-…` | any receiver |
  | Power | the status file ([document 12](../12-power-status.md)), module `power-status` (TDS-3.33) | any UPS board, with a power service that knows it |

  What knows the hardware, such as a driver for SPI, I²C or GPIO, stays in a
  program outside the mapper; between them is a published standard or a short
  contract. Another device of a known kind then needs no change in the mapper,
  or one new module. A new kind needs a port in `core`, a contract, and a
  function of the mapper that uses it: a device that helps neither to collect,
  show, keep nor upload measurements gets no module (`AGENTS.md`, hard
  constraint 10).

  The same libraries serve every platform; the platform decides which devices
  can be reached:

  | | Android | iOS (phase 4) | Desktop, Raspberry Pi |
  |---|---|---|---|
  | Unconnected node | yes | yes | yes |
  | Connected node | USB, Bluetooth LE | Bluetooth LE; not USB, which Apple opens to apps only through its MFi programme ([ADR-0015](ADR-0015-controlled-node.md)) | local socket, USB, Bluetooth LE |
  | Position | the phone's own GNSS | the phone's own GNSS | receiver on a shield or on USB |
  | Power | none: the phone shows its own battery | none | `power-status` |

## Consequences

- 02: new REQ-NF-046 (an interface is a module, selected by the build) and
  REQ-NF-047 (no single-instance assumption); new REQ-F-177 (RFM95 node on
  the Pi, *Could*) and REQ-F-178 (several nodes, each with its own network
  source and targets, *Could*); OP-16 for the RFM95 node.
- 05: TDS §2.1, §3 (interface modules, building blocks, build selection),
  §4.2 (`InterfaceModule`, `NodeSource`), §4.4 (the adapters move from
  `core` to the format libraries), §6.4 (radio node), risks, traceability.
- 06: TC-LB-05…07 (selection by build, no module names an interface
  module, two bindings side by side).
- 07: WP-2.1, WP-2.3, WP-2.7, WP-2.8 build the modules; WP-4.3 covers
  REQ-F-178; new WP-4.5 for the RFM95 node.
- 03 and 04 change when REQ-F-177 and REQ-F-178 are planned: the FDS
  describes functions, and none changes for release 1.0.
- D6: 02 REQ-P-004, REQ-F-030, REQ-F-032, REQ-F-132, REQ-F-140 and
  REQ-NF-046; 03 FDS-4.1; 05 TDS-3.29…3.31, §9.1, §9.3; 06 TC-PO-05
  withdrawn, new TC-PO-19; 07 WP-2.11 and WP-2.12. The shells keep no
  position source of their own except the car's.
- D7: 02 new REQ-F-192, REQ-NF-046; 03 FDS-15.4; 04 SCR-30; 05 TDS-3.33 and
  the port `PowerSource`; 06 TC-KI-11; 07 WP-4.8; new document 12. Nothing
  of it is part of release 1.0 or 1.1. Accepted by the maintainer on
  2026-12-23, with document 12.
- Document 13 (accepted by the maintainer on 2026-12-24) writes down how the
  mapper reads a receiver on a serial port, that no other program reads it,
  and which height the mapper means.
- ADR-0009 D1 is amended: the library list grows by the interface modules
  and their building blocks.

## Links

[02 Requirements REQ-F-007, REQ-F-008, REQ-NF-043, REQ-NF-046, REQ-NF-047, REQ-F-177, REQ-F-178, OP-16](../02-requirements.md),
[05 TDS §3, §4.2, §4.4, §6.4](../05-tds.md),
[ADR-0009](ADR-0009-shared-libraries.md),
[ADR-0013](ADR-0013-things-mapper-proxy.md).
