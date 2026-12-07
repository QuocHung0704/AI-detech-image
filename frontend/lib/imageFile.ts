export const MAX_MB = 10;
export const ACCEPT = ["image/jpeg", "image/png", "image/webp"];

/** Trả về thông báo lỗi nếu ảnh không hợp lệ, null nếu dùng được */
export function checkImage(file: File): string | null {
  if (!ACCEPT.includes(file.type)) return "Định dạng không hỗ trợ. Vui lòng chọn ảnh JPG, PNG hoặc WebP.";
  if (file.size > MAX_MB * 1024 * 1024) return `Ảnh vượt quá ${MAX_MB}MB. Vui lòng chọn ảnh nhỏ hơn.`;
  return null;
}

/** Rút gọn tên file dài ở giữa, giữ phần đầu, phần cuối và đuôi file: "1796662502636_25…6f32d819b.jpg" */
export function shortName(name: string, max = 28): string {
  if (name.length <= max) return name;
  const dot = name.lastIndexOf(".");
  const ext = dot > 0 && name.length - dot <= 6 ? name.slice(dot) : "";
  const base = name.slice(0, name.length - ext.length);
  const keep = Math.max(max - ext.length - 1, 8);
  const head = Math.ceil(keep * 0.6);
  return `${base.slice(0, head)}…${base.slice(base.length - (keep - head))}${ext}`;
}
