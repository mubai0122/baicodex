/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
//! Kernel panic capture.
//!
//! The release profile builds with `panic = "abort"`, so there is no room to recover: the only
//! thing worth doing is leaving a record before the process dies. The host installs a sink at
//! boot (the Android side points it at its crash snapshot writer, the desktop side leaves it
//! unset) and every panic goes through it. No dependency on any host symbol at link time, so
//! `cargo test` keeps working without a host.

use std::ffi::CString;
use std::os::raw::c_char;
use std::panic::PanicHookInfo;
use std::sync::atomic::{AtomicPtr, Ordering};

/// Host callback: receives the thread name and the panic text, both NUL terminated.
pub type Sink = extern "C" fn(thread: *const c_char, detail: *const c_char);

/// Installed sink, null until the host registers one.
static SINK: AtomicPtr<()> = AtomicPtr::new(std::ptr::null_mut());

/// Registers the host sink. Passing `None` uninstalls it, which is what a host does on a
/// deliberate teardown so a late panic does not touch a dead writer.
pub fn set_sink(sink: Option<Sink>) {
    let p = match sink {
        Some(f) => f as *const () as *mut (),
        None => std::ptr::null_mut(),
    };
    SINK.store(p, Ordering::Release);
}

/// True when a host sink is installed.
pub fn has_sink() -> bool {
    !SINK.load(Ordering::Acquire).is_null()
}

/// Writes one panic through the installed sink. Returns false when no sink is registered, so the
/// hook can still fall back to the default stderr report.
fn emit(thread: &str, detail: &str) -> bool {
    let raw = SINK.load(Ordering::Acquire);
    if raw.is_null() {
        return false;
    }
    // The sink runs while the panicking thread is unwinding nothing, so a plain call is safe
    let f: Sink = unsafe { std::mem::transmute(raw) };
    let t = CString::new(thread).unwrap_or_default();
    let d = CString::new(detail).unwrap_or_default();
    f(t.as_ptr(), d.as_ptr());
    true
}

/// Writes one probe record through the installed sink, so the host can verify the whole path
/// without crashing the process. Returns false when no sink is registered.
pub fn emit_probe(thread: &str, detail: &str) -> bool {
    emit(thread, detail)
}

/// Installs the global panic hook. The hook only formats the message it has to print, keeps the
/// default stderr report and never unwinds: the abort build has no second chance, so every step
/// here has to be something that cannot fail.
pub fn install() {
    std::panic::set_hook(Box::new(|info: &PanicHookInfo<'_>| {
        // Panic text is the payload plus the source location, exactly what a maintainer needs
        let payload = if let Some(s) = info.payload().downcast_ref::<&str>() {
            (*s).to_string()
        } else if let Some(s) = info.payload().downcast_ref::<String>() {
            s.clone()
        } else {
            "non string panic payload".to_string()
        };
        let where_ = match info.location() {
            Some(l) => format!("{}:{}", l.file(), l.line()),
            None => "unknown location".to_string(),
        };
        let thread = std::thread::current();
        let name = thread.name().unwrap_or("unnamed").to_string();
        let detail = format!("{} at {}", payload, where_);
        // A broken sink must not take the process down a second time
        let _ = std::panic::catch_unwind(|| emit(&name, &detail));
        // Always keep the default report: it reaches logcat even when the sink failed
        eprintln!("rust panic: {} [{}]", detail, name);
    }));
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn sink_registration_is_visible() {
        assert!(!has_sink());
        set_sink(None);
        assert!(!has_sink());
    }
}