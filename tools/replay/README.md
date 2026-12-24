# Replay tool

`thingsmapper-replay` plays a recorded drive again: the messages of the
network server from a broker, and the track as the sentences of a GPS
receiver. To the app it looks like the real thing, so a drive can be tested at
a desk. It is a tool for developers and part of no app (REQ-C-015); the design
is in FDS-16 and TDS-9.4.

**Two rules**

- A recording contains the ids of nodes and gateways and their positions. Do
  not publish it, and never commit one that is not anonymised.
- Replayed messages must never reach ttnmapper.org. Switch contributing off in
  the app, or let it upload to a stub server (document 09, obligation 7).

## Build

It needs JDK 21, also to run; set `JAVA_HOME` when your default is older. From
the root of the repository:

```sh
./gradlew -p tools/replay check installDist
```

The command is then `tools/replay/build/install/thingsmapper-replay/bin/thingsmapper-replay`.
Every command explains its options with `--help`.

## Commands

| Command | What it does |
|---|---|
| `record --host … --topic … file.jsonl` | Writes what arrives to a new file, a line for each message, until Ctrl-C |
| `publish file.jsonl` | Sends a recording to a broker, unchanged and at its own pace |
| `track file.gpx` | Writes a track, GPX 1.1 or the log of a receiver, to stdout as NMEA sentences |
| `local file.jsonl [file.gpx]` | Is a broker itself, on this computer only, and does both in step, once the app listens |

- The password of `--user` comes from the variable `REPLAY_PASSWORD`, or the
  tool asks for it. It is no option, because others can see those.
- `--speed 4` goes four times as fast; `--loop` starts again at the end.
- `--rewrite old=new` gives the topics another start, such as another application.
- `--now` moves the times in JSON messages and in the sentences, as if it all
  happens now. `local` always does that: the mapper refuses a position from
  before the day it was built (document 13 §4). Messages in Protobuf keep their
  times.
- Without HDOP and satellites in the track, the sentences say 0.9 and 9: the
  mapper takes no position without HDOP.

Topics to record:

| Network | Topic |
|---|---|
| The Things Stack | `v3/<application>@<tenant>/devices/+/up` |
| ChirpStack | `application/<id>/device/+/event/up` |

## With the app

`local` waits on `127.0.0.1:1883`, without TLS and for any user and password.
[`socat`](http://www.dest-unreach.org/socat/) turns its output into a serial port:

```sh
socat pty,raw,echo=0,link=/tmp/gnss exec:'thingsmapper-replay local drive.jsonl drive.gpx'
```

The desktop application then uses `/tmp/gnss` as its receiver. For a phone on a
cable, `adb reverse tcp:1883 tcp:1883` leads its own `127.0.0.1` to this
computer; the phone keeps its own position. For another computer, such as a
Raspberry Pi, run Mosquitto and use `publish`.
