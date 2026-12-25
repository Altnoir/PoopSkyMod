#version 150

#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

in vec3 Position;
in vec4 Color;

#ifdef SAMPLE_OPAQUE_DEPTH
uniform sampler2D OpaqueDepth;
const float LensRadius = 1.2;
#endif

out vec3 surfacePosition;
flat out vec3 eyePosition;
flat out float opening;

#ifdef SAMPLE_OPAQUE_DEPTH
float exposed(vec3 point) {
    vec4 clip = ProjMat * vec4(point, 1.0);
    if (clip.w <= 0.05) return 0.0;
    vec3 uvz = clip.xyz / clip.w * 0.5 + 0.5;
    if (any(lessThan(uvz.xy, vec2(0.0))) || any(greaterThanEqual(uvz.xy, vec2(1.0)))) return 0.0;
    return step(uvz.z, textureLod(OpaqueDepth, uvz.xy, 0.0).r);
}

// Test the disc as a whole. An inverted background sample inside the horizon
// cannot tell us whether the horizon itself is visible around a nearby edge.
float discOpening(vec3 center) {
    float distanceToHole = length(center);
    if (LensRadius <= 0.0 || distanceToHole <= 0.5 || distanceToHole >= 32.0) return 0.0;
    if (exposed(center) > 0.0) return 1.0;
    vec3 axis = center / distanceToHole;
    vec3 up = abs(axis.y) < 0.95 ? vec3(0, 1, 0) : vec3(1, 0, 0);
    vec3 right = normalize(cross(axis, up));
    up = cross(right, axis);
    float count = 0.0;
    const int samples = 16;
    for (int i = 0; i < samples; ++i) {
        float angle = 6.2831853 * float(i) / float(samples);
        count += exposed(center + 0.44 * (cos(angle) * right + sin(angle) * up));
    }
    return smoothstep(0.0, 5.0, count);
}

#endif

void main() {
    surfacePosition = (2.0 * Color.rgb - vec3(1.0)) * 0.5625;
    eyePosition = surfacePosition - Position;
#ifdef SAMPLE_OPAQUE_DEPTH
    opening = discOpening((ModelViewMat * vec4(-eyePosition, 1.0)).xyz);
#else
    opening = 0.0;
#endif
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
}
