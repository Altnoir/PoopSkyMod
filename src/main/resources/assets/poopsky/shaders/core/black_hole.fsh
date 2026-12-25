#version 150

#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

#moj_import <minecraft:fog.glsl>
#moj_import <poopsky:black_hole_rim.glsl>

#ifdef SAMPLE_OPAQUE_DEPTH
uniform sampler2D OpaqueDepth;
const float LensRadius = 1.2;
#endif

in vec3 surfacePosition;
flat in vec3 eyePosition;
flat in float opening;

out vec4 fragColor;

const float HORIZON_RADIUS = 0.45;
const float RIM_WIDTH = 0.05;

#ifdef SAMPLE_OPAQUE_DEPTH
#moj_import <poopsky:black_hole_field.glsl>
#endif

void main() {
    vec3 direction = normalize(surfacePosition - eyePosition);
    float eyeDistance = length(eyePosition);
    float pixelWidth = clamp(eyeDistance * max(length(dFdx(direction)), length(dFdy(direction))), 0.0001, 0.075);
    float closest = -dot(eyePosition, direction);
    float impact = length(eyePosition + direction * closest);
    float gap = impact - HORIZON_RADIUS;
    bool inside = eyeDistance < HORIZON_RADIUS;
    if (!inside && (closest < 0.0 || gap >= RIM_WIDTH + 0.5 * pixelWidth)) {
        discard;
    }

    float halfChord = sqrt(max(0.0, HORIZON_RADIUS * HORIZON_RADIUS - impact * impact));
    float hitDistance = inside ? closest + halfChord : closest - halfChord;
    vec4 rim = inside ? vec4(0.0) : sampleBlackHoleRim(gap, pixelWidth, RIM_WIDTH);
    float shadow = inside ? 1.0 : clamp(0.5 - gap / pixelWidth, 0.0, 1.0);
    float opacity = min(1.0, shadow + rim.a);
    if (opacity <= 0.0) {
        discard;
    }

    // Use the sphere surface for depth so walls can occlude the hole within the proxy box.
    vec4 view = ModelViewMat * vec4(direction * hitDistance, 1.0);
    view.z = min(view.z, -0.05);
    vec4 clip = ProjMat * view;
    gl_FragDepth = clamp(0.5 * (clip.z / clip.w) + 0.5, 0.0, 1.0);
    fragColor = apply_fog(vec4(rim.rgb * (rim.a / opacity), opacity), hitDistance, hitDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
#ifdef BEHIND_TRANSLUCENT
    {
        // GREATER selects pixels covered by the pack's final depth. Reject solid occluders.
        float opaque = texelFetch(OpaqueDepth, ivec2(gl_FragCoord.xy), 0).r;
        if (gl_FragDepth >= opaque) discard;
        fragColor.a *= 0.53;
    }
#elif defined(SAMPLE_OPAQUE_DEPTH)
    if (opening > 0.0) {
        float depth = texelFetch(OpaqueDepth, ivec2(gl_FragCoord.xy), 0).r;
        if (depth < gl_FragDepth) {
            vec3 center = (ModelViewMat * vec4(-eyePosition, 1.0)).xyz;
            float influence = fieldInfluence(center, normalize(view.xyz), depth) * fieldVisibility(eyeDistance);
            if (influence <= 0.0) discard;
            fragColor.a *= opening * influence;
            gl_FragDepth = depth;
        }
    }
#endif
}
