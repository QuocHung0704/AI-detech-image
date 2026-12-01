"use client";

import { useRef, useState } from "react";
import { ImagePlus, UploadCloud } from "lucide-react";
import TiltCard from "./TiltCard";

export const SAMPLES = [
  { src: "/samples/mud-creek.jpg", name: "mud-creek-flycam.jpg", title: "Sạt lở sườn núi ven biển", tag: "Flycam" },
  { src: "/samples/dharan-nepal.jpg", name: "suon-doi-rung.jpg", title: "Sườn đồi rừng nhiệt đới", tag: "Mặt đất" },
  { src: "/samples/western-ghats.jpg", name: "dat-da-do-xuong.jpg", title: "Đất đá đổ sau mưa lớn", tag: "Hiện trường" },
];

const MAX_MB = 10;
const ACCEPT = ["image/jpeg", "image/png", "image/webp"];

export default function UploadDropzone({ onFile }: { onFile: (file: File) => void }) {
  const inputRef = useRef<HTMLInputElement>(null);
  const [dragging, setDragging] = useState(false);
  const [error, setError] = useState<string | null>(null);

  function accept(file?: File) {
    if (!file) return;
    if (!ACCEPT.includes(file.type)) return setError("Định dạng không hỗ trợ. Vui lòng chọn ảnh JPG, PNG hoặc WebP.");
    if (file.size > MAX_MB * 1024 * 1024) return setError(`Ảnh vượt quá ${MAX_MB}MB. Vui lòng chọn ảnh nhỏ hơn.`);
    setError(null);
    onFile(file);
  }

  async function pickSample(s: (typeof SAMPLES)[number]) {
    const blob = await (await fetch(s.src)).blob();
    onFile(new File([blob], s.name, { type: blob.type || "image/jpeg" }));
  }

  return (
    <div className="space-y-8">
      <div
        role="button"
        tabIndex={0}
        onClick={() => inputRef.current?.click()}
        onKeyDown={(e) => (e.key === "Enter" || e.key === " ") && inputRef.current?.click()}
        onDragOver={(e) => {
          e.preventDefault();
          setDragging(true);
        }}
        onDragLeave={() => setDragging(false)}
        onDrop={(e) => {
          e.preventDefault();
          setDragging(false);
          accept(e.dataTransfer.files[0]);
        }}
        className={`ring-spin group relative cursor-pointer rounded-[2rem] transition-transform duration-300 ${dragging ? "scale-[1.01]" : ""}`}
      >
        <div className="relative grid place-items-center overflow-hidden rounded-[2rem] px-6 py-16 text-center sm:py-24">
          <div className="grid-bg absolute inset-0 [mask-image:radial-gradient(ellipse_at_center,black,transparent_75%)]" />
          <div
            className={`absolute left-1/2 top-1/2 size-80 -translate-x-1/2 -translate-y-1/2 rounded-full blur-[90px] transition-colors ${
              dragging ? "bg-emerald-400/30" : "bg-emerald-500/10 group-hover:bg-emerald-500/20"
            }`}
          />
          <div className="relative flex flex-col items-center">
            {/* Biểu tượng nhiều lớp kiểu 3D */}
            <div className="relative mb-7 [perspective:500px]">
              <div className="absolute inset-0 translate-x-2 translate-y-2 rounded-3xl bg-cyan-500/15 blur-[1px]" />
              <div className="absolute inset-0 translate-x-1 translate-y-1 rounded-3xl bg-emerald-500/20" />
              <div className="relative grid size-20 place-items-center rounded-3xl bg-linear-to-br from-emerald-300 to-cyan-500 text-ink shadow-[0_20px_50px_-12px_rgba(52,211,153,0.8)] transition-transform duration-500 group-hover:[transform:rotateX(14deg)_rotateY(-14deg)_translateY(-6px)]">
                <UploadCloud className="size-10" strokeWidth={2.2} />
              </div>
            </div>
            <p className="text-xl font-semibold sm:text-2xl">{dragging ? "Thả ảnh để tải lên" : "Kéo thả ảnh vào đây"}</p>
            <p className="mt-2 text-zinc-400">
              hoặc <span className="font-semibold text-emerald-300 underline decoration-emerald-300/40 underline-offset-4">chọn ảnh từ máy tính</span>
            </p>
            <div className="mt-6 flex flex-wrap justify-center gap-2 text-xs text-zinc-400">
              {["JPG · PNG · WebP", `Tối đa ${MAX_MB}MB`, "Ảnh mặt đất / flycam / vệ tinh"].map((t) => (
                <span key={t} className="rounded-full border border-white/10 bg-white/[0.03] px-3 py-1">
                  {t}
                </span>
              ))}
            </div>
          </div>
        </div>
        <input
          ref={inputRef}
          type="file"
          accept={ACCEPT.join(",")}
          className="hidden"
          onChange={(e) => {
            accept(e.target.files?.[0]);
            e.target.value = "";
          }}
        />
      </div>

      {error && <p className="rounded-2xl border border-red-500/30 bg-red-500/10 px-4 py-3 text-sm text-red-300">{error}</p>}

      <div>
        <p className="mb-4 flex items-center gap-2 text-sm text-zinc-400">
          <ImagePlus className="size-4" /> Chưa có ảnh? Dùng thử ảnh mẫu:
        </p>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          {SAMPLES.map((s) => (
            <TiltCard key={s.src} className="glass overflow-hidden rounded-3xl">
              <button onClick={() => pickSample(s)} className="group block w-full text-left">
                <div className="relative overflow-hidden">
                  {/* eslint-disable-next-line @next/next/no-img-element */}
                  <img src={s.src} alt={s.title} className="aspect-[3/2] w-full object-cover transition-transform duration-700 group-hover:scale-110" />
                  <div className="absolute inset-0 bg-linear-to-t from-black/70 via-transparent" />
                  <span className="absolute left-3 top-3 rounded-full bg-black/60 px-2.5 py-0.5 text-[11px] font-medium text-white ring-1 ring-white/15 backdrop-blur-md">{s.tag}</span>
                  <span className="absolute bottom-3 right-3 translate-y-2 rounded-full bg-white px-3 py-1 text-xs font-semibold text-ink opacity-0 transition group-hover:translate-y-0 group-hover:opacity-100">
                    Dùng ảnh này
                  </span>
                </div>
                <p className="px-4 py-3.5 text-sm font-medium">{s.title}</p>
              </button>
            </TiltCard>
          ))}
        </div>
      </div>
    </div>
  );
}
