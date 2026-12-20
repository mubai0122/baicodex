//! Text layout and glyph rasterization on top of fontdue.
//!
//! Android ships CJK only as a TrueType collection (`NotoSansCJK-Regular.ttc`), so the
//! face is selected by index. Layout is deliberately simple: greedy wrap on spaces, hard
//! wrap for CJK runs, and a line height derived from the font metrics instead of a magic
//! constant, so mixed scripts stay readable.
//!
//! A face may carry a second font used per glyph. Two device facts make this necessary:
//! fontdue only rasterizes TrueType `glyf` outlines, and the stock CJK sans collection is
//! published as CFF2, so it parses and reports advances while producing zero coverage;
//! conversely the Latin faces that do rasterize carry no CJK cmap entries. Pairing a
//! drawable Latin face with a drawable CJK face is what keeps generated media from
//! turning into blank pixels.

use crate::canvas::Canvas;
use fontdue::{Font, FontSettings};

/// One loaded face plus its vertical metrics.
pub struct Face {
    font: Font,
    /// Secondary face used per glyph when the primary one cannot draw a character.
    cjk: Option<Font>,
    /// Whether the primary font produces coverage at all. A CFF2 face parses fine and
    /// still renders nothing, so this is probed once at load time instead of trusted.
    primary_ok: bool,
    pub ascent: f32,
    pub descent: f32,
    pub line_gap: f32,
    pub units_per_em: f32,
}

/// Horizontal alignment for a text block.
#[derive(Clone, Copy, PartialEq, Eq, Debug)]
pub enum Align {
    Left,
    Center,
    Right,
}

impl Align {
    /// Parse the script-facing name; unknown values fall back to left.
    pub fn parse(s: &str) -> Align {
        match s.trim().to_ascii_lowercase().as_str() {
            "center" | "middle" => Align::Center,
            "right" | "end" => Align::Right,
            _ => Align::Left,
        }
    }
}

impl Face {
    /// Load a face from raw font bytes, selecting `index` inside a collection.
    pub fn load(bytes: Vec<u8>, index: u32) -> Result<Face, String> {
        let font = build_font(&bytes, index)?;
        let m = font.horizontal_line_metrics(1.0).ok_or_else(|| "字体没有水平排版度量".to_string())?;
        // Probe one glyph of each script: a face may cover only one of them.
        let primary_ok = rasterizes(&font, 'A') || rasterizes(&font, '中');
        Ok(Face {
            ascent: m.ascent,
            descent: m.descent.abs(),
            line_gap: m.line_gap,
            units_per_em: font.units_per_em() as f32,
            font,
            cjk: None,
            primary_ok,
        })
    }

    /// Attach a companion face used for characters the primary cannot draw.
    ///
    /// Returns false when the candidate cannot rasterize CJK either, so callers can walk
    /// down their candidate list without inspecting the result themselves.
    pub fn attach_cjk(&mut self, bytes: Vec<u8>, index: u32) -> bool {
        let Ok(f) = build_font(&bytes, index) else {
            return false;
        };
        if !rasterizes(&f, '中') {
            return false;
        }
        self.cjk = Some(f);
        true
    }

    /// Whether this face can draw anything at all.
    pub fn usable(&self) -> bool {
        self.primary_ok || self.cjk.is_some()
    }

    /// Whether some script in this face has a non-empty outline for `ch`.
    pub fn has_glyph(&self, ch: char, size: f32) -> bool {
        let (m, bm) = self.font_for(ch).rasterize(ch, size);
        m.width > 0 && m.height > 0 && !bm.is_empty()
    }

    /// Width of one line at `size`, used for centering and measuring.
    pub fn width_of(&self, text: &str, size: f32) -> f32 {
        let mut w = 0.0f32;
        for ch in text.chars() {
            let (m, _) = self.font_for(ch).rasterize(ch, size);
            w += m.advance_width;
        }
        w
    }

    /// Height of one line including leading.
    pub fn line_height(&self, size: f32) -> f32 {
        (self.ascent + self.descent + self.line_gap) * size
    }

    /// Greedy wrap: spaces split words, CJK breaks anywhere, explicit `\n` honoured.
    /// Returns lines that each fit inside `max_w` whenever a single glyph does.
    pub fn wrap(&self, text: &str, size: f32, max_w: f32) -> Vec<String> {
        let mut out = Vec::new();
        for para in text.split('\n') {
            if para.is_empty() {
                out.push(String::new());
                continue;
            }
            let mut line = String::new();
            let mut width = 0.0f32;
            // Accumulate characters, breaking at spaces or before CJK glyph runs.
            for ch in para.chars() {
                let (m, _) = self.font_for(ch).rasterize(ch, size);
                let adv = m.advance_width;
                let breakable = ch == ' ' || is_cjk(ch);
                if width + adv > max_w && !line.is_empty() && breakable {
                    out.push(std::mem::take(&mut line));
                    width = 0.0;
                }
                // A single glyph wider than the box: hard break after it.
                if width + adv > max_w && line.is_empty() {
                    line.push(ch);
                    out.push(std::mem::take(&mut line));
                    width = 0.0;
                    continue;
                }
                line.push(ch);
                width += adv;
            }
            if !line.is_empty() {
                out.push(line);
            }
        }
        out
    }

    /// Draw wrapped, aligned text inside a box and return the height consumed.
    #[allow(clippy::too_many_arguments)]
    pub fn draw_block(
        &self,
        cv: &mut Canvas,
        text: &str,
        x: f32,
        y: f32,
        max_w: f32,
        size: f32,
        color: u32,
        align: Align,
        max_lines: usize,
    ) -> f32 {
        let lines = self.wrap(text, size, max_w);
        let lh = self.line_height(size);
        let cap = if max_lines == 0 { lines.len() } else { lines.len().min(max_lines) };
        for (i, line) in lines.iter().take(cap).enumerate() {
            if line.is_empty() {
                continue;
            }
            let lw = self.width_of(line, size);
            let ox = match align {
                Align::Left => x,
                Align::Center => x + (max_w - lw) * 0.5,
                Align::Right => x + max_w - lw,
            };
            self.draw_line(cv, line, ox, y + i as f32 * lh, size, color);
        }
        cap as f32 * lh
    }

    /// Draw one unwrapped line with the baseline placed at y + ascent.
    pub fn draw_line(&self, cv: &mut Canvas, line: &str, x: f32, y: f32, size: f32, color: u32) {
        let mut pen = x;
        let base = y + self.ascent * size;
        let (r, g, b, a) = (
            ((color >> 24) & 0xff) as f32,
            ((color >> 16) & 0xff) as f32,
            ((color >> 8) & 0xff) as f32,
            (color & 0xff) as f32,
        );
        for ch in line.chars() {
            let (m, bitmap) = self.font_for(ch).rasterize(ch, size);
            if m.width > 0 && m.height > 0 {
                // fontdue returns coverage only; expand to straight-alpha RGBA.
                let gx = pen + m.xmin as f32;
                let gy = base - (m.height as f32 + m.ymin as f32);
                for row in 0..m.height {
                    for col in 0..m.width {
                        let cov = bitmap[row * m.width + col] as f32 / 255.0;
                        if cov <= 0.004 {
                            continue;
                        }
                        let px = gx + col as f32;
                        let py = gy + row as f32;
                        cv.blit_px(px as i32, py as i32, r, g, b, cov * (a / 255.0));
                    }
                }
            }
            pen += m.advance_width;
        }
    }

    /// Pick the font that can actually draw `ch`.
    ///
    /// The primary wins only when it both maps the codepoint and was proven drawable;
    /// a CFF2 face maps everything and renders nothing, so `primary_ok` gates it.
    fn font_for(&self, ch: char) -> &Font {
        if let Some(c) = &self.cjk {
            if self.primary_ok && self.font.has_glyph(ch) {
                return &self.font;
            }
            if c.has_glyph(ch) {
                return c;
            }
        }
        &self.font
    }
}

/// Parse one face out of raw font bytes, optionally selecting a collection index.
fn build_font(bytes: &[u8], index: u32) -> Result<Font, String> {
    let settings = FontSettings {
        collection_index: index,
        scale: 40.0,
        ..FontSettings::default()
    };
    Font::from_bytes(bytes, settings).map_err(|e| format!("字体解析失败：{e}"))
}

/// Whether `f` produces any pixel coverage for `ch`.
///
/// This is the only reliable probe: a CFF2 face returns a valid advance and an empty
/// bitmap, so neither parsing success nor cmap presence proves the glyph will appear.
fn rasterizes(f: &Font, ch: char) -> bool {
    let (m, bm) = f.rasterize(ch, 32.0);
    m.width > 0 && m.height > 0 && !bm.is_empty()
}

/// CJK ideographs, kana, hangul and fullwidth punctuation can break between any two
/// glyphs, which is what users expect for Chinese and Japanese copy.
fn is_cjk(ch: char) -> bool {
    matches!(ch as u32,
        0x2E80..=0x303E | 0x3041..=0x33FF | 0x3400..=0x4DBF | 0x4E00..=0x9FFF |
        0xA000..=0xA4CF | 0xAC00..=0xD7AF | 0xF900..=0xFAFF | 0xFE30..=0xFE4F |
        0xFF00..=0xFF60 | 0xFFE0..=0xFFE6)
}

#[cfg(test)]
mod tests {
    use super::*;

    /// Liberation Sans is present on most Linux CI images; skip when absent.
    fn face() -> Option<Face> {
        let paths = [
            "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
            "/system/fonts/DroidSans.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
        ];
        for p in paths {
            if let Ok(b) = std::fs::read(p) {
                if let Ok(f) = Face::load(b, 0) {
                    // A CFF face parses but draws nothing, which is not what these
                    // layout tests are about.
                    if f.usable() {
                        return Some(f);
                    }
                }
            }
        }
        None
    }

    #[test]
    fn align_parse_accepts_common_names() {
        assert_eq!(Align::parse("center"), Align::Center);
        assert_eq!(Align::parse("RIGHT"), Align::Right);
        assert_eq!(Align::parse("nonsense"), Align::Left);
    }

    #[test]
    fn line_height_grows_with_size() {
        if let Some(f) = face() {
            assert!(f.line_height(32.0) > f.line_height(16.0));
        }
    }

    #[test]
    fn wrap_splits_on_spaces() {
        if let Some(f) = face() {
            let lines = f.wrap("alpha beta gamma delta", 16.0, 60.0);
            assert!(lines.len() > 1, "expected multiple lines, got {lines:?}");
            assert!(lines.iter().all(|l| !l.trim().is_empty()));
        }
    }

    #[test]
    fn wrap_keeps_explicit_newlines() {
        if let Some(f) = face() {
            let lines = f.wrap("a\nb\nc", 16.0, 1000.0);
            assert_eq!(lines.len(), 3);
        }
    }

    #[test]
    fn width_of_is_positive() {
        if let Some(f) = face() {
            assert!(f.width_of("hello", 20.0) > 0.0);
        }
    }

    /// A CFF2 collection must be reported unusable instead of drawing blank pixels.
    #[test]
    fn cff2_collection_is_not_usable() {
        let p = "/system/fonts/NotoSansCJK-Regular.ttc";
        let Ok(bytes) = std::fs::read(p) else {
            return;
        };
        let f = Face::load(bytes, 0).expect("the collection itself must still parse");
        assert!(!f.usable(), "a CFF2 face rasterizes nothing, so it cannot count as usable");
    }

    /// The stock CJK sans face plus a drawable CJK companion must render Chinese text.
    #[test]
    fn companion_face_draws_cjk_glyphs() {
        let Ok(primary) = std::fs::read("/system/fonts/NotoSansCJK-Regular.ttc") else {
            return;
        };
        let Ok(mut f) = Face::load(primary, 0) else {
            return;
        };
        // Any drawable CJK face on the device works; try the known candidates in order.
        let attached = [
            "/system/fonts/NotoSerifCJK-Regular.ttc",
            "/system/fonts/SysSans-Hans-Regular.ttf",
            "/system/fonts/DroidSans.ttf",
        ]
        .iter()
        .any(|p| match std::fs::read(p) {
            Ok(b) => f.attach_cjk(b, 0),
            Err(_) => false,
        });
        if !attached {
            return;
        }
        assert!(f.usable());
        let mut cv = Canvas::new(64, 64, 0x00000000);
        f.draw_line(&mut cv, "中", 4.0, 4.0, 32.0, 0xffffffff);
        assert!(
            cv.px.chunks(4).any(|px| px[3] > 0),
            "a CJK glyph must paint at least one pixel through the companion face"
        );
    }
}