#version 150

uniform float GameTime;

in vec3 skyDirection;
out vec4 fragColor;

const float HORIZON_RADIUS = 0.33;
const float DISK_RADIUS = 0.79;
const float LENS_RADIUS = 0.88;
const float DISK_PROJECTION_SCALE = 1.28;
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

float gasTexture(float angle, float radius) {
    float spiral = angle + 3.4 * log(max(radius / HORIZON_RADIUS, 1.0));
    vec2 orbit = vec2(cos(spiral), sin(spiral));
    // Higher radial frequencies stretch the gas into curved filaments around the horizon.
    float flow = noise(orbit * 5.0 + vec2(radius * 17.0, radius * 9.0));
    float strands = noise(orbit * 15.0 + vec2(radius * 145.0 + flow * 2.8, radius * 33.0));
    float wisps = noise(orbit * 38.0 + vec2(radius * 255.0, radius * 106.0));
    return smoothstep(0.18, 0.84, 0.30 * flow + 0.54 * strands + 0.16 * wisps);
}

float rotatingGas(float angle, float radius) {
    // Shear the pattern in radius and crossfade overlapping cycles to hide the reset.
    float speed = pow(HORIZON_RADIUS / max(radius, HORIZON_RADIUS), 1.5);
    float cycle = GameTime * 40.0;
    float a = fract(cycle);
    float b = fract(cycle + 0.5);
    float mixWeight = abs(2.0 * a - 1.0);
    return mix(gasTexture(angle - a * TAU * speed, radius), gasTexture(angle - b * TAU * speed, radius), mixWeight);
}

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
    vec2 p = direction.xz * (DISK_PROJECTION_SCALE / max(below, 0.04));
    float radius = length(p);
    float edge = clamp(fwidth(radius), 0.001, 0.02);
    if (below <= 0.0) {
        discard;
    }
    if (radius <= HORIZON_RADIUS - edge) {
        fragColor = vec4(0.0, 0.0, 0.0, 1.0);
        return;
    }

    float outsideHorizon = smoothstep(HORIZON_RADIUS - edge, HORIZON_RADIUS + edge, radius);
    if (radius < LENS_RADIUS) {
        float lens = 1.0 - smoothstep(HORIZON_RADIUS, LENS_RADIUS, radius);
        vec2 radial = p / radius;
        vec2 deflection = mix(radial, vec2(-radial.y, radial.x), 0.29 * lens);
        backdrop -= deflection * (0.074 * lens * lens);
    }

    float haze = noise(backdrop * 4.5) * noise(backdrop * 16.0 + 4.0);
    vec3 scene = mix(vec3(0.018, 0.012, 0.046), vec3(0.105, 0.047, 0.166), haze);
    scene += stars(backdrop, 112.0) * vec3(0.64, 0.59, 1.0)
           + stars(backdrop + 0.64, 63.0) * vec3(0.72, 0.86, 1.0);

    if (radius < DISK_RADIUS) {
        float dist = max(radius - HORIZON_RADIUS, 0.0);
        float band = dist / (DISK_RADIUS - HORIZON_RADIUS);
        float gas = rotatingGas(atan(p.y, p.x), radius);
        float diskFade = 1.0 - smoothstep(0.39, 1.0, band);
        float brightness = (0.26 + 0.83 * gas) * (1.0 - 0.52 * band) * diskFade;
        vec3 color = mix(vec3(1.0, 0.89, 0.65), vec3(1.0, 0.39, 0.060), smoothstep(0.01, 0.48, band));
        color = mix(color, vec3(0.49, 0.069, 0.036), smoothstep(0.30, 0.96, band));

        float rimOffset = (dist - 0.012) / max(0.011, edge);
        float rim = exp(-rimOffset * rimOffset) * (0.20 + 0.17 * gas);
        scene = scene * (1.0 - 0.88 * diskFade) + color * brightness + vec3(1.0, 0.91, 0.70) * rim;
    }

    fragColor = vec4(scene * outsideHorizon, smoothstep(0.0, 0.13, below));
}
