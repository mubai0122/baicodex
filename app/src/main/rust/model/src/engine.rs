//! Render engine registry of the model previewer.
//!
//! Rust is one of the two implementation languages of these backends, so the registry and the
//! capability probe live here as well as in the C++ kernel. Both sides answer the same question
//! for the same ids: is the engine known at all, and does this build carry a native backend for
//! it. The webview entry is known and served by the bundled page instead of a native pipeline,
//! so its probe reports known without the native bit.

use std::ffi::{CStr, CString};
use std::os::raw::{c_char, c_int};

/// Engine ids in the same order the settings page lists them.
pub const IDS: [&str; 4] = ["webview", "opengl", "openes", "vulkan"];

/// Probe flag: the id is part of the registry.
pub const F_KNOWN: i32 = 1;

/// Probe flag: a native rendering backend for this id is compiled into the build.
pub const F_NATIVE: i32 = 2;

/// Native backends wired in this build: the GLES 2, GLES 3 and Vulkan pipelines serve these tiers.
const NATIVE: [&str; 3] = ["opengl", "openes", "vulkan"];

/// Lowercase and trim, an unknown id is reported as unknown instead of being guessed.
pub fn norm(id: &str) -> String {
    id.trim().to_ascii_lowercase()
}

/// Capability bits of one engine id, zero when the id is not part of the registry.
pub fn probe(id: &str) -> i32 {
    let key = norm(id);
    if !IDS.contains(&key.as_str()) {
        return 0;
    }
    let mut bits = F_KNOWN;
    if NATIVE.contains(&key.as_str()) {
        bits |= F_NATIVE;
    }
    bits
}

/// Registry serialised for the host: one object per id in display order.
pub fn json() -> String {
    let mut out = String::from("[");
    for (i, id) in IDS.iter().enumerate() {
        if i > 0 {
            out.push(',');
        }
        let bits = probe(id);
        out.push_str(&format!(
            "{{\"id\":\"{}\",\"known\":{},\"native\":{}}}",
            id,
            bits & F_KNOWN != 0,
            bits & F_NATIVE != 0
        ));
    }
    out.push(']');
    out
}

// C ABI consumed by the JNI shell. The registry is static data, so the host only ever asks
// for the probe bits of one id or for the whole serialised table.

#[no_mangle]
pub extern "C" fn bam_engine_probe(id: *const c_char) -> c_int {
    if id.is_null() {
        return 0;
    }
    let text = unsafe { CStr::from_ptr(id) }.to_string_lossy();
    probe(&text)
}

#[no_mangle]
pub extern "C" fn bam_engine_list() -> *mut c_char {
    // The caller frees this through bam_free, same contract as the op replies
    CString::new(json()).unwrap_or_else(|_| CString::new("[]").unwrap()).into_raw()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn every_listed_id_is_known() {
        for id in IDS {
            assert_eq!(probe(id) & F_KNOWN, F_KNOWN, "{id} must be known");
        }
    }

    #[test]
    fn unknown_ids_report_zero() {
        assert_eq!(probe("direct3d"), 0);
        assert_eq!(probe(""), 0);
    }

    #[test]
    fn probe_ignores_case_and_padding() {
        assert_eq!(probe(" OpenGL "), probe("opengl"));
    }

    #[test]
    fn only_the_wired_tiers_claim_a_native_backend() {
        for id in IDS {
            let want = id == "opengl" || id == "openes" || id == "vulkan";
            assert_eq!(
                probe(id) & F_NATIVE != 0,
                want,
                "{id} native bit must match the wired pipeline set"
            );
        }
    }

    #[test]
    fn the_webview_tier_never_claims_a_native_backend() {
        assert_eq!(probe("webview") & F_NATIVE, 0);
    }

    #[test]
    fn the_removed_agsl_tier_is_unknown() {
        // AGSL only shades in 2D through RuntimeShader, it was dropped from the registry
        assert_eq!(probe("agsl"), 0);
        assert!(!IDS.contains(&"agsl"));
    }

    #[test]
    fn json_lists_every_engine_in_order() {
        let text = json();
        assert!(text.starts_with("[{\"id\":\"webview\""));
        for id in IDS {
            assert!(text.contains(&format!("\"id\":\"{id}\"")), "{id} missing from {text}");
        }
        assert_eq!(text.matches("\"known\":true").count(), IDS.len());
        // Every tier stays known, only the two wired pipelines report a native backend
        assert_eq!(text.matches("\"native\":true").count(), NATIVE.len());
        assert_eq!(text.matches("\"native\":false").count(), IDS.len() - NATIVE.len());
    }
}