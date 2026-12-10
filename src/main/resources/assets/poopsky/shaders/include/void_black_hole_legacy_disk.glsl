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

void compositeLegacyDisk(vec2 p, float radius, float holeScale, float diskProgress,
                         float formationSpin, inout vec3 scene, out float diskCoverage) {
    diskCoverage = 0.0;
    if (diskProgress > 0.0 && radius < DISK_RADIUS * holeScale) {
        float diskRadius = radius / holeScale;
        float band = max(diskRadius - HORIZON_RADIUS, 0.0) / (DISK_RADIUS - HORIZON_RADIUS);
        float angle = atan(p.y, p.x) + formationSpin * (1.0 - 0.32 * band);
        float gas = rotatingGas(angle, diskRadius);
        float phase = angle + 3.4 * log(max(diskRadius / HORIZON_RADIUS, 1.0)) - TAU * fract(GameTime * 40.0);
        diskCoverage = formingDiskDensity(diskProgress, band, phase, gas);
        float diskOpacity = diskCoverage * (1.0 - smoothstep(0.39, 1.0, band));
        float brightness = (0.26 + 0.83 * gas) * (1.0 - 0.52 * band) * diskOpacity;
        vec3 color = mix(vec3(1.0, 0.89, 0.65), vec3(1.0, 0.39, 0.060), smoothstep(0.01, 0.48, band));
        color = mix(color, vec3(0.49, 0.069, 0.036), smoothstep(0.30, 0.96, band));

        scene = scene * (1.0 - 0.88 * diskOpacity) + color * brightness;
    }
}
