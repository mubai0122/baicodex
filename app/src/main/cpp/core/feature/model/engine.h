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
#include <string>

// Render engine registry of the model previewer, C++ mirror of the Rust table.
// Both sides answer the same question for the same ids: is the id known at all, and does this
// build carry a native backend for it. Keeping the table on both sides means the probe stays
// available on the ABI where the Rust layer is not compiled in.
namespace model_engine {

// Probe flag: the id is part of the registry
constexpr int F_KNOWN = 1;
// Probe flag: a native rendering backend for this id is compiled into the build
constexpr int F_NATIVE = 2;
// Number of registered engine ids
int count();
// Engine id at the given display index, empty when the index is out of range
std::string idAt(int index);
// Capability bits of one engine id, zero when the id is not part of the registry
int probe(const std::string &id);
// Registry serialised for the host: one object per id in display order
std::string list();
// True when this build carries a native pipeline for the id, drives the F_NATIVE bit
bool hasNative(const std::string &id);

} // namespace model_engine
