export type RiskLevel = "NONE" | "LOW" | "MEDIUM" | "HIGH" | "CRITICAL";

/** Kết luận thô của AI: có sạt lở, không, chưa chắc, hay ảnh không phải địa hình */
export type Verdict = "LANDSLIDE" | "NO_LANDSLIDE" | "UNCERTAIN" | "NOT_APPLICABLE";

/** Toạ độ chuẩn hoá 0..1 theo chiều rộng / cao của ảnh */
export type Point = [number, number];

export interface Region {
  id: number;
  label: string;
  polygon: Point[];
  /** % diện tích ảnh mà vùng này chiếm */
  areaPercent: number;
  confidence: number;
  /** Vì sao AI cho rằng vùng này là sạt lở */
  reason?: string | null;
}

/** Một dấu hiệu AI nhìn thấy trong ảnh; regionId trỏ tới Region.id nếu gắn với một vùng */
export interface Evidence {
  sign: string;
  detail: string | null;
  regionId: number | null;
}

/** Hợp đồng API — dùng chung cho mock và Spring Boot (POST /api/analyses) */
export interface AnalysisResult {
  id: string;
  imageUrl: string;
  fileName: string;
  riskLevel: RiskLevel;
  confidence: number;
  affectedAreaPercent: number;
  regions: Region[];
  conclusion: string;
  recommendations: string[];
  processingMs: number;
  processedAt: string;
  verdict: Verdict;
  /** Xác suất 0..1 ảnh có sạt lở */
  probability: number;
  explanation: string | null;
  evidence: Evidence[];
  imageNotes: string | null;
}
