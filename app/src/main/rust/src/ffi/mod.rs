/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

//! 纯 C ABI 薄层：只做指针与切片互转，业务逻辑一律在 `core/` 下。
//!
//! 按域拆文件，一个域一组符号，谁改谁加在自己的文件里：
//!
//! | 文件         | 导出符号                                          |
//! |--------------|---------------------------------------------------|
//! | `store.rs`   | `bx_open*` / `bx_get` / `bx_put` / `bx_prefs*` …   |
//! | `memory.rs`  | `bx_mem_normalize` / `bx_mem_rank` / `bx_mem_compose` … |
//! | `compute.rs` | `bx_slider_*` / `bx_retry_*`                       |
//! | `device.rs`  | `bai_miot_*`                                       |
//! | `crash.rs`   | `bai_crash_install` / `bai_crash_ready` / `bai_crash_probe` |
//! | `mod.rs`     | `bai_xor` / `bai_ct_eq` / `bai_selftest` / `bai_mask*` |
//!
//! 导出符号名与 C++ 兜底实现完全一致，JNI 层不需要区分后端是不是 Rust。

pub mod compute;
pub mod crash;
pub mod device;
pub mod memory;
pub mod store;

pub use compute::*;
pub use device::*;
pub use memory::*;
pub use store::*;

use std::ffi::{c_char, CStr, CString};
use std::ptr;

use crate::core::feature::selfcheck;
use crate::core::security::{crypto, mask};

/// Rust 字符串 → 由调用方释放的 C 字符串（含 NUL 判失败）
pub(crate) fn to_c(s: String) -> *mut c_char {
    CString::new(s)
        .map(|c| c.into_raw())
        .unwrap_or(ptr::null_mut())
} //Rust → C 字符串

/// C 字符串 → &str：空指针或非 UTF-8 一律 None
///
/// # Safety
/// 调用方保证 `p` 指向以 NUL 结尾的合法 C 字符串，或为 NULL。
pub(crate) unsafe fn as_str<'a>(p: *const c_char) -> Option<&'a str> {
    if p.is_null() {
        return None;
    }
    CStr::from_ptr(p).to_str().ok()
} //C 字符串 → &str

/// 逐字节异或：dst = a ^ b
///
/// # Safety
/// 三个指针必须指向至少 `len` 字节的可读写区，且互不重叠。
#[no_mangle]
pub unsafe extern "C" fn bai_xor(dst: *mut u8, a: *const u8, b: *const u8, len: usize) {
    if dst.is_null() || a.is_null() || b.is_null() || len == 0 {
        return;
    }
    let out = std::slice::from_raw_parts_mut(dst, len);
    let x = std::slice::from_raw_parts(a, len);
    let y = std::slice::from_raw_parts(b, len);
    crypto::xor(out, x, y);
} //逐字节异或

/// 常量时间比较：相等返回 1，否则 0
///
/// # Safety
/// 两个指针必须指向至少 `len` 字节的可读区。
#[no_mangle]
pub unsafe extern "C" fn bai_ct_eq(a: *const u8, b: *const u8, len: usize) -> i32 {
    if a.is_null() || b.is_null() || len == 0 {
        return 0;
    }
    let x = std::slice::from_raw_parts(a, len);
    let y = std::slice::from_raw_parts(b, len);
    if crypto::ct_eq(x, y) {
        1
    } else {
        0
    }
} //常量时间比较

/// 自检：返回 4 表示这一层 Rust 真的被链接进来了
#[no_mangle]
pub extern "C" fn bai_selftest() -> i32 {
    selfcheck::run()
} //自检

/// 载入脱敏规则：成功返回 1，空文本返回 0（保留上一版规则）
///
/// # Safety
/// `p` 必须指向至少 `len` 字节的可读区。
#[no_mangle]
pub unsafe extern "C" fn bai_mask_rules(p: *const u8, len: usize) -> i32 {
    if p.is_null() || len == 0 {
        return 0;
    }
    let text = std::slice::from_raw_parts(p, len);
    if mask::load(text) {
        1
    } else {
        0
    }
} //载入脱敏规则

/// 文本脱敏：返回写入 dst 的字节数，缓冲不够返回 -1
///
/// # Safety
/// `src` 可读 `slen` 字节，`dst` 可写 `dlen` 字节，两者不重叠。
#[no_mangle]
pub unsafe extern "C" fn bai_mask(src: *const u8, slen: usize, dst: *mut u8, dlen: usize) -> isize {
    if src.is_null() || dst.is_null() {
        return -1;
    }
    let s = std::slice::from_raw_parts(src, slen);
    let out = mask::apply(s);
    if out.len() > dlen {
        return -1;
    }
    std::ptr::copy_nonoverlapping(out.as_ptr(), dst, out.len());
    out.len() as isize
} //文本脱敏

/// 当前规则规模：高 8 位是键名数，低 8 位是前缀数，日志与自检用
#[no_mangle]
pub extern "C" fn bai_mask_shape() -> i32 {
    let (keys, prefixes) = mask::shape();
    ((keys.min(255) as i32) << 8) | prefixes.min(255) as i32
} //规则规模