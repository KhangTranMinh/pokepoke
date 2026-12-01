# Poke Poke Backend — Tổng quan

> Trạng thái: **đề xuất** (2026-12-01). Backend được code ở **repo riêng** (vd. `pokepoke-backend`). Thư mục này chỉ là **tài liệu thiết kế** (API, storage, auth, deploy) rút ra từ app Android hiện có (dữ liệu nó cần, chỗ nó đang phải làm vòng); khi tạo repo backend thì chép `plan.md`, `api.md`, `deploy.md`, `tasks.md` sang làm tài liệu gốc ở đó.

## Mục tiêu

1. **Wrap PokeAPI**, trả dữ liệu đúng hình dạng client cần:
   - List Pokémon có sẵn `imageUrl` / `thumbnailUrl` / `types` (PokeAPI chỉ trả `name` + `url`, client phải tự dựng URL ảnh).
   - Detail gộp `pokemon` + `pokemon-species` + `evolution-chain` thành **một** response (thay vì 3 request).
   - **Tìm kiếm gần đúng (fuzzy)**: PokeAPI chỉ tìm chính xác theo tên / id.
   - Cache dữ liệu và **ảnh** ở server: client không phụ thuộc PokeAPI / GitHub raw, và PokeAPI không bị gọi lặp (đúng fair-use policy).
2. **Tài khoản**: đăng ký email + mật khẩu (xác thực email bằng OTP), **đăng nhập Google**, **đăng nhập bằng OTP email**, quên mật khẩu, **2FA (TOTP + mã khôi phục)**, quản lý phiên đăng nhập.
3. **Favourite lưu ở server**: đồng bộ giữa các máy, không mất khi cài lại app.
4. **Học deploy** trên VPS tự quản: Linux, SSH, firewall, reverse proxy, HTTPS, systemd, CI/CD, backup, monitoring.

Ngoài phạm vi (giai đoạn đầu): Apple / Facebook login, OTP qua SMS (tốn phí), passkey, push notification từ server, admin UI, nhiều môi trường server.

## Tài liệu

| File | Nội dung |
|---|---|
| [plan.md](plan.md) | Kiến trúc, tech stack, storage (SQLite), cache / sync PokeAPI, auth, quy ước |
| [api.md](api.md) | Hợp đồng REST API (endpoint, JSON, mã lỗi) |
| [deploy.md](deploy.md) | Chọn VPS, lộ trình học deploy, backup |
| [tasks.md](tasks.md) | Task `Bxx` (backend), `Dxx` (deploy) |

## Tóm tắt lựa chọn

| Hạng mục | Chọn | Lý do ngắn |
|---|---|---|
| Ngôn ngữ | **Go** (stdlib `net/http`) | Một file binary, RAM ~20–40 MB, không cần runtime, deploy = copy file + systemd. So sánh với Node.js: [plan.md §2.1](plan.md#21-go-hay-nodejs) |
| Storage | **SQLite** (WAL), driver thuần Go `modernc.org/sqlite` | Không phải chạy DB server, một file, test không cần Docker. Đủ sức cho app cá nhân (hàng nghìn request / giây đọc) |
| Truy vấn | `sqlc` (sinh code Go type-safe từ SQL) + `goose` (migration) | Viết SQL thuần, không ORM |
| Fuzzy search | Trong bộ nhớ (~1.300 tên), khoảng cách Levenshtein / Jaro-Winkler | Dữ liệu nhỏ, không cần engine search |
| Ảnh | File trên disk, Caddy phục vụ tĩnh, header cache dài | Không đi qua process Go |
| Auth | Session token ngẫu nhiên (lưu hash trong DB), Argon2id, Google ID token, OTP email, TOTP | Không JWT / refresh token: đơn giản hơn, thu hồi tức thì |
| Email OTP | SMTP của Gmail (App Password); local in OTP ra log | Không cần domain riêng |
| Reverse proxy | **Caddy** | HTTPS tự động (Let's Encrypt) |
| Tên miền | **Không mua**: subdomain miễn phí DuckDNS (`pokepoke.duckdns.org`) | [deploy.md §1.4](deploy.md#14-không-có-domain-riêng) |
| Backup | **Litestream** → object storage (Cloudflare R2 free) | Sao lưu SQLite liên tục, restore 1 lệnh |
| VPS | Đủ chạy trên **512 MB RAM** → [deploy.md §1](deploy.md#1-chọn-vps) | |

## Client

API dùng chung cho mọi client (Android hiện tại, sau này iOS / web). Tài liệu backend **không** chứa task của client: mỗi client đọc [api.md](api.md) (đặc biệt §8 "Ghi chú cho client") rồi tự lập task tích hợp trong repo của mình.
