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

#include <cstdint>
#include <string>
#include <vector>

// CPU side model loader shared by the native preview pipelines: one glb, gltf or stl file in,
// one interleaved triangle mesh out. Nothing here touches GL, so the caller can parse on any
// thread and upload the result later.
namespace model_mesh {

// One interleaved vertex: model space position, unit normal, base colour of its primitive and the
// first texture coordinate set. A primitive without a texture coordinate leaves u and v at zero
// and draws with its flat base colour only.
struct Vertex {
    float px = 0.f, py = 0.f, pz = 0.f;
    float nx = 0.f, ny = 1.f, nz = 0.f;
    float r = 0.82f, g = 0.85f, b = 0.90f;
    float u = 0.f, v = 0.f;
};

// One decoded base colour texture, RGBA8 with the first row at the top, which is the orientation
// the glTF texture coordinates assume
struct Texture {
    int width = 0;
    int height = 0;
    // Sampler wrap mode of the s and t axis, stored as the glTF constant, which is the GL enum
    int wrapS = 10497;
    int wrapT = 10497;
    std::vector<unsigned char> rgba;
};

// One drawable chunk of the index buffer, the explode helper moves the chunks apart around
// their own centroid so a multi part assembly splits along its real seams
struct Part {
    uint32_t first;
    uint32_t count;
    float cx, cy, cz;
    // Vertex range of this chunk, the animation pass transforms the vertices through it
    uint32_t vfirst = 0;
    uint32_t vcount = 0;
    // Index into Mesh::textures of the base colour texture, -1 keeps the flat primitive colour
    int tex = -1;
    // Index into Mesh::nodes of the node this chunk was instanced from, -1 when the primitive is
    // free floating. The animation pass moves the whole chunk by that node's delta matrix.
    int node = -1;
    // Index into Mesh::skins of the skin driving this chunk, -1 keeps the rigid node transform
    int skin = -1;
};

// One glTF skin: joint node indices and their inverse bind matrices, sixteen floats per joint in
// column major order, both lists index aligned
struct Skin {
    std::vector<int> joints;
    std::vector<float> inverseBind;
};

// Channel path of one animation track, the values mirror the glTF enum
enum AnimPath {
    kAnimTranslation = 1,
    kAnimRotation = 2,
    kAnimScale = 3,
};

// Interpolation of one animation track, the spline form keeps the key value and drops tangents
enum AnimInterp {
    kAnimStep = 0,
    kAnimLinear = 1,
    kAnimSpline = 2,
};

// One animated track of a node: ascending key times and the matching values, three floats per key
// for translation and scale, four for the rotation quaternion
struct AnimChannel {
    int node = -1;
    int path = kAnimTranslation;
    int interp = kAnimLinear;
    std::vector<float> times;
    std::vector<float> values;
};

// One animation clip, the previewer plays the first clip of the file
struct AnimClip {
    std::string name;
    float duration = 0.f;
    std::vector<AnimChannel> channels;
};

// One node of the glTF hierarchy: parent index, the local rest transform as translation, rotation
// quaternion and scale, and the rest world matrix the flattened vertices were baked with
struct Node {
    int parent = -1;
    float trs[10] = {0.f, 0.f, 0.f, 0.f, 0.f, 0.f, 1.f, 1.f, 1.f, 1.f};
    float rest[16] = {1.f, 0.f, 0.f, 0.f, 0.f, 1.f, 0.f, 0.f,
                      0.f, 0.f, 1.f, 0.f, 0.f, 0.f, 0.f, 1.f};
};

struct Mesh {
    std::vector<Vertex> verts;
    std::vector<uint32_t> idx;
    std::vector<Part> parts;
    // Base colour textures the primitives reference, shared by every primitive of the same image
    std::vector<Texture> textures;
    // Node hierarchy of the glTF file, the animation pass walks it from Node::parent
    std::vector<Node> nodes;
    // Animation clips of the file, empty for stl and for gltf files without animation
    std::vector<AnimClip> clips;
    // Axis aligned bounds of the whole mesh, zeroed while the mesh is empty
    float min[3] = {0.f, 0.f, 0.f};
    float max[3] = {0.f, 0.f, 0.f};
    // Primitives this pipeline cannot draw, points and line styles are counted instead of dropped
    int skipped = 0;

    // Triangle count of the index buffer
    int triangles() const { return static_cast<int>(idx.size() / 3); }
    // Bounding sphere radius, used to fit the camera and to scale the helpers
    float radius() const;
    // Bounding box centre
    void center(float out[3]) const;
    // Recomputes the bounds, called once after the loader finished filling the buffers
    void measure();
};

// Loads one model file, an empty error string means the mesh is ready to upload
bool load(const std::string &path, Mesh &out, std::string &err);

} // namespace model_mesh