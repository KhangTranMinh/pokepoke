# Poke Poke Backend — Kế hoạch kỹ thuật

> Trạng thái: **đề xuất**. API: [api.md](api.md). Deploy: [deploy.md](deploy.md). Task: [tasks.md](tasks.md).

## 1. Kiến trúc

```
Client (Android / iOS / web) ──HTTPS──► pokepoke.duckdns.org ──► VPS
                                                        ┌────────────────────────────────────────────┐
                                                        │ Caddy :443                                 │
                                                        │   /images/* → file tĩnh /srv/pokepoke/images │
                                                        │   /*        → 127.0.0.1:8080               │
                                                        │ pokepoke-backend (Go binary, systemd)       │
                                                        │   ├─ REST API /v1                          │
                                                        │   ├─ Job nền: sync PokeAPI, tải ảnh, dọn   │
                                                        │   └─ SQLite /var/lib/pokepoke/pokepoke.db   │
                                                        │ Litestream → Cloudflare R2 (backup)        │
                                                        └────────────────────────────────────────────┘
                                                               │                    │
                                              PokeAPI + GitHub sprites   Gmail SMTP (OTP) · Google certs
```

Nguyên tắc:

1. **Client không gọi PokeAPI trực tiếp**; server là nơi duy nhất nói chuyện với PokeAPI.
2. **Dữ liệu Pokémon là cache** (mất thì sync lại được). **Dữ liệu user** (tài khoản, session, favourite) là dữ liệu thật, phải backup.
3. **Một process, một file DB**. Không Redis, không message queue, không Docker bắt buộc.
4. **Ảnh không đi qua process Go**: Go chỉ ghi file, Caddy phục vụ với header cache dài (client tự cache).
5. Chỉ mở port 22 / 80 / 443. Backend listen `127.0.0.1:8080`.

## 2. Tech stack

| Thành phần | Chọn | Ghi chú |
|---|---|---|
| Ngôn ngữ | Go (bản stable mới nhất lúc làm B01) | Pin trong `go.mod`, ghi vào decisions của repo backend |
| HTTP | `net/http` + `ServeMux` (pattern `GET /v1/pokemon/{id}`) | Middleware tự viết: request id, log, recover, rate limit, auth, giới hạn body |
| JSON | `encoding/json` | |
| Log | `log/slog` JSON ra stdout → journald | |
| SQLite | `modernc.org/sqlite` (thuần Go, không cgo → cross-compile `arm64` dễ) | `journal_mode=WAL`, `busy_timeout=5000`, `foreign_keys=ON`, `synchronous=NORMAL`; 1 connection ghi + pool đọc |
| SQL | `sqlc` sinh code từ `queries/*.sql` | Không ORM |
| Migration | `goose`, file SQL nhúng bằng `embed`, chạy lúc khởi động | Chỉ tiến, không sửa migration đã merge |
| HTTP client | `net/http` + timeout + retry tự viết (3 lần, backoff) | Giới hạn song song bằng channel / `semaphore` |
| Mật khẩu | `golang.org/x/crypto/argon2` (Argon2id, m=19 MiB, t=2, p=1) | Lưu dạng PHC string |
| Google login | `google.golang.org/api/idtoken` (`Validate` ID token) | Kiểm `aud` thuộc `GOOGLE_CLIENT_IDS` |
| TOTP | `github.com/pquerna/otp` | RFC 6238, 6 số, 30 s |
| Mã hóa secret TOTP | AES-256-GCM (`crypto/aes`, `crypto/cipher`) | Key từ env `DATA_KEY` |
| Rate limit | `golang.org/x/time/rate`, bucket trong bộ nhớ theo IP / email | Mất khi restart: chấp nhận được |
| Resize ảnh | `golang.org/x/image/draw` (CatmullRom) | Thumbnail PNG 256 px |
| Email | interface `Mailer`: `LogMailer` (local), `SMTPMailer` (prod: Gmail `smtp.gmail.com:587` + App Password) | Thư viện chuẩn `net/smtp` hoặc `wneessen/go-mail` |
| Config | Biến môi trường (`os.Getenv` + validate lúc khởi động) | |
| Test | `testing`, `net/http/httptest`, SQLite file tạm | Không cần Docker / Testcontainers |
| Lint | `golangci-lint`, `go vet`, `govulncheck` | |

Không dùng framework (Gin / Echo / Fiber): stdlib Go từ 1.22 đã có router theo method + path param, nên đủ dùng và ít phải học thêm.

### 2.1. Go hay Node.js?

| Tiêu chí | Go | Node.js (TypeScript + Fastify / Hono) |
|---|---|---|
| RAM khi chạy | ~20–40 MB | ~60–120 MB |
| Deploy | 1 file binary tĩnh, không cài gì trên VPS | Cài Node runtime + `node_modules`; module native (`argon2`, `better-sqlite3`) phải build đúng kiến trúc CPU (x64 / arm64) |
| Cập nhật / bảo trì | Thư viện chuẩn rất đầy đủ, ít dependency, hiếm khi vỡ khi nâng version | Nhiều dependency, hệ sinh thái thay đổi nhanh, `npm audit` thường xuyên có cảnh báo |
| Concurrency | Goroutine; job nền (sync, tải ảnh) chạy song song tự nhiên trong cùng process | Event loop một luồng; CPU nặng (Argon2, resize ảnh) phải dùng worker thread / module native để không chặn request khác |
| Kiểu dữ liệu | Static, compiler bắt lỗi; không null safety như Kotlin | TypeScript tốt, nhưng chỉ kiểm lúc compile; dữ liệu runtime cần thêm thư viện validate (`zod`) |
| Thư viện auth | Đủ: `x/crypto/argon2`, `pquerna/otp`, `api/idtoken` | Nhiều hơn: `otplib`, `google-auth-library`, cả framework auth (Better Auth, Lucia...) |
| Dùng chung code với web | Không (sinh type từ OpenAPI) | Có thể chia sẻ type với web frontend TypeScript |
| Học từ nền Kotlin | Cú pháp khác, đơn giản, ít khái niệm; phải quen xử lý lỗi `if err != nil` | Quen thuộc hơn (lambda, async / await gần coroutine); bẫy `this`, `any`, cấu hình tool (tsconfig, ESM / CJS) |
| Tài liệu / cộng đồng | Nhiều | Nhiều nhất |

**Chọn Go**: VPS 512 MB, deploy một file binary hợp với bài học "deploy từ nền tảng", ít dependency phải bảo trì. Node.js chỉ đáng chọn hơn nếu sau này viết web frontend bằng TypeScript **và** muốn chia sẻ code với backend. Lý do này yếu, vì client nào cũng có thể sinh type từ `openapi.yaml`.

**Phương án nhẹ hơn nữa đã cân nhắc:** PocketBase (Go + SQLite, có sẵn OAuth2, OTP, MFA). Không chọn vì MFA của nó là "hai phương thức đăng nhập" chứ không phải TOTP authenticator app, phải viết hook để wrap PokeAPI, và ít bài học backend hơn. **Kotlin / Ktor** (phương án cũ) cần JVM ~300 MB RAM, VPS phải ≥ 1 GB.

## 3. Cấu trúc repo backend

```
pokepoke-backend/
  cmd/server/main.go           ← đọc config, mở DB, migrate, dựng dependency, start HTTP + job nền, graceful shutdown
  internal/
    config/                    ← Config struct + Load() từ env
    httpx/                     ← middleware, writeJSON, writeError (api.md §7), parse/validate query
    db/                        ← Open(), migrations/*.sql (embed), queries/*.sql, sqlc output (db/sqlc)
    pokemon/                   ← handler, service, pokeapi client + DTO + mapper, sync jobs, search index
    images/                    ← Store (ghi file nguyên tử, thumbnail), CacheJob
    auth/                      ← handler, service, password, session, otp, google, totp, recovery, mailer
    favourite/                 ← handler, service
    clock/                     ← interface Clock (test được thời gian)
  testdata/pokeapi/*.json      ← JSON mẫu thật của PokeAPI
  deploy/                      ← Caddyfile, systemd unit, litestream.yml, bootstrap.md, smoke.sh
  sqlc.yaml, Makefile, .golangci.yml, .env.example, CLAUDE.md
```

Phân lớp **handler → service → store (sqlc)**. Handler chỉ parse / validate / map lỗi; service chứa nghiệp vụ và nhận interface (store, clock, mailer, pokeapi client) để test bằng fake.

## 4. Storage (SQLite)

```sql
-- 001_pokemon.sql
CREATE TABLE pokemon (
  id           INTEGER PRIMARY KEY,           -- id PokeAPI
  name         TEXT NOT NULL UNIQUE,
  position     INTEGER NOT NULL UNIQUE,       -- thứ tự trong /pokemon của PokeAPI (không sắp theo id: form 10001+ nằm cuối)
  types        TEXT NOT NULL DEFAULT '[]',    -- JSON array key, điền khi có detail
  image_status TEXT NOT NULL DEFAULT 'pending' CHECK (image_status IN ('pending','cached','missing')),
  updated_at   INTEGER NOT NULL               -- epoch millis (toàn bộ thời gian lưu kiểu này)
);
CREATE TABLE pokemon_detail (
  pokemon_id INTEGER PRIMARY KEY REFERENCES pokemon(id) ON DELETE CASCADE,
  payload    TEXT NOT NULL,                   -- JSON đã map sẵn theo api.md §3.2 (không có URL ảnh)
  fetched_at INTEGER NOT NULL
);
CREATE TABLE sync_state (key TEXT PRIMARY KEY, value TEXT NOT NULL, updated_at INTEGER NOT NULL);

-- 002_auth.sql
CREATE TABLE users (
  id                TEXT PRIMARY KEY,         -- UUID v7
  email             TEXT NOT NULL UNIQUE COLLATE NOCASE,  -- đã trim + lowercase
  email_verified_at INTEGER,                  -- NULL = chưa xác thực
  password_hash     TEXT,                     -- NULL = chỉ đăng nhập Google / OTP
  display_name      TEXT NOT NULL,
  totp_secret_enc   BLOB,                     -- AES-GCM; có khi đang setup hoặc đã bật
  totp_enabled_at   INTEGER,                  -- NULL = chưa bật 2FA
  totp_last_step    INTEGER,                  -- chống dùng lại cùng một mã TOTP
  created_at        INTEGER NOT NULL
);
CREATE TABLE user_identities (                -- tài khoản liên kết bên ngoài
  provider   TEXT NOT NULL,                   -- 'google'
  subject    TEXT NOT NULL,                   -- claim `sub` của Google
  user_id    TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  email      TEXT NOT NULL,
  created_at INTEGER NOT NULL,
  PRIMARY KEY (provider, subject)
);
CREATE TABLE sessions (
  id           TEXT PRIMARY KEY,
  user_id      TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  token_hash   BLOB NOT NULL UNIQUE,          -- SHA-256(token), không lưu token gốc
  device_name  TEXT,                          -- từ header X-Device-Name do client gửi
  created_at   INTEGER NOT NULL,
  last_used_at INTEGER NOT NULL,
  expires_at   INTEGER NOT NULL
);
CREATE INDEX sessions_user ON sessions(user_id);
CREATE TABLE otp_codes (
  id          TEXT PRIMARY KEY,
  email       TEXT NOT NULL COLLATE NOCASE,
  purpose     TEXT NOT NULL CHECK (purpose IN ('verify_email','login','reset_password')),
  code_hash   BLOB NOT NULL,                  -- HMAC-SHA256(OTP_KEY, code)
  attempts    INTEGER NOT NULL DEFAULT 0,
  expires_at  INTEGER NOT NULL,
  consumed_at INTEGER,
  created_at  INTEGER NOT NULL
);
CREATE INDEX otp_email_purpose ON otp_codes(email, purpose, created_at);
CREATE TABLE mfa_challenges (                 -- bước 2 của đăng nhập khi đã bật 2FA
  id          TEXT PRIMARY KEY,
  user_id     TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  token_hash  BLOB NOT NULL UNIQUE,
  attempts    INTEGER NOT NULL DEFAULT 0,
  expires_at  INTEGER NOT NULL,
  consumed_at INTEGER
);
CREATE TABLE recovery_codes (
  user_id   TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  code_hash BLOB NOT NULL,                    -- SHA-256 (mã đủ dài ngẫu nhiên, không cần Argon2)
  used_at   INTEGER,
  PRIMARY KEY (user_id, code_hash)
);

-- 003_favourite.sql
CREATE TABLE favourites (
  user_id    TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  pokemon_id INTEGER NOT NULL REFERENCES pokemon(id),
  added_at   INTEGER NOT NULL,
  PRIMARY KEY (user_id, pokemon_id)
);
```

- URL ảnh **không lưu trong DB**, dựng từ `PUBLIC_IMAGE_BASE_URL` khi trả response.
- Ghi DB qua **một** `*sql.DB` có `SetMaxOpenConns(1)` (SQLite chỉ một writer); đọc qua pool riêng. Tránh lỗi `SQLITE_BUSY`.
- Giới hạn của SQLite: chỉ chạy được trên **một máy**. Nếu sau này cần nhiều instance thì chuyển Postgres; schema trên viết SQL chuẩn nên chuyển dễ.

## 5. Cache & đồng bộ PokeAPI

### 5.1. Catalog

- `CatalogSync`: `GET /pokemon?offset=0&limit=100000` (1 request, ~1.300 item) → upsert `pokemon(id, name, position)`. Id tách từ `url` (`.../pokemon/25/` → 25).
- Chạy lúc khởi động nếu bảng rỗng, sau đó mỗi 24 h (goroutine + `time.Ticker`, dừng theo `context` khi shutdown).
- Item biến mất khỏi PokeAPI: không xóa (favourite có thể trỏ tới), đặt `position` âm để ẩn khỏi list.

### 5.2. Detail

- **Read-through**: có trong `pokemon_detail` và chưa quá 30 ngày → trả. Chưa có → gọi `pokemon` → `pokemon-species` → `evolution-chain` (species id lấy từ `pokemon.species.url`, chain id lấy từ `species.evolution_chain.url`) → map → lưu → trả. Quá hạn → trả bản cũ, làm mới ở nền.
- **Chống gọi trùng**: `golang.org/x/sync/singleflight` theo id.
- **Warmup**: sau catalog sync, lấy detail cho mọi id chưa có, tối đa 4 request song song. Lỗi thì bỏ qua và để lần sau. Sau warmup, `pokemon.types` đầy đủ.
- PokeAPI lỗi: có bản cũ → trả bản cũ; không có → `502 upstream_unavailable`.

### 5.3. Ảnh

- Nguồn: `https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/{id}.png`.
- `ImageCacheJob`: tải các ảnh `pending` **theo thứ tự `position`** (trang đầu có ảnh sớm nhất), 2 tải song song. Ghi `artwork/{id}.png` và `thumb/{id}.png` (256 px) vào `IMAGE_DIR`, ghi file tạm rồi `os.Rename`. HTTP 404 → `missing`.
- Response **luôn trỏ về server**, không bao giờ trả URL bên ngoài (client chỉ làm việc với API của mình):
  - `cached` → `{PUBLIC_IMAGE_BASE_URL}/artwork/{id}.png`, `/thumb/{id}.png`.
  - `pending` (chưa tải xong) hoặc `missing` (nguồn không có ảnh) → `{PUBLIC_IMAGE_BASE_URL}/placeholder.png` cho cả `imageUrl` lẫn `thumbnailUrl`. Không trả `null`.
- `placeholder.png` nằm trong repo backend (nhúng bằng `embed`), được ghi vào `IMAGE_DIR` lúc khởi động nếu chưa có.
- Khi ảnh tải xong, URL trong response đổi từ placeholder sang URL thật. Client tải ảnh mới vì URL khác (list có `max-age=300`, nên chậm nhất 5 phút sau sẽ thấy). Ảnh thật và placeholder đều không bao giờ đổi nội dung, nên giữ được header `immutable`.
- Dung lượng ≈ 200–400 MB (artwork) + ~50 MB (thumbnail).
- Caddy phục vụ `/images/*` với `Cache-Control: public, max-age=31536000, immutable`. Local: `SERVE_IMAGES=true` để Go tự phục vụ bằng `http.FileServer`.

## 6. Search (fuzzy, trong bộ nhớ)

- Danh sách `(id, name, position)` giữ trong bộ nhớ (`atomic.Pointer`), dựng lại sau mỗi lần catalog sync. ~1.300 phần tử nên duyệt hết mỗi request vẫn < 1 ms.
- `q` chuẩn hóa: trim, lowercase, chỉ giữ `[a-z0-9-]`, 1..50 ký tự.
- `q` là số → khớp `id` đứng đầu.
- Điểm: khớp chính xác (1.0) > tiền tố (0.9) > chứa chuỗi con (0.8) > Jaro-Winkler ≥ 0.85, hoặc Levenshtein ≤ 2 khi `len(q) ≥ 4`. Bằng điểm thì xếp theo `position`.
- Trả cùng hình dạng item của list (có ảnh và types, lấy từ DB theo danh sách id).

## 7. Auth

### 7.1. Khái niệm

- **Danh tính = email** (không còn username). Một user có thể có mật khẩu, liên kết Google, hoặc cả hai.
- **Session token**: 32 byte ngẫu nhiên (`crypto/rand`), base64url, gửi qua `Authorization: Bearer <token>`. Server lưu SHA-256 của token. Hết hạn sau **60 ngày không dùng** (sliding): mỗi request cập nhật `last_used_at`, ghi tối đa 1 lần / giờ để đỡ ghi DB. Logout / đổi mật khẩu / tắt 2FA thì xóa bản ghi, có hiệu lực ngay. Không dùng JWT nên không cần refresh token.
- **Kết quả đăng nhập** (mọi cách đăng nhập đều trả một trong ba, api.md §4):
  - `authenticated` + `session` (token).
  - `mfa_required` + `mfaToken` (sống 5 phút, tối đa 5 lần nhập sai) khi user đã bật 2FA.
  - Lỗi (vd. `email_not_verified`).

### 7.2. Đăng ký email + mật khẩu

1. `POST /v1/auth/register {email, password, displayName}` → tạo user chưa xác thực, gửi OTP `verify_email` → `202`. Email đã tồn tại thì **vẫn trả 202** (không lộ email đã đăng ký) và gửi email "bạn đã có tài khoản" thay vì OTP.
2. `POST /v1/auth/email/verify {email, code}` → đặt `email_verified_at` → trả kết quả đăng nhập (đăng nhập luôn).
- Mật khẩu 8–128 ký tự, không trim, không bắt buộc loại ký tự (NIST 800-63B). Có thể chặn top 10k mật khẩu phổ biến (file nhúng).

### 7.3. Đăng nhập

- **Mật khẩu** `POST /v1/auth/login {email, password}`: sai email **hoặc** mật khẩu → cùng lỗi `invalid_credentials`. Email không tồn tại vẫn chạy hash giả để thời gian phản hồi như nhau. Chưa xác thực email → `403 email_not_verified` và tự gửi OTP mới (có cooldown).
- **OTP email (không mật khẩu)**: `POST /v1/auth/otp/request {email, purpose: "login"}` → luôn `202`. Nếu email có tài khoản đã xác thực thì gửi mã. `POST /v1/auth/otp/verify {email, purpose: "login", code}` → kết quả đăng nhập.
- **Google**: client dùng SDK Google của nền tảng để lấy **ID token** → `POST /v1/auth/google {idToken}`. Server:
  1. `idtoken.Validate` (kiểm chữ ký, `iss`, `exp`), `aud` phải thuộc `GOOGLE_CLIENT_IDS` (Android và web dùng Web client ID, iOS dùng iOS client ID); yêu cầu `email_verified = true`.
  2. Có `user_identities(google, sub)` → user đó.
  3. Không có, nhưng có user cùng email **đã xác thực** → liên kết identity vào user đó (cả hai phía đều đã xác thực email nên an toàn).
  4. Có user cùng email **chưa xác thực** → user đó chưa chứng minh sở hữu email: xóa `password_hash` của bản chưa xác thực, đánh dấu đã xác thực, rồi liên kết. Tránh trường hợp kẻ xấu đăng ký trước bằng email người khác.
  5. Không có gì → tạo user mới (đã xác thực, không mật khẩu, `display_name` = `name` của Google).
  6. Trả kết quả đăng nhập. **2FA vẫn áp dụng** cho đăng nhập Google.

### 7.4. OTP email (dùng chung cho `verify_email`, `login`, `reset_password`)

- 6 chữ số từ `crypto/rand`, sống **10 phút**, tối đa **5 lần nhập sai** (quá thì mã bị hủy). Mã mới tạo ra thì các mã cũ cùng `purpose` hết hiệu lực.
- Lưu `HMAC-SHA256(OTP_KEY, email|purpose|code)`, so sánh bằng `hmac.Equal`.
- Gửi lại: cooldown 60 s; tối đa 5 mã / giờ / email và 20 / giờ / IP.
- Email gửi bằng 2 ngôn ngữ theo header `Accept-Language` của client (`en`, `vi`; mặc định `en`). Template nằm ở backend.

### 7.5. Quên mật khẩu

`otp/request {purpose: "reset_password"}` → `POST /v1/auth/password/reset {email, code, newPassword}` → đổi hash, **xóa mọi session**, đánh dấu email đã xác thực → trả kết quả đăng nhập (nếu có 2FA thì vẫn `mfa_required`).

### 7.6. 2FA (TOTP)

- **Bật**: `POST /v1/me/2fa/totp/setup` → tạo secret, lưu mã hóa (chưa bật) → trả `secret` + `otpauthUri` (`otpauth://totp/PokePoke:<email>?secret=...&issuer=PokePoke`). Client hiển thị QR / nút mở app authenticator / cho copy secret. `POST /v1/me/2fa/totp/enable {code}` → đúng mã thì đặt `totp_enabled_at`, sinh **10 mã khôi phục** (dạng `xxxx-xxxx`), trả về **một lần duy nhất**, và xóa mọi session khác.
- **Xác minh khi đăng nhập**: `POST /v1/auth/mfa {mfaToken, code}` hoặc `{mfaToken, recoveryCode}`. TOTP chấp nhận lệch ±1 bước (±30 s), từ chối mã có step ≤ `totp_last_step` (chống dùng lại). Mã khôi phục dùng một lần.
- **Tắt**: `DELETE /v1/me/2fa/totp` với `{code}` hoặc `{recoveryCode}` → xóa secret và mã khôi phục.
- **Sinh lại mã khôi phục**: `POST /v1/me/2fa/recovery-codes {code}`.
- Hành động nhạy cảm (đổi mật khẩu, tắt 2FA, xóa tài khoản) yêu cầu xác minh lại: mật khẩu hiện tại, hoặc mã TOTP / OTP email nếu user không có mật khẩu.

### 7.7. Bảo vệ chung

- Rate limit theo IP (lấy từ `CF-Connecting-IP` / `X-Forwarded-For` **chỉ khi** request đến từ Caddy, `TRUSTED_PROXY=true`): `/v1/auth/*` 10 / phút; còn lại 120 / phút. Thêm giới hạn theo email ở login (10 lần sai / 15 phút → `429`).
- Body tối đa 16 KB.
- Log **không bao giờ** ghi mật khẩu, OTP, token, secret TOTP, ID token, header `Authorization`.
- Job dọn dẹp hằng ngày: session / OTP / mfa challenge hết hạn.
- Email gửi khi có sự kiện bảo mật: bật / tắt 2FA, đổi mật khẩu, liên kết Google.

### 7.8. CORS (cho web client sau này)

- `CORS_ALLOWED_ORIGINS` rỗng (mặc định) → không trả header CORS; app native không cần CORS.
- Có giá trị → middleware CORS chỉ cho phép đúng các origin đó, cho phép header `Authorization`, `Content-Type`, `Accept-Language`, `X-Device-Name`.
- Web client cũng dùng `Authorization: Bearer` như mobile. Nếu muốn lưu token bằng cookie `HttpOnly` thay vì JS storage thì đó là thay đổi API, làm sau (thêm `/v2` hoặc endpoint riêng).

## 8. Favourite

- Server là nguồn sự thật; client có thể cache cục bộ để hiển thị offline.
- `PUT /v1/me/favourites/{pokemonId}` / `DELETE ...` là **idempotent**; `PUT` lần hai không đổi `added_at`.
- `GET /v1/me/favourites` trả item đầy đủ (id, tên, ảnh, types, `addedAt`), mới nhất trước.
- Giới hạn 2.000 / user. `pokemonId` không tồn tại → `404 pokemon_not_found`.
- Vì PUT / DELETE idempotent nên client có thể cập nhật lạc quan rồi retry an toàn.

## 9. Quy ước API chung

- Prefix `/v1`. JSON `camelCase`, thời gian ISO-8601 UTC, id user là UUID string.
- Lỗi: `{ "error": { "code": "...", "message": "...", "requestId": "..." } }`. `code` là hợp đồng ổn định để client map sang text đã dịch của mình; `message` chỉ để debug (tiếng Anh), client **không** hiển thị.
- Header `X-Request-Id` ở mọi response, cũng có trong log.
- Phân trang offset / limit, `limit` mặc định 20, tối đa 100.
- `/v1/pokemon*`: `Cache-Control: public, max-age=300` + `ETag`. `/v1/me/*` và `/v1/auth/*`: `no-store`.
- Tài liệu OpenAPI viết tay `openapi.yaml` trong repo backend (nguồn: api.md).

## 10. Cấu hình (biến môi trường)

| Biến | Ví dụ | Bí mật |
|---|---|---|
| `ENV` | `local` / `prod` | |
| `ADDR` | `127.0.0.1:8080` | |
| `DB_PATH` | `/var/lib/pokepoke/pokepoke.db` | |
| `IMAGE_DIR` | `/srv/pokepoke/images` | |
| `PUBLIC_BASE_URL` | `https://pokepoke.duckdns.org` | |
| `PUBLIC_IMAGE_BASE_URL` | `https://pokepoke.duckdns.org/images` | |
| `POKEAPI_BASE_URL` | `https://pokeapi.co/api/v2/` | |
| `SYNC_ENABLED` / `SERVE_IMAGES` / `TRUSTED_PROXY` | `true` / `false` | |
| `GOOGLE_CLIENT_IDS` | `web-xxxx.apps.googleusercontent.com,ios-xxxx...` (phân tách bằng dấu phẩy) | |
| `CORS_ALLOWED_ORIGINS` | rỗng | |
| `DATA_KEY` | 32 byte base64 (mã hóa secret TOTP) | ✅ |
| `OTP_KEY` | 32 byte base64 (HMAC OTP) | ✅ |
| `MAIL_PROVIDER` | `log` / `smtp` | |
| `SMTP_HOST` / `SMTP_PORT` / `SMTP_USER` | `smtp.gmail.com` / `587` / `<gmail>` | |
| `SMTP_PASSWORD` | App Password 16 ký tự của Gmail | ✅ |
| `MAIL_FROM` | `PokePoke <your.name@gmail.com>` (phải trùng tài khoản Gmail) | |

- Local: `.env` (gitignore) + `.env.example`. Prod: `/etc/pokepoke/backend.env` quyền `600`.
- **Mất `DATA_KEY` thì mọi user bật 2FA không đăng nhập được** → backup key riêng, an toàn (password manager), không để chung chỗ với backup DB.

## 11. Testing

| Loại | Cách | Phạm vi |
|---|---|---|
| Unit | `testing`, table-driven | Mapper PokeAPI, chuẩn hóa / chấm điểm search, validate email / mật khẩu, OTP (hết hạn, quá lượt, mã cũ bị hủy), TOTP (lệch bước, chống dùng lại), recovery code, liên kết Google (đủ 5 nhánh §7.3) với `Clock` giả |
| PokeAPI client | `httptest.Server` trả JSON mẫu thật | Retry, timeout, 404 |
| Store | SQLite file tạm (`t.TempDir()`), chạy migration thật | Mọi query sqlc, cascade |
| HTTP | `httptest` + server dựng đủ với fake mailer / fake Google verifier | Mọi endpoint trong api.md: thành công, validate, 401 / 403 / 429 |
| Smoke | `deploy/smoke.sh <base-url>` | Health, list, detail, ảnh |

- Coverage tối thiểu 80% (`go test -cover`), không tính `cmd/`.
- Google verifier là interface (`VerifyIDToken(ctx, token) (Claims, error)`), test dùng fake. Không gọi Google / PokeAPI / email thật trong test.
- Chạy `go test -race ./...`.

## 12. Tài nguyên

| Process | RAM |
|---|---|
| OS + sshd + fail2ban | ~120–150 MB |
| pokepoke-backend (Go) | ~20–60 MB (cache SQLite `cache_size=-16000` ≈ 16 MB) |
| Caddy | ~30 MB |
| Litestream | ~20 MB |
| Swap | 1 GB swapfile phòng đột biến |

→ **VPS 512 MB là đủ**. Build bằng `GOOS=linux GOARCH=amd64|arm64 CGO_ENABLED=0 go build` ở máy / CI, không build trên VPS.
