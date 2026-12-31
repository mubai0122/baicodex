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
#pragma once

#include <cstddef>
#include <cstdint>
#include <string>

// Native crash capture shared by the C++ and the Rust halves of libbaicodex.so. A fatal signal or
// a Rust panic writes one snapshot into the same store the Kotlin reporter uses, so the crash
// dialog picks a native fault up on the next launch while the process still dies with a tombstone.
namespace bai::crash {

// Snapshot file name inside one snapshot directory, the name the Kotlin store reads
inline constexpr const char *kBody = "crash.txt";

// Synthetic kind used for a Rust panic, the value never comes from a real signal
inline constexpr int kKindRustPanic = -1;

// Installs the fatal signal handlers and remembers where snapshots go. `header` is the device and
// environment block the Kotlin side hands over, written verbatim into every snapshot, and
// `tzOffsetSec` is the local time offset so the folder name sorts with the Kotlin ones. Returns
// false when the root is unusable, in which case nothing is hooked.
bool install(const std::string &root, const std::string &header, long tzOffsetSec);

// Signal name for the report header, "SIG?" for a number this table does not know
const char *signalName(int sig);

// Writes one snapshot from a normal context, sharing the writer with the handler. Returns the
// snapshot directory, empty when it could not be created. The tests and the Rust panic hook use
// this instead of raising a real signal.
std::string record(int sig, const char *thread, const char *detail);

// Count of fatal signals whose action is still ours, 0..6. Anything below six means a later
// sigaction replaced a slot, which is exactly the case where a native fault goes unreported.
int armedCount();

// Faults on purpose with a genuine bad access, so the dev panel exercises the real handler
// instead of the controlled record path. A hardware fault and a raise() arrive with different
// si_code, and only the first one is what a real native crash looks like. Never returns.
void boom();

} // namespace bai::crash