# Triển khai GeoGuard AI lên server

Hướng dẫn đưa toàn bộ hệ thống (database, backend, frontend, nginx) lên một máy chủ Linux bằng Docker Compose. Dùng được cho Oracle Cloud Always Free (ARM), AWS EC2 hay bất kỳ VPS Ubuntu nào.

```
Trình duyệt ──► nginx :80 ──► /api/*  ──► backend :8080 ──► PostgreSQL
                         └──► còn lại ──► frontend :3000
```

Chỉ nginx mở cổng ra ngoài. Backend, frontend, database nằm trong mạng nội bộ của Docker.

## 0. Cần chuẩn bị

| Thứ | Ghi chú |
|---|---|
| Máy chủ Ubuntu 22.04 hoặc 24.04 | Tối thiểu 2GB RAM. Máy 1GB vẫn chạy được nhưng phải thêm swap (bước 3). Chip ARM hay x86 đều được. |
| Khoá SSH (`.pem` / `.key`) | Tải về khi tạo máy. Không gửi cho ai, không commit. |
| Khoá AI | `GEMINI_API_KEY` (dạng `AQ.`/`AIza`), `GROQ_API_KEY` (dạng `gsk_`). Lấy từ `backend/.env` trên máy dev. |
| Tên miền (tuỳ chọn) | Cần cho HTTPS. Chưa có thì truy cập bằng IP qua HTTP. |

## 1. Tạo máy chủ

**Oracle Cloud Always Free** (miễn phí lâu dài):
1. Compute → Instances → Create instance.
2. Image: Canonical Ubuntu 24.04. Shape: `VM.Standard.A1.Flex` (Ampere ARM), 2 OCPU, 12GB RAM.
3. Chọn vùng Singapore nếu vùng khác báo "Out of host capacity".
4. Tải khoá SSH, ghi lại địa chỉ IP công khai.

**AWS EC2**: Ubuntu 24.04, loại `t3.small` (2GB) trở lên, tải khoá `.pem`.

## 2. Mở cổng mạng

Trên trang quản lý của nhà cung cấp (Oracle: VCN → Security List; AWS: Security Group):

| Cổng | Cho ai |
|---|---|
| 22 (SSH) | Chỉ IP của bạn |
| 80 (HTTP) | Mọi người (`0.0.0.0/0`) |
| 443 (HTTPS) | Mọi người, khi đã làm HTTPS |

**Riêng Oracle**: image Ubuntu của Oracle có thêm tường lửa trong máy, chặn mọi cổng trừ 22. Sau khi SSH vào (bước 3), chạy thêm:

```bash
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 80 -j ACCEPT
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 443 -j ACCEPT
sudo netfilter-persistent save
```

## 3. Vào máy và cài Docker

Từ máy của bạn (PowerShell hoặc Git Bash):

```bash
ssh -i đường/dẫn/khoá.key ubuntu@<IP_SERVER>
```

Trên server:

```bash
sudo apt update && sudo apt -y upgrade
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker $USER
exit
```

SSH vào lại để quyền Docker có hiệu lực, rồi kiểm tra: `docker compose version`.

**Máy dưới 2GB RAM**: thêm 4GB swap, không có thì lúc build sẽ bị treo hoặc hết bộ nhớ:

```bash
sudo fallocate -l 4G /swapfile && sudo chmod 600 /swapfile
sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
```

## 4. Lấy code

```bash
git clone https://github.com/QuocHung0704/AI-detech-image.git geoguard
cd geoguard
```

Nếu repo để private, GitHub sẽ hỏi mật khẩu: dùng Personal Access Token (GitHub → Settings → Developer settings → Fine-grained tokens, chỉ quyền đọc repo này), không dùng mật khẩu tài khoản.

## 5. Tạo file cấu hình `.env`

```bash
cp .env.example .env
openssl rand -base64 24        # dùng kết quả làm DB_PASSWORD
nano .env
chmod 600 .env
```

| Biến | Giá trị |
|---|---|
| `SITE_URL` | Địa chỉ người dùng gõ trên trình duyệt, **đúng cả http/https và không có `/` cuối**: `http://<IP_SERVER>` hoặc `https://ten-mien.vn`. Sai giá trị này thì backend chặn yêu cầu gửi ảnh. |
| `HTTP_PORT` | `80` |
| `DB_PASSWORD` | Chuỗi ngẫu nhiên vừa tạo. Chỉ đặt một lần: database tạo theo mật khẩu ở lần chạy đầu, đổi sau sẽ không đăng nhập được. |
| `GEMINI_API_KEY`, `GROQ_API_KEY` | Chép từ `backend/.env` trên máy dev |
| `RATE_LIMIT_*` | Giữ mặc định (3/phút và 10/ngày mỗi IP, 60/ngày cả hệ thống) trừ khi đã bật trả phí cho Gemini |

`.env` chứa khoá bí mật: git đã bỏ qua file này, không chép nó đi đâu khác.

## 6. Chạy

```bash
docker compose up -d --build
```

Lần đầu mất khoảng 5–15 phút (tải image, build Java và Next.js). Kiểm tra:

```bash
docker compose ps                              # 4 dịch vụ db, backend, frontend, nginx đều "Up"
docker compose logs backend | grep -E "AI:|Started"
```

Phải thấy `AI: gemini, dự phòng groq` và `Started AiDetectImageBackendApplication`. Mở `http://<IP_SERVER>` và thử phân tích một ảnh.

Các container có `restart: unless-stopped` nên tự chạy lại khi server khởi động lại.

## 7. HTTPS (khi có tên miền)

1. Trỏ bản ghi `A` của tên miền về IP server, chờ vài phút.
2. Đổi `SITE_URL=https://ten-mien.vn` trong `.env`.
3. Phần cấu hình HTTPS (chứng chỉ Let's Encrypt cho nginx) **chưa có trong repo**: báo để bổ sung khi đã có tên miền.

Lưu ý nếu định bật proxy Cloudflare (đám mây cam) trước server: cấu hình nginx hiện tại sẽ thấy IP của Cloudflare thay vì IP người dùng, nên giới hạn lượt theo IP bị dùng chung. Cần chỉnh nginx trước khi bật.

## 8. Cập nhật phiên bản mới

```bash
cd ~/geoguard
git pull
docker compose up -d --build
```

Database được giữ nguyên. Nếu bản mới thay đổi cấu trúc bảng, Flyway tự chạy migration khi backend khởi động.

## 9. Sao lưu và khôi phục database

Sao lưu:

```bash
mkdir -p ~/backups
docker compose exec -T db pg_dump -U geoguard geoguard | gzip > ~/backups/geoguard-$(date +%F).sql.gz
```

Tự động sao lưu 3 giờ sáng mỗi ngày (`crontab -e`, thêm dòng):

```
0 3 * * * cd ~/geoguard && docker compose exec -T db pg_dump -U geoguard geoguard | gzip > ~/backups/geoguard-$(date +\%F).sql.gz
```

Khôi phục:

```bash
gunzip -c ~/backups/geoguard-2026-12-07.sql.gz | docker compose exec -T db psql -U geoguard geoguard
```

Nên tải bản sao lưu về máy khác định kỳ (`scp`), vì mất server là mất luôn thư mục `~/backups`.

## 10. Lệnh thường dùng

| Việc | Lệnh |
|---|---|
| Xem log | `docker compose logs -f --tail 100 backend` |
| Khởi động lại backend | `docker compose restart backend` |
| Đổi `.env` xong áp dụng | `docker compose up -d` |
| Dừng toàn bộ | `docker compose down` (dữ liệu vẫn còn) |
| Xem dung lượng | `df -h` và `docker system df` |
| Dọn image cũ | `docker image prune -f` |

**Không chạy `docker compose down -v`**: lệnh này xoá luôn volume `db-data`, tức là xoá database.

## 11. Gặp lỗi

| Hiện tượng | Nguyên nhân và cách xử lý |
|---|---|
| Không mở được trang | Kiểm tra cổng 80 ở bước 2 (Oracle: cả iptables), `docker compose ps` |
| 502 Bad Gateway | Backend đang khởi động (khoảng 15–30 giây) hoặc lỗi: xem `docker compose logs backend` |
| Gửi ảnh báo lỗi, log có `CORS` hoặc 403 | `SITE_URL` không khớp địa chỉ trên trình duyệt (http/https, có cổng hay không) |
| "AI đang hết lượt phân tích miễn phí" | Gemini miễn phí chỉ 20 lượt/ngày (reset khoảng 15h giờ Việt Nam), Groq khoảng 40 lượt/ngày. Chờ hoặc bật trả phí Gemini |
| "Hệ thống đã dùng hết lượt phân tích miễn phí trong ngày" | Chạm giới hạn `RATE_LIMIT_TOTAL_PER_DAY` |
| Build bị dừng giữa chừng, `Killed` | Thiếu RAM: thêm swap (bước 3) |
| Backend báo lỗi đăng nhập database | `DB_PASSWORD` bị đổi sau lần chạy đầu: đặt lại giá trị cũ |
