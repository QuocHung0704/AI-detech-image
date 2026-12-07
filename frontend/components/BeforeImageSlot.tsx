"use client";

import { useRef, useState } from "react";
import { History, ImagePlus, X } from "lucide-react";
import { ACCEPT, MAX_MB, checkImage, shortName } from "@/lib/imageFile";

interface Props {
  file: File | null;
  url: string | null;
  onFile: (file: File) => void;
  onClear: () => void;
  onError: (message: string) => void;
}

/** Ô chọn ảnh trước khi sạt lở (tuỳ chọn), chỉ để người xem đối chiếu; ảnh này không gửi cho AI */
export default function BeforeImageSlot({ file, url, onFile, onClear, onError }: Props) {
  const inputRef = useRef<HTMLInputElement>(null);
  const [dragging, setDragging] = useState(false);

  function accept(f?: File) {
    if (!f) return;
    const problem = checkImage(f);
    if (problem) return onError(`Ảnh trước khi sạt lở: ${problem}`);
    onFile(f);
  }

  if (file && url) {
    return (
      <div className="flex items-center gap-3 rounded-2xl bg-cyan-500/[0.06] p-3 ring-1 ring-cyan-400/20">
        {/* eslint-disable-next-line @next/next/no-img-element */}
        <img src={url} alt={file.name} className="size-14 shrink-0 rounded-xl object-cover" />
        <div className="min-w-0 flex-1">
          <p className="text-xs uppercase tracking-[0.14em] text-cyan-300">Ảnh trước khi sạt lở</p>
          <p className="truncate text-sm font-medium" title={file.name}>
            {shortName(file.name)}
          </p>
          <p className="text-xs text-zinc-500">{(file.size / 1024).toFixed(0)} KB · chỉ để đối chiếu, AI không phân tích ảnh này</p>
        </div>
        <button onClick={onClear} aria-label="Bỏ ảnh trước" className="rounded-full p-2 text-zinc-500 transition hover:bg-white/5 hover:text-white">
          <X className="size-5" />
        </button>
      </div>
    );
  }

  return (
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
      className={`flex cursor-pointer items-center gap-3 rounded-2xl border border-dashed p-3 transition ${
        dragging ? "border-cyan-300/70 bg-cyan-500/10" : "border-white/15 hover:border-cyan-300/50 hover:bg-white/[0.03]"
      }`}
    >
      <div className="grid size-14 shrink-0 place-items-center rounded-xl bg-white/[0.04] ring-1 ring-white/10">
        {dragging ? <ImagePlus className="size-5 text-cyan-300" /> : <History className="size-5 text-zinc-300" />}
      </div>
      <div className="min-w-0 flex-1 text-sm">
        <p className="font-medium text-zinc-100">
          Thêm ảnh trước khi sạt lở <span className="font-normal text-zinc-500">(tuỳ chọn)</span>
        </p>
        <p className="mt-0.5 text-xs leading-relaxed text-zinc-500">
          Ảnh chụp cùng địa điểm lúc bình thường, để đối chiếu với ảnh hiện tại. JPG · PNG · WebP, tối đa {MAX_MB}MB.
        </p>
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
  );
}
