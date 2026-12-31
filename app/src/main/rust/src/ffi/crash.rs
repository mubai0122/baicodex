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
//! C ABI for the panic hook: the host registers its writer, this layer only translates.

use std::os::raw::c_char;

use crate::core::base::fault;

/// Registers the host writer and installs the panic hook. Returns 1 on success, 0 when the sink
/// pointer is null, which keeps the plain stderr report only.
///
/// # Safety
/// `sink` must be a valid function pointer that stays alive for the whole process, or null.
#[no_mangle]
pub unsafe extern "C" fn bai_crash_install(sink: Option<fault::Sink>) -> i32 {
    match sink {
        Some(f) => {
            fault::set_sink(Some(f));
            fault::install();
            1
        }
        None => {
            fault::set_sink(None);
            0
        }
    }
}

/// True when a host writer is registered, used by the self check.
#[no_mangle]
pub extern "C" fn bai_crash_ready() -> i32 {
    if fault::has_sink() {
        1
    } else {
        0
    }
}

/// Panics on purpose so the dev panel exercises the real hook instead of the probe path. The
/// release profile aborts, so this call never returns: the hook runs first and leaves the
/// snapshot, the abort that follows is folded into it by the writer.
#[no_mangle]
pub extern "C" fn bai_crash_boom() {
    panic!("developer triggered rust panic from the dev panel");
}

/// Writes one panic through the registered writer, for the host to verify the path without
/// actually panicking. Returns 1 when the writer ran.
///
/// # Safety
/// `thread` and `detail` must be NUL terminated strings or null.
#[no_mangle]
pub unsafe extern "C" fn bai_crash_probe(
    thread: *const c_char,
    detail: *const c_char,
) -> i32 {
    if !fault::has_sink() {
        return 0;
    }
    let t = if thread.is_null() {
        "probe".to_string()
    } else {
        std::ffi::CStr::from_ptr(thread).to_string_lossy().into_owned()
    };
    let d = if detail.is_null() {
        "probe".to_string()
    } else {
        std::ffi::CStr::from_ptr(detail).to_string_lossy().into_owned()
    };
    fault::emit_probe(&t, &d) as i32
}