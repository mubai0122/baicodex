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
#include "engine.h"

#include <algorithm>
#include <cctype>
#include <vector>

namespace model_engine {

namespace {
// Display order of the registry, same order as the settings page and the Rust table
const std::vector<std::string> &ids() {
    static const std::vector<std::string> kIds = {"webview", "opengl", "openes", "vulkan"};
    return kIds;
}

// Native backends wired in this build: gl_scene.cpp serves the two GLES tiers and vk_scene.cpp
// serves vulkan, webview is drawn by the bundled page and never claims a native backend
const std::vector<std::string> &nativeIds() {
    static const std::vector<std::string> kNative = {"opengl", "openes", "vulkan"};
    return kNative;
}

// Lowercase and trim, an unknown id is reported as unknown instead of being guessed
std::string norm(const std::string &id) {
    const auto isSpace = [](unsigned char c) { return c != 0 && std::isspace(c) != 0; };
    size_t begin = 0;
    size_t end = id.size();
    while (begin < end && isSpace(static_cast<unsigned char>(id[begin]))) begin++;
    while (end > begin && isSpace(static_cast<unsigned char>(id[end - 1]))) end--;
    std::string out;
    out.reserve(end - begin);
    for (size_t i = begin; i < end; i++) {
        out.push_back(static_cast<char>(std::tolower(static_cast<unsigned char>(id[i]))));
    }
    return out;
}

bool contains(const std::vector<std::string> &hay, const std::string &needle) {
    return std::find(hay.begin(), hay.end(), needle) != hay.end();
}
} // namespace

int count() { return static_cast<int>(ids().size()); }

std::string idAt(int index) {
    if (index < 0 || index >= count()) return "";
    return ids()[static_cast<size_t>(index)];
}

bool hasNative(const std::string &id) { return contains(nativeIds(), norm(id)); }

int probe(const std::string &id) {
    const std::string key = norm(id);
    if (!contains(ids(), key)) return 0;
    int bits = F_KNOWN;
    if (contains(nativeIds(), key)) bits |= F_NATIVE;
    return bits;
}

std::string list() {
    std::string out = "[";
    for (int i = 0; i < count(); i++) {
        if (i > 0) out += ",";
        const std::string id = idAt(i);
        const int bits = probe(id);
        out += "{\"id\":\"" + id + "\",\"known\":" + ((bits & F_KNOWN) != 0 ? "true" : "false") +
               ",\"native\":" + ((bits & F_NATIVE) != 0 ? "true" : "false") + "}";
    }
    out += "]";
    return out;
}

} // namespace model_engine