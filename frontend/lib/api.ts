import type { AnalysisResult } from "./types";
import { mockAnalyze } from "./mockAnalyze";

/**
 * Điểm tích hợp backend: POST {API_URL}/api/analyses (multipart, field "file").
 * Đặt NEXT_PUBLIC_API_URL trong frontend/.env.local (giá trị được gắn vào bundle lúc build).
 * Không đặt thì dùng AI giả lập trong mockAnalyze.ts.
 * Đặt "/" khi backend cùng tên miền (Docker: nginx chuyển /api sang backend).
 */
const RAW_API_URL = process.env.NEXT_PUBLIC_API_URL?.trim();
const API_URL = RAW_API_URL ? RAW_API_URL.replace(/\/+$/, "") : null;

export const USING_MOCK = API_URL === null;

/** AI miễn phí có thể chậm và backend tự thử lại; quá mốc này thì báo lỗi */
const TIMEOUT_MS = 180_000;

export async function analyzeImage(file: File, previewUrl: string): Promise<AnalysisResult> {
  if (API_URL === null) return mockAnalyze(file, previewUrl);

  const form = new FormData();
  form.append("file", file);

  let res: Response;
  try {
    res = await fetch(`${API_URL}/api/analyses`, {
      method: "POST",
      body: form,
      signal: AbortSignal.timeout(TIMEOUT_MS),
    });
  } catch (e) {
    if (e instanceof DOMException && e.name === "TimeoutError") {
      throw new Error("AI phản hồi quá lâu. Vui lòng thử lại sau ít phút.");
    }
    throw new Error("Không kết nối được máy chủ phân tích. Hãy kiểm tra backend đã chạy chưa rồi thử lại.");
  }

  if (!res.ok) {
    const body: unknown = await res.json().catch(() => null);
    const message =
      body && typeof body === "object" && "message" in body && typeof body.message === "string" ? body.message : null;
    throw new Error(message ?? `Máy chủ trả lỗi ${res.status}. Vui lòng thử lại.`);
  }
  return (await res.json()) as AnalysisResult;
}
