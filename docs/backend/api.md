# Poke Poke Backend — REST API v1

> Hợp đồng giữa backend và mọi client (Android, iOS, web). Quy ước chung: [plan.md §9](plan.md#9-quy-ước-api-chung). Base URL prod: `https://pokepoke.duckdns.org/` (deploy.md §1.4); local: `http://localhost:8080/`.
>
> Header client gửi kèm mọi request: `Accept-Language: en|vi` (ngôn ngữ email OTP), `X-Device-Name: Pixel 9` (hiển thị ở danh sách phiên), `Authorization: Bearer <sessionToken>` (khi đã đăng nhập).

## 1. Tổng hợp endpoint

| Method | Path | Auth | Mô tả |
|---|---|---|---|
| GET | `/health/live` · `/health/ready` | – | Sống · sẵn sàng (DB OK + catalog đã sync) |
| GET | `/v1/pokemon?offset&limit` | – | Danh sách có ảnh |
| GET | `/v1/pokemon/{id}` | – | Detail gộp |
| GET | `/v1/pokemon/search?q&limit` | – | Tìm gần đúng |
| POST | `/v1/auth/register` | – | Đăng ký email + mật khẩu (gửi OTP xác thực) |
| POST | `/v1/auth/email/verify` | – | Xác thực email bằng OTP → đăng nhập |
| POST | `/v1/auth/login` | – | Email + mật khẩu |
| POST | `/v1/auth/otp/request` | – | Gửi OTP (`verify_email` / `login` / `reset_password`) |
| POST | `/v1/auth/otp/verify` | – | Đăng nhập bằng OTP (`login`) |
| POST | `/v1/auth/google` | – | Đăng nhập Google (ID token) |
| POST | `/v1/auth/mfa` | – | Bước 2: mã TOTP / mã khôi phục |
| POST | `/v1/auth/password/reset` | – | Đặt lại mật khẩu bằng OTP |
| POST | `/v1/auth/logout` | Bearer | Xóa phiên hiện tại |
| GET · PATCH · DELETE | `/v1/me` | Bearer | Xem · sửa `displayName` · xóa tài khoản |
| PUT | `/v1/me/password` | Bearer | Đổi / đặt mật khẩu |
| GET · DELETE | `/v1/me/sessions`, `/v1/me/sessions/{id}` | Bearer | Phiên đăng nhập |
| POST | `/v1/me/2fa/totp/setup` · `/v1/me/2fa/totp/enable` | Bearer | Bật 2FA |
| DELETE | `/v1/me/2fa/totp` | Bearer | Tắt 2FA |
| POST | `/v1/me/2fa/recovery-codes` | Bearer | Sinh lại mã khôi phục |
| GET | `/v1/me/favourites` | Bearer | Danh sách favourite |
| PUT · DELETE | `/v1/me/favourites/{pokemonId}` | Bearer | Thêm · xóa (idempotent) |
| GET | `/images/artwork/{id}.png`, `/images/thumb/{id}.png` | – | Ảnh tĩnh (Caddy) |

Đọc dữ liệu Pokémon **không cần đăng nhập** (người chưa đăng nhập vẫn xem được list / detail / search).

## 2. Model dùng chung

```jsonc
// PokemonItem: list, search, favourite, cây tiến hóa
{ "id": 25, "name": "pikachu", "imageUrl": "https://api.example.com/images/artwork/25.png",
  "thumbnailUrl": "https://api.example.com/images/thumb/25.png", "types": ["electric"] }   // types [] nếu chưa warmup

// User
{ "id": "0190d0f2-...", "email": "ash@example.com", "emailVerified": true, "displayName": "Ash",
  "hasPassword": true, "linkedProviders": ["google"], "twoFactorEnabled": false, "createdAt": "2026-12-01T08:00:00Z" }

// LoginResult: mọi endpoint đăng nhập trả một trong hai dạng (HTTP 200)
{ "status": "authenticated", "session": { "token": "q8V...", "expiresAt": "2027-01-30T08:00:00Z" }, "user": { /* User */ } }
{ "status": "mfa_required", "mfaToken": "Zk1...", "mfaExpiresAt": "2026-12-01T08:05:00Z", "methods": ["totp", "recovery_code"] }
```

`session.expiresAt` là hạn hiện tại; hạn tự gia hạn khi client còn dùng (sliding 60 ngày, plan.md §7.1).

## 3. Pokémon

### 3.1. `GET /v1/pokemon?offset=0&limit=20`

`offset` ≥ 0, `limit` 1..100 (mặc định 20); sai → `400 invalid_parameter`.

```json
{ "offset": 0, "limit": 20, "total": 1302,
  "items": [ { "id": 1, "name": "bulbasaur", "imageUrl": "...", "thumbnailUrl": "...", "types": ["grass", "poison"] } ] }
```

Sắp theo thứ tự PokeAPI (vị trí của item = `offset + index`, ổn định giữa các trang). `offset >= total` → `items: []`.

### 3.2. `GET /v1/pokemon/{id}`

```json
{
  "id": 1, "name": "bulbasaur", "imageUrl": "...", "thumbnailUrl": "...",
  "heightDecimeters": 7, "weightHectograms": 69, "baseExperience": 64,
  "types": ["grass", "poison"],
  "abilities": [ { "name": "overgrow", "isHidden": false }, { "name": "chlorophyll", "isHidden": true } ],
  "stats": [ { "name": "hp", "baseValue": 45 }, { "name": "attack", "baseValue": 49 } ],
  "evolutionChain": {
    "pokemon": { "id": 1, "name": "bulbasaur", "imageUrl": "...", "thumbnailUrl": "...", "types": ["grass", "poison"] },
    "condition": null,
    "evolvesTo": [ {
      "pokemon": { "id": 2, "name": "ivysaur", "imageUrl": "...", "thumbnailUrl": "...", "types": ["grass", "poison"] },
      "condition": { "trigger": "level-up", "minLevel": 16, "item": null },
      "evolvesTo": []
    } ]
  },
  "fetchedAt": "2026-12-01T08:00:00Z"
}
```

- `types`, `stats[].name`, `abilities[].name`, `condition.trigger`, `condition.item` là **key PokeAPI** (vd. `special-attack`, `level-up`, `use-item`, `trade`); client tự dịch / định dạng. Key lạ → client hiển thị dạng "khác". `condition` = `evolution_details[0]` của PokeAPI; `null` ở gốc chuỗi.
- Lỗi: `400 invalid_parameter` (id không phải số nguyên dương), `404 pokemon_not_found`, `502 upstream_unavailable`.

### 3.3. `GET /v1/pokemon/search?q=pikahcu&limit=20`

`q` sau chuẩn hóa 1..50 ký tự, `limit` 1..50.

```json
{ "query": "pikahcu", "items": [ { "id": 25, "name": "pikachu", "...": "..." } ] }
```

Không có kết quả → `items: []` (không phải 404). Cách xếp hạng: plan.md §6.

## 4. Auth

### 4.1. `POST /v1/auth/register`

```json
{ "email": "ash@example.com", "password": "pikachu-123", "displayName": "Ash" }
```

→ `202 { "otpExpiresAt": "...", "resendAvailableAt": "..." }`. Email đã có cũng trả 202 (plan.md §7.2).
Lỗi: `400 invalid_email` / `invalid_password` / `invalid_display_name`, `429 rate_limited`.

### 4.2. `POST /v1/auth/email/verify`

`{ "email", "code": "483920" }` → `200 LoginResult`. Lỗi: `400 invalid_otp` (sai, kèm `"attemptsLeft"` trong `error`), `400 otp_expired` (hết hạn / hết lượt / đã dùng).

### 4.3. `POST /v1/auth/login`

`{ "email", "password" }` → `200 LoginResult`.
Lỗi: `401 invalid_credentials`, `403 email_not_verified` (đã tự gửi OTP mới; client chuyển sang bước nhập OTP `verify_email`), `429 rate_limited`.

### 4.4. `POST /v1/auth/otp/request`

`{ "email", "purpose": "verify_email" | "login" | "reset_password" }` → luôn `202 { "otpExpiresAt", "resendAvailableAt" }` (không lộ email có tồn tại).
Lỗi: `429 otp_cooldown` (kèm `Retry-After`), `429 rate_limited`.

### 4.5. `POST /v1/auth/otp/verify`

`{ "email", "purpose": "login", "code" }` → `200 LoginResult`. Lỗi: `invalid_otp`, `otp_expired`.

### 4.6. `POST /v1/auth/google`

`{ "idToken": "eyJ..." }` → `200 LoginResult` (user mới được tạo nếu chưa có, plan.md §7.3).
Lỗi: `401 invalid_google_token` (chữ ký / `aud` / hết hạn / `email_verified = false`).

### 4.7. `POST /v1/auth/mfa`

`{ "mfaToken", "code": "123456" }` hoặc `{ "mfaToken", "recoveryCode": "k3f9-2mxq" }` → `200 LoginResult` (`authenticated`, kèm `"recoveryCodesLeft"` khi dùng mã khôi phục).
Lỗi: `400 invalid_mfa_code` (kèm `attemptsLeft`), `401 mfa_token_invalid` (hết hạn / hết lượt → đăng nhập lại từ đầu).

### 4.8. `POST /v1/auth/password/reset`

`{ "email", "code", "newPassword" }` → `200 LoginResult`. Mọi session cũ bị xóa.
Lỗi: `invalid_otp`, `otp_expired`, `invalid_password`.

### 4.9. `POST /v1/auth/logout`

→ `204`. Token không hợp lệ cũng trả `204`.

## 5. Tài khoản (`/v1/me`)

Mọi endpoint: thiếu / sai / hết hạn token → `401 unauthorized` + `WWW-Authenticate: Bearer`.

**Xác minh lại** (`reauth`) dùng cho các thao tác nhạy cảm, một trong các dạng:

```json
{ "password": "..." }  |  { "totpCode": "123456" }  |  { "emailOtp": "483920" }
```

Dạng `emailOtp` dành cho user không có mật khẩu: client gọi `otp/request` với `purpose: "login"` trước. Sai → `403 reauth_failed`.

| Endpoint | Body | Kết quả |
|---|---|---|
| `GET /v1/me` | – | `200 User` |
| `PATCH /v1/me` | `{ "displayName" }` | `200 User` |
| `DELETE /v1/me` | `{ "reauth": {...} }` | `204`, xóa user + session + favourite |
| `PUT /v1/me/password` | `{ "newPassword", "reauth": {...} }` | `204`, xóa mọi session **khác** phiên hiện tại. User chưa có mật khẩu (chỉ Google) dùng `reauth.emailOtp` |
| `GET /v1/me/sessions` | – | `200 { "items": [ { "id", "deviceName", "createdAt", "lastUsedAt", "current": true } ] }` |
| `DELETE /v1/me/sessions/{id}` | – | `204` (xóa phiên hiện tại = logout) |
| `POST /v1/me/2fa/totp/setup` | `{ "reauth": {...} }` | `200 { "secret": "JBSWY3DP...", "otpauthUri": "otpauth://totp/..." }`. Đã bật → `409 two_factor_already_enabled` |
| `POST /v1/me/2fa/totp/enable` | `{ "code" }` | `200 { "recoveryCodes": ["k3f9-2mxq", ... 10 mã] }`, chỉ trả một lần. Sai mã → `400 invalid_mfa_code`; chưa setup → `409 two_factor_not_set_up` |
| `DELETE /v1/me/2fa/totp` | `{ "code" }` hoặc `{ "recoveryCode" }` | `204` |
| `POST /v1/me/2fa/recovery-codes` | `{ "code" }` | `200 { "recoveryCodes": [...] }`, mã cũ hết hiệu lực |

## 6. Favourite

- `GET /v1/me/favourites` → `200 { "items": [ { "pokemon": { /* PokemonItem */ }, "addedAt": "..." } ] }`, mới nhất trước, không phân trang.
- `PUT /v1/me/favourites/{pokemonId}` → `204` (có rồi vẫn `204`, giữ `addedAt`). Lỗi: `404 pokemon_not_found`, `409 favourite_limit_reached`.
- `DELETE /v1/me/favourites/{pokemonId}` → `204` (không có vẫn `204`).

## 7. Lỗi

```json
{ "error": { "code": "invalid_otp", "message": "OTP is incorrect", "requestId": "7f3a...", "attemptsLeft": 3 } }
```

| HTTP | `code` |
|---|---|
| 400 | `invalid_parameter`, `invalid_body`, `invalid_email`, `invalid_password`, `invalid_display_name`, `invalid_otp`, `otp_expired`, `invalid_mfa_code` |
| 401 | `unauthorized`, `invalid_credentials`, `invalid_google_token`, `mfa_token_invalid` |
| 403 | `email_not_verified`, `reauth_failed` |
| 404 | `pokemon_not_found`, `not_found` |
| 409 | `favourite_limit_reached`, `two_factor_already_enabled`, `two_factor_not_set_up` |
| 413 | `payload_too_large` |
| 429 | `rate_limited`, `otp_cooldown` (kèm `Retry-After`) |
| 500 | `internal_error` (không lộ chi tiết) |
| 502 | `upstream_unavailable` |
| 503 | `not_ready` |

Field phụ tùy lỗi: `attemptsLeft` (`invalid_otp`, `invalid_mfa_code`), `fields` (`invalid_body`: danh sách field sai).

## 8. Ghi chú cho client

- **Session**: lưu `session.token` ở nơi lưu trữ an toàn của nền tảng (Android Keystore / EncryptedStorage, iOS Keychain; web: bộ nhớ hoặc storage của trình duyệt, xem plan.md §7.8). Gặp `401 unauthorized` ở bất kỳ endpoint nào → xóa session cục bộ, coi như đã đăng xuất. Không có refresh token.
- **Đăng nhập nhiều bước**: mọi endpoint trả `LoginResult` phải xử lý cả `authenticated` lẫn `mfa_required` (→ màn nhập mã TOTP / mã khôi phục → `POST /v1/auth/mfa`).
- **Luồng màn hình tối thiểu**: chọn cách đăng nhập (Google / email + mật khẩu / mã qua email) → đăng ký → nhập OTP (đếm ngược theo `resendAvailableAt`) → nhập mã 2FA; quên mật khẩu; phần Bảo mật (bật / tắt 2FA, mã khôi phục, phiên đăng nhập, đổi mật khẩu, xóa tài khoản).
- **Google**: lấy ID token bằng SDK của nền tảng (Android: Credential Manager + Sign in with Google, dùng **Web client ID**; iOS: Google Sign-In SDK với iOS client ID; web: Google Identity Services với Web client ID). Client ID nào dùng thì phải có trong `GOOGLE_CLIENT_IDS` của server. Android còn phải đăng ký Android client ID (package + SHA-1) cho mỗi package name / keystore.
- **2FA setup**: hiển thị QR từ `otpauthUri`, nút mở app authenticator (mở thẳng URI `otpauth://`), cho copy `secret`. Mã khôi phục chỉ trả một lần, nên bắt người dùng xác nhận đã lưu.
- **Lỗi**: hiển thị theo `error.code` (bảng §7) bằng text đã dịch của client; không hiển thị `error.message`. `attemptsLeft` dùng để báo số lần còn lại.
- **Ảnh**: URL tuyệt đối, luôn thuộc server này, có thể cache lâu (nội dung ở một URL không bao giờ đổi). Dùng `thumbnailUrl` cho list, `imageUrl` cho detail. Ảnh chưa sẵn sàng thì URL là `/images/placeholder.png`; khi có ảnh thật, URL đổi theo, nên client không cần xử lý gì thêm.
- **Favourite**: PUT / DELETE idempotent, nên có thể cập nhật UI lạc quan rồi gọi API; lỗi thì hoàn tác.
