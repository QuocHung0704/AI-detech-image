"use client";

import { useState } from "react";
import { AlertTriangle, Columns2, Image as ImageIcon, ScanSearch } from "lucide-react";
import type { AnalysisResult, RegionKind } from "@/lib/types";
import { REGION_KINDS, regionKind } from "@/lib/riskLevels";

interface Props {
  result: AnalysisResult;
  /** Ảnh trước khi sạt lở (bản xem trước trên máy), có thì thêm chế độ xem hai ảnh cạnh nhau */
  beforeUrl?: string | null;
  activeId: number | null;
  onActive: (id: number | null) => void;
}

type View = "compare" | "original" | "overlay";

interface OverlayProps {
  result: AnalysisResult;
  opacity: number;
  activeId: number | null;
  onActive: (id: number | null) => void;
  compact?: boolean;
}

/** Ảnh hiện tại kèm các vùng AI khoanh */
function AnnotatedImage({ result, opacity, activeId, onActive, compact }: OverlayProps) {
  return (
    <div className="relative inline-block max-w-full">
      {/* eslint-disable-next-line @next/next/no-img-element */}
      <img src={result.imageUrl} alt={result.fileName} className={`block max-w-full rounded-2xl ${compact ? "max-h-[56vh]" : "max-h-[64vh]"}`} />
      <svg viewBox="0 0 1 1" preserveAspectRatio="none" className="absolute inset-0 h-full w-full overflow-visible">
        {result.regions.map((r) => {
          const pts = r.polygon.map((p) => p.join(",")).join(" ");
          const active = activeId === r.id;
          const kind = REGION_KINDS[regionKind(r)];
          return (
            <g key={r.id} onMouseEnter={() => onActive(r.id)} onMouseLeave={() => onActive(null)} className="cursor-pointer">
              <polygon points={pts} fill={kind.color} fillOpacity={(active ? opacity + 15 : opacity) / 100} className="transition-[fill-opacity]" />
              <polygon
                points={pts}
                fill="none"
                stroke={kind.color}
                strokeWidth={active ? 4 : 3}
                strokeDasharray="10 6"
                strokeLinejoin="round"
                vectorEffect="non-scaling-stroke"
                className="animate-dash"
                style={{ filter: `drop-shadow(0 0 6px rgba(${kind.rgb},0.9))` }}
              />
            </g>
          );
        })}
      </svg>
      {result.regions.map((r) => {
        const top = r.polygon.reduce((a, p) => (p[1] < a[1] ? p : a));
        const kind = REGION_KINDS[regionKind(r)];
        const x = Math.min(Math.max(top[0], 0), 1);
        const shiftX = x < 0.2 ? "translate-x-0" : x > 0.8 ? "-translate-x-full" : "-translate-x-1/2";
        return (
          <span
            key={r.id}
            style={{
              left: `${x * 100}%`,
              top: `${top[1] * 100}%`,
              background: kind.color,
              boxShadow: `0 4px 20px -4px rgba(${kind.rgb},0.9)`,
            }}
            className={`pointer-events-none absolute ${shiftX} ${top[1] < 0.08 ? "translate-y-1" : "-translate-y-[130%]"} whitespace-nowrap rounded-lg px-2 py-0.5 font-semibold text-white transition ${
              compact ? "text-[11px]" : "text-xs"
            } ${activeId === r.id ? "scale-110" : "opacity-90"}`}
          >
            {r.label} · {(r.confidence * 100).toFixed(0)}%
          </span>
        );
      })}
    </div>
  );
}

export default function ResultViewer({ result, beforeUrl, activeId, onActive }: Props) {
  const [view, setView] = useState<View>(beforeUrl ? "compare" : "overlay");
  const [opacity, setOpacity] = useState(30);
  const kinds = (Object.keys(REGION_KINDS) as RegionKind[]).filter((k) => result.regions.some((r) => regionKind(r) === k));
  const tabs: { id: View; label: string; icon: typeof ImageIcon }[] = [
    ...(beforeUrl ? [{ id: "compare" as const, label: "So sánh", icon: Columns2 }] : []),
    { id: "original", label: beforeUrl ? "Ảnh hiện tại" : "Ảnh gốc", icon: ImageIcon },
    { id: "overlay", label: "Khoanh vùng", icon: ScanSearch },
  ];
  const comparing = view === "compare" && !!beforeUrl;
  const showsRegions = view === "overlay" || comparing;

  return (
    <div className="glass ring-gradient self-start overflow-hidden rounded-[2rem] lg:sticky lg:top-24">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/5 px-4 py-3">
        <div className="flex rounded-full bg-black/40 p-1 text-sm ring-1 ring-white/5">
          {tabs.map((t) => (
            <button
              key={t.id}
              onClick={() => setView(t.id)}
              className={`flex items-center gap-1.5 rounded-full px-3 py-1.5 transition sm:px-4 ${
                view === t.id
                  ? t.id === "original"
                    ? "bg-white/10 text-white"
                    : "bg-red-500/20 text-red-100 ring-1 ring-red-400/30"
                  : "text-zinc-400 hover:text-white"
              }`}
            >
              <t.icon className="size-4" /> {t.label}
            </button>
          ))}
        </div>
        {showsRegions && (
          <label className="flex items-center gap-3 text-xs text-zinc-400">
            Độ đậm
            <input type="range" min={0} max={70} value={opacity} onChange={(e) => setOpacity(+e.target.value)} className="w-28" />
          </label>
        )}
      </div>

      {comparing ? (
        <div className="grid gap-3 bg-black/40 p-3 sm:grid-cols-2 sm:p-4">
          <figure className="flex flex-col items-center gap-2">
            <figcaption className="self-start rounded-full bg-black/60 px-2.5 py-0.5 text-xs font-medium text-cyan-200 ring-1 ring-cyan-400/30">
              Trước khi sạt lở
            </figcaption>
            <div className="grid flex-1 place-items-center">
              {/* eslint-disable-next-line @next/next/no-img-element */}
              <img src={beforeUrl} alt="Ảnh trước khi sạt lở" className="block max-h-[56vh] max-w-full rounded-2xl" />
            </div>
          </figure>
          <figure className="flex flex-col items-center gap-2">
            <figcaption className="self-start rounded-full bg-black/60 px-2.5 py-0.5 text-xs font-medium text-red-100 ring-1 ring-red-400/30">
              Hiện tại · AI khoanh vùng
            </figcaption>
            <div className="grid flex-1 place-items-center">
              <AnnotatedImage result={result} opacity={opacity} activeId={activeId} onActive={onActive} compact />
            </div>
          </figure>
        </div>
      ) : (
        <div className="grid place-items-center bg-black/40 p-3 sm:p-5">
          <div className="relative inline-block max-w-full">
            {view === "overlay" ? (
              <AnnotatedImage result={result} opacity={opacity} activeId={activeId} onActive={onActive} />
            ) : (
              // eslint-disable-next-line @next/next/no-img-element
              <img src={result.imageUrl} alt={result.fileName} className="block max-h-[64vh] max-w-full rounded-2xl" />
            )}
            <div className="hud-corners pointer-events-none absolute -inset-1.5 opacity-60" />
          </div>
        </div>
      )}

      {result.backupAi && result.regions.length > 0 && (
        <p className="flex items-start gap-2 border-t border-amber-500/20 bg-amber-500/10 px-5 py-2.5 text-xs leading-relaxed text-amber-200">
          <AlertTriangle className="mt-0.5 size-4 shrink-0" />
          <span>
            Vùng khoanh do AI dự phòng thực hiện (AI chính đang quá tải), có thể lệch vị trí so với chỗ sạt lở thật. Thử phân tích lại sau ít phút để có vùng
            khoanh chính xác hơn.
          </span>
        </p>
      )}

      {showsRegions && kinds.length > 0 && (
        <div className="flex flex-wrap gap-4 border-t border-white/5 px-5 py-2.5 text-xs text-zinc-400">
          {kinds.map((k) => (
            <span key={k} className="flex items-center gap-2">
              <span className="size-3 rounded-sm border-2" style={{ borderColor: REGION_KINDS[k].color, background: `rgba(${REGION_KINDS[k].rgb},0.3)` }} />
              {REGION_KINDS[k].label}
            </span>
          ))}
        </div>
      )}
    </div>
  );
}
