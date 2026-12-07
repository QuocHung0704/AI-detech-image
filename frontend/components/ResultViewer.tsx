"use client";

import { useState } from "react";
import { History, Image as ImageIcon, ScanSearch } from "lucide-react";
import type { AnalysisResult, RegionKind } from "@/lib/types";
import { REGION_KINDS, regionKind } from "@/lib/riskLevels";

interface Props {
  result: AnalysisResult;
  /** Ảnh trước khi sạt lở (bản xem trước trên máy), có thì hiện thêm tab "Ảnh trước" */
  beforeUrl?: string | null;
  activeId: number | null;
  onActive: (id: number | null) => void;
}

type View = "before" | "original" | "overlay";

export default function ResultViewer({ result, beforeUrl, activeId, onActive }: Props) {
  const [view, setView] = useState<View>("overlay");
  const [opacity, setOpacity] = useState(30);
  const tabs: { id: View; label: string; icon: typeof ImageIcon }[] = [
    ...(beforeUrl ? [{ id: "before" as const, label: "Ảnh trước", icon: History }] : []),
    { id: "original", label: beforeUrl ? "Ảnh hiện tại" : "Ảnh gốc", icon: ImageIcon },
    { id: "overlay", label: "Khoanh vùng", icon: ScanSearch },
  ];
  const showBefore = view === "before" && !!beforeUrl;
  const kinds = (Object.keys(REGION_KINDS) as RegionKind[]).filter((k) => result.regions.some((r) => regionKind(r) === k));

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
                  ? t.id === "overlay"
                    ? "bg-red-500/20 text-red-100 ring-1 ring-red-400/30"
                    : "bg-white/10 text-white"
                  : "text-zinc-400 hover:text-white"
              }`}
            >
              <t.icon className="size-4" /> {t.label}
            </button>
          ))}
        </div>
        {view === "overlay" && (
          <label className="flex items-center gap-3 text-xs text-zinc-400">
            Độ đậm
            <input type="range" min={0} max={70} value={opacity} onChange={(e) => setOpacity(+e.target.value)} className="w-28" />
          </label>
        )}
      </div>

      <div className="grid place-items-center bg-black/40 p-3 sm:p-5">
        <div className="relative inline-block max-w-full">
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img
            src={showBefore ? beforeUrl : result.imageUrl}
            alt={showBefore ? "Ảnh trước khi sạt lở" : result.fileName}
            className="block max-h-[64vh] max-w-full rounded-2xl"
          />
          {showBefore && (
            <span className="pointer-events-none absolute left-3 top-3 rounded-full bg-black/70 px-2.5 py-1 text-xs font-medium text-cyan-200 ring-1 ring-cyan-400/30">
              Trước khi sạt lở
            </span>
          )}
          {view === "overlay" && (
            <>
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
                return (
                  <span
                    key={r.id}
                    style={{
                      left: `${top[0] * 100}%`,
                      top: `${top[1] * 100}%`,
                      background: kind.color,
                      boxShadow: `0 4px 20px -4px rgba(${kind.rgb},0.9)`,
                    }}
                    className={`pointer-events-none absolute -translate-x-1/2 ${top[1] < 0.08 ? "translate-y-1" : "-translate-y-[130%]"} whitespace-nowrap rounded-lg px-2 py-0.5 text-xs font-semibold text-white transition ${
                      activeId === r.id ? "scale-110" : "opacity-90"
                    }`}
                  >
                    {r.label} · {(r.confidence * 100).toFixed(0)}%
                  </span>
                );
              })}
            </>
          )}
          <div className="hud-corners pointer-events-none absolute -inset-1.5 opacity-60" />
        </div>
      </div>
      {view === "overlay" && kinds.length > 0 && (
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
