#version 450
layout(location = 0) in vec4 vCol;
layout(location = 1) in float vX;
layout(location = 0) out vec4 oCol;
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
    if (pc.clip > 0.5 && vX > pc.clipX) discard;
    oCol = vCol;
}