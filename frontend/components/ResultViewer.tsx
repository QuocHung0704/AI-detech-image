"use client";

import { useState } from "react";
import { Box, Image as ImageIcon, ScanSearch } from "lucide-react";
import type { AnalysisResult } from "@/lib/types";
import { Result3D } from "./Scenes";

interface Props {
  result: AnalysisResult;
  activeId: number | null;
  onActive: (id: number | null) => void;
}

type View = "original" | "overlay" | "3d";

const TABS: { id: View; label: string; icon: typeof Box }[] = [
  { id: "original", label: "Ảnh gốc", icon: ImageIcon },
  { id: "overlay", label: "Khoanh vùng", icon: ScanSearch },
  { id: "3d", label: "Mô hình 3D", icon: Box },
];

export default function ResultViewer({ result, activeId, onActive }: Props) {
  const [view, setView] = useState<View>("overlay");
  const [opacity, setOpacity] = useState(30);

  return (
    <div className="glass ring-gradient self-start overflow-hidden rounded-[2rem] lg:sticky lg:top-24">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/5 px-4 py-3">
        <div className="flex rounded-full bg-black/40 p-1 text-sm ring-1 ring-white/5">
          {TABS.map((t) => (
            <button
              key={t.id}
              onClick={() => setView(t.id)}
              className={`flex items-center gap-1.5 rounded-full px-3 py-1.5 transition sm:px-4 ${
                view === t.id
                  ? t.id === "overlay"
                    ? "bg-red-500/20 text-red-100 ring-1 ring-red-400/30"
                    : t.id === "3d"
                      ? "bg-cyan-400/15 text-cyan-100 ring-1 ring-cyan-300/30"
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

      {view === "3d" ? (
        <div className="bg-[radial-gradient(ellipse_at_50%_30%,rgba(34,211,238,0.08),transparent_65%)]">
          <Result3D imageUrl={result.imageUrl} regions={result.regions} />
        </div>
      ) : (
        <div className="grid place-items-center bg-black/40 p-3 sm:p-5">
          <div className="relative inline-block max-w-full">
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img src={result.imageUrl} alt={result.fileName} className="block max-h-[64vh] max-w-full rounded-2xl" />
            {view === "overlay" && (
              <>
                <svg viewBox="0 0 1 1" preserveAspectRatio="none" className="absolute inset-0 h-full w-full overflow-visible">
                  {result.regions.map((r) => {
                    const pts = r.polygon.map((p) => p.join(",")).join(" ");
                    const active = activeId === r.id;
                    return (
                      <g key={r.id} onMouseEnter={() => onActive(r.id)} onMouseLeave={() => onActive(null)} className="cursor-pointer">
                        <polygon points={pts} fill="#ef4444" fillOpacity={(active ? opacity + 15 : opacity) / 100} className="transition-[fill-opacity]" />
                        <polygon
                          points={pts}
                          fill="none"
                          stroke="#ef4444"
                          strokeWidth={active ? 4 : 3}
                          strokeDasharray="10 6"
                          strokeLinejoin="round"
                          vectorEffect="non-scaling-stroke"
                          className="animate-dash drop-shadow-[0_0_6px_rgba(239,68,68,0.9)]"
                        />
                      </g>
                    );
                  })}
                </svg>
                {result.regions.map((r) => {
                  const top = r.polygon.reduce((a, p) => (p[1] < a[1] ? p : a));
                  return (
                    <span
                      key={r.id}
                      style={{ left: `${top[0] * 100}%`, top: `${top[1] * 100}%` }}
                      className={`pointer-events-none absolute -translate-x-1/2 ${top[1] < 0.08 ? "translate-y-1" : "-translate-y-[130%]"} whitespace-nowrap rounded-lg px-2 py-0.5 text-xs font-semibold text-white shadow-[0_4px_20px_-4px_rgba(239,68,68,0.9)] transition ${
                        activeId === r.id ? "scale-110 bg-red-500" : "bg-red-500/90"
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
      )}
    </div>
  );
}
