#!/usr/bin/env python3
# Project:    Baicodex
# Author:     by 沐白/Baix
# License:    AGPL-3.0 (GNU Affero General Public License v3.0)
# Date:       2026-12-30
# Repository: https://github.com/mubai0122/Baicodex
# Website:    https://agent.ai.baiccb.cn/
#
# This program is free software: you can redistribute it and/or modify
# it under the terms of the GNU Affero General Public License as published
# by the Free Software Foundation, either version 3 of the License, or
# (at your option) any later version.
#
# Compiles the GLSL sources of the Vulkan preview pipeline and rewrites the header the backend
# includes. Run it from the repository root after any shader change:
#   python3 tools/_vksh/gen_vk_shaders.py
# It shells out to glslangValidator, so the tool has to be on PATH.

import os
import struct
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
OUT_HEADER = os.path.join(ROOT, "app/src/main/cpp/core/feature/model/vk_shaders.h")

# Source file, generated array name, order matters only for readability
SHADERS = [
    ("mesh.vert", "kMeshVert"),
    ("mesh.frag", "kMeshFrag"),
    ("wire.vert", "kWireVert"),
    ("wire.frag", "kWireFrag"),
    ("help.vert", "kHelpVert"),
    ("help.frag", "kHelpFrag"),
]

HEADER = """/*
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

// SPIR-V modules of the Vulkan preview pipeline, generated from the GLSL sources in
// tools/_vksh with glslangValidator -V --target-env vulkan1.0. Do not edit by hand, a
// shader change has to be recompiled and regenerated.

#pragma once

#include <cstdint>

namespace model_vk_shaders {
"""


def compileOne(name: str) -> str:
    """Compiles one GLSL source and returns the path of the emitted spv file."""
    src = os.path.join(HERE, name)
    out = src + ".spv"
    res = subprocess.run(
        ["glslangValidator", "-V", "--target-env", "vulkan1.0", "-o", out, src],
        capture_output=True,
        text=True,
    )
    if res.returncode != 0:
        sys.stderr.write(res.stdout)
        sys.stderr.write(res.stderr)
        raise SystemExit("glslangValidator failed on " + name)
    return out


def words(spv: str):
    """Reads the spv file as little endian 32 bit words."""
    with open(spv, "rb") as f:
        raw = f.read()
    if len(raw) % 4 != 0:
        raise SystemExit("spv size is not a word multiple: " + spv)
    return list(struct.unpack("<%dI" % (len(raw) // 4), raw))


def emitArray(name: str, source: str, data) -> str:
    """Renders one array in the layout the header uses, seven words per line."""
    lines = ["// " + source, "inline const uint32_t %s[] = {" % name]
    for i in range(0, len(data), 7):
        chunk = data[i : i + 7]
        lines.append("    " + ", ".join("0x%08xu" % w for w in chunk) + ",")
    lines.append("};")
    return "\n".join(lines) + "\n"


def main() -> None:
    parts = [HEADER]
    for source, name in SHADERS:
        spv = compileOne(source)
        parts.append(emitArray(name, source + ".spv", words(spv)))
    parts.append("} // namespace model_vk_shaders\n")
    with open(OUT_HEADER, "w", encoding="utf-8") as f:
        f.write("\n".join(parts))
    print("wrote", OUT_HEADER)


if __name__ == "__main__":
    main()
