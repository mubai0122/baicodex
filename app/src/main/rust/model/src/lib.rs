//! Session layer and C ABI of the baimodel mesh kernel.
//!
//! Kotlin drives one [`Session`] per call: open, apply a JSON op list, export a
//! format, close. The op vocabulary is deliberately tiny because a model writes it:
//! box / sphere / cone / cylinder / torus / extrude / translate / scale / rotate /
//! flip / clear / info. Every op returns `{"ok":true,...}` or `{"ok":false,"err":...}`
//! and never panics, so a malformed script degrades to a readable tool error.

pub mod engine;
pub mod mesh;

use mesh::Mesh;
use serde_json::{json, Map, Value};
use std::ffi::{CStr, CString};
use std::os::raw::{c_char, c_int, c_uchar};

/// Hard cap on triangles so a runaway op list cannot exhaust the phone.
const MAX_TRIS: usize = 2_000_000;

/// One modelling session owning a single mesh.
pub struct Session {
    mesh: Mesh,
    notes: Vec<String>,
}

impl Session {
    pub fn new() -> Self {
        Session {
            mesh: Mesh::new(),
            notes: Vec::new(),
        }
    }

    /// Apply one op object or a whole op array; returns the JSON reply.
    pub fn op(&mut self, v: &Value) -> Value {
        if let Some(arr) = v.as_array() {
            let mut applied = 0usize;
            for (i, one) in arr.iter().enumerate() {
                let reply = self.one(one);
                if !reply.get("ok").and_then(|b| b.as_bool()).unwrap_or(false) {
                    return json!({
                        "ok": false,
                        "err": format!("第 {} 个 op：{}", i, text_of(&reply, "err")),
                        "applied": applied
                    });
                }
                applied += 1;
            }
            return json!({"ok": true, "applied": applied, "tris": self.mesh.tris.len()});
        }
        self.one(v)
    }

    /// Dispatch one op object.
    fn one(&mut self, v: &Value) -> Value {
        let m = match v.as_object() {
            Some(m) => m,
            None => return err("op 必须是对象"),
        };
        let name = m.get("op").and_then(|x| x.as_str()).unwrap_or("");
        if self.mesh.tris.len() > MAX_TRIS {
            return err(&format!("三角形数超过上限 {}，请减少细分", MAX_TRIS));
        }
        match name {
            "box" => {
                let s = vec3(m, "size", [1.0, 1.0, 1.0]);
                let at = vec3(m, "at", [0.0, 0.0, 0.0]);
                self.mesh.append(&mesh::box_mesh(s, at));
                ok_with(self)
            }
            "sphere" => {
                let r = num(m, "radius", 1.0).max(1.0e-4);
                let at = vec3(m, "at", [0.0, 0.0, 0.0]);
                let seg = num(m, "seg", 24.0) as u32;
                let rings = num(m, "rings", 12.0) as u32;
                self.mesh.append(&mesh::sphere_mesh(r, seg, rings, at));
                ok_with(self)
            }
            "cone" | "cylinder" => {
                let r1 = num(m, "radius", num(m, "r1", 1.0)).max(0.0);
                let r2 = if name == "cylinder" {
                    num(m, "radius", num(m, "r2", r1))
                } else {
                    num(m, "r2", 0.0)
                };
                let h = num(m, "height", 1.0).abs();
                let at = vec3(m, "at", [0.0, 0.0, 0.0]);
                let seg = num(m, "seg", 24.0) as u32;
                self.mesh.append(&mesh::cone_mesh(r1, r2, h, seg, at));
                ok_with(self)
            }
            "torus" => {
                let r = num(m, "radius", 1.0).max(1.0e-4);
                let t = num(m, "tube", 0.25).max(1.0e-4);
                let at = vec3(m, "at", [0.0, 0.0, 0.0]);
                let seg = num(m, "seg", 24.0) as u32;
                let rings = num(m, "rings", 12.0) as u32;
                self.mesh.append(&mesh::torus_mesh(r, t, seg, rings, at));
                ok_with(self)
            }
            "extrude" => {
                let pts = match points(m) {
                    Some(p) => p,
                    None => return err("extrude 需要 points：至少三个 [x,y] 点"),
                };
                let h = num(m, "height", 1.0);
                let at = vec3(m, "at", [0.0, 0.0, 0.0]);
                match mesh::extrude_mesh(&pts, h, at) {
                    Some(x) => {
                        self.mesh.append(&x);
                        ok_with(self)
                    }
                    None => err("extrude 失败：轮廓少于三点、面积为 0 或自相交"),
                }
            }
            "translate" => {
                self.mesh.translate(vec3(m, "by", vec3(m, "at", [0.0, 0.0, 0.0])));
                ok_with(self)
            }
            "scale" => {
                let one = num(m, "by", num(m, "factor", 1.0));
                self.mesh.scale(vec3(m, "by", [one, one, one]));
                ok_with(self)
            }
            "rotate" => {
                self.mesh.rotate(vec3(m, "by", vec3(m, "at", [0.0, 0.0, 0.0])));
                ok_with(self)
            }
            "flip" => {
                self.mesh.flip();
                ok_with(self)
            }
            "clear" => {
                self.mesh = Mesh::new();
                ok_with(self)
            }
            "info" => info(self),
            "" => err("缺少 op 字段"),
            other => err(&format!("不认识的 op：{other}")),
        }
    }

    /// Export the mesh as STL (binary) or OBJ (text).
    pub fn export(&self, fmt: &str) -> Option<Vec<u8>> {
        if self.mesh.tris.is_empty() {
            return None;
        }
        match fmt {
            "stl" => Some(self.mesh.to_stl()),
            "obj" => Some(self.mesh.to_obj()),
            _ => None,
        }
    }
}

impl Default for Session {
    fn default() -> Self {
        Session::new()
    }
}

fn info(s: &Session) -> Value {
    let mut v = json!({
        "ok": true,
        "tris": s.mesh.tris.len(),
        "verts": s.mesh.verts.len()
    });
    if let Some(b) = s.mesh.bounds() {
        v["min"] = json!(b.min);
        v["max"] = json!(b.max);
    }
    v
}

fn ok_with(s: &Session) -> Value {
    json!({"ok": true, "tris": s.mesh.tris.len(), "verts": s.mesh.verts.len()})
}

fn err(msg: &str) -> Value {
    json!({"ok": false, "err": msg})
}

fn text_of(v: &Value, key: &str) -> String {
    v.get(key).and_then(|x| x.as_str()).unwrap_or("").to_string()
}

/// Numeric field with a fallback; strings that parse as numbers are accepted.
fn num(m: &Map<String, Value>, key: &str, dflt: f32) -> f32 {
    m.get(key)
        .and_then(|v| v.as_f64())
        .or_else(|| m.get(key).and_then(|v| v.as_str()).and_then(|s| s.trim().parse().ok()))
        .unwrap_or(dflt as f64)
        .clamp(-1.0e6, 1.0e6) as f32
}

/// Read a 3 component vector from `key`, falling back to `dflt`.
fn vec3(m: &Map<String, Value>, key: &str, dflt: [f32; 3]) -> [f32; 3] {
    let arr = match m.get(key).and_then(|v| v.as_array()) {
        Some(a) => a,
        None => return dflt,
    };
    let mut out = dflt;
    for i in 0..3 {
        if let Some(x) = arr.get(i).and_then(|v| v.as_f64()) {
            out[i] = x.clamp(-1.0e6, 1.0e6) as f32;
        }
    }
    out
}

/// Read the 2D outline of an extrude op.
fn points(m: &Map<String, Value>) -> Option<Vec<[f32; 2]>> {
    let arr = m.get("points")?.as_array()?;
    if arr.len() < 3 {
        return None;
    }
    let mut out = Vec::with_capacity(arr.len());
    for p in arr {
        let a = p.as_array()?;
        let x = a.first()?.as_f64()? as f32;
        let y = a.get(1)?.as_f64()? as f32;
        out.push([x, y]);
    }
    Some(out)
}

// C ABI consumed by the JNI shell. Handles are opaque pointers, strings are
// owned by Rust and must be released through `bam_free`.

fn cstr(p: *const c_char) -> String {
    if p.is_null() {
        return String::new();
    }
    unsafe { CStr::from_ptr(p) }.to_string_lossy().into_owned()
}

fn leak(s: String) -> *mut c_char {
    CString::new(s).unwrap_or_else(|_| CString::new("").unwrap()).into_raw()
}

#[no_mangle]
pub extern "C" fn bam_version() -> *const c_char {
    // Static NUL terminated literal: never freed.
    static V: &[u8] = b"1\0";
    V.as_ptr() as *const c_char
}

#[no_mangle]
pub extern "C" fn bam_open() -> *mut Session {
    Box::into_raw(Box::new(Session::new()))
}

#[no_mangle]
pub extern "C" fn bam_close(s: *mut Session) {
    if !s.is_null() {
        unsafe { drop(Box::from_raw(s)) };
    }
}

#[no_mangle]
pub extern "C" fn bam_op(s: *mut Session, json: *const c_char) -> *mut c_char {
    let s = match unsafe { s.as_mut() } {
        Some(s) => s,
        None => return leak(err("会话已关闭").to_string()),
    };
    let text = cstr(json);
    let reply = match serde_json::from_str::<Value>(&text) {
        Ok(v) => s.op(&v),
        Err(e) => err(&format!("op 不是合法 JSON：{e}")),
    };
    leak(reply.to_string())
}

#[no_mangle]
pub extern "C" fn bam_notes(s: *mut Session) -> *mut c_char {
    let s = match unsafe { s.as_ref() } {
        Some(s) => s,
        None => return leak(String::new()),
    };
    leak(s.notes.join("; "))
}

#[no_mangle]
pub extern "C" fn bam_export(
    s: *mut Session,
    fmt: *const c_char,
    out: *mut *mut c_uchar,
    len: *mut usize,
) -> c_int {
    let s = match unsafe { s.as_ref() } {
        Some(s) => s,
        None => return -1,
    };
    if out.is_null() || len.is_null() {
        return -1;
    }
    let bytes = match s.export(&cstr(fmt).to_lowercase()) {
        Some(b) => b,
        None => return -1,
    };
    let boxed = bytes.into_boxed_slice();
    let n = boxed.len();
    let ptr = Box::into_raw(boxed) as *mut c_uchar;
    unsafe {
        *out = ptr;
        *len = n;
    }
    0
}

#[no_mangle]
pub extern "C" fn bam_free(p: *mut c_char) {
    if !p.is_null() {
        unsafe { drop(CString::from_raw(p)) };
    }
}

#[no_mangle]
pub extern "C" fn bam_free_buf(p: *mut c_uchar, len: usize) {
    if !p.is_null() && len > 0 {
        unsafe {
            let slice = std::ptr::slice_from_raw_parts_mut(p, len);
            drop(Box::from_raw(slice));
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::json;

    #[test]
    fn box_op_builds_twelve_triangles() {
        let mut s = Session::new();
        let r = s.op(&json!({"op": "box", "size": [1, 2, 3]}));
        assert_eq!(r["ok"], true);
        assert_eq!(r["tris"], 12);
    }

    #[test]
    fn op_array_stops_at_the_first_error() {
        let mut s = Session::new();
        let r = s.op(&json!([{"op": "box"}, {"op": "teleport"}, {"op": "box"}]));
        assert_eq!(r["ok"], false);
        assert!(r["err"].as_str().unwrap().contains("第 1 个 op"));
        assert_eq!(r["applied"], 1);
    }

    #[test]
    fn info_reports_bounds() {
        let mut s = Session::new();
        s.op(&json!({"op": "box", "size": [2, 2, 2], "at": [1, 0, 0]}));
        let i = s.op(&json!({"op": "info"}));
        assert_eq!(i["min"][0], 0.0);
        assert_eq!(i["max"][0], 2.0);
    }

    #[test]
    fn export_needs_a_mesh() {
        let s = Session::new();
        assert!(s.export("stl").is_none());
    }

    #[test]
    fn export_stl_starts_with_the_count() {
        let mut s = Session::new();
        s.op(&json!({"op": "box"}));
        let stl = s.export("stl").unwrap();
        assert_eq!(stl.len(), 84 + 12 * 50);
        let obj = s.export("obj").unwrap();
        assert!(String::from_utf8(obj).unwrap().contains("f 1 2 3"));
    }

    #[test]
    fn unknown_export_format_is_rejected() {
        let mut s = Session::new();
        s.op(&json!({"op": "box"}));
        assert!(s.export("step").is_none());
    }

    #[test]
    fn c_abi_roundtrip() {
        let s = bam_open();
        let op = CString::new(r#"{"op":"sphere","radius":1}"#).unwrap();
        let reply = bam_op(s, op.as_ptr());
        let txt = unsafe { CStr::from_ptr(reply) }.to_string_lossy().into_owned();
        bam_free(reply);
        assert!(txt.contains("\"ok\":true"));
        let fmt = CString::new("stl").unwrap();
        let mut buf: *mut c_uchar = std::ptr::null_mut();
        let mut len: usize = 0;
        assert_eq!(bam_export(s, fmt.as_ptr(), &mut buf, &mut len), 0);
        assert!(len > 84);
        bam_free_buf(buf, len);
        bam_close(s);
    }
}