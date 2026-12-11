#version 150

in vec3 Position;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 surfacePosition;
flat out vec3 eyePosition;

void main() {
    surfacePosition = (2.0 * Color.rgb - vec3(1.0)) * 0.5625;
    eyePosition = surfacePosition - Position;
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
}
