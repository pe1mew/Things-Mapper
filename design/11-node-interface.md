# 11 — Interface contract: node interface

Status: **Draft** — interface version **0.3**, accepted by the maintainer on
2026-12-24 (0.2 on 2026-12-23). Both node programs of the kiosk repository
speak it; the mapper's side is not built yet

| Rev | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-22 | R. Welling (with Claude) | First version, from ADR-0016 D3–D8 (accepted 2026-12-22) |
| 0.2 | 2026-12-23 | R. Welling (with Claude) | §2: the socket has a folder of its own, `/run/things-mapper-node/`, with its permissions; §12: the messages as a JSON schema and the example lines as a file. The lines do not change, so the interface version stays 0.1 |
| 0.3 | 2026-12-23 | R. Welling (with Claude) | Interface version **0.2**, after the maintainer's review: the content of uplinks and downlinks and the state of the radio with each of them (§5.2, §5.5, §5.6); the mapper composes the payload or asks for the node's own position (§5.3); set-up through the mapper with *commission*, *configure*, *join* and *settings* (§5.8–§5.11); duty cycle limit can be switched off per radio (§5.12); pairing with a number, ready-made nodes behind a node program (§2); longer lines (§3); RN2483 (§11). Frequency, receive window and RSSI can be left out; ADR by the way of measuring (§5.3) |
| 0.4 | 2026-12-23 | R. Welling (with Claude) | Powers are those of the radio, in dBm, without antenna gain and cable loss (REQ-F-198; §3, §5.1, §5.3, §5.5, §5.6, §8, §11). The lines do not change, so the interface version stays 0.2 |
| 0.5 | 2026-12-23 | R. Welling (with Claude) | Accepted by the maintainer; no change to the content |
| 0.6 | 2026-12-24 | R. Welling (with Claude) | §8, new duty 11: a node program leaves the mapper's GNSS receiver alone (document 13). The lines do not change, so the interface version stays 0.2 |
| 0.7 | 2026-12-24 | R. Welling (with Claude) | Interface version **0.3**: the mapper can name the channel of an uplink, and *state* lists the channels the network allows now (§4, §5.2, §5.3, §5.5, new §5.13, §9, §10, §11; REQ-F-201) |
| 0.8 | 2026-12-24 | R. Welling (with Claude) | Version 0.3 accepted by the maintainer. New: a node that cannot prevent repeats refuses a named channel, which is the case for the LoStik (§5.4, §5.13, §9, §11). The lines do not change, so the interface version stays 0.3 |

Related: [ADR-0016](adr/ADR-0016-node-interface.md) (decision),
[ADR-0015](adr/ADR-0015-controlled-node.md) (what the app does with it); [02
Requirements](02-requirements.md) REQ-NF-048, REQ-F-177, REQ-F-186…189,
REQ-F-193…196, REQ-F-198, REQ-F-201, OP-16, OP-17; [05 TDS](05-tds.md)
TDS-3.27, TDS-3.28, §6.4; [06 Test plan](06-test-plan.md) TC-LB-08,
TC-LB-09; [07 Implementation plan](07-implementation-plan.md) WP-4.5,
WP-4.7.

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

- the mapper sets the node up — keys, region, settings — as far as the node
  allows that;
- the mapper has the node send an uplink, now, with a payload the mapper
  composes or with the position of the node's own GNSS receiver;
- the node reports what it sent and what it received, the content included,
  with the state of the radio at that moment.

What it leaves out on purpose: reading a key back, which no message makes
possible, and sending downlinks, which is up to the network.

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

**Pairing over Bluetooth LE.** Keys and airtime are behind this connection,
so the node accepts only a phone that has been paired with a number of six
digits (LE Secure Connections, passkey entry). The phone's own system asks
for it. A node with a screen shows a new random number for each pairing. A
node without a screen has a fixed number, different for each node and for
example printed on it. One number for all nodes shall not be used:
Meshtastic nodes without a screen and MeshCore nodes start with 123456, and
Meshtastic itself advises to change it (`bluetooth.mdx` at `fcf4cbb`,
`faq.md` at `0ec9083`).

**Ready-made nodes with commands of their own**, such as the LoStik (an
RN2483 with text commands on USB), are connected through a node program that
translates. For the mapper such a node is one on the local socket; the USB
port belongs to the node program. The row *USB* is for a node whose own
controller speaks this interface.

One mapper is connected at a time; a node program closes a second connection
at once.

Opening a USB port can restart a node, and a node can restart by itself.
Both sides cope with that: a node says *hello* after every start (§5.1).

For a try-out by hand, a terminal is enough, for example
`socat - UNIX-CONNECT:/run/things-mapper-node/node.sock`.

## 3. Lines

- Each message is one JSON object on one line, in UTF-8, ended by a line
  feed. A carriage return before it is ignored.
- A line from the mapper has at most 1024 bytes, a line from the node at
  most 2048, the line feed included. A longer line is dropped as a whole.
- Every object has the member `type`. The other members follow in any order.
- A line that does not begin with `{` is no message. The mapper ignores it,
  so that a controller's start-up text does no harm. A node shall not write
  its log to the connection.
- Member names carry their unit: `_ms`, `_s`, `_hz`, `_dbm`, `_db`, `_mv`,
  `_c`. Numbers are plain decimal numbers. EUIs, device addresses and keys
  are strings of upper case hexadecimal digits, most significant byte first;
  a payload is written the same way, two digits per byte in the order of
  sending.
- **Powers are those of the radio** (REQ-F-198). A transmit power is the
  output power of the radio, an RSSI the strength at its input, both in dBm
  as the radio reports them. Antenna gain and the loss in cables and
  connectors are in neither: they are up to the engineer who set up the
  node, and the mapper neither asks for them nor corrects for them. Where a
  stack counts the antenna in, the node converts to the output power.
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
| `frequency` | *send* can name the channel, and *state* lists the channels (§5.13) |
| `own_position` | Has a GNSS receiver of its own and sends its position as the payload when asked |
| `commission` | Takes its identity and keys from the mapper (§5.8) |
| `join` | Starts a join when the mapper asks |
| `snr` | Reports the SNR of downlinks |

Which settings the mapper can change is in `settable` of *hello*. What a
radio cannot do is not listed, and the mapper does not offer it. A node may
also be set up in its own way: a node program on the Raspberry Pi can take
identity, keys and settings from a JSON file of its own. It then lists
neither `commission` nor anything in `settable`; the mapper shows the
settings and says that they are changed in the node's program. Such a file
should use the member names of §5.8 and §5.9.

The names of program, stack and radio are for people. The mapper shows them
in Diagnostics and shall not decide anything by them.

## 5. Messages

M = always present, O = optional (left out when unknown or not applicable).

### 5.1 `hello` — both directions

The mapper sends it after connecting, and again whenever it has sent nothing
for 30 s. The node answers with its own *hello*, followed by *state* and
*settings*. The node also sends the three without being asked, right after
it has started. It answers whatever version the mapper names; refusing is up
to the mapper (§4).

| Member | From | | Content |
|---|---|---|---|
| `version` | both | M | Interface version, `"0.3"` |
| `dev_eui` | node | O | 16 hexadecimal digits; left out while the node has none |
| `region` | node | O | Channel plan, such as `EU868`, `US915`, `AS923-1`; left out while none is set |
| `can` | node | M | List of abilities (§4); may be empty |
| `settable` | node | O | List of the settings the mapper can change (§5.9); without it none |
| `regions` | node | O | The channel plans the node knows; M when `region` is in `settable` |
| `data_rates` | node | O | The data rates of uplinks, slowest first; M with the ability `data_rate` |
| `power_min_dbm`, `power_max_dbm` | node | O | Range for `power_dbm`, the output power of the radio (§3); M with the ability `power` |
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
| `fcnt`, `fcnt_down` | O | Frame counter of the last uplink and of the last downlink |
| `adr` | O | `true` when the network may change data rate and power |
| `data_rate`, `power_dbm` | O | What the next uplink uses when *send* names nothing else |
| `duty_cycle` | O | `false` while the duty cycle limit is switched off (§5.12) |
| `frequencies_hz` | O | The channels on which the node may send its next data uplink, as the network has left them (§5.13); M with the ability `frequency` when joined. Only in *state* itself, not in the object `state` below |
| `wait_ms` | O | Time until the region's rules allow the next uplink; 0 = now |
| `airtime_ms`, `downlinks`, `over_s` | O | Airtime sent and downlinks received in the last `over_s` seconds, joins included; `over_s` is at most 86 400, and less when the node has not counted that long |
| `supply_mv`, `temperature_c` | O | Supply voltage and temperature of the node |
| `position` | O | Last position of the node's own GNSS receiver: `lat` and `lon` (degrees, WGS 84), optionally `alt` (m), `hdop`, `satellites`, and `age_ms`, the age of the fix. Left out without a valid fix |

**The state at an event.** Every *sent* and *received* has an object `state`
with these members: the state of the radio at the moment of that uplink or
downlink, not at the moment of writing. In it every member is optional; the
node gives what its stack and its sensors tell it.

*State* closes an uplink: when it reports `busy` as `false` and no
*received* came since *sent*, there was no answer.

A node that has keys joins by itself, with the waiting times its stack
prescribes, and stores its session. *Join* (§5.10) is only for a new session
on demand.

### 5.3 `send` — mapper

| Member | | Content |
|---|---|---|
| `id` | M | Number of the request, from 1, higher with each request of any type on this connection |
| `payload` | O | The content of the uplink; `""` for an empty one |
| `own_position` | O | `true`: the node sends the position of its own GNSS receiver as the payload |
| `port` | O | LoRaWAN port, 1 to 223; M with `payload`. With `own_position` the node takes its own port when none is named |
| `data_rate` | O | One of `data_rates`; without it the setting of the node applies, or ADR |
| `power_dbm` | O | Output power of the radio (§3), within the range of *hello*; the node takes the nearest lower step it has |
| `frequency_hz` | O | The channel, one of `frequencies_hz` in the last *state* (§5.13); without it the node picks one, as LoRaWAN prescribes |
| `confirmed` | O | `true`: ask the network for an acknowledgement; default `false` |
| `link_check` | O | `true`: ask the network for a link check; default `false` |

Exactly one of `payload` and `own_position` is present. **What the payload
holds is up to the mapper**; the node sends it as it is and adds nothing.
The mapper has three choices:

| Choice | Payload | Airtime at SF7 and SF12 |
|---|---|---|
| Nothing but coverage (the default) | one byte of any value: the mapper knows the place itself | 46 ms, 1.16 s |
| The mapper's position, when the user has switched that on for another receiver of the data | Cayenne LPP, 11 bytes: channel 1, type GPS (`0188`), then latitude and longitude in steps of 0.0001° and altitude in steps of 0.01 m, 3 bytes each | 62 ms, 1.48 s |
| The node's own position, with the ability `own_position` | composed by the node, which names the format in its documentation; Cayenne LPP is recommended | depends on the format |

The airtimes are calculated for 125 kHz. The Things Stack and ChirpStack
decode Cayenne LPP without a script, and the mapper knows the result (FDS
§3.2.3). Its steps of 0.0001° are about 11 m from north to south: enough for
another receiver, while the mapper keeps the exact place.

**ADR** lets the network choose data rate and power. It is a setting of the
node (§5.9), and which one is right depends on the way of measuring. The
mapper is made for drive tests, so its default is **off**: when a node
reports ADR on and the user has not chosen that, the mapper switches it off
before a session starts.

| Way of measuring | `adr` | What *send* names |
|---|---|---|
| Moving, a drive test (the default) | `false` | `data_rate`, and `power_dbm` when the user wants that: every point is measured in the same way |
| At a fixed place | `true`, when the user chooses so | neither: the network chooses, as it would for a device installed there, so the result stands for that use |

An uplink that names `data_rate` or `power_dbm` is sent with ADR off,
whatever the setting is. The header of arduino-lmic gives the same advice:
*if mobile turn off* (`LMIC_setAdrMode`, `lmic.h` at `v6.1.0`). What applied
to an uplink is in its `state` (§5.2).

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
| `no_keys` | The node has no keys to join with |
| `no_position` | `own_position` was asked, but the receiver has no valid fix |
| `limit` | The region's rules forbid it now (duty cycle, dwell time, listen before talk) |
| `not_possible` | An option, setting, data rate or power the node does not have, a payload too long for the data rate, or a channel that is not in `frequencies_hz`, does not allow the data rate or cannot be used because of the network's repeats (§5.13) |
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
| `airtime_ms` | M | Of all transmissions of this frame together; calculated from length and data rate when the stack does not tell it |
| `frequency_hz` | O | The channel; M when *send* named it |
| `power_dbm` | O | Output power of the radio at this uplink (§3) |
| `confirmed` | O | Default `false` |
| `port`, `payload` | O | What was sent; M for `data`, unless the frame carried only MAC commands |
| `transmissions` | O | How often the frame was sent, default 1. When it is more, `age_ms` counts from the last one |
| `state` | M | The state of the radio at this uplink (§5.2) |

### 5.6 `received` — node

One message per downlink meant for this node, with its content.

| Member | | Content |
|---|---|---|
| `kind` | M | `data` or `join` (the network accepted a join) |
| `age_ms` | M | Time since the end of the reception (§7) |
| `port`, `payload` | O | The content, decrypted by the node. Left out when the downlink carries no application data, such as an acknowledgement |
| `fcnt` | O | Frame counter of the downlink |
| `fcnt_up` | O | Frame counter of the uplink whose window it came in; M for `data` |
| `window` | O | 1 or 2 |
| `rssi_dbm` | O | As the radio reports it (§3) |
| `snr_db` | O | M with the ability `snr` |
| `data_rate`, `frequency_hz` | O | |
| `ack` | O | `true` when it acknowledges a confirmed uplink; default `false` |
| `confirmed` | O | `true` when the network asks for an acknowledgement; the node's stack gives it |
| `pending` | O | `true` when the network says that more is waiting |
| `dev_addr` | O | M for `join`: the address of the new session |
| `state` | M | The state of the radio at this downlink (§5.2) |

Because the node decrypts the content, the mapper needs no key for it. The
mapper shows it as it came, with its port, and keeps it with the session; it
is never uploaded (ADR-0015 D9).

### 5.7 `link_check` — node

The network's answer to a link check; it follows the *received* that carried
it.

| Member | | Content |
|---|---|---|
| `fcnt_up` | M | Frame counter of the uplink that asked |
| `margin_db` | M | Margin of the best gateway above the demodulation limit |
| `gateways` | M | Number of gateways that received the uplink |

### 5.8 `commission` — mapper

Gives the node its identity on the network. Only for a node with the ability
`commission`.

| Member | | Content |
|---|---|---|
| `id` | M | Number of the request |
| `dev_eui` | O | Only for a node that has none or lets it be changed; else *refused* |
| `join_eui` | M | 16 hexadecimal digits |
| `app_key` | M | 32 hexadecimal digits |
| `nwk_key` | O | 32 hexadecimal digits, for a network on LoRaWAN 1.1 |

The node stores them, drops the session it had, answers with *settings* and
joins. Only joining over the air (OTAA) is offered; there is no message for
the keys of a fixed session (ABP).

### 5.9 `configure` — mapper

Changes settings; those that are not named stay as they are. When one of
them is not possible, the node changes nothing and answers *refused*; else
it answers *settings*. It keeps them, also after a loss of power, except
`duty_cycle` (§5.12).

| Member | | Content |
|---|---|---|
| `id` | M | Number of the request |
| `region` | O | One of `regions`; the node drops its session and joins again |
| `sub_band` | O | 1 to 8, in regions where a network uses a part of the channels, such as US915 |
| `adr` | O | `true`: the network may change data rate and power |
| `data_rate`, `power_dbm` | O | For uplinks that name nothing else |
| `duty_cycle` | O | `false` switches the duty cycle limit off (§5.12) |

### 5.10 `join` — mapper

Only the member `id`. The node drops its session and joins anew; it answers
with *sent* of the kind `join` with that `id`, or with *refused*. *Received*
or *state* tells the outcome.

### 5.11 `settings` — node

Sent after *hello* and *state*, after each change, and as the answer to
*commission* and *configure*. It has the members of *configure* with the
values that apply, also those that cannot be changed, and in addition:

| Member | | Content |
|---|---|---|
| `id` | O | The request it answers |
| `join_eui` | O | |
| `keys` | M | `true` when the node has keys. The keys themselves are never sent |

### 5.12 Switching off the duty cycle limit

The mapper is a tool for engineers. For a node with `duty_cycle` in
`settable` the user can switch the limit off, for each radio separately: to
measure faster than the limit allows on a cable or in a shielded room, or
where the rules of the place permit it. In Europe the limit is part of the
radio rules, and whoever switches it off answers for that.

- The limit is **on** after every start of the node, and again when the
  mapper is gone (§6). The node does not store the switch; the mapper sends
  it again after each *hello* for as long as the user leaves it off.
- Only the duty cycle is lifted. The channels, the highest power, the
  longest time per transmission, listening before sending and the waiting
  times for joins stay as they are.
- The node keeps counting `airtime_ms`, and *state* says
  `"duty_cycle":false`.
- The fair use policy of The Things Network is no radio rule. The mapper
  keeps planning by it (§9).

### 5.13 Choosing the channel

Normally the node picks a channel for each uplink at random. To find out how
a gateway receives on each channel, for example where one suffers from
interference, the mapper can name it.

**The channels belong to the network.** A node begins with the channels of
its region, and the network changes them whenever it wants:

| Command of the network | What it does to the channels |
|---|---|
| Channel list in the answer to a join (CFList) | Adds channels, or switches a part of them on |
| `NewChannelReq` | Adds, moves or removes a channel and sets its data rates |
| `LinkADRReq` | Switches channels on and off, and says how often an uplink is repeated |

Switching ADR off does not prevent this. ChirpStack asks for its channels in
steps of their own, apart from ADR
(`_request_custom_channel_reconfiguration` and
`_request_channel_mask_reconfiguration` in `downlink/data.rs` at `fbdd5bf`),
and LoRaMac-node takes over a new set of channels with ADR off
(`RegionCommonLinkAdrReqVerifyParams` in `RegionCommon.c` at `dcbcfb3`).
Therefore:

1. **The node obeys the network.** It carries these commands out and answers
   them as its stack does. What the mapper asks changes neither the channels
   nor that answer.
2. **The list is always fresh.** A class A node gets such commands only at a
   join and in the receive windows after an uplink. *State*, which closes
   both, lists the channels that apply from then on. The mapper uses the
   last list only and has no channel plans of its own.
3. **The choice holds for one uplink.** A stack that can only switch
   channels on and off switches the others off for that uplink. Afterwards
   the node restores what the network wants, including a change that came
   with the answer.
4. **An uplink on a named channel is sent once**, also when the network has
   asked for repeats. A stack picks a new channel for each repeat (RadioLib:
   `selectChannels()` in the loop over `nbTrans`, `LoRaWAN.cpp` at
   `72be77d`), and that would hide a loss on the channel that is tested. The
   network misses nothing: repeats only make it more likely that an uplink
   arrives. For all other uplinks its number holds. A node that cannot
   prevent the repeats refuses the channel with `not_possible` as long as
   the network asks for them; the LoStik is such a node (§11).
5. **The region's rules stay.** The duty cycle counts as always. Where a
   region limits the time on one channel or demands that a node changes
   channels, the node keeps to that and answers *refused* with `limit`.
   Joins are not affected by the choice.

A channel outside the list is never used. The Things Stack ignores an uplink
on a frequency that it has not given to the node (`searchUplinkChannel()` in
`networkserver/utils.go` at `v3.36`), and the mapper would take that for a
loss on the air.

## 6. The course of an uplink

```mermaid
sequenceDiagram
    participant M as Mapper
    participant N as Node
    participant G as Network
    M->>N: hello
    N->>M: hello, state (joined, not busy), settings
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
| Node answers *commission* and *configure* | Within 2 s |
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

When a stack does not tell the time of an event, the node estimates it as
well as it can, for example from the start of the transmission plus the
calculated airtime.

A node may keep reports while no mapper is connected and deliver them after
*hello* with their correct age, the oldest first.

## 8. Duties of the node

1. It shall never send LoRaWAN keys or session keys over the connection, in
   any form, not even in part.
2. It shall take keys only from a mapper that has reached it as §2 says:
   over the guarded socket, the cable, or a paired Bluetooth link.
3. It shall keep the region's radio rules by itself, whatever the mapper
   asks, joins included. The only exception is the duty cycle while the
   mapper has switched it off (§5.12). A region limits the *radiated* power,
   which the node cannot know. It keeps its *output* power at or below that
   figure; whoever connects an antenna with gain sets a lower one.
4. It shall store the frame counters and the join counter so that none is
   ever used twice, also after a loss of power. A radio that cannot store
   them joins anew after each start.
5. With the ability `send` it shall not send data uplinks by itself while a
   mapper is connected, apart from what the LoRaWAN protocol demands.
6. When the mapper is gone, it switches the duty cycle limit on and may
   return to sending by itself. It then keeps the limits of its network by
   its own setting: on The Things Network also the fair use policy.
7. It shall report every uplink, join and downlink, also those the mapper
   did not ask for, each with the state of the radio.
8. It shall answer every request: *send* and *join* with *sent* or
   *refused*, *commission* and *configure* with *settings* or *refused*.
9. It shall survive any line it receives.
10. It names in its documentation the interface version it implements, the
    format of `own_position`, and how it is set up when not through the
    mapper.
11. A node program does not read the mapper's GNSS receiver ([document
    13](13-gnss-receiver.md) §2). It offers `own_position` only with a
    receiver of its own.

## 9. Duties of the mapper

1. It treats every line as data from outside: it checks lengths, ranges and
   types, drops what does not fit, and counts it in Diagnostics.
2. It has at most one request open.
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
6. It sends a position, its own or the node's, only when the user has
   switched that on, because every user of the application on the network
   server can then read it.
7. A *hello* it did not ask for means that the node has restarted: an open
   request becomes *unknown*, and abilities and settings are read again.
8. A node whose `dev_eui` is not in the profile, or that has none, is shown
   with what it says of itself. The mapper offers to set it up or to add it
   to the profile, and asks it for nothing else until then.
9. **Keys pass through and are forgotten.** The user enters them for
   *commission*; the mapper sends them to the node and then clears them. It
   never stores, shows again, logs or exports them, and they appear in no
   error report. When the node has keys already, the mapper asks before it
   replaces them.
10. It offers only what `can` and `settable` list. Before the duty cycle
    limit is switched off it shows a brief warning, and as long as it is off
    this is visible with the node and stored with the session.
11. In a channel test (REQ-F-201) it takes the channels from the list and
    compares the list after every uplink. A channel that has disappeared
    gets no more uplinks, and the result says so; a new one is not added to
    a running test. The same holds for a channel in the list that the node
    refuses with `not_possible`; the result then gives the node's `text`.
    When no channel is left, the test ends and keeps what it has.

## 10. Example

`>` is the mapper, `<` the node; the marks are not part of the lines. The
keys are examples.

A node program on the Raspberry Pi: one uplink of one byte with a link
check, answered with a downlink that also carries data; then a request that
comes too early. After that an uplink on a chosen channel: with the answer the
network switches off another one, 867.9 MHz, so the next request is refused.

```
> {"type":"hello","version":"0.3"}
< {"type":"hello","version":"0.3","dev_eui":"0011223344556677","region":"EU868","can":["send","data_rate","power","frequency","confirmed","link_check","join","snr"],"settable":["adr","data_rate","power_dbm","duty_cycle"],"data_rates":["SF12BW125","SF11BW125","SF10BW125","SF9BW125","SF8BW125","SF7BW125"],"power_min_dbm":2,"power_max_dbm":14,"program":"example-node 0.2","stack":"RadioLib 8.0.0","radio":"SX1276"}
< {"type":"state","join":"joined","busy":false,"dev_addr":"260B1A2C","fcnt":117,"fcnt_down":41,"wait_ms":0,"airtime_ms":4210,"downlinks":2,"over_s":36000,"frequencies_hz":[868100000,868300000,868500000,867100000,867300000,867500000,867700000,867900000]}
< {"type":"settings","keys":true,"join_eui":"8899AABBCCDDEEFF","region":"EU868","adr":false,"data_rate":"SF7BW125","power_dbm":14,"duty_cycle":true}
> {"type":"send","id":17,"port":1,"payload":"00","data_rate":"SF7BW125","power_dbm":14,"link_check":true}
< {"type":"sent","id":17,"kind":"data","age_ms":1180,"dev_addr":"260B1A2C","fcnt":118,"data_rate":"SF7BW125","airtime_ms":46,"frequency_hz":868300000,"power_dbm":14,"port":1,"payload":"00","state":{"fcnt":118,"fcnt_down":41,"adr":false,"data_rate":"SF7BW125","power_dbm":14,"duty_cycle":true,"airtime_ms":4256,"downlinks":2,"over_s":36003,"supply_mv":5080,"temperature_c":31}}
< {"type":"received","kind":"data","age_ms":130,"port":10,"payload":"0164","fcnt":42,"fcnt_up":118,"window":1,"rssi_dbm":-97,"snr_db":7.5,"data_rate":"SF7BW125","frequency_hz":868300000,"state":{"fcnt":118,"fcnt_down":42,"adr":false,"data_rate":"SF7BW125","power_dbm":14,"duty_cycle":true,"airtime_ms":4256,"downlinks":3,"over_s":36004,"supply_mv":5080,"temperature_c":31}}
< {"type":"link_check","fcnt_up":118,"margin_db":12,"gateways":3}
< {"type":"state","join":"joined","busy":false,"dev_addr":"260B1A2C","fcnt":118,"fcnt_down":42,"wait_ms":3400,"airtime_ms":4256,"downlinks":3,"over_s":36004,"frequencies_hz":[868100000,868300000,868500000,867100000,867300000,867500000,867700000,867900000]}
> {"type":"send","id":18,"port":1,"payload":"00","data_rate":"SF7BW125"}
< {"type":"refused","id":18,"reason":"limit","wait_ms":2900,"text":"duty cycle"}
> {"type":"send","id":19,"port":1,"payload":"00","data_rate":"SF7BW125","power_dbm":14,"frequency_hz":867100000}
< {"type":"sent","id":19,"kind":"data","age_ms":1160,"dev_addr":"260B1A2C","fcnt":119,"data_rate":"SF7BW125","airtime_ms":46,"frequency_hz":867100000,"power_dbm":14,"port":1,"payload":"00","state":{"fcnt":119,"fcnt_down":42,"adr":false,"duty_cycle":true}}
< {"type":"received","kind":"data","age_ms":110,"fcnt":43,"fcnt_up":119,"window":1,"rssi_dbm":-99,"snr_db":6.5,"data_rate":"SF7BW125","frequency_hz":867100000,"state":{"fcnt":119,"fcnt_down":43,"adr":false,"duty_cycle":true}}
< {"type":"state","join":"joined","busy":false,"dev_addr":"260B1A2C","fcnt":119,"fcnt_down":43,"wait_ms":3400,"airtime_ms":4302,"downlinks":4,"over_s":36012,"frequencies_hz":[868100000,868300000,868500000,867100000,867300000,867500000,867700000]}
> {"type":"send","id":20,"port":1,"payload":"00","data_rate":"SF7BW125","power_dbm":14,"frequency_hz":867900000}
< {"type":"refused","id":20,"reason":"not_possible","text":"channel switched off by the network"}
```

A new node over Bluetooth LE that is set up through the mapper and joins.
The mapper switches ADR off, its default, asks for an uplink with the
position of the node's own receiver, and then lifts the duty cycle limit, as
the user chose:

```
> {"type":"hello","version":"0.3"}
< {"type":"hello","version":"0.3","dev_eui":"0011223344556688","region":"EU868","can":["send","data_rate","own_position","commission","join","snr"],"settable":["region","adr","data_rate","duty_cycle"],"regions":["EU868","US915"],"data_rates":["SF12BW125","SF11BW125","SF10BW125","SF9BW125","SF8BW125","SF7BW125"]}
< {"type":"state","join":"not_joined","busy":false}
< {"type":"settings","keys":false,"region":"EU868","adr":true,"duty_cycle":true}
> {"type":"commission","id":1,"join_eui":"8899AABBCCDDEEFF","app_key":"00112233445566778899AABBCCDDEEFF"}
< {"type":"settings","id":1,"keys":true,"join_eui":"8899AABBCCDDEEFF","region":"EU868","adr":true,"duty_cycle":true}
< {"type":"sent","kind":"join","age_ms":15,"data_rate":"SF9BW125","airtime_ms":206,"state":{"join":"joining","duty_cycle":true}}
< {"type":"received","kind":"join","age_ms":40,"window":1,"rssi_dbm":-88,"snr_db":9,"dev_addr":"260B77F0","state":{"join":"joined","duty_cycle":true}}
< {"type":"state","join":"joined","busy":false,"dev_addr":"260B77F0"}
> {"type":"configure","id":2,"adr":false}
< {"type":"settings","id":2,"keys":true,"join_eui":"8899AABBCCDDEEFF","region":"EU868","adr":false,"duty_cycle":true}
> {"type":"send","id":3,"own_position":true,"data_rate":"SF9BW125"}
< {"type":"sent","id":3,"kind":"data","age_ms":20,"dev_addr":"260B77F0","fcnt":0,"data_rate":"SF9BW125","airtime_ms":206,"port":2,"payload":"018807F2CB00C80E0003E8","state":{"adr":false,"supply_mv":3910,"position":{"lat":52.0907,"lon":5.1214,"alt":10,"hdop":0.9,"satellites":11,"age_ms":400}}}
< {"type":"state","join":"joined","busy":false,"dev_addr":"260B77F0","fcnt":0}
> {"type":"configure","id":4,"duty_cycle":false}
< {"type":"settings","id":4,"keys":true,"join_eui":"8899AABBCCDDEEFF","region":"EU868","adr":false,"duty_cycle":false}
```

The smallest useful node only reports what it sends by itself:

```
< {"type":"hello","version":"0.3","dev_eui":"0011223344556677","region":"EU868","can":[]}
< {"type":"state","join":"joined","busy":false,"dev_addr":"260B1A2C"}
< {"type":"settings","keys":true}
< {"type":"sent","kind":"data","age_ms":20,"dev_addr":"260B1A2C","fcnt":5,"data_rate":"SF9BW125","airtime_ms":165,"port":1,"payload":"00","state":{"adr":true}}
```

## 11. Can the stacks deliver this?

Read, not run. On 2026-12-22 in the header files: RadioLib at commit
`e51d3af` (the one of the maintainer's test node),
`src/protocols/LoRaWAN/LoRaWAN.h`; and arduino-lmic at tag `v6.1.0`,
`src/lmic/lmic.h`. On 2026-12-23 in Microchip's command reference for the
RN2483, DS40001784G, for the node program in front of a LoStik.

| Needed for | RadioLib | arduino-lmic | RN2483 (LoStik) |
|---|---|---|---|
| Frame counter, data rate, power of an uplink | `LoRaWANEvent_t` | `LMIC.seqnoUp`, data rate, `txpow` | `mac get upctr`, `mac get dr`, `mac get pwridx` |
| Frequency of an uplink | `LoRaWANEvent_t` | `LMIC.freq` | No command: left out |
| End of the transmission | Not in the event: the start set with `scheduleTransmission()` plus `getLastToA()` | `LMIC.txend` | No command: estimated from the answer `ok` plus the airtime |
| Airtime | `getLastToA()` | To be calculated by the node from data rate and length | To be calculated by the node program |
| Content of a downlink | `sendReceive()` | `LMIC.frame`, `dataBeg`, `dataLen` | `mac_rx <port> <data>` |
| Receive window | Return value of `sendReceive()` | `TXRX_DNW1`, `TXRX_DNW2` | No command: left out |
| RSSI and SNR of a downlink | `LoRaWANEvent_t.power`; the SNR from the radio driver (ADR-0015) | `LMIC.rssi`, `LMIC.snr` (four times the SNR) | `radio get rssi` (from firmware 1.0.5), `radio get snr` |
| Link check | `sendMacCommandReq()`, `getMacLinkCheckAns()` | `LMIC_requestLinkCheck()` | `mac set linkchk`, `mac get mrgn`, `mac get gwnb`: at an interval in seconds, not per uplink |
| Time until the next uplink | `timeUntilUplink()` | `LMIC.globalDutyAvail` | No command, only the refusal `no_free_ch` |
| Duty cycle limit off | `setDutyCycle(false)` | `LMIC_setupChannelGroup()` with `txcap` 1 | `mac set ch dcycle <channel> 0` for each channel |
| Channels allowed now | `channelMasks` and the channel tables, `protected` | `LMIC.channelMap`, `LMIC.channelFreq` | `mac get ch status`, `mac get ch freq` for each channel |
| Naming the channel | No function; `channelFlags`, the channels that are next, is `protected` and does not touch the network's masks | `LMIC_disableChannel()`, `LMIC_enableChannel()` | `mac set ch status` for each channel |
| Keys | `beginOTAA()` | supplied by the node's own code | `mac set appkey`; there is no command to read them |
| Device address | `getDevAddr()` | `LMIC.devaddr` | `mac get devaddr` |

`sendReceive()` returns only after the receive windows. A node on RadioLib
therefore reports *sent* late, which §6 allows. The RN2483 reports the least
of the three; that is why the frequency, the receive window and the RSSI are
optional. A LoStik suits the search for places without coverage, but it says
less about the downlink than the other two.

**Channels.** The two rows on channels were read on 2026-12-24: RadioLib at
`72be77d`, arduino-lmic at `v6.1.0`, and for the RN2483 the commands that
the LoStik program of the kiosk repository uses (`things_mapper_lostik.py`
at `d9dfbe4`). *Protected* means that a node program reaches it in a class
derived from `LoRaWANNode`. With the other two, rule 3 of §5.13 needs care:
the choice and the network's command change the same switches. A LoStik
gains something: it cannot report which channel it took, but knows the one
the mapper named.

**Limit of the LoStik.** The RN2483 has no command to prevent the repeats
that the network asks for with `LinkADRReq`. Once that has happened, the
LoStik program refuses a named channel until the next join, because the
repeats would go out on other channels. Only a confirmed uplink is still
possible, which it sends once. A channel test on a LoStik can therefore end
early; a node on RadioLib does not have this limit
(`things_mapper_lostik.py` and `dragino/stack_radiolib.cpp` in the kiosk
repository at `fc2bedc`).

Both programs have sent one uplink on each of the eight channels, and the
network server reported the same frequencies (`pi/node/README.md` there at
`fbf94a0`).

**Power.** RadioLib hands its value to the radio, limited only to what the
radio can do (`setPhyProperties()` in `LoRaWAN.cpp`): it is the output
power. For EU868 its highest value is 16 dBm (`powerMax` in
`LoRaWANBands.cpp`), which is the LoRaWAN limit for *radiated* power, and it
uses that until the program or the network sets less. An antenna with more
gain than the cable loses then goes over the limit. The header of
arduino-lmic says of `LMIC.radio.txpow` that it is the radio's idea of
power, to be lowered by the gain of the antenna. The RN2483 takes an index,
for example 1 for 14 dBm; its node program translates.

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
- **Test node.** `testing` holds a scripted node that plays the dialogues of
  §10 and the faults of TC-LB-08 and TC-LB-09. The lines of §10 are test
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
| The first board for USB and Bluetooth LE. It is not the LoStik, which gets a node program in front of it (§2) | WP-4.7 (OP-17) |
| The control lines of the USB port, which restart some boards | WP-4.7, first board |
| How long the app waits before *not heard* (OP-17); left open by the maintainer on 2026-12-23 | the trial of ADR-0015 |

Settled by the maintainer on 2026-12-23: a node program on the Raspberry Pi
gets its keys through the mapper or from a file of its own, as it chooses
(§4), and pairing over Bluetooth LE uses a six-digit number (§2).
