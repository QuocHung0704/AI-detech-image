import type { Metadata, Viewport } from "next";
import { Be_Vietnam_Pro } from "next/font/google";
import "./globals.css";
import Header from "@/components/Header";
import Footer from "@/components/Footer";

// Be Vietnam Pro: thiết kế riêng cho tiếng Việt, đủ dấu ở mọi độ đậm
const beVietnam = Be_Vietnam_Pro({
  variable: "--font-be-vietnam",
  subsets: ["latin", "latin-ext", "vietnamese"],
  weight: ["300", "400", "500", "600", "700", "800"],
  display: "swap",
});

export const metadata: Metadata = {
  title: "GeoGuard AI — Phát hiện sạt lở đất",
  description: "Nền tảng AI phân tích hình ảnh, khoanh vùng và đánh giá mức độ sạt lở đất tự động.",
};

export const viewport: Viewport = {
  themeColor: "#04070a",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="vi" className={`${beVietnam.variable} h-full antialiased`}>
      <body className="relative min-h-full flex flex-col font-sans">
        {/* Nền aurora */}
        <div aria-hidden className="pointer-events-none fixed inset-0 -z-10 overflow-hidden">
          <div className="absolute -left-[20%] -top-[30%] h-[70vh] w-[70vw] animate-aurora rounded-full bg-emerald-500/[0.13] blur-[120px]" />
          <div className="absolute -right-[15%] top-[10%] h-[60vh] w-[55vw] animate-aurora rounded-full bg-cyan-500/[0.10] blur-[120px] [animation-delay:-6s]" />
          <div className="absolute bottom-[-30%] left-[20%] h-[60vh] w-[60vw] animate-aurora rounded-full bg-red-500/[0.06] blur-[140px] [animation-delay:-12s]" />
        </div>
        <Header />
        <main className="flex-1">{children}</main>
        <Footer />
      </body>
    </html>
  );
}
