"use client";

import { useEffect, useRef, useState } from "react";
import { Check, Download, FileImage, RotateCcw, Sparkles, X } from "lucide-react";
import type { AnalysisResult } from "@/lib/types";
import { USING_MOCK, analyzeImage } from "@/lib/api";
import { loadImage } from "@/lib/mockAnalyze";
import { renderAnnotated } from "@/lib/annotate";
import { shortName } from "@/lib/imageFile";
import UploadDropzone from "./UploadDropzone";
import BeforeImageSlot from "./BeforeImageSlot";
import AnalysisProgress from "./AnalysisProgress";
import ResultViewer from "./ResultViewer";
import RiskSummary from "./RiskSummary";

type Stage = "idle" | "ready" | "analyzing" | "done";

const STEPPER = ["Tải ảnh", "Phân tích", "Kết quả"];

function Stepper({ stage }: { stage: Stage }) {
  const cur = stage === "idle" || stage === "ready" ? 0 : stage === "analyzing" ? 1 : 2;
  return (
    <ol className="glass flex items-center gap-2 rounded-full p-1.5 text-sm">
      {STEPPER.map((s, i) => (
        <li key={s} className="flex items-center gap-2">
          <span
            className={`flex items-center gap-2 rounded-full py-1 pl-1 pr-3 transition ${
              i === cur ? "bg-white/10 text-white" : i < cur ? "text-emerald-300" : "text-zinc-500"
            }`}
          >
            <span
              className={`grid size-6 place-items-center rounded-full text-xs font-bold ${
                i < cur ? "bg-emerald-400 text-ink" : i === cur ? "bg-linear-to-br from-emerald-300 to-cyan-400 text-ink" : "bg-white/5"
              }`}
            >
              {i < cur ? <Check className="size-3.5" strokeWidth={3} /> : i + 1}
            </span>
            {s}
          </span>
          {i < STEPPER.length - 1 && <span className={`hidden h-px w-6 sm:block ${i < cur ? "bg-emerald-400/60" : "bg-white/10"}`} />}
        </li>
      ))}
    </ol>
  );
}

export default function AnalyzeClient() {
  const [stage, setStage] = useState<Stage>("idle");
  const [file, setFile] = useState<File | null>(null);
  const [url, setUrl] = useState<string | null>(null);
  const [result, setResult] = useState<AnalysisResult | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [activeId, setActiveId] = useState<number | null>(null);
  const [beforeFile, setBeforeFile] = useState<File | null>(null);
  const [beforeUrl, setBeforeUrl] = useState<string | null>(null);
  const urlRef = useRef<string | null>(null);
  const beforeUrlRef = useRef<string | null>(null);

  useEffect(
    () => () => {
      if (urlRef.current) URL.revokeObjectURL(urlRef.current);
      if (beforeUrlRef.current) URL.revokeObjectURL(beforeUrlRef.current);
    },
    [],
  );

  function selectBefore(f: File) {
    if (beforeUrlRef.current) URL.revokeObjectURL(beforeUrlRef.current);
    const u = URL.createObjectURL(f);
    beforeUrlRef.current = u;
    setBeforeFile(f);
    setBeforeUrl(u);
    setError(null);
  }

  function clearBefore() {
    if (beforeUrlRef.current) URL.revokeObjectURL(beforeUrlRef.current);
    beforeUrlRef.current = null;
    setBeforeFile(null);
    setBeforeUrl(null);
  }

  function selectFile(f: File) {
    if (urlRef.current) URL.revokeObjectURL(urlRef.current);
    const u = URL.createObjectURL(f);
    urlRef.current = u;
    setFile(f);
    setUrl(u);
    setResult(null);
    setError(null);
    setStage("ready");
  }

  function reset() {
    if (urlRef.current) URL.revokeObjectURL(urlRef.current);
    urlRef.current = null;
    setFile(null);
    setUrl(null);
    clearBefore();
    setResult(null);
    setError(null);
    setActiveId(null);
    setStage("idle");
  }

  async function run() {
    if (!file || !url) return;
    setStage("analyzing");
    try {
      const r = await analyzeImage(file, url);
      setResult(r);
      setStage("done");
    } catch (e) {
      setError(e instanceof Error ? e.message : "Phân tích thất bại");
      setStage("ready");
    }
  }

  async function download() {
    if (!result) return;
    const img = await loadImage(result.imageUrl);
    const canvas = renderAnnotated(img, result.regions, 2400);
    const a = document.createElement("a");
    a.href = canvas.toDataURL("image/png");
    a.download = `ket-qua-${result.id}.png`;
    a.click();
  }

  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 sm:py-14">
      <div className="mb-10 flex flex-col gap-6 lg:flex-row lg:items-end lg:justify-between">
        <div className="animate-fade-up">
          <p className="text-xs font-medium uppercase tracking-[0.18em] text-emerald-300">Phân tích hình ảnh</p>
          <h1 className="mt-2 text-3xl font-bold tracking-tight sm:text-[2.6rem] sm:leading-tight">
            {stage === "done" ? (
              <>
                Kết quả <span className="text-gradient-alert">phát hiện sạt lở</span>
              </>
            ) : stage === "analyzing" ? (
              <>
                AI đang <span className="text-gradient">phân tích ảnh…</span>
              </>
            ) : (
              <>
                Tải ảnh lên để <span className="text-gradient">AI phân tích</span>
              </>
            )}
          </h1>
          {result && (
            <p className="mt-2 text-sm text-zinc-500">
              Mã phân tích <span className="font-mono text-zinc-300">{result.id}</span> · <span title={result.fileName}>{shortName(result.fileName, 40)}</span>
              {USING_MOCK && (
                <span className="ml-2 rounded-md bg-amber-500/15 px-1.5 py-0.5 text-xs font-medium text-amber-200 ring-1 ring-amber-500/25">
                  AI giả lập
                </span>
              )}
            </p>
          )}
        </div>
        <div className="flex flex-col items-start gap-3 lg:items-end">
          <Stepper stage={stage} />
          {stage === "done" && (
            <div className="flex flex-wrap gap-2">
              <button onClick={download} className="btn-primary py-2.5 text-sm">
                <Download className="size-4" /> Tải ảnh kết quả
              </button>
              <button onClick={reset} className="btn-ghost py-2.5 text-sm">
                <RotateCcw className="size-4" /> Phân tích ảnh khác
              </button>
            </div>
          )}
        </div>
      </div>

      {stage === "idle" && <UploadDropzone onFile={selectFile} />}

      {stage === "ready" && url && file && (
        <div className="grid animate-fade-up gap-6 lg:grid-cols-[minmax(0,1.5fr)_minmax(0,1fr)]">
          <div className="glass ring-gradient relative grid place-items-center overflow-hidden rounded-[2rem] p-4">
            {beforeUrl && beforeFile ? (
              <div className="grid w-full gap-4 sm:grid-cols-2">
                {[
                  { src: beforeUrl, name: beforeFile.name, label: "Ảnh 1 · Trước khi sạt lở" },
                  { src: url, name: file.name, label: "Ảnh 2 · Hiện tại (AI phân tích)" },
                ].map((p) => (
                  <figure key={p.label} className="flex flex-col items-center gap-2">
                    {/* eslint-disable-next-line @next/next/no-img-element */}
                    <img src={p.src} alt={p.name} className="max-h-[56vh] max-w-full rounded-2xl" />
                    <figcaption className="text-xs font-medium text-zinc-400">{p.label}</figcaption>
                  </figure>
                ))}
              </div>
            ) : (
              <>
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img src={url} alt={file.name} className="max-h-[64vh] max-w-full rounded-2xl" />
                <div className="hud-corners pointer-events-none absolute inset-5" />
              </>
            )}
          </div>
          <div className="glass flex flex-col gap-5 rounded-[2rem] p-7">
            <div className="flex items-start gap-3">
              <div className="grid size-12 shrink-0 place-items-center rounded-2xl bg-linear-to-br from-white/10 to-white/[0.02] ring-1 ring-white/10">
                <FileImage className="size-5 text-zinc-200" />
              </div>
              <div className="min-w-0 flex-1">
                <p className="truncate font-semibold" title={file.name}>
                  {shortName(file.name)}
                </p>
                <p className="text-sm text-zinc-500">{(file.size / 1024).toFixed(0)} KB · ảnh hiện tại, sẵn sàng phân tích</p>
              </div>
              <button onClick={reset} aria-label="Bỏ ảnh" className="rounded-full p-2 text-zinc-500 transition hover:bg-white/5 hover:text-white">
                <X className="size-5" />
              </button>
            </div>
            <BeforeImageSlot file={beforeFile} url={beforeUrl} onFile={selectBefore} onClear={clearBefore} onError={setError} />
            <div className="space-y-3 rounded-2xl bg-black/30 p-5 text-sm text-zinc-400 ring-1 ring-white/5">
              <p className="font-medium text-zinc-200">AI sẽ thực hiện:</p>
              {["Phân đoạn ảnh tìm vùng đất đá bị bóc lộ, dịch chuyển", "Khoanh đỏ từng vùng kèm độ tin cậy", "Đánh giá mức độ theo 5 cấp và đưa ra khuyến nghị", "Giải thích vì sao AI kết luận như vậy"].map((t) => (
                <p key={t} className="flex gap-2.5">
                  <Check className="mt-0.5 size-4 shrink-0 text-emerald-400" /> {t}
                </p>
              ))}
            </div>
            {error && <p className="rounded-2xl border border-red-500/30 bg-red-500/10 px-4 py-3 text-sm text-red-300">{error}</p>}
            <button onClick={run} className="btn-primary mt-auto w-full py-4 text-base">
              <Sparkles className="size-5" /> Bắt đầu phân tích
            </button>
          </div>
        </div>
      )}

      {stage === "analyzing" && url && <AnalysisProgress imageUrl={url} />}

      {stage === "done" && result && (
        <div
          className={`grid animate-fade-up gap-6 ${
            beforeUrl ? "lg:grid-cols-[minmax(0,2fr)_minmax(0,1fr)]" : "lg:grid-cols-[minmax(0,1.5fr)_minmax(0,1fr)]"
          }`}
        >
          <ResultViewer result={result} beforeUrl={beforeUrl} activeId={activeId} onActive={setActiveId} />
          <RiskSummary result={result} activeId={activeId} onActive={setActiveId} />
        </div>
      )}
    </div>
  );
}
