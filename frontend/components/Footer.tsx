import { Mountain } from "lucide-react";

export default function Footer() {
  return (
    <footer className="mt-10 border-t border-white/5">
      <div className="mx-auto flex max-w-7xl flex-col gap-4 px-4 py-10 text-sm text-zinc-500 sm:flex-row sm:items-center sm:justify-between sm:px-6">
        <div className="flex items-center gap-3">
          <span className="grid size-8 place-items-center rounded-full bg-white/5 text-emerald-300">
            <Mountain className="size-4" />
          </span>
          <p>© 2026 GeoGuard AI · Hệ thống cảnh báo sạt lở đất bằng trí tuệ nhân tạo</p>
        </div>
        <p className="inline-flex items-center gap-2 self-start rounded-full border border-amber-400/25 bg-amber-400/10 px-3 py-1 text-xs text-amber-200 sm:self-auto">
          <span className="size-1.5 rounded-full bg-amber-300" />
          Bản demo giao diện — kết quả AI đang được mô phỏng
        </p>
      </div>
    </footer>
  );
}
