#version 120

varying vec2 lyca_uv;

void main() {
    gl_Position = ftransform();
    lyca_uv = gl_MultiTexCoord0.xy;
}
