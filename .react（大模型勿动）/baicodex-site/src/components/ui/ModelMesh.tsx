import React, { useEffect, useRef, useState } from 'react';

export type ShapeId = 'turbine' | 'gear' | 'cone' | 'torus';

type V3 = [number, number, number];
type Tri = [V3, V3, V3];

function tri(a: V3, b: V3, c: V3): Tri {
  return [a, b, c];
}

function quad(a: V3, b: V3, c: V3, d: V3): Tri[] {
  return [tri(a, b, c), tri(a, c, d)];
}

function buildCone(): Tri[] {
  const tris: Tri[] = [];
  const n = 56;
  const h = 1.9;
  const r = 1.22;
  const apex: V3 = [0, h * 0.55, 0];
  for (let i = 0; i < n; i++) {
    const a0 = (i / n) * Math.PI * 2;
    const a1 = ((i + 1) / n) * Math.PI * 2;
    // side (spiral twist ridges for richer facets)
    const p0: V3 = [Math.cos(a0) * r, -h * 0.45, Math.sin(a0) * r];
    const p1: V3 = [Math.cos(a1) * r, -h * 0.45, Math.sin(a1) * r];
    const midAngle = (a0 + a1) * 0.5;
    tris.push(tri(apex, p1, p0));
    tris.push(tri([0, -h * 0.45, 0], p0, p1));
    // inner ring bevel segments
    const rIn = r * 0.72;
    const q0: V3 = [Math.cos(a0) * rIn, -h * 0.42, Math.sin(a0) * rIn];
    const q1: V3 = [Math.cos(a1) * rIn, -h * 0.42, Math.sin(a1) * rIn];
    tris.push(...quad(p0, p1, q1, q0));
    void midAngle;
  }
  return tris;
}

function buildTorus(): Tri[] {
  const tris: Tri[] = [];
  const uSeg = 44;
  const vSeg = 20;
  const R = 1.06;
  const r = 0.46;
  for (let i = 0; i < uSeg; i++) {
    const u0 = (i / uSeg) * Math.PI * 2;
    const u1 = ((i + 1) / uSeg) * Math.PI * 2;
    for (let j = 0; j < vSeg; j++) {
      const v0 = (j / vSeg) * Math.PI * 2;
      const v1 = ((j + 1) / vSeg) * Math.PI * 2;
      const p = (u: number, v: number): V3 => [
        (R + r * Math.cos(v)) * Math.cos(u),
        r * Math.sin(v),
        (R + r * Math.cos(v)) * Math.sin(u),
      ];
      tris.push(...quad(p(u0, v0), p(u1, v0), p(u1, v1), p(u0, v1)));
    }
  }
  return tris;
}

function buildGear(): Tri[] {
  const tris: Tri[] = [];
  const teeth = 18;
  const outerPts: V3[] = [];
  const innerPts: V3[] = [];
  const h = 0.32;
  const rOut = 1.38;
  const rRoot = 1.08;
  const rIn = 0.44;

  for (let i = 0; i < teeth; i++) {
    const base = (i / teeth) * Math.PI * 2;
    const step = (Math.PI * 2) / teeth;
    const offsets = [0, 0.2, 0.32, 0.66];
    const radii = [rRoot, rRoot, rOut, rOut];
    for (let k = 0; k < 4; k++) {
      const a = base + offsets[k] * step;
      outerPts.push([Math.cos(a) * radii[k], 0, Math.sin(a) * radii[k]]);
      const ai = base + (k / 4) * step;
      innerPts.push([Math.cos(ai) * rIn, 0, Math.sin(ai) * rIn]);
    }
  }
  // add a 5th inner point per tooth so outer and inner rings have matching length
  const outer2: V3[] = [];
  const inner2: V3[] = [];
  for (let i = 0; i < teeth; i++) {
    const step = (Math.PI * 2) / teeth;
    const base = (i / teeth) * Math.PI * 2;
    const seq = [
      [0.0, rRoot],
      [0.2, rRoot],
      [0.32, rOut],
      [0.66, rOut],
      [0.82, rOut],
    ];
    seq.forEach(([off, rad]) => {
      outer2.push([Math.cos(base + off * step) * rad, 0, Math.sin(base + off * step) * rad]);
      inner2.push([Math.cos(base + off * step) * rIn, 0, Math.sin(base + off * step) * rIn]);
    });
  }
  void outerPts;
  void innerPts;
  const N = outer2.length;
  for (let i = 0; i < N; i++) {
    const j = (i + 1) % N;
    const o0: V3 = [outer2[i][0], h, outer2[i][2]];
    const o1: V3 = [outer2[j][0], h, outer2[j][2]];
    const i0: V3 = [inner2[i][0], h, inner2[i][2]];
    const i1: V3 = [inner2[j][0], h, inner2[j][2]];
    tris.push(...quad(o0, i0, i1, o1));
    const ob0: V3 = [o0[0], -h, o0[2]];
    const ob1: V3 = [o1[0], -h, o1[2]];
    const ib0: V3 = [i0[0], -h, i0[2]];
    const ib1: V3 = [i1[0], -h, i1[2]];
    tris.push(...quad(ob1, ib1, ib0, ob0));
    // outer wall
    tris.push(...quad(o0, o1, ob1, ob0));
    // inner wall
    tris.push(...quad(i1, i0, ib0, ib1));
  }
  return tris;
}

function buildTurbine(): Tri[] {
  const tris: Tri[] = [];
  const blades = 14;
  const radial = 8;
  const rIn = 0.42;
  const rOut = 1.48;
  const thick = 0.035;

  for (let b = 0; b < blades; b++) {
    const baseAngle = (b / blades) * Math.PI * 2;
    for (let s = 0; s < radial; s++) {
      const t0 = s / radial;
      const t1 = (s + 1) / radial;
      const r0 = rIn + (rOut - rIn) * t0;
      const r1 = rIn + (rOut - rIn) * t1;
      const tw0 = t0 * 0.85;
      const tw1 = t1 * 0.85;
      const span = 0.24 + t0 * 0.06;
      const pitch = (t: number) => 0.35 - t * 0.85;
      const pt = (r: number, tw: number, u: number, side: number): V3 => {
        const a = baseAngle + tw + u * span;
        const y = r * 0.12 * side + r * pitch(tw) * (u - 0.5) * 0.35;
        return [Math.cos(a) * r, y, Math.sin(a) * r];
      };
      const A = pt(r0, tw0, 0, 1);
      const B = pt(r1, tw1, 0, 1);
      const C = pt(r1, tw1, 1, 1);
      const D = pt(r0, tw0, 1, 1);
      const A2 = pt(r0, tw0, 0, -1);
      const B2 = pt(r1, tw1, 0, -1);
      const C2 = pt(r1, tw1, 1, -1);
      const D2 = pt(r0, tw0, 1, -1);
      tris.push(...quad(A, B, C, D));
      tris.push(...quad(B2, A2, D2, C2));
      tris.push(...quad(A2, B2, B, A));
      tris.push(...quad(D, C, C2, D2));
      if (s === 0) tris.push(...quad(A, A2, D2, D));
      if (s === radial - 1) tris.push(...quad(B, C, C2, B2));
    }
  }

  // central hub cylinder + nose cone
  const hn = 40;
  for (let i = 0; i < hn; i++) {
    const a0 = (i / hn) * Math.PI * 2;
    const a1 = ((i + 1) / hn) * Math.PI * 2;
    const rh = 0.46;
    const top: V3 = [0, 0.55, 0];
    const p0: V3 = [Math.cos(a0) * rh, 0.18, Math.sin(a0) * rh];
    const p1: V3 = [Math.cos(a1) * rh, 0.18, Math.sin(a1) * rh];
    const b0: V3 = [Math.cos(a0) * rh, -0.32, Math.sin(a0) * rh];
    const b1: V3 = [Math.cos(a1) * rh, -0.32, Math.sin(a1) * rh];
    tris.push(tri(top, p0, p1));
    tris.push(...quad(p0, b0, b1, p1));
    tris.push(tri([0, -0.32, 0], b1, b0));
  }
  // outer shroud ring (thin torus)
  const su = 56;
  const sv = 10;
  for (let i = 0; i < su; i++) {
    const u0 = (i / su) * Math.PI * 2;
    const u1 = ((i + 1) / su) * Math.PI * 2;
    for (let j = 0; j < sv; j++) {
      const v0 = (j / sv) * Math.PI * 2;
      const v1 = ((j + 1) / sv) * Math.PI * 2;
      const p = (u: number, v: number): V3 => [
        (1.52 + 0.045 * Math.cos(v)) * Math.cos(u),
        0.045 * Math.sin(v) - 0.08,
        (1.52 + 0.045 * Math.cos(v)) * Math.sin(u),
      ];
      tris.push(...quad(p(u0, v0), p(u1, v0), p(u1, v1), p(u0, v1)));
    }
  }
  return tris;
}

const MESH_CACHE: Partial<Record<ShapeId, Tri[]>> = {};
function getMesh(id: ShapeId): Tri[] {
  if (!MESH_CACHE[id]) {
    if (id === 'cone') MESH_CACHE[id] = buildCone();
    else if (id === 'torus') MESH_CACHE[id] = buildTorus();
    else if (id === 'gear') MESH_CACHE[id] = buildGear();
    else MESH_CACHE[id] = buildTurbine();
  }
  return MESH_CACHE[id]!;
}

function parseHex(hex: string, fallback: [number, number, number]): [number, number, number] {
  const s = hex.trim().replace('#', '');
  if (s.length !== 6) return fallback;
  const n = parseInt(s, 16);
  if (Number.isNaN(n)) return fallback;
  return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
}

function cross(a: V3, b: V3): V3 {
  return [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
}

export const ModelMesh: React.FC<{
  shape: ShapeId;
  autoRotate: boolean;
  accent: string;
  theme: 'dark' | 'light';
}> = ({ shape, autoRotate, accent, theme }) => {
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const rotX = useRef(0.52);
  const rotY = useRef(0.6);
  const dragging = useRef(false);
  const last = useRef({ x: 0, y: 0 });
  const [interacting, setInteracting] = useState(false);

  useEffect(() => {
    rotX.current = shape === 'torus' || shape === 'gear' ? 0.75 : 0.48;
  }, [shape]);

  useEffect(() => {
    let raf = 0;
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const draw = () => {
      const rect = canvas.getBoundingClientRect();
      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      const w = Math.max(1, Math.round(rect.width * dpr));
      const h = Math.max(1, Math.round(rect.height * dpr));
      if (canvas.width !== w || canvas.height !== h) {
        canvas.width = w;
        canvas.height = h;
      }
      ctx.clearRect(0, 0, w, h);

      if (!dragging.current && autoRotate) rotY.current += 0.011;

      const styles = getComputedStyle(document.documentElement);
      const c1 = parseHex(accent || styles.getPropertyValue('--accent'), [79, 140, 255]);
      const accent2Hex = styles.getPropertyValue('--accent-2') || '#22d3ee';
      const c2 = parseHex(accent2Hex, [34, 211, 238]);

      // ambient glow disc
      const cx = w * 0.5;
      const cy = h * 0.52;
      const grad = ctx.createRadialGradient(cx, cy, 0, cx, cy, Math.min(w, h) * 0.48);
      grad.addColorStop(0, `rgba(${c1[0]},${c1[1]},${c1[2]},${theme === 'dark' ? 0.24 : 0.16})`);
      grad.addColorStop(0.55, `rgba(${c2[0]},${c2[1]},${c2[2]},${theme === 'dark' ? 0.08 : 0.06})`);
      grad.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = grad;
      ctx.fillRect(0, 0, w, h);

      // ground HUD rings
      ctx.save();
      ctx.translate(cx, h * 0.84);
      ctx.strokeStyle = theme === 'dark' ? 'rgba(148,163,184,0.12)' : 'rgba(100,116,139,0.14)';
      ctx.lineWidth = 1 * dpr;
      for (const rr of [0.32, 0.42]) {
        ctx.beginPath();
        ctx.ellipse(0, 0, Math.min(w, h) * rr, Math.min(w, h) * rr * 0.2, 0, 0, Math.PI * 2);
        ctx.stroke();
      }
      ctx.restore();

      const cosY = Math.cos(rotY.current);
      const sinY = Math.sin(rotY.current);
      const cosX = Math.cos(rotX.current);
      const sinX = Math.sin(rotX.current);
      const mesh = getMesh(shape);
      const scale = Math.min(w, h) * 0.29;
      const camDist = 5.2;

      const rot = (p: V3): V3 => {
        // tilt mesh slightly upright around X first
        const x1 = p[0];
        const y1 = p[1] * cosX - p[2] * sinX;
        const z1 = p[1] * sinX + p[2] * cosX;
        const x2 = x1 * cosY + z1 * sinY;
        const z2 = -x1 * sinY + z1 * cosY;
        return [x2, y1, z2];
      };

      type RenderTri = { pts: [number, number, number][]; depth: number; shade: number; tint: number; spec: number };
      const list: RenderTri[] = [];
      const lx = -0.42;
      const ly = -0.72;
      const lz = 0.56;
      const llen = Math.hypot(lx, ly, lz);

      for (let i = 0; i < mesh.length; i++) {
        const p0 = rot(mesh[i][0]);
        const p1 = rot(mesh[i][1]);
        const p2 = rot(mesh[i][2]);
        const e1: V3 = [p1[0] - p0[0], p1[1] - p0[1], p1[2] - p0[2]];
        const e2: V3 = [p2[0] - p0[0], p2[1] - p0[1], p2[2] - p0[2]];
        const n = cross(e1, e2);
        const nl = Math.hypot(n[0], n[1], n[2]) || 1;
        let nx = n[0] / nl;
        let ny = n[1] / nl;
        let nz = n[2] / nl;
        // Double-sided CAD shading: orient every facet normal toward the viewer
        if (nz < 0) {
          nx = -nx;
          ny = -ny;
          nz = -nz;
        }
        const vis = Math.max(0.12, (nx * lx + ny * ly + nz * lz) / llen);
        const rim = Math.pow(1 - Math.max(0, nz), 2.2);
        const spec = Math.pow(Math.max(0, nx * -0.3 + ny * -0.5 + nz * 0.8), 20);
        const shade = 0.22 + vis * 0.68 + rim * 0.28;
        const tint = Math.min(1, Math.max(0, 0.5 + nx * 0.4 + ny * 0.25));
        const pts: [number, number, number][] = [p0, p1, p2].map((p) => {
          const k = camDist / (camDist - p[2]);
          return [cx + p[0] * scale * k, cy - p[1] * scale * k, p[2]];
        });
        list.push({
          pts,
          depth: (p0[2] + p1[2] + p2[2]) / 3,
          shade,
          tint,
          spec,
        });
      }

      list.sort((a, b) => a.depth - b.depth);
      for (const t of list) {
        const s = t.shade;
        const r = Math.min(255, Math.round((c1[0] * (1 - t.tint * 0.55) + c2[0] * t.tint * 0.55) * s + 255 * t.spec * 0.42));
        const g = Math.min(255, Math.round((c1[1] * (1 - t.tint * 0.55) + c2[1] * t.tint * 0.55) * s + 255 * t.spec * 0.42));
        const b = Math.min(255, Math.round((c1[2] * (1 - t.tint * 0.55) + c2[2] * t.tint * 0.55) * s + 255 * t.spec * 0.42));
        ctx.beginPath();
        ctx.moveTo(t.pts[0][0], t.pts[0][1]);
        ctx.lineTo(t.pts[1][0], t.pts[1][1]);
        ctx.lineTo(t.pts[2][0], t.pts[2][1]);
        ctx.closePath();
        ctx.fillStyle = `rgb(${r},${g},${b})`;
        ctx.fill();
        ctx.strokeStyle = theme === 'dark' ? 'rgba(255,255,255,0.045)' : 'rgba(255,255,255,0.18)';
        ctx.lineWidth = 0.6 * dpr;
        ctx.stroke();
      }

      raf = requestAnimationFrame(draw);
    };

    raf = requestAnimationFrame(draw);
    return () => cancelAnimationFrame(raf);
  }, [shape, autoRotate, accent, theme]);

  return (
    <canvas
      ref={canvasRef}
      className={`model-canvas ${interacting ? 'is-dragging' : ''}`}
      role="img"
      aria-label={`3D ${shape}`}
      onPointerDown={(e) => {
        dragging.current = true;
        setInteracting(true);
        last.current = { x: e.clientX, y: e.clientY };
        (e.target as HTMLCanvasElement).setPointerCapture(e.pointerId);
      }}
      onPointerMove={(e) => {
        if (!dragging.current) return;
        const dx = e.clientX - last.current.x;
        const dy = e.clientY - last.current.y;
        last.current = { x: e.clientX, y: e.clientY };
        rotY.current += dx * 0.011;
        rotX.current = Math.max(-1.35, Math.min(1.35, rotX.current + dy * 0.011));
      }}
      onPointerUp={() => {
        dragging.current = false;
        setInteracting(false);
      }}
      onPointerCancel={() => {
        dragging.current = false;
        setInteracting(false);
      }}
    />
  );
};
