# 12 — Interface contract: power status

Status: **Draft** — version **0.1**, accepted by the maintainer on
2026-12-23; the writing side exists in the kiosk repository, the mapper does
not read it yet

| Rev | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-23 | R. Welling (with Claude) | First version (ADR-0014 D7), from the status file of the battery monitor in the kiosk repository, commit `31daab9` |
| 0.2 | 2026-12-23 | R. Welling (with Claude) | Accepted. §1, §3, §4: the power service ends the mapper in order through the system; *Shut down* in the mapper is the user's way; the board cuts the power after every switching off |

Related: [ADR-0014](adr/ADR-0014-interfaces-as-modules.md) D7 (decision);
[02 Requirements](02-requirements.md) REQ-F-192, REQ-NF-046;
[03 FDS](03-fds.md) FDS-2.5, FDS-15.4; [05 TDS](05-tds.md) TDS-3.33;
[06 Test plan](06-test-plan.md) TC-KI-11;
[07 Implementation plan](07-implementation-plan.md) WP-4.8.

---

## 1. Purpose

A Raspberry Pi in a car or on a pole may have a battery between the supply and
the computer (a UPS). Such boards differ in bus, commands and values. A program
of its own, the *power service*, knows the board. It watches the battery and
shuts the computer down in time. This document says how it tells the mapper
what is going on, so that any board can be used without a change in the mapper.

The mapper only shows the status. It never drives the board, and it never
decides about shutting down for lack of power: that has to work when the
mapper hangs too. Without a power service nothing is missing and nothing is
shown. Two ways lead to switching off: the power service when the battery is
low, which ends the mapper in order, and the user with *Shut down* in the
mapper, the only way the kiosk offers.

*Shall*, *should* and *may* are used as in the requirements.

## 2. The status file

- Path: `/run/things-mapper/ups.json`. The power service creates the folder and
  is the only one that writes in it. Another program that offers something to
  the mapper has a folder of its own ([document 11](11-node-interface.md) §2),
  because systemd removes the runtime folder of a service when it stops.
- Content: one JSON object in UTF-8, at most 4096 bytes, readable by every
  user.
- The power service replaces the file as a whole (write a new file in the same
  folder, then rename it) at least every 10 s, also when nothing has changed.
- A value that is not known is left out. Unknown members are ignored.

| Member | | Content |
|---|---|---|
| `power` | M | `input`: the supply works; `battery`: running on the battery; `unused`: the board is there but does not feed the computer; `unknown` |
| `time` | M | Unix time of the reading, in seconds |
| `ok` | O | `false`: no contact with the board; default `true` |
| `frozen` | O | `true`: the readings no longer change and are not to be trusted; default `false` |
| `battery_ok` | O | `false`: no usable battery |
| `battery_mv` | O | Battery voltage in mV |
| `battery_percent` | O | Charge from 0 to 100, only from a board that measures it. It is not estimated from the voltage |
| `charging`, `full` | O | State of charging |
| `battery_seconds` | O | Time on battery so far |
| `shutdown` | O | Reason in English, such as `battery low (3390 mV)` or `button pressed`, set when the power service is shutting the computer down; else `null` or left out |

## 3. Duties of the power service

1. It shuts the computer down in time by the normal way of the system
   (`systemctl poweroff`), whether a mapper runs or not. The system then
   asks the mapper to end and gives it time for that.
2. It starts early enough that the battery lasts for ending the programs and
   switching off.
3. It writes `shutdown` before it does so.
4. It needs nothing from the mapper and does not wait for an answer.
5. After every switching off, also one with *Shut down* in the mapper, it
   lets the board cut the power once the computer is off; otherwise the
   battery runs empty. A restart is no switching off.

## 4. Duties of the mapper

1. It reads the file every 5 s and treats it as data from outside: it checks
   size, types and ranges, and drops what does not fit.
2. The status counts as *unknown* when the file is missing after it has been
   there, when `ok` is `false` or `frozen` is `true`, and when `time` has not
   changed for 30 s. The mapper measures those 30 s with a clock that only runs
   forward, because the clock of a Raspberry Pi jumps when it is set.
3. It shows the status as FDS-15.4 describes, stores none of it with the
   measurements and sends it nowhere.
4. It does not press *Stop* by itself when `shutdown` appears; when the
   system asks it to end, it closes the session in order within 10 s
   (FDS-2.5). *Stop* would discard what waits for upload (REQ-F-082), while
   a session that the shutdown interrupts keeps it, and the kiosk goes on
   after the next start (FDS-2.5, FDS-2.4).

## 5. Examples

```json
{"ok":true,"time":1798035600,"power":"input","battery_ok":true,"battery_mv":4110,"charging":true,"full":false,"battery_seconds":0,"shutdown":null}
{"ok":true,"time":1798036322,"power":"battery","battery_ok":true,"battery_mv":3720,"battery_seconds":722,"shutdown":null}
{"ok":true,"time":1798041010,"power":"battery","battery_ok":true,"battery_mv":3390,"battery_seconds":5410,"shutdown":"battery low (3390 mV)"}
{"ok":false,"time":1798041020,"power":"unknown"}
```

## 6. The first power service

`pi/ups/things_mapper_ups.py` in the kiosk repository, read at commit
`31daab9`, for a PiUPS+ board. It writes all members above except
`battery_percent`, every 2 s, and replaces the file by renaming; it needs no
change for this contract. Its further members (`pi_ma`, `version` and others)
are for its own status command. According to the README of the board there, the
contact with the board works, while running on the battery and shutting down
have not been tested yet.

## 7. Change control

Adding a member needs a row in the revision table only. A change that removes a
member or gives it another meaning gets a new file name, so that a service and
a mapper of different age cannot misunderstand each other. The contract becomes
1.0 when a kiosk has been shut down by its power service with a mapper running
(TC-KI-11).
