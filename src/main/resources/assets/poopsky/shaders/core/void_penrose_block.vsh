#version 150

in vec3 Position;
in vec2 UV0;
in vec3 Normal;

uniform mat4 SkyProjection;
uniform vec3 ViewLight;

out float faceLight;
out vec2 texCoord;

void main() {
    vec4 clip = SkyProjection * vec4(Position, 1.0);
    // Give the shell its own depth ordering just in front of the background sky.
    clip.z = clip.w - 0.000008;
    gl_Position = clip;
    texCoord = UV0;
    faceLight = max(0.0, dot(normalize(Normal), ViewLight));
}
