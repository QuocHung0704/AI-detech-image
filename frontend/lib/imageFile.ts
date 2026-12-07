export const MAX_MB = 10;
export const ACCEPT = ["image/jpeg", "image/png", "image/webp"];

/** Trả về thông báo lỗi nếu ảnh không hợp lệ, null nếu dùng được */
export function checkImage(file: File): string | null {
  if (!ACCEPT.includes(file.type)) return "Định dạng không hỗ trợ. Vui lòng chọn ảnh JPG, PNG hoặc WebP.";
  if (file.size > MAX_MB * 1024 * 1024) return `Ảnh vượt quá ${MAX_MB}MB. Vui lòng chọn ảnh nhỏ hơn.`;
  return null;
}
