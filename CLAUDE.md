@AGENTS.md

# GeoGuard AI — Web phát hiện sạt lở đất từ ảnh

Đọc file này trước; chỉ mở file nguồn khi cần sửa đúng chỗ đó.

> **Quy tắc bảo trì:** khi có thay đổi đáng kể (thêm/xoá file, đổi kiến trúc, API, công nghệ, quy ước, hoặc hoàn thành một bước lộ trình) thì **cập nhật CLAUDE.md trong cùng lượt làm việc**. Giữ ngắn gọn — chỉ ghi điều không tự suy ra được từ code.

## Mục tiêu
Người dùng upload ảnh → AI phát hiện sạt lở → **khoanh đỏ vùng sạt** trên ảnh → kết luận mức độ (5 cấp) + khuyến nghị.
**Giai đoạn hiện tại:** bản DEMO giao diện gửi khách duyệt. AI đang **giả lập** (`lib/mockAnalyze.ts`), chưa có backend.
Toàn bộ chữ trên UI bằng **tiếng Việt**.

## Kế hoạch triển khai

### Kiến trúc đích
```
[Next.js – repo này] --REST multipart--> [Spring Boot API] --HTTP/gRPC--> [AI service: FastAPI + PyTorch]
                                              |
                                  PostgreSQL (metadata, kết quả) + MinIO/S3 (ảnh gốc, ảnh overlay)
```
| Tầng | Công nghệ | Vai trò |
|---|---|---|
| Frontend | Next.js 16, TS, Tailwind 4, three.js | UI, vẽ polygon 2D/3D |
| Backend chính | **Spring Boot 3.x, Java 21**: Web, Security + JWT, Data JPA, Validation, springdoc-openapi | Tài khoản, upload, validate, lưu trữ, lịch sử, báo cáo, gọi AI service |
| AI service | Python **FastAPI + PyTorch**; model segmentation **U-Net / DeepLabV3+ / SegFormer** hoặc **YOLOv8-seg** | Suy luận mask/polygon + xác suất |
| Dữ liệu train | Landslide4Sense, Bijie Landslide, CAS Landslide (+ ảnh thực tế của khách) | |
| Lưu trữ | PostgreSQL, MinIO/S3 | |
| Hàng đợi (khi tải lớn) | RabbitMQ / Kafka | Phân tích bất đồng bộ |
| Triển khai | Docker Compose → VPS/K8s; frontend có thể Vercel; máy GPU cho AI | |

Phương án thay thế: xuất model **ONNX** chạy thẳng trong Spring Boot (ONNX Runtime Java / DJL) — gọn hơn nhưng khó huấn luyện/debug. Mặc định chọn tách AI service Python.

### Luồng xử lý
Upload → Spring validate (định dạng, ≤10MB) & lưu ảnh → gọi AI service → nhận mask/polygon + confidence → Spring tính % diện tích, phân cấp theo ngưỡng (`lib/riskLevels.ts`: <3% Thấp, <10% Trung bình, <25% Cao, ≥25% Rất cao; 0 vùng = Không phát hiện) → sinh kết luận (template; có thể thêm LLM viết nhận định) → trả JSON → frontend vẽ viền đỏ.

### Hợp đồng API (frontend đã dùng sẵn kiểu `AnalysisResult` trong `lib/types.ts`)
- `POST /api/analyses` (multipart field `file`) → `AnalysisResult`: `{ id, imageUrl, fileName, riskLevel: NONE|LOW|MEDIUM|HIGH|CRITICAL, confidence (0..1), affectedAreaPercent, regions: [{ id, label, polygon: [x,y][] (chuẩn hoá 0..1), areaPercent, confidence }], conclusion, recommendations[], processingMs, processedAt (ISO) }`
- Đề xuất thêm khi làm backend: `GET /api/analyses` (lịch sử, phân trang/lọc theo mức) → `HistoryItem[]`; `GET /api/analyses/{id}`; `POST /api/auth/login`.
- Bật backend: đặt `NEXT_PUBLIC_API_URL` — `lib/api.ts` tự chuyển từ mock sang API thật; lịch sử hiện đọc localStorage, cần đổi sang `GET /api/analyses`.

### Lộ trình
- [x] **1. Demo UI** (mock AI, 2D + 3D, tiếng Việt) — chờ khách duyệt
- [ ] **2. Dữ liệu & model:** thu thập/gán nhãn ảnh, train segmentation, đánh giá IoU/F1, đóng gói FastAPI
- [ ] **3. Backend Spring Boot:** project riêng (đề xuất thư mục `backend/`), entity Analysis/Region/User, upload MinIO, gọi AI service, OpenAPI
- [ ] **4. Tích hợp & kiểm thử:** nối frontend ↔ API, lịch sử từ server, đăng nhập, kiểm thử end-to-end
- [ ] **5. Triển khai:** Docker Compose, HTTPS, bảo mật, giám sát, sao lưu

## Stack & lệnh (frontend hiện có)
Next.js 16.4 (App Router, `cacheComponents: true`) · React 19.3 · TypeScript · Tailwind CSS 4 · three.js 0.180 + @react-three/fiber 9 · lucide-react.
- `npm run dev` → http://localhost:3000 (chậm: biên dịch theo yêu cầu, mỗi lần chuyển tab ~0,3–0,6s, không tải trước)
- `npm run demo` → build + chạy bản production (chuyển tab ~30–100ms). **Dùng lệnh này khi demo cho khách**
- `npm run lint` · `npm run build` · `npm run check:encoding` (chạy cả 3 trước khi báo xong)

## Cấu trúc
| Đường dẫn | Vai trò |
|---|---|
| `app/layout.tsx` | Font Be Vietnam Pro (subset `vietnamese`), nền aurora, Header/Footer |
| `app/globals.css` | Theme token (`ink`, `panel`, `brand`…), keyframes, class tự định nghĩa: `glass`, `ring-gradient`, `ring-spin`, `text-gradient(-alert)`, `grid-bg`, `hud-corners`, `btn-primary`, `btn-ghost` |
| `app/page.tsx` | Trang chủ: hero ảnh thật (`HeroPhoto`), số liệu, quy trình, bento tính năng (không dùng ảnh), thang nguy cơ, CTA. Đã bỏ mục "Công nghệ" theo yêu cầu khách |
| `app/analyze/page.tsx` → `components/AnalyzeClient.tsx` | Luồng: idle → ready → analyzing → done (stepper, tải PNG kết quả, lưu lịch sử) |
| `app/history/page.tsx` → `components/HistoryClient.tsx` | Thống kê, biểu đồ phân bố, lọc theo mức; dữ liệu mẫu + localStorage (`landslide-history`) |
| `components/UploadDropzone.tsx` | Kéo thả / chọn ảnh (JPG/PNG/WebP ≤10MB) + 3 ảnh mẫu |
| `components/AnalysisProgress.tsx` | Màn hình quét radar + 4 bước |
| `components/ResultViewer.tsx` | Tab Ảnh gốc / Khoanh vùng (SVG polygon, viewBox 0..1) / Mô hình 3D |
| `components/RiskSummary.tsx` | Badge mức độ, gauge %, chỉ số, nhận định, khuyến nghị, danh sách vùng |
| `components/Header.tsx` | Thanh menu dạng viên thuốc, nền đặc + đổ bóng khi cuộn. `router.prefetch` cả 3 trang khi mở web; tab sáng ngay khi bấm nhờ `useLinkStatus` |
| `app/loading.tsx` | Khung chờ hiện ngay khi chuyển trang |
| `components/TiltCard.tsx` | Thẻ nghiêng 3D theo chuột |
| `components/Scenes.tsx` | `next/dynamic` `ssr:false` cho `Result3D` (cảnh WebGL duy nhất còn lại) |
| `components/HeroPhoto.tsx` | Hero trang chủ: ảnh thật Mud Creek (`next/image`, blur placeholder) + polygon vẽ tay, phóng chậm (`animate-kenburns`, ảnh và polygon chung một lớp), tia quét, nghiêng 3D bằng `TiltCard`. **Không dùng WebGL** vì máy khách không chạy được cảnh 3D |
| `components/three/Terrain3DView.tsx` | Tab Mô hình 3D: dựng ảnh thành địa hình (độ cao giả từ độ sáng) + OrbitControls. Báo lỗi rõ ràng khi máy không có WebGL hoặc mất WebGL context |
| `lib/types.ts` | `AnalysisResult`, `Region`, `RiskLevel`, `HistoryItem` — **hợp đồng API** |
| `lib/api.ts` | `analyzeImage()`: có `NEXT_PUBLIC_API_URL` → API thật, không thì mock; lưu lịch sử localStorage |
| `lib/mockAnalyze.ts` | AI giả: ảnh mẫu → preset; ảnh khác → pixel "đất trống" (không phải cây, trời, nước; không quá tối/chói) → vùng liên thông ≥0,6% → tối đa 3 vùng → bao lồi → polygon |
| `lib/riskLevels.ts` | 5 cấp, ngưỡng % diện tích, câu kết luận, khuyến nghị |
| `lib/samplePresets.ts` | Vùng sạt vẽ tay cho 3 ảnh mẫu (khoá = tên file `UploadDropzone` đặt) + `polygonAreaPercent()`. Mock dùng preset khi chọn ảnh mẫu; hero dùng preset Mud Creek |
| `lib/annotate.ts` | Vẽ ảnh + polygon đỏ lên canvas (tải PNG, thumbnail, texture 3D) |
| `public/samples/*.jpg` | 3 ảnh thật (Public domain/CC0, nguồn trong `CREDITS.md`). Kết quả (theo preset): mud-creek Rất cao 34,5% · dharan-nepal Cao 17,7% (3 vùng) · western-ghats Rất cao 43,7%. Polygon mới phải kiểm bằng cách chồng lên ảnh (sharp) trước khi dùng |
| `scripts/check-encoding.mjs` | Phát hiện lỗi dấu tiếng Việt / BOM |

## Quy trình Git (bắt buộc)
- Nhánh chính: **`main`** (đã bỏ `master`). Remote: https://github.com/QuocHung0704/AI-detech-image
- **Không commit/push thẳng lên `main`.** Mỗi lần push: cắt nhánh từ `main` mới nhất (`feat/…`, `fix/…`, `docs/…`, `chore/…`) → commit → `git push -u origin <nhánh>` → `git switch main` → `git pull` → `git merge --no-ff <nhánh>` → `git push origin main`.
- Máy chưa có GitHub CLI (`gh`) nên merge bằng git local, không qua Pull Request.
- Commit message: dùng `git commit -F <file>` (here-string PowerShell truyền sai tham số).

## Quy ước
- Tọa độ polygon chuẩn hoá 0..1 theo kích thước ảnh.
- Tailwind v4: dùng `bg-linear-to-*` (không dùng `bg-gradient-to-*`); class tự định nghĩa nằm trong `@layer components` để utility ghi đè được.
- Lint (react-hooks mới): `useMemo(() => fn(), [])` phải là hàm inline; không `Math.random()` trong render; không setState đồng bộ trong effect.
- Server component không dùng `new Date()` / dữ liệu động (cacheComponents). Logic trình duyệt để trong client component.
- Font: chỉ dùng font có subset `vietnamese` (Be Vietnam Pro). Mono chỉ cho chuỗi ASCII.
- 3D: giữ dpr ≤1.5, hạn chế số đỉnh; mỗi trang chỉ một Canvas WebGL cùng lúc. Máy của khách có thể không chạy được WebGL → nội dung chính (hero, kết quả) không được phụ thuộc vào 3D; 3D chỉ là tuỳ chọn.
- Ảnh mới phải có giấy phép dùng thương mại (ưu tiên Public domain/CC0), ghi vào `public/samples/CREDITS.md`.
- Hiệu năng: máy khách không có tăng tốc GPU (không chạy được WebGL) → **không dùng `backdrop-filter` trên thẻ/khối lớn** (chỉ header), không tạo hoạt ảnh cho lớp blur lớn. `.glass` dùng nền đặc thay cho làm mờ.
- Nhãn/badge đặt trên ảnh phải có nền tối đặc (vd. `bg-black/70`) — nền kính mờ bị chìm trên vùng trời sáng.

## ⚠️ Bẫy môi trường (Windows, đường dẫn có "Tài liệu")
- Thư mục thật dùng Unicode dạng **NFD**. Tool Write/Edit chuẩn hoá sang NFC → **ghi nhầm sang một thư mục "Tài liệu" khác**. Cách làm: Write vào scratchpad rồi `Copy-Item` vào project; sửa nhỏ bằng PowerShell `[IO.File]::ReadAllText/WriteAllText` (UTF-8).
- **Không** dùng `Get-Content`/`Set-Content` để sửa file (PS 5.1 đọc sai UTF-8 → hỏng dấu). Bash `cd` vào project bị lỗi → dùng PowerShell.
- So sánh đường dẫn phải dùng `[string]::CompareOrdinal` (`-eq` coi NFC = NFD).
- Dev server chạy lâu có thể giữ CSS cũ (mất `.glass`, `.btn-primary`…) sau khi `globals.css` đổi → khởi động lại `npm run dev`. Không chạy `next dev` thứ hai khi đã có server ở cổng 3000.
- **Sửa file: ưu tiên script Node (`.mjs`, `readFileSync`/`writeFileSync` utf8)** đặt trong scratchpad. Nếu dùng PowerShell: file `.ps1` có tiếng Việt phải lưu UTF-8 **có BOM**; mảng cặp chuỗi phải bọc biểu thức `+` trong `( )` (dấu phẩy ưu tiên hơn `+`).
- Sau `git switch`, file có thể chuyển sang CRLF → khi tìm/thay chuỗi nhiều dòng phải chuẩn hoá `\r\n` → `\n` trước.
- Kiểm tra UI: Edge headless `C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe --headless --screenshot=... --window-size=1440,900 <url>` (WebGL chạy được với `--use-angle=swiftshader --enable-unsafe-swiftshader`).
