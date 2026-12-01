/** Hiện ngay khi chuyển trang (kể cả lúc dev server đang biên dịch) */
export default function Loading() {
  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 sm:py-14" aria-busy="true" aria-label="Đang tải trang">
      <div className="h-3 w-32 animate-pulse rounded-full bg-emerald-400/20" />
      <div className="mt-4 h-10 w-2/3 max-w-xl animate-pulse rounded-2xl bg-white/[0.06]" />
      <div className="mt-10 grid gap-6 lg:grid-cols-[1.5fr_1fr]">
        <div className="h-[420px] animate-pulse rounded-[2rem] bg-white/[0.04] ring-1 ring-white/5" />
        <div className="space-y-4">
          <div className="h-48 animate-pulse rounded-[2rem] bg-white/[0.04] ring-1 ring-white/5" />
          <div className="h-56 animate-pulse rounded-[2rem] bg-white/[0.04] ring-1 ring-white/5" />
        </div>
      </div>
    </div>
  );
}
