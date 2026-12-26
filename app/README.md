# app/

Application shells of Things Mapper. `desktop` has
the map, the drive view, the profiles, the settings, About and the diagnostics; the sessions and statistics show
only their name yet. `android` has the same screens, in two variants, and is being built (WP-2.12); `ios-kit` and `ios` are
a skeleton app.

The shells are thin. They wire the shared libraries of [`lib/`](../lib/)
together and own the platform lifecycle and packaging. `app/` is a Gradle
build of its own that includes `lib/` as a composite build
([ADR-0009](../design/adr/ADR-0009-shared-libraries.md)), so the shells
always build against the current library source. The module layout is
defined in the technical design specification
([design/05-tds.md](../design/05-tds.md), section "Module structure"). The
modules are created in the work packages of the
[implementation plan](../design/07-implementation-plan.md):

```
app/
├── settings.gradle.kts   includeBuild("../lib")
├── android/              Android application (phone/tablet) + Android Auto car service
├── common/               Tests that several shells run on what they ship (no Gradle module)
├── desktop/              Compose for Desktop application (Linux x86-64 and aarch64 / Raspberry Pi)
├── ios-kit/              Kotlin side of the iOS app: builds the framework ThingsMapperKit
└── ios/                  Xcode side of the iOS app (XcodeGen project; not a Gradle module)
```

Tools for developers are no applications and stand outside this folder: the
[replay tool](../tools/replay/README.md) in `tools/replay/`, and the map trial for a phone in
`tools/map-trial/`. The latter is built from here, where an Android SDK is
configured; it runs once after the start, shows the frame rates and logs them
under the tag `MapTrial`. Both trials make up their tiles, or take them from
`tools/map-trial/tile-server.py` on your computer (`-DtilePort`, `-DtileFolder`
or the extra `tilePort`), in another style with `-Dstyle=GREY` or `NIGHT` or the
extra `style`: never let a trial load a public tile server.
With `-DbyHand=60` the desktop trial measures nothing and lets you try the map,
full-screen, for a minute, while it follows a made-up drive; on the phone the extra
`byHand` does that (`--ez byHand true`).

## Build and test

Needed: JDK 21, with the wrapper at the repository root:

```sh
./gradlew -p app check                 # lint and tests of the shells
./gradlew -p app :desktop:run          # the desktop application, on Linux or a Mac
./gradlew -p app :desktop:mapTrial     # measures the frame rate of the map
./gradlew -p app :android:installFossTrial   # the Android application as for a release, on a connected phone
./gradlew -p app :map-trial:installRelease   # the same on a connected Android phone
./gradlew -p app :desktop:debPackage   # the .deb package, on Linux only
```

Add a profile on the screen *Profiles*, or import one from a file, and choose where the position comes from in
*Settings*, *Mapping*. Both may also come from a provisioning file ([FDS §3.7](../design/03-fds.md)), by
`--args="--config=/path/to/config.toml"`. To leave your own settings and
measurements alone, point `XDG_CONFIG_HOME`, `XDG_DATA_HOME`, `XDG_CACHE_HOME`
and `XDG_STATE_HOME` at empty folders. Trying it out uploads nothing without
`consent = true` in the group `[upload]`; keep it that way.

The Android application comes in two variants (TDS-9.5). `foss` has free software only and is the usual one; `play` can
also take the position of Google Play services (`:android:installPlayTrial`). For Android both are the same app: one takes
the place of the other, and keeps its settings and measurements. A module that only one of them has stands in the
build file as `interfacesOf("play", ...)`.

The build type `trial` of the Android application is shrunk as for a release and signed with the key of your computer. Try
changes on a phone with it, not only with `debug`: some faults come only from the shrinker (`android/rules.pro`). It stands
beside other builds, with settings and an installation id of its own. So that it loads no public map, serve one from your
computer:

```sh
python3 tools/map-trial/tile-server.py 8099
adb reverse tcp:8099 tcp:8099
adb shell am broadcast -f 32 -n nl.pe1mew.thingsmapper.trial/nl.pe1mew.thingsmapper.android.TrialMapReceiver
```

On the phone the map trial has three icons: *Map trial* measures, *Map by hand* is
for trying the gestures, and *Map drive* follows the receiver of the phone, to see
the map turn; it keeps speeds and directions in a file, but no places.

A package names its dependencies after the system it is built on, so one that
is to be given to others is built in a `debian:12` container, as CI does
(`.github/workflows/desktop.yml`). The build opens the window once, on your
display or else in Xvfb, to make the class archives that shorten the start
(`desktop/packaging/make-class-archive.sh`). It does so in
`/opt/thingsmapper`; without the right to write there, or with the package
installed there, it says so. CI keeps the packages for amd64 and arm64
of every run for 14 days as artifacts, and installs and starts them on every
supported release with `desktop/packaging/test-install.sh`.

The tests of `ios-kit` need a Mac with Xcode; on Linux they are skipped. The
tests of the keyring start a GNOME Keyring of their own and are skipped where
`dbus-daemon` and `gnome-keyring-daemon` are absent; with `REQUIRE_KEYRING=1`
they fail there instead.

Each shell lists its interface modules in its `build.gradle.kts`, in the
block `thingsmapper { interfaces(...) }`; see
[lib/README.md](../lib/README.md#adding-an-interface-module).

The iOS app needs a Mac with Xcode; see [`ios/README.md`](ios/README.md)
and [ADR-0010](../design/adr/ADR-0010-ios-development-setup.md). CI
packages the desktop application and builds the iOS app on every pull request.

The Gradle wrapper, the version catalogue (`gradle/libs.versions.toml`)
and the convention plugins (`build-logic/`) sit at the repository root and
are shared with `lib/`.
