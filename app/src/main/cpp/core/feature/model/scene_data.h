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
#include <atomic>
#include <cmath>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <string>
#include <vector>

#include "core/feature/model/mesh_io.h"

// Backend agnostic part of the model previewer: the interleaved upload buffers, the helper
// geometry of the drawer switches and the orbit camera. Both the GLES pipelines of gl_scene.cpp
// and the Vulkan pipeline of vk_scene.cpp consume the same arrays, so a model renders with the
// same framing, explode direction and clip plane on every tier.

namespace model_scene {

// Floats per vertex of the upload buffer: position, normal, colour, explode direction, texture
// coordinate. The texture coordinate sits last so the byte offsets of the earlier attributes stay
// the same for both backends.
constexpr int kVertFloats = 14;
// Byte offset of the texture coordinate inside one uploaded vertex
constexpr int kVertUvOffset = 12;
// Floats per helper vertex: position and rgba
constexpr int kHelpFloats = 7;
// Grid divisions the drawer settings allow, an even count keeps the centre line on the origin
constexpr int kGridMin = 4;
constexpr int kGridMax = 40;
// Rounds a requested division count into the allowed even range
inline int normGridDiv(int v) {
    if (v < kGridMin) v = kGridMin;
    if (v > kGridMax) v = kGridMax;
    return (v / 2) * 2;
}

// Column major 4x4 mat4 helpers, the same layout GL expects
inline void matIdentity(float *m) {
    std::memset(m, 0, sizeof(float) * 16);
    m[0] = m[5] = m[10] = m[15] = 1.f;
}

// Right handed perspective projection, fovy in radians
inline void matPerspective(float *m, float fovy, float aspect, float nearZ, float farZ) {
    std::memset(m, 0, sizeof(float) * 16);
    const float f = 1.f / std::tan(fovy * 0.5f);
    m[0] = f / aspect;
    m[5] = f;
    m[10] = (farZ + nearZ) / (nearZ - farZ);
    m[11] = -1.f;
    m[14] = (2.f * farZ * nearZ) / (nearZ - farZ);
}

// Orthographic projection, the 2d view of the drawer
inline void matOrtho(float *m, float l, float r, float b, float t, float nearZ, float farZ) {
    std::memset(m, 0, sizeof(float) * 16);
    m[0] = 2.f / (r - l);
    m[5] = 2.f / (t - b);
    m[10] = -2.f / (farZ - nearZ);
    m[12] = -(r + l) / (r - l);
    m[13] = -(t + b) / (t - b);
    m[14] = -(farZ + nearZ) / (farZ - nearZ);
    m[15] = 1.f;
}

// Right handed look at view matrix
inline void matLookAt(float *m, const float eye[3], const float target[3], const float up[3]) {
    float f[3] = {target[0] - eye[0], target[1] - eye[1], target[2] - eye[2]};
    const float fl = std::sqrt(f[0] * f[0] + f[1] * f[1] + f[2] * f[2]);
    if (fl < 1.0e-9f) {
        matIdentity(m);
        return;
    }
    f[0] /= fl;
    f[1] /= fl;
    f[2] /= fl;
    float s[3] = {f[1] * up[2] - f[2] * up[1], f[2] * up[0] - f[0] * up[2], f[0] * up[1] - f[1] * up[0]};
    const float sl = std::sqrt(s[0] * s[0] + s[1] * s[1] + s[2] * s[2]);
    if (sl < 1.0e-9f) {
        matIdentity(m);
        return;
    }
    s[0] /= sl;
    s[1] /= sl;
    s[2] /= sl;
    const float u[3] = {s[1] * f[2] - s[2] * f[1], s[2] * f[0] - s[0] * f[2], s[0] * f[1] - s[1] * f[0]};
    m[0] = s[0];
    m[4] = s[1];
    m[8] = s[2];
    m[1] = u[0];
    m[5] = u[1];
    m[9] = u[2];
    m[2] = -f[0];
    m[6] = -f[1];
    m[10] = -f[2];
    m[12] = -(s[0] * eye[0] + s[1] * eye[1] + s[2] * eye[2]);
    m[13] = -(u[0] * eye[0] + u[1] * eye[1] + u[2] * eye[2]);
    m[14] = f[0] * eye[0] + f[1] * eye[1] + f[2] * eye[2];
    m[15] = 1.f;
}

// out = a * b, both column major
inline void matMul(float *out, const float *a, const float *b) {
    float r[16];
    for (int c = 0; c < 4; c++) {
        for (int row = 0; row < 4; row++) {
            float sum = 0.f;
            for (int k = 0; k < 4; k++) sum += a[k * 4 + row] * b[c * 4 + k];
            r[c * 4 + row] = sum;
        }
    }
    std::memcpy(out, r, sizeof(r));
}

// Inverse of a column major affine 4x4 matrix, false when the matrix is singular
inline bool matInverse(const float *m, float *out) {
    const float a00 = m[0], a01 = m[1], a02 = m[2], a03 = m[3];
    const float a10 = m[4], a11 = m[5], a12 = m[6], a13 = m[7];
    const float a20 = m[8], a21 = m[9], a22 = m[10], a23 = m[11];
    const float a30 = m[12], a31 = m[13], a32 = m[14], a33 = m[15];
    const float b00 = a00 * a11 - a01 * a10;
    const float b01 = a00 * a12 - a02 * a10;
    const float b02 = a00 * a13 - a03 * a10;
    const float b03 = a01 * a12 - a02 * a11;
    const float b04 = a01 * a13 - a03 * a11;
    const float b05 = a02 * a13 - a03 * a12;
    const float b06 = a20 * a31 - a21 * a30;
    const float b07 = a20 * a32 - a22 * a30;
    const float b08 = a20 * a33 - a23 * a30;
    const float b09 = a21 * a32 - a22 * a31;
    const float b10 = a21 * a33 - a23 * a31;
    const float b11 = a22 * a33 - a23 * a32;
    const float det = b00 * b11 - b01 * b10 + b02 * b09 + b03 * b08 - b04 * b07 + b05 * b06;
    if (det > -1.0e-12f && det < 1.0e-12f) {
        matIdentity(out);
        return false;
    }
    const float k = 1.f / det;
    out[0] = (a11 * b11 - a12 * b10 + a13 * b09) * k;
    out[1] = (-a01 * b11 + a02 * b10 - a03 * b09) * k;
    out[2] = (a31 * b05 - a32 * b04 + a33 * b03) * k;
    out[3] = (-a21 * b05 + a22 * b04 - a23 * b03) * k;
    out[4] = (-a10 * b11 + a12 * b08 - a13 * b07) * k;
    out[5] = (a00 * b11 - a02 * b08 + a03 * b07) * k;
    out[6] = (-a30 * b05 + a32 * b02 - a33 * b01) * k;
    out[7] = (a20 * b05 - a22 * b02 + a23 * b01) * k;
    out[8] = (a10 * b10 - a11 * b08 + a13 * b06) * k;
    out[9] = (-a00 * b10 + a01 * b08 - a03 * b06) * k;
    out[10] = (a30 * b04 - a31 * b02 + a33 * b00) * k;
    out[11] = (-a20 * b04 + a21 * b02 - a23 * b00) * k;
    out[12] = (-a10 * b09 + a11 * b07 - a12 * b06) * k;
    out[13] = (a00 * b09 - a01 * b07 + a02 * b06) * k;
    out[14] = (-a30 * b03 + a31 * b01 - a32 * b00) * k;
    out[15] = (a20 * b03 - a21 * b01 + a22 * b00) * k;
    return true;
}

// Playback scratch of the glTF clip the previewer runs. Everything here belongs to the render
// thread, the requested playback state the UI thread writes lives in View so one mutex covers it.
struct Anim {
    // True when the model ships at least one usable clip
    bool available = false;
    // Set when the playhead moved and the node matrices have to be resampled
    bool dirty = true;
    float duration = 0.f;
    // Playhead in seconds and the effective playback state, both read by the host poll
    std::atomic<float> time{0.f};
    std::atomic<bool> playing{false};
    // Inverse rest world matrix of every node, written once when the model is built
    std::vector<float> invRest;
    // Delta matrix of every node, world at the playhead times its inverse rest matrix
    std::vector<float> delta;
    // Animated copy of the interleaved upload buffer, the rest buffer stays untouched
    std::vector<float> verts;
    // Reusable per frame scratch of the hierarchy walk, sized once when the model is built
    std::vector<float> trsScratch;
    std::vector<float> worldScratch;
    std::vector<char> doneScratch;
    std::vector<int> stackScratch;
};

// Upload buffers plus the framing of one decoded model, written once on open
struct Data {
    model_mesh::Mesh mesh;
    // Playback state of the first animation clip of the model
    Anim anim;
    int fov = 42;
    int distPct = 135;
    float centre[3] = {0.f, 0.f, 0.f};
    float radius = 1.f;
    // Longest of the two horizontal extents, the explode offset is relative to it
    float span = 1.f;
    // Divisions of the ground grid, resolved from the stored settings at open time
    int gridDiv = 10;
    // Range of each helper group inside helpers, in vertices
    int gridFirst = 0;
    int gridCount = 0;
    int axesFirst = 0;
    int axesCount = 0;
    int planeFirst = 0;
    int planeCount = 0;
    std::vector<float> verts;
    std::vector<uint32_t> tris;
    std::vector<uint32_t> edges;
    std::vector<float> helpers;
};

// Pushes one RGBA vertex into the helper buffer
inline void pushHelp(std::vector<float> &v, const float p[3], float r, float g, float b, float a) {
    v.push_back(p[0]);
    v.push_back(p[1]);
    v.push_back(p[2]);
    v.push_back(r);
    v.push_back(g);
    v.push_back(b);
    v.push_back(a);
}

// Pushes one line of the helper buffer
inline void pushLine(std::vector<float> &v, const float a[3], const float b[3], float r, float g,
                     float bl, float al) {
    pushHelp(v, a, r, g, bl, al);
    pushHelp(v, b, r, g, bl, al);
}

// Builds the display helper geometry out of the stored bounds: the ground grid, the axes and the
// reference plane. Kept apart from build so the drawer can change the grid divisions at runtime
// without re-uploading the mesh, the bounds and the explode directions stay untouched.
inline void buildHelpers(Data &d) {
    const float c[3] = {d.centre[0], d.centre[1], d.centre[2]};
    const float y = d.mesh.min[1];
    const float half = d.span * 0.5f;
    d.helpers.clear();
    d.gridFirst = 0;
    // Lines follow the requested division count, an even count puts one line exactly on the model
    // centre, which is the origin of both axes
    const int div = normGridDiv(d.gridDiv);
    d.gridDiv = div;
    const float step = (half * 2.f) / static_cast<float>(div);
    for (int i = 0; i <= div; i++) {
        const float t = -half + step * static_cast<float>(i);
        const float a[3] = {c[0] + t, y, c[2] - half};
        const float b[3] = {c[0] + t, y, c[2] + half};
        pushLine(d.helpers, a, b, 0.27f, 0.34f, 0.48f, 1.f);
        const float d0[3] = {c[0] - half, y, c[2] + t};
        const float d1[3] = {c[0] + half, y, c[2] + t};
        pushLine(d.helpers, d0, d1, 0.27f, 0.34f, 0.48f, 1.f);
    }
    d.gridCount = static_cast<int>(d.helpers.size() / kHelpFloats) - d.gridFirst;

    d.axesFirst = static_cast<int>(d.helpers.size() / kHelpFloats);
    const float axisLen = d.span * 0.2f;
    const float origin[3] = {c[0], c[1], c[2]};
    const float ax[3] = {c[0] + axisLen, c[1], c[2]};
    const float ay[3] = {c[0], c[1] + axisLen, c[2]};
    const float az[3] = {c[0], c[1], c[2] + axisLen};
    pushLine(d.helpers, origin, ax, 0.92f, 0.30f, 0.34f, 1.f);
    pushLine(d.helpers, origin, ay, 0.36f, 0.80f, 0.42f, 1.f);
    pushLine(d.helpers, origin, az, 0.34f, 0.56f, 0.95f, 1.f);
    d.axesCount = static_cast<int>(d.helpers.size() / kHelpFloats) - d.axesFirst;

    d.planeFirst = static_cast<int>(d.helpers.size() / kHelpFloats);
    const float ph = d.span * 0.6f;
    const float py = y - d.span * 0.001f;
    const float q0[3] = {c[0] - ph, py, c[2] - ph};
    const float q1[3] = {c[0] + ph, py, c[2] - ph};
    const float q2[3] = {c[0] + ph, py, c[2] + ph};
    const float q3[3] = {c[0] - ph, py, c[2] + ph};
    pushHelp(d.helpers, q0, 1.f, 1.f, 1.f, 0.12f);
    pushHelp(d.helpers, q1, 1.f, 1.f, 1.f, 0.12f);
    pushHelp(d.helpers, q2, 1.f, 1.f, 1.f, 0.12f);
    pushHelp(d.helpers, q0, 1.f, 1.f, 1.f, 0.12f);
    pushHelp(d.helpers, q2, 1.f, 1.f, 1.f, 0.12f);
    pushHelp(d.helpers, q3, 1.f, 1.f, 1.f, 0.12f);
    d.planeCount = static_cast<int>(d.helpers.size() / kHelpFloats) - d.planeFirst;
}

// Builds the interleaved vertex buffer, the index buffers and the helper geometry
inline void build(Data &d, int fov, int distPct) {
    d.fov = fov < 20 ? 20 : (fov > 90 ? 90 : fov);
    d.distPct = distPct < 80 ? 80 : (distPct > 200 ? 200 : distPct);
    float c[3];
    d.mesh.center(c);
    d.centre[0] = c[0];
    d.centre[1] = c[1];
    d.centre[2] = c[2];
    d.radius = d.mesh.radius();
    const float dx = d.mesh.max[0] - d.mesh.min[0];
    const float dz = d.mesh.max[2] - d.mesh.min[2];
    d.span = dx > dz ? dx : dz;
    if (!(d.span > 1.0e-6f)) d.span = d.radius;
    const size_t nv = d.mesh.verts.size();
    d.verts.clear();
    d.verts.reserve(nv * kVertFloats);
    // A vertex belongs to exactly one part, its explode direction is the offset of that part
    std::vector<float> dirs(nv * 3, 0.f);
    for (const model_mesh::Part &p : d.mesh.parts) {
        float dir[3] = {p.cx - c[0], p.cy - c[1], p.cz - c[2]};
        const float len = std::sqrt(dir[0] * dir[0] + dir[1] * dir[1] + dir[2] * dir[2]);
        if (len > 1.0e-6f) {
            dir[0] /= len;
            dir[1] /= len;
            dir[2] /= len;
        } else {
            dir[0] = dir[1] = dir[2] = 0.f;
        }
        for (uint32_t i = p.first; i < p.first + p.count && i < d.mesh.idx.size(); i++) {
            const uint32_t vi = d.mesh.idx[i];
            if (vi >= nv) continue;
            dirs[vi * 3] = dir[0];
            dirs[vi * 3 + 1] = dir[1];
            dirs[vi * 3 + 2] = dir[2];
        }
    }
    for (size_t i = 0; i < nv; i++) {
        const model_mesh::Vertex &v = d.mesh.verts[i];
        d.verts.push_back(v.px);
        d.verts.push_back(v.py);
        d.verts.push_back(v.pz);
        d.verts.push_back(v.nx);
        d.verts.push_back(v.ny);
        d.verts.push_back(v.nz);
        d.verts.push_back(v.r);
        d.verts.push_back(v.g);
        d.verts.push_back(v.b);
        d.verts.push_back(dirs[i * 3]);
        d.verts.push_back(dirs[i * 3 + 1]);
        d.verts.push_back(dirs[i * 3 + 2]);
        d.verts.push_back(v.u);
        d.verts.push_back(v.v);
    }
    d.tris = d.mesh.idx;
    // The wire overlay draws every triangle edge, a line list is the one form both tiers share
    d.edges.clear();
    d.edges.reserve(d.tris.size() * 2);
    for (size_t i = 0; i + 2 < d.tris.size(); i += 3) {
        d.edges.push_back(d.tris[i]);
        d.edges.push_back(d.tris[i + 1]);
        d.edges.push_back(d.tris[i + 1]);
        d.edges.push_back(d.tris[i + 2]);
        d.edges.push_back(d.tris[i + 2]);
        d.edges.push_back(d.tris[i]);
    }
    // Helpers depend on the bounds above only, so the drawer can rebuild them on their own
    buildHelpers(d);
    // The animation scratch is sized once here, the render thread only overwrites its contents
    const size_t nodes = d.mesh.nodes.size();
    d.anim.available = !d.mesh.clips.empty() && nodes > 0;
    d.anim.duration = d.anim.available ? d.mesh.clips[0].duration : 0.f;
    d.anim.invRest.assign(nodes * 16, 0.f);
    d.anim.delta.assign(nodes * 16, 0.f);
    d.anim.trsScratch.assign(nodes * 10, 0.f);
    d.anim.worldScratch.assign(nodes * 16, 0.f);
    d.anim.doneScratch.assign(nodes, 0);
    d.anim.stackScratch.reserve(nodes);
    for (size_t i = 0; i < nodes; i++) {
        matInverse(&d.mesh.nodes[i].rest[0], &d.anim.invRest[i * 16]);
        matIdentity(&d.anim.delta[i * 16]);
    }
    d.anim.time.store(0.f);
    d.anim.playing.store(false);
    d.anim.dirty = true;
}

// Composes one local node matrix out of its translation, rotation quaternion and scale
inline void trsMatrix(const float *trs, float *out) {
    const float x = trs[3], y = trs[4], z = trs[5], w = trs[6];
    const float sx = trs[7], sy = trs[8], sz = trs[9];
    const float xx = x * x, yy = y * y, zz = z * z;
    const float xy = x * y, xz = x * z, yz = y * z;
    const float wx = w * x, wy = w * y, wz = w * z;
    out[0] = (1.f - 2.f * (yy + zz)) * sx;
    out[1] = (2.f * (xy + wz)) * sx;
    out[2] = (2.f * (xz - wy)) * sx;
    out[3] = 0.f;
    out[4] = (2.f * (xy - wz)) * sy;
    out[5] = (1.f - 2.f * (xx + zz)) * sy;
    out[6] = (2.f * (yz + wx)) * sy;
    out[7] = 0.f;
    out[8] = (2.f * (xz + wy)) * sz;
    out[9] = (2.f * (yz - wx)) * sz;
    out[10] = (1.f - 2.f * (xx + yy)) * sz;
    out[11] = 0.f;
    out[12] = trs[0];
    out[13] = trs[1];
    out[14] = trs[2];
    out[15] = 1.f;
}

// Samples one animation track at time t into comps floats, an out of range time clamps to the
// first or the last key. A step key keeps the value of the key before t, the others lerp.
inline void sampleChannel(const model_mesh::AnimChannel &ch, float t, float *out, int comps) {
    const size_t n = ch.times.size();
    if (n == 0 || ch.values.size() < n * static_cast<size_t>(comps)) return;
    if (t <= ch.times[0]) {
        for (int k = 0; k < comps; k++) out[k] = ch.values[k];
        return;
    }
    if (t >= ch.times[n - 1]) {
        for (int k = 0; k < comps; k++) out[k] = ch.values[(n - 1) * comps + k];
        return;
    }
    // Keys are ascending, the first one that is past t closes the segment
    size_t hi = 1;
    while (hi < n - 1 && ch.times[hi] < t) hi++;
    const size_t lo = hi - 1;
    const float t0 = ch.times[lo];
    const float t1 = ch.times[hi];
    const float span = t1 - t0;
    const float f = span > 1.0e-6f ? (t - t0) / span : 0.f;
    const float *a = &ch.values[lo * comps];
    const float *b = &ch.values[hi * comps];
    if (ch.interp == model_mesh::kAnimStep || ch.interp == model_mesh::kAnimSpline) {
        // A step key holds until the next key, a spline key keeps its own sampled value
        const float k = ch.interp == model_mesh::kAnimStep ? 0.f : f;
        for (int i = 0; i < comps; i++) out[i] = a[i] + (b[i] - a[i]) * k;
        return;
    }
    for (int i = 0; i < comps; i++) out[i] = a[i] + (b[i] - a[i]) * f;
    if (comps == 4) {
        // A quaternion interpolation runs the short way round the sphere
        float dot = 0.f;
        for (int i = 0; i < 4; i++) dot += out[i] * out[i];
        const float len = std::sqrt(dot);
        if (len > 1.0e-9f) {
            for (int i = 0; i < 4; i++) out[i] /= len;
        }
    }
}

// Applies one affine delta matrix to the position and normal of an interleaved vertex
inline void applyDelta(float *v, const float *m) {
    const float px = v[0], py = v[1], pz = v[2];
    v[0] = m[0] * px + m[4] * py + m[8] * pz + m[12];
    v[1] = m[1] * px + m[5] * py + m[9] * pz + m[13];
    v[2] = m[2] * px + m[6] * py + m[10] * pz + m[14];
    const float nx = v[3], ny = v[4], nz = v[5];
    float ox = m[0] * nx + m[4] * ny + m[8] * nz;
    float oy = m[1] * nx + m[5] * ny + m[9] * nz;
    float oz = m[2] * nx + m[6] * ny + m[10] * nz;
    const float len = std::sqrt(ox * ox + oy * oy + oz * oz);
    if (len > 1.0e-9f) {
        ox /= len;
        oy /= len;
        oz /= len;
    } else {
        ox = 0.f;
        oy = 1.f;
        oz = 0.f;
    }
    v[3] = ox;
    v[4] = oy;
    v[5] = oz;
}

// Evalutes the first clip at time t into the delta matrices and refreshes the animated vertex
// buffer. Runs on the render thread only, the rest buffers of Data stay untouched so the same
// scratch is reused for every frame instead of reallocating.
inline void evalAnim(Data &d, float t) {
    Anim &a = d.anim;
    const size_t n = d.mesh.nodes.size();
    if (!a.available || n == 0 || a.delta.size() != n * 16) return;
    // The scratch buffers are sized once by build, this pass only overwrites their contents
    std::vector<float> &local = a.trsScratch;
    std::vector<float> &world = a.worldScratch;
    std::vector<char> &done = a.doneScratch;
    std::vector<int> &stack = a.stackScratch;
    if (local.size() != n * 10 || world.size() != n * 16 || done.size() != n) return;
    for (size_t i = 0; i < n; i++) {
        for (int k = 0; k < 10; k++) local[i * 10 + k] = d.mesh.nodes[i].trs[k];
        done[i] = 0;
    }
    const model_mesh::AnimClip &clip = d.mesh.clips[0];
    for (const model_mesh::AnimChannel &ch : clip.channels) {
        if (ch.node < 0 || static_cast<size_t>(ch.node) >= n) continue;
        float *trs = &local[static_cast<size_t>(ch.node) * 10];
        if (ch.path == model_mesh::kAnimTranslation) sampleChannel(ch, t, trs, 3);
        else if (ch.path == model_mesh::kAnimRotation) sampleChannel(ch, t, trs + 3, 4);
        else if (ch.path == model_mesh::kAnimScale) sampleChannel(ch, t, trs + 7, 3);
    }
    // The hierarchy is walked with a memo so a node listed before its parent still resolves
    for (size_t i = 0; i < n; i++) {
        if (done[i]) continue;
        stack.clear();
        size_t cur = i;
        // Climbing the parent chain ends at a root or at an already resolved ancestor
        while (cur < n && !done[cur]) {
            stack.push_back(static_cast<int>(cur));
            const int parent = d.mesh.nodes[cur].parent;
            if (parent < 0 || static_cast<size_t>(parent) >= n) break;
            cur = static_cast<size_t>(parent);
        }
        // The stack is walked back down so a parent is always composed before its children
        for (size_t k = stack.size(); k-- > 0;) {
            const int index = stack[k];
            float m[16];
            trsMatrix(&local[static_cast<size_t>(index) * 10], m);
            const int parent = d.mesh.nodes[static_cast<size_t>(index)].parent;
            if (parent >= 0 && static_cast<size_t>(parent) < n && done[static_cast<size_t>(parent)]) {
                matMul(&world[static_cast<size_t>(index) * 16],
                       &world[static_cast<size_t>(parent) * 16], m);
            } else {
                std::memcpy(&world[static_cast<size_t>(index) * 16], m, sizeof(m));
            }
            done[static_cast<size_t>(index)] = 1;
        }
    }
    for (size_t i = 0; i < n; i++) {
        matMul(&a.delta[i * 16], &world[i * 16], &a.invRest[i * 16]);
    }
    // The animated buffer starts as an exact copy of the rest pose, unused parts stay static
    a.verts = d.verts;
    for (const model_mesh::Part &part : d.mesh.parts) {
        if (part.node < 0 || static_cast<size_t>(part.node) >= n) continue;
        const float *m = &a.delta[static_cast<size_t>(part.node) * 16];
        for (uint32_t i = part.vfirst; i < part.vfirst + part.vcount; i++) {
            const size_t base = static_cast<size_t>(i) * kVertFloats;
            if (base + kVertFloats > a.verts.size()) break;
            applyDelta(&a.verts[base], m);
        }
    }
}

// Advances the playhead by dt and samples the clip, called once per frame on the render thread.
// Returns true when the animated vertex buffer has to be re-uploaded, which is the case only while
// the clip plays or a seek moved the playhead.
inline bool stepAnim(Data &d, float dt, bool wantPlay, bool loop, float seek) {
    Anim &a = d.anim;
    if (!a.available || a.duration <= 0.f) {
        a.playing.store(false);
        return false;
    }
    float t = a.time.load();
    bool moved = false;
    bool play = wantPlay;
    // A negative seek means none is pending, the timeline drag lands here as a fraction
    if (seek >= 0.f) {
        t = seek * a.duration;
        if (t > a.duration) t = a.duration;
        if (t < 0.f) t = 0.f;
        moved = true;
    } else if (play) {
        if (t >= a.duration && !loop) {
            // A clip parked on its last frame stays still instead of resampling it every frame
            play = false;
        } else {
            t += dt;
            if (t > a.duration) {
                if (loop) {
                    // A looping clip wraps around, the modulo keeps the phase across the boundary
                    t = a.duration > 0.f ? std::fmod(t, a.duration) : 0.f;
                } else {
                    t = a.duration;
                    // A non looping clip stops on its last frame, the host sees playing go false
                    play = false;
                }
            }
            moved = true;
        }
    }
    a.playing.store(play);
    if (moved) {
        a.time.store(t);
        evalAnim(d, t);
    }
    return moved;
}

// Writes the playback snapshot the host timeline polls, the same field names the page reports
inline std::string animJson(const Data &d) {
    const size_t clips = d.mesh.clips.size();
    const std::string name = clips == 0 ? std::string() : d.mesh.clips[0].name;
    char buf[512];
    std::snprintf(buf, sizeof(buf),
                  "{\"clips\":%zu,\"name\":\"%s\",\"duration\":%.3f,\"time\":%.3f,"
                  "\"playing\":%s}",
                  clips, name.c_str(), static_cast<double>(d.anim.duration),
                  static_cast<double>(d.anim.time.load()),
                  d.anim.playing.load() ? "true" : "false");
    return std::string(buf);
}

// Camera snapshot of one frame, filled from the mutex protected state of the backend
struct View {
    float yaw = 0.62f;
    float pitch = 0.42f;
    float zoomFactor = 1.f;
    float explode = 0.f;
    float clipPos = 0.5f;
    bool clip = false;
    bool wire = false;
    bool grid = false;
    bool axes = false;
    bool plane = false;
    bool flat = false;
    int bgArgb = 0xFF10131A;
    // Grid divisions requested by the drawer, rebuilt into the helper buffer when it differs from
    // the divisions the buffer currently holds
    int gridDiv = 10;
    // Playback switch of the timeline, the render thread clears it when a non looping clip ends
    bool animPlay = false;
    bool animLoop = true;
    // Pending seek as a fraction of the clip, negative when there is none, consumed by one frame
    float animSeek = -1.f;
};

// Distance between the eye and the model centre for one camera state, the same value the orbit
// view matrix is built from so the host readout matches what is on screen
inline float camDist(const Data &d, const View &v) {
    const float fovy = static_cast<float>(d.fov) * 3.14159265f / 180.f;
    const float dist0 =
        (d.radius / std::sin(fovy * 0.5f)) * (static_cast<float>(d.distPct) / 100.f);
    return dist0 * v.zoomFactor;
}
// Right handed orbit view matrix around the model centre
inline void viewMatrix(const Data &d, const View &v, float view[16]) {
    const float dist = camDist(d, v);
    const float cp = std::cos(v.pitch);
    const float eye[3] = {d.centre[0] + dist * cp * std::sin(v.yaw),
                          d.centre[1] + dist * std::sin(v.pitch),
                          d.centre[2] + dist * cp * std::cos(v.yaw)};
    const float up[3] = {0.f, 1.f, 0.f};
    matLookAt(view, eye, d.centre, up);
}
// Camera snapshot the host compass and its frame rate panel read while the stage is live
inline std::string viewJson(const Data &d, const View &v, uint32_t frames) {
    char buf[256];
    std::snprintf(buf, sizeof(buf), "{\"yaw\":%.4f,\"pitch\":%.4f,\"dist\":%.4f,\"frames\":%u}",
                  static_cast<double>(v.yaw), static_cast<double>(v.pitch),
                  static_cast<double>(camDist(d, v)), frames);
    return std::string(buf);
}
// Mesh space x coordinate the clip plane sits at
inline float clipPlaneX(const Data &d, const View &v) {
    return d.mesh.min[0] + (d.mesh.max[0] - d.mesh.min[0]) * v.clipPos;
}

// GL clip space projection, z in [-1, 1]
inline void projGl(const Data &d, const View &v, float aspect, float proj[16]) {
    if (v.flat) {
        const float e = d.radius * 1.3f / (v.zoomFactor > 0.01f ? v.zoomFactor : 1.f);
        matOrtho(proj, -e * aspect, e * aspect, -e, e, -d.radius * 40.f, d.radius * 40.f);
    } else {
        const float fovy = static_cast<float>(d.fov) * 3.14159265f / 180.f;
        const float nearZ = d.radius / 200.f;
        matPerspective(proj, fovy, aspect, nearZ > 1.0e-4f ? nearZ : 1.0e-4f, d.radius * 200.f);
    }
}

// Vulkan clip space projection: depth in [0, 1] and the y axis flipped so a model is not upside
// down without a negative viewport height, which needs Vulkan 1.1
inline void projVk(const Data &d, const View &v, float aspect, float proj[16]) {
    std::memset(proj, 0, sizeof(float) * 16);
    if (v.flat) {
        const float e = d.radius * 1.3f / (v.zoomFactor > 0.01f ? v.zoomFactor : 1.f);
        const float l = -e * aspect;
        const float r = e * aspect;
        const float b = -e;
        const float t = e;
        const float nearZ = -d.radius * 40.f;
        const float farZ = d.radius * 40.f;
        proj[0] = 2.f / (r - l);
        proj[5] = -2.f / (t - b);
        proj[10] = 1.f / (nearZ - farZ);
        proj[12] = -(r + l) / (r - l);
        proj[13] = (t + b) / (t - b);
        proj[14] = nearZ / (nearZ - farZ);
        proj[15] = 1.f;
    } else {
        const float fovy = static_cast<float>(d.fov) * 3.14159265f / 180.f;
        float nearZ = d.radius / 200.f;
        if (nearZ < 1.0e-4f) nearZ = 1.0e-4f;
        const float farZ = d.radius * 200.f;
        const float f = 1.f / std::tan(fovy * 0.5f);
        proj[0] = f / aspect;
        proj[5] = -f;
        proj[10] = farZ / (nearZ - farZ);
        proj[11] = -1.f;
        proj[14] = farZ * nearZ / (nearZ - farZ);
    }
}

} // namespace model_scene