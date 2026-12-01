import Image from "next/image";
import mudCreek from "@/public/samples/mud-creek.jpg";
import TiltCard from "./TiltCard";
import { RISK_META, RISK_ORDER } from "@/lib/riskLevels";
import { SAMPLE_PRESETS, polygonAreaPercent } from "@/lib/samplePresets";

/**
 * Hero trang chủ: ảnh thật (USGS, public domain — sạt lở Mud Creek, California)
 * + lớp AI khoanh vùng. Không dùng WebGL nên chạy được trên mọi máy.
 */
const HERO = SAMPLE_PRESETS["mud-creek-flycam.jpg"][0];
const POINTS = HERO.polygon.map((p) => p.join(",")).join(" ");
const AREA = polygonAreaPercent(HERO.polygon);
const LEVEL = "CRITICAL" as const;

export default function HeroPhoto() {
  const meta = RISK_META[LEVEL];
  return (
    <div className="relative animate-fade-up [animation-delay:150ms]">
      <div className="absolute -inset-6 -z-10 rounded-[3rem] bg-linear-to-tr from-emerald-500/20 via-cyan-500/10 to-red-500/20 blur-3xl" />
      <TiltCard max={6} className="rounded-[2rem]">
        <div className="ring-gradient relative aspect-[960/706] overflow-hidden rounded-[2rem] bg-black shadow-[0_30px_80px_-30px_rgba(0,0,0,0.9)]">
          <div className="absolute inset-0 origin-[46%_45%] animate-kenburns">
          <Image
            src={mudCreek}
            alt="Ảnh flycam vùng sạt lở Mud Creek, California"
            priority
            placeholder="blur"
            sizes="(min-width: 1024px) 640px, 100vw"
            className="absolute inset-0 h-full w-full object-cover"
          />
          {/* Vùng AI khoanh */}
          <svg viewBox="0 0 1 1" preserveAspectRatio="none" className="absolute inset-0 h-full w-full">
            <polygon points={POINTS} fill="#ef4444" fillOpacity="0.22" />
            <polygon
              points={POINTS}
              fill="none"
              stroke="#ff3b3b"
              strokeWidth="3"
              strokeDasharray="10 6"
              strokeLinejoin="round"
              vectorEffect="non-scaling-stroke"
              className="animate-dash drop-shadow-[0_0_8px_rgba(239,68,68,0.95)]"
            />
          </svg>

          {/* Nhãn vùng */}
          <div className="absolute left-[46%] top-[34%] -translate-x-1/2">
            <div className="flex items-center gap-1.5 rounded-lg bg-red-600/90 px-2.5 py-1 text-xs font-semibold text-white shadow-[0_6px_24px_-4px_rgba(239,68,68,0.9)]">
              <span className="size-1.5 animate-pulse rounded-full bg-white" />
              Vùng sạt lở · {(HERO.confidence * 100).toFixed(0)}%
            </div>
          </div>
          </div>

          {/* Lớp tối nhẹ để chữ HUD dễ đọc */}
          <div className="pointer-events-none absolute inset-0 bg-linear-to-b from-black/45 via-transparent to-black/55" />

          {/* Tia quét */}
          <div className="pointer-events-none absolute inset-x-0 h-24 -translate-y-1/2 animate-scan bg-linear-to-b from-transparent via-emerald-300/20 to-transparent">
            <div className="absolute inset-x-0 top-1/2 h-px bg-emerald-300/80 shadow-[0_0_16px_3px_rgba(52,211,153,0.6)]" />
          </div>

          <div className="hud-corners pointer-events-none absolute inset-4" />
          <div className="pointer-events-none absolute left-6 top-6 flex items-center gap-2 font-mono text-[11px] tracking-wider text-emerald-300">
            <span className="size-2 animate-pulse rounded-full bg-emerald-400 shadow-[0_0_10px_#34d399]" />
            AI ĐANG PHÂN TÍCH · ẢNH FLYCAM
          </div>
          <div className="pointer-events-none absolute right-6 top-6 hidden text-right font-mono text-[11px] leading-relaxed text-zinc-200 sm:block">
            35.865°N · 121.432°W
          </div>

          {/* Ô chỉ số */}
          <div className="absolute bottom-5 left-5 flex gap-2.5">
            <div className="rounded-2xl border border-white/10 bg-black/65 px-4 py-3 backdrop-blur-md">
              <p className="text-[10px] uppercase tracking-wider text-zinc-400">Kết luận</p>
              <p className="mt-0.5 flex items-center gap-2 text-sm font-semibold" style={{ color: meta.color }}>
                <span className="size-2 rounded-full" style={{ background: meta.color, boxShadow: `0 0 10px ${meta.color}` }} />
                {meta.label}
              </p>
              <div className="mt-2 flex gap-1">
                {RISK_ORDER.map((lv) => (
                  <span key={lv} className="h-1 w-5 rounded-full" style={{ background: RISK_META[lv].color }} />
                ))}
              </div>
            </div>
            <div className="hidden rounded-2xl border border-white/10 bg-black/65 px-4 py-3 backdrop-blur-md sm:block">
              <p className="text-[10px] uppercase tracking-wider text-zinc-400">Diện tích</p>
              <p className="text-xl font-bold tabular-nums">{AREA.toFixed(1)}%</p>
            </div>
          </div>
          <div className="absolute bottom-5 right-5 rounded-2xl border border-white/10 bg-black/65 px-4 py-3 text-right backdrop-blur-md">
            <p className="text-[10px] uppercase tracking-wider text-zinc-400">Độ tin cậy</p>
            <p className="text-xl font-bold tabular-nums">{(HERO.confidence * 100).toFixed(1)}%</p>
          </div>
        </div>
      </TiltCard>
      <p className="mt-3 text-right text-[11px] text-zinc-500">Ảnh minh hoạ: sạt lở Mud Creek, California — USGS (public domain)</p>
    </div>
  );
}
