# ADR-0015 — A node controlled from the app

Status: **Accepted** (maintainer decision, 2026-12-22; OP-17 stays open for
the trial and the firmware) · Date: 2026-12-22 (the maintainer's question
how the app can control a node that tells more about the network's
performance and logs downlinks). Nothing of it is part of release 1.0.
Builds on [ADR-0014](ADR-0014-interfaces-as-modules.md) D4 and decides the
order of WP-4.7 and WP-4.5. *Amended 2026-12-22* by
[ADR-0016](ADR-0016-node-interface.md): the protocol of D2 becomes the one
node interface for every stack, radio and connection, the Raspberry Pi's own
radio included; the question in TDS-6.4 between the JVM and a native program
is settled for the program. *Changed 2026-12-23* by the maintainer's review
of document 11: D2, D3, D4, D7 and D8, new D11, D12 and D13. *Changed
2026-12-24:* new D14.

## Context

Things Mapper reads what the network heard. The node that travels along is
*unconnected* (TDS-3.20): the app does not know when it sends, so

- an uplink that no gateway received leaves no trace at the place where it
  was sent. A coverage gap is an empty stretch of map, which looks the same
  as a stretch where the node was silent;
- the way back, from gateway to node, is not measured at all;
- the interval and the data rate are fixed in the node.

ADR-0014 prepared the port `NodeSource` for nodes that report what they sent
and received. The only one planned is an RFM95 radio on the Raspberry Pi's
own pins (REQ-F-177, OP-16, WP-4.5). It does not exist on a phone, and the
app itself would have to meet the receive windows (TDS-R-16).

Facts checked on 2026-12-22:

| Fact | Source |
|---|---|
| The Things Network allows a node 30 s of uplink airtime and 10 downlinks per 24 h; acknowledgements of confirmed uplinks count as downlinks. In a private network these limits do not apply; the legal limits and those of LoRaWAN do. | The Things Network documentation *Duty Cycle*; its forum, *Fair Use Policy explained* |
| A link check answer holds the margin of the best gateway and the number of gateways that received the request. | `lorawan-stack` commit `8647e9f`, `pkg/networkserver/mac/link_check.go` |
| The Things Stack publishes `join` and `down/sent` over MQTT to a key that may read application traffic. `down/sent` exists only for downlinks with an application port, not for link check answers and empty acknowledgements. | same commit, `applicationserver/io/mqtt/mqtt.go`; `networkserver/grpc_gsns.go`, `ReportTxAcknowledgment` |
| ChirpStack v4 publishes `join` and `txack`, the latter with gateway, frequency and power. Whether `txack` covers downlinks without application data was not checked. | ChirpStack documentation *Event types* |
| LoRaMac-node, long the reference implementation, is archived since 2026-11-02. Its successor is Semtech's *Unified Software Platform* (USP) with LoRa Basics Modem (Clear BSD licence). Per downlink it reports RSSI, SNR, window, frequency and data rate, and it has the link check. On Linux it has no driver for the SX127x, the chip of the RFM95. | `Lora-net/LoRaMac-node` README; `Lora-net/usp` commit `cdbe2c5`, README and `smtc_modem_api.h` |
| RadioLib (MIT licence) is maintained and has a class A node with link check. Its downlink event holds the RSSI but not the SNR; the radio driver returns the SNR separately (`getSNR()`). | `jgromes/RadioLib`, `LoRaWAN.h`, `SX127x.h` |
| The maintainer's study of LoRaWAN stacks has class A nodes that run natively on a Raspberry Pi with an RFM95. The one on LoRaMac-node sends when told to and prints per downlink the receive window, data rate, RSSI, SNR, counter and MAC commands; of an uplink it prints data rate, power and acknowledgement, not yet the counter and the time. | Source read, not run; the maintainer's study (not public) |
| Ready-made nodes with text commands over serial exist that send on command and report link check, RSSI and SNR. | for example RAK, *RUI3 AT Command Manual* |
| Android offers USB host mode to apps. An iPhone app reaches wired accessories only through Apple's MFi programme; Bluetooth LE is open to every app. | Android *USB host overview*; Apple *External Accessory*, *Core Bluetooth* |

## Decision drivers

- Show where the network does **not** reach, not only where it does.
- Measure the downlink without a key that may write to the application.
- Phones first: one approach for Android and iOS, usable on the desktop and
  the Pi.
- The app must not have to meet receive windows of a few milliseconds.
- Resource economy (REQ-NF-007): airtime is shared; a survey stays within
  the rules that apply to the user's network.
- One maintainer (R-4).

## Options

| Option | Assessment |
|---|---|
| **O1** Unconnected node only (today) | No work. Gaps in the frame counter show afterwards *that* uplinks were lost, but not where. Stays possible for every user. |
| **O2** RFM95 on the Pi's pins (REQ-F-177) | No extra controller; the maintainer's study has it running with a native program. Pi only; inside the app the receive windows are a risk (TDS-R-16); arduino-lmic and RadioLib drive this chip on the Pi, USP has no Linux driver for it. |
| **O3** Ready-made node with text commands over USB | Quick to try and to buy. Each vendor has its own commands, and a report lacks details (send time, airtime, receive window). |
| **O4** Separate node with its own controller and open firmware, one protocol over USB and Bluetooth LE | The node does the LoRaWAN timing, reports everything, and works with phones. Firmware is a second product to maintain. |

## Decision

- **D1 — A separate node does the LoRaWAN work (O4).**
  The controlled node has its own microcontroller, radio and class A stack.
  The app says what to send and when; the node keeps the timing, the frame
  counters and the region's limits.
- **D2 — USB serial first, then Bluetooth LE, one protocol.** USB is the
  simplest to build and debug (Android, desktop, Pi). Bluetooth LE follows
  for phones and is the only way on an iPhone. In the terms of ADR-0014: the
  interface modules `node-usb` and `node-ble` with a shared building block
  for the protocol. A Bluetooth link is paired with a six-digit number and
  encrypted, so that nobody nearby can spend the node's airtime or set it
  up. The app asks for Android's Bluetooth permission only when the user
  adds such a node. A ready-made node with commands of its own, first the
  LoStik (RN2483), gets a node program in front of it on the Raspberry Pi or
  the desktop; the board for USB is still to be chosen (maintainer,
  2026-12-23).
- **D3 — The app decides when to send.** Triggers: a distance travelled, a
  time, or a button. Per uplink it may choose data rate, power, *confirmed*
  and a link check. The app also composes the payload — one byte, or its
  position when the user wants that — or has the node send the position of
  its own GNSS receiver (maintainer, 2026-12-23). The node refuses what the
  region's rules forbid and says when the next uplink is possible.
- **D4 — The node reports facts.** Per uplink: frame counter, send time,
  frequency, data rate, power, airtime. Per downlink: receive window,
  frequency, data rate, RSSI, SNR, port and the content. In addition joins
  and link check answers. With every uplink and downlink comes the state of
  the radio at that moment. What a radio cannot tell is left out
  (maintainer, 2026-12-23).
- **D5 — Both views are joined, with three outcomes.** The app matches its
  node's report with the network's uplink by DevEUI, join session and frame
  counter:

  | Outcome | Condition |
  |---|---|
  | *heard* | The uplink arrives from the network, or the node receives an answer to it (link check, acknowledgement), also while the phone has no internet |
  | *not heard* | Neither, although the link to the network server was up from the sending until the end of the waiting time |
  | *unknown* | Neither, and the link was interrupted |

  The place is the position at the send time (FDS-4.3). A single uplink not
  heard is not yet a gap, because uplinks also collide; the app shows shares
  over several uplinks.
- **D6 — The downlink is measured with a read-only key.** If an uplink that
  requests an answer is *heard* but the node receives none, the downlink was
  lost or never sent; The Things Stack does not report which for a link
  check answer. The app shows this as *no answer*, not as a downlink gap.
  The app sends no application downlinks, so the key keeps its one right
  (REQ-F-175). Downlinks that others send are logged as well; `down/sent`
  and `txack` are subscribed only for a controlled node.
- **D7 — The airtime budget follows the network.** The app shows the budget
  and what is used, and plans its sending within it:

  | Network | Limits |
  |---|---|
  | The Things Network | the region's radio rules **and** the fair use policy: 30 s of uplink airtime and 10 downlinks per node per 24 h |
  | A network server of one's own (ChirpStack, The Things Stack) with one's own gateways | **only** the region's radio rules: the duty cycle in EU868; in other regions what applies there, such as a limit on the time per transmission or listening before sending |

  Examples for a payload of one byte (airtime calculated, 125 kHz):

  | Data rate | Airtime | The Things Network, per day | EU868 at 1 % duty cycle, per sub-band |
  |---|---|---|---|
  | SF7 | 46 ms | about 650 uplinks | one per 5 s, about 780 per hour |
  | SF12 | 1.2 s | about 25 uplinks | one per 2 min, about 30 per hour |

  On one's own network server an hour of mapping can thus hold more uplinks
  than a whole day on The Things Network. It shows the coverage of one's own
  gateways only. Link checks are off by default on The Things Network and
  counted against the 10 downlinks: whether the policy counts them is not
  stated, so the app takes the careful reading.
- **D8 — Keys end in the node.** The app never reads or stores the node's
  LoRaWAN keys; it knows the EUIs. *Changed 2026-12-23 (maintainer):* when a
  node is set up through the app (D11), the app passes the keys on once and
  then forgets them. It does not store, show again, log or export them.
- **D9 — Nothing new is uploaded.** Measurements of heard uplinks are
  uploaded as today. Uplinks not heard, downlinks and link checks stay in
  the app and its exports: the format of ttnmapper.org has no field for
  them (doc 09).
- **D10 — Order: a trial first, the app after release 1.0.**
  1. *Trial, no app code.* The maintainer's node program on the Pi sends
     while travelling and, after a small extension, logs every uplink with
     counter, time and position; the uplinks the network delivers are logged
     beside it. Comparing the
     two logs answers the question on which the rest depends: do the uplinks
     not heard show gaps that the heard ones do not? That LoRaMac-node is
     archived does not matter for a trial. A ready-made node (O3) is the
     alternative.
  2. *Protocol and firmware*, in a repository of its own, over USB.
  3. *Bluetooth LE* on the phones.

  The RFM95 on the Pi (WP-4.5) waits for the trial. If it is built, it is a
  native program that speaks the protocol of D2 over a local socket — the
  fallback TDS-6.4 already names — and so one more link, not a second
  design.
- **D11 — A node that only the mapper can reach is set up and controlled
  through the mapper** (maintainer, 2026-12-23): identity and keys, region,
  ADR, data rate, power, a new join. What can be set depends on the radio,
  and the node says so. A radio on the Raspberry Pi may choose its own way,
  such as a JSON file read by its node program; it then does not offer to be
  set up through the mapper.
- **D12 — The duty cycle limit can be switched off for each radio**
  (maintainer, 2026-12-23), because the mapper is a tool for engineers. It
  is on by default. Switching it off shows a brief warning, is visible as
  long as it lasts and is stored with the session; the node returns to the
  limit when it restarts or the mapper is gone. The other radio rules stay,
  and so does the planning by the fair use policy on The Things Network
  (D7).
- **D13 — ADR follows the way of measuring** (maintainer, 2026-12-23). In a
  drive test ADR is off and the app controls the data rate; that is the
  default. At a fixed place the user may switch ADR on, so that the
  measurement stands for a device installed there. The data rate, the power
  and whether ADR was on are stored with every uplink, because points
  measured in the two ways cannot be compared.

- **D14 — The channel can be chosen, and tested** (maintainer, 2026-12-24).
  Interference often hits single channels, and an average over all of them
  hides it. For a node that allows it the app may name the channel of an
  uplink. A *channel test* at a fixed place sends on each channel in turn,
  with one data rate and one power, so that whatever changes meanwhile
  affects all channels alike. The result is per gateway, because another
  gateway may hear what the tested one misses. An uplink with the outcome
  *unknown* (D5) does not count.

  The network decides which channels there are and can change them with any
  downlink, also with ADR off. The app therefore takes the list from the node
  after every uplink (document 11 §5.13).

  Twenty uplinks on each of eight channels in EU868 are 7 s of airtime at SF7
  and 3 min at SF12, more than The Things Network allows in a day. With the
  duty cycle they take about 8 min and 3 h. The app shows the time beforehand,
  and in the result the numbers and not only shares: with twenty uplinks a
  difference of two or three means nothing.

  The uplinks of a test are not uploaded: many points at one place, made to
  examine a gateway, add nothing to a coverage map (REQ-NF-007).

  An uplink on a chosen channel is sent once, also when the network asks for
  repeats. The LoStik cannot prevent repeats and then refuses the choice until
  the next join, so a test on it can end early (document 11 §11).

  The maintainer asked for the choice and the test. Sending once, no upload
  and the order after release 1.0 were proposed by Claude and accepted by the
  maintainer on 2026-12-24.

## Consequences

- 02: new REQ-F-186…189, and REQ-F-193…196 from the review of 2026-12-23,
  and REQ-F-201 (D14), all *Could* and after release 1.0; OP-17; §4.2 names
  the logging of downlinks as the exception to "no downlinks".
- 03: the help sheet of FDS-1.7 says what a network server of one's own
  changes. The functions follow when WP-4.7 is planned.
- 07: new WP-4.7; WP-4.5 waits for its trial.
- After a successful trial and before step 2 of WP-4.7, 05: `NodeSource`
  gets commands besides its observations; new modules `node-usb`, `node-ble`
  and their protocol building block; the store keeps sent uplinks and
  downlinks. 04: a symbol for *not heard* that cannot be mistaken for a
  measured level, the budget, and the node's setup.
- Apart from that help sheet, release 1.0 does not change. The database has
  versioned migrations (REQ-F-050), so the new records can be added later.
- The proxy relays uplinks only (ADR-0013 D7). Over a proxy the outcomes of
  D5 work, but downlinks sent by others are seen only by the node.
- Risk: firmware is a second product, with its own hardware, releases and
  radio rules. The trial comes first for that reason.
- OP-16 stays open: the study also bears on it, and it is settled with
  WP-4.5.

## Open questions (OP-17)

1. The result of the trial (D10).
2. Which stack for the firmware? Not LoRaMac-node, which is archived. The
   first candidate is RadioLib, the second arduino-lmic (comparison below).
3. Which board, with USB, Bluetooth LE and an SX1262 radio? Not the LoStik
   (D2).
4. Which regions come first? How the node gets its keys is settled in D11.
5. How long does the app wait before *not heard* (D5)?
6. Licence and name of the firmware's repository.

### Stacks that can replace LoRaMac-node (checked 2026-12-22)

| Stack | Licence, latest release | For | Against |
|---|---|---|---|
| **RadioLib** | MIT, 8.0.0 of 2026-11-07 | Class A complete and pre-certified (the LoRa Alliance's test tool passed for EU868 and US915); SX126x without limitations; ESP32 and nRF52 boards; duty cycle, dwell time, time on air and link check; in the maintainer's study | On an SX127x (RFM95) DIO0 and DIO1 must be wired together, or downlinks in the second receive window are missed; the SNR is read from the radio driver; 8.0 changed the API and the stored session |
| **arduino-lmic** (MCCI) | MIT, 6.1.0 of 2026-11-16 | SX127x and SX126x; reports the SNR; link check and session storage new in 6.1; tested by its maintainers on ESP32-S3 boards with an SX1262; in the maintainer's study | LoRaWAN 1.0.2 and 1.0.3 according to its README; no statement on certification found there |
| **LoRa Basics Modem** in USP (Semtech) | Clear BSD, 1.3.0 of 2026-11-17 | Semtech's own successor, with the most complete reports | Validated on Semtech's newer radios only; SX126x *buildable*, SX127x *experimental* and not on Linux |
| **Zephyr**, its own new LoRaWAN stack | Apache-2.0, in development | Reports RSSI, SNR and link check | Zephyr marks its LoRaWAN support *experimental*; the stack still changes from week to week |

Sources: the README, releases and header files of each project;
RadioLib's wiki pages *Certification* and *Radio compatibility*. For the
RFM95 on the Pi (WP-4.5) arduino-lmic is the first candidate, because it
needs no change of the wiring.

## Links

[02 Requirements REQ-F-177, REQ-F-183, REQ-F-186…189, OP-16, OP-17](../02-requirements.md),
[03 FDS FDS-1.7, FDS-4.3](../03-fds.md),
[05 TDS §4.2, §6.4](../05-tds.md),
[07 WP-4.5, WP-4.7](../07-implementation-plan.md),
[ADR-0013](ADR-0013-things-mapper-proxy.md),
[ADR-0014](ADR-0014-interfaces-as-modules.md).
