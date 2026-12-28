# SkwMarket

An app marketplace built for legacy and modern Android devices (supporting **Android 2.2 Froyo / API 8** and above).

The repository contains the Legacy Android client (`app`) and a pure Java core library (`core`). The Classic and Modern clients and the server (API v1) are planned — see [`docs/07-roadmap.md`](docs/07-roadmap.md).

---

## Android Application (`app`) — Legacy client (MVP)

A single-activity interface with three bottom tabs: **Home**, **Downloads**, and **Device**.

- **Home / Catalog:**
  - Catalog built from **F-Droid**, **F-Droid Archive**, and **IzzyOnDroid**: `index-v1.json` is downloaded gzipped and parsed as a stream (low memory footprint on old devices).
  - Search by app name, package name, or description.
  - Category filter: *All*, *Tools*, *Games*, *Internet*, *Multimedia*, *System*.
  - App cards with compatibility verdicts (*Compatible*, *Warnings*, *Incompatible*) and a loading spinner while the catalog is being fetched.
- **App Details:**
  - Description, compatibility verdict with detailed reasons, selected version, APK size, minimum Android version, and source.
  - Reviews section is a placeholder ("in development").
- **Download & Install:**
  - Built-in APK downloader: `.part` file, HTTPS with HTTP fallback, SHA-256 verification when the source provides a hash, XAPK support (`base.apk`), then the system installer.
  - External sources: VLC (official), Open Camera (F-Droid), AIMP (4PDA login page opens in the browser), Winamp (APKMirror).
- **Downloads:**
  - Update plan for installed applications, list of skipped newer versions that are incompatible with the current device, and one-tap **Update All**.
- **Device:**
  - "This device" card: manufacturer, model, Android version, API level, CPU ABI, screen, RAM, free storage.
  - "About" card: app name/version, F-Droid, 4PDA, and author [MrRomckik](https://github.com/MrRomckik) (the nick opens the GitHub profile).
- **Appearance:**
  - Play Market 4.x inspired UI with theme presets matched to the Android version.
  - System Roboto / sans-serif font.
- **Locales:** `ru` (default), `en`, `uk`, `be`, `pl` — all UI strings live in resources.

### MVP limitations

- No accounts/authorization, chats, or admin features; no welcome screen.
- Reviews are not implemented yet.
- The server side (API v1) is not implemented yet — see [`docs/04-server-api.md`](docs/04-server-api.md).

---

## Core Library (`core`)

A standalone pure Java library (`java-library`) with zero Android dependencies and JUnit 4 JVM tests, compiled to Java 8 bytecode for legacy runtimes.

### Packages

- `device` — `DeviceProfile`, `DeviceInfo`, and `Abi` (known architectures and ABI matching).
- `json` — Lightweight JSON parser and writer.
- `catalog` — `CatalogIndex`, `AppEntry`, `AppVersion`, and `IndexJson` (v1 catalog index codec).
- `compat` — `CompatibilityEngine`, rules, verdicts, and reason codes.
- `resolve` — `VersionResolver` for selecting the best version and building update plans (`Selection`, `UpdatePlan`, `UpdateItem`).
- `integrity` — `Sha256`, `SignatureVerifier`, `IndexVerifier`, `ApkInspector`, and `ApkInfo`.
- `crypto` — `Hmac` (SHA-1 & SHA-256, constant-time comparison) and `Pbkdf2` (HMAC-SHA1).
- `protocol` — Server protocol data models.
- `util` — `Hex` utilities.

### Compatibility & Resolution Rules

- **Incompatible:** `minSdk` is higher than the device API level, `maxSdk` is lower, or native libraries have no ABI matching the device.
- **Warnings:** low RAM, low OpenGL ES version, insufficient free storage (APK size + 10 MB buffer), unsupported screen density, or known user reports for the exact device model.
- **Version selection:** picks the compatible version with the highest `versionCode`; if none is strictly compatible, picks the best version with warnings. Incompatible versions are never selected.

The `core` module is covered by **61 unit tests**.

---

## Project Structure

```text
app/                  Legacy Android client (Java, minSdk 8, targetSdk 19)
  src/main/java/com/skwayzi/skwmarket/
    MainActivity.java            Screens, tabs, dialogs
    DeviceProfileCollector.java  Device hardware & OS profile collector
    SourceCatalog.java           F-Droid / IzzyOnDroid catalog loading
    ExternalSource.java          External sources (4PDA, APKMirror, vendor sites)
    ApkDownloader.java           Built-in APK downloader
    LegacyHttp.java              HTTPS with legacy TLS/HTTP fallback
    ApkProvider.java             File provider for the system installer
    Ui.java                      View helpers
  src/main/res/                Layouts, 5 locales, themes, icons
core/                 Pure Java core library
  src/main/java/com/skwayzi/skwmarket/core/
    device/ catalog/ compat/ resolve/ integrity/ crypto/ protocol/ json/ util/
  src/test/java/...            JUnit 4 unit tests
docs/                 Specification and roadmap
screenshots/          Development screenshots
gradle/               Version catalog and Gradle wrapper
```

---

## Installation

1. Go to the [Releases](https://github.com/MrRomckik/SkwMarket/releases) page.
2. Download the latest `.apk` file under **Assets**.
3. Open it on your Android device (**Android 2.2** or higher required) and allow installation from unknown sources if prompted.

> **Note:** Release builds are signed with a release key. Future versions must be signed with the same key to install as an update. The key and its passwords are kept out of the repository.

---

## Building from Source

### Requirements

- JDK 21+ (Android Studio's bundled JBR works; Gradle is configured for toolchain 25 and can download it if needed)
- Android SDK with `compileSdk 37` (`local.properties` or `ANDROID_HOME`)

### Commands

Run core unit tests:

```bash
./gradlew :core:test
```

Build a debug APK:

```bash
./gradlew :app:assembleDebug
```

Build a release APK (R8 code/resource shrinking, signed when release signing is configured):

```bash
./gradlew :app:assembleRelease
```

Outputs:

- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release: `app/build/outputs/apk/release/app-release.apk`

### Release signing

Create a keystore (keep it private and backed up) and a `keystore.properties` file in the repository root:

```properties
storeFile=keystore/skwmarket-release.jks
storePassword=your-store-password
keyAlias=skwmarket
keyPassword=your-key-password
```

`keystore.properties`, `keystore/`, `*.jks`, `*.keystore`, `*.apk`, `*.aab`, `local.properties`, and IDE/build folders are ignored by git. Without `keystore.properties`, `assembleRelease` produces an unsigned APK.

---

## Tech Stack

- **Language:** Java (app source/target 11, core 8)
- **Build System:** Gradle 9.5, Android Gradle Plugin 9.3.2
- **Android SDK:** `minSdk 8` (Android 2.2), `targetSdk 19` (Android 4.4), `compileSdk 37`
- **Testing:** JUnit 4
- No AndroidX or third-party libraries in the app runtime (system Android APIs only)

---

## License

This project is licensed under the [MIT License](LICENSE).
