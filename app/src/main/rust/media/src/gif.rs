//! Animated GIF encoder: median-cut palette quantization plus LZW.
//!
//! This is the pure Rust video path. It shares the RGBA frame buffer with the
//! MediaCodec MP4 path, so a script can emit both formats from one frame loop.
//! Quantization is per-frame because generated animations are short and a global
//! palette washes out colour transitions.

use crate::canvas::Canvas;

/// One histogram bucket: weight, summed channels.
type Bucket = (u32, u64, u64, u64);

/// Quantize to at most `max_colors` colours, returning the palette and one index per
/// pixel. Median cut on the RGB cube: repeatedly split the box whose widest channel
/// spans the largest range, cutting at the weighted median of that channel.
pub fn quantize(px: &[u8], max_colors: usize) -> (Vec<[u8; 3]>, Vec<u8>) {
    let n = px.len() / 4;
    let max_colors = max_colors.clamp(2, 256);
    // Histogram on 5 bits per channel: small bucket count, no visible loss.
    const BITS: u32 = 5;
    let shift = 8 - BITS;
    let mut buckets: Vec<Bucket> = vec![(0, 0, 0, 0); 1 << (BITS * 3)];
    for i in 0..n {
        let o = i * 4;
        let r = px[o] as u64;
        let g = px[o + 1] as u64;
        let b = px[o + 2] as u64;
        let key = ((((r as u32) >> shift) << (BITS * 2))
            | (((g as u32) >> shift) << BITS)
            | ((b as u32) >> shift)) as usize;
        let e = &mut buckets[key];
        e.0 += 1;
        e.1 += r;
        e.2 += g;
        e.3 += b;
    }
    // Only non-empty buckets take part in the split.
    let pts: Vec<Bucket> = buckets.into_iter().filter(|b| b.0 > 0).collect();
    if pts.is_empty() {
        return (vec![[0, 0, 0]], vec![0u8; n]);
    }

    let mut boxes: Vec<Vec<usize>> = vec![(0..pts.len()).collect()];
    while boxes.len() < max_colors {
        // Choose the box with the largest channel range that still has >1 member.
        let mut best: Option<(usize, u8, u64)> = None;
        for (bi, b) in boxes.iter().enumerate() {
            if b.len() < 2 {
                continue;
            }
            for ch in 0..3u8 {
                let mut lo = u64::MAX;
                let mut hi = 0u64;
                for i in b {
                    let v = chan(&pts, *i, ch);
                    lo = lo.min(v);
                    hi = hi.max(v);
                }
                let range = hi - lo;
                if best.map_or(true, |(_, _, r)| range > r) {
                    best = Some((bi, ch, range));
                }
            }
        }
        let Some((bi, ch, range)) = best else { break };
        if range == 0 {
            break;
        }
        let mut members = boxes.remove(bi);
        members.sort_by_key(|i| chan(&pts, *i, ch));
        // Cut at the weighted median so a large flat region cannot hog one box.
        let total: u64 = members.iter().map(|i| pts[*i].0 as u64).sum();
        let mut acc = 0u64;
        let mut cut = members.len() / 2;
        for (k, i) in members.iter().enumerate() {
            acc += pts[*i].0 as u64;
            if acc * 2 >= total {
                cut = (k + 1).clamp(1, members.len() - 1);
                break;
            }
        }
        let right = members.split_off(cut);
        boxes.push(members);
        boxes.push(right);
    }

    // Weighted average of each box becomes one palette entry.
    let mut palette = Vec::with_capacity(boxes.len());
    for b in &boxes {
        let mut r = 0u64;
        let mut g = 0u64;
        let mut bl = 0u64;
        let mut c = 0u64;
        for i in b {
            let w = pts[*i].0 as u64;
            r += pts[*i].1;
            g += pts[*i].2;
            bl += pts[*i].3;
            c += w;
        }
        let d = c.max(1);
        palette.push([(r / d) as u8, (g / d) as u8, (bl / d) as u8]);
    }

    // Map every pixel to its nearest palette entry.
    let mut idx = vec![0u8; n];
    for i in 0..n {
        let o = i * 4;
        let (r, g, b) = (px[o] as i32, px[o + 1] as i32, px[o + 2] as i32);
        let mut best = 0usize;
        let mut bestd = i32::MAX;
        for (pi, p) in palette.iter().enumerate() {
            let dr = r - p[0] as i32;
            let dg = g - p[1] as i32;
            let db = b - p[2] as i32;
            let d = dr * dr + dg * dg + db * db;
            if d < bestd {
                bestd = d;
                best = pi;
            }
        }
        idx[i] = best as u8;
    }
    (palette, idx)
}

#[inline]
fn chan(pts: &[Bucket], i: usize, ch: u8) -> u64 {
    match ch {
        0 => pts[i].1,
        1 => pts[i].2,
        _ => pts[i].3,
    }
}

/// Emit the graphic control extension and LZW image data for one frame.
fn write_frame(out: &mut Vec<u8>, idx: &[u8], w: u16, h: u16, delay_cs: u16) {
    out.extend_from_slice(&[0x21, 0xF9, 0x04]);
    // Disposal method 1 (do not dispose), no transparency.
    out.push(0x04);
    out.extend_from_slice(&delay_cs.to_le_bytes());
    out.push(0x00);
    out.push(0x00);

    out.push(0x2C);
    out.extend_from_slice(&0u16.to_le_bytes());
    out.extend_from_slice(&0u16.to_le_bytes());
    out.extend_from_slice(&w.to_le_bytes());
    out.extend_from_slice(&h.to_le_bytes());
    // No local table here: the table already sits before this descriptor.
    out.push(0x00);

    // LZW minimum code size 8 for 256-colour palettes.
    let min_code = 8u8;
    out.push(min_code);
    let data = lzw_encode(idx, min_code as u16);
    let mut i = 0;
    while i < data.len() {
        let n = (data.len() - i).min(255);
        out.push(n as u8);
        out.extend_from_slice(&data[i..i + n]);
        i += n;
    }
    out.push(0x00);
}

/// GIF LZW with variable code width and the standard reset at 4096 entries.
pub fn lzw_encode(idx: &[u8], min_code: u16) -> Vec<u8> {
    let clear = 1u16 << min_code;
    let end = clear + 1;
    let mut dict: std::collections::HashMap<(u16, u8), u16> = std::collections::HashMap::new();
    let mut next = end + 1;
    let mut code_width = min_code + 1;
    let mut out = BitWriter::new();
    out.write(clear, code_width);
    if idx.is_empty() {
        out.write(end, code_width);
        return out.finish();
    }
    let mut cur = idx[0] as u16;
    for &b in &idx[1..] {
        if let Some(&c) = dict.get(&(cur, b)) {
            cur = c;
            continue;
        }
        out.write(cur, code_width);
        dict.insert((cur, b), next);
        next += 1;
        if next > (1u16 << code_width) && code_width < 12 {
            code_width += 1;
        }
        if next >= 4096 {
            out.write(clear, code_width);
            dict.clear();
            next = end + 1;
            code_width = min_code + 1;
        }
        cur = b as u16;
    }
    out.write(cur, code_width);
    out.write(end, code_width);
    out.finish()
}

/// LSB-first bit packer as required by the GIF LZW stream.
struct BitWriter {
    buf: Vec<u8>,
    acc: u32,
    nbits: u32,
}

impl BitWriter {
    fn new() -> BitWriter {
        BitWriter { buf: Vec::new(), acc: 0, nbits: 0 }
    }

    fn write(&mut self, code: u16, width: u16) {
        self.acc |= (code as u32) << self.nbits;
        self.nbits += width as u32;
        while self.nbits >= 8 {
            self.buf.push((self.acc & 0xff) as u8);
            self.acc >>= 8;
            self.nbits -= 8;
        }
    }

    fn finish(mut self) -> Vec<u8> {
        if self.nbits > 0 {
            self.buf.push((self.acc & 0xff) as u8);
        }
        self.buf
    }
}

/// Build a complete animated GIF. `delay_cs` is the per-frame delay in centiseconds.
pub fn encode(frames: &[Canvas], delay_cs: u16, loop_forever: bool) -> Vec<u8> {
    let mut out = Vec::new();
    out.extend_from_slice(b"GIF89a");
    let (w, h) = frames
        .first()
        .map(|f| (f.w.min(65535) as u16, f.h.min(65535) as u16))
        .unwrap_or((1, 1));
    out.extend_from_slice(&w.to_le_bytes());
    out.extend_from_slice(&h.to_le_bytes());
    // Global colour table present, 8-bit resolution, size exponent 7 (256 entries).
    out.extend_from_slice(&[0xF7, 0x00, 0x00]);
    // Placeholder global palette; every frame carries its own local table.
    out.extend_from_slice(&[0u8; 256 * 3]);

    if loop_forever && frames.len() > 1 {
        out.extend_from_slice(&[0x21, 0xFF, 0x0B]);
        out.extend_from_slice(b"NETSCAPE2.0");
        out.extend_from_slice(&[0x03, 0x01, 0x00, 0x00, 0x00]);
    }

    for f in frames {
        let (palette, idx) = quantize(&f.px, 256);
        out.push(0x2C);
        out.extend_from_slice(&0u16.to_le_bytes());
        out.extend_from_slice(&0u16.to_le_bytes());
        out.extend_from_slice(&(f.w.min(65535) as u16).to_le_bytes());
        out.extend_from_slice(&(f.h.min(65535) as u16).to_le_bytes());
        // Local colour table flag set, 256 entries.
        out.push(0x87);
        let mut table = palette;
        table.resize(256, [0, 0, 0]);
        for c in &table {
            out.extend_from_slice(c);
        }
        write_frame(&mut out, &idx, f.w.min(65535) as u16, f.h.min(65535) as u16, delay_cs);
    }
    out.push(0x3B);
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn quantize_returns_palette_and_index() {
        let cv = Canvas::new(4, 4, 0xff0000ff);
        let (pal, idx) = quantize(&cv.px, 16);
        assert!(!pal.is_empty());
        assert!(pal.len() <= 16);
        assert_eq!(idx.len(), 16);
    }

    #[test]
    fn quantize_distinguishes_two_colors() {
        let mut px = vec![0u8; 2 * 4];
        px[0..4].copy_from_slice(&[255, 0, 0, 255]);
        px[4..8].copy_from_slice(&[0, 0, 255, 255]);
        let (pal, idx) = quantize(&px, 2);
        assert_eq!(pal.len(), 2);
        assert_ne!(idx[0], idx[1]);
    }

    #[test]
    fn lzw_emits_clear_code_first() {
        let idx = vec![0u8, 1, 2, 3, 3, 2, 1, 0];
        let enc = lzw_encode(&idx, 8);
        // CLEAR is 256 which is 0x100; at 9 bits LSB-first the first byte is 0x00.
        assert!(!enc.is_empty());
        assert_eq!(enc[0], 0x00);
    }

    #[test]
    fn encode_has_header_and_trailer() {
        let f = Canvas::new(8, 8, 0x00ff00ff);
        let gif = encode(&[f], 10, false);
        assert_eq!(&gif[0..6], b"GIF89a");
        assert_eq!(*gif.last().unwrap(), 0x3B);
    }

    #[test]
    fn encode_multi_frame_sets_loop_extension() {
        let a = Canvas::new(4, 4, 0xff0000ff);
        let b = Canvas::new(4, 4, 0x00ff00ff);
        let gif = encode(&[a, b], 5, true);
        assert!(gif.windows(11).any(|w| w == b"NETSCAPE2.0"));
    }
}