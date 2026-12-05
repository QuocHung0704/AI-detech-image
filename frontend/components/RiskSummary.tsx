"use client";

import { AlertTriangle, CheckCircle2, Clock, Layers, Mountain, ShieldAlert, ShieldCheck, Lightbulb, Brain, HelpCircle, ImageOff, Info, Search, TrendingUp } from "lucide-react";
import type { AnalysisResult, Evidence } from "@/lib/types";
import { REGION_KINDS, RISK_META, RISK_ORDER, regionKind } from "@/lib/riskLevels";

interface Props {
  result: AnalysisResult;
  activeId: number | null;
  onActive: (id: number | null) => void;
}

/** Nửa vòng tròn, value là phần trăm 0–100 */
function Gauge({ value, label, color }: { value: number | null; label: string; color: string }) {
  const pct = value == null ? 0 : Math.min(1, Math.max(0, value / 100));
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
        {value == null ? "—" : `${Math.round(value)}%`}
      </text>
      <text x="100" y="110" textAnchor="middle" fill="#a1a1aa" fontSize="11">
        {label}
      </text>
    </svg>
  );
}

const EVIDENCE_GROUPS: { key: string; title: string; icon: typeof TrendingUp; tone: string; match: (e: Evidence) => boolean }[] = [
  { key: "raises", title: "Yếu tố làm tăng nguy cơ", icon: TrendingUp, tone: "text-orange-300", match: (e) => e.effect === "RAISES" },
  { key: "lowers", title: "Yếu tố giúp ổn định", icon: ShieldCheck, tone: "text-emerald-300", match: (e) => e.effect === "LOWERS" },
  { key: "other", title: "Dấu hiệu nhìn thấy trong ảnh", icon: Search, tone: "text-zinc-400", match: (e) => e.effect !== "RAISES" && e.effect !== "LOWERS" },
];

const NOT_APPLICABLE_META = {
  label: "Không đánh giá được",
  badge: "bg-zinc-500/15 text-zinc-300 ring-zinc-500/30",
  color: "#71717a",
  description: "Ảnh không phải ảnh địa hình hoặc hiện trường",
};

export default function RiskSummary({ result, activeId, onActive }: Props) {
  const notApplicable = result.verdict === "NOT_APPLICABLE";
  const uncertain = result.verdict === "UNCERTAIN";
  const meta = notApplicable ? { ...RISK_META.NONE, ...NOT_APPLICABLE_META } : RISK_META[result.riskLevel];
  const levelIdx = notApplicable ? -1 : RISK_ORDER.indexOf(result.riskLevel);
  const Icon = notApplicable
    ? ImageOff
    : result.riskLevel === "NONE"
      ? CheckCircle2
      : result.riskLevel === "CRITICAL"
        ? ShieldAlert
        : AlertTriangle;
  const evidence = result.evidence ?? [];
  const regionOf = (id: number | null) => result.regions.find((r) => r.id === id) ?? null;
  const riskPercent = notApplicable ? null : (result.riskProbability ?? result.probability) * 100;

  return (
    <div className="space-y-4">
      <div className="glass relative overflow-hidden rounded-[2rem] p-6">
        <div className="absolute -right-16 -top-16 size-56 rounded-full blur-[70px]" style={{ background: `${meta.color}40` }} />
        <div className="relative flex items-start justify-between gap-3">
          <div className="min-w-0">
            <p className="text-xs uppercase tracking-[0.16em] text-zinc-400">Dự đoán nguy cơ sạt lở</p>
            <span className={`mt-3 inline-flex items-center gap-2 rounded-full px-3.5 py-1.5 text-[15px] font-semibold ring-1 ${meta.badge}`}>
              <Icon className="size-5" /> {meta.label}
            </span>
            {uncertain && (
              <span className="ml-2 mt-3 inline-flex items-center gap-1.5 rounded-full bg-amber-500/10 px-2.5 py-1 text-xs font-medium text-amber-200 ring-1 ring-amber-500/25">
                <HelpCircle className="size-3.5" /> AI chưa chắc chắn
              </span>
            )}
            <p className="mt-3 text-xs text-zinc-400">{meta.description}</p>
          </div>
          <Gauge value={riskPercent} label="khả năng xảy ra sạt lở" color={meta.color} />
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
            { icon: Mountain, label: "Diện tích đã sạt", value: notApplicable ? "—" : `${result.affectedAreaPercent.toFixed(1)}%` },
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

      {(result.explanation || evidence.length > 0 || result.imageNotes) && (
        <div className="glass rounded-[2rem] p-6">
          <h3 className="flex items-center gap-2 font-semibold">
            <Search className="size-4 text-cyan-300" /> Vì sao AI kết luận như vậy
          </h3>
          {result.explanation && <p className="mt-2.5 text-sm leading-relaxed text-zinc-300">{result.explanation}</p>}

          {EVIDENCE_GROUPS.map((g) => {
            const items = evidence.filter(g.match);
            if (items.length === 0) return null;
            return (
              <div key={g.key}>
                <p className={`mt-5 flex items-center gap-1.5 text-xs uppercase tracking-[0.14em] ${g.tone}`}>
                  <g.icon className="size-3.5" /> {g.title}
                </p>
                <ul className="mt-2.5 space-y-2">
                  {items.map((e, i) => {
                    const region = e.regionId != null ? regionOf(e.regionId) : null;
                    const kind = region ? REGION_KINDS[regionKind(region)] : null;
                    const active = region != null && activeId === region.id;
                    return (
                      <li
                        key={`${i}-${e.sign}`}
                        onMouseEnter={region ? () => onActive(region.id) : undefined}
                        onMouseLeave={region ? () => onActive(null) : undefined}
                        style={active && kind ? { background: `rgba(${kind.rgb},0.1)`, boxShadow: `inset 0 0 0 1px rgba(${kind.rgb},0.35)` } : undefined}
                        className={`rounded-xl px-3 py-2.5 text-sm ring-1 transition ${active ? "ring-transparent" : "bg-white/[0.02] ring-white/5"} ${region ? "cursor-pointer" : ""}`}
                      >
                        <div className="flex items-start justify-between gap-3">
                          <span className="font-medium text-zinc-100">{e.sign}</span>
                          {region && kind && (
                            <span
                              className="shrink-0 rounded-md px-1.5 py-0.5 text-[11px] font-medium text-white"
                              style={{ background: `rgba(${kind.rgb},0.2)`, boxShadow: `inset 0 0 0 1px rgba(${kind.rgb},0.35)` }}
                            >
                              {region.label}
                            </span>
                          )}
                        </div>
                        {e.detail && <p className="mt-1 text-zinc-400">{e.detail}</p>}
                      </li>
                    );
                  })}
                </ul>
              </div>
            );
          })}

          {result.imageNotes && (
            <p className="mt-5 flex gap-2.5 rounded-xl bg-black/30 px-3 py-2.5 text-xs leading-relaxed text-zinc-400 ring-1 ring-white/5">
              <Info className="mt-0.5 size-3.5 shrink-0 text-zinc-500" />
              <span>
                <span className="font-medium text-zinc-300">Về ảnh: </span>
                {result.imageNotes}
              </span>
            </p>
          )}
        </div>
      )}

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
          <h3 className="font-semibold">Chi tiết vùng khoanh</h3>
          <ul className="mt-3 space-y-1.5">
            {result.regions.map((r) => {
              const kind = REGION_KINDS[regionKind(r)];
              const active = activeId === r.id;
              return (
                <li
                  key={r.id}
                  onMouseEnter={() => onActive(r.id)}
                  onMouseLeave={() => onActive(null)}
                  style={active ? { background: `rgba(${kind.rgb},0.1)`, boxShadow: `inset 0 0 0 1px rgba(${kind.rgb},0.35)` } : undefined}
                  className={`rounded-xl px-3 py-2.5 text-sm transition ${active ? "" : "hover:bg-white/[0.03]"}`}
                >
                  <div className="flex items-center justify-between gap-3">
                    <span className="flex min-w-0 items-center gap-2.5 font-medium">
                      <span className="size-3 shrink-0 rounded-sm border-2" style={{ borderColor: kind.color, background: `rgba(${kind.rgb},0.3)` }} />
                      <span className="truncate">{r.label}</span>
                      <span className="shrink-0 text-[11px] font-normal" style={{ color: kind.color }}>
                        {kind.label}
                      </span>
                    </span>
                    <span className="shrink-0 tabular-nums text-zinc-300">{(r.confidence * 100).toFixed(0)}% tin cậy</span>
                  </div>
                  <div className="mt-2 flex items-center gap-3">
                    <div className="h-1 flex-1 overflow-hidden rounded-full bg-white/5">
                      <div className="h-full rounded-full" style={{ width: `${Math.min(100, (r.areaPercent / 40) * 100)}%`, background: kind.color }} />
                    </div>
                    <span className="w-24 text-right text-xs tabular-nums text-zinc-500">{r.areaPercent.toFixed(1)}% diện tích</span>
                  </div>
                  {r.reason && <p className="mt-2 text-xs leading-relaxed text-zinc-400">{r.reason}</p>}
                </li>
              );
            })}
          </ul>
        </div>
      )}
    </div>
  );
}
