@frontend/AGENTS.md

# GeoGuard AI — phát hiện sạt lở từ ảnh

Người dùng chỉ upload ảnh → VLM miễn phí (Gemini free; dự phòng Ollama + Qwen2.5-VL) với prompt cố định trong backend → có sạt lở không, xác suất, khoanh vùng, mức độ 5 cấp, khuyến nghị, giải thích. Không train model. UI và thông báo lỗi bằng tiếng Việt. Cập nhật file này khi đổi kiến trúc, API hoặc xong một bước lộ trình.

## Cấu trúc
- `frontend/` — Next.js 16.4, React 19, Tailwind 4, three.js. Đọc `frontend/AGENTS.md` trước khi viết code Next.
- `backend/` — Spring Boot 4.2, Java 21, Maven Wrapper, package `aidetectimage.hungtruong`.

## Lộ trình
- [x] 1. Demo UI (AI giả `frontend/lib/mockAnalyze.ts`) — chờ khách duyệt
- [ ] 2. Chọn VLM + prompt, kiểm tra trên ảnh thật của khách
- [ ] 3. Backend: [x] B1 khung + PostgreSQL + Flyway · [x] B2 API + `FakeAnalyzer` · [ ] B4 lịch sử DB · B5 S3 · B6 Gemini · B7 đánh giá prompt · B8 JWT · B9 giới hạn lượt · B10 Docker
- [ ] 4. Nối frontend (khối "Vì sao AI kết luận", đăng nhập, lịch sử server)
- [ ] 5. Triển khai AWS EC2 + S3 (không dùng MinIO)

## API
`POST /api/analyses` (multipart `file`, JPG/PNG/WebP ≤10MB) → `AnalysisResult` như `frontend/lib/types.ts` + `verdict`, `probability`, `explanation`, `evidence[{sign,detail,regionId}]`, `imageNotes`, `Region.reason`. Lỗi: `{code, message}`.
Server tự tính diện tích và mức nguy cơ, kết luận/khuyến nghị lấy từ template (`backend/.../risk/RiskTexts` chép từ `frontend/lib/riskLevels.ts` — sửa cả hai).

## Lệnh
- Frontend (`frontend/`): `npm run dev` · `npm run demo` (dùng khi demo khách) · trước khi báo xong: `npm run lint`, `npm run build`, `npm run check:encoding`.
- Backend (`backend/`): `.\mvnw.cmd test` · `.\mvnw.cmd spring-boot:run` → `:8080/actuator/health`.
- Nối hai bên: `$env:NEXT_PUBLIC_API_URL="http://localhost:8080"` rồi `npm run dev`.

## Backend
- PostgreSQL 18 cài trên máy (cổng 5432, DB `geoguard`). Không dùng Docker/Testcontainers cho DB. Schema do Flyway quản lý.
- Bí mật ở `backend/.env` (cạnh `pom.xml`, UTF-8 không BOM): `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`. Không commit, không để trong `src/main/resources`.
- `@WebMvcTest` phải `@Import(AppConfig.class, …)`. Code backend không viết comment.

## Git
Repo gốc `C:\AIDetectImage`, remote https://github.com/QuocHung0704/AI-detech-image. Không push thẳng `main`: nhánh `feat/…`/`fix/…`/`docs/…` → push nhánh → `git switch main` → `git pull` → `git merge --no-ff` → push `main`. Không có `gh`. Commit bằng `git commit -F <file>`.

## Bẫy môi trường (Windows)
- Không sửa file bằng `Get-Content`/`Set-Content` (hỏng dấu tiếng Việt).
- Đổi tên thư mục bị "Access denied" khi IntelliJ hoặc terminal VS Code đang đứng trong đó.
- Frontend: không dùng WebGL/`backdrop-filter` cho nội dung chính (máy khách không có GPU); Tailwind v4 dùng `bg-linear-to-*`.
