#version 150

#moj_import <poopsky:black_hole_rim.glsl>
#moj_import <poopsky:void_black_hole_geometry.glsl>

uniform sampler2D Sampler0;
uniform vec3 ViewCoreCenter;
uniform float InverseRadiusScale;

in float faceLight;
in vec2 texCoord;
in vec3 viewPosition;
out vec4 fragColor;

const float SKY_DEPTH_NEAR = 1.0 - 1.0 / 32768.0;
const float SKY_DEPTH_FAR = 1.0 - 1.0 / 1048576.0;

void main() {
    float distanceToShell = length(viewPosition);
    vec3 ray = viewPosition / distanceToShell;
    float closest = dot(ray, ViewCoreCenter);
    float perpendicularSquared = dot(ViewCoreCenter, ViewCoreCenter) - closest * closest;
    float radius = DISK_PROJECTION_SCALE * InverseRadiusScale * sqrt(max(perpendicularSquared, 0.0)) / max(closest, 0.04);
    float pixelWidth = max(fwidth(radius), 0.0001);
    vec4 texel = texture(Sampler0, texCoord);
    if (texel.a < 0.5) {
        discard;
    }

    vec3 shell = texel.rgb * mix(0.68, 1.0, faceLight);
    float rimGap = radius - HORIZON_RADIUS;
    if (rimGap < RIM_WIDTH + 0.5 * pixelWidth) {
        // Compare the real shell position with the front of the sphere, before the sky depth remapping.
        float tangentRadius = HORIZON_RADIUS / (DISK_PROJECTION_SCALE * InverseRadiusScale);
        float sphereRadiusSquared = tangentRadius * tangentRadius / (1.0 + tangentRadius * tangentRadius);
        float coreFront = closest - sqrt(max(sphereRadiusSquared - perpendicularSquared, 0.0));
        if (distanceToShell > coreFront) {
            float outside = clamp(0.5 + rimGap / pixelWidth, 0.0, 1.0);
            vec4 rim = sampleBlackHoleRim(rimGap, pixelWidth, RIM_WIDTH);
            float gold = min(rim.a, outside);
            shell = shell * (outside - gold) + rim.rgb * gold;
        }
    }
    // Reserve the last depth values for the sky while ordering the rotating shell by view depth.
    float shellDepth = clamp(-viewPosition.z * 0.5, 0.0, 1.0);
    gl_FragDepth = mix(SKY_DEPTH_NEAR, SKY_DEPTH_FAR, shellDepth);
    fragColor = vec4(shell, texel.a);
}
