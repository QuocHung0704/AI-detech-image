"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import { Canvas, useFrame, useThree } from "@react-three/fiber";
import * as THREE from "three";
import { OrbitControls } from "three/examples/jsm/controls/OrbitControls.js";
import type { Region } from "@/lib/types";
import { loadImage } from "@/lib/mockAnalyze";
import { renderAnnotated } from "@/lib/annotate";

const W = 6;
const GRID = 120;

interface Model {
  geo: THREE.PlaneGeometry;
  texture: THREE.CanvasTexture;
  tubes: { core: THREE.TubeGeometry; glow: THREE.TubeGeometry; top: THREE.Vector3; label: string }[];
  depth: number;
}

/** Tạo "bản đồ độ cao giả" từ độ sáng ảnh rồi phủ ảnh đã khoanh vùng lên */
function buildModel(img: HTMLImageElement, regions: Region[]): Model {
  const aspect = img.naturalHeight / img.naturalWidth;
  const D = W * aspect;
  const gw = GRID, gh = Math.max(8, Math.round(GRID * aspect));
  const c = document.createElement("canvas");
  c.width = gw;
  c.height = gh;
  const ctx = c.getContext("2d", { willReadFrequently: true })!;
  ctx.filter = "blur(2px)";
  ctx.drawImage(img, 0, 0, gw, gh);
  const { data } = ctx.getImageData(0, 0, gw, gh);
  const hmap = new Float32Array(gw * gh);
  for (let i = 0; i < gw * gh; i++) {
    const l = (0.299 * data[i * 4] + 0.587 * data[i * 4 + 1] + 0.114 * data[i * 4 + 2]) / 255;
    hmap[i] = l;
  }
  // Làm mượt thêm + nâng phần xa (trên ảnh) để có cảm giác sườn dốc
  const H = (cx: number, cy: number) => {
    const x = Math.min(gw - 1, Math.max(0, cx)), y = Math.min(gh - 1, Math.max(0, cy));
    const x0 = Math.floor(x), y0 = Math.floor(y), x1 = Math.min(gw - 1, x0 + 1), y1 = Math.min(gh - 1, y0 + 1);
    const fx = x - x0, fy = y - y0;
    const a = hmap[y0 * gw + x0], b = hmap[y0 * gw + x1], cc = hmap[y1 * gw + x0], d = hmap[y1 * gw + x1];
    const l = a + (b - a) * fx + (cc - a) * fy + (a - b - cc + d) * fx * fy;
    return l * 0.8 + Math.pow(1 - y / gh, 1.4) * 1.5;
  };

  const geo = new THREE.PlaneGeometry(W, D, gw - 1, gh - 1);
  geo.rotateX(-Math.PI / 2);
  const pos = geo.attributes.position as THREE.BufferAttribute;
  for (let i = 0; i < pos.count; i++) pos.setY(i, H(i % gw, Math.floor(i / gw)));
  geo.computeVertexNormals();

  const texture = new THREE.CanvasTexture(renderAnnotated(img, regions, 1600, false));
  texture.colorSpace = THREE.SRGBColorSpace;
  texture.anisotropy = 8;

  const toWorld = (px: number, py: number, lift: number) =>
    new THREE.Vector3((px - 0.5) * W, H(px * (gw - 1), py * (gh - 1)) + lift, (py - 0.5) * D);

  const tubes = regions.map((r) => {
    const pts: THREE.Vector3[] = [];
    const poly = r.polygon;
    for (let i = 0; i < poly.length; i++) {
      const [ax, ay] = poly[i];
      const [bx, by] = poly[(i + 1) % poly.length];
      const steps = Math.max(2, Math.ceil(Math.hypot(bx - ax, by - ay) * 80));
      for (let s = 0; s < steps; s++) {
        const t = s / steps;
        pts.push(toWorld(ax + (bx - ax) * t, ay + (by - ay) * t, 0.05));
      }
    }
    const curve = new THREE.CatmullRomCurve3(pts, true, "centripetal", 0.1);
    const seg = Math.min(800, pts.length * 3);
    const topPt = poly.reduce((a, p) => (p[1] < a[1] ? p : a));
    return {
      core: new THREE.TubeGeometry(curve, seg, 0.022, 6, true),
      glow: new THREE.TubeGeometry(curve, seg, 0.07, 6, true),
      top: toWorld(topPt[0], topPt[1], 0.45),
      label: `${r.label} · ${(r.confidence * 100).toFixed(0)}%`,
    };
  });

  return { geo, texture, tubes, depth: D };
}

function Controls() {
  const { camera, gl } = useThree();
  const ctrl = useRef<OrbitControls | null>(null);
  useEffect(() => {
    const c = new OrbitControls(camera, gl.domElement);
    c.enableDamping = true;
    c.autoRotate = true;
    c.autoRotateSpeed = 0.7;
    c.minDistance = 3.5;
    c.maxDistance = 12;
    c.maxPolarAngle = 1.35;
    c.target.set(0, 0.6, 0);
    ctrl.current = c;
    return () => {
      c.dispose();
      ctrl.current = null;
    };
  }, [camera, gl]);
  useFrame(() => ctrl.current?.update());
  return null;
}

function Scene({ model, labels }: { model: Model; labels: React.RefObject<(HTMLDivElement | null)[]> }) {
  const glowMats = useRef<(THREE.MeshBasicMaterial | null)[]>([]);
  const v = useMemo(() => new THREE.Vector3(), []);

  useEffect(
    () => () => {
      model.geo.dispose();
      model.texture.dispose();
      model.tubes.forEach((t) => {
        t.core.dispose();
        t.glow.dispose();
      });
    },
    [model],
  );

  useFrame(({ clock, camera, size }) => {
    const pulse = 0.5 + 0.5 * Math.sin(clock.elapsedTime * 2.6);
    glowMats.current.forEach((m) => m && (m.opacity = 0.2 + pulse * 0.35));
    model.tubes.forEach((t, i) => {
      const el = labels.current[i];
      if (!el) return;
      v.copy(t.top).project(camera);
      const x = (v.x * 0.5 + 0.5) * size.width;
      const y = (-v.y * 0.5 + 0.5) * size.height;
      el.style.transform = `translate(${x}px, ${y}px) translate(-50%, -100%)`;
      el.style.opacity = v.z < 1 ? "1" : "0";
    });
  });

  return (
    <>
      <fog attach="fog" args={["#04070a", 10, 22]} />
      <ambientLight intensity={0.55} />
      <hemisphereLight args={["#d8f6ff", "#0a1410", 0.6]} />
      <directionalLight position={[4, 7, 3]} intensity={1.6} color="#fff4e0" />
      <directionalLight position={[-5, 3, -4]} intensity={0.4} color="#22d3ee" />

      <mesh geometry={model.geo}>
        <meshStandardMaterial map={model.texture} roughness={0.92} side={THREE.DoubleSide} />
      </mesh>
      {/* Bệ đỡ mô hình */}
      <mesh position={[0, -0.18, 0]}>
        <boxGeometry args={[W + 0.04, 0.3, model.depth + 0.04]} />
        <meshStandardMaterial color="#0d1519" roughness={0.6} metalness={0.3} />
      </mesh>
      {model.tubes.map((t, i) => (
        <group key={i}>
          <mesh geometry={t.core}>
            <meshBasicMaterial color="#ff3b3b" toneMapped={false} />
          </mesh>
          <mesh geometry={t.glow}>
            <meshBasicMaterial
              ref={(m) => {
                glowMats.current[i] = m;
              }}
              color="#ff2d2d"
              transparent
              depthWrite={false}
              blending={THREE.AdditiveBlending}
              toneMapped={false}
            />
          </mesh>
        </group>
      ))}
      <gridHelper args={[40, 80, "#134e3a", "#0c2620"]} position={[0, -0.34, 0]} />
      <Controls />
    </>
  );
}

export default function Terrain3DView({ imageUrl, regions }: { imageUrl: string; regions: Region[] }) {
  const [model, setModel] = useState<Model | null>(null);
  // Kiểm tra WebGL một lần (component chỉ chạy phía trình duyệt)
  const [webgl] = useState(() => {
    try {
      const c = document.createElement("canvas");
      return !!(c.getContext("webgl2") || c.getContext("webgl"));
    } catch {
      return false;
    }
  });
  const [lost, setLost] = useState(false);
  const labels = useRef<(HTMLDivElement | null)[]>([]);

  useEffect(() => {
    let alive = true;
    loadImage(imageUrl).then((img) => alive && setModel(buildModel(img, regions)));
    return () => {
      alive = false;
    };
  }, [imageUrl, regions]);

  return (
    <div className="relative h-[460px] w-full sm:h-[560px]">
      {!webgl || lost ? (
        <div className="grid h-full place-items-center px-6 text-center text-sm text-zinc-400">
          {lost
            ? "Trình duyệt đã tạm dừng đồ hoạ 3D. Hãy tải lại trang hoặc dùng tab Khoanh vùng."
            : "Máy hoặc trình duyệt chưa bật WebGL nên không xem được mô hình 3D. Hãy dùng tab Khoanh vùng."}
        </div>
      ) : model ? (
        <>
          <Canvas
            dpr={[1, 1.5]}
            camera={{ position: [0, 5.4, 6.2], fov: 42 }}
            gl={{ antialias: true, alpha: true }}
            onCreated={({ gl }) =>
              gl.domElement.addEventListener("webglcontextlost", (ev) => {
                ev.preventDefault();
                setLost(true);
              })
            }
          >
            <Scene model={model} labels={labels} />
          </Canvas>
          {model.tubes.map((t, i) => (
            <div
              key={i}
              ref={(el) => {
                labels.current[i] = el;
              }}
              className="pointer-events-none absolute left-0 top-0 whitespace-nowrap rounded-lg border border-red-400/40 bg-red-500/80 px-2 py-0.5 text-xs font-semibold text-white opacity-0 shadow-lg backdrop-blur"
            >
              {t.label}
            </div>
          ))}
          <p className="pointer-events-none absolute bottom-3 left-1/2 -translate-x-1/2 rounded-full bg-black/50 px-3 py-1 text-[11px] text-zinc-300 backdrop-blur">
            Kéo để xoay · Cuộn để phóng to
          </p>
        </>
      ) : (
        <div className="grid h-full place-items-center text-sm text-zinc-500">Đang dựng mô hình 3D…</div>
      )}
    </div>
  );
}
