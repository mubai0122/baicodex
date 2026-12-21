//! baimodel: the in-process triangle mesh kernel behind `model3d` with engine=mesh.
//!
//! Every helper in this file is a pure geometry function: build a mesh from a
//! primitive, transform a mesh, extrude a 2D outline, then serialize STL or OBJ.
//! The session layer in lib.rs owns one [`Mesh`] and dispatches JSON ops onto it.

/// A flat-shaded triangle mesh. Vertex indices point into `verts`.
#[derive(Clone, Default)]
pub struct Mesh {
    pub verts: Vec<[f32; 3]>,
    pub tris: Vec<[u32; 3]>,
}

/// Axis aligned bounds, used by the `info` op and to reject empty results.
pub struct Bounds {
    pub min: [f32; 3],
    pub max: [f32; 3],
}

impl Mesh {
    /// Empty mesh with all buffers ready.
    pub fn new() -> Self {
        Mesh::default()
    }

    /// Append another mesh, shifting its indices by the current vertex count.
    pub fn append(&mut self, other: &Mesh) {
        let base = self.verts.len() as u32;
        self.verts.extend_from_slice(&other.verts);
        self.tris.extend(other.tris.iter().map(|t| [t[0] + base, t[1] + base, t[2] + base]));
    }

    /// Add one triangle from explicit points. Skips degenerate triangles so an
    /// outline with a repeated point never poisons the export.
    pub fn tri(&mut self, a: [f32; 3], b: [f32; 3], c: [f32; 3]) {
        let u = sub(b, a);
        let v = sub(c, a);
        let n = cross(u, v);
        if n[0] * n[0] + n[1] * n[1] + n[2] * n[2] < 1.0e-12 {
            return;
        }
        let i = self.verts.len() as u32;
        self.verts.extend_from_slice(&[a, b, c]);
        self.tris.push([i, i + 1, i + 2]);
    }

    /// Add a quad split into two triangles. Shared edges between faces keep a
    /// consistent winding so STL normals all point outward.
    pub fn quad(&mut self, a: [f32; 3], b: [f32; 3], c: [f32; 3], d: [f32; 3]) {
        self.tri(a, b, c);
        self.tri(a, c, d);
    }

    /// Move every vertex by an offset.
    pub fn translate(&mut self, d: [f32; 3]) {
        for v in &mut self.verts {
            v[0] += d[0];
            v[1] += d[1];
            v[2] += d[2];
        }
    }

    /// Scale around the origin, per axis.
    pub fn scale(&mut self, s: [f32; 3]) {
        for v in &mut self.verts {
            v[0] *= s[0];
            v[1] *= s[1];
            v[2] *= s[2];
        }
    }

    /// Rotate around the origin: X then Y then Z, angles in degrees.
    pub fn rotate(&mut self, deg: [f32; 3]) {
        let (sx, cx) = sin_cos(deg[0]);
        let (sy, cy) = sin_cos(deg[1]);
        let (sz, cz) = sin_cos(deg[2]);
        for v in &mut self.verts {
            let (x, y, z) = (v[0], v[1], v[2]);
            let (y, z) = (y * cx - z * sx, y * sx + z * cx);
            let (x, z) = (x * cy + z * sy, -x * sy + z * cy);
            let (x, y) = (x * cz - y * sz, x * sz + y * cz);
            *v = [x, y, z];
        }
    }

    /// Flip triangle winding, which mirrors the normals across a plane.
    pub fn flip(&mut self) {
        for t in &mut self.tris {
            t.swap(1, 2);
        }
    }

    /// Bounding box, or None when the mesh has no vertices.
    pub fn bounds(&self) -> Option<Bounds> {
        let first = *self.verts.first()?;
        let mut min = first;
        let mut max = first;
        for v in &self.verts {
            for i in 0..3 {
                min[i] = min[i].min(v[i]);
                max[i] = max[i].max(v[i]);
            }
        }
        Some(Bounds { min, max })
    }

    /// Binary STL: 80 byte header, triangle count, then 50 bytes per triangle.
    pub fn to_stl(&self) -> Vec<u8> {
        let mut out = Vec::with_capacity(84 + self.tris.len() * 50);
        let mut head = [0u8; 80];
        let tag = b"Baicodex baimodel";
        head[..tag.len()].copy_from_slice(tag);
        out.extend_from_slice(&head);
        out.extend_from_slice(&(self.tris.len() as u32).to_le_bytes());
        for t in &self.tris {
            let a = self.verts[t[0] as usize];
            let b = self.verts[t[1] as usize];
            let c = self.verts[t[2] as usize];
            let n = normalize(cross(sub(b, a), sub(c, a)));
            for p in [n, a, b, c] {
                for k in 0..3 {
                    out.extend_from_slice(&p[k].to_le_bytes());
                }
            }
            out.extend_from_slice(&0u16.to_le_bytes());
        }
        out
    }

    /// Wavefront OBJ with one vertex line per mesh vertex and 1-based faces.
    pub fn to_obj(&self) -> Vec<u8> {
        let mut s = String::with_capacity(64 + self.verts.len() * 32 + self.tris.len() * 24);
        s.push_str("# Baicodex baimodel\n");
        for v in &self.verts {
            s.push_str(&format!("v {:.5} {:.5} {:.5}\n", v[0], v[1], v[2]));
        }
        for t in &self.tris {
            s.push_str(&format!("f {} {} {}\n", t[0] + 1, t[1] + 1, t[2] + 1));
        }
        s.into_bytes()
    }
}

/// Unit vector, zero vector when the input has no length.
fn normalize(v: [f32; 3]) -> [f32; 3] {
    let l = (v[0] * v[0] + v[1] * v[1] + v[2] * v[2]).sqrt();
    if l < 1.0e-12 {
        [0.0, 0.0, 0.0]
    } else {
        [v[0] / l, v[1] / l, v[2] / l]
    }
}

fn sub(a: [f32; 3], b: [f32; 3]) -> [f32; 3] {
    [a[0] - b[0], a[1] - b[1], a[2] - b[2]]
}

fn cross(a: [f32; 3], b: [f32; 3]) -> [f32; 3] {
    [
        a[1] * b[2] - a[2] * b[1],
        a[2] * b[0] - a[0] * b[2],
        a[0] * b[1] - a[1] * b[0],
    ]
}

/// Sine and cosine of an angle given in degrees.
fn sin_cos(deg: f32) -> (f32, f32) {
    let r = deg.to_radians();
    (r.sin(), r.cos())
}

/// Axis aligned box centred on the origin, then translated to `at`.
pub fn box_mesh(size: [f32; 3], at: [f32; 3]) -> Mesh {
    let (hx, hy, hz) = (size[0] * 0.5, size[1] * 0.5, size[2] * 0.5);
    let p = |x: f32, y: f32, z: f32| [x + at[0], y + at[1], z + at[2]];
    let mut m = Mesh::new();
    let (a, b, c, d) = (p(-hx, -hy, hz), p(hx, -hy, hz), p(hx, hy, hz), p(-hx, hy, hz));
    m.quad(a, b, c, d);
    let (e, f, g, h) = (p(-hx, -hy, -hz), p(hx, -hy, -hz), p(hx, hy, -hz), p(-hx, hy, -hz));
    m.quad(e, h, g, f);
    m.quad(a, d, h, e);
    m.quad(b, f, g, c);
    m.quad(a, e, f, b);
    m.quad(d, c, g, h);
    m
}

/// UV sphere: `rings` latitudes and `seg` longitudes.
pub fn sphere_mesh(r: f32, seg: u32, rings: u32, at: [f32; 3]) -> Mesh {
    let seg = seg.clamp(3, 128);
    let rings = rings.clamp(2, 64);
    let mut m = Mesh::new();
    let pt = |i: u32, j: u32| -> [f32; 3] {
        let theta = std::f32::consts::PI * (i as f32) / (rings as f32);
        let phi = 2.0 * std::f32::consts::PI * (j as f32) / (seg as f32);
        [
            at[0] + r * theta.sin() * phi.cos(),
            at[1] + r * theta.sin() * phi.sin(),
            at[2] + r * theta.cos(),
        ]
    };
    for i in 0..rings {
        for j in 0..seg {
            let (a, b) = (pt(i, j), pt(i, j + 1));
            let (c, d) = (pt(i + 1, j), pt(i + 1, j + 1));
            // Poles collapse one row to a single point; only emit the live half.
            if i == 0 {
                m.tri(a, c, d);
            } else if i + 1 == rings {
                m.tri(a, b, c);
            } else {
                m.quad(a, b, d, c);
            }
        }
    }
    m
}

/// Truncated cone standing on `at` along Z: `r1` at the bottom, `r2` at the top.
/// A cylinder is the r1 == r2 case, a cone is r2 == 0.
pub fn cone_mesh(r1: f32, r2: f32, h: f32, seg: u32, at: [f32; 3]) -> Mesh {
    let seg = seg.clamp(3, 128);
    let mut m = Mesh::new();
    let ring = |rad: f32, z: f32, j: u32| -> [f32; 3] {
        let a = 2.0 * std::f32::consts::PI * (j as f32) / (seg as f32);
        [at[0] + rad * a.cos(), at[1] + rad * a.sin(), at[2] + z]
    };
    let base = [at[0], at[1], at[2]];
    let top = [at[0], at[1], at[2] + h];
    for j in 0..seg {
        let (a, b) = (ring(r1, 0.0, j), ring(r1, 0.0, j + 1));
        if r2 <= 1.0e-6 {
            m.tri(a, b, top);
        } else {
            let (c, d) = (ring(r2, h, j + 1), ring(r2, h, j));
            m.quad(a, b, c, d);
            m.tri(top, d, c);
        }
        m.tri(base, a, b);
    }
    if r2 > 1.0e-6 {
        for j in 1..seg - 1 {
            let (c, d) = (ring(r2, h, j), ring(r2, h, j + 1));
            m.tri(top, c, d);
        }
    }
    m
}

/// Torus lying in the XY plane, major radius `r`, tube radius `t`.
pub fn torus_mesh(r: f32, t: f32, seg: u32, rings: u32, at: [f32; 3]) -> Mesh {
    let seg = seg.clamp(3, 128);
    let rings = rings.clamp(3, 64);
    let mut m = Mesh::new();
    let pt = |i: u32, j: u32| -> [f32; 3] {
        let u = 2.0 * std::f32::consts::PI * (i as f32) / (seg as f32);
        let v = 2.0 * std::f32::consts::PI * (j as f32) / (rings as f32);
        let rr = r + t * v.cos();
        [
            at[0] + rr * u.cos(),
            at[1] + rr * u.sin(),
            at[2] + t * v.sin(),
        ]
    };
    for i in 0..seg {
        for j in 0..rings {
            let (a, b) = (pt(i, j), pt(i + 1, j));
            let (c, d) = (pt(i + 1, j + 1), pt(i, j + 1));
            m.quad(a, b, c, d);
        }
    }
    m
}

/// Extrude a closed 2D polygon along Z from 0 to `h`, ear clipping the caps.
/// Returns None when the outline has fewer than three points or zero area.
pub fn extrude_mesh(points: &[[f32; 2]], h: f32, at: [f32; 3]) -> Option<Mesh> {
    if points.len() < 3 || h.abs() < 1.0e-6 {
        return None;
    }
    let mut pts: Vec<[f32; 2]> = points.to_vec();
    // A zero area outline has no volume: reject it before ear clipping can loop.
    if signed_area(&pts).abs() < 1.0e-6 {
        return None;
    }
    if signed_area(&pts) < 0.0 {
        pts.reverse();
    }
    let caps = triangulate(&pts)?;
    let mut m = Mesh::new();
    let low = |p: [f32; 2]| [p[0] + at[0], p[1] + at[1], at[2]];
    let high = |p: [f32; 2]| [p[0] + at[0], p[1] + at[1], at[2] + h];
    for t in &caps {
        m.tri(low(pts[t[0]]), low(pts[t[2]]), low(pts[t[1]]));
        m.tri(high(pts[t[0]]), high(pts[t[1]]), high(pts[t[2]]));
    }
    for i in 0..pts.len() {
        let j = (i + 1) % pts.len();
        m.quad(low(pts[i]), low(pts[j]), high(pts[j]), high(pts[i]));
    }
    Some(m)
}

/// Twice the signed area; positive means counter clockwise.
fn signed_area(p: &[[f32; 2]]) -> f32 {
    let mut s = 0.0f32;
    for i in 0..p.len() {
        let j = (i + 1) % p.len();
        s += p[i][0] * p[j][1] - p[j][0] * p[i][1];
    }
    s * 0.5
}

/// Ear clipping triangulation for a simple counter clockwise polygon.
/// Returns the triangle index triples, or None when the polygon is broken.
fn triangulate(p: &[[f32; 2]]) -> Option<Vec<[usize; 3]>> {
    let n = p.len();
    if n < 3 {
        return None;
    }
    let mut idx: Vec<usize> = (0..n).collect();
    let mut out = Vec::with_capacity(n - 2);
    let mut guard = 0usize;
    while idx.len() > 3 {
        let mut cut = None;
        for i in 0..idx.len() {
            let a = idx[(i + idx.len() - 1) % idx.len()];
            let b = idx[i];
            let c = idx[(i + 1) % idx.len()];
            if cross2(p[a], p[b], p[c]) <= 0.0 {
                continue;
            }
            let mut inside = false;
            for &o in &idx {
                if o == a || o == b || o == c {
                    continue;
                }
                if point_in_tri(p[o], p[a], p[b], p[c]) {
                    inside = true;
                    break;
                }
            }
            if !inside {
                cut = Some((i, a, b, c));
                break;
            }
        }
        let (i, a, b, c) = cut?;
        out.push([a, b, c]);
        idx.remove(i);
        guard += 1;
        if guard > n * n {
            return None;
        }
    }
    out.push([idx[0], idx[1], idx[2]]);
    Some(out)
}

fn cross2(a: [f32; 2], b: [f32; 2], c: [f32; 2]) -> f32 {
    (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0])
}

fn point_in_tri(p: [f32; 2], a: [f32; 2], b: [f32; 2], c: [f32; 2]) -> bool {
    let d1 = cross2(a, b, p);
    let d2 = cross2(b, c, p);
    let d3 = cross2(c, a, p);
    d1 >= 0.0 && d2 >= 0.0 && d3 >= 0.0
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn box_has_twelve_triangles() {
        let m = box_mesh([2.0, 2.0, 2.0], [0.0, 0.0, 0.0]);
        assert_eq!(m.tris.len(), 12);
        let b = m.bounds().unwrap();
        assert!((b.max[0] - 1.0).abs() < 1e-5);
    }

    #[test]
    fn sphere_is_closed_and_bounded() {
        let m = sphere_mesh(1.0, 16, 8, [0.0, 0.0, 0.0]);
        assert!(m.tris.len() > 16);
        let b = m.bounds().unwrap();
        assert!(b.max[2] <= 1.0 + 1e-4 && b.min[2] >= -1.0 - 1e-4);
    }

    #[test]
    fn cone_tip_reduces_to_unit_height() {
        let m = cone_mesh(1.0, 0.0, 2.0, 12, [0.0, 0.0, 0.0]);
        let b = m.bounds().unwrap();
        assert!((b.max[2] - 2.0).abs() < 1e-5);
    }

    #[test]
    fn extrude_uses_ear_clipping() {
        let pts = vec![[0.0, 0.0], [2.0, 0.0], [2.0, 2.0], [0.0, 2.0]];
        let m = extrude_mesh(&pts, 1.0, [0.0, 0.0, 0.0]).unwrap();
        assert_eq!(m.tris.len(), 12, "2 caps + 4 sides = 12 triangles");
        let b = m.bounds().unwrap();
        assert!((b.max[2] - 1.0).abs() < 1e-5);
    }

    #[test]
    fn extrude_rejects_degenerate_outline() {
        assert!(extrude_mesh(&[[0.0, 0.0], [1.0, 1.0]], 1.0, [0.0; 3]).is_none());
        let line = vec![[0.0, 0.0], [1.0, 0.0], [2.0, 0.0]];
        assert!(extrude_mesh(&line, 1.0, [0.0; 3]).is_none());
    }

    #[test]
    fn stl_length_matches_triangle_count() {
        let m = box_mesh([1.0, 1.0, 1.0], [0.0; 3]);
        let stl = m.to_stl();
        assert_eq!(stl.len(), 84 + m.tris.len() * 50);
        let n = u32::from_le_bytes([stl[80], stl[81], stl[82], stl[83]]);
        assert_eq!(n as usize, m.tris.len());
    }

    #[test]
    fn obj_counts_lines() {
        let m = box_mesh([1.0, 1.0, 1.0], [0.0; 3]);
        let s = String::from_utf8(m.to_obj()).unwrap();
        assert_eq!(s.lines().filter(|l| l.starts_with("v ")).count(), m.verts.len());
        assert_eq!(s.lines().filter(|l| l.starts_with("f ")).count(), m.tris.len());
    }

    #[test]
    fn rotate_turns_x_into_y() {
        // A non-degenerate box shifted to +X must land on +Y after a 90 degree Z turn.
        let mut m = box_mesh([2.0, 2.0, 2.0], [0.0; 3]);
        m.translate([1.0, 0.0, 0.0]);
        m.rotate([0.0, 0.0, 90.0]);
        let b = m.bounds().unwrap();
        assert!((b.max[1] - 2.0).abs() < 1e-4);
        assert!((b.min[0] - -1.0).abs() < 1e-4);
    }
}