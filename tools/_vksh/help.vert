#version 450
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec4 aCol;
layout(location = 0) out vec4 vCol;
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
    vCol = aCol;
    gl_Position = pc.mvp * vec4(aPos, 1.0);
}