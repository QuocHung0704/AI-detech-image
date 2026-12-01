import type { Point } from "./types";

/**
 * Vùng sạt lở vẽ tay cho 3 ảnh mẫu (public/samples). Bộ giả lập dùng các vùng này
 * khi người dùng chọn ảnh mẫu, để kết quả demo giống đầu ra của model thật.
 * Ảnh người dùng tự tải lên vẫn đi qua thuật toán màu trong mockAnalyze.ts.
 * Khoá = tên file mà UploadDropzone đặt cho ảnh mẫu.
 */
export interface PresetRegion {
  polygon: Point[];
  confidence: number;
}

export const SAMPLE_PRESETS: Record<string, PresetRegion[]> = {
  "mud-creek-flycam.jpg": [
    {
      confidence: 0.961,
      polygon: [
        [0.3, 0.0], [0.62, 0.0], [0.66, 0.25], [0.72, 0.45], [0.75, 0.66], [0.7, 0.8],
        [0.58, 0.89], [0.44, 0.86], [0.33, 0.76], [0.27, 0.62], [0.26, 0.45], [0.28, 0.2],
      ],
    },
  ],
  "suon-doi-rung.jpg": [
    {
      confidence: 0.934,
      polygon: [[0.5, 0.36], [0.86, 0.29], [0.8, 0.4], [0.7, 0.52], [0.64, 0.62], [0.6, 0.72], [0.55, 0.8], [0.48, 0.75], [0.46, 0.6], [0.5, 0.48]],
    },
    {
      confidence: 0.887,
      polygon: [[0.08, 0.48], [0.2, 0.47], [0.3, 0.52], [0.3, 0.6], [0.26, 0.7], [0.14, 0.74], [0.06, 0.72], [0.05, 0.6]],
    },
    {
      confidence: 0.812,
      polygon: [[0.4, 0.78], [0.56, 0.8], [0.6, 0.9], [0.58, 0.95], [0.44, 0.95], [0.4, 0.88]],
    },
  ],
  "dat-da-do-xuong.jpg": [
    {
      confidence: 0.952,
      polygon: [[0.28, 0.43], [0.36, 0.42], [0.5, 0.46], [0.62, 0.53], [0.8, 0.52], [0.97, 0.55], [0.99, 0.98], [0.01, 0.98], [0.01, 0.7], [0.15, 0.62], [0.27, 0.55]],
    },
  ],
};

/** Diện tích polygon (toạ độ 0..1) tính theo % ảnh — công thức shoelace */
export function polygonAreaPercent(poly: Point[]): number {
  let s = 0;
  for (let i = 0; i < poly.length; i++) {
    const [x, y] = poly[i];
    const [nx, ny] = poly[(i + 1) % poly.length];
    s += x * ny - nx * y;
  }
  return (Math.abs(s) / 2) * 100;
}
