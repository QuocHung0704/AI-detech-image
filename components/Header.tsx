"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { ArrowUpRight, Mountain } from "lucide-react";

const NAV = [
  { href: "/", label: "Trang chủ" },
  { href: "/analyze", label: "Phân tích ảnh" },
  { href: "/history", label: "Lịch sử" },
];

export default function Header() {
  const pathname = usePathname();
  return (
    <header className="sticky top-0 z-50 px-3 pt-3 sm:px-6 sm:pt-4">
      <div className="glass mx-auto flex h-14 max-w-6xl items-center justify-between gap-3 rounded-full pl-2.5 pr-2 sm:pl-3">
        <Link href="/" className="flex items-center gap-2.5 font-bold tracking-tight">
          <span className="relative grid size-9 place-items-center rounded-full bg-linear-to-br from-emerald-300 via-emerald-500 to-cyan-500 text-ink shadow-[0_0_24px_-4px_rgba(52,211,153,0.8)]">
            <Mountain className="size-[18px]" strokeWidth={2.6} />
          </span>
          <span className="hidden text-[17px] sm:inline">
            GeoGuard <span className="text-gradient">AI</span>
          </span>
        </Link>

        <nav className="flex items-center gap-0.5 rounded-full bg-black/30 p-1 text-sm">
          {NAV.map((n) => {
            const active = n.href === "/" ? pathname === "/" : pathname.startsWith(n.href);
            return (
              <Link
                key={n.href}
                href={n.href}
                className={`rounded-full px-3 py-1.5 transition-colors sm:px-4 ${
                  active ? "bg-white/12 text-white shadow-[inset_0_1px_0_rgba(255,255,255,0.1)]" : "text-zinc-400 hover:text-white"
                }`}
              >
                {n.label}
              </Link>
            );
          })}
        </nav>

        <Link
          href="/analyze"
          className="hidden items-center gap-1.5 rounded-full bg-white px-4 py-2 text-sm font-semibold text-ink transition hover:bg-emerald-100 md:inline-flex"
        >
          Dùng thử <ArrowUpRight className="size-4" />
        </Link>
      </div>
    </header>
  );
}
