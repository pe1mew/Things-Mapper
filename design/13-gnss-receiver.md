# 13 — Interface contract: GNSS receiver

Status: **Draft** — version **0.1**, accepted by the maintainer on
2026-12-24; the reading side (`position-serial`, WP-2.11) is built and tested
with a simulated port, not yet with a receiver (TC-PO-19)

| Rev | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-24 | R. Welling (with Claude) | First version (ADR-0014 D6 and D7) |
| 0.2 | 2026-12-24 | R. Welling (with Claude) | Accepted. §9: the height of the receiver on the shield measured, it is the one above sea level; §10: no open point left |
| 0.3 | 2026-12-25 | R. Welling (with Claude) | The reading side is built (WP-2.11). §3: a sentence of the maker of the receiver is ignored; §4: an HDOP of 0 counts as none; §7: when the refusal to open the port is shown |

Related: [ADR-0014](adr/ADR-0014-interfaces-as-modules.md) D6, D7 (decision);
[02 Requirements](02-requirements.md) REQ-F-030, REQ-F-032, REQ-P-004;
[03 FDS](03-fds.md) FDS-4.1; [05 TDS](05-tds.md) TDS-3.31, §9.1, §9.3;
[06 Test plan](06-test-plan.md) TC-PO-06, 07, 19, 20;
[07 Implementation plan](07-implementation-plan.md) WP-2.11, WP-2.12.

---

## 1. Purpose

On the Raspberry Pi and the desktop the mapper gets its position from a GNSS
receiver on a serial port, on a shield or on USB. Such receivers speak a
published standard, NMEA 0183, but the standard leaves much open and
receivers differ in what they send. This document says which part of it the
mapper uses, how a position comes out of it, and who may read the port. Any
receiver that keeps to it works without a change in the mapper.

On a phone Android delivers finished positions; only §5, the height,
concerns the phone too. A receiver inside a node is the node's own affair
([document 11](11-node-interface.md), `own_position`).

*Shall*, *should* and *may* are used as in the requirements.

## 2. The port

- A serial port with 8 data bits, no parity, 1 stop bit and no flow control,
  at the speed of the settings, 9600 baud by default. A shield is
  `/dev/serial0`; a receiver on USB has a lasting name under
  `/dev/serial/by-id/`.
- **One reader.** What arrives on a serial port goes to the program that
  reads first, so two readers each get parts of sentences. The receiver that
  the mapper is set to belongs to the mapper alone. No other program shall
  read it while the mapper runs: no node program, no time service, no test
  program. Whoever needs a position has a receiver of its own; a node
  program is given what it has to send (document 11 §5.3).
- **The lock.** Every program that opens the port shall first take its lock
  (`flock` with `LOCK_EX | LOCK_NB`), and leave the port alone when it does
  not get it. The mapper does so through jSerialComm (`SerialPort_Posix.c`
  at `ff8a78f9e1`). The lock only stops programs that ask for it; that is
  why the rule above is needed.
- **The mapper only listens.** It sends nothing to the receiver. Commands
  differ per make; whoever wants another speed, rate or choice of sentences
  sets that up outside the mapper.

## 3. The sentences

| Sentence | | What the mapper takes from it |
|---|---|---|
| `RMC` | M | Date and time (UTC), status, latitude, longitude, speed in knots, true course |
| `GGA` | M | Time, quality, number of satellites, HDOP, height above mean sea level |
| `GSA` | O | Whether the position has a height (`3`) or not (`2`) |

The two letters before the name say which satellites were used (`GP`, `GL`,
`GA`, `GN` for several systems, and others). The mapper accepts any two and
makes no difference between them. All other sentences are ignored, also those of
the maker of the receiver, whose names start with `P`: they have a form of their
own, and `PGRMC` would else be taken for `RMC`.

## 4. From sentences to a position

1. **A sentence** runs from `$` to the end of the line and has at most 120
   characters; the standard allows 82, but receivers with more decimals
   exceed that. The mapper treats it as data from outside: a sentence that
   is too long, has no checksum or a wrong one, or has a value that is no
   number or out of range is dropped and counted in Diagnostics.
2. **A position** is one `RMC` and one `GGA` with the same time, in either
   order. A half without its partner is dropped when a sentence with another
   time arrives.
3. **It is valid** when the status in `RMC` is `A`, the quality in `GGA` is
   1 to 5, and latitude, longitude and HDOP are present. Quality 0 means no
   position; 6 is estimated, 7 entered by hand and 8 simulated, so none of
   these is measured (REQ-C-015). Without HDOP the accuracy would be
   unknown, and the app would treat the position like a fixed one (FDS-4.2).
   An HDOP of 0 is impossible and counts as none.
4. **Its time** is the date and time in `RMC`, years counted from 2000: the
   time of the position, not of its arrival. A date before the day the
   mapper was built cannot be right, and the position is not used. That
   happens with old receivers, because GPS counts its weeks only to 1024 and
   then starts again.
5. **Its values**: accuracy is HDOP × 5 m (FDS-4.1); a knot is 0.514444 m/s;
   the course is left out when the field is empty.
6. The mapper keeps at most one position per second (REQ-F-182).

## 5. Height

There are two kinds of height: above mean sea level, and above the
ellipsoid, the smooth figure that satellite navigation calculates with. The
difference depends on the place; in Utrecht the ellipsoid gives 43.6 m more
(GeographicLib *GeoidEval*, EGM2008, 2026-12-24).

**In the mapper, height is always in metres above mean sea level**, on every
platform, in every export and in every upload. The Things Stack defines
`altitude` the same way (`metadata.proto` at `v3.36`).

- *A receiver on a serial port:* the height in `GGA`, unchanged. It is left
  out when the field is empty or the last `GSA` says that the position has
  no height.
- *A phone:* `Location.getAltitude()` is above the ellipsoid. From Android
  14 on, Android converts it (`AltitudeConverter`). On older phones the
  mapper subtracts the *geoidal separation*, which is in the `GGA` sentences
  of the phone's own receiver (`OnNmeaMessageListener`). When the phone does
  not give those, the height is left out.
- *A fixed position:* the user enters the height above sea level.
- *A node that sends its own position:* the height as the node sends it; the
  mapper cannot know which kind it is.

Two consequences. The original app uploads the phone's height unchanged
(`AppAggregate.kt:331` at `be325ba`), so at the same place the two apps
report different heights; TGT-03 allows that. And GeoJSON reserves the third
coordinate for the height above the ellipsoid (RFC 7946 §4), so the export
gives the height as a property (FDS §3.6).

## 6. Duties of the receiver and of its set-up

1. The receiver sends `RMC` and `GGA` for each position, and should send one
   position per second.
2. The speed of the port is enough for what the receiver sends. At 9600 baud
   960 characters per second fit; `RMC`, `GGA` and `GSA` together take about
   205 (calculated). A receiver for several systems that also lists all
   satellites in view may need a higher speed, or fewer sentences.
3. Its date and time are right, in UTC.
4. On the computer nothing else uses the port: no login console, no gpsd.
   The user of the mapper is in the group `dialout`.

## 7. What the mapper shows

| On the port | Shown (04, *Position source*) |
|---|---|
| The port is not there, or disappears | *receiver not connected*; tried again every 5 s |
| The system refuses to open it | *no right to read this port*; after the port has worked only when it is refused twice in a row, because the system gives a receiver that is plugged in again its rights a moment later than its name |
| Another program has the lock | *port in use by another program*; tried again every 5 s |
| For 5 s nothing, or no sentence with a right checksum | *no data on this port at 9600 baud* |
| Right sentences, no valid position | *connected, no position yet* |
| A valid position | accuracy, satellites and age |

## 8. Examples

A position, as a receiver for GPS alone and one for several systems send it:

```text
$GPGGA,143204.000,5205.1660,N,00507.1220,E,1,09,0.90,4.2,M,43.6,M,,*6B
$GPGSA,A,3,02,05,07,13,15,18,21,29,30,,,,1.60,0.90,1.32*08
$GPRMC,143204.000,A,5205.1660,N,00507.1220,E,26.93,271.40,231226,,,A*56

$GNRMC,143204.00,A,5205.16600,N,00507.12200,E,26.93,271.40,231226,,,A*78
$GNGGA,143204.00,5205.16600,N,00507.12200,E,1,12,0.62,4.2,M,43.6,M,,*42
```

Both give 52.0861, 5.1187 at 2026-12-23T14:32:04Z, 4.2 m above sea level,
13.85 m/s, course 271.4°. The first has 9 satellites, HDOP 0.90 and accuracy
4.5 m, the second 12 satellites, HDOP 0.62 and accuracy 3.1 m.

No position yet:

```text
$GPGGA,143150.000,,,,,0,03,,,M,,M,,*79
$GPRMC,143150.000,V,,,,,,,231226,,,N*49
```

## 9. The first receiver

The Quectel L80 on the Dragino LoRa/GPS HAT. By its *GPS Protocol
Specification* V1.2 (for the L80-R) it sends RMC, VTG, GGA, GSA, GSV and
GLL, with every field that §3 needs.

On one point that specification contradicts the standard: it describes the
height in `GGA` as height above the ellipsoid, and its example has a
separation of 0.0 m at a place where *GeoidEval* gives −4.7 m. **The
receiver itself follows the standard.** Read for a minute on LAB-Pi3
(2026-12-24), it gave a separation of more than 40 m, as belongs to the
Netherlands, in all 60 `GGA` sentences. Its height, taken as one above the
ellipsoid, would lie more than 30 m below sea level. So the height is used
as it comes.

In that minute it sent 479 right sentences, eight per second and about 500
characters, half of what 9600 baud can carry. `RMC` came before `GGA`, and
for 59 of the 60 both were found with the same time; the cause of the one
exception was not looked into. By §4 it costs one position at most.

## 10. Change control

The lines of §8 are test data (TC-PO-20): whoever changes a rule in §3 to §5
changes the tests with it and adds a row to the revision table. The contract
becomes 1.0 when the receiver on the shield and one on USB have passed
TC-PO-19.
