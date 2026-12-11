#version 150

in vec3 Position;
in vec2 UV0;
in vec3 Normal;

uniform mat4 SkyProjection;
uniform vec3 ViewLight;

out float faceLight;
out vec2 texCoord;
out vec3 viewPosition;

void main() {
    vec4 clip = SkyProjection * vec4(Position, 1.0);
    // The fragment shader assigns depth inside the sky's depth range.
    clip.z = clip.w;
    gl_Position = clip;
    texCoord = UV0;
    viewPosition = Position;
    faceLight = max(0.0, dot(normalize(Normal), ViewLight));
}
