# 03. Архитектура

## Структура репозитория (целевая)

```
SkwMarket/
  core/                     ← общее ядро, чистый Java, JUnit на JVM
  clients/
    classic/                ← Android 1.6 (API 4), Java, framework
    legacy/                 ← Android 2.2–5.1 (API 8–22), Java, framework
    modern/                 ← Android 6.0+, Kotlin, AndroidX
  server/                   ← Kotlin/JVM (Ktor), Telegram-бот
  tools/                    ← сканер APK, генератор и подпись индекса
  docs/                     ← эта спецификация
```

Сейчас в репозитории есть только заготовка Legacy-клиента в `app/` — при
реализации она переезжает в `clients/legacy/` (или остаётся `app/` до переноса).
`DeviceInfo` из неё переезжает в `core/device`.

## Компоненты

```
                 +-------------------+
                 |       core        |  device, catalog, compat,
                 |  (Java, без ОС)   |  resolve, integrity, protocol
                 +---------+---------+
                           |
        +------------------+------------------+
        |                  |                  |
  +-----v-----+      +-----v-----+      +-----v-----+
  |  Classic  |      |  Legacy   |      |  Modern   |   адаптеры платформы:
  | (API 4)   |      | (API 8-22)|      | (API 23+) |   сеть, файлы, установка, UI
  +-----+-----+      +-----+-----+      +-----+-----+
        |                  |                  |
        +-------- HTTP(S) / WebSocket -------+
                           |
                 +---------v---------+
                 |   server (Ktor)   |
                 | API v1 · БД · TG  |
                 +---------+---------+
                           |
                  PostgreSQL · хранилище APK
                  Telegram Bot API

  tools/: APK → метаданные → index.json + подпись → хранилище
```

## Ядро (`core`)

Чистый Java без Android API. Компилируется один раз, подключается во все три
клиента и серверные утилиты. Ограничения языка — как у Classic (Java 6/7):
`ArrayList`, `HashMap`, `java.io`, ручной JSON, никаких лямбд и стримов.

### Пакеты

- `core.device` — `DeviceProfile` (sdkInt, abis по приоритету, manufacturer,
  model, release, densityDpi, screenWidthDp/HeightDp (если есть), ramMb,
  freeStorageMb, glEsVersion), `DeviceInfo` (уцелевший класс: 4 поля —
  manufacturer, model, androidVersion, architecture — остаётся совместимым),
  `Abi` (константы armeabi, armeabi-v7a, mips, x86, arm64-v8a, x86_64).
- `core.catalog` — `AppEntry`, `AppVersion`, `CatalogIndex`, `IndexJson`
  (парсер/сериализатор).
- `core.compat` — `CompatibilityEngine`, `CompatibilityResult`, `Verdict`
  (COMPATIBLE / WARNINGS / INCOMPATIBLE), `Reason` (код + человекочитаемое
  описание), правила.
- `core.resolve` — `VersionResolver` (выбор лучшей версии для профиля),
  `UpdatePlan` (что обновить/установить).
- `core.integrity` — `Sha256`, `SignatureVerifier` (RSA/SHA-256 через
  `java.security`), `IndexVerifier`, `ApkInspector` (интерфейс: метаданные
  архива APK — на устройстве реализуется через `PackageManager`, на сервере —
  через свои средства).
- `core.crypto` — `Pbkdf2` (собственный на `Mac` HmacSHA1/SHA256, т.к. на
  Android 1.6 стандартного PBKDF2 нет), `Hmac`, `SecureRandom`-обёртка.
- `core.protocol` — DTO API v1: `LoginChallenge`, `AuthResult`, `Review`,
  `DeviceSnapshot`, `Chat`, `Message`, `Event`, `UserPublic`, `Role`, `ApiError`.
- `core.api` — интерфейс `Transport` (выполнить запрос/получить поток) и
  `SkwApi` — высокоуровневые методы поверх транспорта. Клиенты дают свою
  реализацию `Transport` (URLConnection / OkHttp).

Ядро не знает про UI, файлы и потоки выполнения; всё это — в клиентах.

### Правила совместимости `CompatibilityEngine`

Проверка `AppVersion` на `DeviceProfile` даёт вердикт и список причин:

| Код | Условие | Вердикт |
|---|---|---|
| `MIN_SDK_TOO_HIGH` | `sdkInt < minSdk` | INCOMPATIBLE |
| `MAX_SDK_TOO_LOW` | `maxSdk != null && sdkInt > maxSdk` | INCOMPATIBLE |
| `NO_MATCHING_ABI` | у версии есть нативный код и ни один ABI не пересекается | INCOMPATIBLE |
| `LOW_RAM` | `ramMb < minRamMb` | WARNINGS |
| `GLES_TOO_LOW` | `glEs < minGlEs` | WARNINGS |
| `LOW_STORAGE` | `freeStorageMb < size*2/1024/1024 + запас` | WARNINGS |
| `DENSITY_MISMATCH` | версия объявила поддерживаемые плотности и текущей нет | WARNINGS |
| `CROWD_PROBLEMS` | по данным отзывов на эту модель с этой версией есть проблемы | WARNINGS |

`targetSdk` на установку не влияет и в вердикт не входит (только
информационно). Проверка детерминирована и покрыта тестами на JVM.

### Выбор версии `VersionResolver`

Для приложения и профиля:
1. отбросить INCOMPATIBLE;
2. среди оставшихся предпочесть COMPATIBLE перед WARNINGS;
3. внутри группы — максимальный `versionCode`;
4. если лучшая версия новее установленной — в план обновления; если новее
   установленной, но несовместима — в план попадает последняя совместимая
   (с пояснением «новее нельзя: требует Android X»).

`UpdatePlan` строится по списку установленных пакетов (`packageName → versionCode`).

## Формат индекса (каталог)

Один JSON-документ, подписанный отдельно (отсоединённая подпись). Схема v1:

```json
{
  "schema": 1,
  "repo": { "id": "main", "name": "SkwMarket", "generatedAt": 1790000000 },
  "apps": [
    {
      "package": "org.example.app",
      "name": "Example",
      "summary": "Краткое описание",
      "category": "tools",
      "license": "GPL-3.0",
      "versions": [
        {
          "versionCode": 12,
          "versionName": "1.2",
          "minSdk": 4,
          "maxSdk": null,
          "nativeCode": true,
          "abis": ["armeabi", "armeabi-v7a"],
          "densities": null,
          "minRamMb": null,
          "minGlEs": null,
          "size": 1234567,
          "apk": "org.example.app_12.apk",
          "sha256": "…",
          "signerSha256": "…",
          "permissions": ["INTERNET", "WRITE_EXTERNAL_STORAGE"],
          "addedAt": 1790000000
        }
      ]
    }
  ]
}
```

- Клиент скачивает `index.json` с `ETag` (304 — не перекачивать), проверяет
  подпись закреплённым ключом репозитория, кэширует и парсит ядром.
- APK лежит по адресу из настроек репозитория: `{base}/apk/{apk}`.
- `index.json.sig` — подпись канонических байтов индекса (RSA-2048/SHA-256).
- Версии с одинаковым `versionCode` запрещены; `sha256` обязателен.
- В будущем возможно несколько репозиториев (URL + свой ключ) — формат это
  допускает.

## Клиенты: адаптеры

Каждый клиент реализует одинаковый набор адаптеров:

- `Transport` — сеть (своя подпись запросов в `core.crypto`).
- `DeviceProfileProvider` — `Build.*` / `PackageManager` / `ActivityManager` →
  `DeviceProfile`.
- `Downloader` — скачивание APK с докачкой (Range), проверка SHA-256.
- `ApkInspector` — метаданные APK и подпись через `PackageManager`.
- `Installer` — запуск установки, обработка «неизвестных источников».
- `InstalledAppsProvider` — список установленных пакетов и версий.
- `Storage` — кэш индекса, настройки, черновики сообщений.
- `Notifier` — уведомления (в Classic — только внутри приложения / статус-бар).

**Classic**: свой загрузчик и установщик; интервал long-poll 25–60 с; тексты
короткие; картинки только маленькие (или без них).
**Legacy**: на API ≥ 9 можно `DownloadManager`; на API 8 — свой загрузчик.
**Modern**: OkHttp, WorkManager, FCM (пуши), WebSocket, `PackageInstaller`,
FileProvider, Material UI.

## Сервер и инструменты

Подробно — в `04-server-api.md`. Инструмент `tools/` — CLI: обходит папку с
APK, читает манифест (`aapt`/`apkanalyzer` или встроенный разбор), считает
SHA-256 и отпечаток сертификата, собирает `index.json`, подписывает, кладёт в
хранилище. Тот же инструмент умеет загрузить релиз на сервер по админскому
ключу.

## Почему так

- Одно ядро = одинаковые правила совместимости и одинаковый протокол на всех
  клиентах; логика тестируется на JVM без эмуляторов.
- Подписанные данные вместо доверия каналу = работает на Android 1.6, где
  нормального TLS уже нет.
- Отзывы как факты совместимости = главная польза для пользователя старых
  устройств.
