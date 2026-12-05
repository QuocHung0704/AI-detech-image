@frontend/AGENTS.md

# GeoGuard AI — phát hiện sạt lở từ ảnh

Người dùng chỉ upload ảnh → VLM miễn phí (đang dùng Gemini `gemini-3.5-flash`; có sẵn Groq `qwen/qwen3.8-27b`) với prompt cố định trong backend → có sạt lở không, xác suất, khoanh vùng, mức độ 5 cấp, khuyến nghị, giải thích. Không train model. UI và thông báo lỗi bằng tiếng Việt. Cập nhật file này khi đổi kiến trúc, API hoặc xong một bước lộ trình.

## Cấu trúc
- `frontend/` — Next.js 16.4, React 19, Tailwind 4. Đã bỏ mô hình 3D (2026-12-05): một ảnh không dựng được cảnh 360°, khách thấy xấu. Đọc `frontend/AGENTS.md` trước khi viết code Next.
- `backend/` — Spring Boot 4.2, Java 21, Maven Wrapper, package `aidetectimage.hungtruong`.

## Lộ trình
- [x] 1. Demo UI (AI giả `frontend/lib/mockAnalyze.ts`) — chờ khách duyệt
- [ ] 2. Chọn VLM + prompt: [x] chọn Gemini + `landslide-v3` trên 4 ảnh mẫu · [ ] kiểm tra trên ảnh thật của khách (cần khách gửi, có cả ảnh không sạt lở)
- [ ] 3. Backend: [x] B1 khung + PostgreSQL + Flyway · [x] B2 API + `FakeAnalyzer` · [x] B4 lưu kết quả vào DB để truy vết · [x] B6 Gemini + Groq · [ ] B7 đánh giá prompt · [x] B9 giới hạn lượt (theo IP) · [x] B10 Docker
- [x] 4. Nối frontend: `lib/api.ts` gọi backend khi có `NEXT_PUBLIC_API_URL`, khối "Vì sao AI kết luận như vậy" trong `RiskSummary`
- [ ] 5. Triển khai AWS EC2

**Đã bỏ (quyết định 2026-12-02):** lịch sử cho người dùng (kể cả trang `/history` ở frontend), đăng nhập/JWT (B8), lưu ảnh và S3 (B5). Ảnh chỉ nằm trong bộ nhớ lúc phân tích, `imageUrl` trả về là data URL.

## API
Chỉ có `POST /api/analyses` (multipart `file`, JPG/PNG/WebP ≤10MB) → `AnalysisResult` như `frontend/lib/types.ts` + `verdict`, `probability`, `explanation`, `evidence[{sign,detail,regionId}]`, `imageNotes`, `Region.reason`. Lỗi: `{code, message}`; lỗi AI: `AI_QUOTA_EXCEEDED`/`AI_UNAVAILABLE` (503), `AI_BAD_RESPONSE`/`AI_BLOCKED` (502); quá lượt: `TOO_MANY_REQUESTS` (theo IP) / `DAILY_LIMIT_REACHED` (cả hệ thống), 429 kèm header `Retry-After` (giây).
Server tự tính diện tích và mức nguy cơ, kết luận/khuyến nghị lấy từ template (`backend/.../risk/RiskTexts` chép từ `frontend/lib/riskLevels.ts` — sửa cả hai).

## Lệnh
- Frontend (`frontend/`): `npm run dev` · `npm run demo` (dùng khi demo khách) · trước khi báo xong: `npm run lint`, `npm run build`, `npm run check:encoding`.
- Backend (`backend/`): `.\mvnw.cmd test` · `.\mvnw.cmd spring-boot:run` → `:8080/actuator/health`.
- Docker (thư mục gốc, để chạy trên server): `docker compose up -d --build` → `http://localhost:${HTTP_PORT}`. Biến lấy từ `.env` ở thư mục gốc (git bỏ qua; mẫu `.env.example`): `SITE_URL` (dùng làm CORS), `HTTP_PORT`, `DB_PASSWORD`, khoá AI, `RATE_LIMIT_*`. Gồm `db` (postgres:18, volume `db-data`, không mở cổng ra ngoài), `backend` (profile `prod`), `frontend` (Next `output: standalone` chỉ bật khi `NEXT_OUTPUT=standalone`, build với `NEXT_PUBLIC_API_URL=/` = gọi `/api` cùng tên miền), `nginx` (`deploy/nginx.conf`: `/api/` → backend, chặn `/actuator/`, nhận ảnh ≤12MB, chờ 200s, ghi đè `X-Forwarded-For` bằng IP thật để không giả IP né giới hạn). Chưa có HTTPS (bước 5). Trên máy dev vẫn chạy DB/backend/frontend trực tiếp như dưới.
- Nối hai bên: `frontend/.env.local` chứa `NEXT_PUBLIC_API_URL=http://localhost:8080` (git bỏ qua; giá trị gắn vào bundle lúc build nên đổi xong phải chạy lại `npm run dev`/`npm run demo`). Không có biến này thì frontend dùng AI giả `mockAnalyze.ts` và hiện nhãn "AI giả lập". Backend chỉ cho CORS từ `http://localhost:3000`.

## Backend
- PostgreSQL 18 cài trên máy (cổng 5432, DB `geoguard`; test dùng DB `geoguard_test`). Không dùng Docker/Testcontainers cho DB. Schema do Flyway quản lý; migration đã chạy thì không sửa, thêm `V<n>__…` mới.
- DB chỉ để truy vết nội bộ (`analyses`, `regions`, có `raw_response` của AI), không có API đọc ra. Lưu lỗi thì chỉ log, vẫn trả kết quả.
- Bí mật ở `backend/.env` (cạnh `pom.xml`, UTF-8 không BOM; mẫu: `.env.example`): `DB_*`, `GEMINI_API_KEY`, `GEMINI_MODEL`, `GROQ_API_KEY`, `GROQ_MODEL`, `AI_PROVIDER`, `EC2_HOST`/`EC2_USER`/`EC2_SSH_KEY_PATH` (để triển khai, backend không đọc). Không commit, không để trong `src/main/resources`.
- Giới hạn lượt (`ratelimit/`): interceptor trên `POST /api/analyses` đếm trong bộ nhớ (khởi động lại là xoá), mỗi IP `RATE_LIMIT_PER_MINUTE` (mặc định 3)/1 phút và `RATE_LIMIT_PER_DAY` (20)/24 giờ, cả hệ thống `RATE_LIMIT_TOTAL_PER_DAY` (200)/24 giờ; 0 = tắt (profile `test` tắt hết). Cửa sổ tính từ lượt đầu, lượt bị chặn không bị đếm, lượt ảnh sai định dạng vẫn bị đếm. IP lấy từ `request.getRemoteAddr()`; profile `prod` bật `server.forward-headers-strategy: native` để đọc `X-Forwarded-For` từ reverse proxy nội bộ (nginx cùng máy).
- AI: `AI_PROVIDER=fake|gemini|groq` (đang dùng `gemini`, chọn 2026-12-05 sau eval: Gemini v3 kết luận đúng 10/10, IoU trung bình 0.68; Groq khoanh lệch nhiều) chọn AI chính; `AI_FALLBACK_PROVIDER=groq` (để trống thì tắt) là AI dự phòng: `ai/AiConfig` tạo bean `VisionAnalyzer` (không phải fake) và bọc bằng `FallbackAnalyzer`, chuyển sang AI dự phòng khi AI chính lỗi `AI_QUOTA_EXCEEDED`/`AI_UNAVAILABLE`/`AI_BAD_RESPONSE` (lỗi do ảnh như `AI_BLOCKED`, `FILE_TOO_LARGE` thì không); dự phòng cũng lỗi thì trả lỗi của AI chính; thiếu key dự phòng thì chỉ log cảnh báo. `model_name` trong DB ghi AI đã thực sự trả lời. Các lớp: `FakeAnalyzer`, `ai/gemini/GeminiAnalyzer` (REST `generateContent` + `responseSchema`) hoặc `ai/groq/GroqAnalyzer` (OpenAI `chat/completions`, `response_format: json_object`, ảnh data URL). Phần chung ở `ai/`: `AnswerParser` (JSON trả lời → `AiAnalysis`), `AiCalls.withRetry` (thử lại 1 lần khi 5xx, JSON hỏng, mất kết nối, hoặc 429 chỉ cần đợi ≤10s; còn lại → `AI_*`), `ImageShrinker` (cho Groq: ảnh có cạnh dài >1000px hoặc >3MB thu về JPEG cạnh dài ≤1000px; WebP không đọc được thì gửi nguyên nếu ≤3MB, không thì 413), `Prompts`.
- Prompt ở `src/main/resources/prompts/`, mỗi phiên bản `<v>` gồm `<v>.md` (dùng chung), `<v>-format.md` (Groq, mô tả JSON trong prompt), `<v>-schema.json` (Gemini). Chọn bằng `AI_PROMPT_VERSION` (mặc định `Prompts.DEFAULT_VERSION` = `landslide-v3`); `model_name` lưu dạng `<model>/<prompt>`. Đổi prompt thì thêm phiên bản mới, đo bằng eval rồi mới đổi mặc định. v3: mỗi vùng có `bbox_2d` [x1,y1,x2,y2] trước rồi `polygon` [[x,y]…]; server kẹp đa giác vào khung, đa giác hỏng hoặc phủ <35% khung thì dùng khung (`PolygonMath.fitToBox`). Quy ước toạ độ nằm trong tin nhắn kèm ảnh, không trong system prompt: Gemini dùng thang 0–1000 (`Prompts.normalizedUserText`); Groq/Qwen luôn trả toạ độ theo pixel của ảnh nó nhận (bỏ qua thang 0–1000, và ảnh lớn bị Groq tự thu nhỏ), nên server tự thu ảnh về ≤1000px, báo kích thước (`Prompts.pixelUserText`) rồi chia theo pixel. Kiểm tra vùng khoanh bằng cách vẽ polygon lên ảnh, không chỉ nhìn diện tích.
- Groq miễn phí: `qwen/qwen3.8-27b` giới hạn 1000 token ra/phút (~1–2 ảnh/phút, mỗi ảnh ~10–20s) và 200.000 token/ngày (mỗi ảnh ~4.300 token → ~45 ảnh/ngày; chạy eval Groq ăn gần hết hạn mức ngày, làm AI dự phòng hết lượt). Gemini: model `gemini-3.5-flash` (`gemini-2.5-flash` không mở cho key mới), thường 7–12s nhưng có lúc >1 phút; timeout Gemini 75s + Groq 60s để cả hai lượt vẫn dưới 180s của frontend; key Groq có dạng `gsk_`, Gemini dạng `AQ.`/`AIza`.
- Đánh giá AI (B7): `eval/dataset.json` (ảnh + vùng chuẩn 0–1 + kết luận mong đợi; ảnh riêng của khách để trong `eval/images/`, git bỏ qua). Chạy trong `backend/`: `.\mvnw.cmd test -Dtest=LandslideEval -Deval=true -Deval.provider=groq|gemini -Deval.prompt=landslide-v3 -Deval.runs=2 [-Deval.only=id1,id2]` → `eval/runs/<thời điểm>_<provider>_<prompt>/report.md` + ảnh vẽ vùng (xanh lá chuẩn, đỏ hiển thị, vàng khung). Gọi AI thật, tốn hạn mức; Groq tự giãn 40s mỗi lần.
- Test luôn chạy với profile `test` (`app.ai.provider: fake`) để không gọi AI thật; `@WebMvcTest` phải `@Import(AppConfig.class, …)` và `@ActiveProfiles("test")`. Code backend không viết comment.

## Git
Repo gốc `C:\AIDetectImage`, remote https://github.com/QuocHung0704/AI-detech-image. Không push thẳng `main`: nhánh `feat/…`/`fix/…`/`docs/…` → push nhánh → `git switch main` → `git pull` → `git merge --no-ff` → push `main`. Không có `gh`. Commit bằng `git commit -F <file>`.

## Bẫy môi trường (Windows)
- Không sửa file bằng `Get-Content`/`Set-Content` (hỏng dấu tiếng Việt).
- Đổi tên thư mục bị "Access denied" khi IntelliJ hoặc terminal VS Code đang đứng trong đó.
- Frontend: không dùng WebGL/`backdrop-filter` cho nội dung chính (máy khách không có GPU); Tailwind v4 dùng `bg-linear-to-*`.
