# Poke Poke Backend — Danh sách task

> `Bxx`, `Dxx` làm ở **repo backend** (chép file này sang). Quy trình đề xuất: mỗi task một branch + đúng 1 commit `Bxx: <tóm tắt>` + PR, chỉ user merge, quyết định ghi vào `docs/decisions.md` của repo backend. Không có task của client: client tự lập task từ [api.md](api.md).
>
> Thứ tự: B01 → B11. D01–D03 làm xen kẽ được ngay sau B02 (deploy sớm bản chỉ có health / list để học). D04 trước B08.
>
> DoD chung của `Bxx`: `go vet ./...`, `golangci-lint run`, `go test -race -cover ./...` xanh, coverage ≥ 80%; API khớp [api.md](api.md); log không chứa secret.

## Giai đoạn 0: Nền tảng

- [ ] **B01: Khung project.** `go.mod` (pin Go), `cmd/server`, `internal/config` (env + validate, thiếu biến bắt buộc thì thoát với thông báo rõ), `internal/httpx` (middleware request id, `slog` JSON, recover, giới hạn body, `writeJSON` / `writeError` theo api.md §7), `/health/live`, graceful shutdown, `Makefile` (`run`, `test`, `lint`, `build-linux`), `.golangci.yml`, `.env.example`, `CLAUDE.md` của repo backend, GitHub Actions `ci.yml`.
  Test: health 200; panic trong handler → 500 `internal_error`, không lộ chi tiết; mọi response có `X-Request-Id`; body quá lớn → 413.
- [ ] **B02: SQLite + migration.** `internal/db` (`Open` với pragma plan.md §4, pool ghi 1 connection + pool đọc), `goose` nhúng, `sqlc.yaml`, migration `001_pokemon.sql`, `/health/ready`.
  Test: migration chạy từ DB rỗng và chạy lại không lỗi; `/health/ready` 503 khi catalog chưa sync, 200 khi đã sync; ghi song song từ nhiều goroutine không gặp `SQLITE_BUSY`.

## Giai đoạn 1: Pokémon

- [ ] **B03: PokeAPI client + mapper.** Timeout, retry, giới hạn song song, User-Agent `pokepoke-backend`. DTO + mapper sang response api.md §3.2. JSON mẫu thật ở `testdata/pokeapi/`.
  Test: map đủ trường (types theo slot, ability hidden, stats, cây tiến hóa nhiều nhánh như Eevee, không tiến hóa, `evolution_details` rỗng); 404; 5xx → retry; timeout.
- [ ] **B04: Catalog sync + list.** `CatalogSync` (plan.md §5.1), job định kỳ có `context`, `GET /v1/pokemon`, `Cache-Control` + `ETag`.
  Test: upsert idempotent, item biến mất bị ẩn, phân trang, `offset >= total`, limit sai → 400, `If-None-Match` → 304.
- [ ] **B05: Detail read-through + warmup.** `GET /v1/pokemon/{id}`, TTL 30 ngày + làm mới nền, `singleflight`, warmup 4 song song, cập nhật `pokemon.types`.
  Test: cache hit không gọi PokeAPI; 10 request song song cùng id chỉ gọi 3 API một lần; PokeAPI lỗi khi có / không có bản cũ (200 / 502); id lạ → 404; warmup bỏ qua id lỗi.
- [ ] **B06: Cache ảnh.** `internal/images` (tải, ghi nguyên tử, thumbnail 256 px), `ImageCacheJob`, `image_status`, URL theo trạng thái (plan.md §5.3), `SERVE_IMAGES`.
  Test: tải OK → `cached` + file đúng kích thước; 404 → `missing` + placeholder; lỗi mạng → vẫn `pending` + placeholder; tải theo thứ tự `position`; mọi URL trong response đều bắt đầu bằng `PUBLIC_IMAGE_BASE_URL`; `placeholder.png` được ghi khi khởi động.
- [ ] **B07: Fuzzy search.** Index trong bộ nhớ, chấm điểm theo plan.md §6, `GET /v1/pokemon/search`.
  Test (bảng): `pikachu` exact đứng đầu, `pika` tiền tố, `pikahcu` / `charzard` / `bulbsaur` gõ sai vẫn ra, `25` theo id, `q` rỗng / quá dài → 400, không khớp → `[]`; index dựng lại sau sync.

## Giai đoạn 2: Tài khoản

- [ ] **B08: Đăng ký, đăng nhập mật khẩu, OTP email, session.** Migration `002_auth.sql`; Argon2id; session token (plan.md §7.1, sliding, ghi `last_used_at` ≤ 1 lần / giờ); middleware auth; `Mailer` (`log` + một provider thật) với template en / vi; `register`, `email/verify`, `login`, `otp/request`, `otp/verify`, `password/reset`, `logout`, `GET/PATCH/DELETE /v1/me`, `PUT /v1/me/password`, `GET/DELETE /v1/me/sessions`; rate limit + IP thật sau proxy; job dọn dẹp.
  Test: validate email / mật khẩu / displayName; email trùng → vẫn 202 + email "đã có tài khoản"; OTP đúng / sai (`attemptsLeft`) / hết hạn / quá 5 lần / mã cũ bị hủy khi có mã mới / cooldown 60 s / giới hạn theo giờ; login sai email và sai mật khẩu trả cùng lỗi; `email_not_verified` tự gửi OTP; reset mật khẩu xóa mọi session; đổi mật khẩu giữ phiên hiện tại; session hết hạn / bị xóa → 401; `reauth` đủ 3 dạng; xóa tài khoản cascade; log không chứa mật khẩu / OTP / token (kiểm bằng handler `slog` ghi vào buffer).
- [ ] **B09: Đăng nhập Google.** Interface `GoogleVerifier` (bản thật dùng `idtoken.Validate`), `POST /v1/auth/google`.
  Test với verifier giả: token sai / `aud` sai / `email_verified=false` → 401; đủ 5 nhánh liên kết ở plan.md §7.3 (identity có sẵn, email đã xác thực, email chưa xác thực → xóa mật khẩu, user mới, 2FA bật → `mfa_required`); email thông báo khi liên kết.
- [ ] **B10: 2FA TOTP.** Mã hóa secret AES-GCM (`DATA_KEY`), `mfa_challenges`, `recovery_codes`, `setup` / `enable` / `DELETE` / `recovery-codes`, `POST /v1/auth/mfa`; mọi luồng đăng nhập trả `mfa_required` khi đã bật.
  Test (`Clock` giả): mã đúng / lệch ±1 bước / lệch 2 bước bị từ chối / dùng lại cùng mã bị từ chối; `mfaToken` hết hạn / quá 5 lần; mã khôi phục dùng một lần, `recoveryCodesLeft` giảm; bật 2FA xóa session khác; setup lại khi đã bật → 409; secret trong DB không phải plaintext.

## Giai đoạn 3: Favourite

- [ ] **B11: Favourite.** Migration `003_favourite.sql`, 3 endpoint (api.md §6), giới hạn 2.000.
  Test: PUT idempotent giữ `addedAt`; DELETE idempotent; thứ tự mới nhất trước; pokemon lạ → 404; user A không thấy dữ liệu user B; xóa user → xóa favourite.

## Giai đoạn 4: Deploy (user làm trên VPS; agent viết file trong `deploy/`)

- [ ] **D01: Chuẩn bị VPS.** `deploy/bootstrap.md` (deploy.md §2.1). DoD (user): SSH key vào user `deploy` được, root / password bị từ chối, `ufw status` chỉ 22/80/443, swap bật.
- [ ] **D02: DuckDNS + Caddy.** `deploy/Caddyfile`, hướng dẫn DuckDNS (deploy.md §1.4). DoD: `https://pokepoke.duckdns.org` cert hợp lệ, HTTP tự chuyển sang HTTPS.
- [ ] **D03: systemd.** `deploy/pokepoke-backend.service`, `deploy/install.md`, `deploy/smoke.sh`. DoD: smoke xanh; `sudo reboot` → tự chạy lại; rollback bằng đổi symlink đã thử.
- [ ] **D04: Gmail SMTP + Google Cloud.** Hướng dẫn App Password, OAuth consent screen, client ID (deploy.md §2.4). DoD: OTP thật tới Gmail / Outlook không vào spam; ID token thật được server chấp nhận.
- [ ] **D05: Litestream.** `deploy/litestream.yml`, service, `deploy/restore.md`. DoD: có replica trên R2; restore thử thành công.
- [ ] **D06: CI/CD.** `deploy.yml` + sudoers tối thiểu (deploy.md §2.6). DoD: user deploy bằng Actions thành công; smoke fail giả lập → tự rollback.
- [ ] **D07: Giám sát.** Uptime monitor, journald limit, script cảnh báo. DoD: tắt backend → nhận cảnh báo ≤ 10 phút.
- [ ] **D08 (tùy chọn): Docker.**
