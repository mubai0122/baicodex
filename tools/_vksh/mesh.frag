#version 450
layout(location = 0) in vec3 vNrm;
layout(location = 1) in vec3 vCol;
layout(location = 2) in float vX;
layout(location = 3) in vec2 vUv;
layout(location = 0) out vec4 oCol;
layout(set = 0, binding = 0) uniform sampler2D uTex;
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
    vec3 base = vCol * texture(uTex, vUv).rgb;
    vec3 n = normalize(vNrm);
    vec3 key = normalize(pc.light);
    float wrap = dot(n, key) * 0.5 + 0.5;
    float d = wrap * wrap;
    vec3 fillDir = normalize(vec3(-key.x, -key.y * 0.4, -key.z));
    float f = max(dot(n, fillDir), 0.0) * 0.22;
    float sky = mix(0.14, 0.32, n.y * 0.5 + 0.5);
    vec3 h = normalize(key + vec3(0.0, 0.0, 1.0));
    float s = pow(max(dot(n, h), 0.0), 48.0) * 0.40;
    float k = sky + 0.62 * d + f;
    vec3 col = base * (k + s) + vec3(s * 0.25);
    oCol = vec4(min(col, vec3(1.0)), 1.0);
}