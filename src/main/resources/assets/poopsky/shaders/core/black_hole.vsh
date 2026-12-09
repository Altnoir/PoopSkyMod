#version 150

in vec3 Position;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float VisualScale;
uniform float LensRadius;

out vec3 surfacePosition;
flat out vec3 eyePosition;

void main() {
    vec3 corner = Color.rgb - vec3(0.5);
    float proxySize = 2.0 * LensRadius;
    surfacePosition = corner * (proxySize / VisualScale);
    // The exit faces enclose the influence volume, including rays bent in from outside the visible disk.
    eyePosition = (corner - Position) / VisualScale;
    vec3 expanded = Position + corner * (proxySize - 1.0);
    vec4 view = ModelViewMat * vec4(expanded, 1.0);
    gl_Position = ProjMat * view;
}
