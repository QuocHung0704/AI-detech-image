import type { Region, RegionKind, RiskLevel } from "./types";

export interface RiskMeta {
  label: string;
  short: string;
  /** Lớp Tailwind cho badge */
  badge: string;
  /** Màu dùng cho thanh / gauge */
  color: string;
  description: string;
}

export const RISK_META: Record<RiskLevel, RiskMeta> = {
  NONE: {
    label: "Ổn định",
    short: "An toàn",
    badge: "bg-emerald-500/15 text-emerald-300 ring-emerald-500/30",
    color: "#10b981",
    description: "Địa hình ổn định, khả năng sạt lở rất thấp",
  },
  LOW: {
    label: "Nguy cơ thấp",
    short: "Thấp",
    badge: "bg-lime-500/15 text-lime-300 ring-lime-500/30",
    color: "#84cc16",
    description: "Ít yếu tố bất lợi, hoặc sạt nhỏ cục bộ (< 3% diện tích)",
  },
  MEDIUM: {
    label: "Nguy cơ trung bình",
    short: "Trung bình",
    badge: "bg-amber-500/15 text-amber-300 ring-amber-500/30",
    color: "#f59e0b",
    description: "Nhiều yếu tố bất lợi, có thể sạt khi mưa lớn, hoặc đã sạt 3–10% diện tích",
  },
  HIGH: {
    label: "Nguy cơ cao",
    short: "Cao",
    badge: "bg-orange-500/15 text-orange-300 ring-orange-500/30",
    color: "#f97316",
    description: "Có dấu hiệu mất ổn định, hoặc đã sạt lớn 10–25% diện tích",
  },
  CRITICAL: {
    label: "Nguy cơ rất cao",
    short: "Rất cao",
    badge: "bg-red-500/15 text-red-300 ring-red-500/40",
    color: "#ef4444",
    description: "Đang sạt hoặc đe doạ trực tiếp người, công trình (> 25% diện tích)",
  },
};

export const RISK_ORDER: RiskLevel[] = ["NONE", "LOW", "MEDIUM", "HIGH", "CRITICAL"];

export function levelFromArea(areaPercent: number, regionCount: number): RiskLevel {
  if (regionCount === 0) return "NONE";
  if (areaPercent < 3) return "LOW";
  if (areaPercent < 10) return "MEDIUM";
  if (areaPercent < 25) return "HIGH";
  return "CRITICAL";
}

export const REGION_KINDS: Record<RegionKind, { label: string; color: string; rgb: string }> = {
  LANDSLIDE: { label: "Đã sạt lở", color: "#ef4444", rgb: "239,68,68" },
  RISK: { label: "Có nguy cơ sạt", color: "#f97316", rgb: "249,115,22" },
};

export const regionKind = (r: Region): RegionKind => r.kind ?? "LANDSLIDE";

/** Chép từ backend RiskTexts.outlook — sửa cả hai */
export const OUTLOOK: Record<RiskLevel, string> = {
  NONE: "Địa hình được đánh giá là ổn định, khả năng xảy ra sạt lở rất thấp.",
  LOW: "Khả năng xảy ra sạt lở thấp: chỉ có yếu tố bất lợi nhỏ hoặc sạt lở mang tính cục bộ, cần theo dõi trong mùa mưa.",
  MEDIUM:
    "Khả năng xảy ra sạt lở ở mức trung bình: địa hình có nhiều yếu tố bất lợi, sạt lở có thể xảy ra hoặc mở rộng khi mưa lớn kéo dài.",
  HIGH: "Khả năng xảy ra sạt lở cao: sườn dốc có dấu hiệu mất ổn định, có thể ảnh hưởng tới giao thông và công trình lân cận. Cần cảnh báo và hạn chế tiếp cận khu vực.",
  CRITICAL:
    "Khả năng xảy ra sạt lở rất cao: sườn dốc mất ổn định rõ rệt, sạt lở có thể xảy ra hoặc tiếp diễn bất cứ lúc nào. Khuyến nghị sơ tán và phong toả khu vực ngay.",
};

/** Chép từ backend RiskTexts.conclusion — sửa cả hai */
export function conclusion(level: RiskLevel, landslideCount: number, area: string): string {
  const current =
    landslideCount > 0
      ? `Phát hiện ${landslideCount} vùng sạt lở, chiếm khoảng ${area}% diện tích ảnh. `
      : level === "NONE"
        ? "Không phát hiện vùng đất trượt, vết nứt hay khối đất đá bị dịch chuyển trong ảnh. "
        : "Chưa thấy sạt lở đã xảy ra trong ảnh. ";
  return current + OUTLOOK[level];
}

export const RECOMMENDATIONS: Record<RiskLevel, string[]> = {
  NONE: [
    "Tiếp tục giám sát định kỳ, đặc biệt sau các đợt mưa lớn.",
    "Duy trì lớp phủ thực vật và hệ thống thoát nước hiện có.",
  ],
  LOW: [
    "Cắm biển cảnh báo tại khu vực có dấu hiệu sạt lở.",
    "Kiểm tra hệ thống thoát nước mặt trên đỉnh sườn dốc.",
    "Chụp ảnh theo dõi lại sau 1–2 tuần để so sánh diễn biến.",
  ],
  MEDIUM: [
    "Thông báo chính quyền địa phương và đơn vị quản lý.",
    "Khảo sát hiện trường, đo đạc vết nứt và độ dịch chuyển.",
    "Hạn chế phương tiện tải trọng lớn đi qua chân dốc.",
    "Gia cố tạm thời bằng bao tải cát, rãnh thoát nước.",
  ],
  HIGH: [
    "Phát cảnh báo khẩn cho người dân và phương tiện trong khu vực.",
    "Phân luồng, hạn chế giao thông qua đoạn bị ảnh hưởng.",
    "Huy động lực lượng chuyên môn khảo sát địa chất ngay.",
    "Chuẩn bị phương án sơ tán các hộ dân lân cận.",
  ],
  CRITICAL: [
    "Sơ tán khẩn cấp người dân trong bán kính nguy hiểm.",
    "Phong toả hoàn toàn khu vực và tuyến đường liên quan.",
    "Báo cáo ngay Ban chỉ huy Phòng chống thiên tai cấp tỉnh.",
    "Triển khai quan trắc liên tục (drone / cảm biến) 24/7.",
  ],
};
