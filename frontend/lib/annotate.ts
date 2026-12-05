import type { Region } from "./types";
import { REGION_KINDS, regionKind } from "./riskLevels";

/** Vẽ ảnh + vùng khoanh (đỏ: đã sạt, cam: có nguy cơ) lên canvas (dùng cho tải PNG kết quả) */
export function renderAnnotated(
  img: HTMLImageElement,
  regions: Region[],
  maxWidth = img.naturalWidth,
  withLabels = true,
): HTMLCanvasElement {
  const scale = Math.min(1, maxWidth / img.naturalWidth);
  const w = Math.round(img.naturalWidth * scale);
  const h = Math.round(img.naturalHeight * scale);
  const canvas = document.createElement("canvas");
  canvas.width = w;
  canvas.height = h;
  const ctx = canvas.getContext("2d")!;
  ctx.drawImage(img, 0, 0, w, h);

  const lw = Math.max(2, w / 300);
  for (const r of regions) {
    const kind = REGION_KINDS[regionKind(r)];
    ctx.beginPath();
    r.polygon.forEach(([x, y], i) => (i ? ctx.lineTo(x * w, y * h) : ctx.moveTo(x * w, y * h)));
    ctx.closePath();
    ctx.fillStyle = `rgba(${kind.rgb},0.25)`;
    ctx.fill();
    ctx.lineWidth = lw;
    ctx.strokeStyle = kind.color;
    ctx.stroke();

    if (withLabels && w >= 400) {
      const top = r.polygon.reduce((a, p) => (p[1] < a[1] ? p : a));
      const fs = Math.round(Math.max(12, w / 60));
      ctx.font = `600 ${fs}px sans-serif`;
      const text = `${r.label} · ${(r.confidence * 100).toFixed(0)}%`;
      const tw = ctx.measureText(text).width + fs;
      const tx = Math.min(w - tw, Math.max(0, top[0] * w - tw / 2));
      const ty = Math.max(0, top[1] * h - fs * 1.9);
      ctx.fillStyle = kind.color;
      ctx.fillRect(tx, ty, tw, fs * 1.6);
      ctx.fillStyle = "#fff";
      ctx.fillText(text, tx + fs / 2, ty + fs * 1.15);
    }
  }
  return canvas;
}
