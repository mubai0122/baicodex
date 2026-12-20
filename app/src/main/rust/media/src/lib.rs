//! baimedia: the in-process media kernel behind `render_media`.
//!
//! Scripts (JS through QuickJS, or a JSON op list) drive a [`Media`] session. The
//! session owns one canvas or one audio track at a time, records every intermediate
//! product in memory, and on `commit` writes the encoded bytes to disk. All state
//! lives here so the JNI layer only marshals arguments.
//!
//! Why a private session instead of a global: two chat sessions can render at the same
//! time, and a global canvas would let one script stomp another's pixels.

pub mod abi;
pub mod audio;
pub mod canvas;
pub mod gif;
pub mod png;
pub mod text;

use audio::{Adsr, Track, Wave};
use canvas::Canvas;
use text::{Align, Face};

/// Default output width when a script does not ask for one.
pub const DEFAULT_W: u32 = 720;
/// Default output height when a script does not ask for one.
pub const DEFAULT_H: u32 = 1280;
/// Refuse absurd canvases instead of letting a typo allocate gigabytes.
const MAX_SIDE: u32 = 4096;
/// Frame sessions are bounded so a runaway loop cannot exhaust memory.
const MAX_FRAMES: usize = 600;

/// System faces tried in order when nothing usable was requested.
///
/// The list mixes two roles on purpose: `DroidSans.ttf` carries TrueType `glyf`
/// outlines that fontdue can rasterize, while the Noto CJK collections may or may not be
/// `glyf` depending on the build. The first drawable face becomes the primary and a
/// drawable CJK face is attached as the companion, so Latin and CJK copy both appear.
const FALLBACK_FONTS: [&str; 5] = [
    "/system/fonts/DroidSans.ttf",
    "/system/fonts/NotoSansCJK-Regular.ttc",
    "/system/fonts/NotoSerifCJK-Regular.ttc",
    "/system/fonts/SysSans-Hans-Regular.ttf",
    "/system/fonts/Roboto-Regular.ttf",
];

/// Faces tried as the CJK companion when the primary cannot draw Chinese text.
const CJK_FONTS: [&str; 5] = [
    "/system/fonts/NotoSerifCJK-Regular.ttc",
    "/system/fonts/SysSans-Hans-Regular.ttf",
    "/system/fonts/SysSans-Hant-Regular.ttf",
    "/system/fonts/SysFont-Hans-Regular.ttf",
    "/system/fonts/DroidSans.ttf",
];

/// First drawable face from the fallback list, or None when the device has none.
fn pick_primary() -> Option<Face> {
    for p in FALLBACK_FONTS {
        let Ok(bytes) = std::fs::read(p) else { continue };
        let Ok(f) = Face::load(bytes, 0) else { continue };
        if f.usable() {
            return Some(f);
        }
    }
    None
}

/// Everything a script can build in one session.
pub enum Product {
    /// A single still image.
    Frame(Canvas),
    /// An ordered frame list used by both the GIF and MP4 paths.
    Clip(Vec<Canvas>),
    /// A synthesized audio track.
    Sound(Track),
}

/// One render session: owns the live canvas, the frame list and the audio track.
pub struct Media {
    pub w: u32,
    pub h: u32,
    canvas: Canvas,
    frames: Vec<Canvas>,
    track: Option<Track>,
    face: Option<Face>,
    /// Collected `warn` messages, surfaced to the model so silent failures are visible.
    notes: Vec<String>,
}

impl Media {
    pub fn new(w: u32, h: u32) -> Media {
        let w = w.clamp(1, MAX_SIDE);
        let h = h.clamp(1, MAX_SIDE);
        Media {
            w,
            h,
            canvas: Canvas::new(w, h, 0x00000000),
            frames: Vec::new(),
            track: None,
            face: None,
            notes: Vec::new(),
        }
    }

    /// Record a warning for the caller; never panics on bad input.
    pub fn warn(&mut self, msg: impl Into<String>) {
        let s = msg.into();
        if self.notes.len() < 16 && !s.is_empty() {
            self.notes.push(s);
        }
    }

    /// Warnings collected so far, joined for the tool result.
    pub fn notes(&self) -> String {
        self.notes.join("；")
    }

    /// Load a font face from disk. CJK collections need a non-zero index.
    ///
    /// Two failure modes are handled here instead of being reported as success:
    /// a face that parses but cannot rasterize (fontdue only understands TrueType
    /// `glyf`, and Android ships the CJK sans collection as CFF2), and a face that
    /// rasterizes but has no CJK coverage. Either way a companion CJK font is attached,
    /// so a `text` op never silently paints nothing.
    pub fn load_font(&mut self, path: &str, index: u32) {
        let requested = if path.is_empty() {
            None
        } else {
            std::fs::read(path).ok().and_then(|b| match Face::load(b, index) {
                Ok(f) => Some(f),
                Err(e) => {
                    self.warn(format!("字体加载失败：{e}"));
                    None
                }
            })
        };
        if requested.is_none() && !path.is_empty() {
            self.warn(format!("读不到字体 {path}"));
        }
        // A requested face that draws nothing is still worth keeping as the primary when
        // no alternative exists, but a drawable fallback is always preferred.
        let primary = match requested {
            Some(f) if f.usable() => Some(f),
            other => {
                if other.is_some() {
                    self.warn(format!("{path} 栅格化不出字形（多半是 CFF 轮廓），改用备用字体"));
                }
                pick_primary()
            }
        };
        let Some(mut face) = primary else {
            self.warn("没有可用字体，文字不会被画出来");
            return;
        };
        // Attach a companion so mixed Latin + CJK copy renders through one face.
        for p in CJK_FONTS {
            if p == path {
                continue;
            }
            if let Ok(b) = std::fs::read(p) {
                if face.attach_cjk(b, 0) {
                    break;
                }
            }
        }
        if !face.has_glyph('中', 32.0) {
            self.warn("没有能画中文的字体，中文会画不出来");
        }
        self.face = Some(face);
    }

    /// Whether a face is available; text ops degrade gracefully when not.
    pub fn has_font(&self) -> bool {
        self.face.is_some()
    }

    /// Whether the live canvas has no visible pixel at all.
    ///
    /// The session starts fully transparent, so a script that draws inside-out shapes or
    /// only sets colours it never uses exports a PNG that looks blank in every viewer.
    /// Callers use this to explain the result instead of handing back an empty image.
    pub fn is_blank(&self) -> bool {
        !self.canvas.px.chunks(4).any(|px| px[3] > 0)
    }

    // ---- canvas ops ------------------------------------------------------------

    pub fn clear(&mut self, color: u32) {
        self.canvas.clear(color);
    }

    pub fn rect(&mut self, x: f32, y: f32, w: f32, h: f32, color: u32) {
        self.canvas.rect(x, y, w, h, color);
    }

    pub fn round_rect(&mut self, x: f32, y: f32, w: f32, h: f32, r: f32, color: u32) {
        self.canvas.round_rect(x, y, w, h, r, color);
    }

    pub fn circle(&mut self, cx: f32, cy: f32, r: f32, color: u32) {
        self.canvas.circle(cx, cy, r, color);
    }

    pub fn ring(&mut self, cx: f32, cy: f32, r: f32, width: f32, color: u32) {
        self.canvas.ring(cx, cy, r, width, color);
    }

    pub fn line(&mut self, x1: f32, y1: f32, x2: f32, y2: f32, width: f32, color: u32) {
        self.canvas.line(x1, y1, x2, y2, width, color);
    }

    pub fn polygon(&mut self, pts: &[(f32, f32)], color: u32) {
        self.canvas.polygon(pts, color);
    }

    pub fn gradient_linear(&mut self, angle: f32, from: u32, to: u32) {
        self.canvas.gradient_linear(angle, from, to);
    }

    pub fn gradient_radial(&mut self, cx: f32, cy: f32, r: f32, from: u32, to: u32) {
        self.canvas.gradient_radial(cx, cy, r, from, to);
    }

    pub fn blur(&mut self, r: u32) {
        self.canvas.blur(r);
    }

    pub fn rotate(&mut self, cx: f32, cy: f32, angle: f32, rad: f32) {
        self.canvas.rotate_rect(cx, cy, angle, rad);
    }

    /// Draw wrapped text. Returns the height consumed so scripts can stack blocks.
    pub fn text(
        &mut self,
        content: &str,
        x: f32,
        y: f32,
        size: f32,
        color: u32,
        align: &str,
        max_w: f32,
        max_lines: usize,
    ) -> f32 {
        let Some(face) = &self.face else {
            self.warn("还没有加载字体，文本被跳过（先调 font()）");
            return 0.0;
        };
        let w = if max_w > 0.0 { max_w } else { self.w as f32 - x };
        face.draw_block(&mut self.canvas, content, x, y, w, size, color, Align::parse(align), max_lines)
    }

    /// Width of a single line at `size`, for centering text manually.
    pub fn text_width(&self, content: &str, size: f32) -> f32 {
        self.face.as_ref().map(|f| f.width_of(content, size)).unwrap_or(0.0)
    }

    /// Push the live canvas onto the frame list, optionally clearing afterwards.
    pub fn frame(&mut self, clear_after: bool) {
        if self.frames.len() >= MAX_FRAMES {
            self.warn(format!("帧数已达上限 {MAX_FRAMES}，后续帧被丢弃"));
            return;
        }
        self.frames.push(self.canvas.clone());
        if clear_after {
            self.canvas.clear(0x00000000);
        }
    }

    /// Number of frames captured so far.
    pub fn frame_count(&self) -> usize {
        self.frames.len()
    }

    // ---- audio ops -------------------------------------------------------------

    /// Create or resize the audio track. Resizing keeps existing samples.
    pub fn audio(&mut self, rate: u32, seconds: f32) {
        self.track = Some(Track::new(rate, seconds));
    }

    /// Sum one oscillator note into the track.
    #[allow(clippy::too_many_arguments)]
    pub fn tone(
        &mut self,
        start: f32,
        dur: f32,
        hz: f32,
        wave: &str,
        gain: f32,
        attack: f32,
        decay: f32,
        sustain: f32,
        release: f32,
        vibrato_hz: f32,
        vibrato_depth: f32,
    ) {
        let Some(t) = self.track.as_mut() else {
            self.warn("还没有音轨，先调 audio(rate, seconds)");
            return;
        };
        let env = Adsr { attack, decay, sustain, release };
        t.tone(start, dur, hz, Wave::parse(wave), gain, env, vibrato_hz, vibrato_depth);
    }

    /// Add a delayed copy of the whole track.
    pub fn echo(&mut self, delay: f32, feedback: f32, wet: f32) {
        match self.track.as_mut() {
            Some(t) => t.echo(delay, feedback, wet),
            None => self.warn("还没有音轨，echo 被跳过"),
        }
    }

    /// Normalize and softly limit the track.
    pub fn master(&mut self, peak: f32) {
        match self.track.as_mut() {
            Some(t) => t.master(peak),
            None => self.warn("还没有音轨，master 被跳过"),
        }
    }

    /// Waveform envelope for UI rendering: one amplitude per bucket in [0,1].
    pub fn envelope(&self, buckets: usize) -> Vec<f32> {
        self.track.as_ref().map(|t| t.envelope(buckets)).unwrap_or_default()
    }

    /// Duration of the audio track in seconds.
    pub fn audio_seconds(&self) -> f32 {
        self.track
            .as_ref()
            .map(|t| t.len() as f32 / t.rate as f32)
            .unwrap_or(0.0)
    }

    // ---- export ---------------------------------------------------------------

    /// Encode the current state to `format` and return the bytes.
    ///
    /// `png` uses the live canvas, `gif` uses the frame list (falling back to the live
    /// canvas when no frame was captured), `wav` uses the audio track. `raw` returns
    /// the RGBA pixels so the Kotlin side can feed MediaCodec.
    pub fn encode(&self, format: &str, delay_cs: u16) -> Result<Vec<u8>, String> {
        match format.trim().to_ascii_lowercase().as_str() {
            "png" => Ok(png::encode(&self.canvas)),
            "gif" => {
                let list: Vec<Canvas> = if self.frames.is_empty() {
                    vec![self.canvas.clone()]
                } else {
                    self.frames.clone()
                };
                Ok(gif::encode(&list, delay_cs.max(2), true))
            }
            "wav" => match self.track.as_ref() {
                Some(t) => Ok(t.wav()),
                None => Err("没有音轨可导出".to_string()),
            },
            "raw" => {
                let list: Vec<Canvas> = if self.frames.is_empty() {
                    vec![self.canvas.clone()]
                } else {
                    self.frames.clone()
                };
                let mut out = Vec::with_capacity(list.len() * 8 + list[0].px.len() * list.len());
                // Header: frame count then width/height per frame, so Kotlin can rebuild.
                out.extend_from_slice(&(list.len() as u32).to_le_bytes());
                out.extend_from_slice(&list[0].w.to_le_bytes());
                out.extend_from_slice(&list[0].h.to_le_bytes());
                for f in &list {
                    out.extend_from_slice(&f.px);
                }
                Ok(out)
            }
            other => Err(format!("不支持的格式：{other}（可用 png / gif / wav / raw）")),
        }
    }

    /// Flat RGBA of the live canvas, for a Bitmap preview without an encode round trip.
    pub fn pixels(&self) -> &[u8] {
        &self.canvas.px
    }

    /// Frame list length and the pixel buffer of frame `i`, used by the MP4 encoder.
    pub fn frame_px(&self, i: usize) -> Option<&[u8]> {
        self.frames.get(i).map(|f| f.px.as_slice())
    }

    /// Write one frame's audio samples as f32 PCM into the supplied buffer.
    pub fn audio_samples(&self) -> Option<(u32, &[f32])> {
        self.track.as_ref().map(|t| (t.rate, t.samples.as_slice()))
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn new_clamps_canvas_size() {
        let m = Media::new(0, 99999);
        assert_eq!(m.w, 1);
        assert_eq!(m.h, MAX_SIDE);
    }

    #[test]
    fn draw_ops_mutate_pixels() {
        let mut m = Media::new(16, 16);
        m.clear(0xff0000ff);
        m.circle(8.0, 8.0, 4.0, 0x00ff00ff);
        let px = m.pixels();
        let center = (8 * 16 + 8) * 4;
        assert_eq!(px[center + 1], 255);
    }

    #[test]
    fn frame_capture_records_and_can_clear() {
        let mut m = Media::new(4, 4);
        m.clear(0xffffffff);
        m.frame(true);
        m.frame(true);
        assert_eq!(m.frame_count(), 2);
        // After clearing the live canvas is transparent.
        assert_eq!(m.pixels()[3], 0);
    }

    #[test]
    fn frame_cap_is_enforced() {
        let mut m = Media::new(2, 2);
        for _ in 0..(MAX_FRAMES + 5) {
            m.frame(false);
        }
        assert_eq!(m.frame_count(), MAX_FRAMES);
        assert!(m.notes().contains("上限"));
    }

    #[test]
    fn encode_png_produces_signature() {
        let mut m = Media::new(8, 8);
        m.clear(0x112233ff);
        let png = m.encode("png", 4).unwrap();
        assert_eq!(&png[0..4], &[0x89, b'P', b'N', b'G']);
    }

    #[test]
    fn encode_gif_falls_back_to_live_canvas() {
        let mut m = Media::new(8, 8);
        m.clear(0x00ff00ff);
        let gif = m.encode("gif", 4).unwrap();
        assert_eq!(&gif[0..6], b"GIF89a");
    }

    #[test]
    fn encode_wav_requires_track() {
        let m = Media::new(8, 8);
        assert!(m.encode("wav", 4).is_err());
    }

    #[test]
    fn encode_raw_reports_frame_count() {
        let mut m = Media::new(4, 4);
        m.frame(false);
        m.frame(false);
        let raw = m.encode("raw", 4).unwrap();
        let n = u32::from_le_bytes([raw[0], raw[1], raw[2], raw[3]]);
        assert_eq!(n, 2);
        assert_eq!(raw.len(), 12 + 2 * 4 * 4 * 4);
    }

    #[test]
    fn unknown_format_is_rejected() {
        let m = Media::new(4, 4);
        assert!(m.encode("bmp", 4).unwrap_err().contains("不支持"));
    }

    #[test]
    fn audio_track_and_duration() {
        let mut m = Media::new(4, 4);
        m.audio(8000, 0.25);
        m.tone(0.0, 0.1, 440.0, "sine", 1.0, 0.01, 0.05, 0.8, 0.1, 0.0, 0.0);
        m.master(0.9);
        assert!((m.audio_seconds() - 0.25).abs() < 1e-3);
        let wav = m.encode("wav", 4).unwrap();
        assert_eq!(&wav[0..4], b"RIFF");
    }

    #[test]
    fn tone_without_track_warns() {
        let mut m = Media::new(4, 4);
        m.tone(0.0, 0.1, 440.0, "sine", 1.0, 0.01, 0.05, 0.8, 0.1, 0.0, 0.0);
        assert!(m.notes().contains("音轨"));
    }

    #[test]
    fn text_without_font_warns_and_returns_zero() {
        let mut m = Media::new(64, 64);
        let used = m.text("hi", 0.0, 0.0, 16.0, 0xffffffff, "left", 0.0, 0);
        assert_eq!(used, 0.0);
        assert!(m.notes().contains("字体"));
    }

    #[test]
    fn blank_detection_follows_draws() {
        let mut m = Media::new(8, 8);
        // A fresh session is fully transparent, which viewers show as a blank image.
        assert!(m.is_blank());
        m.rect(2.0, 2.0, 4.0, 4.0, 0xff0000ff);
        assert!(!m.is_blank());
        m.clear(0x00000000);
        assert!(m.is_blank(), "clearing to a transparent colour is blank again");
    }

    #[test]
    fn load_font_falls_back_to_a_drawable_face() {
        let mut m = Media::new(64, 64);
        // The stock Android CJK sans collection is CFF2, so this must not become the face.
        m.load_font("/system/fonts/NotoSansCJK-Regular.ttc", 0);
        assert!(m.has_font(), "a drawable fallback must be picked up");
        let used = m.text("AB中", 0.0, 4.0, 24.0, 0xffffffff, "left", 60.0, 0);
        assert!(used > 0.0, "text must report a consumed height");
        assert!(!m.is_blank(), "text must actually paint pixels");
    }
}