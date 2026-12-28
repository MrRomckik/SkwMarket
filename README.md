# SkwMarket

**SkwMarket** is a lightweight app marketplace for legacy and modern Android devices (**Android 2.2 Froyo / API 8 and above**). It is built for phones that modern stores have left behind: it inspects the device, checks every app for compatibility, picks the newest version that actually fits, downloads the APK and opens the system installer.

This repository contains the **Legacy Android client** (`app`) and the shared pure-Java core library (`core`). The Classic and Modern clients and the server (API v1) are planned — see [`docs/07-roadmap.md`](docs/07-roadmap.md).

> **Current release: [v1.0](https://github.com/MrRomckik/SkwMarket/releases)** — signed release APK `SkwMarket-v1.0.apk` (~245 KB).

---

## Highlights

- **Three-tab legacy UI** — Home, Downloads and Device; Play Market 4.x inspired, no welcome screen and no unnecessary features.
- **Real app catalogs** — F-Droid, F-Droid Archive and IzzyOnDroid (`index-v1.json`, downloaded gzipped and parsed as a stream to keep memory usage low on old devices).
- **Compatibility engine** — checks Android API level, CPU ABI, RAM, OpenGL ES, screen density and free storage, explains its verdict and selects the right version.
- **Built-in APK downloader** — `.part` downloads, HTTPS with HTTP fallback, SHA-256 verification when the source provides a hash, XAPK support (`base.apk`), then the system installer.
- **Update plan** — lists updates for installed apps, skips incompatible builds and supports one-tap **Update all**.
- **External sources** — VLC (official), Open Camera (F-Droid), AIMP (4PDA login page opens in the browser) and Winamp (APKMirror).
- **Device & About** — full device profile and app info; the author nick opens the GitHub profile.
- **5 locales** — Russian (default), English, Ukrainian, Belarusian and Polish. All UI strings live in resources.
- **Small and self-contained** — pure Java, no AndroidX or third-party runtime libraries; the release APK is ~245 KB.

## What's new in 1.0

- Reworked MVP interface: **Home / Downloads / Device** tabs; removed the welcome screen, guest mode, chats and admin remnants.
- **Device** tab with a hardware/OS summary and an **About** card (SkwMarket Basic, F-Droid / 4PDA, clickable author nick).
- Catalog loading indicator, streamed gzip catalog loading and full localization in 5 languages.
- Built-in APK downloader and external source support, including the 4PDA login page for AIMP.
- New application icon: legacy, round and adaptive mipmaps for all densities.
- First signed release build: R8 code and resource shrinking, APK Signature Scheme v1 + v2, `versionCode 2`, `versionName 1.0`.

> **Upgrading from the `0.1` demo release:** it was signed with a debug key, so uninstall the old version before installing 1.0. Future releases must be signed with the same release key to install as updates.

---

## Android Application (`app`) — Legacy client

A single-activity interface with three bottom tabs: **Home**, **Downloads** and **Device**.

### Home / Catalog

- Catalog built from **F-Droid**, **F-Droid Archive** and **IzzyOnDroid**.
- Search by app name, package name or description.
- Category filter: *All*, *Tools*, *Games*, *Internet*, *Multimedia*, *System*.
- App cards with compatibility verdicts (*Compatible*, *Warnings*, *Incompatible*) and a loading spinner while the catalog is being fetched.

### App Details

- Description, compatibility verdict with detailed reasons, selected version, APK size, minimum Android version and source.
- Reviews section is a placeholder ("Reviews are in development").

### Download & Install

- Built-in APK downloader: downloads to a `.part` file, retries over HTTP when TLS fails on old devices, verifies SHA-256 when available, supports XAPK archives and opens the system installer.
- Per-app external sources:
  - **VLC** — official VideoLAN download;
  - **Open Camera** — F-Droid package page and APK;
  - **AIMP / 4PDA** — opens the 4PDA login page in the browser (a 4PDA account is required for attachments);
  - **Winamp** — APKMirror pages for legacy and modern releases.

### Downloads

- Update plan for installed applications.
- List of skipped newer versions that are incompatible with the current device, with explanations.
- One-tap **Update all**.

### Device

- **This device**: manufacturer, model, Android version, API level, CPU ABI, screen, RAM and free storage.
- **About**: app name and version, sources, and author [MrRomckik](https://github.com/MrRomckik) — tapping the nick opens the GitHub profile.

### Appearance & localization

- Play Market 4.x inspired UI with theme presets matched to the Android version (Android 1.6–2.3, 2.2, 4.4, 6.0+).
- System Roboto / sans-serif font.
- Locales: `ru` (default), `en`, `uk`, `be`, `pl`.

### MVP limitations

- No accounts or authorization, no chats, no admin features.
- Reviews are not implemented yet (placeholder only).
- The server side (API v1) is not implemented yet — see [`docs/04-server-api.md`](docs/04-server-api.md).
- Classic and Modern clients are not implemented yet — see [`docs/07-roadmap.md`](docs/07-roadmap.md).

---

## Core Library (`core`)

A standalone pure Java library (`java-library`) with zero Android dependencies and JUnit 4 JVM tests, compiled to Java 8 bytecode for legacy runtimes.

### Packages

- `device` — `DeviceProfile`, `DeviceInfo` and `Abi` (known architectures and ABI matching).
- `json` — lightweight JSON parser and writer.
- `catalog` — `CatalogIndex`, `AppEntry`, `AppVersion` and `IndexJson` (v1 catalog index codec).
- `compat` — `CompatibilityEngine`, rules, verdicts and reason codes.
- `resolve` — `VersionResolver` for selecting the best version and building update plans (`Selection`, `UpdatePlan`, `UpdateItem`).
- `integrity` — `Sha256`, `SignatureVerifier`, `IndexVerifier`, `ApkInspector` and `ApkInfo`.
- `crypto` — `Hmac` (SHA-1 and SHA-256, constant-time comparison) and `Pbkdf2` (HMAC-SHA1).
- `protocol` — server protocol data models.
- `util` — `Hex` utilities.

### Compatibility & resolution rules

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
  src/test/java/...            JUnit 4 unit tests (61 tests)
docs/                 Specification and roadmap
screenshots/          Development screenshots from earlier iterations
gradle/               Version catalog and Gradle wrapper
```

---

## Installation

1. Open the [Releases](https://github.com/MrRomckik/SkwMarket/releases) page.
2. Download `SkwMarket-v1.0.apk` (or the latest `.apk` under **Assets**).
3. Open the file on an Android device (**Android 2.2** or higher required) and allow installation from unknown sources if prompted.
4. If the `0.1` demo release is installed, uninstall it first — it uses a different (debug) signature.

---

## Building from Source

### Requirements

- JDK 21+ (Android Studio's bundled JBR works; Gradle is configured for daemon toolchain 25 and downloads it automatically if needed)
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

Build a release APK (R8 code/resource shrinking; signed when release signing is configured):

```bash
./gradlew :app:assembleRelease
```

Outputs:

- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release (signed): `app/build/outputs/apk/release/app-release.apk`
- Release (no signing config): `app/build/outputs/apk/release/app-release-unsigned.apk`

### Release signing

Create a keystore (keep it private and backed up) and a `keystore.properties` file in the repository root:

```properties
storeFile=keystore/skwmarket-release.jks
storePassword=your-store-password
keyAlias=skwmarket
keyPassword=your-key-password
```

`keystore.properties`, `keystore/`, `*.jks`, `*.keystore`, `*.apk`, `*.aab`, `local.properties` and IDE/build folders are ignored by git. Signing is applied only when `keystore.properties` exists; otherwise `assembleRelease` builds an unsigned APK.

---

## Tech Stack

- **Language:** Java (app source/target 11, core 8)
- **Build system:** Gradle 9.5, Android Gradle Plugin 9.3.2
- **Android SDK:** `minSdk 8` (Android 2.2), `targetSdk 19` (Android 4.4), `compileSdk 37`
- **Testing:** JUnit 4 (61 core tests)
- **Runtime:** native Android system APIs only — no AndroidX or third-party libraries in the app

---

## Documentation

- [`docs/README.md`](docs/README.md) — specification map
- [`docs/01-product.md`](docs/01-product.md) — product and clients
- [`docs/03-architecture.md`](docs/03-architecture.md) — architecture and core
- [`docs/04-server-api.md`](docs/04-server-api.md) — planned server API v1
- [`docs/06-flows.md`](docs/06-flows.md) — user flows
- [`docs/07-roadmap.md`](docs/07-roadmap.md) — roadmap

---

## License

This project is licensed under the [MIT License](LICENSE).

Author: [MrRomckik](https://github.com/MrRomckik)
