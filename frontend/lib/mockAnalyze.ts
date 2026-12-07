/**
 * AI GIẢ LẬP cho bản demo.
 * Thay cho model segmentation thật: phân tích màu trên ảnh thu nhỏ để tìm các
 * vùng "đất/đá bị bóc lộ" (không phải cây, trời, nước), gom thành vùng liên thông rồi
 * lấy bao lồi làm polygon. Khi có Spring Boot API, chỉ cần đổi lib/api.ts.
 */
import type { AnalysisResult, Point, Region } from "./types";
import { RECOMMENDATIONS, conclusion, levelFromArea } from "./riskLevels";
import { SAMPLE_PRESETS, polygonAreaPercent } from "./samplePresets";

const GRID = 128;

export function loadImage(src: string): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const img = new Image();
    img.onload = () => resolve(img);
    img.onerror = () => reject(new Error("Không đọc được ảnh"));
    img.src = src;
  });
}

/** Pixel "đất/đá trống": không phải cây xanh, không phải trời/nước, không quá tối/chói */
function isSoil(r: number, g: number, b: number): boolean {
  const max = Math.max(r, g, b);
  const min = Math.min(r, g, b);
  const v = max / 255;
  const s = max === 0 ? 0 : (max - min) / max;
  if (v < 0.3 || v > 0.94 || s > 0.75) return false;
  const sum = r + g + b || 1;
  if ((2 * g - r - b) / sum > 0.03) return false; // thảm thực vật
  if (b > r + 16) return false; // trời, nước
  return true;
}
function convexHull(pts: Point[]): Point[] {
  const p = [...pts].sort((a, b) => a[0] - b[0] || a[1] - b[1]);
  if (p.length < 3) return p;
  const cross = (o: Point, a: Point, b: Point) =>
    (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0]);
  const lower: Point[] = [];
  for (const q of p) {
    while (lower.length >= 2 && cross(lower[lower.length - 2], lower[lower.length - 1], q) <= 0) lower.pop();
    lower.push(q);
  }
  const upper: Point[] = [];
  for (let i = p.length - 1; i >= 0; i--) {
    const q = p[i];
    while (upper.length >= 2 && cross(upper[upper.length - 2], upper[upper.length - 1], q) <= 0) upper.pop();
    upper.push(q);
  }
  return lower.slice(0, -1).concat(upper.slice(0, -1));
}

function morph(mask: Uint8Array, w: number, h: number, dilate: boolean): Uint8Array {
  const out = new Uint8Array(mask.length);
  for (let y = 0; y < h; y++)
    for (let x = 0; x < w; x++) {
      let hit = dilate ? 0 : 1;
      for (let dy = -1; dy <= 1; dy++)
        for (let dx = -1; dx <= 1; dx++) {
          const nx = x + dx, ny = y + dy;
          const val = nx < 0 || ny < 0 || nx >= w || ny >= h ? 0 : mask[ny * w + nx];
          if (dilate && val) hit = 1;
          if (!dilate && !val) hit = 0;
        }
      out[y * w + x] = hit;
    }
  return out;
}

export function detectRegions(img: HTMLImageElement): { regions: Region[]; areaPercent: number } {
  const scale = GRID / Math.max(img.naturalWidth, img.naturalHeight);
  const w = Math.max(8, Math.round(img.naturalWidth * scale));
  const h = Math.max(8, Math.round(img.naturalHeight * scale));
  const canvas = document.createElement("canvas");
  canvas.width = w;
  canvas.height = h;
  const ctx = canvas.getContext("2d", { willReadFrequently: true })!;
  ctx.drawImage(img, 0, 0, w, h);
  const { data } = ctx.getImageData(0, 0, w, h);

  let mask: Uint8Array = new Uint8Array(w * h);
  for (let i = 0; i < w * h; i++) mask[i] = isSoil(data[i * 4], data[i * 4 + 1], data[i * 4 + 2]) ? 1 : 0;
  // Mở (loại nhiễu) rồi đóng (lấp lỗ)
  mask = morph(morph(mask, w, h, false), w, h, true);
  mask = morph(morph(mask, w, h, true), w, h, false);

  const seen = new Uint8Array(w * h);
  const comps: number[][] = [];
  for (let i = 0; i < w * h; i++) {
    if (!mask[i] || seen[i]) continue;
    const stack = [i];
    const comp: number[] = [];
    seen[i] = 1;
    while (stack.length) {
      const c = stack.pop()!;
      comp.push(c);
      const x = c % w, y = (c / w) | 0;
      const nb = [x > 0 ? c - 1 : -1, x < w - 1 ? c + 1 : -1, y > 0 ? c - w : -1, y < h - 1 ? c + w : -1];
      for (const n of nb) if (n >= 0 && mask[n] && !seen[n]) { seen[n] = 1; stack.push(n); }
    }
    comps.push(comp);
  }

  const total = w * h;
  const kept = comps
    .filter((c) => c.length >= total * 0.006)
    .sort((a, b) => b.length - a.length)
    .slice(0, 3);

  let areaSum = 0;
  const regions: Region[] = kept.map((comp, idx) => {
    const pts: Point[] = comp.map((c) => [((c % w) + 0.5) / w, (((c / w) | 0) + 0.5) / h]);
    const hull = convexHull(pts);
    const cx = hull.reduce((s, p) => s + p[0], 0) / hull.length;
    const cy = hull.reduce((s, p) => s + p[1], 0) / hull.length;
    const polygon: Point[] = hull.map(([x, y]) => [
      Math.min(1, Math.max(0, cx + (x - cx) * 1.08)),
      Math.min(1, Math.max(0, cy + (y - cy) * 1.08)),
    ]);
    const areaPercent = (comp.length / total) * 100;
    areaSum += areaPercent;
    const confidence = Math.min(0.97, 0.74 + 0.2 * Math.min(1, comp.length / (total * 0.08)) + ((idx * 7) % 5) / 100);
    return { id: idx + 1, label: `Vùng ${idx + 1}`, polygon, areaPercent, confidence };
  });

  return { regions, areaPercent: areaSum };
}

function presetRegions(preset: (typeof SAMPLE_PRESETS)[string]): { regions: Region[]; areaPercent: number } {
  const regions = preset.map((p, i) => ({
    id: i + 1,
    label: `Vùng ${i + 1}`,
    polygon: p.polygon,
    areaPercent: polygonAreaPercent(p.polygon),
    confidence: p.confidence,
  }));
  return { regions, areaPercent: regions.reduce((s, r) => s + r.areaPercent, 0) };
}

const wait = (ms: number) => new Promise((r) => setTimeout(r, ms));

export async function mockAnalyze(file: File, imageUrl: string): Promise<AnalysisResult> {
  const started = performance.now();
  const img = await loadImage(imageUrl);
  const preset = SAMPLE_PRESETS[file.name];
  const { regions, areaPercent } = preset
    ? presetRegions(preset)
    : detectRegions(img);
  await wait(3200); // giả lập thời gian suy luận của model

  const riskLevel = levelFromArea(areaPercent, regions.length);
  const confidence = regions.length
    ? regions.reduce((s, r) => s + r.confidence * r.areaPercent, 0) / areaPercent
    : 0.93;
  const area = areaPercent.toFixed(1);

  return {
    id: `AN-${Date.now().toString(36).toUpperCase()}`,
    imageUrl,
    fileName: file.name,
    riskLevel,
    confidence,
    affectedAreaPercent: areaPercent,
    regions,
    conclusion: conclusion(riskLevel, regions.length, area),
    recommendations: RECOMMENDATIONS[riskLevel],
    processingMs: Math.round(performance.now() - started),
    processedAt: new Date().toISOString(),
    verdict: regions.length ? "LANDSLIDE" : "NO_LANDSLIDE",
    probability: regions.length ? confidence : 1 - confidence,
    riskProbability: regions.length ? confidence : 1 - confidence,
    explanation:
      "Đây là kết quả giả lập: vùng khoanh được tìm theo màu đất/đá trên ảnh, không phải AI thật nên có thể khoanh nhầm (ví dụ nước sông đục cùng màu đất).",
    evidence: [],
    imageNotes: "Chế độ demo, chưa nối máy chủ AI (chưa đặt NEXT_PUBLIC_API_URL).",
    backupAi: false,
  };
}
