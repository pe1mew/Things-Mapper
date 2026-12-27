# Gotcha log — Things Mapper

Problem → Root cause → Fix, newest first. Tag each entry with your name. Log
the lesson, not the story. When an entry recurs, add `[x2]` to its heading.
When a lesson becomes a rule, move it into `AGENTS.md` or a document and
record that in the Promoted table.

### A phone of Huawei hears no message for an app that sleeps (2026-12-27, R. Welling (with Claude))
**Problem**: `am broadcast` to `TrialMapReceiver` ended with `result=0`, and the map stayed the public one. During a session
`uiautomator dump` gave the page of before, and labels at the bottom of the screen had the bounds `[0,0][0,0]`.
**Root cause**: EMUI skips a broadcast for an app that it has not been told to let start (`dumpsys activity broadcasts history`
says `Skipped`). The dump waits for a screen that stands still, and leaves the old file when it gives up; it also cuts off
what lies below the height that EMUI reports.
**Fix**: fill in the own map by hand in the settings. Delete the old dump before a new one, and tap the navigation by its
place. With two phones connected, set `ANDROID_SERIAL`.

### The app worked in `debug` and broke once shrunk (2026-12-26, R. Welling (with Claude))
**Problem**: on Android 10 the shrunk app stopped at the first fix (`NoClassDefFoundError: AltitudeConverter`, a class of
Android 14), and MQTT was dropped at once (`Can't find '[touch]' in io.netty.util.ReferenceCountUtil`).
**Root cause**: R8 merged the class that holds the converter into its caller, so a cast to it ran before the check of the
version. Netty looks up some of its own methods by name; R8 had removed them.
**Fix**: code for a newer Android stands in a class of its own, made only after the check of the version; a rule per lookup
in `rules.pro`. Try the build type `trial` on the oldest phone at hand; a build without errors shows neither.

### The app drew the map with the screen off (2026-12-26, R. Welling (with Claude))
**Problem**: a session with the screen off took 13 % of a core of the S9, some of it in the thread that draws.
**Root cause**: Compose stops frames for a hidden window but not `LaunchedEffect` and `collectAsState`; on the desktop this
never showed.
**Fix**: `whileShown` for every state that a screen reads, and `WhileShown` around what the map does. Not
`collectAsStateWithLifecycle` or `repeatOnLifecycle`: they need a main thread, which tests on the JVM do not have.

### Gradle took minutes for a small change (2026-12-26, R. Welling (with Claude)) [x2]
**Problem**: after a morning of builds a task of seconds took 5 minutes. The same evening R8 did not end within 8 minutes;
with a new daemon the build took one.
**Root cause**: the memory of the Gradle daemon was full.
**Fix**: `./gradlew --stop`, then build again.

### Trials on the Pis loaded tiles from the public server (2026-12-26, R. Welling (with Claude)) [x3]
**Problem**: 368 tiles came from tile.openstreetmap.org during the trials on both Pis, which no test may do.
**Root cause**: the trials used the standard map with made-up tiles in its store. That holds only as long as the map stays where
these tiles are; the made-up drives went further, and the app fetched the rest.
**Fix**: `own-map.sh` in `~/tm-step5/send` gives the trials a map at 127.0.0.1, so a missing tile stays missing. Never rely on a
filled store: give every trial a map address of its own. The same mistake as in the build of the packages, below.
2026-12-27, a third time: a fresh install on LAB-Phone-B went from the last step of the onboarding to the map, and loaded some
screens of public tiles. On a fresh install choose the own map before that step ends, or have no network until it is set.

### The map trial for the phone did not build for days (2026-12-26, R. Welling (with Claude))
**Problem**: `:map-trial:installRelease` failed at `mergeReleaseJavaResource`: 6 files with the path `META-INF/INDEX.LIST`. The
measurement after it ran the old app that was still on the phone, and looked fine.
**Root cause**: every jar of Netty, which came into `net` with the MQTT client, has that file. No check builds an APK, so
nothing told it.
**Fix**: `packaging.resources.excludes` in the build file of the trial; the Android shell (WP-2.12) needs the same. Stop a
measuring script when its build fails, and let a trial print something that only the new version has.

### The class archive of CI was slower than the one made on the Pi (2026-12-26, R. Welling (with Claude))
**Problem**: the Pi 3B needed 12.2 s with the package of CI and 11.6 s with an archive made by hand on the Pi.
**Root cause**: the build started the app with an empty store, so it fetched the map, and all classes for the network got
into the archive (59.6 instead of 53.5 MB, read from the SD card at every start).
**Fix**: `make-class-archive.sh` first stores the map and makes the archive in a second start. Measure with the package of
CI, not with one made another way.

### The library check of CI was red for a day, unnoticed (2026-12-25, R. Welling (with Claude))
**Problem**: `lib.yml` failed on every push from `929f361` on, while the same checks passed on the Mac.
**Root cause**: three tests depended on the letters of the system. A swipe began 9 dp beside the legend, which is wider with
the font of Linux and then lies under the finger. Two pictures showed the installation id in the monospace font of the system.
Three database tests also failed once or twice; two were mended before, of `aStopIsAStop` the cause is only a guess.
**Fix**: the swipe is far from everything, `LocalIdFont` gives the pictures one font, and `aStopIsAStop` waits for the position. Look at the result of CI
before the next step of the work, not only at the local checks.

### Building a package loaded tiles from the public server (2026-12-25, R. Welling (with Claude))
**Problem**: since the map screen, every start of the application in `desktop.yml` loaded the whole world from the public tile server.
**Root cause**: the scripts that start the application gave it no settings, and without a position it shows the world.
**Fix**: `app/desktop/packaging/local-map.sh` gives a script a map of its own computer; both scripts fail when nothing was asked
there. Whoever starts the app in a script needs it.

### A message that cannot be read could show a key (2026-12-25, R. Welling (with Claude))
**Problem**: `BugReportTest` found a key of the profile in `messages.json`, while the events had none.
**Root cause**: the sample of an unreadable message was cleaned where it was made, in the format modules. Those know what a
key looks like, not which secrets the app has used; only the redactor of the app knows both.
**Fix**: `Diagnostics` cleans the sample again when it keeps it. A test on secrets puts every kind of them in every way in,
and looks in every file; it also needs a mistake put in on purpose to show that it looks.

### A row further down a long page could not be found by a test (2026-12-25, R. Welling (with Claude))
**Problem**: a screen test waited 5 s for an event that was in the list, on a page given 1500 dp of height.
**Root cause**: the window of `runComposeUiTest` is 1024 × 768 and cuts what is larger, and a lazy list (`LongPage`) makes only
the rows in sight.
**Fix**: `awaitRow` in `MapperOnScreen` scrolls to it. `assertFalse(has(…))` on such a page says little without scrolling.

### An upload test failed once in many full checks (2026-12-25, R. Welling (with Claude))
**Problem**: `UploadsOnDatabaseTest.aStopIsAStop` failed twice in one day while everything compiled, and passed alone.
**Root cause**: `MemorySettings` of `:testing` kept ordinary maps. The upload workers read a setting on another thread
while the test set one: `ConcurrentModificationException`. The app is not affected; its own store is in a file.
**Fix**: the maps are replaced, never changed; `aSettingCanBeReadWhileAnotherIsSet` fails on the old code each time. A
stand-in that a test with real threads uses must stand that too. Read the stack trace before running a test again.

### A sheet looked tested on a small screen and was not (2026-12-25, R. Welling (with Claude))
**Problem**: the test that the help opens at its fifth step also passed without the code that scrolls to it.
**Root cause**: two things. A sheet is a dialog with a window of its own, so the size given to `onScreen` in the tests does
not make it smaller. And `assertIsDisplayed` is content with one line of a text in sight.
**Fix**: test a sheet by itself with `runSkikoComposeUiTest(Size(…))` and compare `boundsInRoot.height` with `size.height`
of its node. Try such a test with the code taken out before trusting it.

### A measurement that waits for a new attempt was not counted (2026-12-25, R. Welling (with Claude))
**Problem**: After a failed upload the line on the uploads said nothing of the measurement that was still waiting.
**Root cause**: `uploadWords` counted `PENDING` and `IN_FLIGHT`; after a failure the row has the state `RETRY`. The tests had no failure.
**Fix**: Both count as *waiting*. Whoever adds up uploads goes through every `OutboxState`, not only the ones of a good day.

### A test of the map failed on a busy computer (2026-12-25, R. Welling (with Claude))
**Problem**: `theDraftContinuesTheSharpPicture` failed once in a full check with every target compiling.
**Root cause**: A map that does not move for 100 ms rests and draws its sharp picture again; the draft that the test looks
at is then gone. A pause of the computer in the middle of the test is enough.
**Fix**: The test starts over when that happens. With a pause of 150 ms put in, the old test failed and the new one passes.

### A test may not use an interface module either (2026-12-25, R. Welling (with Claude))
**Problem**: `:ui:checkModuleGraph` failed in the full check; the tests themselves had passed.
**Root cause**: The rule of ADR-0014 looks at the tests of a module too, and the tests of `ui` used the real upload targets.
**Fix**: `ScriptedTarget` in `testing` stands in for one. After a new dependency run `:<module>:checkModuleGraph` first.

### The QR code of the iPhone was empty in the tests (2026-12-25, R. Welling (with Claude))
**Problem**: `QrCodeTest` on iOS found only transparent pixels; `CIContext()` even gave a null.
**Root cause**: Gradle runs iOS tests with `simctl spawn --standalone`, a bare process without a started simulator.
Core Image draws nothing there, with or without the graphics processor. The same program draws well in a started one.
**Fix**: `qrCode` gives null when nothing was drawn, and the test then returns early. After a change of `QrCode.ios.kt`
run it by hand: `xcrun simctl bootstatus <id> -b`, then `xcrun simctl spawn <id>` with the full path of the `test.kexe` in
`lib/ui/build/bin/iosSimulatorArm64/debugTest/` and `--ktest_filter='*QrCodeTest*'`.

### The buttons of a form did not stand on the keyboard (2026-12-25, R. Welling (with Claude))
**Problem**: On the S9 the window shifted up, title and all; then the navigation stood on the keyboard; then the
buttons were half behind it.
**Root cause**: Three things. Without `adjustResize` Android 10 shifts the window. `WindowInsets.safeDrawing` holds the
keyboard too. `consumeWindowInsets` with `PaddingValues` adds to what is consumed already, with `WindowInsets` it takes
the larger of the two. In a test the mode of the window has to be set after `setContent`.
**Fix**: `AppFrame` takes `systemBars` and `displayCutout` and consumes the height of what stands below the content;
`Page` has `imePadding`. `PhoneFormTest` checks it. A picture on the computer shows none of this.

### A tap in the middle of a row did something else (2026-12-25, R. Welling (with Claude))
**Problem**: A tap on a node in *Nodes heard* opened the sheet of its position instead of ticking it.
**Root cause**: The link inside the row was as wide as the row, so that it lay under the middle.
**Fix**: A link inside a row that can be tapped is as wide as its words.

### The pictures of the map differed from run to run (2026-12-25, R. Welling (with Claude))
**Problem**: In one run in three a picture showed thinner or older lines than the approved one, however long
the test waited for the map to finish.
**Root cause**: `ImageComposeScene` runs coroutines on any thread unless told otherwise. The state of the map
then changed while a frame was made, and the frame that should follow was never asked for.
**Fix**: `OneThread` in `ScreenPicture.kt`: the work of the scene runs between its frames, as in a window.

### A flow kept watching the map of the session before (2026-12-25, R. Welling (with Claude))
**Problem**: After a second session began, what the user did with the map was no longer stored.
**Root cause**: `snapshotFlow` follows Compose states only. The map itself came from a `StateFlow`, so a
new map did not start it again.
**Fix**: Collect the flow of maps with `collectLatest`, and make a `snapshotFlow` for each.

### The app waited for the network before it opened (2026-12-25, R. Welling (with Claude))
**Problem**: On the Mac the packaged app stayed at its icon; nothing was in the log after the first line.
**Root cause**: Without a session bus in the environment `dbus-java` makes up an address from the name
of the computer, and asks the network for that (`InetAddress.getLocalHost`). A thread dump
(`kill -QUIT`) showed it at once.
**Fix**: `SecretServiceKeyring.sessionBus()` connects only to a bus that the system names. Nothing at
the start of the app may ask the network.

### The kiosk window was smaller than the screen (2026-12-25, R. Welling (with Claude))
**Problem**: Full screen on both Pis, but with a black edge of some pixels at the right and at the bottom.
**Root cause**: The window had a frame. Under labwc its content keeps the size without that frame.
**Fix**: `undecorated = true` in kiosk mode, set when the window is made; it cannot change later.

### A trial script ended the shell and left the app running (2026-12-25, R. Welling (with Claude))
**Problem**: `kill -TERM $!` "ended" the app in 4 ms; two copies ran on both Pis until they were looked for.
**Root cause**: `$!` of a shell function in the background is the subshell, not the program in it.
**Fix**: `exec` the program in such a function, and check afterwards that nothing is left. That goes for
helpers too: a trial without a session bus made X11 start one (`dbus-launch --autolaunch`) with portals
and mounts in the folder of the trial, and a file in `~/.dbus`. Look for them by `XDG_RUNTIME_DIR` in
`/proc/*/environ`.

### Every deliberate mistake was "caught", by a build that never started (2026-12-25, R. Welling (with Claude))
**Problem**: Twenty mistakes on a copy of the project all counted as caught, without a name of a test.
**Root cause**: The copy lacked `tools/`, so Gradle stopped before compiling, and the script took every
failed build for a failed test. With `tools/` a test failed that needs a git commit.
**Fix**: Run the unchanged copy first and stop when that fails; count a mistake as caught only when a
test is named. A copy needs `tools/`, `gradle.properties` and a commit of its own.

### A secret file was refused and read all the same (2026-12-25, R. Welling (with Claude))
**Problem**: The reader reported a secret file that others can read, and then read it.
**Root cause**: `refusal?.let { report(it); null } ?: read(file)`: the block gives null, so the part
after `?:` runs as well.
**Fix**: Do not use `?.let { … } ?: …` as if and else when the block can give null; write `if`. The
test also checks that the refused secret is nowhere, not only that it is reported.

### Three CI runs failed on one commit, each for its own reason (2026-12-25, R. Welling (with Claude))
**Problem**: `desktop` stopped at `actions/setup-java` with HTTP 403; `lib` failed in
`SessionOnDatabaseTest`; the iOS jobs were cancelled. The first was taken for the reason of all.
**Root cause**: Adoptium had its download service offline after a leak of secrets of its build system.
The test waited for the counter of malformed messages, but the event is stored a moment after the
message is counted. GitHub had no free macOS runner.
**Fix**: Read the log of every failed run. Wait until a service is back and run those jobs again; do
not change the vendor of the JDK for it. A test waits for the last thing that it checks.

### A failed test in virtual time never ended (2026-12-24, R. Welling (with Claude))
**Problem**: With a mistake in `position-serial` its tests hung instead of failing.
**Root cause**: The assertion failed before the source was stopped, and `runTest` then runs the
endless loop of the source on and on in virtual time.
**Fix**: Stop in `finally` what a test has started.

### A picture was right on the Mac and wrong on Linux (2026-12-24, R. Welling (with Claude))
**Problem**: Approved pictures of the screens differed on the Pi 4 by some 30 pixels, all in letters,
although letters are compared more loosely.
**Root cause**: The test finds letters by drawing them again on a coloured ground. Where a stroke
covers the ground wholly, that drawing is the same, so the pixel did not count as a letter.
**Fix**: Pixels beside one that differs count too. Try new pictures on Linux before CI does.

### "No compose hierarchies found" on the phone (2026-12-24, R. Welling (with Claude))
**Problem**: A Compose test on the S9 found no screen at all.
**Root cause**: The display was off, so the activity never came to the front.
**Fix**: `showWhenLocked` and `turnScreenOn` in the manifest of the test (`lib/ui/src/androidDeviceTest`).

### A test server could not open its port (2026-12-24, R. Welling (with Claude))
**Problem**: `UploadsOnDatabaseTest` failed once with *Address already in use*.
**Root cause**: It picks a free port and opens it later; most likely a connection of another test
had taken it in between.
**Fix**: Try again for up to 5 seconds.

### A small build did not find the Kotlin plugin (2026-12-24, R. Welling (with Claude))
**Problem**: `tools/replay` includes `build-logic`, yet `id("org.jetbrains.kotlin.jvm")` was
*not found*.
**Root cause**: An included build offers only the plugins it defines itself, not those it
depends on.
**Fix**: A convention plugin in `build-logic` applies them: `thingsmapper.jvm-tool`.

### Ctrl-C did not end a program in a test script (2026-12-24, R. Welling (with Claude))
**Problem**: `kill -INT` had no effect on a Java program that a script had started with `&`.
**Root cause**: A shell without job control starts background programs with SIGINT ignored,
and Java leaves that as it is.
**Fix**: Start it from Python (`subprocess.Popen`, `send_signal(SIGINT)`) to try Ctrl-C.

### Mosquitto installed in CI, but every test with it failed (2026-12-24, R. Welling (with Claude))
**Problem**: On the runner with Ubuntu 26.04 Mosquitto did not start with the
configuration of the tests, which lies in a temporary folder.
**Root cause**: Most likely AppArmor: this release has a profile for `/usr/sbin/mosquitto`
(file list of its package `apparmor`), which limits the files it may read.
**Fix**: `lib.yml` runs a copy in `/usr/local/bin`, for which no profile holds. Proven only
when a run of `lib` on GitHub is green.

### Uploads gave up after 10 seconds instead of 30 (2026-12-24, R. Welling (with Claude))
**Problem**: With a request timeout of 30 s in Ktor, a slow server was given up after 10 s.
**Root cause**: OkHttp has a read timeout of its own, 10 s, which Ktor leaves alone
unless `socketTimeoutMillis` is set.
**Fix**: Set all three timeouts (`HttpClients.kt`), and test each with a server that stays silent.

### Connections stayed open after the last request (2026-12-24, R. Welling (with Claude))
**Problem**: After a *Stop* the connection to the upload server was still there.
**Root cause**: OkHttp keeps idle connections for 5 minutes.
**Fix**: `HttpPort.release()` closes the client after a *Stop*; the next request makes a new one.

### `./gradlew` did nothing and looked like a success (2026-12-24, R. Welling (with Claude))
**Problem**: A check run inside `lib/` ended at once, and its filtered output showed no error.
**Root cause**: The wrapper stands in the root of the repository only.
**Fix**: Always `./gradlew -p lib …` from the root, and look for `BUILD SUCCESSFUL`, not for
the absence of errors.

### The MQTT client spoke without TLS, though it was told to use it (2026-12-24, R. Welling (with Claude))
**Problem**: With `sslConfig` set, HiveMQ sent its login in plain text to the TLS port.
**Root cause**: The builder of the client forgets its `sslConfig` when it also gets a
`transportConfig`, without a warning.
**Fix**: Set TLS inside the transport configuration (`MqttTransport`). Test every secure
connection against a server that speaks TLS only, and with a certificate it must refuse.

### A connection came up after the Stop (2026-12-24, R. Welling (with Claude))
**Problem**: Stopping during the login left a connection open that nobody knew of.
**Root cause**: HiveMQ does not call a login back when its future is cancelled, and
`disconnect` fails while it is still connecting.
**Fix**: A listener closes the connection as soon as it is there
(`aLateWelcomeLeavesNothingOpen`). For every library: test what is left open after a stop
in the middle of something.

### A database in a test with virtual time: the clock runs ahead (2026-12-24, R. Welling (with Claude))
**Problem**: With `runTest` and the real database a wait of 2 s was over before the first
row was written.
**Root cause**: Virtual time jumps to the next timer as soon as the test's own scheduler
is idle, and it is idle while a real thread writes.
**Fix**: Tests with timers use `MemoryStorage` of `lib/testing`; tests with the real
database run in real time (`runBlocking`) and wait for a condition.

### The desktop map trial did not compile, and every check passed (2026-12-24, R. Welling (with Claude))
**Problem**: A new parameter in `tools/map-trial/src/common` broke the call in
`app/desktop/src/mapTrial`; `app check` and CI said nothing (`cec1828`).
**Root cause**: `check` compiles only what a test or the application needs, and nothing
needs that source set.
**Fix**: `check` of `:desktop` depends on the classes of `mapTrial`. Do the same for every
new source set without a test.

### Two tests of WP-2.5 passed here and failed on GitHub (2026-12-24, R. Welling (with Claude))
**Problem**: The crash test found an empty session, and the job for Android 8 waited
10 minutes for an emulator that was not there.
**Root cause**: The test killed the process 100 ms after it was ready; on a slow computer
it had stored nothing by then. And GitHub sets `XDG_CONFIG_HOME`: `avdmanager` makes the
virtual phone there, while the emulator looks in `~/.android/avd` only.
**Fix**: The process says that it is ready after its first stored uplink: let a test wait
for an event, not for a time. `ANDROID_AVD_HOME` gives both tools the same folder. On a
failure read `emulator.log` in the artifact first.

### A deletion gave back one page instead of all (2026-12-24, R. Welling (with Claude))
**Problem**: After deleting a session the database file kept its size, though
`auto_vacuum` and `incremental_vacuum` were there. On Android `auto_vacuum` was 0.
**Root cause**: `PRAGMA incremental_vacuum` frees one page for each step of the
statement, and `execute` makes one step. And `auto_vacuum` counts only before the
first table: Android has made `android_metadata` by then.
**Fix**: Step the statement to its end (`executeUpdate` in sqlite-jdbc, reading all
rows elsewhere), and run `VACUUM` once on a new database on Android. Test pragmas by
what they do (`freelist_count`), on every platform.

### SQLDelight's driver for the JVM opened the file for every query (2026-12-24, R. Welling (with Claude))
**Problem**: The settings of a connection (`foreign_keys`, `busy_timeout`) have to be
set again for each query, and the WAL never lives longer than one.
**Root cause**: `JdbcSqliteDriver` on a file opens a connection for each query outside a
transaction and closes it after; SQLite clears the WAL with its last connection.
**Fix**: A driver of our own, `SqliteFile`, with one connection per thread (TDS-5.1).

### A test compared the wrong picture of the map (2026-12-24, R. Welling (with Claude))
**Problem**: The comparison with the approved pictures passed on the Mac and failed
now and then on a Raspberry Pi. The first night pictures it drew showed the coarse
draft, and nobody would have seen it.
**Root cause**: The helper returned the frame from before the sharp picture came, and
took the one of the day for that of the night. Besides, `ImageComposeScene` without
a dispatcher resumes effects on the thread of the background work, so the next frame
can miss their result; an application does it on the thread of the screen.
**Fix**: `MapImageTest.draw` runs in `runBlocking`, waits until the map misses nothing
and draws once more. Repeat a new picture test on a slow, busy computer, and make a
deliberate mistake for each picture: one that goes unnoticed points at such an error.

### The trial on the Pi 3B hung over the edge of the display (2026-12-24, R. Welling (with Claude)) [RESOLVED]
**Problem**: Every measurement on the Pi 3B ran in a window that was partly off the
screen (reported by the maintainer). It stood in the screenshots all along.
**Root cause**: A window without a frame, as large as the display, is placed by the
window manager 48 pixels to the right and down. Only the by-hand mode was
full-screen.
**Fix**: The trial goes full-screen on a display that is not larger than the size it
measures. The numbers did not change. Look at a screenshot for what is wrong with
it, not only for what you want to see.

### The map drew over what stands beside it (2026-12-24, R. Welling (with Claude))
**Problem**: A map that fills only a part of the window painted its lines beyond
its edges. Every trial and test had a map as large as the window, so nobody saw
it; on the kiosk the indicators stand beside the map.
**Root cause**: A `Canvas` of Compose does not clip, and the finished pictures
are 20 % larger than the map on each side.
**Fix**: `clipRect` in the canvas, and a test with a small map in a coloured window
(`nothingIsDrawnBesideTheMap`).

### A copy to the Pi went into a local folder, without an error (2026-12-23, R. Welling (with Claude))
**Problem**: `rsync … "$H:tm-maptrial/"` ended well, but nothing was on the Pi.
A folder `…m-maptrial` had appeared in the current folder of the Mac.
**Root cause**: zsh reads `$H:t` as a modifier (the last part of a path), also
between double quotes. So the colon and the `t` were gone, and what was left
named a local folder. `$H:/tmp/…` works, because `:/` is no modifier.
**Fix**: Write `"${H}:tm-maptrial/"`, and look on the Pi after copying.

### Two fingers do not zoom the map on the Raspberry Pi (2026-12-23, R. Welling (with Claude)) [RESOLVED]
**Problem**: On the touch display of the Pi, pinching the map does nothing
(reported by the maintainer).
**Root cause**: Compose for desktop (1.13) listens to the mouse events of AWT
only, and AWT of Java 21 has no events for touches, so at most one finger
arrives, as a mouse. The display and Xwayland do report up to 20
touches (`xinput list --long`).
**Fix**: `TouchScreen` reads the fingers from `/dev/input`, and the map has
*plus* and *minus* (TDS §7.3). The kernel leaves out a coordinate that is the
same as that of the finger before it in the same slot, so keep it; a first
version lost that finger. Try gestures on the display: made-up touches can be
written to its `/dev/input/event*`, at another height in each run.

### CI downloads all libraries in every run, until the server refuses (2026-12-23, R. Welling (with Claude))
**Problem**: `desktop.yml` and `app.yml` failed now and then with status 429
(Too Many Requests) from Maven Central, whatever the commit had changed.
**Root cause**: In a job with `container:` the action looks for the cache in
`$HOME` (`/github/home`), and Gradle in the home directory of the user
(`/root`), so nothing was ever kept: "gradle cache is not found". `lib.yml`
and `app.yml` shared one key, and only the first to finish may write it. And
Gradle tries three times, within three seconds.
**Fix**: `GRADLE_USER_HOME` in the container, a cache per job, and
`-Dorg.gradle.internal.network.retry.max.attempts=7`. Read the lines of the
cache steps in the log; a warning there fails no job. Jobs that end with "not
acquired by Runner" have another cause: GitHub had no Mac free (twice on
2026-12-23, for the iOS job of `app.yml`); no commit can fix that.
The key of a cache names single files, no `**`: `hashFiles` runs again at the
end of the job, and then fails on folders that the packaging made unreadable.

### A build in CI fails on a commit that only changes documents (2026-12-23, R. Welling (with Claude))
**Problem**: The `desktop` workflow failed on `efee0c8`, which touches two
Markdown files: *Error resolving plugin [id: 'thingsmapper.library']*. The
first run of `lib` for the Dependabot update of `actions/checkout` had
failed in the same way.
**Root cause**: Far down in the log: *Received status code 429 from server:
Too Many Requests*, from Maven Central. The runner was refused, the build is
in order. The package job for amd64 finds no Gradle cache, in good runs
either, so it downloads everything on every push; the entry above says why.
`lib` does find its cache.
**Fix**: Run the failed job again. Search a failed log for `status code`
before looking at the code.

### A measurement of the start, taken for one of the map (2026-12-23, R. Welling (with Claude))
**Problem**: With phases of 5 s the frame rate on the Pi 3B differed from run
to run, and each time another phase fell below its target.
**Root cause**: The compilers of the JVM took up to 125 % of a core all the
while. Whatever ran for the first time in a phase, such as the first download,
slowed that phase.
**Fix**: 30 s per phase, as TC-P-03 says, and `-XX:TieredStopAtLevel=1`. Time
per thread (`/proc/<pid>/task/*/stat`) shows what a sample of one thread hides.

### The second run did not use the cache at all (2026-12-23, R. Welling (with Claude))
**Problem**: Four "second" runs of the map trial looked right, and every tile
had been downloaded again.
**Root cause**: The script took a new port for each run, and the tile store
has a folder per address. The server is new in each run too, so its count of
tiles given twice stayed 0.
**Fix**: The same port in every run. Compare the downloads of the second run
with those of the first; a count that cannot go wrong proves nothing.

### Two services share a folder in `/run`, and one takes it away (2026-12-23, R. Welling (with Claude))
**Problem**: The contract of the node interface put the socket of the node
program into `/run/things-mapper/`, where the battery monitor of the kiosk
already wrote its file. Found while reading, before anything was built.
**Root cause**: The folder is the `RuntimeDirectory=` of the monitor's
service. According to the manual of systemd (`systemd.exec`) it is removed,
with everything in it, whenever that service stops or restarts.
**Fix**: Every program has a folder of its own in `/run` (document 11 §2).
Before a contract names a path, look at who creates it.

### Pictures that nobody uses any more fill the memory (2026-12-23, R. Welling (with Claude))
**Problem**: The memory of the map rose in every phase of the trial, to
278 MB on the Pi 3B, while the Java heap stayed below 20 MB.
**Root cause**: The pixels of an `ImageBitmap` lie outside the Java heap. The
garbage collector sees a small object and does not hurry.
**Fix**: Release a large picture, and on Skia also its canvas, as soon as
nothing shows it (`ImageBitmap.release`). Watch `VmRSS` per phase, not the
heap.

### 60 fps, and most of the points were not there (2026-12-23, R. Welling (with Claude))
**Problem**: The map trial gave 60 fps on the phone and the Pi 4, and was
recorded as passed for the Pi. A screenshot while panning showed points and
lines on a third of the map only.
**Root cause**: The frames only move a picture that is drawn in the
background, and that took seconds. The trial measured the frames, not what
was on them.
**Fix**: A draft picture while the map moves, and a trial that also reports
the share of the map that is covered. When work leaves the frame, measure how
late it arrives, and look at the screen before believing a number.

### A library for Android passes its check with a `compileSdk` that is too low (2026-12-23, R. Welling (with Claude))
**Problem**: `lib/map` with Compose 1.13 passed `./gradlew -p lib check` with
`compileSdk` 36, and only the first Android application failed: Compose asks
for 37.1.
**Root cause**: The tasks `check…AarMetadata` compare the versions, and they
run when an application is put together, not when a library is tested.
**Fix**: `compileSdk` 37.2 for all; `./gradlew -p app check` builds
`tools/map-trial`, so the comparison now runs in CI too.

### An empty window reaches only 15 fps on the Pi 3B (2026-12-23, R. Welling (with Claude))
**Problem**: The map ran at 12 fps on the Pi 3B although the drawing itself
took a few milliseconds; with 10 points it was as slow as with 20 000.
**Root cause**: With `SOFTWARE` each frame goes through a socket to Xwayland,
which uploads it to the graphics chip: about 45 ms per frame.
**Fix**: Xwayland with `-shm` doubles the rate. Measure an empty window first,
so that the floor of the platform is not taken for a fault of the drawing.

### ChirpStack's event time is not when the uplink was received (2026-12-23, R. Welling (with Claude))
**Problem**: In two recorded messages `time` was 0.7 s before and 0.2 s after
the reception, which is 19 m and 6 m at 100 km/h. The messages made up from
the definitions had shown nothing.
**Root cause**: Without GPS time ChirpStack takes the clock of the first
gateway that sends one, here in whole seconds, or the end of its wait for
copies (`uplink/helpers.rs` at v4.20.2).
**Fix**: The earliest `nsTime` decides the position (FDS §3.2.2). Test with
recorded messages early: made-up ones only hold what one already thought of.

### What is 0 is missing from the messages of network servers (2026-12-23, R. Welling (with Claude))
**Problem**: The Things Stack sends no `f_cnt` with the first uplink after a
join, and ChirpStack no `antenna` for antenna 0 and an empty `location` for a
gateway without one, while it does send `fPort: 0`.
**Root cause**: JSON made from protobuf leaves out default values. ChirpStack
switches that off for the event itself, not for what lies in `rxInfo`
(`api/rust/build.rs` at v4.20.2).
**Fix**: Decide per member what its absence means, and look in the definition
of the server, not only in the examples of its documentation.

### A test on the Pi passed because an old folder was still there (2026-12-23, R. Welling (with Claude))
**Problem**: The class archive of the application worked in a second folder
on the Raspberry Pi, but in none of the six install jobs in CI: *"Required
classpath entry does not exist: /tmp/…"*.
**Root cause**: The JVM looks for the jar files at the path where the archive
was made. On the Pi that folder still existed beside the second one, so the
test could not fail.
**Fix**: The archive is made at `/opt/thingsmapper`. When a test is about
something that was moved, remove the original first, and add a control that
must fail.

### The first start after booting took 40 s on the Pi 3B (2026-12-23, R. Welling (with Claude))
**Problem**: The bare window needed 38 s once and 12 s ever after. Caches of
fonts and graphics, and libraries still on the SD card, were tested and were
not the cause.
**Root cause**: Skiko asks the desktop portal for the light or dark theme.
The first question starts `xdg-desktop-portal`, whose wlroots part fails in
this kiosk because its session stops PipeWire; D-Bus gives up after 25 s.
Later starts find the portal running.
**Fix**: For the kiosk, WP-3.1 (TDS-9.3). To find such a wait: reboot, log the
processor time and the reads of the process every 2 s, and take a thread dump
(`kill -QUIT`) when both stand still.

### The class archive of the JVM did nothing (2026-12-23, R. Welling (with Claude))
**Problem**: On the Raspberry Pi 3B `-XX:+AutoCreateSharedArchive` made the
start no faster and wrote no file; the JVM warned *"ArchiveClassesAtExit is
unsupported when base CDS archive is not loaded"*.
**Root cause**: The Java runtime in the package has no base archive
(`classes.jsa`); there is none anywhere in it.
**Fix**: Make it first by starting the program once with
`JAVA_TOOL_OPTIONS=-Xshare:dump`, then the archive of the application. The
first picture came after 6.9 s instead of 12 s.

### The desktop package did not install in CI (2026-12-22, R. Welling (with Claude))
**Problem**: The `.deb` was built, but `apt-get install` failed in all six
clean containers with *"dpkg returned an error code (1)"*.
**Root cause**: jpackage had added a menu entry of its own and registered it
in `postinst` with `xdg-desktop-menu`, although Compose's `shortcut` was off
(JDK 21, Compose 1.13.0). That command fails where no desktop is installed.
**Fix**: `complete-deb.sh` removes these calls and the entry, stops when
other `xdg-` calls appear, and puts a normal `.desktop` file in the package.
After a new JDK, read the install scripts of the package again.

### Hundreds of "could not open" warnings when the iOS tests link (2026-12-22, R. Welling (with Claude))
**Problem**: `linkDebugTestIosSimulatorArm64` prints some 300 lines
`warning: could not open '…/.konan/…/libkotlin….a.o'` on the MacBook, and a
real error is easily lost among them.
**Root cause**: Not established. They name files of Kotlin/Native's own
library cache, seen with Kotlin 2.5.0 and Xcode 27.3; the build succeeds and
the tests run.
**Fix**: None needed. Filter the output with `grep -v 'could not open'`, and
judge by the exit code and the reports in `build/test-results/`.

### The ABI check failed on a host without an Android SDK (2026-12-22, R. Welling (with Claude))
**Problem**: `./gradlew -p lib check` failed there, although the Android
target was skipped on purpose: *"core/api/core.api does not exist"*.
**Root cause**: With two JVM targets the dump lies in `api/jvm/` and
`api/android/`; with only one it is expected in `api/` itself.
**Fix**: The convention plugin switches the ABI tasks off without an SDK, and
CI fails when its SDK is missing. Test a build rule in the reduced
environment too (`env -u ANDROID_HOME -u ANDROID_SDK_ROOT`).

### The design kept gaining things the app does not need (2026-12-22, R. Welling (with Claude))
**Problem**: Within one day the maintainer took five things out of the
design again: the coverage overlay of ttnmapper.org (REQ-F-062), demo and
replay data in the app (REQ-C-015), a radio driver with its LoRaWAN stack in
the mapper (ADR-0016), gpsd as a service between receiver and app, and the
replay tool as an application of its own in `app/` (ADR-0014 D6).
**Root cause**: They were taken over from the original app or added because
they are usual, without asking whether collecting measurements needs them.
**Fix**: Before proposing a function, service or dependency, name the step
of collecting, showing, keeping or uploading the user's own measurements
that fails without it. If there is none, leave it out, or place it outside
the applications.

### A test plan's field test could not give its result (2026-12-22, R. Welling (with Claude))
**Problem**: The queue test switched the phone to airplane mode and then
expected 99 % of all uplinks. Uplinks arrive over the same network, so they
are lost, and a reader of the plan could only ask what was meant.
**Root cause**: The step was written from the upload side alone, without
following what else the action does to the app under test.
**Fix**: Make fail exactly the part under test (here: stop the upload
server), and measure against what the app could have received.

### The design review found gaps that every identifier check passed (2026-12-22, R. Welling (with Claude))
**Problem**: 28 test cases and several *Must* requirements were in no work
package, tests came milestones before their function, and rows marked *in
flight* were never sent again, while `scripts/check-docs.py` passed.
**Root cause**: The traceability tables show that an identifier is
mentioned, not that a state has a way out or that a plan covers it.
**Fix**: For each change, also ask: which work package builds and tests it,
at which milestone; what happens to this state when the process dies, the
user stops, or the setting is switched off.

### A recommended library turned out to be archived (2026-12-22, R. Welling (with Claude))
**Problem**: LoRaMac-node was recommended for the firmware of a controlled
node, because a stack comparison from January 2026 ranked it first. Its
owner had archived it on 2026-11-02: no more fixes, security included.
**Root cause**: The comparison was taken over without looking at the present
state of the projects in it.
**Fix**: Before a document names a library, look at its repository: archived,
last change, licence, successor. Give the date of the check in the ADR.

### Two computers gave the same revision number to different changes (2026-12-22, R. Welling (with Claude))
**Problem**: Document 04 got a revision 0.19 on the MacBook and another 0.19
on the PC on the same day; the second one could not simply be pulled.
**Root cause**: Work was prepared on both computers without fetching first,
and the next free number was taken from the local file.
**Fix**: `git fetch` before taking a revision number or an identifier, and
again before handing over. The change that is on `main` keeps its number;
the other one takes the next.

### The app's design of the proxy link passed every check but could not work (2026-12-22, R. Welling (with Claude))
**Problem**: The app's request timeout (30 s) equalled the time the proxy
holds a request, and a restart of the proxy would have ended a session.
The docs check passed and every identifier was traced.
**Root cause**: The new link was written next to rules made for MQTT and
uploads (timeouts, terminal errors, the topic as device filter) without
comparing it with them, or with the numbers in the proxy's documents.
**Fix**: For a new link or interface, compare its timeouts, error classes
and message fields with the general rules here (TDS-4.4, TDS-6.2, FDS §5.2,
FDS §6, REQ-F-025) and with the limits of the other side.

### The docs check crashed on a local folder that git ignores (2026-12-21, R. Welling (with Claude)) [RESOLVED]
**Problem**: `scripts/check-docs.py` stopped with a `UnicodeDecodeError` in
the working tree, while CI passed on the same commit.
**Root cause**: The script walked every folder of the working tree except a
fixed list. A clone kept locally inside the repository and excluded through
`.git/info/exclude` held Markdown files that are not UTF-8, so the script
read files that git never commits and CI never sees.
**Fix**: The script now asks git which Markdown files it would commit
(`git ls-files --cached --others --exclude-standard`), so `scratch/`,
`secrets/` and excluded clones are skipped; without git it walks the tree
as before. Put an ignored folder in `.gitignore` or `.git/info/exclude`,
not in the script's skip list.

### CI failed on the first of two commits split by staging (2026-12-20, R. Welling (with Claude))
**Problem**: The docs check failed on `853371f` (links to ADR-0013 not
found) and passed on the next commit, `3976845`, which added only the
ADR file.
**Root cause**: The agent staged one change and left a second change
unstaged on top, in the same files, plus one new untracked file. The
commit took every tracked file as it was in the working tree (both
changes) but not the untracked ADR, so the first commit linked to a file
that came one commit later.
**Fix**: When two changes touch the same files, offer one commit. If they
must be split, let the agent stage each set completely, new files included,
one at a time, and run the docs check on exactly what is staged — export
the index to a scratch folder (`git checkout-index -a --prefix=<folder>/`)
and run `scripts/check-docs.py` there — before handing over.

### A catch-all web server answered 200 for a path that does not exist (2026-12-20, R. Welling (with Claude))
**Problem**: While checking which upload formats `webhook.ttn-mapper.org`
accepts, a GET on `/android/v4` answered HTTP 200, as if the copy of TTN
Mapper also took the app's uploads.
**Root cause**: The server routes only `/integrations/tts/v3` (a GET there
answers `405`). Every other path — `/android/v4`, `/metrics`, a made-up
path — gets the same HTML home page with status 200 (identical md5).
**Fix**: A 200 does not prove that an endpoint exists. Compare the body with
the answer to a path that cannot exist, check `Content-Type`, and probe
third-party services with read-only GETs only — never POST test data to
them.

### The phone's keyboard changed an API key typed through adb (2026-12-20, R. Welling (with Claude))
**Problem**: An API key entered with `adb shell input text` into TTN
Mapper's key field was saved with a space after every dot (100 instead of
98 characters). In a test string the keyboard also changed the case.
**Root cause**: `input text` sends key strokes through the active keyboard
(here SwiftKey). In a plain-text field (`inputType="text"`) the keyboard
autocorrects and auto-spaces, even when it is hidden.
**Fix**: Never type a secret through `input text` into a non-password
field. Compare the field with the expected value (length, true/false —
never print it) and correct it, or let the person enter it. Taps through
adb can also land on the open keyboard: close it (key event 4) before
tapping a button near the bottom.

### A masked dump still showed a secret (2026-12-20, R. Welling (with Claude))
**Problem**: A UI dump printed during a device test showed an API key
although key-like text was masked.
**Root cause**: The masking pattern expected the key's exact form
(`NNSXS.` and two dot-separated parts); the keyboard had inserted spaces,
so the pattern did not match.
**Fix**: Mask loosely (allow spaces and dots inside, and any long base32
run), test the mask on altered samples, prefer comparing over printing, and
take no screenshots of screens that show a secret. A secret that was
printed once is exposed: delete it at the source (here the API key in the
TTN console).

### An agent rewrote a revision row that was already committed (2026-12-20, R. Welling (with Claude)) [x2]
**Problem**: While an agent was extending a change, the maintainer committed
and pushed the agent's staged earlier part in the same checkout. The agent's
follow-up edit reworded revision rows that were already in `main`.
**Root cause**: The agent assumed its earlier edits were still uncommitted
and amended its own rows instead of adding new ones.
**Fix**: Run `git status` and `git log -1` before touching a revision table
(after a pull as well, when work also happens on another computer). A row
that is in a commit is never reworded; the follow-up change gets a new row.
**Again, the other way round (2026-12-22)**: a change taken for committed was
still only staged, and the next one was written on top of it. `git log -1`
and `git status` show it, but only when they are read before the first edit.
Way out: leave the index alone, check it as an exported tree, commit it
first, and only then `git add` the second change (`8d700bd`, `374c745`).

### A design change contradicts an older statement in another document (2026-12-20, R. Welling)
**Problem**: FDS §3.4 (2026-12-19) said that Things Mapper does not filter
measurements before sending. The upload check of 2026-12-20 made that false.
TGT-03 also still said "only `useragent` differs" after REQ-C-012 made
`userid` differ as well.
**Root cause**: The ripple rule follows trace links (REQ → FDS → TDS → TC).
A plain-language statement elsewhere that describes the old behaviour has no
trace link, so nobody revisits it.
**Fix**: When behaviour changes, also grep all documents for words that
describe the old behaviour ("does not", "only", the feature's name), not
just its identifiers.

### Parallel branches reused a sequential identifier (2026-12-19, R. Welling) [x2]
**Problem**: Merging PR #2 (from 2026-10-25) after PR #4 put two different
`TDS-R-12` risks in `design/05-tds.md`. Both branches had also added revision rows
0.6 and 0.7 to the same four documents.
**Root cause**: Identifiers and revision numbers are taken as "next free
number" on each branch, and git cannot see that two of them clash.
**Fix**: The branch merged first keeps its numbers. The later one is
renumbered (here to `TDS-R-14`) and every reference to it is updated.
Revision rows are put in date order and renumbered. `scripts/check-docs.py`
now reports duplicate identifiers and gaps in revision numbers.
**Again (2026-12-22)**: a revision number, taken on two computers; see above.

### A `|` inside a code span breaks a GitHub table (2026-10-25, R. Welling)
**Problem**: Table rows in 01, 02 and 05 rendered with shifted cells on
GitHub (PR #3).
**Root cause**: GitHub splits table cells on every unescaped `|`, including
one inside backticks.
**Fix**: Write `\|`. `scripts/check-docs.py` counts the cells in every row.

### zsh stops on an unquoted grep `--include` glob (2026-12-19, R. Welling) [x2]
**Problem**: `grep -rn --include=*.md …` failed with "zsh: no matches found".
**Root cause**: In zsh, which is the default shell on macOS, a glob that
matches nothing is an error instead of being passed through as text.
**Fix**: Quote the pattern: `--include='*.md'`. Again on 2026-12-23, with
`--include=*`.

## Promoted

| Pattern | Occurrences | Promoted to |
|---|---|---|
| Pipes in table code spans | 1 | `AGENTS.md` § Conventions; `scripts/check-docs.py` |
| Identifier clash between parallel branches | 2 (2026-12-19, 2026-12-22 with a revision number) | `AGENTS.md` § Ripple checklist ("next free number on the current `main`"; since 2026-12-22 also for revision numbers, with `git fetch` first); `scripts/check-docs.py` |
| A 200 from a catch-all server proves nothing | 1 | REQ-F-174 and FDS-10.2 success rule (unexpected answers) |
| The design gains things the app does not need | 5 cases in one entry (2026-12-22) | `AGENTS.md` § Hard constraints, rule 10 |
| zsh changes an unquoted pattern, or `$VAR:` before a path | 4 (2026-12-19, 2026-12-23 twice, 2026-12-25: `rsync` made a local folder) | `AGENTS.md` § Conventions |
