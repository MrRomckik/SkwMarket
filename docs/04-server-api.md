# 04. Сервер и API v1

## Компоненты сервера (VPS)

- **API-сервис** — Kotlin/JVM, Ktor. Единый API v1 для Classic, Legacy, Modern.
- **PostgreSQL** — пользователи, роли, каталог, отзывы, чаты, сообщения, аудит.
- **Хранилище APK** — папка на диске или MinIO (S3-совместимое), раздача через
  nginx; индекс и файлы неизменяемы, кэшируются.
- **Telegram-бот** — мост чата поддержки (long-polling или webhook).
- **Планировщик** — пересчёт рангов раз в сутки, чистка сессий, обновление
  статистики совместимости.
- **nginx** — TLS-терминация для Modern/HTTPS, отдельный `http`-префикс для
  старых клиентов (только подписанные запросы, см. `05-security.md`).

## Модель данных

```
users(id, nick, password_salt, password_verifier, rank, sponsor_until,
      staff_role, created_at, last_seen_at, banned_until, muted_until,
      recovery_code_hash, settings_json, violations_count)
sessions(id, user_id, token_hash, device_json, created_at, expires_at, last_used_at)
apps(package PK, name, summary, description, category, license, icon_url,
     developer, created_at, status)
app_versions(app_package, version_code, version_name, min_sdk, max_sdk,
             native_code, abis_json, densities_json, min_ram_mb, min_gles,
             size, apk_path, sha256, signer_sha256, permissions_json, added_at)
reviews(id, app_package, version_code, user_id, rating, works, text,
        device_json, created_at, updated_at, status, helpful_count, flag_count)
compat_reports(id, app_package, version_code, user_id, device_model, sdk_int,
               result, created_at)            -- быстрые «запустилось/упало»
chats(id, type[direct|group|support], title, created_at, created_by,
      linked_ticket_id)
chat_members(chat_id, user_id, joined_at, last_read_message_id, role)
messages(id, chat_id, user_id NULL, author_type[user|system|telegram_admin],
         text, created_at, edited_at, deleted_at, meta_json)
support_tickets(id, user_id, chat_id, status[open|pending|closed],
                tg_thread_id, created_at, closed_at)
reports(id, target_type, target_id, reporter_id, reason, status, created_at)
audit_log(id, actor_id, action, target_type, target_id, payload_json, created_at)
app_submissions(id, submitter_id, apk_path, status, reviewer_id, note, created_at)
```

`rank` — `newbie | member | permanent`; `staff_role` — `null | admin | creator`; спонсор — `sponsor_until`.
`device_json` в отзывах и сессиях — снимок профиля устройства.

## Аутентификация (кратко; детали в 05-security.md)

1. `GET /v1/auth/salt?nick=...` → соль и параметры PBKDF2.
2. Клиент считает `master = PBKDF2(password, salt)`.
3. `POST /v1/auth/challenge` → одноразовый `nonce` (живёт 60 с).
4. `POST /v1/auth/login` с `nick`, `nonce`, `proof = HMAC(master, nonce)`.
5. Сервер сверяет с verifier, выдаёт `token` (сессию). Пароль и `master` по сети
   не передаются.
6. Дальше каждый запрос подписывается: `X-Skw-Auth: nick:tokenId:ts:nonce:signature`,
   `signature = HMAC(tokenKey, method + path + sha256(body) + ts + nonce)`.
   Ответ сервера подписывается ключом сервера (проверяется закреплённым ключом).
7. `POST /v1/auth/refresh` продлевает сессию; `POST /v1/auth/logout` закрывает.

Восстановление: при регистрации выдаётся одноразовый `recovery_code`; по нему
можно задать новый пароль (старый `master` при этом заменяется).

## REST API v1

Все ответы — JSON (`core.protocol`). Ошибки: `{"error":{"code":"…","message":"…"}}`.
Лимиты частоты (rate limit) на аккаунт и IP, заголовки `Retry-After`.
Язык серверных текстов (ошибки, системные сообщения) — по `Accept-Language`
или из профиля: `ru`, `en`, `be`, `kk`, `uk`; fallback — `en`, затем `ru`.

### Каталог (без входа)

- `GET /v1/index` — подписанный индекс; `ETag` / `If-None-Match`.
- `GET /v1/index.sig` — подпись индекса.
- `GET /v1/apps/{package}` — карточка + версии + сводка совместимости + последние отзывы.
- `GET /v1/apps/{package}/compat?model=...` — агрегат по модели устройства.
- `GET /apk/{name}` — файл APK (nginx, неизменяемый, поддержка Range).

### Аккаунт

- `POST /v1/auth/register` `{nick, salt?, verifier}` → аккаунт + `recovery_code`.
- `GET  /v1/auth/salt?nick=…`
- `POST /v1/auth/challenge` `{nick}` → `{nonce}`
- `POST /v1/auth/login` `{nick, nonce, proof, device}` → `{token, user, expiresAt}`
- `POST /v1/auth/logout`
- `GET  /v1/me` → профиль, роль, лимиты, счётчики.
- `PATCH /v1/me` — настройки (скрывать устройство и т.п.).
- `POST /v1/me/recovery` `{nick, recovery_code, new_verifier, new_salt}`.

### Отзывы и совместимость

- `GET  /v1/apps/{package}/reviews?version=…&model=…&page=…` — список
  (с плашкой роли автора и снимком устройства).
- `POST /v1/apps/{package}/reviews` `{versionCode, rating, works, text, device}`
  — создать/изменить свой отзыв (один на пользователя и версию).
- `POST /v1/apps/{package}/compat` `{versionCode, works, device}` — быстрая
  отметка совместимости.
- `POST /v1/reviews/{id}/helpful`, `POST /v1/reviews/{id}/flag`.
- `GET  /v1/users/{id}/reviews`.

### Мессенджер

- `GET  /v1/chats` — чаты пользователя с последним сообщением и числом непрочитанных.
- `POST /v1/chats` `{type: direct|group, members:[…], title?}`.
- `GET  /v1/chats/{id}/messages?before=…&limit=…`
- `POST /v1/chats/{id}/messages` `{text, clientMsgId}` — идемпотентность по `clientMsgId`.
- `POST /v1/chats/{id}/read` `{messageId}`.
- `DELETE /v1/messages/{id}` — своё сообщение (или админом — любое).

### Поддержка

- `POST /v1/support/tickets` `{text, device}` — создать обращение (или продолжить
  открытое); сервер создаёт support-чат и отправляет сообщение в Telegram.
- Дальше переписка идёт через тот же API чатов (чат типа `support`).
- `GET  /v1/support/tickets` — свои обращения и их статус.

### События для реального времени

- Modern: `GET /v1/ws` (WebSocket) — события `message.new`, `review.new`,
  `support.reply`, `role.changed`, `update.available`.
- Classic/Legacy: `GET /v1/events?after={eventId}&timeout=25` — long-poll;
  тот же поток событий, сервер держит запрос до 25 с.
- Клиент хранит `lastEventId`; при переподключении догоняет пропущенное.

### Администрирование (роль admin/creator)

- `GET  /v1/admin/reports?status=open` — очередь жалоб.
- `POST /v1/admin/reviews/{id}/status` `{status: published|hidden}`.
- `POST /v1/admin/messages/{id}/delete`.
- `POST /v1/admin/users/{id}/role` `{rank?, sponsorUntil?, staffRole?}` (только
  creator может менять `staffRole`).
- `POST /v1/admin/users/{id}/punish` `{type: warn|mute|ban, until, reason}`.
- `GET  /v1/admin/submissions`, `POST /v1/admin/submissions/{id}/review`.
- `POST /v1/admin/versions` — опубликовать версию (метаданные + загрузка APK).

## Telegram-мост поддержки

- У бота есть чат/топик админов (или несколько через привязку).
- Новое обращение: бот создаёт сообщение (или топик) с ником, ролью, устройством
  и текстом; при следующих сообщениях — дописывает в тот же тред.
- Ответ админа в Telegram (reply в тред) → сервер кладёт сообщение
  `author_type=telegram_admin` в support-чат приложения; пользователь видит его
  в чате поддержки (автор — «Поддержка» и ник админа, если он привязал TG).
- Команды бота: `/reply <текст>` (reply), `/close`, `/ban`, `/mute`, `/who`.
- Привязка TG-аккаунта админа к аккаунту приложения — по коду в профиле.
- Если сессия пользователя офлайн, сообщение просто ждёт в чате (push только для
  Modern через FCM; Classic/Legacy получают при следующем опросе).

## Инструменты (`tools/`)

CLI-команды:
- `index scan <dir> -o index.json` — обойти APK, извлечь метаданные, собрать индекс.
- `index sign index.json -k repo.key` — подпись (RSA-2048/SHA-256).
- `index push --server … --admin-key …` — залить новые APK и индекс.
- `repo keygen` — сгенерировать пару ключей репозитория.

Для каждого APK: `package`, версии, `minSdk`/`maxSdk`, `nativeCode`/ABI, экраны,
разрешения, `sha256` файла, `signerSha256` сертификата подписи. На сервер
попадает только после проверки подписи и антивирусной/ручной модерации (для
предложенных пользователями).
