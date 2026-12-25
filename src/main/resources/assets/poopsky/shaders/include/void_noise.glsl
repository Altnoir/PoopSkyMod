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
