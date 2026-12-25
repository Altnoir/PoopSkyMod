#version 150

in vec3 Position;
in vec2 UV0;
in vec3 Normal;

uniform mat4 SkyProjection;
uniform vec3 ViewLight;
uniform vec3 ViewCoreCenter;
uniform float InverseRadiusScale;

out float faceLight;
out vec2 texCoord;
out float ringDepth;
out vec3 projectedOffset;

void main() {
    // Project onto the same sky tangent plane as the vortices, keeping the
    // original height for depth ordering between the frame and the two rings.
    float depth = dot(Position - ViewCoreCenter, ViewCoreCenter);
    vec3 offset = Position - ViewCoreCenter - depth * ViewCoreCenter;
    ringDepth = depth * InverseRadiusScale;
    projectedOffset = offset * InverseRadiusScale;
    vec4 clip = SkyProjection * vec4(ViewCoreCenter + offset, 1.0);
    // The fragment shader assigns depth inside the sky's depth range.
    clip.z = clip.w;
    gl_Position = clip;
    texCoord = UV0;
    faceLight = max(0.0, dot(normalize(Normal), ViewLight));
}
