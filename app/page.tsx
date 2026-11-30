import Link from "next/link";
import {
  ArrowRight,
  Boxes,
  Brain,
  FileText,
  History,
  Lock,
  Radar,
  ScanSearch,
  Sparkles,
  Upload,
} from "lucide-react";
import { HeroScene } from "@/components/Scenes";
import TiltCard from "@/components/TiltCard";
import { RISK_META, RISK_ORDER } from "@/lib/riskLevels";

const STEPS = [
  { icon: Upload, title: "Tải ảnh lên", text: "Ảnh chụp mặt đất, flycam hoặc vệ tinh — kéo thả trực tiếp từ máy tính." },
  { icon: Brain, title: "AI phân tích", text: "Mô hình học sâu phân đoạn từng điểm ảnh để nhận diện đất đá bị dịch chuyển." },
  { icon: ScanSearch, title: "Khoanh vùng & kết luận", text: "Vùng sạt lở được khoanh đỏ, kèm mức độ nguy hiểm và khuyến nghị xử lý." },
];

const STACK = [
  { name: "Spring Boot 3", role: "Backend API" },
  { name: "PyTorch", role: "Mô hình AI" },
  { name: "FastAPI", role: "Dịch vụ suy luận" },
  { name: "Next.js", role: "Giao diện web" },
  { name: "PostgreSQL", role: "Cơ sở dữ liệu" },
  { name: "MinIO / S3", role: "Lưu trữ ảnh" },
  { name: "Docker", role: "Triển khai" },
  { name: "Three.js", role: "Hiển thị 3D" },
];

const HERO_POLY = "0.479,0.2 0.535,0.25 0.62,0.52 0.7,0.88 0.52,0.93 0.33,0.88 0.42,0.52 0.46,0.26";

function SectionTitle({ kicker, title, sub }: { kicker: string; title: React.ReactNode; sub?: string }) {
  return (
    <div className="mx-auto max-w-2xl text-center">
      <p className="inline-flex items-center gap-2 rounded-full border border-white/10 bg-white/[0.03] px-3 py-1 text-xs font-medium uppercase tracking-[0.18em] text-emerald-300">
        {kicker}
      </p>
      <h2 className="mt-4 text-3xl font-bold leading-tight tracking-tight sm:text-[2.6rem]">{title}</h2>
      {sub && <p className="mt-4 text-zinc-400">{sub}</p>}
    </div>
  );
}

export default function Home() {
  return (
    <>
      {/* ============ HERO ============ */}
      <section className="relative">
        <div className="grid-bg absolute inset-0 -z-10 [mask-image:radial-gradient(ellipse_at_top,black_20%,transparent_70%)]" />
        <div className="mx-auto grid max-w-7xl items-center gap-10 px-4 pb-16 pt-12 sm:px-6 lg:grid-cols-[1fr_1.15fr] lg:pb-24 lg:pt-16">
          <div className="animate-fade-up">
            <span className="glass inline-flex items-center gap-2 rounded-full py-1 pl-1 pr-3 text-xs text-zinc-300">
              <span className="rounded-full bg-emerald-400/15 px-2 py-0.5 font-semibold text-emerald-300">Mới</span>
              AI phân đoạn ảnh thế hệ mới
            </span>
            <h1 className="mt-6 text-[2.5rem] font-extrabold leading-[1.1] tracking-tight sm:text-6xl lg:text-[3.5rem] xl:text-[3.9rem]">
              Phát hiện <span className="text-gradient-alert whitespace-nowrap">sạt lở đất</span>
              <br />
              <span className="text-gradient whitespace-nowrap">chỉ trong vài giây</span>
            </h1>
            <p className="mt-6 max-w-xl text-lg leading-relaxed text-zinc-400">
              Tải ảnh hiện trường lên — AI tự động khoanh vùng sạt lở, đánh giá mức độ nguy hiểm và đưa ra kết luận, giúp ra quyết định ứng phó kịp thời.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link href="/analyze" className="btn-primary">
                <Sparkles className="size-5" /> Phân tích ngay
              </Link>
              <Link href="/history" className="btn-ghost">
                Xem lịch sử <ArrowRight className="size-4" />
              </Link>
            </div>
            <div className="mt-10 flex flex-wrap gap-2 text-xs text-zinc-400">
              {["Phòng chống thiên tai", "Giao thông", "Thuỷ lợi", "Khảo sát địa chất"].map((t) => (
                <span key={t} className="rounded-full border border-white/8 bg-white/[0.02] px-3 py-1.5">
                  {t}
                </span>
              ))}
            </div>
          </div>

          {/* Cảnh 3D */}
          <div className="relative animate-fade-up [animation-delay:150ms]">
            <div className="absolute -inset-6 -z-10 rounded-[3rem] bg-linear-to-tr from-emerald-500/20 via-cyan-500/10 to-red-500/15 blur-3xl" />
            <div className="glass ring-gradient relative h-[400px] overflow-hidden rounded-[2rem] sm:h-[480px] lg:h-[560px]">
              <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_50%_35%,rgba(52,211,153,0.10),transparent_60%)]" />
              <HeroScene />
              <div className="hud-corners pointer-events-none absolute inset-4" />
              <div className="pointer-events-none absolute left-6 top-6 flex items-center gap-2 font-mono text-[11px] tracking-wider text-emerald-300">
                <span className="size-2 animate-pulse rounded-full bg-emerald-400 shadow-[0_0_10px_#34d399]" />
                LIVE · QUÉT ĐỊA HÌNH 3D
              </div>
              <div className="pointer-events-none absolute right-6 top-6 hidden text-right font-mono text-[11px] leading-relaxed text-zinc-400 sm:block">
                21.7168°N · 104.8986°E
                <br />
                Độ cao 1.284 m
              </div>
              <div className="glass pointer-events-none absolute bottom-5 left-5 animate-float rounded-2xl px-4 py-3">
                <p className="text-[11px] uppercase tracking-wider text-zinc-400">Kết luận</p>
                <p className="mt-0.5 flex items-center gap-2 font-semibold text-orange-300">
                  <span className="size-2 rounded-full bg-orange-400 shadow-[0_0_10px_#fb923c]" /> Nguy cơ cao
                </p>
                <div className="mt-2 flex gap-1">
                  {RISK_ORDER.map((lv, i) => (
                    <span key={lv} className="h-1 w-6 rounded-full" style={{ background: i <= 3 ? RISK_META[lv].color : "rgba(255,255,255,0.1)" }} />
                  ))}
                </div>
              </div>
              <div className="glass pointer-events-none absolute bottom-5 right-5 hidden animate-float rounded-2xl px-4 py-3 [animation-delay:-3s] sm:block">
                <p className="text-[11px] uppercase tracking-wider text-zinc-400">Độ tin cậy</p>
                <p className="text-2xl font-bold tabular-nums">94.2%</p>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* ============ SỐ LIỆU ============ */}
      <section className="mx-auto max-w-7xl px-4 sm:px-6">
        <div className="glass ring-gradient grid grid-cols-2 divide-white/5 rounded-3xl lg:grid-cols-4 lg:divide-x">
          {[
            ["< 5 giây", "Thời gian phân tích một ảnh"],
            ["5 cấp độ", "Thang đánh giá nguy cơ"],
            ["2D + 3D", "Trực quan hoá kết quả"],
            ["24/7", "Hệ thống sẵn sàng"],
          ].map(([v, l]) => (
            <div key={l} className="px-6 py-7 text-center">
              <p className="text-gradient text-3xl font-extrabold tracking-tight sm:text-4xl">{v}</p>
              <p className="mt-1.5 text-sm text-zinc-400">{l}</p>
            </div>
          ))}
        </div>
      </section>

      {/* ============ QUY TRÌNH ============ */}
      <section className="mx-auto max-w-7xl px-4 py-24 sm:px-6">
        <SectionTitle kicker="Quy trình" title={<>Ba bước, <span className="text-gradient">một kết luận rõ ràng</span></>} />
        <div className="relative mt-14 grid gap-5 md:grid-cols-3">
          <div className="absolute left-[16%] right-[16%] top-[52px] hidden h-px bg-linear-to-r from-transparent via-emerald-400/50 to-transparent md:block" />
          {STEPS.map((s, i) => (
            <TiltCard key={s.title} className="glass rounded-3xl">
              <div className="p-7 text-center">
                <div className="relative mx-auto grid size-[72px] place-items-center rounded-2xl bg-linear-to-br from-emerald-400/25 to-cyan-500/10 text-emerald-200 shadow-[0_0_40px_-10px_rgba(52,211,153,0.7)] ring-1 ring-emerald-300/30 [transform:translateZ(30px)]">
                  <s.icon className="size-8" />
                  <span className="absolute -right-2 -top-2 grid size-7 place-items-center rounded-full bg-white text-xs font-bold text-ink">{i + 1}</span>
                </div>
                <h3 className="mt-6 text-lg font-semibold">{s.title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-zinc-400">{s.text}</p>
              </div>
            </TiltCard>
          ))}
        </div>
      </section>

      {/* ============ TÍNH NĂNG (BENTO) ============ */}
      <section className="mx-auto max-w-7xl px-4 pb-24 sm:px-6">
        <SectionTitle
          kicker="Tính năng"
          title={<>Mọi công cụ cho <span className="text-gradient">giám sát sạt lở</span></>}
          sub="Từ một bức ảnh đến báo cáo hoàn chỉnh — trực quan, nhanh và dễ hiểu với mọi người dùng."
        />
        <div className="mt-14 grid gap-4 lg:grid-cols-3">
          {/* Khoanh vùng */}
          <TiltCard max={5} className="glass overflow-hidden rounded-3xl lg:col-span-2">
            <div className="grid h-full gap-6 p-7 sm:grid-cols-[1fr_1.1fr] sm:items-center">
              <div>
                <ScanSearch className="size-7 text-red-300" />
                <h3 className="mt-4 text-xl font-semibold">Khoanh vùng chính xác</h3>
                <p className="mt-2 text-sm leading-relaxed text-zinc-400">
                  Đường bao đỏ bám theo hình dạng thực tế của vùng sạt, hiển thị độ tin cậy và diện tích của từng vùng.
                </p>
              </div>
              <div className="relative overflow-hidden rounded-2xl ring-1 ring-white/10">
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img src="/samples/doi-nui.svg" alt="Minh hoạ khoanh vùng" className="block w-full" />
                <svg viewBox="0 0 1 1" preserveAspectRatio="none" className="absolute inset-0 h-full w-full">
                  <polygon points={HERO_POLY} fill="#ef4444" fillOpacity="0.3" />
                  <polygon points={HERO_POLY} fill="none" stroke="#ef4444" strokeWidth="2.5" strokeDasharray="8 5" vectorEffect="non-scaling-stroke" className="animate-dash" />
                </svg>
                <div className="absolute inset-x-0 h-12 animate-scan bg-linear-to-b from-transparent via-emerald-300/30 to-transparent" />
              </div>
            </div>
          </TiltCard>

          {/* 3D */}
          <TiltCard className="glass overflow-hidden rounded-3xl">
            <div className="flex h-full flex-col p-7">
              <Boxes className="size-7 text-cyan-300" />
              <h3 className="mt-4 text-xl font-semibold">Mô hình 3D tương tác</h3>
              <p className="mt-2 text-sm leading-relaxed text-zinc-400">Dựng ảnh thành địa hình nổi khối — xoay, phóng to để quan sát vùng sạt từ mọi góc.</p>
              <div className="relative mt-6 flex flex-1 items-end justify-center [perspective:600px]">
                <div className="relative h-28 w-44 [transform:rotateX(58deg)_rotateZ(-38deg)] [transform-style:preserve-3d]">
                  {[0, 1, 2].map((k) => (
                    <div
                      key={k}
                      className="absolute inset-0 rounded-xl border border-cyan-300/30 bg-linear-to-br from-emerald-400/20 to-cyan-500/10"
                      style={{ transform: `translateZ(${k * 22}px)` }}
                    />
                  ))}
                  <div className="absolute left-1/3 top-1/4 h-12 w-14 rounded-[40%] border-2 border-red-400 bg-red-500/30 shadow-[0_0_20px_rgba(239,68,68,0.8)] [transform:translateZ(46px)]" />
                </div>
              </div>
            </div>
          </TiltCard>

          {/* 5 cấp */}
          <TiltCard className="glass rounded-3xl">
            <div className="p-7">
              <Radar className="size-7 text-amber-300" />
              <h3 className="mt-4 text-xl font-semibold">Đánh giá 5 cấp độ</h3>
              <p className="mt-2 text-sm leading-relaxed text-zinc-400">Từ An toàn đến Rất cao, dựa trên diện tích ảnh hưởng và mức độ dịch chuyển.</p>
              <div className="mt-6 flex h-24 items-end gap-2">
                {RISK_ORDER.map((lv, i) => (
                  <div key={lv} className="flex-1">
                    <div
                      className="rounded-t-lg"
                      style={{ height: `${22 + i * 17}px`, background: `linear-gradient(180deg, ${RISK_META[lv].color}, ${RISK_META[lv].color}33)` }}
                    />
                    <p className="mt-1.5 truncate text-center text-[10px] text-zinc-500">{RISK_META[lv].short}</p>
                  </div>
                ))}
              </div>
            </div>
          </TiltCard>

          {/* Kết luận */}
          <TiltCard className="glass rounded-3xl">
            <div className="p-7">
              <FileText className="size-7 text-emerald-300" />
              <h3 className="mt-4 text-xl font-semibold">Kết luận tự động</h3>
              <p className="mt-2 text-sm leading-relaxed text-zinc-400">Nhận định bằng tiếng Việt cùng khuyến nghị hành động cụ thể cho từng mức độ.</p>
              <div className="mt-5 space-y-2 rounded-2xl bg-black/30 p-4 text-xs text-zinc-300 ring-1 ring-white/5">
                <p className="flex items-center gap-2 font-semibold text-orange-300">
                  <span className="size-1.5 rounded-full bg-orange-400" /> Nguy cơ cao · 13,7%
                </p>
                <p className="leading-relaxed text-zinc-400">Khối đất đá dịch chuyển rõ rệt, có khả năng ảnh hưởng giao thông…</p>
              </div>
            </div>
          </TiltCard>

          {/* Lịch sử + bảo mật */}
          <TiltCard className="glass rounded-3xl">
            <div className="p-7">
              <div className="flex gap-3">
                <History className="size-7 text-violet-300" />
                <Lock className="size-7 text-zinc-300" />
              </div>
              <h3 className="mt-4 text-xl font-semibold">Lịch sử & bảo mật</h3>
              <p className="mt-2 text-sm leading-relaxed text-zinc-400">
                Theo dõi diễn biến từng khu vực qua thời gian. Phân quyền tài khoản, dữ liệu ảnh được lưu trữ an toàn trên máy chủ riêng.
              </p>
              <div className="mt-5 flex h-14 items-end gap-1.5">
                {[30, 45, 38, 60, 52, 75, 68, 90, 82].map((h, i) => (
                  <div key={i} className="flex-1 rounded-t bg-linear-to-t from-violet-500/20 to-violet-300/70" style={{ height: `${h}%` }} />
                ))}
              </div>
            </div>
          </TiltCard>
        </div>
      </section>

      {/* ============ THANG NGUY CƠ ============ */}
      <section className="mx-auto max-w-7xl px-4 pb-24 sm:px-6">
        <SectionTitle kicker="Thang đánh giá" title={<>5 cấp độ <span className="text-gradient-alert">nguy cơ</span></>} />
        <div className="glass mt-12 rounded-3xl p-6 sm:p-8">
          <div className="h-3 rounded-full" style={{ background: `linear-gradient(90deg, ${RISK_ORDER.map((l) => RISK_META[l].color).join(",")})` }} />
          <div className="mt-6 grid gap-4 sm:grid-cols-5">
            {RISK_ORDER.map((lv) => {
              const m = RISK_META[lv];
              return (
                <div key={lv} className="rounded-2xl bg-white/[0.02] p-4 ring-1 ring-white/5">
                  <p className="flex items-center gap-2 font-semibold" style={{ color: m.color }}>
                    <span className="size-2.5 rounded-full" style={{ background: m.color, boxShadow: `0 0 12px ${m.color}` }} />
                    {m.label}
                  </p>
                  <p className="mt-1.5 text-sm text-zinc-400">{m.description}</p>
                </div>
              );
            })}
          </div>
        </div>
      </section>

      {/* ============ CÔNG NGHỆ ============ */}
      <section className="mx-auto max-w-7xl px-4 pb-24 sm:px-6">
        <SectionTitle kicker="Nền tảng" title={<>Công nghệ <span className="text-gradient">tin cậy</span></>} sub="Kiến trúc tách lớp: Spring Boot điều phối nghiệp vụ, dịch vụ AI chạy mô hình học sâu chuyên biệt." />
        <div className="mt-12 grid grid-cols-2 gap-3 sm:grid-cols-4">
          {STACK.map((s) => (
            <div key={s.name} className="glass rounded-2xl px-5 py-4 transition hover:-translate-y-0.5">
              <p className="font-semibold">{s.name}</p>
              <p className="text-xs text-zinc-500">{s.role}</p>
            </div>
          ))}
        </div>
      </section>

      {/* ============ CTA ============ */}
      <section className="mx-auto max-w-7xl px-4 pb-16 sm:px-6">
        <div className="ring-gradient relative overflow-hidden rounded-[2rem] bg-linear-to-br from-emerald-950/80 via-panel to-cyan-950/50 px-6 py-16 text-center sm:px-14">
          <div className="grid-bg absolute inset-0 [mask-image:radial-gradient(ellipse_at_center,black,transparent_70%)]" />
          <div className="absolute left-1/2 top-0 h-40 w-[60%] -translate-x-1/2 rounded-full bg-emerald-400/25 blur-[90px]" />
          <div className="relative">
            <h2 className="text-3xl font-bold tracking-tight sm:text-5xl">Sẵn sàng trải nghiệm?</h2>
            <p className="mx-auto mt-4 max-w-lg text-zinc-300">Dùng ảnh của bạn hoặc ảnh mẫu có sẵn để xem AI khoanh vùng sạt lở theo thời gian thực.</p>
            <Link href="/analyze" className="btn-primary mt-9">
              Bắt đầu phân tích <ArrowRight className="size-5" />
            </Link>
          </div>
        </div>
      </section>
    </>
  );
}
