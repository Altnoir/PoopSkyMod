#moj_import <poopsky:black_hole_rim.glsl>
#moj_import <poopsky:void_black_hole_geometry.glsl>

uniform float GameTime;
uniform float OpeningProgress;
uniform float InverseRadiusScale;
uniform vec3 CoreDirection;
uniform float DiskEdge;

in vec3 skyDirection;
out vec4 fragColor;

const float OPENING_SECONDS = 7.5;
const float STREAM_START = 0.90;
const float HORIZON_START = 2.10;
const float HORIZON_END = 6.30;
const float DISK_START = 2.65;
const float HORIZON_SEED_SCALE = 0.03;
const float TAU = 6.2831853;

#moj_import <poopsky:void_noise.glsl>

float formingDiskDensity(float progress, float band, float phase, float cloud) {
    if (progress >= 1.0) {
        return 1.0;
    }
    float wake = 0.5 + 0.5 * sin(3.0 * phase + 9.0 * band + 4.2 * cloud);
    float onset = 0.53 * band + mix(0.045, 0.19, band) * mix(cloud, wake, 0.50);
    float outer = smoothstep(0.45, 0.82, band);
    float filled = mix(onset + 0.28, 1.0, outer);
    return smoothstep(onset + 0.18 * outer, filled, progress);
}

// Only trim the outer rim. Never rescale the flow field or mask an angular sector.
float remainingGas(float r) {
    if (DiskEdge <= 0.0) return 1.0;
    float margin = min(0.49, 0.11 + 0.40 * (DiskEdge - 1.0));
    return 1.0 - smoothstep(DiskEdge - margin, DiskEdge, r);
}

#moj_import <poopsky:void_black_hole_inflow.glsl>

#moj_import <poopsky:void_black_hole_volume.glsl>

float stars(vec2 p, float density) {
    vec2 grid = p * density;
    vec2 cell = floor(grid);
    float seed = hash(cell + vec2(4.7, 8.9));
    vec2 center = vec2(hash(cell + 2.5), hash(cell - 7.1)) * 0.64 + 0.18;
    float d = length(fract(grid) - center);
    float edge = clamp(length(fwidth(grid)) * 0.5, 0.015, 0.42);
    return smoothstep(0.80, 1.0, seed) * (1.0 - smoothstep(0.0, 0.025 + edge, d)) * min(1.0, 0.11 / edge);
}

vec3 deepSpace(vec2 p) {
    float dust = noise(p * 5.0) * noise(p * 20.0 + 4.0);
    float veil = exp(-11.0 * abs(p.y - 0.38 * p.x + 0.17 + 0.16 * dust));
    vec3 sky = vec3(0.006, 0.006, 0.012) + vec3(0.023, 0.021, 0.044) * dust;
    sky += vec3(0.050, 0.060, 0.091) * dust * veil;
    sky += stars(p, 143.0) * vec3(0.55, 0.66, 0.83) * (0.53 + veil);
    sky += stars(p + 0.64, 54.0) * vec3(0.99, 0.89, 0.74);
    return sky;
}

void main() {
    vec3 direction = normalize(skyDirection);
    float below = -direction.y;
    vec2 backdrop = direction.xz / (1.0 + max(below, 0.0));
    // Match the world-space tangent plane used by the ring and its streams.
    float forward = max(dot(direction, CoreDirection), 0.0);
    vec3 offset = (direction - CoreDirection * forward)
                * (InverseRadiusScale * DISK_PROJECTION_SCALE / max(forward, 0.04));
    float radius = length(offset);
    vec2 p = offset.xz + CoreDirection.xz * (offset.y / (1.0 - CoreDirection.y));
    float pixelWidth = max(fwidth(radius), 0.0001);
    float elapsed = OpeningProgress * OPENING_SECONDS;
    float skyOpacity = smoothstep(0.0, STREAM_START, elapsed) * smoothstep(0.0, 0.13, below);
    if (skyOpacity <= 0.0) discard;

    float holeScale = mix(HORIZON_SEED_SCALE, 1.0, smoothstep(HORIZON_START, HORIZON_END, elapsed));
    if (DiskEdge > 0.0) holeScale *= PENROSE_HORIZON_SCALE;
    float horizonBirth = smoothstep(HORIZON_START, HORIZON_START + 0.18, elapsed);
    float horizonRadius = HORIZON_RADIUS * holeScale;
    float rimGap = radius - horizonRadius;
    float outside = mix(1.0, clamp(0.5 + rimGap / pixelWidth, 0.0, 1.0), horizonBirth);
    float diskProgress = DiskEdge == 1.0 ? 0.0 : clamp((elapsed - DISK_START) / (OPENING_SECONDS - DISK_START), 0.0, 1.0);
    float impact = radius / horizonRadius;
    float pixel = pixelWidth / horizonRadius;

    // Compress the star field tangentially around the shadow. The signed
    // mapping reverses the innermost image and fades out at large radii.
    float lens = horizonBirth * (1.0 - smoothstep(1.0, 3.6, impact));
    float stretch = lens * 1.26 / max(1.0, impact * impact);
    backdrop -= p * (stretch / (InverseRadiusScale * DISK_PROJECTION_SCALE * (1.0 - CoreDirection.y)));
    vec3 scene = deepSpace(backdrop);
    if (diskProgress > 0.0 && DiskEdge == 0.0) {
        // Broad optical glow around the photon orbit, without a full-screen blur.
        scene += vec3(0.13, 0.052, 0.016) * exp(-3.6 * abs(impact - 1.08)) * diskProgress;
    }
    float flowRemaining = 1.0 - clamp((elapsed - STREAM_START) / (OPENING_SECONDS - STREAM_START), 0.0, 1.0);
    float spin = TAU * flowRemaining * flowRemaining;
    float coverage = 0.0;
    vec4 foreground = vec4(0.0, 0.0, 0.0, 1.0);
    if (diskProgress > 0.0 && impact < (DiskEdge > 0.0 ? DiskEdge + 0.17 : 3.45)) {
        vec3 origin = offset / horizonRadius;
        float diskDepth = -origin.y / CoreDirection.y;
        vec2 plane = origin.xz + diskDepth * CoreDirection.xz;
        vec4 gas = sampleVoidGas(origin, plane, pixel, spin, diskProgress);
        coverage = 1.0 - gas.a;
        if (diskDepth < 0.0) foreground = gas;
        else scene = gas.rgb + gas.a * scene;
    }

    if (elapsed > STREAM_START && elapsed < OPENING_SECONDS && radius > 0.0001 && radius < 8.3 * HORIZON_RADIUS) {
        // Follow the disk's XZ rotation while keeping both launch points fixed.
        float azimuth = atan(p.y, p.x) + 2.0 * INFLOW_SOURCE_ANGLE;
        vec3 first = sampleVoidInflow(azimuth, radius, horizonRadius, pixelWidth, elapsed, 2.4);
        vec3 second = sampleVoidInflow(azimuth + 0.5 * TAU, radius, horizonRadius, pixelWidth, elapsed, 8.7);
        scene += (first + second) * mix(1.0, 0.64, coverage);
    }

    scene *= outside;
    if (horizonBirth > 0.0 && impact < 1.7) {
        float gap = max(0.0, impact - 1.0);
        vec3 amber = vec3(1.0, 0.46, 0.14);
        float echo = exp(-abs(gap - 0.064) / max(pixel, 0.007));
        scene += amber * outside * (0.50 * exp(-gap * 26.0) + 0.16 * echo + 0.12 * exp(-gap * 5.0));
        vec4 rim = sampleBlackHoleRim(rimGap, pixelWidth, RIM_WIDTH * holeScale * 0.32);
        scene = mix(scene, rim.rgb, rim.a * horizonBirth);
    }
    fragColor = vec4(foreground.a * scene + foreground.rgb, skyOpacity);
}
