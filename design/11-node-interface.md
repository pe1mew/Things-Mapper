# 11 — Interface contract: node interface

Status: **Draft** — interface version **0.1**, not yet built on either side

| Rev | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-22 | R. Welling (with Claude) | First version, from ADR-0016 D3–D8 (accepted 2026-12-22) |
| 0.2 | 2026-12-23 | R. Welling (with Claude) | §2: the socket has a folder of its own, `/run/things-mapper-node/`, with its permissions; §12: the messages as a JSON schema and the example lines as a file. The lines do not change, so the interface version stays 0.1 |

Related: [ADR-0016](adr/ADR-0016-node-interface.md) (decision),
[ADR-0015](adr/ADR-0015-controlled-node.md) (what the app does with it);
[02 Requirements](02-requirements.md) REQ-NF-048, REQ-F-177, REQ-F-186…189,
OP-16, OP-17; [05 TDS](05-tds.md) TDS-3.27, TDS-3.28, §6.4;
[06 Test plan](06-test-plan.md) TC-LB-08, TC-LB-09;
[07 Implementation plan](07-implementation-plan.md) WP-4.5, WP-4.7.

---

## 1. Purpose and status

A *node* is the LoRaWAN device whose uplinks are used for mapping. Most
nodes only travel along: the mapper has no connection to them, and this
document does not concern them. They stay the base case (REQ-NF-048).

This document is for a node that **is** connected: a program that drives a
radio on the Raspberry Pi, or a node with its own controller on a USB cable
or over Bluetooth LE. It describes the only way in which the mapper and such
a node talk to each other, whatever the LoRaWAN stack, the radio and the
connection. Whoever writes a node needs this document and nothing else from
Things Mapper.

What the interface does:

- the mapper asks the node to send an uplink, now;
- the node reports what it sent and what it received.

What it leaves out on purpose: the LoRaWAN keys, the content of downlinks,
the node's set-up, and positions measured by the node.

*Shall*, *should* and *may* are used as in the requirements. *Node* means
the program or firmware on the other side, *mapper* the Things Mapper
application.

## 2. Connections

A connection carries bytes in both directions and knows nothing of their
meaning. The messages are the same on each.

| Connection | For | How |
|---|---|---|
| Local socket | A node program on the same computer (Raspberry Pi, desktop) | Unix domain socket, type stream. The node program creates it and listens; the mapper connects. Default path `/run/things-mapper-node/node.sock` (below). No network port |
| USB | A node with its own controller | Serial port, 115 200 baud, 8 data bits, no parity, 1 stop bit, no flow control |
| Bluetooth LE | A node with its own controller | The Nordic UART service: service `6e400001-b5a3-f393-e0a9-e50e24dcca9e`, the mapper writes to `6e400002-…`, the node notifies on `6e400003-…`. Both characteristics require an encrypted link with a paired device. A line may be split over any number of packets |

The folder of the socket belongs to the node program alone; under systemd
its service creates it with `RuntimeDirectory=things-mapper-node`. No two
programs share a folder in `/run`, because systemd removes the runtime
folder of a service, with everything in it, when that service stops. A
second node program therefore has a folder of its own, such as
`/run/things-mapper-node-2/`, and the path is part of the node's settings in
the mapper. Access is given by the file permissions: the folder has mode
0750 and the socket 0660, with a group that the user of the mapper belongs
to.

One mapper is connected at a time; a node program closes a second connection
at once.

Opening a USB port can restart a node, and a node can restart by itself.
Both sides cope with that: a node says *hello* after every start (§5.1).

For a try-out by hand, a terminal is enough, for example
`socat - UNIX-CONNECT:/run/things-mapper-node/node.sock`.

## 3. Lines

- Each message is one JSON object on one line, in UTF-8, ended by a line
  feed. A carriage return before it is ignored.
- A line from the mapper has at most 256 bytes, a line from the node at most
  1024, the line feed included. A longer line is dropped as a whole.
- Every object has the member `type`. The other members follow in any order.
- A line that does not begin with `{` is no message. The mapper ignores it,
  so that a controller's start-up text does no harm. A node shall not write
  its log to the connection.
- Member names carry their unit: `_ms`, `_s`, `_hz`, `_dbm`, `_db`. Numbers
  are plain decimal numbers. EUIs and device addresses are strings of upper
  case hexadecimal digits, most significant byte first.
- **A value that is not known is left out.** It is never guessed and never
  replaced by 0.
- Unknown types, members and list entries are ignored. Names that begin with
  `x_` are free for a node's own use and will never be defined here.

## 4. Version and abilities

The interface has a version `major.minor`, separate from the revision of
this document.

- A new **minor** version only adds: message types, optional members, list
  entries. Both sides keep working with any other minor version.
- A new **major** version changes or removes something. The mapper refuses a
  node with another major version and shows a message that names both.
- While the major version is **0**, everything can still change, and both
  numbers must be equal. Version 1.0 follows when two node programs on
  different stacks have passed the tests of §12.

The node lists its abilities in `can` of *hello*. The mapper offers the user
only what is listed:

| Ability | Meaning |
|---|---|
| `send` | Sends an uplink when the mapper asks. A node without it sends by itself, and the mapper only listens |
| `data_rate`, `power`, `confirmed`, `link_check` | The option of the same name in *send* works |
| `position` | Puts the position from *send* in the payload |
| `snr` | Reports the SNR of downlinks |

The names of program, stack and radio are for people. The mapper shows them
in Diagnostics and shall not decide anything by them.

## 5. Messages

M = always present, O = optional (left out when unknown or not applicable).

### 5.1 `hello` — both directions

The mapper sends it after connecting, and again whenever it has sent nothing
for 30 s. The node answers with its own *hello*, followed by *state*. The
node also sends both without being asked, right after it has started. It
answers whatever version the mapper names; refusing is up to the mapper (§4).

| Member | From | | Content |
|---|---|---|---|
| `version` | both | M | Interface version, `"0.1"` |
| `dev_eui` | node | M | 16 hexadecimal digits |
| `region` | node | M | Channel plan, such as `EU868`, `US915`, `AS923-1` |
| `can` | node | M | List of abilities (§4); may be empty |
| `data_rates` | node | O | The data rates of uplinks, slowest first; M with the ability `data_rate` |
| `power_min_dbm`, `power_max_dbm` | node | O | Range for `power_dbm`; M with the ability `power` |
| `program`, `stack`, `radio` | node | O | Names and versions, at most 40 characters each |

A data rate is written as spreading factor and bandwidth in kHz, `SF7BW125`,
never as a number (`DR5`), because that number means something else in each
region. Other modulations: `FSK50` for 50 kbit/s; a further one needs a new
minor version.

### 5.2 `state` — node

Sent after *hello*, when the join state changes, and after each uplink as
soon as its receive windows are closed.

| Member | | Content |
|---|---|---|
| `join` | M | `joined`, `joining` or `not_joined` |
| `busy` | M | `true` from the start of an uplink or join until its receive windows are closed |
| `dev_addr` | O | Device address of the present session, 8 digits; M when joined |
| `fcnt` | O | Frame counter of the last uplink |
| `wait_ms` | O | Time until the region's rules allow the next uplink; 0 = now |
| `airtime_ms`, `downlinks`, `over_s` | O | Airtime sent and downlinks received in the last `over_s` seconds, joins included; `over_s` is at most 86 400, and less when the node has not counted that long |

*State* closes an uplink: when it reports `busy` as `false` and no
*received* came since *sent*, there was no answer.

The node joins by itself, with the keys it holds and the waiting times its
stack prescribes. There is no message to make it join.

### 5.3 `send` — mapper

| Member | | Content |
|---|---|---|
| `id` | M | Number of the request, from 1, higher with each request on this connection |
| `data_rate` | O | One of `data_rates`; without it the node decides (its setting, or ADR) |
| `power_dbm` | O | Within the range of *hello*; the node takes the nearest lower step it has |
| `confirmed` | O | `true`: ask the network for an acknowledgement; default `false` |
| `link_check` | O | `true`: ask the network for a link check; default `false` |
| `position` | O | Object with `lat` and `lon` (degrees, WGS 84), and optionally `alt` (m) and `hdop` |

The payload is **one byte** of any value unless the message has a
`position`. The mapper knows the place itself, so a position in the payload
would only cost airtime: with the nine bytes of the present test program 57
ms instead of 46 ms at SF7, and 1.5 s instead of 1.2 s at SF12 (calculated,
125 kHz). The mapper therefore sends `position` only when the user has asked
for it, for another receiver of the data. How the node codes it is up to the
node; its documentation gives the payload formatter.

The node sends **at once or not at all**. The mapper asks because of a
place, and a later uplink would belong to another one. There is no queue.

### 5.4 `refused` — node

| Member | | Content |
|---|---|---|
| `id` | O | The request; left out for a line that could not be read |
| `reason` | M | See below |
| `wait_ms` | O | When a new request makes sense |
| `text` | O | Explanation in English for Diagnostics, at most 100 characters |

| Reason | Meaning |
|---|---|
| `busy` | An uplink or join is under way |
| `not_joined` | There is no session |
| `limit` | The region's rules forbid it now (duty cycle, dwell time, listen before talk) |
| `not_possible` | An option, data rate or power the node does not have, or a payload too long for the data rate |
| `radio` | The radio does not answer or reports an error |
| `unreadable` | The line is no JSON object, or a member that is always present is missing |

A refused request has used no airtime and no frame counter.

### 5.5 `sent` — node

One message per frame counter, also for uplinks the node sent by itself.

| Member | | Content |
|---|---|---|
| `id` | O | The request; left out when the node sent by itself |
| `kind` | M | `data` or `join` |
| `age_ms` | M | Time since the **end** of the transmission (§7) |
| `dev_addr`, `fcnt` | O | Session and frame counter, all 32 bits; M for `data` |
| `data_rate` | M | As in §5.1 |
| `airtime_ms` | M | Of all transmissions of this frame together |
| `frequency_hz` | O | |
| `power_dbm` | O | As the stack counts it. Stacks differ in whether they include the antenna, so the value compares uplinks of one node, not of two |
| `confirmed` | O | Default `false` |
| `port`, `size` | O | LoRaWAN port and payload length in bytes |
| `transmissions` | O | How often the frame was sent, default 1. When it is more, `age_ms` counts from the last one |

### 5.6 `received` — node

One message per downlink meant for this node.

| Member | | Content |
|---|---|---|
| `kind` | M | `data` or `join` (the network accepted a join) |
| `age_ms` | M | Time since the end of the reception (§7) |
| `window` | M | 1 or 2 |
| `rssi_dbm` | M | |
| `snr_db` | O | M with the ability `snr` |
| `dev_addr` | O | M for `join`: the address of the new session |
| `fcnt_up` | O | Frame counter of the uplink whose window it came in; M for `data` |
| `data_rate`, `frequency_hz` | O | |
| `ack` | O | `true` when it acknowledges a confirmed uplink; default `false` |
| `port`, `size` | O | Left out when it carries no application data |

The content of a downlink is not reported. The mapper has no use for it.

### 5.7 `link_check` — node

The network's answer to a link check; it follows the *received* that carried
it.

| Member | | Content |
|---|---|---|
| `fcnt_up` | M | Frame counter of the uplink that asked |
| `margin_db` | M | Margin of the best gateway above the demodulation limit |
| `gateways` | M | Number of gateways that received the uplink |

## 6. The course of an uplink

```mermaid
sequenceDiagram
    participant M as Mapper
    participant N as Node
    participant G as Network
    M->>N: hello
    N->>M: hello, state (joined, not busy)
    M->>N: send, id 17
    N->>G: uplink
    G-->>N: answer in window 1 or 2, or none
    N->>M: sent, id 17
    opt an answer came
        N->>M: received
        N->>M: link_check, if asked for
    end
    N->>M: state (not busy, wait_ms)
```

The node reports *sent* as soon as its stack tells it. With some stacks that
is only after the receive windows; `age_ms` makes up for the delay.

| Step | Time |
|---|---|
| Node answers *hello* | Within 2 s; during an uplink at the latest when its windows are closed |
| Node starts the transmission after *send* | Within 1 s, else it answers *refused* |
| Mapper waits for *sent* or *refused* | 30 s, then the request counts as *unknown* and the mapper sends *hello*. A report that comes later still counts |
| Mapper sends something | At least every 30 s while it is connected |
| Node takes the mapper as gone | After 90 s without a line, or when the connection closes |

The 30 s cover the longest regular case: LoRaWAN lets the network open the
first window up to 15 s after the uplink and the second one a second later.

## 7. Times

A small node has no correct clock, so no message holds a time of day. The
node reports with `age_ms` how long ago the event was, measured with a clock
that only runs forward, at the moment it writes the line.

The mapper takes the arrival of the line minus `age_ms` as the time of the
event, on the time scale of its positions (TDS-10.5), and looks up the place
as for any other uplink (FDS-4.3). The time the line itself needs is
neglected.

A node may keep reports while no mapper is connected and deliver them after
*hello* with their correct age, the oldest first.

## 8. Duties of the node

1. It shall never send LoRaWAN keys or session keys over the connection, in
   any form.
2. It shall keep the region's radio rules by itself, whatever the mapper
   asks, joins included.
3. It shall store the frame counters and the join counter so that none is
   ever used twice, also after a loss of power.
4. With the ability `send` it shall not send data uplinks by itself while a
   mapper is connected, apart from what the LoRaWAN protocol demands.
5. When the mapper is gone, it may return to sending by itself. It then
   keeps the limits of its network by its own setting: on The Things Network
   also the fair use policy.
6. It shall report every uplink and join it sends, also those the mapper did
   not ask for.
7. It shall answer every *send* with either *sent* or *refused*.
8. It shall survive any line it receives.
9. It names in its documentation the interface version it implements, its
   payload format, and how it gets its keys.

## 9. Duties of the mapper

1. It treats every line as data from outside: it checks lengths, ranges and
   types, drops what does not fit, and counts it in Diagnostics.
2. It has at most one *send* open.
3. It plans within the airtime budget of the user's network (REQ-F-189). The
   mapper knows the network from the profile, the node does not. The node's
   refusal is the safety net, not the plan.
4. It matches *sent* with the network's report by DevEUI, device address and
   frame counter, and gives each uplink one of the outcomes of ADR-0015 D5:
   *heard*, *not heard* or *unknown*. The node alone can prove *heard*, by
   an answer, but never *not heard*.
5. When the connection breaks, the session goes on. The mapper tries again
   (TDS-6.4), and what was sent meanwhile is *unknown* unless the node
   reports it later.
6. It sends `position` only when the user has switched that on, because
   every user of the application on the network server can then read it.
7. A *hello* it did not ask for means that the node has restarted: an open
   request becomes *unknown*, and abilities are read again.
8. A node whose `dev_eui` is not in the profile is shown with its DevEUI and
   a hint; the mapper asks it for nothing.

## 10. Example

A node program on the Raspberry Pi, one uplink with a link check, then a
request that comes too early. `>` is the mapper, `<` the node; the marks are
not part of the lines.

```
> {"type":"hello","version":"0.1"}
< {"type":"hello","version":"0.1","dev_eui":"0011223344556677","region":"EU868","can":["send","data_rate","power","confirmed","link_check","position","snr"],"data_rates":["SF12BW125","SF11BW125","SF10BW125","SF9BW125","SF8BW125","SF7BW125"],"power_min_dbm":2,"power_max_dbm":14,"program":"example-node 0.1","stack":"RadioLib 8.0.0","radio":"SX1276"}
< {"type":"state","join":"joined","busy":false,"dev_addr":"260B1A2C","fcnt":117,"wait_ms":0,"airtime_ms":4210,"downlinks":2,"over_s":36000}
> {"type":"send","id":17,"data_rate":"SF7BW125","power_dbm":14,"link_check":true}
< {"type":"sent","id":17,"kind":"data","age_ms":1180,"dev_addr":"260B1A2C","fcnt":118,"data_rate":"SF7BW125","airtime_ms":46,"frequency_hz":868300000,"power_dbm":14,"port":1,"size":1}
< {"type":"received","kind":"data","age_ms":130,"window":1,"rssi_dbm":-97,"snr_db":7.5,"fcnt_up":118,"data_rate":"SF7BW125","frequency_hz":868300000}
< {"type":"link_check","fcnt_up":118,"margin_db":12,"gateways":3}
< {"type":"state","join":"joined","busy":false,"dev_addr":"260B1A2C","fcnt":118,"wait_ms":3400,"airtime_ms":4256,"downlinks":3,"over_s":36004}
> {"type":"send","id":18,"data_rate":"SF7BW125"}
< {"type":"refused","id":18,"reason":"limit","wait_ms":2900,"text":"duty cycle"}
```

The smallest useful node only reports what it sends by itself:

```
< {"type":"hello","version":"0.1","dev_eui":"0011223344556677","region":"EU868","can":[]}
< {"type":"state","join":"joined","busy":false,"dev_addr":"260B1A2C"}
< {"type":"sent","kind":"data","age_ms":20,"dev_addr":"260B1A2C","fcnt":5,"data_rate":"SF9BW125","airtime_ms":165}
```

## 11. Can the stacks deliver this?

Read in the header files on 2026-12-22, not run: RadioLib at commit
`e51d3af` (the one of the maintainer's test node),
`src/protocols/LoRaWAN/LoRaWAN.h`; and arduino-lmic at tag `v6.1.0`,
`src/lmic/lmic.h`.

| Needed for | RadioLib | arduino-lmic |
|---|---|---|
| Frame counter, data rate, frequency, power of an uplink | `LoRaWANEvent_t` | `LMIC.seqnoUp`, `freq`, `txpow`, data rate |
| End of the transmission | Not in the event: the start set with `scheduleTransmission()` plus `getLastToA()` | `LMIC.txend` |
| Airtime | `getLastToA()` | To be calculated by the node from data rate and length |
| Receive window | Return value of `sendReceive()` | `TXRX_DNW1`, `TXRX_DNW2` |
| RSSI and SNR of a downlink | `LoRaWANEvent_t.power`; the SNR from the radio driver (ADR-0015) | `LMIC.rssi`, `LMIC.snr` (four times the SNR) |
| Link check | `sendMacCommandReq()`, `getMacLinkCheckAns()` | `LMIC_requestLinkCheck()` |
| Time until the next uplink | `timeUntilUplink()` | `LMIC.globalDutyAvail` |
| Device address | `getDevAddr()` | `LMIC.devaddr` |

`sendReceive()` returns only after the receive windows. A node on RadioLib
therefore reports *sent* late, which §6 allows.

On the network's side both servers name the device address and the frame
counter of an uplink: The Things Stack in `end_device_ids.dev_addr`
(`identifiers.proto` at `8647e9f`) and `uplink_message.f_cnt`; ChirpStack in
`dev_addr` and `f_cnt` of `UplinkEvent` (`integration.proto` at `fbdd5bf`).

## 12. Tests and change control

- **Files for both sides.**
  [node-interface.schema.json](node-interface.schema.json) describes every
  message exactly (JSON Schema, draft 2020-12), and
  [node-interface.examples.txt](node-interface.examples.txt) holds the lines
  of §10 as a file. The text of this document holds where they differ.
- **Test node.** `testing` holds a scripted node that plays both dialogues
  of §10 and the faults of TC-LB-08 and TC-LB-09. The lines of §10 are test
  data: whoever changes them changes the tests.
- **For authors of a node.** The same script, run the other way round, plays
  the mapper against a real node and checks §3 to §8. It is a tool for
  developers and stands outside the applications (REQ-C-015).
- **Changes** are made here first, with a row in the revision table and,
  when the lines change, a new interface version. Node programs and firmware
  live in repositories of their own, under the licence their stack allows,
  and name the version they implement (ADR-0016 D8).

## 13. Open points

| Point | Settled with |
|---|---|
| How a node program on the Raspberry Pi gets its keys (OP-16) | WP-4.5 |
| Pairing over Bluetooth LE: which method, and what the user sees | WP-4.7, first board (OP-17) |
| The control lines of the USB port, which restart some boards | WP-4.7, first board |
| How long the app waits before *not heard* (OP-17) | the trial of ADR-0015 |
