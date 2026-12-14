#version 150

#moj_import <poopsky:void_black_hole_geometry.glsl>

in vec3 Position;
in vec2 UV0;
uniform mat4 SkyProjection;
uniform mat4 RingTransform;
uniform vec2 RingScale;
uniform float DiskEdge;
uniform float Phase;

out vec3 gasCoord;
out vec3 projectedOffset;
out float ringDepth;
flat out float seed;

void main() {
    // Position encodes lateral offset, slice height and path progress. UV0 is
    // the radial axis of this collector in the rotating octagon.
    float t = Position.z;
    // Start inside the soft outer edge. At completion the photon rim feeds the streams.
    float horizon = HORIZON_RADIUS * PENROSE_HORIZON_SCALE / (DISK_PROJECTION_SCALE * RingScale.x * RingScale.y);
    float source = horizon * max(0.98, DiskEdge - 0.30);
    float u = 1.0 - t;
    float radius = mix(source, 14.48528 / 16.0, t);
    float sweep = mix(0.41, 0.94, clamp(2.06 - DiskEdge, 0.0, 1.0));
    float twist = sweep * u * (0.24 + 0.76 * u);
    vec2 axis = mat2(cos(twist), sin(twist), -sin(twist), cos(twist)) * UV0;
    vec2 lateral = vec2(-axis.y, axis.x);
    // Rotate the cross section with the curve so a wide, tangent intake
    // really gathers gas across the disk edge rather than along the path.
    vec2 tangent = normalize(axis * (14.48528 / 16.0 - source) - lateral * radius * sweep * (0.24 + 1.52 * u));
    vec2 normal = vec2(-tangent.y, tangent.x);
    float width = mix(0.052, 0.158, u) + 0.034 * sin(t * 3.141593);
    float wobble = sin(14.0 * t - 2.0 * Phase + dot(UV0, vec2(3.1, 5.3))) * t * u;
    vec2 point = axis * radius + normal * width * (Position.x + 0.33 * wobble);
    float height = (Position.y + 0.58 * wobble) * width * 0.58;
    vec3 offset = mat3(RingTransform) * vec3(point.x, height, point.y) * RingScale.x;
    vec3 center = RingTransform[3].xyz;
    float depth = dot(offset, center);
    ringDepth = depth * RingScale.y;
    projectedOffset = offset - center * depth;
    vec4 clip = SkyProjection * vec4(center + projectedOffset, 1.0);
    clip.z = clip.w;
    gl_Position = clip;
    gasCoord = Position;
    seed = dot(UV0, vec2(5.31, 2.76));
}
