#moj_import <poopsky:void_noise.glsl>

vec2 voidSkyCoordinates(vec3 direction) {
    return direction.xz / (1.0 + max(-direction.y, 0.0));
}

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
