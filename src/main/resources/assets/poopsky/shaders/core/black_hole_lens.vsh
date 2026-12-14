#version 150

in vec3 Position;
in vec4 Color;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float LensRadius;

out vec3 ray;
flat out vec3 center;

void main() {
    vec3 offset = (2.0 * Color.rgb - 1.0) * LensRadius;
    vec4 view = ModelViewMat * vec4(Position, 1.0);
    center = view.xyz - mat3(ModelViewMat) * offset;
    ray = view.xyz;
    gl_Position = ProjMat * view;
}
