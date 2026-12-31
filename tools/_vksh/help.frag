#version 450
layout(location = 0) in vec4 vCol;
layout(location = 0) out vec4 oCol;
void main() {
    oCol = vCol;
}