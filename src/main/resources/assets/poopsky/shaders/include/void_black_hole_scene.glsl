#moj_import <poopsky:black_hole_rim.glsl>

uniform float GameTime;
uniform float OpeningProgress;
uniform float InverseRadiusScale;
uniform int ShowAccretion;

in vec3 skyDirection;
out vec4 fragColor;

const float DISK_PROJECTION_SCALE = 1.28;
// Convert angles from straight down to the tangent-plane coordinates used by the disk.
const float HORIZON_RADIUS = DISK_PROJECTION_SCALE * tan(radians(15.0));
const float RIM_OUTER_RADIUS = DISK_PROJECTION_SCALE * tan(radians(16.2));
const float RIM_WIDTH = RIM_OUTER_RADIUS - HORIZON_RADIUS;
const float DISK_RADIUS = DISK_PROJECTION_SCALE * tan(radians(32.0));
const float LENS_RADIUS = DISK_PROJECTION_SCALE * tan(radians(35.0));
const float OPENING_SECONDS = 7.5;
const float STREAM_START = 0.90;
const float HORIZON_START = 2.10;
const float HORIZON_END = 6.30;
const float DISK_START = 2.65;
const float HORIZON_SEED_SCALE = 0.03;
const float TAU = 6.2831853;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.x, p.y, p.x) * vec3(0.1031, 0.11369, 0.13787));
    q += dot(q, q.yzx + 19.19);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 cell = floor(p);
    vec2 offset = fract(p);
    offset = offset * offset * (3.0 - 2.0 * offset);
    float lower = mix(hash(cell), hash(cell + vec2(1.0, 0.0)), offset.x);
    float upper = mix(hash(cell + vec2(0.0, 1.0)), hash(cell + vec2(1.0)), offset.x);
    return mix(lower, upper, offset.y);
}

float formingDiskDensity(float progress, float band, float phase, float cloud) {
    if (progress >= 1.0) {
        return 1.0;
    }
    // Material parcels acquire density over staggered intervals as they orbit the horizon.
    float wake = 0.5 + 0.5 * sin(3.0 * phase + 9.0 * band + 4.2 * cloud);
    float onset = 0.53 * band + mix(0.045, 0.19, band) * mix(cloud, wake, 0.50);
    return smoothstep(onset, onset + 0.28, progress);
}

#moj_import <poopsky:void_black_hole_inflow.glsl>

#ifdef VOID_BLACK_HOLE_LEGACY
#moj_import <poopsky:void_black_hole_legacy_disk.glsl>
#else
#moj_import <poopsky:void_black_hole_volume.glsl>
#endif

float stars(vec2 p, float density) {
    vec2 grid = p * density;
    vec2 cell = floor(grid);
    float seed = hash(cell + vec2(4.7, 8.9));
    vec2 center = vec2(hash(cell + 2.5), hash(cell - 7.1)) * 0.64 + 0.18;
    float d = length(fract(grid) - center);
    float edge = clamp(length(fwidth(grid)) * 0.5, 0.015, 0.15);
    return smoothstep(0.89, 0.99, seed) * (1.0 - smoothstep(0.010, 0.052 + edge, d));
}

void main() {
    vec3 direction = normalize(skyDirection);
    float below = -direction.y;
    // Stereographic projection covers the whole lower hemisphere without a seam.
    vec2 backdrop = direction.xz / (1.0 + max(below, 0.0));
    // Evaluate the black hole in its original tangent-plane coordinates as the angular radius grows.
    vec2 scaledDirection = direction.xz * InverseRadiusScale;
    vec2 p = scaledDirection * (DISK_PROJECTION_SCALE / max(below, 0.04));
    float radius = length(p);
    float pixelWidth = max(fwidth(radius), 0.0001);
    float elapsed = OpeningProgress * OPENING_SECONDS;
    float skyOpacity = smoothstep(0.0, STREAM_START, elapsed) * smoothstep(0.0, 0.13, below);
    if (skyOpacity <= 0.0) {
        discard;
    }

    // The gas converges on the same tiny radius from which the visible horizon starts growing.
    float holeScale = mix(HORIZON_SEED_SCALE, 1.0, smoothstep(HORIZON_START, HORIZON_END, elapsed));
    float horizonBirth = smoothstep(HORIZON_START, HORIZON_START + 0.18, elapsed);
    float horizonRadius = HORIZON_RADIUS * holeScale;
    float rimWidth = RIM_WIDTH * holeScale;
    float rimGap = radius - horizonRadius;
    float outsideHorizon = mix(1.0, clamp(0.5 + rimGap / pixelWidth, 0.0, 1.0), horizonBirth);
    if (outsideHorizon <= 0.0) {
        fragColor = vec4(0.0, 0.0, 0.0, skyOpacity);
        return;
    }

    float lensRadius = LENS_RADIUS * holeScale;
    if (horizonBirth > 0.0 && radius < lensRadius) {
        float lens = 1.0 - smoothstep(horizonRadius, lensRadius, radius);
        vec2 radial = p / max(radius, 0.0001);
        vec2 deflection = mix(radial, vec2(-radial.y, radial.x), 0.29 * lens);
        backdrop -= deflection * (0.074 * lens * lens * holeScale * horizonBirth);
    }

    float haze = noise(backdrop * 4.5) * noise(backdrop * 16.0 + 4.0);
    vec3 scene = mix(vec3(0.018, 0.012, 0.046), vec3(0.105, 0.047, 0.166), haze);
    scene += stars(backdrop, 112.0) * vec3(0.64, 0.59, 1.0)
           + stars(backdrop + 0.64, 63.0) * vec3(0.72, 0.86, 1.0);

    float diskProgress = ShowAccretion == 0 ? 0.0 : clamp((elapsed - DISK_START) / (OPENING_SECONDS - DISK_START), 0.0, 1.0);
    float flowProgress = clamp((elapsed - STREAM_START) / (OPENING_SECONDS - STREAM_START), 0.0, 1.0);
    float flowRemaining = 1.0 - flowProgress;
    float formationSpin = TAU * flowRemaining * flowRemaining;
    float diskCoverage = 0.0;
#ifdef VOID_BLACK_HOLE_LEGACY
    compositeLegacyDisk(p, radius, holeScale, diskProgress, formationSpin, scene, diskCoverage);
#else
    vec4 foregroundGas = vec4(0.0, 0.0, 0.0, 1.0);

    if (diskProgress > 0.0 && radius < DISK_RADIUS * holeScale) {
        vec4 backgroundGas;
        vec3 gasDirection = normalize(vec3(scaledDirection.x, direction.y, scaledDirection.y));
        sampleVoidGas(gasDirection, radius / holeScale, holeScale, pixelWidth, diskProgress, formationSpin,
                      foregroundGas, backgroundGas);
        scene = backgroundGas.rgb + backgroundGas.a * scene;
        diskCoverage = smoothstep(0.0, 0.68, 1.0 - foregroundGas.a * backgroundGas.a);
    }
#endif

    vec3 streamEmission = vec3(0.0);
    if (elapsed > STREAM_START && elapsed < OPENING_SECONDS && radius > 0.0001 && radius < 8.3 * HORIZON_RADIUS) {
        float azimuth = atan(-p.y, p.x);
        vec3 first = sampleVoidInflow(azimuth, radius, horizonRadius, pixelWidth, elapsed, 2.4);
        vec3 second = sampleVoidInflow(azimuth + 0.5 * TAU, radius, horizonRadius, pixelWidth, elapsed, 8.7);
        streamEmission = (first + second) * mix(1.0, 0.64, diskCoverage);
    }

    // Composite the rim between the rear and foreground gas.
    if (horizonBirth > 0.0 && rimGap < rimWidth + 0.5 * pixelWidth) {
        vec4 rim = sampleBlackHoleRim(rimGap, pixelWidth, rimWidth);
        float rimCoverage = min(rim.a * horizonBirth, outsideHorizon);
        scene = scene * (outsideHorizon - rimCoverage) + rim.rgb * rimCoverage;
    } else {
        scene *= outsideHorizon;
    }
#ifdef VOID_BLACK_HOLE_LEGACY
    fragColor = vec4(scene + streamEmission * outsideHorizon, skyOpacity);
#else
    fragColor = vec4(foregroundGas.a * scene + (foregroundGas.rgb + streamEmission) * outsideHorizon, skyOpacity);
#endif
}
