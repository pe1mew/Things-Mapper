# app/ios/ — iOS app (Xcode side)

The skeleton app of work package WP-2.1: one screen with the version and a
value computed by the shared library `core` ([ADR-0010](../../design/adr/ADR-0010-ios-development-setup.md),
[TDS-9.7](../../design/05-tds.md)). CI builds and tests it on every pull
request. The full iOS shell follows in phase 4 (WP-4.1).

This guide is for developers working on a Mac. Everything else in the
repository builds on Linux; this folder needs Xcode.

## What is here

```
app/ios/
├── project.yml           XcodeGen spec — the only project definition
├── ThingsMapper/         Swift sources (@main SwiftUI app), Assets.xcassets, Info.plist
├── ThingsMapperTests/    XCTest target: calls into ThingsMapperKit
└── Configuration/
    ├── build-kit.sh      the build phase: framework and app icon, with Gradle
    ├── Base.xcconfig     shared settings; ends with #include? "Local.xcconfig"
    ├── Free.xcconfig     bundle id nl.pe1mew.thingsmapper,      THINGSMAPPER_EDITION = free
    ├── Paid.xcconfig     bundle id nl.pe1mew.thingsmapper.paid, THINGSMAPPER_EDITION = paid
    └── Local.xcconfig.example   copy to Local.xcconfig (git-ignored) for signing
```

The Kotlin code reaches the app as one framework, `ThingsMapperKit`. The
Gradle module `app/ios-kit` builds it from the shared libraries in
[`lib/`](../../lib/). You don't build it by hand: a build
phase of each app target runs Gradle when Xcode builds.

## Prerequisites

- A Mac with Apple silicon and a current macOS.
- Xcode 27 — the version CI uses is selected in `.github/workflows/app.yml`.
  The app runs on iOS 15 and newer.
- JDK 21, for Gradle: `brew install --cask temurin@21`. Xcode's build
  phase finds it with `/usr/libexec/java_home -v 21`. Without Homebrew,
  unpack Temurin 21 in `~/Library/Java/JavaVirtualMachines/`.
- XcodeGen 2.49.1, the version CI pins in `.github/workflows/app.yml`: with
  [Homebrew](https://brew.sh) `brew install xcodegen`, or unpack
  `xcodegen.zip` of the
  [release](https://github.com/yonaskolb/XcodeGen/releases/tag/2.49.1) and
  put its `bin` folder on the `PATH`.
- Optional: IntelliJ IDEA or Android Studio with the Kotlin Multiplatform
  plugin, for editing the Kotlin code.
- Only for Android development on the same Mac: Android Studio with its
  Android SDK (`brew install --cask android-studio`). For iOS alone it is
  not needed: the Android target is skipped without an SDK.
- Not needed: CocoaPods.

## First run in the simulator

```bash
git clone git@github.com:pe1mew/Things-Mapper.git
cd Things-Mapper/app/ios
xcodegen generate
open ThingsMapper.xcodeproj
```

Choose the scheme `ThingsMapper` (Free edition) or `ThingsMapperPaid`
(Paid edition) and an iPhone simulator, then Run. The first build takes
several minutes: Gradle and Kotlin/Native download their toolchains.

## Running on your own iPhone

```bash
cp Configuration/Local.xcconfig.example Configuration/Local.xcconfig
```

Set `DEVELOPMENT_TEAM` in `Local.xcconfig` to your team id; Xcode then
signs automatically. The file is git-ignored — signing data never goes
into the repository. A free Apple ID can sign for your own device within
Xcode's limits. App Groups, TestFlight and the App Store need the Apple
Developer Program (doc 08 I-13).

## Day to day

- After pulling a change to `project.yml`, run `xcodegen generate` again.
  The `.xcodeproj` is generated and never committed.
- Kotlin changes need no extra step: building in Xcode rebuilds
  `ThingsMapperKit`.
- Build one edition at a time: both use the same framework folder.
- Build and test from the command line the way CI does, with a simulator
  that `xcrun simctl list devices available` shows:

  ```bash
  xcodebuild -project ThingsMapper.xcodeproj -scheme ThingsMapper -destination 'platform=iOS Simulator,name=iPhone 17' CODE_SIGNING_ALLOWED=NO test
  ```

- Library tests for iOS run with Gradle from the repository root; see
  [`lib/README.md`](../../lib/README.md).

## Never commit

The generated `ThingsMapper.xcodeproj` and `AppIcon.png`,
`Configuration/Local.xcconfig`,
`DerivedData/`, `xcuserdata/` and provisioning profiles. All of these are
in `.gitignore`. If `git status` shows one of them, fix `.gitignore`
instead of committing it.
