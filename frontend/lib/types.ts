export type RiskLevel = "NONE" | "LOW" | "MEDIUM" | "HIGH" | "CRITICAL";

/** Toạ độ chuẩn hoá 0..1 theo chiều rộng / cao của ảnh */
export type Point = [number, number];

export interface Region {
  id: number;
  label: string;
  polygon: Point[];
  /** % diện tích ảnh mà vùng này chiếm */
  areaPercent: number;
  confidence: number;
}

/** Hợp đồng API — dùng chung cho mock và Spring Boot API sau này */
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
}
