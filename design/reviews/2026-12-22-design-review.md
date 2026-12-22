# Design review of documents 01–07

Status: Done — all 55 findings decided by the maintainer and worked in

| Rev | Date | Author | Change |
|---|---|---|---|
| 0.1 | 2026-12-22 | R. Welling (with Claude) | Findings, the maintainer's decisions and where each was worked in |
| 0.2 | 2026-12-22 | R. Welling (with Claude) | 43: the maintainer confirmed the start from the car with a locked phone |

This is the review that 07 §8 asks for before phase 2 starts. It looked at
`main` at commit `9fd7025`. **Numbers such as 03:1914 mean document 03, line
1914 at that commit**, not in the present text. The corrections are in 01
rev 0.5, 02 rev 0.36, 03 rev 0.29, 04 rev 0.25, 05 rev 0.38, 06 rev 0.34, 07
rev 0.34, 08 rev 0.4 and 09 rev 0.11.

**Classes.** A: leads to lost, wrong or leaked data, or cannot be built as
written. B: fix before the work it concerns starts. C: small inconsistency.

**How sure.** Class A and the main claims of class B were read back in the
documents. The class C items, and details inside B, are as the reviewers
reported them. Statements about Android, SQLite and Google Play come from
the vendors' documentation. One was *not verified*: whether a session can
start from the car while the phone is locked (43); the maintainer confirmed
it afterwards.

**Reading an entry.** The finding with its *recommendation* or proposed
*decision* is as the maintainer received it. *Outcome* says what was decided
and where it is now. Decisions that differ from the proposal: 3, 5, 16, 32,
35, 36, 38 and 45.

---

## A — first

**1. Switching upload consent off does not stop all uploads.** 03:1922–1924,
03:1230. Only *Pending* items can become *Discarded*; an item in *Retry*
goes back to *Pending* and is sent when the server answers again.
*Recommendation:* consent off, *contribute* off, endpoint off and *discard*
all apply to every item that has not been sent. **Decision:** if the user
cancels the confirmation, consent stays on.

> **Outcome:** As recommended, for every upload switch. The question reads
> "*n* measurements are waiting and will not be sent. Switch off?"; *Cancel*
> keeps the upload on. → REQ-F-081, 086; FDS-10.1, §5.3; TDS-5.2; TC-UP-26.

**2. A measurement that is being sent when the app dies is never sent
again.** 05:552–556, 03:1914–1917. Workers mark it *in flight* and later
select only *Pending* and *Retry*. This breaks REQ-NF-010. *Recommendation:*
at start-up *in flight* becomes *Pending*; add a test that kills the process
between sending and marking.

> **Outcome:** Agreed. REQ-NF-010; FDS §5.3; TDS-4.3 `SessionRecovery`,
> TDS-5.2; TC-UP-25.

**3. Uploads stop when the session stops.** 05:374 and 05:1044 put the
upload workers in the session; 03:764 says queued uploads continue after
Stop. *Recommendation:* move them to the application. **Decision:** on
Android after Stop — upload as long as the app lives and go on when it is
next opened, with the waiting number visible; no scheduled background job.

> **Outcome:** Differs from the recommendation: *Stop* is a stop. It ends
> uploading and clears the queue; a request already under way is finished.
> The measurements stay on the device, and *Upload again* in the stopped
> session sends them when the user asks for it. After a crash or a power cut
> the waiting uploads are still sent. → REQ-F-010, 082; FDS-2.1, 2.5, 10.2;
> 04 SCR-06; TDS-2.3, 4.3, 5.2; ADR-0005; TC-SE-11, 12, TC-UP-27.

**4. A tracker with GPS can be placed at the phone's position.** 03:965–971,
02:264. The first uplink sets the mode for good. If it is not decoded, or
has no position fields before the first fix, the mode becomes *the app's
position*, and wrong points are uploaded until the user answers a banner.
**Decision:** only an uplink with a decoded payload sets the mode, and a
mode the app chose itself changes to *the node's position* when the first
position arrives. A mode the user chose never changes by itself.

> **Outcome:** Agreed. REQ-F-190; FDS-4.6; TDS-4.3 `ProfileService`;
> TC-PR-20.

**5. Replayed and demo positions can reach the public map.** 03:1221–1223
against 09:278 (test data only with an experiment name). **Decision:** never
upload replay and demo data; allow a fixed position entered by hand, because
a fixed installation is a valid use.

> **Outcome:** Stricter than the recommendation: the app holds no demo or
> replay data at all, it is a data collector. The replay tool stays a
> separate tool for developers. A fixed position entered by hand is allowed
> and may be uploaded. → new REQ-C-015; REQ-F-140; REQ-F-141 withdrawn;
> FDS-4.1, FDS-16; TDS-4.6, 9.3, 9.4; 09 obligation 7; TC-DS-08, TC-RT-03
> withdrawn.

**6. The desktop and Pi contact ttnmapper.org every 30 seconds.** 05:680–681
uses that server to see whether there is a network. This breaks REQ-C-014
and TC-UP-22 (no request, no look-up when *contribute* is off).
*Recommendation:* use the network interfaces, the MQTT link and the results
of real uploads; no probe host.

> **Outcome:** Agreed. TDS-6.3; TC-UP-29.

**7. Logs can show half of an API key, and the custom endpoint's secrets.**
05:1049–1052. Tried on a made-up key of the right form: the second part, 52
characters, stays readable. A token in the endpoint's URL and headers with
other names are not masked either. *Recommendation:* mask the whole key, all
header values, and everything after the host name in the URL, also in stored
error texts; extend TC-DS-01/02.

> **Outcome:** Agreed. FDS-13.2; TDS-10.2; TC-DS-01, 02.

**8. The session's states have dead ends.** 03:1857–1863. *Starting* has no
stop, so a session with only GPS nodes and an unreachable server cannot be
ended. *Error* ends by "acknowledge", which no screen offers (04:228–235). A
session cut off by the end of the process has no end time (05 has no
recovery step). The last point before Stop can stay unsettled until the next
start (05:562–567). *Recommendation:* add the missing transitions and a
recovery step at start; settle the last points while stopping; in *Error*
show the reason with *Edit profile* and *Close*. **Decision:** a phone
closes the interrupted session and says so; the kiosk starts a new one, and
after an error tries again every 10 minutes.

> **Outcome:** Agreed. REQ-F-010, 012, 013; FDS-2.1, 2.4, 2.5, §5.1; 04
> SCR-02, SCR-30; TDS-4.3; TC-SE-01, 06, 11, 12, TC-IS-07.

**9. There is no screen to choose the position source.** 03:1519 and 02:255
against 04 (no such form) and 03:1529–1541 (no such setting). The desktop
app, which is built first, cannot start without a source. **Decision:** one
form (source, address or serial port, fixed position, live status), in the
settings and in step 4 of the desktop onboarding; the fixed position also on
the phone in release 1.0.

> **Outcome:** Agreed. REQ-F-030; FDS-4.1; 04 SCR-01, SCR-09; TC-PO-18.

**10. Two upload targets, one upload status, no switch per profile.**
03:1192, 03:1329, 04:302–326, CSV 03:429–432. A session with *Contribute*
off shows *kept on this phone* although it went to the custom endpoint. The
custom endpoint takes the measurements of every profile, while the private
network operator needs a choice per profile (02:118). **Decision:** each
profile has a switch per target; the chip shows the most serious state of
both; statistics, session detail and CSV list them separately; *kept on this
phone* only when nothing was queued for any target.

> **Outcome:** Agreed. REQ-F-086; FDS-9.1, 9.2, 10.1, §3.5 (CSV); 04 §2.4;
> TDS-5.1; TC-UP-03, TC-IS-01, TC-ST-04.

**11. The interface for upload targets is missing.** 05:340–362, 05:380–381,
05:445. The core builds the payload with code it may not depend on, and the
choice between the two formats sits inside one of the two format modules.
**Decision:** define an upload target interface; the custom endpoint is one
target with one queue, whatever its format; waiting items are sent in the
format set at that moment.

> **Outcome:** Agreed. REQ-F-085; FDS-10.4; TDS-3, TDS-4.2
> `UploadTargetPort`; ADR-0014; TC-UP-08.

**12. The rule for choosing a fix contradicts itself.** 03:883–885, 02:258.
Strictly applied, a 5 m fix after a 4 m fix is refused for 10 seconds, about
280 m at 100 km/h. **Decision:** *coarser* means worse by more than a factor
3; change REQ-F-033.

> **Outcome:** Agreed. REQ-F-033; FDS-4.2; TC-PO-02.

---

## B — before the work it concerns

### Data and upload

**13. Fields of an interpolated position.** 03:923, 05:480–484. Only place
and accuracy are defined; HDOP and satellites are not, and the track does
not store them; the reception time is not stored either. A point can pass
the upload check only because the value was lost. **Decision:** take the
worse of both fixes (larger HDOP, fewer satellites); store both and the
reception time.

> **Outcome:** Agreed. REQ-F-179; FDS-4.3, 4.5; TDS-5.1; TC-PO-10, 14.

**14. The database misses state that the text needs.** 05:460–512. The pause
of a target, the binding id, the time an item could be sent; in the profile
the own certificate, the ChirpStack prefix and *all nodes*; in the session
the profile's name.

> **Outcome:** Agreed. FDS §3.1; TDS-4.1, 5.1.

**15. Three timing cases of the queue.** 03:1245, 03:1255, 03:1307, 03:1535.
*Wi-Fi only* has no described behaviour; it is open whether 24 hours run
while offline; HTTP 429 releases the whole queue. **Decision:** count only
time in which sending was possible; *Wi-Fi only* means no network for
uploads; treat 429 as no answer.

> **Outcome:** Agreed. REQ-F-082, 088, 172; FDS-10.2; TDS-4.3, 6.3; 09
> obligations 5 and 6; TC-UP-05, 06, 24, 28. *Wi-Fi only* means the kind of
> connection, Wi-Fi or cable, not whether it is metered: a mobile Wi-Fi
> router counts as Wi-Fi.

**16. What may be uploaded.** 03:213 against 09:147, 03:385 against 09:150.
Uplinks without a receiving gateway, and positions without altitude.
*Recommendation:* at least one reception is needed; altitude is sent when
known.

> **Outcome:** Differs from the recommendation: an uplink whose metadata
> names no gateway is valid; it is stored and uploaded with an empty
> `gateways`. Altitude is sent when known. → REQ-F-044; FDS §3.2, §3.4; 09
> §4; TC-RU-09.

**17. A certificate error is both retried and final.** 03:1887 against
03:1937. *Recommendation:* keep trying and show the certificate's subject
and issuer; a Pi that starts with a wrong clock then recovers by itself.

> **Outcome:** Agreed. REQ-F-025; FDS-3.1, §5.2; TDS-6.1; TC-IN-13.

**18. The key check cannot follow its own advice.** 03:624 against 03:633.
It suggests another cluster, but the key may be asked only once.
*Recommendation:* once per key and host.

> **Outcome:** As recommended, and only to the host the user chose. →
> REQ-F-175; FDS-1.2; TDS-4.3 `TtsKeyLookup`; TC-PR-14.

**19. Deleting while uploads wait or the session runs.** 03:1070–1077,
03:572. **Decision:** the running session cannot be deleted; the
confirmation names the waiting uploads; *Delete all data* also removes
profiles, keys and logs, and keeps the installation id.

> **Outcome:** Agreed. REQ-F-051; FDS-6.2, new FDS-6.4; TC-ST-03, TC-SO-10.

**20. Changing the active profile during a session.** 03:586–594, 03:1009.
**Decision:** nodes, their position mode and the upload switches may change;
everything else asks to stop first. Withdrawing the location permission does
not stop a session that does not use the location.

> **Outcome:** Agreed. REQ-F-007; FDS-1.1; TC-SE-13.

**21. Settings and provisioning file are incomplete.** 03:1529–1541,
03:510–546. Missing: format and headers of the endpoint, export folder,
database limit, status page, coordinates of a fixed position,
acknowledgement of an unencrypted connection. **Decision:** the experiment
switch applies to the next session only.

> **Outcome:** Agreed. REQ-F-046, 101; FDS §3.7, FDS-12.2; TC-SE-13.

**22. Database use.** 05:187, 05:462, 05:937, 05:822. More than one part
writes; the reaction to a busy database is missing; two SQL functions do not
exist on Android 8–10. *Recommendation:* one writer for everything, SQL for
the oldest version, and an Android 8 emulator in CI.

> **Outcome:** Agreed. TDS-2.3, 5.1, 9.5, 11; ADR-0005; TC-ST-12.

**23. The map renderer misses three looks.** 05:754–766. Rings for uplinks
heard only through Packet Broker, points of earlier sessions, and lines that
move when a point settles. Needed before the renderer trial (WP-2.4), or it
measures the wrong picture.

> **Outcome:** Agreed. TDS-7.3; WP-2.4; TC-MA-11.

**24. Moving to a new phone.** 05:590–632. Android copies the encrypted keys
but not what decrypts them, and all sessions. **Decision:** nothing moves by
itself; the user exports. An unreadable key shows as *not set*.

> **Outcome:** Agreed. REQ-NF-021; TDS-5.4, 5.5; TC-UP-13, TC-PR-23.

**25. Functions without a component.** 05. Warning for a full database,
vibration, *Wi-Fi only*, showing a QR code, keep screen on, export folder.

> **Outcome:** Agreed. TDS-4.3 `StorageMonitor`, TDS-6.3, 8, 9.1, 9.3.

### Screens

**26. The mapping state is not on every screen.** 02:230 against 04:158–170.
**Decision:** a thin bar with state and duration above the navigation; a tap
opens the map.

> **Outcome:** Agreed. REQ-F-010; 04 §3; TDS-8 `SessionBar`; TC-IS-07.

**27. Onboarding stops when only someone else's node is heard.** 04:661–670.
*Enter the node id by hand* and *Choose later* appear only when nothing is
heard. *Recommendation:* show them as long as no node is selected.

> **Outcome:** Agreed. REQ-F-100; 04 §6; TC-SO-01.

**28. Banners have no rules.** 04:189, 04:230. Many messages share one
place. **Decision:** one at a time with a count; order: errors, link, GNSS,
upload, hints.

> **Outcome:** Agreed. 04 SCR-13; TDS-8 `BannerHost`; TC-IS-07.

**29. Profile functions without a place.** 04:341–400. Duplicate, delete,
own certificate, *all nodes*, scanning a QR code with its camera permission.
**Decision:** *all nodes* maps only nodes in mode *the node's position*, and
the user adds the others by hand.

> **Outcome:** Agreed. REQ-F-005; FDS-1; 04 SCR-07, SCR-08; TC-PR-22, 23.

**30. Touch targets and text sizes.** 04:103, 04:219–223, 04:710, 02:475.
Chips stand 38 dp apart where 48 dp is needed; link and GNSS in the drive
view are drawn at 14 where 24 sp is required; two rules for long chips
contradict.

> **Outcome:** Agreed. 04 §2.2, §8, SCR-03; drawings; TC-IS-05.

**31. Colours.** 04:61–80. Green and orange as text in the light theme reach
4.0–4.2 instead of 4.5; level bars without an outline are invisible in some
colours. *Recommendation:* darker text variants and an outline.

> **Outcome:** Agreed. 04 §2.1; drawings; TC-CX-02.

**32. Raspberry Pi kiosk.** 04:167–169, 03:1590, 04:496–508. No way to the
sessions and the export; the exit gesture uses a title that is not there;
links open a browser over the kiosk. **Decision:** *Sessions* and *Exit* in
the settings sheet; links as QR code.

> **Outcome:** As recommended, with two additions from the maintainer: a
> button *Shut down*, and the app's own touch keyboard for every input. All
> sit in the settings sheet, each exit with a confirmation. → REQ-F-130,
> 134; FDS-15.1; 04 SCR-30…32; TDS-8, 9.3; TC-KI-02, 10.

**33. The Link chip does not name the profile.** 03:1188 against 04:115;
several states have no text. *Recommendation:* one text per state, with the
profile's name.

> **Outcome:** Agreed. FDS-9.1; 04 §2.4; TC-IS-01.

### Requirements, tests and plan

**34. "No code copied" names only `app/`.** 02:522, license.md:26, 64 and
120, contributing.md, 07. Most code will be in `lib/`. **Decision:** agree
the wording of license.md: `lib/` and `app/`.

> **Outcome:** As recommended. The licence itself does not change; only the
> text that names the folders does. → `license.md`; `contributing.md`;
> REQ-C-009; 07 §5, R-9; 06 §8; ADR-0007.

**35. The network id for ChirpStack is still open.** 02:245, 02:548, 03:261.
**Decision:** use `NS_CHIRP://{network name}` on the device now, with a name
field in the profile; uploading ChirpStack data to ttnmapper.org waits for
the confirmation.

> **Outcome:** The network name is used now, also for uploading: the author
> of TTN Mapper approved uploading orally. The user fills the name in; there
> is no default from the broker's address. ttnmapper.org's server accepts
> any non-empty name. → REQ-F-003, 024, OP-2; FDS §3.3; 09 §10; 04 SCR-08;
> TC-PR-21, TC-IN-04.

**36. Does phase 2 wait for the written permission?** 07:291–293 says yes,
ADR-0012 says nothing waits for it. **Decision:** it does not block phase 2;
it is needed before a release offers uploading to ttnmapper.org.

> **Outcome:** The oral approval is enough. Neither phase 2 nor a release
> waits for a written confirmation. OP-12 stays open for reusing code of the
> original app only. → OP-1, OP-12; 07 §8; `license.md`; ADR-0001.

**37. Success targets and consent.** 02:533, 02:535, 02:325, 02:350. TGT-01
asks for the finished desktop at release 1.0; TGT-03 forbids fields we send
on purpose; the consent requirements assume that ttnmapper.org is there.
**Decision:** desktop parity moves to release 1.1; switching the custom
endpoint on counts as consent for it.

> **Outcome:** Agreed. TGT-01, TGT-03, REQ-F-081, 100; 07 §1; ADR-0012.

**38. The field test cannot give its result.** 06:520–540. In airplane mode
uplinks are lost (REQ-F-020), but both phones must have the same set and 99
% of what was sent. The payload comparison also forgets the position.
*Recommendation:* block only the upload server for 5 minutes, and count what
the app received.

> **Outcome:** The test as written makes no sense, because a phone in
> airplane mode has no connection at all. Only the upload server is stopped
> for 5 minutes, and the app's own count of received uplinks is the measure.
> → TGT-02; 06 §7.

**39. Tests come before the function.** 06 §11 against 07 §3. Exports at
M2.1, statistics and gateway sheet at M2.2, file export at M2.3, all built
for M2.4. TC-UP-12 needs the Paid edition at M2.3, which is built for M3.2.

> **Outcome:** Agreed. 06 §11; 07 §3.

**40. Google Play's closed test is not planned.** 07 §6. Personal developer
accounts created after 13 November 2023 need 12 testers for 14 days in a row
before production. **Question:** is there an account, and of what kind?

> **Outcome:** The Google Play and Apple accounts exist and are paid, and
> the maintainer has apps in production. The closed test is planned for the
> case that the rule applies to the account. → 08 I-1; 07 WP-2.15, WP-2.18,
> §6, §9.

**41. Purchases.** 07:107, 07:294, 07:312. The Pi 4 is needed at M2.2 and
bought at M3.1; the GPS tracker for TC-F-09 is in no list.

> **Outcome:** Both are available; they are added to the lists. → 08 I-9,
> I-14; 06 §4; 07 §8, §9.

**42. Work without a work package.** 07 §3. The secret store on Linux; 28
test cases, among them the real upload test TC-UP-11; several *Must*
requirements.

> **Outcome:** Every test case and every *Must* requirement gets a work
> package. → 07 §3.

**43. Android Auto (release 1.2).** 05:830, ADR-0004:51, 04:514–526. The
permission to draw the map is missing; no sound switch; the fallback hides
the GNSS state. *Not verified:* whether a start from the car works with a
locked phone. Test that first in WP-3.3.

> **Outcome:** Agreed. REQ-F-122; FDS-14; 04 §5; TDS-9.2; ADR-0004; WP-3.3;
> TC-CA-03, 04, 07. The maintainer confirmed that the start works with a
> locked phone (REQ-F-120); WP-3.3 still proves it first.

---

## C — small

**44.** *Must* requirements that depend on *Should* or *Could*: several
nodes per profile, import of exports, automatic start on the kiosk (02:207,
02:459, 02:458). **Decision:** several nodes per profile becomes *Must*.

> **Outcome:** Agreed. REQ-F-005, 013, REQ-P-005, REQ-NF-012, 013.

**45.** REQ-NF-010 promises more than discard and expiry allow (02:456).

> **Outcome:** The requirement now says what can be kept: no measurement is
> lost, and an upload that does not happen is shown with its reason. →
> REQ-NF-010.

**46.** The withdrawn advertising consent is still named (02:410, 02:415,
02:467); the start screen is missing from the differences between editions.

> **Outcome:** Corrected. REQ-F-151, 153, 156, REQ-NF-022.

**47.** 01 still suggests data from ttnmapper.org (EVAL-22) and transfer
without a key (EVAL-03).

> **Outcome:** Corrected. 01 EVAL-03, EVAL-22.

**48.** Three definitions still say one device per profile and the
surveyor's position (02:103, README:78–83).

> **Outcome:** Corrected. 02 §3; [glossary](../README.md#glossary-short).

**49.** Three behaviours are only in the FDS: zoom at the first fix, start
after the permission, notification only on change. The kiosk and desktop
requirements do not say *from release 1.1*.

> **Outcome:** Corrected. REQ-F-010, 014, 060, 100, 130.

**50.** The FDS claims three functions it does not describe: unsynchronised
clock, screen on, gateway list. Its list of requirements without a function
is incomplete.

> **Outcome:** Corrected. FDS-2.3, 9, 15.3, traceability of 03.

**51.** The domain model in 03 §3.1 lags behind the database. Which of two
times becomes `time` in uploads is unclear; check against TTN Mapper v3.

> **Outcome:** Corrected. FDS §3.1, §3.2.1; 09 §4. `time` is the top-level
> `received_at`, as in TTN Mapper v3 (`ObjectCopy.kt` line 185 at
> `be325ba`).

**52.** Three platform statements in 05 are inexact: the TLS interface of
the MQTT library, the certificates Java uses on Linux, extra files in the
package.

> **Outcome:** Corrected. TDS-6.1, 9.3; ADR-0006.

**53.** Names inside 05 do not match (flags, ports, libraries for `core`).

> **Outcome:** Corrected. TDS-3, 4.1, 10.1, 12.

**54.** Diagnostics misses required figures, and mixes local time and UTC.

> **Outcome:** Corrected. FDS-13; TC-DS-03.

**55.** Drawings differ from the text in SCR-04, SCR-05, SCR-08, and in
stroke widths (px or dp). **Decision:** add black to the legend, for −140
dBm and below.

> **Outcome:** Agreed. REQ-F-041, 066; FDS-5.2, 9.2; 04 SCR-02, SCR-04,
> SCR-05, SCR-08; drawings; TC-MA-10.

---

## Review checklist of 06 §9

| Point | Result |
|---|---|
| Every requirement has a function or a design element | Yes, after 25, 42 and 50 |
| Every finding of 01 with Change, Drop or New has a requirement | Yes, after 49 |
| Open points have owners | Yes; GUI-OP-1 to 7 got an owner and a date with 04 rev 0.25 |
| Decision records cover stack, map, car, storage, MQTT and licence | Yes |

## Not checked

- Document 08 and most decision records, beyond single look-ups.
- The two drawings of release 1.2.
- Functions of release 1.2 and phase 4, beyond contradictions.
- Graphics on the Raspberry Pi and Wayland, and Google Play's policy, against
  outside documentation.
- Nothing was built or run, apart from the masking rule of finding 7 and the
  contrast figures of finding 31.
