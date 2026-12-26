# lib/

Shared Kotlin Multiplatform libraries of Things Mapper. `core` holds the domain
model, the ports, the rules (WP-2.2) and the session (WP-2.6), `format-tts` and `format-chirpstack`
read the messages of the network servers (WP-2.3), `map` draws the map and
keeps its tiles, `net` downloads them (WP-2.4) and connects to the MQTT brokers
(WP-2.7), sends the uploads and knows whether there is a network (WP-2.8),
`format-ingress-v4` makes and checks the payload of ttnmapper.org, `data` keeps measurements,
upload queue, profiles, settings and installation id (WP-2.5), `testing` holds
the test messages, the contract suites and stand-ins for the ports, and
`interfaces/` the modules for a node without a connection, for The Things Stack
and ChirpStack over MQTT, for a GNSS receiver on a serial port (WP-2.11) or in an Android phone (WP-2.12), and for
the uploads to ttnmapper.org and to a custom endpoint; the other modules follow. `phone-position` holds what the two
sources of an Android phone share: its own receiver, and the position of Google Play services.
The tests of the receiver need `python3`, which makes a serial port for them.

The code that the Linux, Android and iOS shells share is developed here as
libraries, in a Gradle build of its own that knows nothing of the shells
([ADR-0009](../design/adr/ADR-0009-shared-libraries.md), REQ-NF-045):

- Every library builds for `jvm` (Linux desktop and Raspberry Pi),
  `android`, `iosArm64` and `iosSimulatorArm64`.
- Common tests run on every target.
- Every platform implementation of a port runs the same contract suite
  from `testing`.

The module layout is defined in the technical design specification
([design/05-tds.md](../design/05-tds.md), section "Module structure"); the
modules are created in the work packages of the
[implementation plan](../design/07-implementation-plan.md):

```
lib/
├── settings.gradle.kts
├── core/            domain, ports, use cases, rules, exporters
├── format-*/        message formats that several interface modules share (ADR-0014)
├── phone-position/  what the position sources of an Android phone share
├── data/            SQLDelight storage, settings, secret store (per-platform implementations)
├── net/             MQTT and HTTP clients, TLS, connectivity
├── map/             map model, projection, tile cache, renderer
├── ui/              Compose Multiplatform: screens, view models, theme
├── ads/             sponsor ad slot and policy (Free edition)
├── support/         funding data, start screen and support policies
├── interfaces/      one module per network source, node, upload target and position source
└── testing/         test messages, fakes, contract test suites for the ports
```

The iOS app links the libraries through one framework, `ThingsMapperKit`,
which the shell module `app/ios-kit` builds
([ADR-0010](../design/adr/ADR-0010-ios-development-setup.md)).

## Build and test

Needed: JDK 21; for the Android target an Android SDK with platform 36
(`ANDROID_HOME`, or `sdk.dir` in `lib/local.properties`); for the iOS targets
a Mac with Xcode. The libraries build on their own, with the wrapper at the
repository root:

```sh
./gradlew -p lib check            # lint, ABI check, coverage gate, tests on every target of this host
./gradlew -p lib ktlintFormat     # correct the code style
./gradlew -p lib updateKotlinAbi  # after a deliberate change of a public declaration
```

`GoldenTest` in `map` compares the drawn map with the approved pictures in
`map/src/jvmTest/resources/golden`, and `PictureTest` in `ui` does the same for the
parts of the screens. When one fails, it writes the drawn picture and one
with the differences marked to `build/golden` of the library. After a wanted
change of the looks draw them again with `./gradlew -p lib :map:jvmTest --tests
'*GoldenTest' -Pgolden=update`, or `:ui:jvmTest --tests '*PictureTest'`,
look at each picture, and show them to the
maintainer before they are committed.

The tests of `data` also run on a phone or an emulator, because Android brings a
SQLite of its own: `./gradlew -p lib :data:connectedAndroidDeviceTest`. CI does
it on Android 8, the oldest one. The load of TC-ST-12 in full, 5 minutes:
`./gradlew -p lib :data:jvmTest --tests '*LoadTest' -Pload=10x300`; that of
TC-IN-15, a minute through the whole session:
`./gradlew -p lib :data:jvmTest --tests '*SessionOnDatabaseTest' -Pload=10x60`.

The MQTT tests of `net` have a small broker of their own (`src/brokerTest`), and
run on a phone too: `./gradlew -p lib :net:connectedAndroidDeviceTest`. Where
`mosquitto` and `mosquitto_passwd` are installed, the same tests also run with
that; with `REQUIRE_MOSQUITTO` set, as in CI, they fail without it.

`./gradlew -p lib :ui:connectedAndroidDeviceTest` looks on a phone whether the
bars, the buttons or the camera cover a control, and leaves screenshots in
`ui/build/outputs/connected_android_test_additional_output`. The phone must be
unlocked.

**Texts.** Every text of the screens stands in `ui/src/commonMain/composeResources`,
in English and in Dutch; `python3 scripts/check-texts.py` finds one in the code. A
name that nobody translates gets `// no text` at the end of its line.

**Changing a payload.** The expected uploads in `testing/golden` are not written by
the app: `python3 lib/testing/golden.py` makes them from the test messages, after
the design (FDS §3.4, FDS-10.6, document 09). Change the design, then the script and
the app apart from each other, and compare. An upload in a test goes to a server in
that test, never to ttnmapper.org (document 09, obligation 7).

**Changing the database.** Until the first release, change the `.sq` files in
`data/src/commonMain/sqldelight` in place. That release runs
`./gradlew -p lib :data:generateCommonMainThingsMapperDbSchema` and commits the
`1.db` it writes to `sqldelight/databases`. From then on every change is a
numbered migration (`1.sqm`, `2.sqm` …) beside the tables, and `check` compares
the two. An enumeration that is stored counts too: `StoredFormTest` fails when
one of its words changes.

Run `updateKotlinAbi` on its own, not together with `check`, and commit the
changed files in `api/`. On a host without an Android SDK, the Android target
and the ABI check are skipped; the iOS tests run on macOS only. CI
(`.github/workflows/lib.yml`) runs all of it on every pull request.

What every library has in common — targets, lint, ABI check, coverage — is in
the convention plugin `build-logic/src/main/kotlin/thingsmapper.library.gradle.kts`;
all versions are in `gradle/libs.versions.toml`.

## Adding an interface module

Every way to the outside is a module of its own
([ADR-0014](../design/adr/ADR-0014-interfaces-as-modules.md)). For
`target-example`:

1. Make the folder `interfaces/target-example/` with a `build.gradle.kts` that
   applies the plugin `thingsmapper.interface`, and add the name to the list in
   `settings.gradle.kts`. The name starts with `source`, `node`, `target` or
   `position`.
2. Export the object `TargetExampleModule` from the package
   `nl.pe1mew.thingsmapper.target.example`, and test it with
   `InterfaceModuleContract`, as `interfaces/node-unconnected` does.
3. Add the name to the block `thingsmapper { interfaces(...) }` of each shell
   that shall contain it, or to `interfacesOf("play", ...)` for one flavour of
   the Android application. Nothing else may name the module: the shells get it
   through the generated `InstalledInterfaces`, and `checkModuleGraph` fails
   otherwise.
