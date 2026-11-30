"use client";

import { AlertTriangle, CheckCircle2, Clock, Crosshair, Layers, ShieldAlert, Lightbulb, Brain } from "lucide-react";
import type { AnalysisResult } from "@/lib/types";
import { RISK_META, RISK_ORDER } from "@/lib/riskLevels";

interface Props {
  result: AnalysisResult;
  activeId: number | null;
  onActive: (id: number | null) => void;
}

function Gauge({ value, color }: { value: number; color: string }) {
  // Nửa vòng tròn, thang 0–40% diện tích
  const pct = Math.min(1, value / 40);
  const len = Math.PI * 80;
  return (
    <svg viewBox="0 0 200 118" className="w-full max-w-[210px]">
      <defs>
        <linearGradient id="gg" x1="0" x2="1">
          <stop offset="0" stopColor={color} stopOpacity="0.5" />
          <stop offset="1" stopColor={color} />
        </linearGradient>
        <filter id="glow" x="-20%" y="-20%" width="140%" height="140%">
          <feGaussianBlur stdDeviation="4" />
        </filter>
      </defs>
      <path d="M20 100 A80 80 0 0 1 180 100" fill="none" stroke="rgba(255,255,255,0.07)" strokeWidth="14" strokeLinecap="round" />
      <path d="M20 100 A80 80 0 0 1 180 100" fill="none" stroke={color} strokeWidth="14" strokeLinecap="round" strokeDasharray={`${len * pct} ${len}`} filter="url(#glow)" opacity="0.6" />
      <path
        d="M20 100 A80 80 0 0 1 180 100"
        fill="none"
        stroke="url(#gg)"
        strokeWidth="14"
        strokeLinecap="round"
        strokeDasharray={`${len * pct} ${len}`}
        style={{ transition: "stroke-dasharray 1s ease-out" }}
      />
      <text x="100" y="88" textAnchor="middle" fill="#ffffff" fontSize="30" fontWeight="700">
        {value.toFixed(1)}%
      </text>
      <text x="100" y="110" textAnchor="middle" fill="#a1a1aa" fontSize="11">
        diện tích ảnh hưởng
      </text>
    </svg>
  );
}

export default function RiskSummary({ result, activeId, onActive }: Props) {
  const meta = RISK_META[result.riskLevel];
  const levelIdx = RISK_ORDER.indexOf(result.riskLevel);
  const Icon = result.riskLevel === "NONE" ? CheckCircle2 : result.riskLevel === "CRITICAL" ? ShieldAlert : AlertTriangle;

  return (
    <div className="space-y-4">
      <div className="glass relative overflow-hidden rounded-[2rem] p-6">
        <div className="absolute -right-16 -top-16 size-56 rounded-full blur-[70px]" style={{ background: `${meta.color}40` }} />
        <div className="relative flex items-start justify-between gap-3">
          <div className="min-w-0">
            <p className="text-xs uppercase tracking-[0.16em] text-zinc-400">Kết luận mức độ</p>
            <span className={`mt-3 inline-flex items-center gap-2 rounded-full px-3.5 py-1.5 text-[15px] font-semibold ring-1 ${meta.badge}`}>
              <Icon className="size-5" /> {meta.label}
            </span>
            <p className="mt-3 text-xs text-zinc-400">{meta.description}</p>
          </div>
          <Gauge value={result.affectedAreaPercent} color={meta.color} />
        </div>

        <div className="relative mt-5 grid grid-cols-5 gap-1.5">
          {RISK_ORDER.map((lv, i) => (
            <div key={lv}>
              <div
                className="h-1.5 rounded-full"
                style={{
                  background: i <= levelIdx ? RISK_META[lv].color : "rgba(255,255,255,0.08)",
                  boxShadow: i === levelIdx ? `0 0 12px ${RISK_META[lv].color}` : undefined,
                }}
              />
              <p className={`mt-1.5 text-[10px] sm:text-[11px] ${i === levelIdx ? "font-semibold text-white" : "text-zinc-500"}`}>{RISK_META[lv].short}</p>
            </div>
          ))}
        </div>

        <div className="relative mt-5 grid grid-cols-3 gap-2.5 text-center">
          {[
            { icon: Layers, label: "Số vùng", value: result.regions.length },
            { icon: Crosshair, label: "Độ tin cậy", value: `${(result.confidence * 100).toFixed(1)}%` },
            { icon: Clock, label: "Thời gian", value: `${(result.processingMs / 1000).toFixed(1)}s` },
          ].map((s) => (
            <div key={s.label} className="rounded-2xl bg-black/30 px-2 py-3 ring-1 ring-white/5">
              <s.icon className="mx-auto size-4 text-zinc-500" />
              <p className="mt-1 text-lg font-semibold tabular-nums">{s.value}</p>
              <p className="text-[11px] text-zinc-500">{s.label}</p>
            </div>
          ))}
        </div>
      </div>

      <div className="glass rounded-[2rem] p-6">
        <h3 className="flex items-center gap-2 font-semibold">
          <Brain className="size-4 text-emerald-300" /> Nhận định của AI
        </h3>
        <p className="mt-2.5 text-sm leading-relaxed text-zinc-300">{result.conclusion}</p>

        <h3 className="mt-6 flex items-center gap-2 font-semibold">
          <Lightbulb className="size-4 text-amber-300" /> Khuyến nghị
        </h3>
        <ul className="mt-3 space-y-2">
          {result.recommendations.map((r, i) => (
            <li key={r} className="flex gap-3 rounded-xl bg-white/[0.02] px-3 py-2.5 text-sm text-zinc-300 ring-1 ring-white/5">
              <span className="grid size-5 shrink-0 place-items-center rounded-full text-[11px] font-bold text-ink" style={{ background: meta.color }}>
                {i + 1}
              </span>
              {r}
            </li>
          ))}
        </ul>
      </div>

      {result.regions.length > 0 && (
        <div className="glass rounded-[2rem] p-6">
          <h3 className="font-semibold">Chi tiết vùng phát hiện</h3>
          <ul className="mt-3 space-y-1.5">
            {result.regions.map((r) => (
              <li
                key={r.id}
                onMouseEnter={() => onActive(r.id)}
                onMouseLeave={() => onActive(null)}
                className={`rounded-xl px-3 py-2.5 text-sm transition ${activeId === r.id ? "bg-red-500/10 ring-1 ring-red-400/30" : "hover:bg-white/[0.03]"}`}
              >
                <div className="flex items-center justify-between gap-3">
                  <span className="flex items-center gap-2.5 font-medium">
                    <span className="size-3 rounded-sm border-2 border-red-500 bg-red-500/30" />
                    {r.label}
                  </span>
                  <span className="tabular-nums text-zinc-300">{(r.confidence * 100).toFixed(0)}% tin cậy</span>
                </div>
                <div className="mt-2 flex items-center gap-3">
                  <div className="h-1 flex-1 overflow-hidden rounded-full bg-white/5">
                    <div className="h-full rounded-full bg-linear-to-r from-red-500 to-orange-400" style={{ width: `${Math.min(100, (r.areaPercent / 40) * 100)}%` }} />
                  </div>
                  <span className="w-24 text-right text-xs tabular-nums text-zinc-500">{r.areaPercent.toFixed(1)}% diện tích</span>
                </div>
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}
