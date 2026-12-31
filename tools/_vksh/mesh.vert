#version 450
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNrm;
layout(location = 2) in vec3 aCol;
layout(location = 3) in vec3 aDir;
layout(location = 4) in vec2 aUv;
layout(location = 0) out vec3 vNrm;
layout(location = 1) out vec3 vCol;
layout(location = 2) out float vX;
layout(location = 3) out vec2 vUv;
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
    vNrm = aNrm;
    vCol = aCol;
    vUv = aUv;
    gl_Position = pc.mvp * vec4(p, 1.0);
}