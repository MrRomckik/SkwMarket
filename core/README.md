# core

Общее ядро SkwMarket: чистый Java без зависимостей от Android, тесты — JUnit 4 на JVM.
Язык пишется в стиле Java 6/7 (без лямбд, стримов, `java.nio.file`, `java.util.Arrays.copyOf`),
чтобы модуль собирался и работал в Classic-клиенте (Android 1.6).

## Пакеты

| Пакет | Назначение |
|---|---|
| `core.device` | `DeviceInfo` (унаследованный 4-полевой класс), `DeviceProfile` (полный профиль), `Abi` |
| `core.json` | Минимальный JSON-парсер/писатель (`Json`), `JsonException` |
| `core.catalog` | `AppEntry`, `AppVersion`, `CatalogIndex`, `IndexJson` (кодек индекса схемы v1) |
| `core.compat` | `CompatibilityEngine`, `Verdict`, `ReasonCode`, `Reason`, `CompatibilityResult`, `CompatHints` |
| `core.resolve` | `VersionResolver`, `Selection`, `UpdatePlan`, `UpdateItem` |
| `core.integrity` | `Sha256`, `SignatureVerifier`, `IndexVerifier`, `ApkInspector`, `ApkInfo` |
| `core.crypto` | `Hmac`, `Pbkdf2` (HMAC-SHA1, RFC 2898 — для Android 1.6) |
| `core.protocol` | DTO API v1: `Rank`, `StaffRole`, `WorksResult`, `DeviceSnapshot`, `UserPublic`, `Review`, `Message`, `Chat` |
| `core.util` | `Hex` |

## Проверка

```bash
./gradlew :core:test
```
