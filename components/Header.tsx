"use client";

import { useEffect, useState } from "react";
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
  const [scrolled, setScrolled] = useState(false);

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 12);
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

  return (
    <header className="sticky top-0 z-50 px-3 pt-3 sm:px-6">
      <div
        className={`mx-auto flex h-14 max-w-6xl items-center justify-between gap-3 rounded-full border pl-2.5 pr-2 backdrop-blur-xl transition-all duration-300 sm:pl-3 ${
          scrolled
            ? "border-white/12 bg-[#070c0f]/90 shadow-[0_12px_40px_-12px_rgba(0,0,0,0.9),0_0_0_1px_rgba(52,211,153,0.08)]"
            : "border-white/8 bg-[#0b1216]/70 shadow-[inset_0_1px_0_rgba(255,255,255,0.06)]"
        }`}
      >
        <Link href="/" className="flex items-center gap-2.5 font-bold tracking-tight">
          <span className="grid size-9 place-items-center rounded-full bg-linear-to-br from-emerald-300 via-emerald-500 to-cyan-500 text-[#04070a] shadow-[0_0_24px_-4px_rgba(52,211,153,0.8)]">
            <Mountain className="size-[18px]" strokeWidth={2.6} />
          </span>
          <span className="hidden text-[17px] text-white sm:inline">
            GeoGuard <span className="bg-linear-to-r from-emerald-300 to-cyan-300 bg-clip-text text-transparent">AI</span>
          </span>
        </Link>

        <nav className="flex items-center gap-0.5 rounded-full bg-black/40 p-1 text-sm ring-1 ring-white/5">
          {NAV.map((n) => {
            const active = n.href === "/" ? pathname === "/" : pathname.startsWith(n.href);
            return (
              <Link
                key={n.href}
                href={n.href}
                className={`rounded-full px-3 py-1.5 font-medium transition-colors sm:px-4 ${
                  active ? "bg-white text-[#04070a]" : "text-zinc-300 hover:bg-white/5 hover:text-white"
                }`}
              >
                {n.label}
              </Link>
            );
          })}
        </nav>

        <Link
          href="/analyze"
          className="hidden items-center gap-1.5 rounded-full bg-linear-to-r from-emerald-300 to-cyan-300 px-4 py-2 text-sm font-semibold text-[#04070a] transition hover:brightness-110 md:inline-flex"
        >
          Dùng thử <ArrowUpRight className="size-4" />
        </Link>
      </div>
    </header>
  );
}
