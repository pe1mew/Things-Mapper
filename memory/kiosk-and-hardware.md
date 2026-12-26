# Raspberry Pi kiosk and test hardware

Read when working on the kiosk, or before planning a test on a real device.

## The kiosk repository

- **The Raspberry Pi kiosk is developed in a repository of its own**
  (maintainer, 2026-12-22): `pe1mew/Things-Mapper-rpi3b-draginoshield`,
  public. State at its commit `31daab9` (2026-12-23):
  - Hardware: Raspberry Pi 3 Model B Rev 1.2, 800×480 DSI touch display,
    Dragino LoRa/GPS HAT (RFM95, Quectel L80), Raspberry Pi OS on Debian 13,
    64-bit. The GPS is on `/dev/ttyAMA0`; the LoRa pins are in its README.
  - There: scripts that strip the system and start one app full screen in
    labwc (`pi/`), and test code, "not the app": a GPS screen in C with GTK3
    and a movable keypad, and a LoRaWAN node with RadioLib (`preliminary/`).
  - Proven according to its READMEs: GPS fix, LoRaWAN join, position uplink
    decoded by the network, a downlink in the first receive window, a restart
    without a new join. Not proven: the second receive window, where ADR-0015
    expects losses with RadioLib on this radio unless DIO0 and DIO1 are wired
    together; range; touch with a real finger.
  - **The radio side there is independent of the mapper** (maintainer,
    2026-12-22; `AGENTS.md`, hard constraint 9), and the mapper on the kiosk
    is a variant of the one modular application (ADR-0014), not an app of
    its own. **The Pi 3B is a supported kiosk** (REQ-P-004). With 1 GB it is
    the tightest target: 400 MB for the application (REQ-NF-004), measured
    as early as the first package of WP-2.1 (OP-6, R-18): done on 2026-12-23,
    figures in TDS §9.3.
  - **How it was measured:** over SSH, without installing: unpack the arm64
    package with `dpkg-deb -x` in the home folder (not in `/tmp`, which is
    memory there), start it with `DISPLAY=:0` over the running demo, ask the X
    server for the window and its pixels until there is a picture. Between
    runs drop the application's files from the page cache with
    `posix_fadvise`, which needs no root. That is not the same as a start
    after booting: also reboot and measure the first start, or first stop
    the user services `xdg-desktop-portal*`.
  - **A UPS (PiUPS+)** has a battery monitor there since 2026-12-23
    (`pi/ups/`, commit `31daab9`), which writes `/run/things-mapper/ups.json`
    (`design/12-power-status.md`) and shuts the Pi down. Running on the
    battery is not tested yet; work on the board is paused, according to its
    README.
  - **A LoStik** (RN2483 on USB, 57600 baud, text commands) is to get a node
    program of its own there. It reports no frequency, airtime or receive
    window, and RSSI only from firmware 1.0.5 (document 11 §11, from
    Microchip's manual DS40001784G).
  - **The RadioLib node sets no transmit power**
    (`preliminary/lorawan-node/`), so RadioLib starts at 16 dBm at the radio
    on EU868. That is the LoRaWAN limit for *radiated* power: with an antenna
    that gains more than the cable loses, set a lower one (document 11 §11).
    Told to the maintainer on 2026-12-23; antenna and cable are up to the
    maintainer (REQ-F-198).
  - That repository has no licence file and no `AGENTS.md`; the rules here
    (installation id, resource economy, no upstream code) are therefore not
    visible there.

- **The map trial on a Pi** (2026-12-23): `./gradlew -p app
  :desktop:mapTrialFiles` collects the program without a Java; the runtime and
  the launcher come from the arm64 package of CI, with the class path in
  `thingsmapper.cfg` changed. Start a second `Xwayland :7 -shm -geometry
  800x480` as a client of labwc to compare without touching the kiosk's setup.
- **A package on a Pi without installing it** (2026-12-25): the class archives only fit in `/opt/thingsmapper`. Unpack with
  `dpkg-deb -x`, then `unshare -rm`, a `tmpfs` over `/opt` and a bind mount of the unpacked folder: only that process sees it,
  and nothing on the Pi changes. The scripts are in `~/tm-step5` on both Pis (`in-place.sh`, `try.sh`, `look.py`). To know when
  the map is there, compare the mean colour of a place in it (`grim -g`), not the whole picture.
- **Measuring the whole app on a Pi** (2026-12-26): `~/tm-step5/send` on both Pis has `lat.sh` (response time), `flood.sh`
  (many uplinks, memory), `drive.sh` (a made-up receiver on a virtual serial port) and `click.py` (taps through X). They need
  no server and send nothing out: `broker.py` is a small MQTT broker on the Pi itself. More than about 30 uplinks a second on the
  Pi 3B are dropped, so a test of memory must send slower. Run `own-map.sh` first when `x/c` is new: see the gotcha log.
- **The Pi 3B kiosk runs its X server with shared memory** (2026-12-23, by hand
  on the maintainer's Pi): `/etc/things-mapper/labwc/environment` names
  `/usr/local/bin/things-mapper-xwayland` in `WLR_XWAYLAND`; that script adds
  `-shm`. The map pans at 27 instead of 13 fps. Back to the old setting: copy
  `/etc/things-mapper/environment.before-shm` over that file and restart
  `lightdm`. **Open:** the same change in the kiosk repository, or a new
  installation from it loses it.

- **Reading the GPS port of the Pi 3B while the demo runs** (2026-12-24):
  stopping the demo does not free the port, because
  `/usr/local/bin/things-mapper-run` starts it again after 2 s. Pause it
  (`kill -STOP`), read, and let it go on (`kill -CONT`), with a timer that
  does so when the connection breaks. Ask the maintainer first.

## Test hardware

- **Test hardware** (test plan §4, doc 08 §2): Galaxy S9 and Huawei Mate 20
  Lite, both Android 10, for daily tests; the Galaxy S23 is for acceptance
  only, do not plan daily work on it (maintainer). Newer Android versions:
  emulators (R-17). Raspberry Pi 4 (4 GB), Pi 500, two Dragino LoRa/GPS HATs
  as GNSS receiver. A PiUPS+ and a LoStik (I-17, I-18), owned. The Pi 3B of
  the kiosk repository is LAB-Pi3. A GNSS receiver on USB is not there and
  is bought for M3.1 (I-16, €30–60); until then the GPS of the shield serves
  the Pi. The Pi 3B and the Pi 4 each keep their 7" 800×480 touch display: a
  permanent installation (maintainer, 2026-12-23), do not ask to swap it.
  The maintainer works on the Pi 3B from elsewhere too and restarts it: ask
  before measuring there. After some ten minutes of the map trial it was at 76 °C and
  had lowered its clock (`vcgencmd get_throttled` gave `0x20000`), so let it
  cool between runs.
