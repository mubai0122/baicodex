#version 450
layout(location = 0) in vec3 aPos;
layout(location = 3) in vec3 aDir;
layout(location = 0) out vec4 vCol;
layout(location = 1) out float vX;
layout(push_constant) uniform PC {
    mat4 mvp;
    vec4 color;
    float explode;
    float span;
    float clip;
    float clipX;
    vec3 light;
    float pad;
} pc;
void main() {
    vec3 p = aPos + aDir * (pc.explode * pc.span * 0.9);
    vX = p.x;
    vCol = pc.color;
    gl_Position = pc.mvp * vec4(p, 1.0);
}