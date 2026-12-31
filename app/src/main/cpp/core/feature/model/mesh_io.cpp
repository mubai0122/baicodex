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
#include "core/feature/model/mesh_io.h"

#include <cmath>
#include <cstdio>
#include <cstring>
#include <utility>

#include "core/feature/model/tex_decode.h"

// The gltf reader lives in one header, exactly one translation unit defines its implementation
#define CGLTF_IMPLEMENTATION
#include "cgltf.h"

namespace model_mesh {

namespace {

// Grey the stl reader falls back to, the format carries colour only in vendor extensions
constexpr float kStlR = 0.72f;
constexpr float kStlG = 0.74f;
constexpr float kStlB = 0.78f;
// Default gltf colour of a primitive without a material
constexpr float kGltfR = 0.82f;
constexpr float kGltfG = 0.85f;
constexpr float kGltfB = 0.90f;

// Texture state of one gltf file: the images already decoded, parallel to mesh.textures, so two
// primitives of the same image share one upload
struct TexCache {
    std::vector<const cgltf_image *> images;
};

// Forward declaration, the reader is defined below the gltf pass
bool readAll(const std::string &path, std::vector<unsigned char> &out);

// Decodes one gltf image into RGBA8, false keeps the primitive on its flat base colour
bool decodeImage(const cgltf_image *img, const std::string &dir, Texture &out) {
    if (img == nullptr) return false;
    // A glb embeds the bytes, an external gltf points at them with a uri
    if (img->buffer_view != nullptr) {
        const unsigned char *data = cgltf_buffer_view_data(img->buffer_view);
        if (data == nullptr) return false;
        return model_tex::decode(data, img->buffer_view->size, out);
    }
    if (img->uri == nullptr) return false;
    std::string uri(img->uri);
    if (uri.rfind("data:", 0) == 0) return model_tex::decodeDataUri(uri, out);
    // A relative path next to the gltf file, percent escapes are resolved in place
    cgltf_decode_uri(&uri[0]);
    const bool absolute = !uri.empty() && uri[0] == '/';
    const std::string full = absolute ? uri : dir + "/" + uri;
    std::vector<unsigned char> bytes;
    if (!readAll(full, bytes)) return false;
    return model_tex::decode(bytes.data(), bytes.size(), out);
}

// Index of the base colour texture of one primitive, -1 when the primitive has none or the image
// could not be decoded. Only TEXCOORD_0 is read, a texture transform stays unsupported.
int resolveTexture(TexCache &cache, std::vector<Texture> &textures, const cgltf_primitive &prim,
                   const std::string &dir) {
    const cgltf_material *mat = prim.material;
    if (mat == nullptr || !mat->has_pbr_metallic_roughness) return -1;
    const cgltf_texture_view &view = mat->pbr_metallic_roughness.base_color_texture;
    if (view.texture == nullptr) return -1;
    const cgltf_image *img = view.texture->image;
    if (img == nullptr) return -1;
    for (size_t i = 0; i < cache.images.size(); i++) {
        if (cache.images[i] == img) return static_cast<int>(i);
    }
    Texture tex;
    if (!decodeImage(img, dir, tex)) return -1;
    // The wrap mode comes from the sampler of the same texture view, an absent one repeats
    if (view.texture->sampler != nullptr) {
        const cgltf_sampler *sampler = view.texture->sampler;
        if (sampler->wrap_s != 0) tex.wrapS = static_cast<int>(sampler->wrap_s);
        if (sampler->wrap_t != 0) tex.wrapT = static_cast<int>(sampler->wrap_t);
    }
    cache.images.push_back(img);
    textures.push_back(std::move(tex));
    return static_cast<int>(textures.size() - 1);
}

// Splits a column major node matrix back into translation, rotation quaternion and scale, the
// animations address those three so a matrix node must be decomposed before a clip can drive it
void decomposeNode(const float *m, float t[3], float r[4], float s[3]) {
    t[0] = m[12];
    t[1] = m[13];
    t[2] = m[14];
    float sx = std::sqrt(m[0] * m[0] + m[1] * m[1] + m[2] * m[2]);
    const float sy = std::sqrt(m[4] * m[4] + m[5] * m[5] + m[6] * m[6]);
    float sz = std::sqrt(m[8] * m[8] + m[9] * m[9] + m[10] * m[10]);
    // A negative determinant means one axis is mirrored, the x scale carries that sign
    const float det = m[0] * (m[5] * m[10] - m[6] * m[9]) - m[4] * (m[1] * m[10] - m[2] * m[9]) +
                      m[8] * (m[1] * m[6] - m[2] * m[5]);
    if (det < 0.f) sx = -sx;
    s[0] = sx > 1.0e-9f || sx < -1.0e-9f ? sx : 1.f;
    s[1] = sy > 1.0e-9f ? sy : 1.f;
    s[2] = sz > 1.0e-9f || sz < -1.0e-9f ? sz : 1.f;
    // The rotation comes from the normalised upper 3x3, the scale cancels out of the trace
    const float m00 = m[0] / s[0], m10 = m[1] / s[0], m20 = m[2] / s[0];
    const float m01 = m[4] / s[1], m11 = m[5] / s[1], m21 = m[6] / s[1];
    const float m02 = m[8] / s[2], m12 = m[9] / s[2], m22 = m[10] / s[2];
    const float trace = m00 + m11 + m22;
    if (trace > 0.f) {
        const float k = 0.5f / std::sqrt(trace + 1.f);
        r[3] = 0.25f / k;
        r[0] = (m21 - m12) * k;
        r[1] = (m02 - m20) * k;
        r[2] = (m10 - m01) * k;
    } else if (m00 > m11 && m00 > m22) {
        const float k = 2.f * std::sqrt(1.f + m00 - m11 - m22);
        r[3] = (m21 - m12) / k;
        r[0] = 0.25f * k;
        r[1] = (m01 + m10) / k;
        r[2] = (m02 + m20) / k;
    } else if (m11 > m22) {
        const float k = 2.f * std::sqrt(1.f + m11 - m00 - m22);
        r[3] = (m02 - m20) / k;
        r[0] = (m01 + m10) / k;
        r[1] = 0.25f * k;
        r[2] = (m12 + m21) / k;
    } else {
        const float k = 2.f * std::sqrt(1.f + m22 - m00 - m11);
        r[3] = (m10 - m01) / k;
        r[0] = (m02 + m20) / k;
        r[1] = (m12 + m21) / k;
        r[2] = 0.25f * k;
    }
    // A node matrix may carry a shear, the normalised quaternion keeps the rotation meaningful
    const float len = std::sqrt(r[0] * r[0] + r[1] * r[1] + r[2] * r[2] + r[3] * r[3]);
    if (len > 1.0e-9f) {
        for (int k = 0; k < 4; k++) r[k] /= len;
    } else {
        r[0] = 0.f;
        r[1] = 0.f;
        r[2] = 0.f;
        r[3] = 1.f;
    }
}

// Reads one animated track of a node, false when the accessors are unusable. Cubic spline keys
// carry three values per key, the pass keeps the middle one and drops the tangents so a spline
// clip still plays with a linear interpolation.
bool readChannel(const cgltf_animation_channel &src, int node, AnimChannel &out) {
    if (src.sampler == nullptr || src.sampler->input == nullptr || src.sampler->output == nullptr) {
        return false;
    }
    const cgltf_accessor *in = src.sampler->input;
    const cgltf_accessor *val = src.sampler->output;
    // Only the three transform paths are sampled, morph weights and invalid targets are dropped
    if (src.target_path != cgltf_animation_path_type_translation &&
        src.target_path != cgltf_animation_path_type_rotation &&
        src.target_path != cgltf_animation_path_type_scale) {
        return false;
    }
    const int comps = src.target_path == cgltf_animation_path_type_rotation ? 4 : 3;
    const bool spline = src.sampler->interpolation == cgltf_interpolation_type_cubic_spline;
    // A spline key is three accessor elements, the in tangent, the value and the out tangent
    const size_t stride = spline ? 3 : 1;
    if (in->count == 0 || val->count < static_cast<cgltf_size>(in->count * stride)) return false;
    out.node = node;
    out.path = src.target_path == cgltf_animation_path_type_rotation
                   ? kAnimRotation
                   : (src.target_path == cgltf_animation_path_type_scale ? kAnimScale
                                                                         : kAnimTranslation);
    out.interp = src.sampler->interpolation == cgltf_interpolation_type_step
                     ? kAnimStep
                     : (spline ? kAnimSpline : kAnimLinear);
    out.times.resize(static_cast<size_t>(in->count));
    out.values.resize(static_cast<size_t>(in->count) * static_cast<size_t>(comps));
    for (cgltf_size i = 0; i < in->count; i++) {
        float t = 0.f;
        if (!cgltf_accessor_read_float(in, i, &t, 1)) return false;
        out.times[i] = t;
        // A spline key stores the in tangent, the value and the out tangent, the value is the middle
        const size_t base = spline ? static_cast<size_t>(i) * 3 + 1 : static_cast<size_t>(i);
        if (!cgltf_accessor_read_float(val, base, &out.values[static_cast<size_t>(i) * comps],
                                       static_cast<cgltf_size>(comps)))
            return false;
    }
    return true;
}

// Reads every clip of the file, the previewer plays the first one and reports the whole count
void readClips(const cgltf_data *data, const std::vector<int> &nodeIndex, Mesh &mesh) {
    for (cgltf_size i = 0; i < data->animations_count; i++) {
        const cgltf_animation &src = data->animations[i];
        AnimClip clip;
        clip.name = src.name == nullptr ? "" : src.name;
        for (cgltf_size j = 0; j < src.channels_count; j++) {
            const cgltf_animation_channel &ch = src.channels[j];
            if (ch.target_node == nullptr) continue;
            const size_t index = static_cast<size_t>(ch.target_node - data->nodes);
            if (index >= nodeIndex.size() || nodeIndex[index] < 0) continue;
            AnimChannel out;
            if (!readChannel(ch, nodeIndex[index], out)) continue;
            if (!out.times.empty() && out.times.back() > clip.duration) clip.duration = out.times.back();
            clip.channels.push_back(std::move(out));
        }
        // A clip with no usable channel would drive an empty timeline, it is dropped instead
        if (!clip.channels.empty()) mesh.clips.push_back(std::move(clip));
    }
}

// Flattens the glTF node hierarchy into Mesh::nodes, the local rest transform of each node is
// read from its translation, rotation and scale or decomposed from its matrix
void readNodes(const cgltf_data *data, Mesh &mesh, std::vector<int> &nodeIndex) {
    nodeIndex.assign(data->nodes_count, -1);
    for (cgltf_size i = 0; i < data->nodes_count; i++) {
        const cgltf_node &src = data->nodes[i];
        Node node;
        node.parent = src.parent == nullptr
                          ? -1
                          : static_cast<int>(src.parent - data->nodes);
        float t[3] = {0.f, 0.f, 0.f};
        float r[4] = {0.f, 0.f, 0.f, 1.f};
        float s[3] = {1.f, 1.f, 1.f};
        if (src.has_matrix) {
            // A node with a matrix has no trs fields, the pass decomposes it back into the three
            decomposeNode(src.matrix, t, r, s);
        } else {
            for (int k = 0; k < 3; k++) {
                t[k] = src.translation[k];
                s[k] = src.scale[k];
            }
            for (int k = 0; k < 4; k++) r[k] = src.rotation[k];
        }
        for (int k = 0; k < 3; k++) node.trs[k] = t[k];
        for (int k = 0; k < 4; k++) node.trs[3 + k] = r[k];
        for (int k = 0; k < 3; k++) node.trs[7 + k] = s[k];
        cgltf_node_transform_world(&src, node.rest);
        nodeIndex[i] = static_cast<int>(mesh.nodes.size());
        mesh.nodes.push_back(node);
    }
}

// Directory of one model file, the base of every relative image uri
std::string dirOf(const std::string &path) {
    const size_t slash = path.find_last_of('/');
    return slash == std::string::npos ? std::string(".") : path.substr(0, slash);
}

// Normalises a vector in place, a zero vector becomes +Y so shading never turns NaN
void normalize(float v[3]) {
    const float len = std::sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
    if (!(len > 1.0e-9f)) {
        v[0] = 0.f;
        v[1] = 1.f;
        v[2] = 0.f;
        return;
    }
    v[0] /= len;
    v[1] /= len;
    v[2] /= len;
}

// Transforms a point by a column major 4x4 matrix, the layout cgltf hands out
void pointMul(const float *m, const float p[3], float out[3]) {
    out[0] = m[0] * p[0] + m[4] * p[1] + m[8] * p[2] + m[12];
    out[1] = m[1] * p[0] + m[5] * p[1] + m[9] * p[2] + m[13];
    out[2] = m[2] * p[0] + m[6] * p[1] + m[10] * p[2] + m[14];
}

// Transforms a direction by the upper 3x3 of the same matrix, normals are renormalised after
void dirMul(const float *m, const float n[3], float out[3]) {
    out[0] = m[0] * n[0] + m[4] * n[1] + m[8] * n[2];
    out[1] = m[1] * n[0] + m[5] * n[1] + m[9] * n[2];
    out[2] = m[2] * n[0] + m[6] * n[1] + m[10] * n[2];
    normalize(out);
}

// Area weighted normals of one index range, used when a primitive ships no normal attribute
void computeNormals(Mesh &mesh, size_t first, size_t count) {
    for (size_t i = first; i + 2 < first + count; i += 3) {
        Vertex &a = mesh.verts[mesh.idx[i]];
        Vertex &b = mesh.verts[mesh.idx[i + 1]];
        Vertex &c = mesh.verts[mesh.idx[i + 2]];
        const float u[3] = {b.px - a.px, b.py - a.py, b.pz - a.pz};
        const float v[3] = {c.px - a.px, c.py - a.py, c.pz - a.pz};
        float n[3] = {u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0]};
        for (Vertex *p : {&a, &b, &c}) {
            p->nx += n[0];
            p->ny += n[1];
            p->nz += n[2];
        }
    }
    for (size_t i = first; i < mesh.verts.size(); i++) {
        float n[3] = {mesh.verts[i].nx, mesh.verts[i].ny, mesh.verts[i].nz};
        normalize(n);
        mesh.verts[i].nx = n[0];
        mesh.verts[i].ny = n[1];
        mesh.verts[i].nz = n[2];
    }
}

// Appends one gltf primitive with the given world matrix, identity when the primitive is free.
// texIndex is the decoded base colour texture of the primitive, -1 keeps the flat colour.
void addPrimitive(Mesh &mesh, const cgltf_primitive &prim, const float *matrix, int texIndex,
                  int nodeIndex) {
    if (prim.type != cgltf_primitive_type_triangles) {
        mesh.skipped++;
        return;
    }
    if (prim.has_draco_mesh_compression) {
        // A draco compressed primitive has no readable buffer without the draco decoder
        mesh.skipped++;
        return;
    }
    const cgltf_accessor *pos = nullptr;
    const cgltf_accessor *nrm = nullptr;
    const cgltf_accessor *uv = nullptr;
    for (cgltf_size i = 0; i < prim.attributes_count; i++) {
        const cgltf_attribute &a = prim.attributes[i];
        if (a.type == cgltf_attribute_type_position && a.index == 0) pos = a.data;
        else if (a.type == cgltf_attribute_type_normal && a.index == 0) nrm = a.data;
        else if (a.type == cgltf_attribute_type_texcoord && a.index == 0) uv = a.data;
    }
    if (pos == nullptr || pos->count == 0) return;

    float r = kGltfR;
    float g = kGltfG;
    float b = kGltfB;
    if (prim.material != nullptr && prim.material->has_pbr_metallic_roughness) {
        const cgltf_float *f = prim.material->pbr_metallic_roughness.base_color_factor;
        r = f[0];
        g = f[1];
        b = f[2];
    }

    const size_t base = mesh.verts.size();
    const size_t first = mesh.idx.size();
    float sum[3] = {0.f, 0.f, 0.f};
    for (cgltf_size i = 0; i < pos->count; i++) {
        float p[3] = {0.f, 0.f, 0.f};
        if (!cgltf_accessor_read_float(pos, i, p, 3)) continue;
        float n[3] = {0.f, 1.f, 0.f};
        const bool hasN = nrm != nullptr && cgltf_accessor_read_float(nrm, i, n, 3);
        if (matrix != nullptr) {
            pointMul(matrix, p, p);
            if (hasN) dirMul(matrix, n, n);
        }
        if (!hasN) {
            // A missing normal is left at zero so the pass below fills it from the faces
            n[0] = 0.f;
            n[1] = 0.f;
            n[2] = 0.f;
        }
        // Only the first coordinate set is read, uv follows the glTF convention of the decoded
        // image, whose first row is the top of the picture
        float st[2] = {0.f, 0.f};
        if (uv != nullptr && i < uv->count) cgltf_accessor_read_float(uv, i, st, 2);
        Vertex v{p[0], p[1], p[2], n[0], n[1], n[2], r, g, b, st[0], st[1]};
        mesh.verts.push_back(v);
        sum[0] += p[0];
        sum[1] += p[1];
        sum[2] += p[2];
    }
    if (mesh.verts.size() == base) return;

    if (prim.indices != nullptr) {
        for (cgltf_size i = 0; i < prim.indices->count; i++) {
            const cgltf_size local = cgltf_accessor_read_index(prim.indices, i);
            if (base + local >= mesh.verts.size()) continue;
            mesh.idx.push_back(static_cast<uint32_t>(base + local));
        }
    } else {
        for (size_t i = base; i < mesh.verts.size(); i++) {
            mesh.idx.push_back(static_cast<uint32_t>(i));
        }
    }
    const size_t count = mesh.idx.size() - first;
    if (count < 3) return;
    if (nrm == nullptr) computeNormals(mesh, first, count);

    const float inv = 1.f / static_cast<float>(mesh.verts.size() - base);
    Part part{};
    part.first = static_cast<uint32_t>(first);
    part.count = static_cast<uint32_t>(count);
    part.cx = sum[0] * inv;
    part.cy = sum[1] * inv;
    part.cz = sum[2] * inv;
    part.vfirst = static_cast<uint32_t>(base);
    part.vcount = static_cast<uint32_t>(mesh.verts.size() - base);
    part.tex = texIndex;
    part.node = nodeIndex;
    mesh.parts.push_back(part);
}

// Reads one glb or gltf file through cgltf and flattens every node instance into one mesh
bool loadGltf(const std::string &path, Mesh &mesh, std::string &err) {
    cgltf_options opt{};
    cgltf_data *data = nullptr;
    if (cgltf_parse_file(&opt, path.c_str(), &data) != cgltf_result_success || data == nullptr) {
        err = "gltf 解析失败";
        return false;
    }
    if (cgltf_load_buffers(&opt, data, path.c_str()) != cgltf_result_success) {
        cgltf_free(data);
        err = "gltf 数据块读取失败";
        return false;
    }
    const std::string dir = dirOf(path);
    TexCache cache;
    // The hierarchy is flattened before the mesh pass so every part can name the node it came from
    std::vector<int> nodeIndex;
    readNodes(data, mesh, nodeIndex);
    readClips(data, nodeIndex, mesh);
    std::vector<bool> used(data->meshes_count, false);
    for (cgltf_size i = 0; i < data->nodes_count; i++) {
        const cgltf_node &node = data->nodes[i];
        if (node.mesh == nullptr) continue;
        float m[16];
        cgltf_node_transform_world(&node, m);
        const size_t index = static_cast<size_t>(node.mesh - data->meshes);
        if (index < used.size()) used[index] = true;
        for (cgltf_size j = 0; j < node.mesh->primitives_count; j++) {
            const cgltf_primitive &prim = node.mesh->primitives[j];
            const int tex = resolveTexture(cache, mesh.textures, prim, dir);
            addPrimitive(mesh, prim, m, tex, nodeIndex[i]);
        }
    }
    for (cgltf_size i = 0; i < data->meshes_count; i++) {
        if (used[i]) continue;
        for (cgltf_size j = 0; j < data->meshes[i].primitives_count; j++) {
            const cgltf_primitive &prim = data->meshes[i].primitives[j];
            const int tex = resolveTexture(cache, mesh.textures, prim, dir);
            addPrimitive(mesh, prim, nullptr, tex, -1);
        }
    }
    cgltf_free(data);
    if (mesh.idx.empty()) {
        err = mesh.skipped > 0 ? "该模型只有点或线图元" : "模型里没有可绘制的三角面";
        return false;
    }
    return true;
}

// Reads the whole file, the stl reader needs the size before it can tell binary from ascii
bool readAll(const std::string &path, std::vector<unsigned char> &out) {
    FILE *f = std::fopen(path.c_str(), "rb");
    if (f == nullptr) return false;
    std::fseek(f, 0, SEEK_END);
    const long size = std::ftell(f);
    std::fseek(f, 0, SEEK_SET);
    if (size <= 0) {
        std::fclose(f);
        return false;
    }
    out.resize(static_cast<size_t>(size));
    const size_t got = std::fread(out.data(), 1, out.size(), f);
    std::fclose(f);
    return got == out.size();
}

// Appends one triangle with the given facet normal, stl vertices are not shared
void addFacet(Mesh &mesh, const float n[3], const float a[3], const float b[3], const float c[3]) {
    float nn[3] = {n[0], n[1], n[2]};
    normalize(nn);
    const uint32_t base = static_cast<uint32_t>(mesh.verts.size());
    const float *pts[3] = {a, b, c};
    float sum[3] = {0.f, 0.f, 0.f};
    for (const float *p : pts) {
        Vertex v{p[0], p[1], p[2], nn[0], nn[1], nn[2], kStlR, kStlG, kStlB};
        mesh.verts.push_back(v);
        sum[0] += p[0];
        sum[1] += p[1];
        sum[2] += p[2];
    }
    mesh.idx.push_back(base);
    mesh.idx.push_back(base + 1);
    mesh.idx.push_back(base + 2);
    Part part{};
    part.first = static_cast<uint32_t>(mesh.idx.size() - 3);
    part.count = 3;
    part.cx = sum[0] / 3.f;
    part.cy = sum[1] / 3.f;
    part.cz = sum[2] / 3.f;
    part.vfirst = base;
    part.vcount = 3;
    // The stl format carries no texture, the facet keeps the flat grey
    part.tex = -1;
    mesh.parts.push_back(part);
}

// Binary stl: 84 byte header then 50 bytes per facet, the count sits at offset 80
bool loadStlBinary(const std::vector<unsigned char> &buf, size_t facets, Mesh &mesh) {
    const unsigned char *p = buf.data() + 84;
    for (size_t i = 0; i < facets; i++, p += 50) {
        float v[12];
        std::memcpy(v, p, sizeof(v));
        const float n[3] = {v[0], v[1], v[2]};
        addFacet(mesh, n, v + 3, v + 6, v + 9);
    }
    return !mesh.idx.empty();
}

// Ascii stl: "facet normal" opens a facet, three "vertex" lines follow it
bool loadStlAscii(const std::string &text, Mesh &mesh) {
    float n[3] = {0.f, 1.f, 0.f};
    float pts[3][3] = {};
    int filled = 0;
    size_t pos = 0;
    while (pos < text.size()) {
        size_t end = text.find('\n', pos);
        if (end == std::string::npos) end = text.size();
        const std::string line = text.substr(pos, end - pos);
        pos = end + 1;
        if (line.find("facet normal") != std::string::npos) {
            std::sscanf(line.c_str(), " facet normal %f %f %f", &n[0], &n[1], &n[2]);
            filled = 0;
        } else if (line.find("vertex") != std::string::npos) {
            float p[3] = {0.f, 0.f, 0.f};
            if (std::sscanf(line.c_str(), " vertex %f %f %f", &p[0], &p[1], &p[2]) == 3 && filled < 3) {
                std::memcpy(pts[filled], p, sizeof(p));
                filled++;
            }
        } else if (line.find("endfacet") != std::string::npos && filled == 3) {
            addFacet(mesh, n, pts[0], pts[1], pts[2]);
            filled = 0;
        }
    }
    return !mesh.idx.empty();
}

// Reads one stl file, the binary form is recognised by its exact size against the facet count
bool loadStl(const std::string &path, Mesh &mesh, std::string &err) {
    std::vector<unsigned char> buf;
    if (!readAll(path, buf)) {
        err = "文件读不出来";
        return false;
    }
    if (buf.size() >= 84) {
        uint32_t facets = 0;
        std::memcpy(&facets, buf.data() + 80, sizeof(facets));
        const size_t want = 84 + static_cast<size_t>(facets) * 50;
        if (facets > 0 && want == buf.size() && loadStlBinary(buf, facets, mesh)) return true;
    }
    const std::string text(reinterpret_cast<const char *>(buf.data()), buf.size());
    if (text.find("vertex") != std::string::npos && loadStlAscii(text, mesh)) return true;
    err = "stl 解析失败";
    return false;
}

} // namespace

float Mesh::radius() const {
    const float dx = max[0] - min[0];
    const float dy = max[1] - min[1];
    const float dz = max[2] - min[2];
    const float r = std::sqrt(dx * dx + dy * dy + dz * dz) * 0.5f;
    return r > 1.0e-6f ? r : 1.f;
}

void Mesh::center(float out[3]) const {
    out[0] = (min[0] + max[0]) * 0.5f;
    out[1] = (min[1] + max[1]) * 0.5f;
    out[2] = (min[2] + max[2]) * 0.5f;
}

void Mesh::measure() {
    if (verts.empty()) {
        for (int i = 0; i < 3; i++) {
            min[i] = 0.f;
            max[i] = 0.f;
        }
        return;
    }
    for (int i = 0; i < 3; i++) {
        min[i] = verts[0].px;
        max[i] = verts[0].px;
    }
    min[0] = max[0] = verts[0].px;
    min[1] = max[1] = verts[0].py;
    min[2] = max[2] = verts[0].pz;
    for (const Vertex &v : verts) {
        if (v.px < min[0]) min[0] = v.px;
        if (v.px > max[0]) max[0] = v.px;
        if (v.py < min[1]) min[1] = v.py;
        if (v.py > max[1]) max[1] = v.py;
        if (v.pz < min[2]) min[2] = v.pz;
        if (v.pz > max[2]) max[2] = v.pz;
    }
}

bool load(const std::string &path, Mesh &out, std::string &err) {
    err.clear();
    out = Mesh{};
    const size_t dot = path.find_last_of('.');
    std::string ext = dot == std::string::npos ? "" : path.substr(dot + 1);
    for (char &c : ext) c = static_cast<char>(std::tolower(static_cast<unsigned char>(c)));
    bool ok = false;
    if (ext == "stl") ok = loadStl(path, out, err);
    else if (ext == "glb" || ext == "gltf") ok = loadGltf(path, out, err);
    else err = "只支持 glb、gltf 与 stl";
    if (!ok) {
        out = Mesh{};
        return false;
    }
    out.measure();
    return true;
}

} // namespace model_mesh