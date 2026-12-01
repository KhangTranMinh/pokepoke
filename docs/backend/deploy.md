# Poke Poke Backend — Deploy lên VPS

> Mục tiêu kép: chạy backend ổn định **và** học deploy. Lộ trình đi từ thủ công tới tự động. Mỗi bước là một task `Dxx` ở [tasks.md](tasks.md).
>
> Agent chỉ viết script / config / tài liệu và chạy thử ở local. **User** là người SSH vào VPS, tạo secret và chạy deploy prod.

## 1. Chọn VPS

### 1.1. Yêu cầu

- ≤ **$4 / tháng**. Backend Go + SQLite + Caddy dùng < 250 MB RAM, nên **512 MB là đủ**, 1 GB thì thoải mái.
- Datacenter **Singapore**: ping từ VN ~30–50 ms, ổn định hơn nhiều so với EU / US (180–300 ms, chịu ảnh hưởng nặng khi các tuyến cáp quang biển gặp sự cố).
- Ubuntu 24.04 LTS, IPv4 public, có snapshot / reinstall nhanh để làm hỏng rồi làm lại khi học.

### 1.2. So sánh (giá tham khảo tháng 11/2026; giá VPS năm 2026 tăng nhiều, **kiểm tra lại trước khi mua**)

| Nhà cung cấp | Gói | Giá | Singapore | Tài liệu | Nhận xét |
|---|---|---|---|---|---|
| **Vultr** | Cloud Compute Regular 512 MB, IPv4 | ~$3.50 | ✅ (gói rẻ chỉ có ở vài region) | Nhiều | **Đề xuất chính**: phổ biến, giao diện đơn giản, snapshot dễ, 512 MB đủ cho stack Go |
| **Oracle Cloud Always Free** | Ampere A1 (ARM) hoặc AMD micro 1 GB | $0 | ✅ | Rất nhiều | Miễn phí và dư tài nguyên. Nhưng đăng ký hay bị từ chối, A1 ở Singapore thường hết capacity, hạn mức có thể đã bị giảm năm 2026, có rủi ro bị thu hồi VM. Firewall 2 lớp (Security List + iptables) dễ gây nhầm cho người mới |
| **Cherry Servers** | Cloud VPS 1 GB | ~€3 | ✅ | Ít | 1 GB đúng ngân sách |
| DigitalOcean | Droplet 512 MB / 1 GB | $4 / ~$6–7 | ✅ | **Nhiều nhất** | Gói 512 MB đúng $4. Tutorial của DO dùng được cho mọi nhà cung cấp |
| Hetzner | CX / CPX | EU ~€5.5; SG ~$9+ | ✅ | Nhiều | Không còn rẻ sau đợt tăng giá 2026 |
| VPS Việt Nam (Vietnix, AZDIGI, BizFly...) | 1 GB | ~80–120k VND | HN / HCM | Chủ yếu tiếng Việt | Ping trong nước thấp nhất; thường cần KYC, traffic quốc tế (PokeAPI, GitHub, Let's Encrypt, email API) đôi khi chậm |

### 1.3. Đề xuất

1. **Vultr Singapore $3.50 (512 MB)**: rẻ, ổn định, tài liệu nhiều. Nếu region Singapore hết gói $3.50 thì DigitalOcean Singapore $4 cũng được.
2. Muốn **$0** và chịu được rắc rối lúc đăng ký: Oracle Always Free Singapore. Go build `arm64` chỉ cần đổi `GOARCH`.
3. Kiến thức deploy (Ubuntu, SSH, ufw, Caddy, systemd) **không phụ thuộc nhà cung cấp**. Tài liệu tốt nhất: DigitalOcean Community Tutorials, tài liệu chính thức của Caddy, Litestream, Ubuntu Server.

### 1.4. Không có domain riêng

Không mua domain vẫn làm được đủ tính năng. Cần xử lý ba chỗ:

| Cần | Cách làm không cần domain | Đánh đổi |
|---|---|---|
| **HTTPS** (bắt buộc: Android chặn HTTP cleartext mặc định, iOS cũng vậy (ATS), web cần HTTPS để dùng Google Sign-In) | **DuckDNS**: subdomain miễn phí `pokepoke.duckdns.org` trỏ về IP VPS. Caddy tự lấy cert Let's Encrypt bằng HTTP-01 (port 80), giống domain thật | Phụ thuộc dịch vụ miễn phí (thỉnh thoảng DNS chậm / gián đoạn); tên không "đẹp" |
| | Phương án 2: **cert Let's Encrypt cho địa chỉ IP** (GA từ 01/2026, cert chỉ sống ~6 ngày, profile `shortlived`). Caddy tự gia hạn nhưng cần cấu hình thêm (`default_sni`), ít tài liệu | Đổi IP (đổi VPS) thì mọi client phải đổi base URL; tính năng mới, dễ gặp lỗi |
| **Gửi email OTP** | **Gmail SMTP + App Password** (`smtp.gmail.com:587`, STARTTLS). Bật 2-Step Verification cho tài khoản Gmail (nên tạo Gmail riêng cho project) → tạo App Password. Email gửi từ Gmail thật nên Google đã ký DKIM, ít vào spam | Giới hạn ~500 email / ngày; người nhận thấy địa chỉ `@gmail.com`; không dùng cho gửi hàng loạt |
| **Google login** | Không cần domain: server chỉ kiểm ID token. OAuth consent screen để ở chế độ **Testing** (≤ 100 test user, thêm email của mình vào) | Muốn mở cho mọi người (Production) thì Google yêu cầu link trang chủ / privacy policy; có thể host trên GitHub Pages, kiểm tra yêu cầu lúc đó |

**Mất gì so với có domain + Cloudflare:**
- Không có CDN cache ảnh ở edge: ảnh đi thẳng từ VPS (Singapore → VN vẫn nhanh). Client cache ảnh nhờ header `immutable`. Băng thông VPS (500 GB+ / tháng) dư cho app cá nhân.
- IP VPS lộ ra (không có proxy chống DDoS). Chấp nhận được với project học; firewall + rate limit vẫn có.
- Không học được phần DNS record cho email (SPF / DKIM / DMARC). Có thể học sau nếu mua domain: chỉ phải đổi `PUBLIC_BASE_URL`, `MAIL_*`, Caddyfile, không đổi code.

**Không phải bỏ tính năng nào.** Cập nhật IP cho DuckDNS: IP VPS là IP tĩnh nên chỉ cần đặt một lần trên trang DuckDNS, không cần chạy script cập nhật định kỳ.

**Google Cloud**: tạo project → OAuth consent screen (External, Testing) → Web client ID (dùng cho Android và web) + iOS client ID (khi có iOS) → đặt tất cả vào `GOOGLE_CLIENT_IDS`. Client Android còn cần Android client ID theo package + SHA-1 (việc của repo client).

Nếu sau này mua domain: thêm Cloudflare (DNS + proxy + cache ảnh, SSL Full (strict)) và email có domain riêng (Resend / Brevo + SPF / DKIM / DMARC).

## 2. Lộ trình học deploy

| Bước | Task | Học được | Kết quả |
|---|---|---|---|
| 0 | D01 | Tạo VM, SSH key, user thường, firewall, cập nhật tự động, fail2ban, swap | VPS an toàn, chỉ mở 22/80/443 |
| 1 | D02 | DNS (DuckDNS), reverse proxy, HTTPS tự động | `https://pokepoke.duckdns.org` có cert hợp lệ |
| 2 | D03 | systemd, user hệ thống, env file, `journalctl`, deploy bằng `scp` | Backend chạy thật, tự restart, sống sau reboot |
| 3 | D04 | Gửi email qua SMTP, Google Cloud OAuth | OTP gửi tới hộp thư thật, đăng nhập Google chạy |
| 4 | D05 | Backup liên tục SQLite, restore | Mất VPS vẫn khôi phục được dữ liệu user |
| 5 | D06 | GitHub Actions, SSH deploy, release theo thư mục + symlink, rollback | Deploy một nút bấm |
| 6 | D07 | Uptime monitor, log rotation, cảnh báo | Biết khi nào server chết và vì sao |
| (tùy chọn) | D08 | Docker / Compose | So sánh với cách systemd |

### 2.1. D01: chuẩn bị VPS

```sh
# máy local
ssh-keygen -t ed25519 -C "pokepoke-vps"
# VPS (root lần đầu)
adduser deploy && usermod -aG sudo deploy
install -d -m 700 -o deploy -g deploy /home/deploy/.ssh
cp ~/.ssh/authorized_keys /home/deploy/.ssh/ && chown deploy: /home/deploy/.ssh/authorized_keys
# /etc/ssh/sshd_config.d/10-hardening.conf: PermitRootLogin no, PasswordAuthentication no, KbdInteractiveAuthentication no
systemctl restart ssh            # mở phiên SSH thứ 2 để thử TRƯỚC khi đóng phiên cũ
apt update && apt full-upgrade -y && apt install -y ufw fail2ban unattended-upgrades sqlite3
ufw default deny incoming && ufw allow OpenSSH && ufw allow 80,443/tcp && ufw enable
fallocate -l 1G /swapfile && chmod 600 /swapfile && mkswap /swapfile && swapon /swapfile
echo '/swapfile none swap sw 0 0' >> /etc/fstab && echo 'vm.swappiness=10' > /etc/sysctl.d/99-swap.conf
timedatectl set-timezone UTC
```

### 2.2. D02: Caddy + HTTPS

```caddyfile
{$HOST} {                       # vd. pokepoke.duckdns.org
    encode zstd gzip
    handle_path /images/* {
        root * /srv/pokepoke/images
        header Cache-Control "public, max-age=31536000, immutable"
        file_server
    }
    handle {
        reverse_proxy 127.0.0.1:8080
    }
    log {
        output file /var/log/caddy/access.log { roll_size 10MiB roll_keep 5 }
        format json
    }
}
```

Kiểm tra: `curl -I https://pokepoke.duckdns.org`; xem log `journalctl -u caddy`.
Lưu ý: log access của Caddy không ghi body. Kiểm tra lại để chắc **không** ghi header `Authorization`: Caddy mặc định đã che header này, nhưng vẫn phải xác nhận.

### 2.3. D03: systemd

Thư mục:

```
/opt/pokepoke/releases/<git-sha>/pokepoke-backend   ← mỗi bản một thư mục
/opt/pokepoke/current -> releases/<git-sha>          ← symlink; rollback = đổi symlink
/var/lib/pokepoke/pokepoke.db                        ← SQLite (owner: pokepoke)
/srv/pokepoke/images/                                ← ảnh (owner: pokepoke, Caddy đọc được)
/etc/pokepoke/backend.env                            ← secret, chmod 600
```

`deploy/pokepoke-backend.service`:

```ini
[Unit]
Description=Poke Poke backend
After=network-online.target
Wants=network-online.target

[Service]
User=pokepoke
Group=pokepoke
EnvironmentFile=/etc/pokepoke/backend.env
ExecStart=/opt/pokepoke/current/pokepoke-backend
Restart=on-failure
RestartSec=3
NoNewPrivileges=true
ProtectSystem=strict
ProtectHome=true
PrivateTmp=true
ReadWritePaths=/var/lib/pokepoke /srv/pokepoke/images
MemoryMax=200M

[Install]
WantedBy=multi-user.target
```

Deploy tay:

```sh
GOOS=linux GOARCH=amd64 CGO_ENABLED=0 go build -trimpath -ldflags "-s -w -X main.version=$(git rev-parse --short HEAD)" -o dist/pokepoke-backend ./cmd/server
scp dist/pokepoke-backend deploy@vps:/tmp/
# trên VPS
sudo install -D -m 755 /tmp/pokepoke-backend /opt/pokepoke/releases/<sha>/pokepoke-backend
sudo ln -sfn /opt/pokepoke/releases/<sha> /opt/pokepoke/current && sudo systemctl restart pokepoke-backend
./smoke.sh https://pokepoke.duckdns.org
```

Học thêm: `systemctl status`, `journalctl -u pokepoke-backend -f`, `ss -tlnp`, `htop`, `free -h`, `sqlite3 /var/lib/pokepoke/pokepoke.db '.tables'`.

Backend cần graceful shutdown: bắt `SIGTERM`, ngừng nhận request, chờ request đang chạy (≤ 10 s), dừng job nền, đóng DB. Restart như vậy chỉ gián đoạn ~1 s. Chấp nhận được cho project cá nhân.

### 2.4. D04: email + Google

- Tạo Gmail riêng cho project → bật 2-Step Verification → tạo App Password → điền `SMTP_*` (§1.4). Gửi thử tới vài hộp thư (Gmail, Outlook), kiểm tra không vào spam.
- Kiểm tra VPS gửi được ra port 587: `nc -vz smtp.gmail.com 587` (một số nhà cung cấp chặn port 25, còn 587 thường mở).
- Google Cloud Console theo §1.4, điền `GOOGLE_CLIENT_IDS`. Kiểm tra bằng một ID token thật (lấy từ client đang phát triển hoặc OAuth Playground).

### 2.5. D05: backup bằng Litestream

- Litestream chạy như service riêng, đọc WAL và đẩy liên tục lên Cloudflare R2 (10 GB free) qua API S3. Mất tối đa vài giây dữ liệu nếu VPS chết.
- `deploy/litestream.yml`: `dbs: - path: /var/lib/pokepoke/pokepoke.db; replicas: - type: s3, bucket, endpoint R2, retention 168h`. Credential R2 để trong env file riêng của Litestream (600).
- **Diễn tập restore**: `litestream restore -o /tmp/restore.db s3://...` → chạy backend local trỏ vào file đó → đăng nhập + xem favourite. Ghi các bước vào `deploy/restore.md`.
- Ảnh không cần backup (tải lại được). `DATA_KEY` / `OTP_KEY` lưu riêng trong password manager: mất `DATA_KEY` thì không giải mã được secret 2FA.

### 2.6. D06: CI/CD (GitHub Actions ở repo backend)

- `ci.yml` (PR + push `main`): `go vet`, `golangci-lint`, `go test -race -cover ./...`, `govulncheck`, `sqlc diff` (code sinh ra khớp với SQL).
- `deploy.yml` (chạy tay `workflow_dispatch`, hoặc khi user push tag `v*`): build binary → `scp` lên `/opt/pokepoke/releases/<sha>/` → đổi symlink → `systemctl restart` → `smoke.sh`. Smoke fail thì tự đổi symlink về bản trước và restart.
- Secret trong GitHub Environment `prod` (required reviewer = user): `SSH_PRIVATE_KEY` (key riêng cho CI), `SSH_HOST`, `SSH_KNOWN_HOSTS`.
- User `deploy` trên VPS chỉ được `sudo` đúng các lệnh cần thiết (`/etc/sudoers.d/pokepoke-deploy`: `systemctl restart pokepoke-backend`, `ln`, `install` vào `/opt/pokepoke`). Học nguyên tắc quyền tối thiểu.
- Migration chạy khi khởi động. Chỉ viết migration **tương thích ngược** (thêm cột nullable trước, xóa ở bản sau) để rollback binary không vỡ DB.

### 2.7. D07: giám sát

- Uptime: UptimeRobot / Better Stack (free) ping `/health/ready` 5 phút / lần, báo qua email / Telegram.
- journald `SystemMaxUse=200M`. Log có `requestId` để tra lỗi khi client báo.
- Script cron: disk > 80%, swap dùng > 50%, cert sắp hết hạn → gửi Telegram bot.

### 2.8. D08 (tùy chọn): Docker

Học Docker bằng cách đóng gói cùng stack (image `scratch` / `distroless` chỉ chứa binary Go, ~15 MB) + Compose có Caddy. So sánh RAM / độ phức tạp với systemd, rồi chọn giữ cách nào. Ghi lại lựa chọn vào decisions.

## 3. Checklist bảo mật

- [ ] SSH chỉ bằng key, không cho root login, fail2ban bật.
- [ ] Chỉ mở 22 / 80 / 443 (`ss -tlnp`: backend chỉ listen `127.0.0.1`).
- [ ] `unattended-upgrades` bật.
- [ ] Secret chỉ ở `/etc/pokepoke/*.env` (600) / GitHub Environment secrets / password manager. Không commit, không ghi log.
- [ ] Backend chạy bằng user `pokepoke` không có shell, systemd sandbox (`ProtectSystem=strict`...).
- [ ] HTTPS hợp lệ (DuckDNS + Let's Encrypt); bật HSTS sau khi chắc chắn HTTPS ổn.
- [ ] App Password Gmail chỉ nằm trong env file; Gmail của project bật 2-Step Verification.
- [ ] Litestream chạy và **đã thử restore**.
