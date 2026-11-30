"use client";

import { useMemo, useState, useSyncExternalStore } from "react";
import Link from "next/link";
import { Activity, AlertOctagon, MapPin, Plus, Ruler, Clock } from "lucide-react";
import type { HistoryItem, RiskLevel } from "@/lib/types";
import { RISK_META, RISK_ORDER } from "@/lib/riskLevels";
import TiltCard from "./TiltCard";

const SAMPLE_HISTORY: HistoryItem[] = [
  { id: "AN-M4X2K1", fileName: "taluy-km142.jpg", thumbnail: "/samples/taluy-duong.svg", riskLevel: "CRITICAL", affectedAreaPercent: 31.4, regionCount: 2, processedAt: "2026-11-29T16:42", location: "QL6, Km142 — Hoà Bình" },
  { id: "AN-M4WQ9Z", fileName: "suon-nui-tram-tau.jpg", thumbnail: "/samples/doi-nui.svg", riskLevel: "HIGH", affectedAreaPercent: 13.7, regionCount: 1, processedAt: "2026-11-28T09:15", location: "Trạm Tấu — Yên Bái" },
  { id: "AN-M4VB7C", fileName: "ban-lang-flycam.jpg", thumbnail: "/samples/khu-dan-cu.svg", riskLevel: "MEDIUM", affectedAreaPercent: 6.9, regionCount: 1, processedAt: "2026-11-27T14:03", location: "Bát Xát — Lào Cai" },
  { id: "AN-M4TT3P", fileName: "deo-o-quy-ho.jpg", thumbnail: "/samples/doi-nui.svg", riskLevel: "LOW", affectedAreaPercent: 2.1, regionCount: 1, processedAt: "2026-11-25T07:50", location: "Đèo Ô Quy Hồ — Lai Châu" },
  { id: "AN-M4S81A", fileName: "taluy-hcm-tuyen.jpg", thumbnail: "/samples/taluy-duong.svg", riskLevel: "HIGH", affectedAreaPercent: 22.5, regionCount: 2, processedAt: "2026-11-24T11:27", location: "Đường Hồ Chí Minh — Quảng Nam" },
  { id: "AN-M4R0D6", fileName: "doi-che-thai-nguyen.jpg", thumbnail: "/samples/khu-dan-cu.svg", riskLevel: "NONE", affectedAreaPercent: 0, regionCount: 0, processedAt: "2026-11-22T15:10", location: "Đại Từ — Thái Nguyên" },
];

const KEY = "landslide-history";
let cache: { raw: string | null; val: HistoryItem[] } = { raw: null, val: [] };
const EMPTY: HistoryItem[] = [];

function getSnapshot(): HistoryItem[] {
  try {
    const raw = localStorage.getItem(KEY) ?? "[]";
    if (raw !== cache.raw) cache = { raw, val: JSON.parse(raw) };
    return cache.val;
  } catch {
    return EMPTY;
  }
}
const subscribe = (cb: () => void) => {
  window.addEventListener("storage", cb);
  return () => window.removeEventListener("storage", cb);
};

function fmt(iso: string) {
  const [d, t] = iso.split("T");
  const [y, m, day] = d.split("-");
  return `${t.slice(0, 5)} · ${day}/${m}/${y}`;
}

export default function HistoryClient() {
  const local = useSyncExternalStore(subscribe, getSnapshot, () => EMPTY);
  const [filter, setFilter] = useState<RiskLevel | "ALL">("ALL");

  const all = useMemo(
    () => [
      ...local.map((i) => {
        const d = new Date(i.processedAt);
        const p = (n: number) => String(n).padStart(2, "0");
        const localIso = `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T${p(d.getHours())}:${p(d.getMinutes())}`;
        return { ...i, processedAt: localIso, location: i.location ?? "Ảnh tải lên từ máy" };
      }),
      ...SAMPLE_HISTORY,
    ],
    [local],
  );
  const items = filter === "ALL" ? all : all.filter((i) => i.riskLevel === filter);
  const danger = all.filter((i) => i.riskLevel === "HIGH" || i.riskLevel === "CRITICAL").length;
  const avg = all.reduce((s, i) => s + i.affectedAreaPercent, 0) / all.length;
  const counts = RISK_ORDER.map((lv) => all.filter((i) => i.riskLevel === lv).length);
  const maxCount = Math.max(...counts, 1);

  const stats = [
    { icon: Activity, label: "Lượt phân tích", value: all.length, tone: "from-emerald-400/20" },
    { icon: AlertOctagon, label: "Cảnh báo cao / rất cao", value: danger, tone: "from-red-500/25", accent: true },
    { icon: Ruler, label: "Diện tích ảnh hưởng TB", value: `${avg.toFixed(1)}%`, tone: "from-amber-400/20" },
    { icon: MapPin, label: "Khu vực giám sát", value: new Set(all.map((i) => i.location)).size, tone: "from-cyan-400/20" },
  ];

  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 sm:py-14">
      <div className="mb-10 flex flex-wrap items-end justify-between gap-4">
        <div className="animate-fade-up">
          <p className="text-xs font-medium uppercase tracking-[0.18em] text-emerald-300">Lịch sử</p>
          <h1 className="mt-2 text-3xl font-bold tracking-tight sm:text-[2.6rem] sm:leading-tight">
            Các lần <span className="text-gradient">phân tích</span>
          </h1>
        </div>
        <Link href="/analyze" className="btn-primary py-2.5 text-sm">
          <Plus className="size-4" /> Phân tích mới
        </Link>
      </div>

      <div className="grid gap-4 lg:grid-cols-[2fr_1fr]">
        <div className="grid grid-cols-2 gap-4">
          {stats.map((s) => (
            <div key={s.label} className={`glass relative overflow-hidden rounded-3xl bg-linear-to-br ${s.tone} to-transparent p-5`}>
              <s.icon className={`size-5 ${s.accent ? "text-red-300" : "text-zinc-400"}`} />
              <p className={`mt-4 text-3xl font-bold tabular-nums tracking-tight sm:text-4xl ${s.accent ? "text-red-200" : ""}`}>{s.value}</p>
              <p className="mt-1 text-xs text-zinc-400 sm:text-sm">{s.label}</p>
            </div>
          ))}
        </div>
        <div className="glass rounded-3xl p-6">
          <p className="text-sm font-semibold">Phân bố mức độ</p>
          <div className="mt-6 flex h-36 items-end gap-3">
            {RISK_ORDER.map((lv, i) => (
              <div key={lv} className="flex flex-1 flex-col items-center gap-2">
                <span className="text-xs tabular-nums text-zinc-400">{counts[i]}</span>
                <div
                  className="w-full rounded-t-lg"
                  style={{
                    height: `${Math.max(6, (counts[i] / maxCount) * 96)}px`,
                    background: `linear-gradient(180deg, ${RISK_META[lv].color}, ${RISK_META[lv].color}22)`,
                    boxShadow: `0 0 20px -6px ${RISK_META[lv].color}`,
                  }}
                />
                <span className="text-[10px] text-zinc-500">{RISK_META[lv].short}</span>
              </div>
            ))}
          </div>
        </div>
      </div>

      <div className="mt-10 flex flex-wrap gap-2">
        {(["ALL", ...RISK_ORDER] as const).map((lv) => (
          <button
            key={lv}
            onClick={() => setFilter(lv)}
            className={`rounded-full px-4 py-1.5 text-sm ring-1 transition ${
              filter === lv ? "bg-white font-semibold text-ink ring-white" : "bg-white/[0.02] text-zinc-400 ring-white/10 hover:text-white"
            }`}
          >
            {lv === "ALL" ? "Tất cả" : RISK_META[lv].short}
          </button>
        ))}
      </div>

      <div className="mt-6 grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
        {items.map((i) => {
          const meta = RISK_META[i.riskLevel];
          return (
            <TiltCard key={i.id} max={6} className="glass group overflow-hidden rounded-3xl">
              <div className="relative aspect-[3/2] overflow-hidden bg-black">
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img src={i.thumbnail} alt={i.fileName} className="h-full w-full object-cover transition-transform duration-700 group-hover:scale-110" />
                <div className="absolute inset-0 bg-linear-to-t from-black/80 via-black/10 to-transparent" />
                <span className="absolute left-3 top-3 inline-flex items-center gap-1.5 rounded-full bg-black/70 px-2.5 py-1 text-xs font-semibold ring-1 ring-white/15 backdrop-blur-md" style={{ color: meta.color }}><span className="size-1.5 rounded-full" style={{ background: meta.color, boxShadow: `0 0 8px ${meta.color}` }} />{meta.label}</span>
                <span className="absolute bottom-3 left-4 font-mono text-[11px] text-zinc-300">{i.id}</span>
              </div>
              <div className="p-5">
                <p className="truncate font-semibold">{i.location}</p>
                <p className="mt-0.5 truncate text-sm text-zinc-500">{i.fileName}</p>
                <div className="mt-4 flex items-center justify-between border-t border-white/5 pt-4 text-sm">
                  <span className="text-zinc-400">
                    {i.regionCount} vùng · <span className="font-semibold" style={{ color: meta.color }}>{i.affectedAreaPercent.toFixed(1)}%</span>
                  </span>
                  <span className="flex items-center gap-1.5 tabular-nums text-zinc-500">
                    <Clock className="size-3.5" /> {fmt(i.processedAt)}
                  </span>
                </div>
              </div>
            </TiltCard>
          );
        })}
        {items.length === 0 && (
          <p className="col-span-full rounded-3xl border border-dashed border-white/10 py-16 text-center text-zinc-500">Không có lần phân tích nào ở mức này.</p>
        )}
      </div>
    </div>
  );
}
