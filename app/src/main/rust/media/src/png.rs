//! Minimal PNG writer: RGBA8, 8-bit depth, filter type 0.
//!
//! Written by hand instead of pulling the `png` crate so the Android build stays
//! free of extra dependency surface; the format is small enough that correctness is
//! easier to reason about here than in a general purpose encoder.

use crate::canvas::Canvas;
use miniz_oxide::deflate::compress_to_vec_zlib;

const SIGNATURE: [u8; 8] = [0x89, b'P', b'N', b'G', 0x0d, 0x0a, 0x1a, 0x0a];

/// Append one big-endian u32.
fn put_u32(out: &mut Vec<u8>, v: u32) {
    out.extend_from_slice(&v.to_be_bytes());
}

/// Build a chunk: length, type, payload, CRC over type+payload.
fn chunk(out: &mut Vec<u8>, kind: &[u8; 4], data: &[u8]) {
    put_u32(out, data.len() as u32);
    let start = out.len();
    out.extend_from_slice(kind);
    out.extend_from_slice(data);
    let crc = crc32(&out[start..]);
    put_u32(out, crc);
}

/// CRC-32 (IEEE) as required by PNG.
fn crc32(data: &[u8]) -> u32 {
    let mut table = [0u32; 256];
    for (i, item) in table.iter_mut().enumerate() {
        let mut c = i as u32;
        for _ in 0..8 {
            c = if c & 1 != 0 { 0xEDB88320 ^ (c >> 1) } else { c >> 1 };
        }
        *item = c;
    }
    let mut crc = 0xFFFF_FFFFu32;
    for b in data {
        crc = table[((crc ^ *b as u32) & 0xff) as usize] ^ (crc >> 8);
    }
    crc ^ 0xFFFF_FFFF
}

/// Encode a canvas as PNG bytes.
pub fn encode(cv: &Canvas) -> Vec<u8> {
    let (w, h) = (cv.w, cv.h);
    let mut out = Vec::with_capacity(cv.px.len() / 2 + 1024);
    out.extend_from_slice(&SIGNATURE);

    // IHDR: width, height, bit depth 8, colour type 6 (RGBA), no interlace.
    let mut ihdr = Vec::with_capacity(13);
    put_u32(&mut ihdr, w);
    put_u32(&mut ihdr, h);
    ihdr.extend_from_slice(&[8, 6, 0, 0, 0]);
    chunk(&mut out, b"IHDR", &ihdr);

    // Raw scanlines, each prefixed with filter type 0 (None).
    let stride = w as usize * 4;
    let mut raw = Vec::with_capacity((stride + 1) * h as usize);
    for y in 0..h as usize {
        raw.push(0);
        let o = y * stride;
        raw.extend_from_slice(&cv.px[o..o + stride]);
    }
    chunk(&mut out, b"IDAT", &compress_to_vec_zlib(&raw, 6));
    chunk(&mut out, b"IEND", &[]);
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn signature_and_chunks_present() {
        let cv = Canvas::new(2, 2, 0xff0000ff);
        let png = encode(&cv);
        assert_eq!(&png[0..8], &SIGNATURE);
        // IHDR / IDAT / IEND chunk names appear in order.
        let pos = |k: &[u8; 4]| png.windows(4).position(|w| w == k).expect("chunk missing");
        assert!(pos(b"IHDR") < pos(b"IDAT"));
        assert!(pos(b"IDAT") < pos(b"IEND"));
    }

    #[test]
    fn crc_of_known_value() {
        // CRC32 of the ASCII string "123456789" is the standard check value.
        assert_eq!(crc32(b"123456789"), 0xCBF43926);
    }

    #[test]
    fn encodes_expected_size_for_solid_image() {
        let cv = Canvas::new(8, 8, 0x00ff00ff);
        let png = encode(&cv);
        // Solid colour compresses far below raw size but is never empty.
        assert!(png.len() > 40);
        assert!(png.len() < 8 * 8 * 4);
    }
}