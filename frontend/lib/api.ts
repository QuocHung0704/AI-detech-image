import type { AnalysisResult } from "./types";
import { mockAnalyze } from "./mockAnalyze";

/**
 * Điểm tích hợp backend.
 * Khi có Spring Boot: đặt NEXT_PUBLIC_API_URL và gọi
 *   POST {API_URL}/api/analyses (multipart/form-data, field "file")
 * trả về đúng cấu trúc AnalysisResult.
 */
const API_URL = process.env.NEXT_PUBLIC_API_URL;

export async function analyzeImage(file: File, previewUrl: string): Promise<AnalysisResult> {
  if (!API_URL) return mockAnalyze(file, previewUrl);

  const form = new FormData();
  form.append("file", file);
  const res = await fetch(`${API_URL}/api/analyses`, { method: "POST", body: form });
  if (!res.ok) throw new Error(`Máy chủ trả lỗi ${res.status}`);
  return res.json();
}
