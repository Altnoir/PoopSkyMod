#version 150

#moj_import <minecraft:projection.glsl>
const float LensRadius = 1.2;
#moj_import <minecraft:fog.glsl>

uniform sampler2D SceneColor;
uniform sampler2D SceneDepth;

in vec3 ray;
flat in vec3 center;
out vec4 fragColor;

#moj_import <poopsky:black_hole_field.glsl>

void main() {
    vec3 direction = normalize(ray);
    float closest = dot(center, direction);
    vec3 impact = closest * direction - center;
    float radius = length(impact);
    if (closest <= 0.05 || radius >= LensRadius) discard;

    float original = texelFetch(SceneDepth, ivec2(gl_FragCoord.xy), 0).r;
    float strength = fieldInfluence(center, direction, original) * fieldVisibility(length(center));
    if (strength <= 0.0) discard;
    float taper = 1.0 - smoothstep(0.65, LensRadius, radius);
    // The sphere may be hidden behind a nearby wall. Keep the wall continuous
    // through its projected center and bound the deflection at the horizon.
    float bend = 0.65 * 0.65 / max(radius * radius, 0.45 * 0.45) * taper * strength;
    vec3 deflected = center + impact * (1.0 - bend);
    vec4 clip = ProjMat * vec4(deflected, 1.0);
    if (clip.w <= 0.05) discard;

    vec2 size = vec2(textureSize(SceneDepth, 0));
    vec2 source = (clip.xy / clip.w * 0.5 + 0.5) * size;
    vec2 margin = min(source, size - source);
    vec2 offset = (source - gl_FragCoord.xy) * smoothstep(1.0, 10.0, min(margin.x, margin.y));
    if (dot(offset, offset) < 0.0025) discard;
    vec2 pixel = gl_FragCoord.xy + offset;

    // Guard all four color taps against pulling distant foreground silhouettes into view.
    ivec2 p = clamp(ivec2(pixel - 0.5), ivec2(0), ivec2(size) - 2);
    float depth = min(min(texelFetch(SceneDepth, p, 0).r, texelFetch(SceneDepth, p + ivec2(1, 0), 0).r),
                      min(texelFetch(SceneDepth, p + ivec2(0, 1), 0).r, texelFetch(SceneDepth, p + ivec2(1, 1), 0).r));
    float visible = fieldInfluence(center, normalize(deflected), depth);
    if (visible <= 0.0) discard;
    pixel = gl_FragCoord.xy + offset * visible;

    gl_FragDepth = original;
    fragColor = vec4(textureLod(SceneColor, pixel / size, 0.0).rgb, 1.0);
}
