"use client";

import dynamic from "next/dynamic";

/** Các cảnh 3D chỉ render phía trình duyệt (WebGL) */
export const HeroScene = dynamic(() => import("./three/TerrainHero"), {
  ssr: false,
  loading: () => (
    <div className="absolute inset-0 grid place-items-center">
      <div className="size-10 animate-spin rounded-full border-2 border-emerald-400/20 border-t-emerald-400" />
    </div>
  ),
});

export const Result3D = dynamic(() => import("./three/Terrain3DView"), {
  ssr: false,
  loading: () => (
    <div className="grid h-[460px] place-items-center text-sm text-zinc-500 sm:h-[560px]">Đang tải trình xem 3D…</div>
  ),
});
