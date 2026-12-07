export type RiskLevel = "NONE" | "LOW" | "MEDIUM" | "HIGH" | "CRITICAL";

/** Kết luận thô của AI: có sạt lở, không, chưa chắc, hay ảnh không phải địa hình */
export type Verdict = "LANDSLIDE" | "NO_LANDSLIDE" | "UNCERTAIN" | "NOT_APPLICABLE";

/** LANDSLIDE: vùng đã sạt lở · RISK: vùng chưa sạt nhưng có nguy cơ sạt */
export type RegionKind = "LANDSLIDE" | "RISK";

/** RAISES: yếu tố làm tăng nguy cơ · LOWERS: yếu tố giúp ổn định */
export type Effect = "RAISES" | "LOWERS";

/** Toạ độ chuẩn hoá 0..1 theo chiều rộng / cao của ảnh */
export type Point = [number, number];

export interface Region {
  id: number;
  label: string;
  /** Không có thì coi là LANDSLIDE */
  kind?: RegionKind;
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
  effect?: Effect | null;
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
  /** Xác suất 0..1 ảnh cho thấy sạt lở đã hoặc đang xảy ra */
  probability: number;
  /** Khả năng 0..1 xảy ra sạt lở (mới hoặc tiếp diễn) khi mưa lớn kéo dài */
  riskProbability: number;
  explanation: string | null;
  evidence: Evidence[];
  imageNotes: string | null;
  /** true khi AI chính (Gemini) quá tải và AI dự phòng trả lời: vùng khoanh có thể lệch vị trí */
  backupAi?: boolean;
}
