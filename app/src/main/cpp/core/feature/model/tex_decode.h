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
#include <vector>

#include "core/feature/model/mesh_io.h"

// Image decoder of the native model previewer. One compressed buffer in, one RGBA8 texture out,
// always four channels so both render backends can upload it without a format switch.
namespace model_tex {

// Largest side a decoded texture may have, a huge embedded image is rejected instead of eating
// the whole heap of a low end device
constexpr int kMaxSide = 4096;

// Decodes one png, jpeg or bmp buffer into RGBA8 with the first row at the top, false leaves the
// texture untouched and the caller keeps the flat primitive colour
bool decode(const unsigned char *data, size_t size, model_mesh::Texture &out);

// Decodes the bytes of a data uri, false when the payload is not base64 of a known image
bool decodeDataUri(const std::string &uri, model_mesh::Texture &out);

} // namespace model_tex
