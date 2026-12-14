#version 150

#moj_import <poopsky:void_black_hole_geometry.glsl>
#moj_import <poopsky:penrose_depth.glsl>
#moj_import <poopsky:void_noise.glsl>

uniform float Phase;
uniform vec2 RingScale;
in vec3 gasCoord;
in vec3 projectedOffset;
in float ringDepth;
flat in float seed;
out vec4 fragColor;

void main() {
    // Front streams emerge from the sphere, rear streams from its silhouette.
    float gap = length(vec4(projectedOffset * RingScale.y, min(ringDepth, 0.0))) * DISK_PROJECTION_SCALE
              - HORIZON_RADIUS * PENROSE_HORIZON_SCALE;
    float edge = max(fwidth(gap), 0.0001);
    vec2 crossSection = gasCoord.xy;
    float t = gasCoord.z;
    if (gap <= 0.0 || dot(crossSection, crossSection) > 1.0) {
        discard;
    }

    // The constant-phase fronts travel from the rim (t=0) into the membrane.
    // Periodic coordinates keep every wisp continuous at the six-second wrap.
    float travel = t * 10.0 - 4.0 * Phase + seed;
    vec2 wind = vec2(cos(travel), sin(travel));
    vec2 p = crossSection;
    float curl = noise(vec2(3.2 * p.x, 1.8 * p.y) + 0.84 * wind + seed);
    p.x += (curl - 0.5) * 0.39;
    p.y += 0.16 * wind.y;
    float mist = noise(vec2(7.0 * p.x, 3.0 * p.y) + wind + 1.3 * curl);
    float plume = exp2(-5.2 * dot(p,p)) * (0.16 + 0.54 * mist);
    float threads = 0.0;
    for (int i = 0; i < 3; i++) {
        float a = float(i) * 2.094395 + 0.5 * travel;
        vec2 center = vec2(0.42 * sin(a), 0.30 * cos(a)) * (1.0 - 0.60 * t);
        vec2 d = p - center;
        float pulse = 0.58 + 0.42 * cos(travel + float(i) * 2.1);
        threads += exp2(-dot(d,d) * 90.0) * pulse;
    }
    float gather = smoothstep(0.52, 1.0, t);
    vec3 gold = mix(vec3(1.0, 0.38, 0.095), vec3(1.0, 0.80, 0.52), t);
    vec3 light = mix(gold, vec3(0.68, 0.39, 1.0), gather) * plume;
    light += mix(vec3(1.0, 0.73, 0.35), vec3(0.93, 0.82, 1.0), gather) * threads * (0.66 + mist);
    light += vec3(0.55, 0.18, 0.98) * exp2(-6.0 * dot(p,p) - 24.0 * (1.0 - t));
    float fade = smoothstep(0.0, edge, gap) * smoothstep(0.0, 0.27, t)
               * (1.0 - smoothstep(0.54, 1.0, dot(crossSection, crossSection)));
    gl_FragDepth = penroseDepth(ringDepth);
    fragColor = vec4(light * fade * 0.46, 1.0);
}
