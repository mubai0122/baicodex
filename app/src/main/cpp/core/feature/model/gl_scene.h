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

// Native preview pipeline of the model viewer: one EGL surface, one directional lit mesh and the
// display helpers the drawer toggles. The tier only changes the requested GL context version, the
// shading path is the same on both so a glb renders the same on the two tiers.
struct ANativeWindow;

namespace model_gl {

// Opaque scene handle, owned by the JNI shell
struct Scene;

// Loads the model behind path and prepares a scene on the tier engine ("opengl" or "openes"),
// a null handle means the mesh could not be decoded and the host has to stay on the page.
// gridDiv is the stored division count of the ground grid, rounded into its allowed even range.
Scene *open(const std::string &path, const std::string &engine, int fov, int distPct, int gridDiv);

// Releases every resource, the surface must already be detached
void close(Scene *s);

// Creates the GL surface on the given window and starts the render thread,
// an empty error means the pipeline is drawing
bool attach(Scene *s, ANativeWindow *win, int width, int height, std::string &err);

// Stops the render thread and drops the GL surface, the scene stays alive for a later attach
void detach(Scene *s);

// New viewport size, the next frame picks it up
void resize(Scene *s, int width, int height);

// Orbit the camera by a pixel delta, the drag gesture of the host
void orbit(Scene *s, float dx, float dy);

// Dolly the camera, scale > 1 moves away
void zoom(Scene *s, float scale);

// Display switches of the drawer, the same names the page reads from its apply hook
void tools(Scene *s, bool grid, bool axes, bool plane, bool wire, bool clip, float clipPos,
           float explode, bool flat, int bgArgb, int gridDiv);
// Restores the default camera angle and distance
void reset(Scene *s);

// Timeline control of the first animation clip: play switch, loop switch and a pending seek as a
// fraction of the clip, negative when there is none. A model without clips ignores the call.
void anim(Scene *s, bool play, bool loop, float seek);

// JSON the host poll reads for the timeline: clips, name, duration, time, playing
std::string animInfo(Scene *s);


// JSON the host logs and probes: ok, engine, gl, tris, parts, skipped, err
std::string info(Scene *s);
// Live camera and frame counter: yaw, pitch, dist, frames. The host compass and its frame rate
// panel poll this once per second, so it takes no lifecycle lock and only reads atomics and the
// mutex protected camera state.
std::string stats(Scene *s);

} // namespace model_gl