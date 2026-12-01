import type { RiskLevel } from "./types";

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
    label: "Không phát hiện",
    short: "An toàn",
    badge: "bg-emerald-500/15 text-emerald-300 ring-emerald-500/30",
    color: "#10b981",
    description: "Không có dấu hiệu sạt lở rõ ràng",
  },
  LOW: {
    label: "Nguy cơ thấp",
    short: "Thấp",
    badge: "bg-lime-500/15 text-lime-300 ring-lime-500/30",
    color: "#84cc16",
    description: "Sạt lở nhỏ, cục bộ (< 3% diện tích)",
  },
  MEDIUM: {
    label: "Nguy cơ trung bình",
    short: "Trung bình",
    badge: "bg-amber-500/15 text-amber-300 ring-amber-500/30",
    color: "#f59e0b",
    description: "Sạt lở đáng chú ý (3–10% diện tích)",
  },
  HIGH: {
    label: "Nguy cơ cao",
    short: "Cao",
    badge: "bg-orange-500/15 text-orange-300 ring-orange-500/30",
    color: "#f97316",
    description: "Sạt lở lớn (10–25% diện tích)",
  },
  CRITICAL: {
    label: "Nguy cơ rất cao",
    short: "Rất cao",
    badge: "bg-red-500/15 text-red-300 ring-red-500/40",
    color: "#ef4444",
    description: "Sạt lở nghiêm trọng (> 25% diện tích)",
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

export const CONCLUSIONS: Record<RiskLevel, (n: number, area: string) => string> = {
  NONE: () =>
    "Hệ thống không phát hiện vùng đất trượt, vết nứt hay khối đất đá bị bóc lộ đáng kể trong ảnh. Bề mặt địa hình được đánh giá là ổn định tại thời điểm chụp.",
  LOW: (n, area) =>
    `Phát hiện ${n} vùng có dấu hiệu sạt lở nhỏ, chiếm khoảng ${area}% diện tích ảnh. Sạt lở mang tính cục bộ, chưa ảnh hưởng nhiều đến kết cấu sườn dốc nhưng cần được theo dõi, đặc biệt trong mùa mưa.`,
  MEDIUM: (n, area) =>
    `Phát hiện ${n} vùng sạt lở với tổng diện tích khoảng ${area}% ảnh. Lớp phủ thực vật bị bóc tách, lộ đất đá bề mặt — có nguy cơ mở rộng nếu tiếp tục mưa lớn kéo dài.`,
  HIGH: (n, area) =>
    `Phát hiện ${n} vùng sạt lở lớn, chiếm khoảng ${area}% diện tích ảnh. Khối đất đá dịch chuyển rõ rệt, có khả năng ảnh hưởng tới giao thông và công trình lân cận. Cần cảnh báo và hạn chế tiếp cận khu vực.`,
  CRITICAL: (n, area) =>
    `Phát hiện ${n} vùng sạt lở nghiêm trọng, chiếm tới ${area}% diện tích ảnh. Sườn dốc mất ổn định trên diện rộng, nguy cơ sạt lở tiếp diễn rất cao. Khuyến nghị sơ tán và phong toả khu vực ngay lập tức.`,
};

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
