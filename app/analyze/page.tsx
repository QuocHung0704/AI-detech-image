import type { Metadata } from "next";
import AnalyzeClient from "@/components/AnalyzeClient";

export const metadata: Metadata = {
  title: "Phân tích ảnh — GeoGuard AI",
};

export default function AnalyzePage() {
  return <AnalyzeClient />;
}
