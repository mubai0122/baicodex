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
#include "core/feature/model/gl_scene.h"

#include <EGL/egl.h>
#include <GLES2/gl2.h>
#include <android/native_window.h>
#include <atomic>
#include <chrono>
#include <mutex>
#include <string>
#include <thread>
#include <vector>


#include "core/feature/model/mesh_io.h"
#include "core/feature/model/scene_data.h"

namespace model_gl {

// Geometry and camera math come from scene_data.h so the GL and the Vulkan backends
// frame a model the same way
using model_scene::kHelpFloats;
using model_scene::kVertFloats;

namespace {

// Requested depth of the swap chain, a 24 bit depth buffer keeps the wire overlay stable
constexpr int kDepthBits = 24;
// Frame pacing target, the loop sleeps between frames instead of spinning
constexpr int kFrameMs = 16;

// Lit mesh shader, the explode offset and the clip plane are computed in model space so the same
// code serves the perspective and the orthographic camera
const char *kVertMesh =
    "attribute vec3 aPos;\n"
    "attribute vec3 aNrm;\n"
    "attribute vec3 aCol;\n"
    "attribute vec3 aDir;\n"
    "attribute vec2 aUv;\n"
    "uniform mat4 uMvp;\n"
    "uniform float uExplode;\n"
    "uniform float uSpan;\n"
    "varying vec3 vNrm;\n"
    "varying vec3 vCol;\n"
    "varying float vX;\n"
    "varying vec2 vUv;\n"
    "void main() {\n"
    "  vec3 p = aPos + aDir * (uExplode * uSpan * 0.9);\n"
    "  vX = p.x;\n"
    "  vNrm = aNrm;\n"
    "  vCol = aCol;\n"
    "  vUv = aUv;\n"
    "  gl_Position = uMvp * vec4(p, 1.0);\n"
    "}\n";

// Wrapped key light, a hemisphere ambient and a back fill light, which together keep a low poly
// mesh from reading as hard facets under one bare directional light. A primitive without a
// texture samples a 1x1 white image, so the shader needs no branch and both tiers share the body
// verbatim with tools/_vksh/mesh.frag.
const char *kFragMesh =
    "precision mediump float;\n"
    "varying vec3 vNrm;\n"
    "varying vec3 vCol;\n"
    "varying float vX;\n"
    "varying vec2 vUv;\n"
    "uniform sampler2D uTex;\n"
    "uniform vec3 uLight;\n"
    "uniform float uClip;\n"
    "uniform float uClipX;\n"
    "void main() {\n"
    "  if (uClip > 0.5 && vX > uClipX) discard;\n"
    "  vec3 base = vCol * texture2D(uTex, vUv).rgb;\n"
    "  vec3 n = normalize(vNrm);\n"
    "  vec3 key = normalize(uLight);\n"
    "  float wrap = dot(n, key) * 0.5 + 0.5;\n"
    "  float d = wrap * wrap;\n"
    "  vec3 fillDir = normalize(vec3(-key.x, -key.y * 0.4, -key.z));\n"
    "  float f = max(dot(n, fillDir), 0.0) * 0.22;\n"
    "  float sky = mix(0.14, 0.32, n.y * 0.5 + 0.5);\n"
    "  vec3 h = normalize(key + vec3(0.0, 0.0, 1.0));\n"
    "  float s = pow(max(dot(n, h), 0.0), 48.0) * 0.40;\n"
    "  float k = sky + 0.62 * d + f;\n"
    "  vec3 col = base * (k + s) + vec3(s * 0.25);\n"
    "  gl_FragColor = vec4(min(col, vec3(1.0)), 1.0);\n"
    "}\n";

// Flat colour shader, wire overlay and the display helpers reuse it
const char *kVertFlat =
    "attribute vec3 aPos;\n"
    "attribute vec3 aDir;\n"
    "attribute vec4 aCol;\n"
    "uniform mat4 uMvp;\n"
    "uniform float uExplode;\n"
    "uniform float uSpan;\n"
    "uniform vec4 uColor;\n"
    "varying vec4 vCol;\n"
    "varying float vX;\n"
    "void main() {\n"
    "  vec3 p = aPos + aDir * (uExplode * uSpan * 0.9);\n"
    "  vX = p.x;\n"
    "  vCol = uColor.a > 0.001 ? uColor : aCol;\n"
    "  gl_Position = uMvp * vec4(p, 1.0);\n"
    "}\n";

const char *kFragFlat =
    "precision mediump float;\n"
    "varying vec4 vCol;\n"
    "varying float vX;\n"
    "uniform float uClip;\n"
    "uniform float uClipX;\n"
    "void main() {\n"
    "  if (uClip > 0.5 && vX > uClipX) discard;\n"
    "  gl_FragColor = vCol;\n"
    "}\n";

// One compiled program plus the locations the draw calls need
struct Program {
    GLuint id = 0;
    GLint mvp = -1;
    GLint explode = -1;
    GLint span = -1;
    GLint light = -1;
    GLint clip = -1;
    GLint clipX = -1;
    GLint color = -1;
    // Sampler of the base colour texture, -1 on the two flat programs
    GLint tex = -1;
    GLint aPos = -1;
    GLint aNrm = -1;
    GLint aCol = -1;
    GLint aDir = -1;
    GLint aUv = -1;
};

// Compiles one shader stage, a zero name means the source was rejected
GLuint compile(GLenum type, const char *src) {
    const GLuint sh = glCreateShader(type);
    if (sh == 0) return 0;
    glShaderSource(sh, 1, &src, nullptr);
    glCompileShader(sh);
    GLint ok = 0;
    glGetShaderiv(sh, GL_COMPILE_STATUS, &ok);
    if (ok == 0) {
        glDeleteShader(sh);
        return 0;
    }
    return sh;
}

// Links one program, a zero id means the pipeline cannot run on this driver
GLuint link(const char *vert, const char *frag) {
    const GLuint vs = compile(GL_VERTEX_SHADER, vert);
    const GLuint fs = compile(GL_FRAGMENT_SHADER, frag);
    if (vs == 0 || fs == 0) {
        if (vs != 0) glDeleteShader(vs);
        if (fs != 0) glDeleteShader(fs);
        return 0;
    }
    const GLuint id = glCreateProgram();
    glAttachShader(id, vs);
    glAttachShader(id, fs);
    glLinkProgram(id);
    glDeleteShader(vs);
    glDeleteShader(fs);
    GLint ok = 0;
    glGetProgramiv(id, GL_LINK_STATUS, &ok);
    if (ok == 0) {
        glDeleteProgram(id);
        return 0;
    }
    return id;
}

// Fills one flat program's locations
void fill(Program &p, GLuint id, bool lit) {
    p.id = id;
    p.mvp = glGetUniformLocation(id, "uMvp");
    p.explode = glGetUniformLocation(id, "uExplode");
    p.span = glGetUniformLocation(id, "uSpan");
    p.light = lit ? glGetUniformLocation(id, "uLight") : -1;
    p.clip = glGetUniformLocation(id, "uClip");
    p.clipX = glGetUniformLocation(id, "uClipX");
    p.color = lit ? -1 : glGetUniformLocation(id, "uColor");
    p.tex = lit ? glGetUniformLocation(id, "uTex") : -1;
    p.aPos = glGetAttribLocation(id, "aPos");
    p.aNrm = lit ? glGetAttribLocation(id, "aNrm") : -1;
    p.aCol = glGetAttribLocation(id, "aCol");
    p.aDir = glGetAttribLocation(id, "aDir");
    p.aUv = lit ? glGetAttribLocation(id, "aUv") : -1;
}

} // namespace

struct Scene {
    // Model data and the upload buffers, built once on open and never written afterwards
    model_scene::Data data;
    std::string engine;
    std::string err;

    // Camera and drawer state, written by the UI thread and read by the render thread
    std::mutex mu;
    model_scene::View view;
    int width = 0;
    int height = 0;
    bool dirty = true;

    // GL objects, touched on the render thread only
    ANativeWindow *win = nullptr;
    EGLDisplay dpy = EGL_NO_DISPLAY;
    EGLConfig cfg = nullptr;
    EGLSurface surface = EGL_NO_SURFACE;
    EGLContext ctx = EGL_NO_CONTEXT;
    Program lit;
    Program flatProg;
    Program helpProg;
    GLuint vbo = 0;
    GLuint iboTri = 0;
    GLuint iboEdge = 0;
    GLuint vboHelp = 0;
    // Animation frame clock of the render thread, only read there
    std::chrono::steady_clock::time_point lastFrame{};

    // One texture per decoded base colour image of the model, in mesh.textures order
    std::vector<GLuint> texIds;
    // 1x1 white image for the primitives that carry no texture of their own
    GLuint whiteTex = 0;
    std::string glInfo;
    // Frames the render loop has presented, the host frame rate panel reads the delta
    std::atomic<uint32_t> frames{0};
    std::atomic<bool> running{false};
    std::thread worker;
    std::mutex errMu;
    std::string glErr;
    // Serialises attach against detach and close: attach runs on a worker thread while the
    // surface callback tears the context down, and a context torn down mid attach leaks or
    // makes the render thread present into a surface that is already gone
    std::mutex lifeMu;
};

namespace {

// Binds one attribute of the interleaved vertex buffer, -1 disables it instead of failing
void bindAttr(GLint loc, int size, int stride, size_t offset) {
    if (loc < 0) return;
    glEnableVertexAttribArray(static_cast<GLuint>(loc));
    glVertexAttribPointer(static_cast<GLuint>(loc), size, GL_FLOAT, GL_FALSE, stride,
                          reinterpret_cast<const void *>(offset));
}

// True when the value is a power of two, which ES2 requires for a repeating texture
bool isPow2(int v) { return v > 0 && (v & (v - 1)) == 0; }

// Uploads one RGBA8 image and returns its texture name, zero means the driver refused it
GLuint uploadTex(const model_mesh::Texture &tex) {
    GLuint id = 0;
    glGenTextures(1, &id);
    if (id == 0) return 0;
    glBindTexture(GL_TEXTURE_2D, id);
    // ES2 only allows repeat and mipmapping on a power of two image, a non power of two texture
    // clamps instead of failing the upload
    const bool pot = isPow2(tex.width) && isPow2(tex.height);
    const GLint wrapS = pot ? tex.wrapS : GL_CLAMP_TO_EDGE;
    const GLint wrapT = pot ? tex.wrapT : GL_CLAMP_TO_EDGE;
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wrapS);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrapT);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, tex.width, tex.height, 0, GL_RGBA,
                 GL_UNSIGNED_BYTE, tex.rgba.data());
    glBindTexture(GL_TEXTURE_2D, 0);
    return id;
}

// Creates the program set and uploads the geometry, false means the driver rejected the pipeline
bool setupGl(Scene *s, std::string &err) {
    const GLuint lit = link(kVertMesh, kFragMesh);
    const GLuint flatId = link(kVertFlat, kFragFlat);
    const GLuint helpId = link(kVertFlat, kFragFlat);
    if (lit == 0 || flatId == 0 || helpId == 0) {
        if (lit != 0) glDeleteProgram(lit);
        if (flatId != 0) glDeleteProgram(flatId);
        if (helpId != 0) glDeleteProgram(helpId);
        err = "着色器编译失败";
        return false;
    }
    fill(s->lit, lit, true);
    fill(s->flatProg, flatId, false);
    fill(s->helpProg, helpId, false);

    glGenBuffers(1, &s->vbo);
    glBindBuffer(GL_ARRAY_BUFFER, s->vbo);
    glBufferData(GL_ARRAY_BUFFER, static_cast<GLsizeiptr>(s->data.verts.size() * sizeof(float)),
                 s->data.verts.data(), GL_STATIC_DRAW);
    glGenBuffers(1, &s->iboEdge);
    glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, s->iboEdge);
    glBufferData(GL_ELEMENT_ARRAY_BUFFER,
                 static_cast<GLsizeiptr>(s->data.edges.size() * sizeof(uint32_t)), s->data.edges.data(),
                 GL_STATIC_DRAW);
    glBindBuffer(GL_ARRAY_BUFFER, 0);
    glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
    // The index buffers hang off the vertex array state, bind them at draw time instead
    glGenBuffers(1, &s->iboTri);
    glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, s->iboTri);
    glBufferData(GL_ELEMENT_ARRAY_BUFFER,
                 static_cast<GLsizeiptr>(s->data.tris.size() * sizeof(uint32_t)), s->data.tris.data(),
                 GL_STATIC_DRAW);
    glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
    glGenBuffers(1, &s->vboHelp);
    glBindBuffer(GL_ARRAY_BUFFER, s->vboHelp);
    glBufferData(GL_ARRAY_BUFFER, static_cast<GLsizeiptr>(s->data.helpers.size() * sizeof(float)),
                 s->data.helpers.data(), GL_STATIC_DRAW);
    glBindBuffer(GL_ARRAY_BUFFER, 0);

    // The fallback image is white so an untextured primitive keeps its flat colour, the textured
    // parts of the mesh get one upload each
    model_mesh::Texture white;
    white.width = 1;
    white.height = 1;
    white.rgba = {255, 255, 255, 255};
    s->whiteTex = uploadTex(white);
    s->texIds.assign(s->data.mesh.textures.size(), 0);
    for (size_t i = 0; i < s->data.mesh.textures.size(); i++) {
        s->texIds[i] = uploadTex(s->data.mesh.textures[i]);
    }


    glEnable(GL_DEPTH_TEST);
    glDepthFunc(GL_LEQUAL);
    glDisable(GL_CULL_FACE);
    const char *ver = reinterpret_cast<const char *>(glGetString(GL_VERSION));
    s->glInfo = ver == nullptr ? "" : ver;
    return true;
}

// Draws one frame, the caller holds no lock while the GL calls run
void drawFrame(Scene *s) {
    // Snapshot the UI state so a drag during draw never lands mid matrix
    model_scene::View v;
    int w = 0;
    int h = 0;
    {
        std::lock_guard<std::mutex> lk(s->mu);
        v = s->view;
        w = s->width;
        h = s->height;
        // A pending seek is consumed by this frame only, a replay of the drag would jump back
        s->view.animSeek = -1.f;
        s->dirty = false;
    }
    if (w <= 0 || h <= 0) return;
    // The playhead is driven from the render thread clock so the clip keeps its speed even when
    // the UI thread is busy, the first frame after attach only primes the clock
    const auto now = std::chrono::steady_clock::now();
    float dt = 0.f;
    if (s->lastFrame.time_since_epoch().count() != 0) {
        dt = std::chrono::duration<float>(now - s->lastFrame).count();
        // A long stall, an app switch for example, must not jump the clip to a random position
        if (dt > 0.25f) dt = 0.25f;
    }
    s->lastFrame = now;
    const bool animMoved = model_scene::stepAnim(s->data, dt, v.animPlay, v.animLoop, v.animSeek);
    if (animMoved && s->vbo != 0) {
        // The animated pose replaces the upload of the interleaved buffer, the rest pose stays in
        // Data::verts so the model recovers when the timeline is parked at zero
        const size_t n = s->data.anim.verts.size() * sizeof(float);
        glBindBuffer(GL_ARRAY_BUFFER, s->vbo);
        glBufferData(GL_ARRAY_BUFFER, static_cast<GLsizeiptr>(n), s->data.anim.verts.data(),
                     GL_DYNAMIC_DRAW);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
    }
    // A new grid division from the drawer rebuilds the helper buffer on this thread only, the
    // mesh buffers and the framing stay as they are
    if (v.gridDiv != s->data.gridDiv) {
        s->data.gridDiv = v.gridDiv;
        model_scene::buildHelpers(s->data);
        if (s->vboHelp != 0 && !s->data.helpers.empty()) {
            glBindBuffer(GL_ARRAY_BUFFER, s->vboHelp);
            glBufferData(GL_ARRAY_BUFFER,
                         static_cast<GLsizeiptr>(s->data.helpers.size() * sizeof(float)),
                         s->data.helpers.data(), GL_STATIC_DRAW);
            glBindBuffer(GL_ARRAY_BUFFER, 0);
        }
    }
    glViewport(0, 0, w, h);
    glClearColor(((v.bgArgb >> 16) & 0xFF) / 255.f, ((v.bgArgb >> 8) & 0xFF) / 255.f,
                 (v.bgArgb & 0xFF) / 255.f, 1.f);
    glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

    const float aspect = static_cast<float>(w) / static_cast<float>(h);
    float view[16];
    float proj[16];
    model_scene::viewMatrix(s->data, v, view);
    model_scene::projGl(s->data, v, aspect, proj);
    float mvp[16];
    model_scene::matMul(mvp, proj, view);
    const float clipX = model_scene::clipPlaneX(s->data, v);

    // Helpers first, the model then covers the ones that sit behind it
    if ((v.grid || v.axes || v.plane) && s->vboHelp != 0) {
        glUseProgram(s->helpProg.id);
        glUniformMatrix4fv(s->helpProg.mvp, 1, GL_FALSE, mvp);
        glUniform1f(s->helpProg.explode, 0.f);
        glUniform1f(s->helpProg.span, s->data.span);
        glUniform1f(s->helpProg.clip, 0.f);
        glUniform1f(s->helpProg.clipX, 0.f);
        glBindBuffer(GL_ARRAY_BUFFER, s->vboHelp);
        const int stride = kHelpFloats * static_cast<int>(sizeof(float));
        bindAttr(s->helpProg.aPos, 3, stride, 0);
        if (s->helpProg.aCol >= 0) {
            glEnableVertexAttribArray(static_cast<GLuint>(s->helpProg.aCol));
            glVertexAttribPointer(static_cast<GLuint>(s->helpProg.aCol), 4, GL_FLOAT, GL_FALSE, stride,
                                  reinterpret_cast<const void *>(3 * sizeof(float)));
        }
        if (s->helpProg.aDir >= 0) {
            glDisableVertexAttribArray(static_cast<GLuint>(s->helpProg.aDir));
            glVertexAttrib3f(static_cast<GLuint>(s->helpProg.aDir), 0.f, 0.f, 0.f);
        }
        // aCol carries the real colour, a zero alpha on the uniform keeps that path active
        glUniform4f(s->helpProg.color, 1.f, 1.f, 1.f, 0.f);
        if (v.grid && s->data.gridCount > 0) {
            glDrawArrays(GL_LINES, s->data.gridFirst, s->data.gridCount);
        }
        if (v.axes && s->data.axesCount > 0) {
            glDrawArrays(GL_LINES, s->data.axesFirst, s->data.axesCount);
        }
        if (v.plane && s->data.planeCount > 0) {
            glEnable(GL_BLEND);
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            glDrawArrays(GL_TRIANGLES, s->data.planeFirst, s->data.planeCount);
            glDisable(GL_BLEND);
        }
    }

    if (s->iboEdge != 0 || s->iboTri != 0) {
        const bool drawWire = v.wire && !s->data.edges.empty();
        const Program &p = drawWire ? s->flatProg : s->lit;
        glUseProgram(p.id);
        glUniformMatrix4fv(p.mvp, 1, GL_FALSE, mvp);
        glUniform1f(p.explode, v.explode);
        glUniform1f(p.span, s->data.span);
        glUniform1f(p.clip, v.clip ? 1.f : 0.f);
        glUniform1f(p.clipX, clipX);
        if (p.light >= 0) {
            const float l[3] = {0.42f, 0.62f, 0.66f};
            glUniform3f(p.light, l[0], l[1], l[2]);
        }
        if (p.color >= 0 && drawWire) glUniform4f(p.color, 0.86f, 0.90f, 0.96f, 1.f);
        glBindBuffer(GL_ARRAY_BUFFER, s->vbo);
        const int stride = kVertFloats * static_cast<int>(sizeof(float));
        bindAttr(p.aPos, 3, stride, 0);
        if (p.aNrm >= 0) bindAttr(p.aNrm, 3, stride, 3 * sizeof(float));
        if (p.aCol >= 0) bindAttr(p.aCol, 3, stride, 6 * sizeof(float));
        if (p.aDir >= 0) bindAttr(p.aDir, 3, stride, 9 * sizeof(float));
        if (p.aUv >= 0) bindAttr(p.aUv, 2, stride, model_scene::kVertUvOffset * sizeof(float));
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, drawWire ? s->iboEdge : s->iboTri);
        if (drawWire) {
            glDrawElements(GL_LINES, static_cast<GLsizei>(s->data.edges.size()), GL_UNSIGNED_INT,
                           nullptr);
        } else {
            // One draw per part so each chunk binds its own base colour texture, a part without
            // one samples the white fallback and keeps its flat colour
            glActiveTexture(GL_TEXTURE0);
            if (p.tex >= 0) glUniform1i(p.tex, 0);
            for (const model_mesh::Part &part : s->data.mesh.parts) {
                const GLuint tex = part.tex >= 0 && static_cast<size_t>(part.tex) < s->texIds.size() &&
                                           s->texIds[static_cast<size_t>(part.tex)] != 0
                                       ? s->texIds[static_cast<size_t>(part.tex)]
                                       : s->whiteTex;
                glBindTexture(GL_TEXTURE_2D, tex);
                glDrawElements(GL_TRIANGLES, static_cast<GLsizei>(part.count), GL_UNSIGNED_INT,
                               reinterpret_cast<const void *>(
                                   static_cast<uintptr_t>(part.first) * sizeof(uint32_t)));
            }
            glBindTexture(GL_TEXTURE_2D, 0);
        }
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
    }

    glUseProgram(0);
    for (GLuint i = 0; i < 8; i++) glDisableVertexAttribArray(i);
}

// Render loop of one attached surface, owns the context until detach
void renderLoop(Scene *s) {
    if (eglMakeCurrent(s->dpy, s->surface, s->surface, s->ctx) != EGL_TRUE) {
        std::lock_guard<std::mutex> lk(s->errMu);
        s->glErr = "eglMakeCurrent 失败";
        s->running = false;
        return;
    }
    while (s->running) {
        drawFrame(s);
        if (eglSwapBuffers(s->dpy, s->surface) != EGL_TRUE) {
            std::lock_guard<std::mutex> lk(s->errMu);
            s->glErr = "eglSwapBuffers 失败";
            break;
        }
        // Counted after the buffer swap so the rate reflects presented frames, not attempts
        s->frames.fetch_add(1, std::memory_order_relaxed);
        std::this_thread::sleep_for(std::chrono::milliseconds(kFrameMs));
    }
    eglMakeCurrent(s->dpy, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
}

// EGL display plus config, shared by both attach paths
bool makeSurface(Scene *s, EGLint renderableType, std::string &err) {
    s->dpy = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    if (s->dpy == EGL_NO_DISPLAY) {
        err = "没有可用的 EGL 显示";
        return false;
    }
    if (eglInitialize(s->dpy, nullptr, nullptr) != EGL_TRUE) {
        err = "EGL 初始化失败";
        s->dpy = EGL_NO_DISPLAY;
        return false;
    }
    const EGLint cfgAttribs[] = {EGL_RENDERABLE_TYPE, renderableType,
                                 EGL_SURFACE_TYPE,    EGL_WINDOW_BIT,
                                 EGL_RED_SIZE,        8,
                                 EGL_GREEN_SIZE,      8,
                                 EGL_BLUE_SIZE,       8,
                                 EGL_ALPHA_SIZE,      8,
                                 EGL_DEPTH_SIZE,      kDepthBits,
                                 EGL_NONE};
    EGLConfig cfg = nullptr;
    EGLint num = 0;
    if (eglChooseConfig(s->dpy, cfgAttribs, &cfg, 1, &num) != EGL_TRUE || num < 1) {
        err = "没有匹配的 EGL 配置";
        eglTerminate(s->dpy);
        s->dpy = EGL_NO_DISPLAY;
        return false;
    }
    s->surface = eglCreateWindowSurface(s->dpy, cfg, s->win, nullptr);
    if (s->surface == EGL_NO_SURFACE) {
        err = "EGL 窗口表面创建失败";
        eglTerminate(s->dpy);
        s->dpy = EGL_NO_DISPLAY;
        return false;
    }
    // The context is created against the same config the window surface came from
    s->cfg = cfg;
    return true;
}

} // namespace

Scene *open(const std::string &path, const std::string &engine, int fov, int distPct, int gridDiv) {
    Scene *s = new Scene();
    s->engine = engine == "openes" ? "openes" : "opengl";
    if (!model_mesh::load(path, s->data.mesh, s->err)) {
        s->err = s->err.empty() ? "模型解码失败" : s->err;
        return s;
    }
    // The grid density is baked into the helper buffer, so it has to be known before the build.
    // The view carries the same value so the first frame does not rebuild it again.
    s->data.gridDiv = model_scene::normGridDiv(gridDiv);
    s->view.gridDiv = s->data.gridDiv;
    model_scene::build(s->data, fov, distPct);
    return s;
}

void close(Scene *s) {
    if (s == nullptr) return;
    detach(s);
    delete s;
}

bool attach(Scene *s, ANativeWindow *win, int width, int height, std::string &err) {
    if (s == nullptr) {
        err = "场景为空";
        return false;
    }
    if (win == nullptr) {
        err = "没有可用的绘制表面";
        return false;
    }
    if (!s->err.empty()) {
        err = s->err;
        return false;
    }
    // A surface callback may be tearing the scene down while this attach still builds the context
    std::lock_guard<std::mutex> life(s->lifeMu);
    if (s->ctx != EGL_NO_CONTEXT) return true;
    s->win = win;
    s->width = width;
    s->height = height;
    ANativeWindow_setBuffersGeometry(s->win, width, height, WINDOW_FORMAT_RGBA_8888);
    const bool wantEs3 = s->engine == "openes";
    if (!makeSurface(s, wantEs3 ? 0x40 : EGL_OPENGL_ES2_BIT, err)) {
        s->win = nullptr;
        return false;
    }
    // eglCreateContext takes the config that the surface came from
    const EGLConfig cfg = s->cfg;
    const EGLint ctxAttribs2[] = {EGL_CONTEXT_CLIENT_VERSION, 2, EGL_NONE};
    const EGLint ctxAttribs3[] = {EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE};
    s->ctx = eglCreateContext(s->dpy, cfg, EGL_NO_CONTEXT, wantEs3 ? ctxAttribs3 : ctxAttribs2);
    if (s->ctx == EGL_NO_CONTEXT && wantEs3) {
        // A driver that rejects an ES3 context still renders through the ES2 one
        s->ctx = eglCreateContext(s->dpy, cfg, EGL_NO_CONTEXT, ctxAttribs2);
        if (s->ctx != EGL_NO_CONTEXT) s->engine = "opengl";
    }
    if (s->ctx == EGL_NO_CONTEXT) {
        err = "GL 上下文创建失败";
        eglDestroySurface(s->dpy, s->surface);
        eglTerminate(s->dpy);
        s->surface = EGL_NO_SURFACE;
        s->dpy = EGL_NO_DISPLAY;
        s->win = nullptr;
        return false;
    }
    if (eglMakeCurrent(s->dpy, s->surface, s->surface, s->ctx) != EGL_TRUE) {
        err = "上下文激活失败";
        eglDestroyContext(s->dpy, s->ctx);
        eglDestroySurface(s->dpy, s->surface);
        eglTerminate(s->dpy);
        s->ctx = EGL_NO_CONTEXT;
        s->surface = EGL_NO_SURFACE;
        s->dpy = EGL_NO_DISPLAY;
        s->win = nullptr;
        return false;
    }
    if (!setupGl(s, err)) {
        eglMakeCurrent(s->dpy, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
        eglDestroyContext(s->dpy, s->ctx);
        eglDestroySurface(s->dpy, s->surface);
        eglTerminate(s->dpy);
        s->ctx = EGL_NO_CONTEXT;
        s->surface = EGL_NO_SURFACE;
        s->dpy = EGL_NO_DISPLAY;
        s->win = nullptr;
        return false;
    }
    // The render thread takes the context over, this thread releases it first
    eglMakeCurrent(s->dpy, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
    ANativeWindow_acquire(s->win);
    // A fresh attach primes the frame clock again instead of measuring the gap since the last one
    s->lastFrame = std::chrono::steady_clock::time_point{};
    s->running = true;
    s->worker = std::thread(renderLoop, s);
    return true;
}

void detach(Scene *s) {
    if (s == nullptr) return;
    // Waits for an attach that is still building the context, otherwise the teardown would run
    // against a half built pipeline and the render thread could present into a dropped surface
    std::lock_guard<std::mutex> life(s->lifeMu);
    if (s->ctx == EGL_NO_CONTEXT && s->dpy == EGL_NO_DISPLAY) {
        // Nothing was ever built, only a stale window reference can be left behind
        if (s->win != nullptr) {
            ANativeWindow_release(s->win);
            s->win = nullptr;
        }
        return;
    }
    s->running = false;
    if (s->worker.joinable()) s->worker.join();
    s->glInfo.clear();
    if (s->ctx != EGL_NO_CONTEXT && s->surface != EGL_NO_SURFACE) {
        eglMakeCurrent(s->dpy, s->surface, s->surface, s->ctx);
        if (s->vbo != 0) glDeleteBuffers(1, &s->vbo);
        if (s->iboTri != 0) glDeleteBuffers(1, &s->iboTri);
        if (s->iboEdge != 0) glDeleteBuffers(1, &s->iboEdge);
        if (s->vboHelp != 0) glDeleteBuffers(1, &s->vboHelp);
        if (!s->texIds.empty()) glDeleteTextures(static_cast<GLsizei>(s->texIds.size()),
                                                 s->texIds.data());
        if (s->whiteTex != 0) glDeleteTextures(1, &s->whiteTex);
        if (s->lit.id != 0) glDeleteProgram(s->lit.id);
        if (s->flatProg.id != 0) glDeleteProgram(s->flatProg.id);
        if (s->helpProg.id != 0) glDeleteProgram(s->helpProg.id);
        eglMakeCurrent(s->dpy, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
    }
    s->vbo = s->iboTri = s->iboEdge = s->vboHelp = 0;
    s->texIds.clear();
    s->whiteTex = 0;
    s->lit.id = s->flatProg.id = s->helpProg.id = 0;
    if (s->dpy != EGL_NO_DISPLAY && s->surface != EGL_NO_SURFACE) {
        eglDestroySurface(s->dpy, s->surface);
    }
    if (s->dpy != EGL_NO_DISPLAY && s->ctx != EGL_NO_CONTEXT) {
        eglDestroyContext(s->dpy, s->ctx);
    }
    if (s->dpy != EGL_NO_DISPLAY) eglTerminate(s->dpy);
    s->surface = EGL_NO_SURFACE;
    s->ctx = EGL_NO_CONTEXT;
    s->dpy = EGL_NO_DISPLAY;
    // The reference taken at attach is dropped once the surface is gone
    if (s->win != nullptr) {
        ANativeWindow_release(s->win);
        s->win = nullptr;
    }
}

void resize(Scene *s, int width, int height) {
    if (s == nullptr || width <= 0 || height <= 0) return;
    std::lock_guard<std::mutex> life(s->lifeMu);
    {
        std::lock_guard<std::mutex> lk(s->mu);
        s->width = width;
        s->height = height;
        s->dirty = true;
    }
    // The window reference is owned by the lifecycle lock, a resize racing detach must not touch it
    if (s->win != nullptr) {
        ANativeWindow_setBuffersGeometry(s->win, width, height, WINDOW_FORMAT_RGBA_8888);
    }
}

void orbit(Scene *s, float dx, float dy) {
    if (s == nullptr) return;
    std::lock_guard<std::mutex> lk(s->mu);
    s->view.yaw += dx * 0.01f;
    s->view.pitch += dy * 0.01f;
    if (s->view.pitch > 1.45f) s->view.pitch = 1.45f;
    if (s->view.pitch < -1.45f) s->view.pitch = -1.45f;
    s->dirty = true;
}

void zoom(Scene *s, float scale) {
    if (s == nullptr) return;
    std::lock_guard<std::mutex> lk(s->mu);
    s->view.zoomFactor *= scale;
    if (s->view.zoomFactor < 0.15f) s->view.zoomFactor = 0.15f;
    if (s->view.zoomFactor > 6.f) s->view.zoomFactor = 6.f;
    s->dirty = true;
}

void tools(Scene *s, bool grid, bool axes, bool plane, bool wire, bool clip, float clipPos,
           float explode, bool flat, int bgArgb, int gridDiv) {
    if (s == nullptr) return;
    std::lock_guard<std::mutex> lk(s->mu);
    s->view.grid = grid;
    s->view.axes = axes;
    s->view.plane = plane;
    s->view.wire = wire;
    s->view.clip = clip;
    s->view.clipPos = clipPos < 0.f ? 0.f : (clipPos > 1.f ? 1.f : clipPos);
    s->view.explode = explode < 0.f ? 0.f : (explode > 1.f ? 1.f : explode);
    s->view.flat = flat;
    s->view.bgArgb = bgArgb;
    // The grid division only takes effect when it differs, the render thread picks it up
    s->view.gridDiv = model_scene::normGridDiv(gridDiv);
    s->dirty = true;
}

void reset(Scene *s) {
    if (s == nullptr) return;
    std::lock_guard<std::mutex> lk(s->mu);
    s->view.yaw = 0.62f;
    s->view.pitch = 0.42f;
    s->view.zoomFactor = 1.f;
    s->dirty = true;
}

void anim(Scene *s, bool play, bool loopFlag, float seek) {
    if (s == nullptr) return;
    std::lock_guard<std::mutex> lk(s->mu);
    s->view.animPlay = play;
    s->view.animLoop = loopFlag;
    // A negative seek means none is pending, the frame pass consumes it once
    if (seek >= 0.f) s->view.animSeek = seek > 1.f ? 1.f : seek;
    s->dirty = true;
}

std::string animInfo(Scene *s) {
    if (s == nullptr) {
        return "{\"clips\":0,\"name\":\"\",\"duration\":0,\"time\":0,\"playing\":false}";
    }
    return model_scene::animJson(s->data);
}

std::string stats(Scene *s) {
    if (s == nullptr) return "{\"yaw\":0,\"pitch\":0,\"dist\":0,\"frames\":0}";
    model_scene::View v;
    {
        std::lock_guard<std::mutex> lk(s->mu);
        v = s->view;
    }
    return model_scene::viewJson(s->data, v, s->frames.load(std::memory_order_relaxed));
}
std::string info(Scene *s) {
    if (s == nullptr) return "{\"ok\":false,\"err\":\"场景为空\"}";
    std::string gl;
    std::string glErr;
    {
        std::lock_guard<std::mutex> lk(s->mu);
        gl = s->glInfo;
    }
    {
        std::lock_guard<std::mutex> lk(s->errMu);
        glErr = s->glErr;
    }
    const std::string err = s->err.empty() ? glErr : s->err;
    std::string out = "{";
    out += "\"ok\":";
    out += err.empty() && !gl.empty() ? "true" : "false";
    out += ",\"engine\":\"" + s->engine + "\"";
    out += ",\"gl\":\"" + gl + "\"";
    out += ",\"tris\":" + std::to_string(s->data.mesh.triangles());
    out += ",\"parts\":" + std::to_string(s->data.mesh.parts.size());
    out += ",\"skipped\":" + std::to_string(s->data.mesh.skipped);
    // Decoded base colour textures, the host logs it to tell a textured model from a flat one
    out += ",\"texs\":" + std::to_string(s->data.mesh.textures.size());
    out += ",\"err\":\"" + err + "\"";
    out += "}";
    return out;
}

} // namespace model_gl