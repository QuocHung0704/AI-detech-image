import type { Metadata } from "next";
import HistoryClient from "@/components/HistoryClient";

export const metadata: Metadata = {
  title: "Lịch sử phân tích — GeoGuard AI",
};

export default function HistoryPage() {
  return <HistoryClient />;
}
