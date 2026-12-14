#version 150

uniform sampler2D Sampler0;
in float faceLight;
in vec2 texCoord;
in float ringDepth;
in vec3 projectedOffset;
out vec4 fragColor;

#moj_import <poopsky:penrose_depth.glsl>
#moj_import <poopsky:void_black_hole_geometry.glsl>

void main() {
    vec4 texel = texture(Sampler0, texCoord);
    // The sky pass writes no depth. Only the far arc can pass behind the horizon.
    if (ringDepth > 0.0) {
        float radius = length(projectedOffset) * DISK_PROJECTION_SCALE;
        texel.a *= smoothstep(HORIZON_RADIUS * PENROSE_HORIZON_SCALE,
                              RIM_OUTER_RADIUS * PENROSE_HORIZON_SCALE, radius);
    }
    if (texel.a < 0.04) {
        discard;
    }
    float amethyst = smoothstep(0.14, 0.42, texel.b - texel.g);
    float lighting = mix(0.69, 1.0, faceLight) + 0.48 * amethyst;
    gl_FragDepth = penroseDepth(ringDepth);
    fragColor = vec4(texel.rgb * lighting, texel.a);
}
