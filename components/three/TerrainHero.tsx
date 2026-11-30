"use client";

import { useEffect, useMemo, useRef, useState, type RefObject } from "react";
import { Canvas, useFrame } from "@react-three/fiber";
import * as THREE from "three";

/* ---------- Nhiễu địa hình ---------- */
function hash(x: number, y: number) {
  const s = Math.sin(x * 127.1 + y * 311.7) * 43758.5453;
  return s - Math.floor(s);
}
function vnoise(x: number, y: number) {
  const ix = Math.floor(x), iy = Math.floor(y);
  const fx = x - ix, fy = y - iy;
  const ux = fx * fx * (3 - 2 * fx), uy = fy * fy * (3 - 2 * fy);
  const a = hash(ix, iy), b = hash(ix + 1, iy), c = hash(ix, iy + 1), d = hash(ix + 1, iy + 1);
  return a + (b - a) * ux + (c - a) * uy + (a - b - c + d) * ux * uy;
}
function fbm(x: number, y: number) {
  let s = 0, a = 0.5, f = 1;
  for (let i = 0; i < 5; i++) {
    s += a * vnoise(x * f, y * f);
    f *= 2.03;
    a *= 0.5;
  }
  return s;
}
const smooth = (e0: number, e1: number, x: number) => {
  const t = Math.min(1, Math.max(0, (x - e0) / (e1 - e0)));
  return t * t * (3 - 2 * t);
};

// Vết sạt: elip kéo dài theo hướng dốc, mép lượn sóng
const SCAR = { x: 0.15, z: 1.25, rx: 0.5, rz: 0.95 };
const wobble = (t: number) => 1 + 0.09 * Math.sin(3 * t + 0.5) + 0.05 * Math.cos(5 * t);

function scarMask(x: number, z: number) {
  const dx = (x - SCAR.x) / SCAR.rx, dz = (z - SCAR.z) / SCAR.rz;
  const d = Math.sqrt(dx * dx + dz * dz) / wobble(Math.atan2(dz, dx));
  return 1 - smooth(0.6, 1.0, d);
}

function heightAt(x: number, z: number) {
  const base =
    2.5 * Math.exp(-((x + 0.3) ** 2 + (z + 0.7) ** 2) / 5.5) +
    1.5 * Math.exp(-((x - 2.8) ** 2 + (z + 1.6) ** 2) / 3.2) +
    1.2 * Math.exp(-((x + 3.3) ** 2 + (z - 0.4) ** 2) / 3.8);
  const n = (fbm(x * 0.5 + 3, z * 0.5 + 7) - 0.5) * 1.5;
  const r = Math.sqrt(x * x + z * z);
  let h = base + n * (0.45 + base * 0.25) - smooth(3.8, 6, r) * 1.6;
  h -= scarMask(x, z) * 0.25;
  return h;
}

const C = {
  low: new THREE.Color("#163d24"),
  mid: new THREE.Color("#2c6a35"),
  high: new THREE.Color("#5d7451"),
  rock: new THREE.Color("#a3a99c"),
  soil: new THREE.Color("#9a6337"),
  soilDark: new THREE.Color("#5e3a1f"),
};

function buildTerrain() {
  const geo = new THREE.PlaneGeometry(12, 12, 100, 100);
  geo.rotateX(-Math.PI / 2);
  const pos = geo.attributes.position as THREE.BufferAttribute;
  const colors = new Float32Array(pos.count * 3);
  const overlay = new Float32Array(pos.count * 4);
  const tmp = new THREE.Color();
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i), z = pos.getZ(i);
    const h = heightAt(x, z);
    pos.setY(i, h);
    const n = fbm(x * 1.7, z * 1.7);
    if (h < 0.6) tmp.copy(C.low).lerp(C.mid, smooth(-0.4, 0.6, h));
    else if (h < 1.7) tmp.copy(C.mid).lerp(C.high, smooth(0.6, 1.7, h));
    else tmp.copy(C.high).lerp(C.rock, smooth(1.7, 2.6, h));
    tmp.offsetHSL(0, 0, (n - 0.5) * 0.08);
    const m = scarMask(x, z);
    if (m > 0) {
      const soil = C.soil.clone().lerp(C.soilDark, n);
      tmp.lerp(soil, m);
    }
    colors.set([tmp.r, tmp.g, tmp.b], i * 3);
    overlay.set([1, 0.18, 0.18, m * 0.55], i * 4);
  }
  geo.setAttribute("color", new THREE.BufferAttribute(colors, 3));
  geo.computeVertexNormals();

  const ov = geo.clone();
  ov.setAttribute("color", new THREE.BufferAttribute(overlay, 4));
  ov.translate(0, 0.015, 0);
  return { geo, ov };
}

function buildOutline() {
  const pts: THREE.Vector3[] = [];
  for (let i = 0; i < 96; i++) {
    const t = (i / 96) * Math.PI * 2;
    const k = 1.0 * wobble(t);
    const x = SCAR.x + SCAR.rx * k * Math.cos(t);
    const z = SCAR.z + SCAR.rz * k * Math.sin(t);
    pts.push(new THREE.Vector3(x, heightAt(x, z) + 0.06, z));
  }
  const curve = new THREE.CatmullRomCurve3(pts, true);
  return {
    core: new THREE.TubeGeometry(curve, 160, 0.022, 8, true),
    glow: new THREE.TubeGeometry(curve, 160, 0.06, 8, true),
  };
}

function Scene({ labelRef }: { labelRef: RefObject<HTMLDivElement | null> }) {
  const group = useRef<THREE.Group>(null);
  const ovMat = useRef<THREE.MeshBasicMaterial>(null);
  const glowMat = useRef<THREE.MeshBasicMaterial>(null);
  const ring = useRef<THREE.Mesh>(null);
  const pin = useRef<THREE.Mesh>(null);
  const redLight = useRef<THREE.PointLight>(null);

  const { geo, ov } = useMemo(() => buildTerrain(), []);
  const outline = useMemo(() => buildOutline(), []);
  const scarY = useMemo(() => heightAt(SCAR.x, SCAR.z), []);
  const dust = useMemo(() => {
    const arr = new Float32Array(300 * 3);
    for (let i = 0; i < 300; i++) {
      arr[i * 3] = (hash(i, 1.3) - 0.5) * 12;
      arr[i * 3 + 1] = hash(i, 7.7) * 4;
      arr[i * 3 + 2] = (hash(i, 4.1) - 0.5) * 12;
    }
    const g = new THREE.BufferGeometry();
    g.setAttribute("position", new THREE.BufferAttribute(arr, 3));
    return g;
  }, []);
  const v = useMemo(() => new THREE.Vector3(), []);

  useFrame((state) => {
    const t = state.clock.elapsedTime;
    const { pointer, camera, size } = state;
    if (group.current) {
      const target = Math.sin(t * 0.12) * 0.35 + pointer.x * 0.3;
      group.current.rotation.y += (target - group.current.rotation.y) * 0.04;
      group.current.rotation.x += (-pointer.y * 0.06 - group.current.rotation.x) * 0.04;
    }
    const pulse = 0.5 + 0.5 * Math.sin(t * 2.4);
    if (ovMat.current) ovMat.current.opacity = 0.55 + pulse * 0.45;
    if (glowMat.current) glowMat.current.opacity = 0.18 + pulse * 0.25;
    if (redLight.current) redLight.current.intensity = 4 + pulse * 6;
    if (ring.current) {
      const p = (t * 0.45) % 1;
      ring.current.scale.setScalar(0.3 + p * 1.6);
      (ring.current.material as THREE.MeshBasicMaterial).opacity = (1 - p) * 0.55;
    }
    if (pin.current) {
      pin.current.position.y = scarY + 1.35 + Math.sin(t * 2) * 0.08;
      pin.current.rotation.y = t * 1.5;
      // Chiếu vị trí ghim ra toạ độ màn hình cho nhãn HTML
      if (labelRef.current) {
        pin.current.getWorldPosition(v);
        v.project(camera);
        const x = (v.x * 0.5 + 0.5) * size.width;
        const y = (-v.y * 0.5 + 0.5) * size.height;
        labelRef.current.style.transform = `translate(${x}px, ${y}px) translate(-50%, -140%)`;
        labelRef.current.style.opacity = "1";
      }
    }
  });

  return (
    <>
      <fog attach="fog" args={["#04070a", 11, 20]} />
      <ambientLight intensity={0.35} />
      <hemisphereLight args={["#bdf3ff", "#0a1a12", 0.7]} />
      <directionalLight position={[5, 8, 3]} intensity={1.8} color="#fff1d6" />
      <directionalLight position={[-6, 3, -4]} intensity={0.5} color="#22d3ee" />

      <group ref={group}>
        <mesh geometry={geo}>
          <meshStandardMaterial vertexColors flatShading roughness={0.95} metalness={0} />
        </mesh>
        <mesh geometry={ov} renderOrder={1}>
          <meshBasicMaterial ref={ovMat} vertexColors transparent depthWrite={false} toneMapped={false} />
        </mesh>
        <mesh geometry={outline.core} renderOrder={2}>
          <meshBasicMaterial color="#ff3b3b" toneMapped={false} />
        </mesh>
        <mesh geometry={outline.glow} renderOrder={2}>
          <meshBasicMaterial ref={glowMat} color="#ff2d2d" transparent depthWrite={false} blending={THREE.AdditiveBlending} toneMapped={false} />
        </mesh>
        <pointLight ref={redLight} position={[SCAR.x, scarY + 0.6, SCAR.z]} color="#ff3030" distance={3} decay={1.5} />

        {/* Vòng sóng lan toả */}
        <mesh ref={ring} position={[SCAR.x, scarY + 0.1, SCAR.z]} rotation-x={-Math.PI / 2} renderOrder={3}>
          <ringGeometry args={[0.92, 1, 96]} />
          <meshBasicMaterial color="#ff4d4d" transparent depthTest={false} depthWrite={false} toneMapped={false} />
        </mesh>

        {/* Ghim đánh dấu + tia sáng */}
        <mesh ref={pin} position={[SCAR.x, scarY + 1.35, SCAR.z]}>
          <octahedronGeometry args={[0.13, 0]} />
          <meshBasicMaterial color="#ff4d4d" toneMapped={false} />
        </mesh>
        <mesh position={[SCAR.x, scarY + 0.65, SCAR.z]}>
          <cylinderGeometry args={[0.008, 0.008, 1.3, 6]} />
          <meshBasicMaterial color="#ff6b6b" transparent opacity={0.6} toneMapped={false} />
        </mesh>

        <points geometry={dust}>
          <pointsMaterial color="#9ff5d6" size={0.025} transparent opacity={0.55} depthWrite={false} sizeAttenuation />
        </points>
        <gridHelper args={[30, 60, "#134e3a", "#0d2a22"]} position={[0, -1.1, 0]} />
      </group>
    </>
  );
}

export default function TerrainHero() {
  const labelRef = useRef<HTMLDivElement>(null);
  const wrapRef = useRef<HTMLDivElement>(null);
  const [inView, setInView] = useState(true);
  const [ready, setReady] = useState(false);
  const [lost, setLost] = useState(false);

  // Dừng vẽ khi cảnh ra khỏi màn hình để tiết kiệm GPU/pin
  useEffect(() => {
    const el = wrapRef.current;
    if (!el) return;
    const io = new IntersectionObserver(([e]) => setInView(e.isIntersecting), { rootMargin: "100px" });
    io.observe(el);
    return () => io.disconnect();
  }, []);

  return (
    <div ref={wrapRef} className="absolute inset-0">
      {!lost && (
        <div className={`absolute inset-0 transition-opacity duration-500 ${ready ? "opacity-100" : "opacity-0"}`}>
          <Canvas
            dpr={[1, 1.5]}
            frameloop={inView ? "always" : "never"}
            camera={{ position: [0, 5.6, 11.5], fov: 36 }}
            gl={{ antialias: true, alpha: true, powerPreference: "high-performance" }}
            onCreated={({ camera, gl }) => {
              camera.lookAt(0, 0.9, 0);
              gl.domElement.addEventListener("webglcontextlost", (ev) => {
                ev.preventDefault();
                setLost(true);
              });
              requestAnimationFrame(() => setReady(true));
            }}
          >
            <Scene labelRef={labelRef} />
          </Canvas>
          <div
            ref={labelRef}
            className="pointer-events-none absolute left-0 top-0 whitespace-nowrap opacity-0 transition-opacity duration-500"
          >
            <div className="rounded-xl border border-red-400/40 bg-red-950/80 px-3 py-1.5 text-xs font-semibold text-red-100 shadow-[0_0_30px_-6px_rgba(239,68,68,0.8)]">
              <span className="mr-1.5 inline-block size-1.5 animate-pulse rounded-full bg-red-400 align-middle" />
              Vùng sạt lở · 94%
            </div>
          </div>
        </div>
      )}
      {(!ready || lost) && (
        <div className="absolute inset-0 grid place-items-center">
          {lost ? (
            <p className="rounded-full bg-black/60 px-4 py-2 text-sm text-zinc-300">Trình duyệt đã tạm dừng đồ hoạ 3D — tải lại trang để xem.</p>
          ) : (
            <div className="size-10 animate-spin rounded-full border-2 border-emerald-400/20 border-t-emerald-400" />
          )}
        </div>
      )}
    </div>
  );
}
