//! C ABI shared by the Kotlin JNI shell and the QuickJS `media` global.
//!
//! The session pointer is opaque to callers. Ops travel as one JSON object and come
//! back as a freshly allocated JSON string freed with [`baim_free`]. Binary payloads
//! (PNG / GIF / WAV / raw RGBA) use out-parameters so the pixel buffer is never copied
//! twice on its way to Bitmap or MediaCodec.
//!
//! Colours accept three spellings because scripts are written by a model: the packed
//! integer `0xRRGGBBAA`, a CSS-ish `"#RRGGBB"` / `"#RRGGBBAA"` string, or an
//! `[r, g, b, a]` array. Everything funnels through [`color_of`] so a typo degrades to
//! a warning instead of a hard failure.

use crate::Media;
use serde_json::{json, Map, Value};
use std::ffi::{CStr, CString};
use std::os::raw::{c_char, c_int, c_uchar, c_ushort};

/// Read a number field, falling back to `dflt` when absent or non-numeric.
fn num(m: &Map<String, Value>, key: &str, dflt: f64) -> f64 {
    m.get(key)
        .and_then(|v| v.as_f64())
        .or_else(|| m.get(key).and_then(|v| v.as_str()).and_then(|s| s.trim().parse().ok()))
        .unwrap_or(dflt)
}

/// Read a field as `f32`, clamped to a sane range for geometry.
fn f32_of(m: &Map<String, Value>, key: &str, dflt: f64) -> f32 {
    (num(m, key, dflt) as f32).clamp(-1.0e6, 1.0e6)
}

/// Read an unsigned integer field, saturating instead of wrapping on negatives.
fn u32_of(m: &Map<String, Value>, key: &str, dflt: u64) -> u32 {
    let v = num(m, key, dflt as f64);
    if v.is_finite() && v >= 0.0 {
        v.min(u32::MAX as f64) as u32
    } else {
        dflt as u32
    }
}

/// Read a string field, returning an empty string when absent or not a string.
fn str_of<'a>(m: &'a Map<String, Value>, key: &str) -> &'a str {
    m.get(key).and_then(|v| v.as_str()).unwrap_or("")
}

/// Parse one colour value in any of the three accepted spellings.
fn color_of(v: &Value) -> Option<u32> {
    match v {
        // Signed input is accepted because JS bitwise ops hand back negative i32.
        Value::Number(n) => n.as_i64().map(|i| i as u32).or_else(|| n.as_f64().map(|f| f as u32)),
        Value::Array(a) => {
            let ch = |i: usize, d: u32| {
                a.get(i).and_then(|x| x.as_f64()).map(|f| f.clamp(0.0, 255.0) as u32).unwrap_or(d)
            };
            let (r, g, b, al) = (ch(0, 0), ch(1, 0), ch(2, 0), ch(3, 255));
            Some((r << 24) | (g << 16) | (b << 8) | al)
        }
        Value::String(s) => {
            let t = s.trim().trim_start_matches('#');
            let parse = |x: &str| u8::from_str_radix(x, 16).ok().map(|c| c as u32);
            match t.len() {
                6 => Some((parse(&t[0..2])? << 24) | (parse(&t[2..4])? << 16) | (parse(&t[4..6])? << 8) | 0xff),
                8 => Some(
                    (parse(&t[0..2])? << 24)
                        | (parse(&t[2..4])? << 16)
                        | (parse(&t[4..6])? << 8)
                        | parse(&t[6..8])?,
                ),
                _ => None,
            }
        }
        _ => None,
    }
}

/// Colour field with a per-op default.
fn color(m: &Map<String, Value>, key: &str, dflt: u32) -> u32 {
    m.get(key).and_then(color_of).unwrap_or(dflt)
}

/// Polygon point list, accepting `[[x,y],...]` or `[x,y,x,y,...]`.
fn points_of(m: &Map<String, Value>) -> Vec<(f32, f32)> {
    let Some(arr) = m.get("points").and_then(|v| v.as_array()) else {
        return Vec::new();
    };
    let mut out = Vec::with_capacity(arr.len());
    for item in arr {
        match item {
            Value::Array(p) if p.len() >= 2 => {
                let x = p[0].as_f64().unwrap_or(0.0) as f32;
                let y = p[1].as_f64().unwrap_or(0.0) as f32;
                out.push((x, y));
            }
            Value::Number(n) => {
                // Flat pair list: consume two numbers at a time.
                if let Some(next) = arr.get(out.len() * 2 + 1).and_then(|v| v.as_f64()) {
                    out.push((n.as_f64().unwrap_or(0.0) as f32, next as f32));
                }
            }
            _ => {}
        }
    }
    out
}

/// Apply one op object to the session. Returns the reply payload, or an error string.
fn dispatch(media: &mut Media, op: &Map<String, Value>) -> Result<Value, String> {
    let name = str_of(op, "op");
    match name {
        "font" | "load_font" => {
            let path = str_of(op, "path");
            if path.is_empty() {
                return Err("font 需要 path".to_string());
            }
            media.load_font(path, u32_of(op, "index", 0));
            Ok(json!({ "ok": true, "font": media.has_font() }))
        }
        "clear" => {
            media.clear(color(op, "color", 0x00000000));
            Ok(json!({ "ok": true }))
        }
        "rect" => {
            media.rect(
                f32_of(op, "x", 0.0),
                f32_of(op, "y", 0.0),
                f32_of(op, "w", 0.0),
                f32_of(op, "h", 0.0),
                color(op, "color", 0xffffffff),
            );
            Ok(json!({ "ok": true }))
        }
        "round_rect" => {
            media.round_rect(
                f32_of(op, "x", 0.0),
                f32_of(op, "y", 0.0),
                f32_of(op, "w", 0.0),
                f32_of(op, "h", 0.0),
                f32_of(op, "r", 0.0),
                color(op, "color", 0xffffffff),
            );
            Ok(json!({ "ok": true }))
        }
        "circle" => {
            media.circle(
                f32_of(op, "cx", 0.0),
                f32_of(op, "cy", 0.0),
                f32_of(op, "r", 0.0),
                color(op, "color", 0xffffffff),
            );
            Ok(json!({ "ok": true }))
        }
        "ring" => {
            media.ring(
                f32_of(op, "cx", 0.0),
                f32_of(op, "cy", 0.0),
                f32_of(op, "r", 0.0),
                f32_of(op, "w", 0.0),
                color(op, "color", 0xffffffff),
            );
            Ok(json!({ "ok": true }))
        }
        "line" => {
            media.line(
                f32_of(op, "x1", 0.0),
                f32_of(op, "y1", 0.0),
                f32_of(op, "x2", 0.0),
                f32_of(op, "y2", 0.0),
                f32_of(op, "w", 1.0),
                color(op, "color", 0xffffffff),
            );
            Ok(json!({ "ok": true }))
        }
        "polygon" => {
            let pts = points_of(op);
            if pts.len() < 3 {
                return Err("polygon 至少要 3 个点".to_string());
            }
            media.polygon(&pts, color(op, "color", 0xffffffff));
            Ok(json!({ "ok": true }))
        }
        "gradient_linear" => {
            media.gradient_linear(
                f32_of(op, "angle", 0.0),
                color(op, "from", 0x000000ff),
                color(op, "to", 0xffffffff),
            );
            Ok(json!({ "ok": true }))
        }
        "gradient_radial" => {
            media.gradient_radial(
                f32_of(op, "cx", 0.0),
                f32_of(op, "cy", 0.0),
                f32_of(op, "r", 0.0),
                color(op, "from", 0x000000ff),
                color(op, "to", 0xffffffff),
            );
            Ok(json!({ "ok": true }))
        }
        "blur" => {
            media.blur(u32_of(op, "r", 1).min(256));
            Ok(json!({ "ok": true }))
        }
        "rotate" => {
            media.rotate(
                f32_of(op, "cx", 0.0),
                f32_of(op, "cy", 0.0),
                f32_of(op, "angle", 0.0),
                f32_of(op, "rad", 100.0),
            );
            Ok(json!({ "ok": true }))
        }
        "text" => {
            let content = str_of(op, "text");
            let h = media.text(
                content,
                f32_of(op, "x", 0.0),
                f32_of(op, "y", 0.0),
                f32_of(op, "size", 32.0).max(1.0),
                color(op, "color", 0xffffffff),
                str_of(op, "align"),
                f32_of(op, "maxw", 0.0),
                u32_of(op, "maxlines", 0).max(1) as usize,
            );
            Ok(json!({ "ok": true, "height": h, "width": media.text_width(content, f32_of(op, "size", 32.0)) }))
        }
        "frame" => {
            media.frame(op.get("clear_after").and_then(|v| v.as_bool()).unwrap_or(false));
            Ok(json!({ "ok": true, "frames": media.frame_count() }))
        }
        "audio" => {
            let rate = u32_of(op, "rate", 44100).clamp(4000, 192000);
            let seconds = (num(op, "seconds", 4.0) as f32).clamp(0.01, 120.0);
            media.audio(rate, seconds);
            Ok(json!({ "ok": true, "seconds": media.audio_seconds() }))
        }
        "tone" => {
            // `hz` takes a number or a note name: "A4", "C#5", "Eb3" all resolve here.
            let raw = op.get("hz");
            let by_name = raw
                .and_then(|v| v.as_str())
                .and_then(crate::audio::note_hz);
            let by_num = num(op, "hz", 440.0) as f32;
            let hz = match by_name {
                Some(h) => h,
                None if by_num > 0.0 => by_num,
                None => 440.0,
            };
            media.tone(
                f32_of(op, "start", 0.0).max(0.0),
                f32_of(op, "dur", 0.5).max(0.01),
                hz,
                str_of(op, "wave"),
                f32_of(op, "gain", 0.5),
                f32_of(op, "attack", 0.01).max(0.0),
                f32_of(op, "decay", 0.05).max(0.0),
                f32_of(op, "sustain", 0.7).clamp(0.0, 1.0),
                f32_of(op, "release", 0.1).max(0.0),
                f32_of(op, "vib_hz", 0.0),
                f32_of(op, "vib_depth", 0.0).clamp(0.0, 1.0),
            );
            Ok(json!({ "ok": true }))
        }
        "echo" => {
            media.echo(
                f32_of(op, "delay", 0.25).max(0.001),
                f32_of(op, "feedback", 0.35).clamp(0.0, 0.95),
                f32_of(op, "wet", 0.3).clamp(0.0, 1.0),
            );
            Ok(json!({ "ok": true }))
        }
        "master" => {
            media.master(f32_of(op, "peak", 0.95).clamp(0.05, 1.0));
            Ok(json!({ "ok": true }))
        }
        "envelope" => {
            let n = u32_of(op, "buckets", 64).clamp(1, 4096) as usize;
            Ok(json!({ "ok": true, "envelope": media.envelope(n) }))
        }
        "info" => Ok(json!({
            "ok": true,
            "w": media.w,
            "h": media.h,
            "frames": media.frame_count(),
            "font": media.has_font(),
            "blank": media.is_blank(),
            "audio_seconds": media.audio_seconds(),
        })),
        other => Err(format!("未知的 op：{other}")),
    }
}

/// Run a whole op list, stopping at the first hard error.
fn run_ops(media: &mut Media, ops: &[Value]) -> Result<Value, String> {
    let mut applied = 0usize;
    for item in ops {
        let Some(obj) = item.as_object() else {
            return Err(format!("第 {applied} 个 op 不是对象"));
        };
        dispatch(media, obj).map_err(|e| format!("第 {applied} 个 op 失败：{e}"))?;
        applied += 1;
    }
    Ok(json!({
        "ok": true,
        "applied": applied,
        "frames": media.frame_count(),
        "w": media.w,
        "h": media.h,
        "notes": media.notes(),
    }))
}

/// Convert a reply to an owned C string; serde output never contains NUL bytes.
fn to_c(v: Value) -> *mut c_char {
    let s = v.to_string();
    match CString::new(s) {
        Ok(c) => c.into_raw(),
        Err(_) => CString::new(r#"{"ok":false,"err":"non-utf8 reply"}"#)
            .map(|c| c.into_raw())
            .unwrap_or(std::ptr::null_mut()),
    }
}

#[no_mangle]
pub extern "C" fn baim_version() -> *const c_char {
    // Static so the caller must not free it.
    c"1".as_ptr()
}

/// Create a session. Width or height of 0 falls back to the portrait default.
/// The pointer is owned by the caller and freed with `baim_close`.
#[no_mangle]
pub extern "C" fn baim_open(w: u32, h: u32) -> *mut Media {
    let w = if w == 0 { crate::DEFAULT_W } else { w };
    let h = if h == 0 { crate::DEFAULT_H } else { h };
    Box::into_raw(Box::new(Media::new(w, h)))
}

/// Destroy a session created by `baim_open`. Null is a no-op.
#[no_mangle]
pub extern "C" fn baim_close(m: *mut Media) {
    if !m.is_null() {
        // Retake ownership so the Box is dropped exactly once.
        unsafe { drop(Box::from_raw(m)) };
    }
}

/// Apply one op object. Returns a JSON reply the caller frees with `baim_free`.
#[no_mangle]
pub extern "C" fn baim_op(m: *mut Media, json_op: *const c_char) -> *mut c_char {
    if m.is_null() || json_op.is_null() {
        return to_c(json!({ "ok": false, "err": "空会话或空请求" }));
    }
    let raw = unsafe { CStr::from_ptr(json_op) }.to_string_lossy().into_owned();
    let parsed: Value = match serde_json::from_str(&raw) {
        Ok(v) => v,
        Err(e) => return to_c(json!({ "ok": false, "err": format!("JSON 解析失败：{e}") })),
    };
    let media = unsafe { &mut *m };
    let reply = match parsed {
        // An array is treated as a batched op list, a single object as one op.
        Value::Array(list) => run_ops(media, &list),
        Value::Object(obj) => dispatch(media, &obj),
        _ => Err("请求必须是对象或对象数组".to_string()),
    };
    match reply {
        Ok(v) => to_c(v),
        Err(e) => {
            media.warn(e.clone());
            to_c(json!({ "ok": false, "err": e }))
        }
    }
}

/// Collected warnings, joined. Freed with `baim_free`.
///
/// The payload is the raw text, not a JSON string: the caller pastes it straight into the tool
/// reply, and a `serde_json` string literal would arrive wrapped in quotes.
#[no_mangle]
pub extern "C" fn baim_notes(m: *mut Media) -> *mut c_char {
    let text = if m.is_null() {
        String::new()
    } else {
        unsafe { &*m }.notes()
    };
    match CString::new(text) {
        Ok(c) => c.into_raw(),
        Err(_) => CString::new("").map(|c| c.into_raw()).unwrap_or(std::ptr::null_mut()),
    }
}

/// Encode the session to `format`, writing the buffer through the out-parameters.
///
/// Returns 0 on success, 1 on encode failure, 2 on a null argument. On success the
/// caller owns `*out` (`*len` bytes) and releases it with `baim_free_buf`.
#[no_mangle]
pub extern "C" fn baim_export(
    m: *mut Media,
    format: *const c_char,
    delay_cs: c_ushort,
    out: *mut *mut c_uchar,
    len: *mut usize,
) -> c_int {
    if m.is_null() || format.is_null() || out.is_null() || len.is_null() {
        return 2;
    }
    let fmt = unsafe { CStr::from_ptr(format) }.to_string_lossy().into_owned();
    let media = unsafe { &*m };
    match media.encode(&fmt, delay_cs) {
        Ok(bytes) => {
            // into_raw keeps the allocation alive past this stack frame.
            let boxed = bytes.into_boxed_slice();
            let n = boxed.len();
            let p = Box::into_raw(boxed) as *mut c_uchar;
            unsafe {
                *out = p;
                *len = n;
            }
            0
        }
        Err(_) => 1,
    }
}

/// Last error from `baim_export`, so the JNI shell can surface the reason.
#[no_mangle]
pub extern "C" fn baim_export_error(m: *mut Media, format: *const c_char) -> *mut c_char {
    if m.is_null() || format.is_null() {
        return to_c(Value::String("空会话或空格式".to_string()));
    }
    let fmt = unsafe { CStr::from_ptr(format) }.to_string_lossy().into_owned();
    let media = unsafe { &*m };
    let msg = media.encode(&fmt, 4).err().unwrap_or_default();
    // Raw text for the same reason as `baim_notes`: this string is pasted into a reply.
    match CString::new(msg) {
        Ok(c) => c.into_raw(),
        Err(_) => CString::new("").map(|c| c.into_raw()).unwrap_or(std::ptr::null_mut()),
    }
}

/// Free a string returned by this module.
#[no_mangle]
pub extern "C" fn baim_free(p: *mut c_char) {
    if !p.is_null() {
        unsafe { drop(CString::from_raw(p)) };
    }
}

/// Free a buffer returned through `baim_export`. `len` must be the same value.
#[no_mangle]
pub extern "C" fn baim_free_buf(p: *mut c_uchar, len: usize) {
    if !p.is_null() && len > 0 {
        // Rebuild the exact slice length the Box was created with.
        unsafe { drop(Box::from_raw(std::ptr::slice_from_raw_parts_mut(p, len))) };
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn color_accepts_three_spellings() {
        assert_eq!(color_of(&json!(0xff0000ffu32)), Some(0xff0000ff));
        assert_eq!(color_of(&json!("#ff0000")), Some(0xff0000ff));
        assert_eq!(color_of(&json!("#00ff0080")), Some(0x00ff0080));
        assert_eq!(color_of(&json!([0, 255, 0, 255])), Some(0x00ff00ff));
    }

    #[test]
    fn color_accepts_negative_js_bitwise_result() {
        // JS `0xff0000ff | 0` is negative; it must land on the same packed value.
        assert_eq!(color_of(&json!(-16776961)), Some(0xff0000ff));
    }

    #[test]
    fn color_rejects_garbage() {
        assert_eq!(color_of(&json!("not a colour")), None);
        assert_eq!(color_of(&json!("#12345")), None);
        assert_eq!(color(m(&json!({})), "color", 0x12345678), 0x12345678);
    }

    /// Helper so tests can build an op map without repeating boilerplate.
    fn m(v: &Value) -> &Map<String, Value> {
        v.as_object().unwrap()
    }

    #[test]
    fn dispatch_draws_into_session() {
        let mut media = Media::new(32, 32);
        assert!(dispatch(&mut media, m(&json!({"op":"clear","color":"#000000"}))).is_ok());
        assert!(dispatch(&mut media, m(&json!({"op":"rect","x":0,"y":0,"w":16,"h":16,"color":"#00ff00"}))).is_ok());
        assert_eq!(media.pixels()[1], 255, "green channel set in the top-left quadrant");
    }

    #[test]
    fn dispatch_rejects_unknown_op() {
        let mut media = Media::new(8, 8);
        let err = dispatch(&mut media, m(&json!({"op":"teleport"}))).unwrap_err();
        assert!(err.contains("teleport"));
    }

    #[test]
    fn polygon_needs_three_points() {
        let mut media = Media::new(8, 8);
        let err = dispatch(&mut media, m(&json!({"op":"polygon","points":[[0,0],[1,1]]}))).unwrap_err();
        assert!(err.contains("3"));
    }

    #[test]
    fn run_ops_reports_progress_and_stops_on_error() {
        let mut media = Media::new(8, 8);
        let ops = vec![json!({"op":"clear"}), json!({"op":"nope"}), json!({"op":"clear"})];
        let err = run_ops(&mut media, &ops).unwrap_err();
        assert!(err.contains("第 1 个 op"), "error names the failing index");
    }

    #[test]
    fn export_roundtrip_through_pointers() {
        let mut media = Media::new(8, 8);
        media.clear(0xff0000ff);
        let fmt = CString::new("png").unwrap();
        let mut out: *mut c_uchar = std::ptr::null_mut();
        let mut len: usize = 0;
        let code = baim_export(&mut media, fmt.as_ptr(), 4, &mut out, &mut len);
        assert_eq!(code, 0);
        assert!(len > 8);
        let head = unsafe { std::slice::from_raw_parts(out, 8).to_vec() };
        assert_eq!(head, vec![0x89, b'P', b'N', b'G', 0x0d, 0x0a, 0x1a, 0x0a]);
        baim_free_buf(out, len);
    }

    #[test]
    fn op_batch_return_serializes() {
        let mut media = Media::new(8, 8);
        let v = run_ops(&mut media, &vec![json!({"op":"frame"}), json!({"op":"frame"})]).unwrap();
        assert_eq!(v["applied"], 2);
        assert_eq!(v["frames"], 2);
    }

    #[test]
    fn text_op_without_font_warns() {
        let mut media = Media::new(64, 64);
        let reply = dispatch(&mut media, m(&json!({"op":"text","text":"hi","size":16}))).unwrap();
        assert_eq!(reply["height"], 0.0);
        assert!(media.notes().contains("字体"));
    }

    #[test]
    fn tone_accepts_note_names() {
        // The schema promises "A4" style pitch names, so the op path has to resolve them.
        let mut media = Media::new(8, 8);
        assert!(dispatch(&mut media, m(&json!({"op":"audio","seconds":1}))).is_ok());
        assert!(dispatch(&mut media, m(&json!({"op":"tone","hz":"A4","dur":0.2}))).is_ok());
        let env = dispatch(&mut media, m(&json!({"op":"envelope","buckets":8}))).unwrap();
        let peak = env["envelope"].as_array().unwrap().iter()
            .filter_map(|v| v.as_f64()).fold(0.0f64, f64::max);
        assert!(peak > 0.0, "a named pitch after audio() must produce samples");
    }
}