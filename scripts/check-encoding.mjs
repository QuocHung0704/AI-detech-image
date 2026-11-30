// Kiểm tra file nguồn bị lỗi mã hoá tiếng Việt (mojibake) hoặc có BOM.
// Chạy: npm run check:encoding
import { readdirSync, readFileSync } from "node:fs";
import { join, relative } from "node:path";

const root = process.cwd();
const bad = /Ã.|á»|Ä‘|Æ°|áº|â€/;
let problems = 0;

function walk(dir) {
  for (const e of readdirSync(dir, { withFileTypes: true })) {
    const p = join(dir, e.name);
    if (e.isDirectory()) walk(p);
    else if (/\.(tsx?|css|svg|md|mjs)$/.test(e.name) && e.name !== "check-encoding.mjs") {
      const buf = readFileSync(p);
      const text = buf.toString("utf8");
      const bom = buf[0] === 0xef && buf[1] === 0xbb && buf[2] === 0xbf;
      const m = text.match(bad);
      if (bom || m) {
        problems++;
        const ctx = m ? text.slice(Math.max(0, m.index - 20), m.index + 20).replace(/\n/g, " ") : "";
        console.log(`${relative(root, p)}${bom ? " [BOM]" : ""}${m ? ` [MOJIBAKE] …${ctx}…` : ""}`);
      }
    }
  }
}

for (const d of ["app", "components", "lib", "public", "scripts"]) walk(join(root, d));
console.log(problems ? `\n${problems} file có vấn đề.` : "OK — không có lỗi mã hoá.");
process.exit(problems ? 1 : 0);
