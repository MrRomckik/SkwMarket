# SkwMarket

An app marketplace built for legacy and modern Android devices (supporting **Android 2.2 Froyo / API 8** and above).

The project consists of a lightweight Android client (`app`) and a pure Java core library (`core`). It fetches applications (currently using **F-Droid** and **4PDA** as temporary sources), inspects device hardware, checks app compatibility, resolves the best matching version, and builds an update plan.

---

## Android Application (`app`)

A single-activity interface with four main tabs: **Catalog**, **Updates**, **Chats**, and **Profile**.

- **Catalog:**
  - Search by app name, package name, or description.
  - Filter by category: *All*, *Utilities*, *Games*, *Communication*, *Multimedia*, *System*.
  - App cards with compatibility verdicts (*Compatible*, *Warnings*, *Incompatible*), detailed reasons, and action buttons.
- **App Details:**
  - App description, selected version, APK size, and minimum required Android version.
  - Detailed breakdown of compatibility verdict reasons.
  - User reviews with ratings, status tags (*Works / Works with issues / Crashes / Failed to install*), and author device snapshots.
- **Updates:**
  - Update plan for installed applications.
  - List of skipped newer versions that are incompatible with the current device, along with explanations.
  - One-tap **Update All** action.
- **Chats:**
  - Support chat, group discussions, and direct messages.
- **Profile:**
  - User account card with sign-in and registration options.
  - Real-time device hardware summary collected via `Build`, `ActivityManager`, `StatFs`, and `DisplayMetrics`: manufacturer, model, Android version, API level, CPU ABI, screen density, RAM, and free storage.
  - User role system: *Newbie*, *Member*, *Regular*, *Sponsor*, *Admin*, *Creator*.

The UI is written in pure Java using only native Android system APIs — without AndroidX or third-party UI libraries. It features a dark theme with purple accents and full Russian localization (`strings.xml`).

---

## Core Library (`core`)

A standalone pure Java library (`java-library`) with zero Android dependencies and JUnit 4 JVM tests. Written in Java 6/7 style (without lambdas or streams) to ensure full compatibility with legacy Android runtimes.

### Packages
- `device` — `DeviceProfile` (full hardware profile), `DeviceInfo` (short summary), and `Abi` (known architectures and ABI intersection matching).
- `json` — Custom lightweight JSON parser and writer with canonical key-sorted output.
- `catalog` — `CatalogIndex`, `AppEntry`, `AppVersion`, and `IndexJson` (v1 catalog index schema codec).
- `compat` — `CompatibilityEngine` and compatibility rules producing verdicts and reason lists.
- `resolve` — `VersionResolver` for selecting the optimal app version (`Selection`) and generating update plans (`UpdatePlan`, `UpdateItem`).
- `integrity` — `Sha256`, `SignatureVerifier` (RSA/SHA-256), `IndexVerifier` (detached index signature verification), `ApkInspector`, and `ApkInfo`.
- `crypto` — `Hmac` (SHA-1 & SHA-256 with constant-time comparison) and `Pbkdf2` (HMAC-SHA1, RFC 2898).
- `protocol` — Data models for server communication (`Rank`, `StaffRole`, `WorksResult`, `DeviceSnapshot`, `UserPublic`, `Review`, `Message`, `Chat`) with JSON serialization.
- `util` — `Hex` utilities.

### Compatibility & Resolution Rules
- **Incompatible:** `minSdk` is higher than the device's API level, `maxSdk` is lower than the device's API level, or the app contains native libraries with no ABI matching the device.
- **Warnings:** Low RAM, low OpenGL ES version, insufficient free storage (APK size + 10 MB buffer), unsupported screen density, or existing user crash/issue reports for the exact device model.
- **Version Selection:** Picks the compatible version with the highest `versionCode`. If none are strictly compatible, selects the best version with warnings. Incompatible versions are never selected.

The `core` module is covered by **61 unit tests** validating catalog parsing, JSON serialization, compatibility rules, version resolution, update plans, integrity verification, cryptography, and protocol models.

---

## Project Structure

```text
app/                  Android client application
  src/main/java/com/skwayzi/skwmarket/
    MainActivity.java            Screens, tabs, dialogs
    DeviceProfileCollector.java  Device hardware & OS profile collector
    Ui.java                      View helper utilities
  src/main/res/                Layouts, strings, styles, colors, icons
core/                 Pure Java core library
  src/main/java/com/skwayzi/skwmarket/core/
    device/ catalog/ compat/ resolve/ integrity/ crypto/ protocol/ json/ util/
  src/test/java/...            JUnit 4 unit tests
gradle/               Version catalog and Gradle wrapper
```

---

## Installation

1. Go to the [Releases](https://github.com/MrRomckik/SkwMarket/releases) page.
2. Download the latest `.apk` file under **Assets**.
3. Open it on your Android device (**Android 2.2** or higher required) and allow installation from unknown sources if prompted.

---

## Building from Source

### Requirements
- JDK (Gradle is configured for toolchain 25 and will download it automatically if needed)
- Android SDK

### Commands
Run core unit tests:
```bash
./gradlew :core:test
```

Build debug APK:
```bash
./gradlew :app:assembleDebug
```

Install directly to a connected device or emulator:
```bash
./gradlew :app:installDebug
```

---

## Tech Stack

- **Language:** Java
- **Build System:** Gradle 9.5, Android Gradle Plugin 9.3
- **Android SDK:** `minSdk 8` (Android 2.2), `targetSdk 36`, `compileSdk 37`
- **Testing:** JUnit 4

---

## License

This project is licensed under the [MIT License](LICENSE).

