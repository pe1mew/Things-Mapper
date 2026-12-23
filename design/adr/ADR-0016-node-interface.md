# ADR-0016 — One node interface; the LoRaWAN stack stays outside the mapper

Status: **Accepted** (maintainer decision, 2026-12-22) · Date: 2026-12-22.
The contract is [document 11](../11-node-interface.md). Amends
[ADR-0014](ADR-0014-interfaces-as-modules.md) D4 and
[ADR-0015](ADR-0015-controlled-node.md) D2 and D10. Nothing of it is part of
release 1.0. *Changed 2026-12-23* by the maintainer's review of document 11:
D1 (keys), D5, D7 and D8.

## Context

Two plans existed for a node that is connected to the mapper. ADR-0014 D4
let the app itself drive an RFM95 radio on the pins of a Raspberry Pi, with
the LoRaWAN stack on the JVM or in a native helper (OP-16). ADR-0015 added a
separate node with its own controller, over USB or Bluetooth LE, and one
protocol for it.

The maintainer has since built the radio side on a Raspberry Pi 3B with a
Dragino LoRa/GPS HAT, in a repository of its own
([Things-Mapper-rpi3b-draginoshield](https://github.com/pe1mew/Things-Mapper-rpi3b-draginoshield),
commit `e5e23a2`). According to its README a node program on RadioLib joins
in EU868, sends its GPS position, and receives an answer in the first
receive window. It runs without any part of the mapper.

The maintainer's decision: the stack used on the Raspberry Pi shall be
independent of the mapper software. Both are connected by a universal
interface that allows several different stacks and different hardware. That
also keeps the node that only travels along, without any connection to the
mapper, and this independence is the foundation principle of the design.

## Decision drivers

- Stacks come and go: LoRaMac-node, the reference for years, was archived on
  2026-11-02 (ADR-0015).
- The receive windows need timing of a few milliseconds, which belongs near
  the radio and not in an app with a user interface.
- The same mapper works with a node that only travels along, a radio on the
  Pi, a node on a USB cable and a node over Bluetooth LE.
- One maintainer (R-4): one interface to test, not one per stack.

## Options

| Option | Assessment |
|---|---|
| **N1** The stack as a library inside the mapper (ADR-0014 D4) | The mapper depends on one stack and one radio, and its timing on the JVM. Ruled out by the maintainer's decision. |
| **N2** One adapter module per stack in the mapper | The stack runs elsewhere, but the mapper still has to know each one; a new stack means a new release of the mapper. |
| **N3** The text commands (*AT commands*) of ready-made nodes | Widely available, but each vendor has its own, and a report lacks details (ADR-0015, O3). |
| **N4** A message broker (MQTT) on the Pi | Known technology, but one more service to run, and none on a USB cable or Bluetooth LE. |
| **N5** One small interface of our own, the same over every connection | A contract to write and to keep stable. The node side adapts to it once per stack. **Chosen.** |

## Decision

- **D1 — The mapper is independent of the node, its stack and its radio.**
  This is the foundation principle. The base case is the *unconnected* node
  that travels along (`node-unconnected`, TDS-3.20): the mapper needs
  nothing from it but its uplinks, as the network server delivers them. The
  phone app starts with this node, and the kiosk on the Raspberry Pi
  supports it too; no function that works with it may come to need a
  connection to the node. The mapper contains no LoRaWAN stack, no radio
  driver, no access to SPI or GPIO pins, and keeps no LoRaWAN keys: it only
  passes them on when a node is set up through it (ADR-0015 D8, REQ-NF-048).
  On the Raspberry Pi the radio is driven by a *node program*, a process of
  its own. The module `node-rfm95` (TDS-3.21) is withdrawn.
- **D2 — One node interface for all connected nodes.** The connection is an
  addition: it brings what the network cannot tell, such as uplinks that
  were not heard. Every connected node, whatever its stack, radio and
  connection, speaks the same interface. Exchanging the stack or the
  hardware needs no change in the mapper.

The modular design of the application (ADR-0014) carries these variants: a
build lists the node modules it contains, and everything else stays the same
(maintainer, 2026-12-22).

| Variant | Node modules |
|---|---|
| Android app, release 1.0 | `node-unconnected` |
| Desktop and kiosk, release 1.1 | `node-unconnected` |
| Kiosk with a radio of its own (WP-4.5) | `node-unconnected`, `node-socket` |
| Phone or kiosk with a node on a cable or over Bluetooth LE (WP-4.7) | `node-unconnected`, `node-usb`, `node-ble` |

D3–D8 give the interface its form. [Document 11](../11-node-interface.md)
works them out and is the text to build from:

- **D3 — Form.** One JSON object per line, in both directions. The
  connection only carries the bytes: a local socket on the Raspberry Pi and
  the desktop (a Unix domain socket guarded by file permissions, no network
  port), USB serial, Bluetooth LE (paired and encrypted, ADR-0015 D2). A
  person can read it and try it with a terminal.
- **D4 — Abilities, not names.** When connected, the node states the version
  of the interface, its region, its DevEUI and what it can do, for example
  choose the data rate, ask for a link check or report the SNR. The mapper
  offers only that. The names of stack and radio are shown in Diagnostics,
  and nothing depends on them. Unknown fields are ignored; another major
  version is refused with a message that names both.
- **D5 — Messages.** Enough for ADR-0015 D3, D4, D11 and D12, no more.
  *Changed 2026-12-23:* content, state, set-up.

  | From | Message | Content |
  |---|---|---|
  | both | *hello* | interface version; from the node also region, DevEUI, abilities, what can be set, names of stack and radio |
  | node | *state* | joined or not, when the next uplink is allowed, airtime used, what the radio is set to |
  | mapper | *send* | request number; the payload with its port, or the order to send the node's own position; optional data rate, power, confirmed, link check |
  | node | *refused* | request number, reason, waiting time |
  | node | *sent* | request number, content, frame counter, frequency, data rate, power, airtime, state of the radio |
  | node | *received* | content and port, frame counters, receive window, frequency, data rate, RSSI, SNR, state of the radio |
  | node | *link check* | margin, number of gateways |
  | mapper | *commission*, *configure*, *join* | identity and keys; settings; a new session |
  | node | *settings* | what is set, never a key |

  A node program may also send by itself; it then reports *sent* without a
  request number, and the mapper only listens. The mapper says *hello* too,
  because a node on a cable cannot notice by itself that a mapper has been
  connected.
- **D6 — Times as an age.** A small node has no correct clock. It reports how
  many milliseconds ago something happened, and the mapper turns that into
  its own time, from which the position follows (FDS-4.3).
- **D7 — The mapper reads the GPS receiver.** The receiver is a position
  source of the mapper (ADR-0014 D6), and a serial port has one reader; gpsd
  is not used (maintainer, 2026-12-22). The mapper composes the payload, so
  a position in it is the mapper's. A node with a receiver of its own sends
  its own position when the mapper asks for that, and reports it in its
  state (2026-12-23). A node program that runs without the mapper, as the
  test program does today, reads the receiver itself; the two cannot run
  side by side in that way.
- **D8 — The contract lives in this repository**, as document 11 with its
  own version, and with a scripted test node (TC-LB-08). Node programs and
  firmware live elsewhere, under the licence their stack allows, and name
  the version they implement. The order: the node program on the Pi first,
  because it exists already; then a second one on another stack, which
  proves the independence — the program in front of the LoStik (RN2483)
  suits that; then the firmware over USB and Bluetooth LE.

## Consequences

- 02: new REQ-NF-048; REQ-F-177, REQ-F-186 and REQ-NF-046 changed; of OP-16
  the question *JVM or native helper* is settled.
- 05: TDS-3.21 withdrawn; new building block `node-link` (TDS-3.27) for the
  interface and new module `node-socket` (TDS-3.28); `node-usb` and
  `node-ble` follow with WP-4.7. §6.4 describes the interface instead of a
  radio driver. TDS-R-16 moves to the node program.
- 06: new TC-LB-08. 07: WP-4.5 no longer needs a timing spike in the
  mapper; WP-4.7 writes the contract before any firmware.
- A failing or restarting node program does not stop the mapper; the session
  goes on, and what was sent meanwhile is *unknown* (ADR-0015 D5).
- A ready-made node with text commands can join through a small program that
  translates its commands, without a change in the mapper. The first one is
  the LoStik.
- The trial of ADR-0015 D10 can use any of the node programs.
- The licence of a stack does not touch the mapper, because no code is
  shared.
- Cost: the contract must be kept stable, and the Raspberry Pi package needs
  a second service for the node program.

## Open questions

None that belongs to this decision. D3–D8 are accepted; an uplink carries
one byte unless the user wants a position in it (document 11 §5.3); a node
program on the Raspberry Pi gets its keys through the mapper or from a file
of its own (ADR-0015 D11). Smaller points that wait for the first board are
in document 11 §13.

## Links

[02 Requirements REQ-F-177, REQ-F-186, REQ-NF-046, REQ-NF-048, OP-16](../02-requirements.md),
[05 TDS §3, §4.2, §6.4](../05-tds.md),
[06 Test plan TC-LB-08, TC-LB-09](../06-test-plan.md),
[07 WP-4.5, WP-4.7](../07-implementation-plan.md),
[11 Node interface](../11-node-interface.md),
[ADR-0014](ADR-0014-interfaces-as-modules.md),
[ADR-0015](ADR-0015-controlled-node.md).
