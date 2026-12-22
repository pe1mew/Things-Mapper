# lib/

Shared Kotlin Multiplatform libraries of Things Mapper. Work package WP-2.1
has started: `core` exists, with its first function; the other modules follow.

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
├── core/            domain, ports, use cases, protocol adapters, rules, exporters
├── data/            SQLDelight storage, settings, secret store (per-platform implementations)
├── net/             MQTT and HTTP clients, TLS, connectivity
├── map/             map model, projection, tile cache, renderer
├── ui/              Compose Multiplatform: screens, view models, theme
├── ads/             sponsor ad slot and policy (Free edition)
├── support/         funding data, start screen and support policies
└── testing/         fixtures, fakes, contract test suites for the ports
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

Run `updateKotlinAbi` on its own, not together with `check`, and commit the
changed files in `api/`. On a host without an Android SDK, the Android target
and the ABI check are skipped; the iOS tests run on macOS only. CI
(`.github/workflows/lib.yml`) runs all of it on every pull request.

What every library has in common — targets, lint, ABI check, coverage — is in
the convention plugin `build-logic/src/main/kotlin/thingsmapper.library.gradle.kts`;
all versions are in `gradle/libs.versions.toml`.
