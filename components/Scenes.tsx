"use client";

import dynamic from "next/dynamic";

/** Cảnh 3D chỉ render phía trình duyệt (WebGL) */
export const Result3D = dynamic(() => import("./three/Terrain3DView"), {
  ssr: false,
  loading: () => (
    <div className="grid h-[460px] place-items-center text-sm text-zinc-500 sm:h-[560px]">Đang tải trình xem 3D…</div>
  ),
});
