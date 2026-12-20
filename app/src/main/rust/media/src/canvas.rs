//! RGBA8 raster canvas with analytic antialiasing.
//!
//! Everything is drawn as a signed distance field evaluated per pixel, which keeps
//! circles, capsules and rounded rectangles smooth at any size without multisample
//! buffers. Alpha is straight (not premultiplied) so the JNI layer can hand pixels
//! to Android Bitmap and MediaCodec without a conversion pass.

/// Straight-alpha RGBA frame buffer.
#[derive(Clone)]
pub struct Canvas {
    pub w: u32,
    pub h: u32,
    /// RGBA8, row major, no padding.
    pub px: Vec<u8>,
}

/// Packed color helpers. Public API accepts `0xRRGGBBAA` so script languages can
/// pass a single integer instead of four floats.
#[inline]
pub fn rgba(r: u8, g: u8, b: u8, a: u8) -> u32 {
    ((r as u32) << 24) | ((g as u32) << 16) | ((b as u32) << 8) | (a as u32)
}

#[inline]
fn unpack(c: u32) -> [f32; 4] {
    [
        ((c >> 24) & 0xff) as f32,
        ((c >> 16) & 0xff) as f32,
        ((c >> 8) & 0xff) as f32,
        (c & 0xff) as f32,
    ]
}

/// Coverage curve for a signed distance: 1 fully inside, 0 fully outside.
#[inline]
fn coverage(d: f32) -> f32 {
    // One pixel wide transition band centered on the edge.
    (0.5 - d).clamp(0.0, 1.0)
}

impl Canvas {
    pub fn new(w: u32, h: u32, bg: u32) -> Canvas {
        let (w, h) = (w.max(1), h.max(1));
        let mut px = vec![0u8; (w as usize) * (h as usize) * 4];
        let c = unpack(bg);
        for i in 0..(w as usize * h as usize) {
            let o = i * 4;
            px[o] = c[0] as u8;
            px[o + 1] = c[1] as u8;
            px[o + 2] = c[2] as u8;
            px[o + 3] = c[3] as u8;
        }
        Canvas { w, h, px }
    }

    /// Source-over blend of one pixel with an extra coverage multiplier.
    #[inline]
    fn blend(&mut self, x: i32, y: i32, c: [f32; 4], cov: f32) {
        if x < 0 || y < 0 || x >= self.w as i32 || y >= self.h as i32 {
            return;
        }
        let a_s = (c[3] / 255.0) * cov;
        if a_s <= 0.0 {
            return;
        }
        let o = ((y as u32 * self.w + x as u32) * 4) as usize;
        let d = &mut self.px[o..o + 4];
        let a_d = d[3] as f32 / 255.0;
        let out_a = a_s + a_d * (1.0 - a_s);
        if out_a <= 0.0 {
            d[0] = 0;
            d[1] = 0;
            d[2] = 0;
            d[3] = 0;
            return;
        }
        for k in 0..3 {
            let src = c[k] * a_s;
            let dst = d[k] as f32 * a_d * (1.0 - a_s);
            d[k] = ((src + dst) / out_a).round().clamp(0.0, 255.0) as u8;
        }
        d[3] = (out_a * 255.0).round().clamp(0.0, 255.0) as u8;
    }

    /// Blend a single straight-alpha pixel. Used by the glyph rasterizer, which
    /// already carries its own coverage in `alpha` (0..1) and must not re-derive it.
    #[inline]
    pub fn blit_px(&mut self, x: i32, y: i32, r: f32, g: f32, b: f32, alpha: f32) {
        self.blend(x, y, [r, g, b, 255.0], alpha);
    }

    /// Replace every pixel; used by full-frame gradients and clear().
    pub fn clear(&mut self, c: u32) {
        let v = unpack(c);
        for i in 0..(self.w as usize * self.h as usize) {
            let o = i * 4;
            self.px[o] = v[0] as u8;
            self.px[o + 1] = v[1] as u8;
            self.px[o + 2] = v[2] as u8;
            self.px[o + 3] = v[3] as u8;
        }
    }

    /// Axis aligned rectangle. `w`/`h` may be negative to grow leftwards/upwards.
    pub fn rect(&mut self, x: f32, y: f32, w: f32, h: f32, c: u32) {
        self.round_rect(x, y, w, h, 0.0, c)
    }

    /// Rectangle with corner radius; radius is clamped to half the shortest side.
    pub fn round_rect(&mut self, x: f32, y: f32, w: f32, h: f32, r: f32, c: u32) {
        let (x0, x1) = if w >= 0.0 { (x, x + w) } else { (x + w, x) };
        let (y0, y1) = if h >= 0.0 { (y, y + h) } else { (y + h, y) };
        let col = unpack(c);
        let hw = (x1 - x0) * 0.5;
        let hh = (y1 - y0) * 0.5;
        let cx = x0 + hw;
        let cy = y0 + hh;
        let r = r.min(hw).min(hh).max(0.0);
        let qx = hw - r;
        let qy = hh - r;
        let xs = (x0.floor() as i32).max(0);
        let xe = (x1.ceil() as i32).min(self.w as i32);
        let ys = (y0.floor() as i32).max(0);
        let ye = (y1.ceil() as i32).min(self.h as i32);
        for py in ys..ye {
            for px in xs..xe {
                let dx = (px as f32 + 0.5 - cx).abs() - qx;
                let dy = (py as f32 + 0.5 - cy).abs() - qy;
                let d = if r <= 0.0 {
                    dx.max(dy)
                } else {
                    let ax = dx.max(0.0);
                    let ay = dy.max(0.0);
                    (ax * ax + ay * ay).sqrt() + dx.max(dy).min(0.0) - r
                };
                let cov = coverage(d);
                if cov > 0.0 {
                    self.blend(px, py, col, cov);
                }
            }
        }
    }

    /// Filled circle using the analytic radius distance field.
    pub fn circle(&mut self, cx: f32, cy: f32, r: f32, c: u32) {
        if r <= 0.0 {
            return;
        }
        let col = unpack(c);
        let xs = ((cx - r - 1.0).floor() as i32).max(0);
        let xe = ((cx + r + 1.0).ceil() as i32).min(self.w as i32);
        let ys = ((cy - r - 1.0).floor() as i32).max(0);
        let ye = ((cy + r + 1.0).ceil() as i32).min(self.h as i32);
        for py in ys..ye {
            for px in xs..xe {
                let dx = px as f32 + 0.5 - cx;
                let dy = py as f32 + 0.5 - cy;
                let d = (dx * dx + dy * dy).sqrt() - r;
                let cov = coverage(d);
                if cov > 0.0 {
                    self.blend(px, py, col, cov);
                }
            }
        }
    }

    /// Ring / circle outline.
    pub fn ring(&mut self, cx: f32, cy: f32, r: f32, width: f32, c: u32) {
        let half = (width * 0.5).max(0.5);
        let col = unpack(c);
        let rr = r + half + 1.0;
        let xs = ((cx - rr).floor() as i32).max(0);
        let xe = ((cx + rr).ceil() as i32).min(self.w as i32);
        let ys = ((cy - rr).floor() as i32).max(0);
        let ye = ((cy + rr).ceil() as i32).min(self.h as i32);
        for py in ys..ye {
            for px in xs..xe {
                let dx = px as f32 + 0.5 - cx;
                let dy = py as f32 + 0.5 - cy;
                let d = (dx * dx + dy * dy).sqrt() - r;
                let cov = coverage(d.abs() - half);
                if cov > 0.0 {
                    self.blend(px, py, col, cov);
                }
            }
        }
    }

    /// Thick line drawn as a capsule so joins and caps stay round.
    pub fn line(&mut self, x1: f32, y1: f32, x2: f32, y2: f32, width: f32, c: u32) {
        let half = (width * 0.5).max(0.5);
        let col = unpack(c);
        let xs = ((x1.min(x2) - half - 1.0).floor() as i32).max(0);
        let xe = ((x1.max(x2) + half + 1.0).ceil() as i32).min(self.w as i32);
        let ys = ((y1.min(y2) - half - 1.0).floor() as i32).max(0);
        let ye = ((y1.max(y2) + half + 1.0).ceil() as i32).min(self.h as i32);
        let ex = x2 - x1;
        let ey = y2 - y1;
        let len2 = ex * ex + ey * ey;
        for py in ys..ye {
            for px in xs..xe {
                let qx = px as f32 + 0.5 - x1;
                let qy = py as f32 + 0.5 - y1;
                let t = if len2 <= f32::EPSILON {
                    0.0
                } else {
                    ((qx * ex + qy * ey) / len2).clamp(0.0, 1.0)
                };
                let dx = qx - ex * t;
                let dy = qy - ey * t;
                let d = (dx * dx + dy * dy).sqrt() - half;
                let cov = coverage(d);
                if cov > 0.0 {
                    self.blend(px, py, col, cov);
                }
            }
        }
    }

    /// Filled polygon via even-odd scanline with 4x vertical supersampling.
    pub fn polygon(&mut self, pts: &[(f32, f32)], c: u32) {
        if pts.len() < 3 {
            return;
        }
        let col = unpack(c);
        let ymin = pts.iter().map(|p| p.1).fold(f32::MAX, f32::min).floor().max(0.0) as i32;
        let ymax = (pts.iter().map(|p| p.1).fold(f32::MIN, f32::max).ceil() as i32).min(self.h as i32);
        const SS: i32 = 4;
        let mut xs: Vec<f32> = Vec::with_capacity(16);
        for py in ymin..ymax {
            let mut cov_row = vec![0f32; self.w as usize];
            for s in 0..SS {
                let sy = py as f32 + (s as f32 + 0.5) / SS as f32;
                xs.clear();
                for i in 0..pts.len() {
                    let (ax, ay) = pts[i];
                    let (bx, by) = pts[(i + 1) % pts.len()];
                    if (ay <= sy && by > sy) || (by <= sy && ay > sy) {
                        let t = (sy - ay) / (by - ay);
                        xs.push(ax + t * (bx - ax));
                    }
                }
                xs.sort_by(|a, b| a.partial_cmp(b).unwrap_or(std::cmp::Ordering::Equal));
                let mut i = 0;
                while i + 1 < xs.len() {
                    let (xa, xb) = (xs[i], xs[i + 1]);
                    let s0 = xa.max(0.0);
                    let s1 = xb.min(self.w as f32);
                    if s1 > s0 {
                        let x0 = s0.floor() as usize;
                        let x1 = (s1.ceil() as usize).min(self.w as usize);
                        for x in x0..x1 {
                            let xf = x as f32;
                            let ov = (s1.min(xf + 1.0) - s0.max(xf)).max(0.0);
                            cov_row[x] += ov / SS as f32;
                        }
                    }
                    i += 2;
                }
            }
            for (x, cv) in cov_row.iter().enumerate() {
                let cov = (*cv).min(1.0);
                if cov > 0.0 {
                    self.blend(x as i32, py, col, cov);
                }
            }
        }
    }

    /// Linear gradient across the whole canvas. `angle` is in degrees, 0 pointing
    /// right, increasing clockwise.
    pub fn gradient_linear(&mut self, angle: f32, from: u32, to: u32) {
        let a = angle.to_radians();
        let (dx, dy) = (a.cos(), a.sin());
        let w = self.w as f32;
        let h = self.h as f32;
        // Project the four corners to normalize the gradient to [0,1].
        let mut lo = f32::MAX;
        let mut hi = f32::MIN;
        for (cx, cy) in [(0.0, 0.0), (w, 0.0), (0.0, h), (w, h)] {
            let t = cx * dx + cy * dy;
            lo = lo.min(t);
            hi = hi.max(t);
        }
        let span = (hi - lo).max(1e-6);
        let c0 = unpack(from);
        let c1 = unpack(to);
        for py in 0..self.h {
            for px in 0..self.w {
                let t = (((px as f32 + 0.5) * dx + (py as f32 + 0.5) * dy) - lo) / span;
                let t = t.clamp(0.0, 1.0);
                let mut c = [0f32; 4];
                for k in 0..4 {
                    c[k] = c0[k] + (c1[k] - c0[k]) * t;
                }
                self.blend(px as i32, py as i32, c, 1.0);
            }
        }
    }

    /// Radial gradient centered at (cx, cy) with radius r.
    pub fn gradient_radial(&mut self, cx: f32, cy: f32, r: f32, from: u32, to: u32) {
        let r = r.max(1e-6);
        let c0 = unpack(from);
        let c1 = unpack(to);
        for py in 0..self.h {
            for px in 0..self.w {
                let dx = px as f32 + 0.5 - cx;
                let dy = py as f32 + 0.5 - cy;
                let t = ((dx * dx + dy * dy).sqrt() / r).clamp(0.0, 1.0);
                let mut c = [0f32; 4];
                for k in 0..4 {
                    c[k] = c0[k] + (c1[k] - c0[k]) * t;
                }
                self.blend(px as i32, py as i32, c, 1.0);
            }
        }
    }

    /// Box blur run three times to approximate a gaussian. `r` is in pixels.
    pub fn blur(&mut self, r: u32) {
        if r == 0 {
            return;
        }
        let (w, h) = (self.w as usize, self.h as usize);
        let mut tmp = vec![0u8; self.px.len()];
        for _ in 0..3 {
            // Horizontal pass: px -> tmp
            for y in 0..h {
                for x in 0..w {
                    let mut acc = [0u32; 4];
                    let mut n = 0u32;
                    let x0 = x.saturating_sub(r as usize);
                    let x1 = (x + r as usize).min(w - 1);
                    for sx in x0..=x1 {
                        let o = (y * w + sx) * 4;
                        for k in 0..4 {
                            acc[k] += self.px[o + k] as u32;
                        }
                        n += 1;
                    }
                    let o = (y * w + x) * 4;
                    for k in 0..4 {
                        tmp[o + k] = (acc[k] / n.max(1)) as u8;
                    }
                }
            }
            // Vertical pass: tmp -> px
            for x in 0..w {
                for y in 0..h {
                    let mut acc = [0u32; 4];
                    let mut n = 0u32;
                    let y0 = y.saturating_sub(r as usize);
                    let y1 = (y + r as usize).min(h - 1);
                    for sy in y0..=y1 {
                        let o = (sy * w + x) * 4;
                        for k in 0..4 {
                            acc[k] += tmp[o + k] as u32;
                        }
                        n += 1;
                    }
                    let o = (y * w + x) * 4;
                    for k in 0..4 {
                        self.px[o + k] = (acc[k] / n.max(1)) as u8;
                    }
                }
            }
        }
    }

    /// Rotate a sub-rectangle in place, used by spinners and kaleidoscope effects.
    pub fn rotate_rect(&mut self, cx: f32, cy: f32, angle: f32, rad: f32) {
        let a = angle.to_radians();
        let (sa, ca) = (a.sin(), a.cos());
        let r = rad.max(1.0);
        let xs = ((cx - r).floor() as i32).max(0);
        let xe = ((cx + r).ceil() as i32).min(self.w as i32);
        let ys = ((cy - r).floor() as i32).max(0);
        let ye = ((cy + r).ceil() as i32).min(self.h as i32);
        let src = self.px.clone();
        for py in ys..ye {
            for px in xs..xe {
                let dx = px as f32 + 0.5 - cx;
                let dy = py as f32 + 0.5 - cy;
                let sx = (dx * ca + dy * sa + cx).floor() as i32;
                let sy = (-dx * sa + dy * ca + cy).floor() as i32;
                if sx < 0 || sy < 0 || sx >= self.w as i32 || sy >= self.h as i32 {
                    continue;
                }
                let so = ((sy as u32 * self.w + sx as u32) * 4) as usize;
                let o = ((py as u32 * self.w + px as u32) * 4) as usize;
                self.px[o..o + 4].copy_from_slice(&src[so..so + 4]);
            }
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn new_fills_background() {
        let c = Canvas::new(4, 3, 0x11223344);
        assert_eq!(c.px.len(), 4 * 3 * 4);
        assert_eq!(&c.px[0..4], &[0x11, 0x22, 0x33, 0x44]);
    }

    #[test]
    fn rect_covers_exact_pixels() {
        let mut c = Canvas::new(10, 10, 0x00000000);
        c.rect(2.0, 2.0, 3.0, 3.0, 0xff0000ff);
        // Inside pixel is opaque red.
        let o = (2 * 10 + 2) * 4;
        assert_eq!(&c.px[o..o + 4], &[255, 0, 0, 255]);
        // Outside stays transparent.
        let o = (0 * 10 + 0) * 4;
        assert_eq!(&c.px[o..o + 4], &[0, 0, 0, 0]);
    }

    #[test]
    fn circle_center_is_solid_and_far_corner_is_not() {
        let mut c = Canvas::new(40, 40, 0x00000000);
        c.circle(20.0, 20.0, 10.0, 0x00ff00ff);
        let o = (20 * 40 + 20) * 4;
        assert_eq!(c.px[o + 3], 255);
        let o = (0 * 40 + 0) * 4;
        assert_eq!(c.px[o + 3], 0);
    }

    #[test]
    fn line_draws_between_endpoints() {
        let mut c = Canvas::new(32, 32, 0x00000000);
        c.line(4.0, 16.0, 28.0, 16.0, 4.0, 0x0000ffff);
        let o = (16 * 32 + 16) * 4;
        assert_eq!(c.px[o + 3], 255);
        let o = (2 * 32 + 16) * 4;
        assert_eq!(c.px[o + 3], 0);
    }

    #[test]
    fn polygon_fills_triangle() {
        let mut c = Canvas::new(20, 20, 0x00000000);
        c.polygon(&[(2.0, 2.0), (18.0, 2.0), (10.0, 18.0)], 0xffffffff);
        let inside = (6 * 20 + 10) * 4;
        assert!(c.px[inside + 3] > 200);
        let outside = (18 * 20 + 1) * 4;
        assert_eq!(c.px[outside + 3], 0);
    }

    #[test]
    fn gradient_runs_between_two_colors() {
        let mut c = Canvas::new(16, 1, 0x00000000);
        c.gradient_linear(0.0, 0x000000ff, 0xffffffff);
        assert!(c.px[0] < 32);
        let last = (15 * 4) as usize;
        assert!(c.px[last] > 220);
    }

    #[test]
    fn blur_averages_neighbours() {
        let mut c = Canvas::new(9, 1, 0x00000000);
        c.rect(4.0, 0.0, 1.0, 1.0, 0xffffffff);
        c.blur(2);
        // After blur the single lit pixel spreads out, centre no longer 255.
        let centre = (4 * 4) as usize;
        assert!(c.px[centre + 3] < 255);
        let neighbour = (3 * 4) as usize;
        assert!(c.px[neighbour + 3] > 0);
    }

    #[test]
    fn round_rect_clips_corners() {
        let mut c = Canvas::new(20, 20, 0x00000000);
        c.round_rect(0.0, 0.0, 20.0, 20.0, 8.0, 0xffffffff);
        let corner = 0usize;
        assert_eq!(c.px[corner + 3], 0);
        let middle = (10 * 20 + 10) * 4;
        assert_eq!(c.px[middle + 3], 255);
    }
}