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
#include "core/feature/model/tex_decode.h"

#include <cstring>
#include <string>

// The single translation unit that defines the stb_image implementation. The vendored copy is
// built for the multimodal tool of llama.cpp, which this app turns off, so nothing else defines
// these symbols and the decoder has to live here.
#define STB_IMAGE_IMPLEMENTATION
#define STB_IMAGE_STATIC
#define STBI_NO_HDR
#define STBI_NO_LINEAR
#define STBI_NO_GIF
#define STBI_NO_PSD
#define STBI_NO_PIC
#define STBI_NO_PNM
#define STBI_NO_TGA
// The vendored header is not written against -Wall -Wextra, its warnings are noise here
#pragma GCC diagnostic push
#pragma GCC diagnostic ignored "-Wunused-function"
#pragma GCC diagnostic ignored "-Wsign-compare"
#pragma GCC diagnostic ignored "-Wunused-parameter"
#pragma GCC diagnostic ignored "-Wcast-qual"
#include "stb_image.h"
#pragma GCC diagnostic pop

namespace model_tex {

namespace {

// Base64 alphabet lookup, -1 marks a byte that is not part of a payload
int b64Value(char c) {
    if (c >= 'A' && c <= 'Z') return c - 'A';
    if (c >= 'a' && c <= 'z') return c - 'a' + 26;
    if (c >= '0' && c <= '9') return c - '0' + 52;
    if (c == '+' || c == '-') return 62;
    if (c == '/' || c == '_') return 63;
    return -1;
}

// Decodes a base64 body into raw bytes, padding stops the loop
bool base64Decode(const std::string &src, std::vector<unsigned char> &out) {
    out.clear();
    out.reserve(src.size() * 3 / 4 + 3);
    unsigned int buffer = 0;
    int bits = 0;
    for (const char c : src) {
        if (c == '=') break;
        const int v = b64Value(c);
        if (v < 0) continue;
        buffer = (buffer << 6) | static_cast<unsigned int>(v);
        bits += 6;
        if (bits >= 8) {
            bits -= 8;
            out.push_back(static_cast<unsigned char>((buffer >> bits) & 0xFFu));
        }
    }
    return !out.empty();
}

} // namespace

bool decode(const unsigned char *data, size_t size, model_mesh::Texture &out) {
    if (data == nullptr || size == 0) return false;
    int w = 0;
    int h = 0;
    int src = 0;
    // Forced to four channels so the sampler of both backends reads one layout
    stbi_uc *pixels = stbi_load_from_memory(data, static_cast<int>(size), &w, &h, &src, 4);
    if (pixels == nullptr) return false;
    if (w <= 0 || h <= 0 || w > kMaxSide || h > kMaxSide) {
        stbi_image_free(pixels);
        return false;
    }
    out.width = w;
    out.height = h;
    out.rgba.assign(pixels, pixels + static_cast<size_t>(w) * static_cast<size_t>(h) * 4);
    stbi_image_free(pixels);
    return true;
}

bool decodeDataUri(const std::string &uri, model_mesh::Texture &out) {
    if (uri.rfind("data:", 0) != 0) return false;
    const size_t comma = uri.find(',');
    if (comma == std::string::npos) return false;
    // Only the base64 form carries bytes inline, a percent encoded body stays unsupported
    if (uri.rfind(";base64", comma) == std::string::npos) return false;
    std::vector<unsigned char> raw;
    if (!base64Decode(uri.substr(comma + 1), raw)) return false;
    return decode(raw.data(), raw.size(), out);
}

} // namespace model_tex