"use client";

import { useEffect, useState } from "react";
import { Check, Loader2 } from "lucide-react";

const STEPS = [
  { t: "Tiền xử lý & chuẩn hoá ảnh", d: "Cân bằng sáng, khử nhiễu" },
  { t: "Trích xuất đặc trưng địa hình", d: "Kết cấu, màu sắc, độ dốc" },
  { t: "Phân đoạn vùng sạt lở", d: "Mô hình segmentation" },
  { t: "Đánh giá mức độ & kết luận", d: "Tính diện tích, phân cấp" },
];

export default function AnalysisProgress({ imageUrl }: { imageUrl: string }) {
  const [pct, setPct] = useState(0);
  const step = Math.min(STEPS.length - 1, Math.floor((pct / 100) * STEPS.length));

  useEffect(() => {
    const start = Date.now();
    const id = setInterval(() => setPct(Math.min(97, ((Date.now() - start) / 3200) * 100)), 50);
    return () => clearInterval(id);
  }, []);

  const R = 52;
  const circ = 2 * Math.PI * R;

  return (
    <div className="grid gap-6 lg:grid-cols-[1.5fr_1fr]">
      <div className="glass ring-gradient relative overflow-hidden rounded-[2rem] p-3">
        <div className="relative overflow-hidden rounded-[1.5rem] bg-black">
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img src={imageUrl} alt="Ảnh đang phân tích" className="mx-auto max-h-[64vh] w-full object-contain opacity-60 saturate-50" />
          <div className="grid-bg absolute inset-0" />
          {/* Radar quét */}
          <div className="absolute left-1/2 top-1/2 aspect-square w-[140%] -translate-x-1/2 -translate-y-1/2 animate-spin-slow rounded-full bg-[conic-gradient(from_0deg,transparent_0deg,rgba(52,211,153,0.28)_40deg,transparent_60deg)]" />
          <div className="absolute inset-x-0 h-28 -translate-y-1/2 animate-scan bg-linear-to-b from-transparent via-emerald-400/25 to-transparent">
            <div className="absolute inset-x-0 top-1/2 h-0.5 bg-emerald-300 shadow-[0_0_24px_6px_rgba(52,211,153,0.6)]" />
          </div>
          <div className="hud-corners pointer-events-none absolute inset-4" />
          <p className="absolute left-6 top-6 font-mono text-[11px] tracking-wider text-emerald-300">● ĐANG QUÉT · {Math.round(pct)}%</p>
        </div>
      </div>

      <div className="glass flex flex-col rounded-[2rem] p-7">
        <div className="flex items-center gap-5">
          <svg viewBox="0 0 120 120" className="size-28 -rotate-90">
            <circle cx="60" cy="60" r={R} fill="none" stroke="rgba(255,255,255,0.07)" strokeWidth="9" />
            <circle
              cx="60"
              cy="60"
              r={R}
              fill="none"
              stroke="url(#pg)"
              strokeWidth="9"
              strokeLinecap="round"
              strokeDasharray={`${(pct / 100) * circ} ${circ}`}
            />
            <defs>
              <linearGradient id="pg" x1="0" y1="0" x2="1" y2="1">
                <stop offset="0" stopColor="#6ee7b7" />
                <stop offset="1" stopColor="#22d3ee" />
              </linearGradient>
            </defs>
          </svg>
          <div>
            <p className="text-sm text-zinc-400">AI đang phân tích</p>
            <p className="text-5xl font-bold tabular-nums tracking-tight">{Math.round(pct)}%</p>
          </div>
        </div>

        <ol className="mt-8 space-y-1">
          {STEPS.map((s, i) => (
            <li
              key={s.t}
              className={`flex items-center gap-3.5 rounded-2xl px-3 py-3 transition ${i === step ? "bg-white/[0.05]" : ""} ${i > step ? "opacity-40" : ""}`}
            >
              <span
                className={`grid size-8 shrink-0 place-items-center rounded-full text-xs ring-1 ${
                  i < step ? "bg-emerald-400 text-ink ring-emerald-400" : "ring-white/20"
                }`}
              >
                {i < step ? <Check className="size-4" strokeWidth={3} /> : i === step ? <Loader2 className="size-4 animate-spin text-emerald-300" /> : i + 1}
              </span>
              <span>
                <span className="block text-sm font-medium">{s.t}</span>
                <span className="block text-xs text-zinc-500">{s.d}</span>
              </span>
            </li>
          ))}
        </ol>
      </div>
    </div>
  );
}
