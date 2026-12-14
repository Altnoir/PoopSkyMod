// Differential rotation with a bounded time coordinate. The two advected
// fields overlap at their resets so there is no seam at midnight.
float plasma(vec2 orbit, float r, float phase, float detail) {
    float drift = phase * 4.6 / (r * sqrt(r));
    float spiral = 2.1 * log(r) - drift;
    vec2 winding = mat2(cos(spiral), sin(spiral), -sin(spiral), cos(spiral)) * orbit;
    vec2 flow = winding * (3.8 + 0.9 * r) + vec2(4.0, 1.0) * r;
    float eddy = noise(flow) - 0.5;
    float fold = noise(flow * 2.2 + eddy) - 0.5;
    // Break up long, regular waves with smaller pockets advected with the gas.
    vec2 cells = winding * 21.0 + vec2(13.1, -6.2) * r + 2.4 * fold;
    float curl = noise(cells) - 0.5;
    float froth = noise(cells * 2.28 + 1.2 * curl) - 0.5;
    float warp = r * (0.061 * eddy + 0.031 * fold + 0.014 * curl + 0.006 * froth);
    vec2 trail = winding * 7.5 + vec2(19.0, 7.0) * (r + warp);
    float cloud = noise(trail);
    vec2 wisps = 2.1 * trail + vec2(0.91, -0.48) * cloud + 0.83 * fold;
    float strand = noise(wisps) - 0.5;
    // Narrow ridges of light inside the wide, turbulent density bands.
    float ridge = exp2(-abs(strand) * 6.2);
    float thread = noise(2.3 * wisps + 0.55 * strand);
    float filaments = mix(0.44, ridge * (0.24 + thread) + 0.38 * thread, detail);
    return 0.15 + 0.37 * eddy + 0.25 * fold + 0.18 * curl + 0.115 * froth
         + 0.33 * cloud + 0.30 * filaments;
}

// One sample integrates the optical density of a thin gas layer. Coordinates
// are in shadow radii, in the fixed world XZ plane of the disk.
vec4 gasLayer(vec2 point, float footprint, float thickness, float spin, float progress) {
    float r = length(point);
    float outer = DiskEdge > 0.0 ? DiskEdge : 3.24;
    if (r < 1.06 || r > outer) {
        return vec4(0.0, 0.0, 0.0, 1.0);
    }
    float band = clamp((r - 1.11) / (3.24 - 1.11), 0.0, 1.0);
    vec2 orbit = point / r;
    float angle = atan(orbit.y, orbit.x);
    float cycle = GameTime * 32.0;
    float phase = fract(cycle);
    float detail = 1.0 - smoothstep(0.002, 0.015, footprint);
    float turn = spin * (1.0 - 0.32 * band);
    vec2 uv = mat2(cos(turn), sin(turn), -sin(turn), cos(turn)) * orbit;
    float gas = mix(plasma(uv, r, phase, detail), plasma(uv, r, fract(phase + 0.5), detail),
                    abs(2.0 * phase - 1.0));
    float envelope = smoothstep(1.065, 1.16, r) * (1.0 - smoothstep(0.42, 1.0, band));
    float formed = formingDiskDensity(progress, band, angle + turn + 3.4 * log(r), gas);
    float capture = remainingGas(r);
    float mass = envelope * formed * capture;
    float filament = smoothstep(0.18, 0.85, gas);
    float depth = thickness * mass * (0.35 + 2.2 * filament);
    float transmission = exp(-depth);

    // The approaching side is hotter; the asymmetry vanishes when viewed from above.
    float doppler = dot(orbit, vec2(CoreDirection.z, -CoreDirection.x));
    float power = exp2(-3.64 * band + 1.12 * doppler + 5.85 * (gas - 0.45));
    float heat = clamp(0.77 - 1.39 * band + 0.8 * (gas - 0.5) + 0.18 * doppler, 0.0, 1.0);
    vec3 emission = mix(vec3(0.85, 0.255, 0.067), vec3(1.0, 0.52, 0.19), smoothstep(0.0, 0.44, heat));
    emission = mix(emission, vec3(1.0, 0.92, 0.73), smoothstep(0.34, 0.95, heat));
    vec3 glow = vec3(0.27, 0.117, 0.033) * exp2(-3.0 * band) * mass * min(thickness, 1.0);
    return vec4(emission * power * (1.0 - transmission) + glow, transmission);
}

vec4 sampleVoidGas(vec3 origin, vec2 plane, float pixel, float spin, float progress) {
    float impact = length(origin);
    // Bend the far image around the shadow. At grazing incidence the far
    // disk collapses into a bright arch instead of crossing the shadow.
    float planeRadius = length(plane);
    float inclination = length(CoreDirection.xz);
    float farSide = smoothstep(0.0, 0.15, origin.y);
    float compression = min(planeRadius / max(impact, 0.001), 7.0);
    float bend = 1.12 * farSide * (compression - 1.0);
    // Widen the projected foreground slightly to resolve its thickness at grazing angles.
    float nearSide = smoothstep(0.0, 0.38, -origin.y);
    float r = planeRadius - bend - 0.13 * nearSide * (compression - 1.0);
    if (r < 0.94 || r > 3.44 || (origin.y > 0.0 && impact < 1.0)) {
        return vec4(0.0, 0.0, 0.0, 1.0);
    }
    vec2 point = plane * (r / max(planeRadius, 0.001));
    float footprint = pixel * sqrt(compression);
    // Integrate a thicker photosphere at oblique angles. Two overlapping
    // layers keep the depth parallax without a long per-pixel ray march.
    vec2 slope = CoreDirection.xz / max(-CoreDirection.y, 0.14);
    vec2 height = slope * (0.023 + 0.012 * (r - 1.0)) / (1.0 + farSide * compression);
    float path = min(2.2, 1.0 / -CoreDirection.y);
    vec4 gas = gasLayer(point, footprint, path * 1.1, spin, progress);
    if (inclination > 0.07) {
        vec4 front = gasLayer(point - height, footprint, path * 0.49 * smoothstep(0.07, 0.5, inclination), spin, progress);
        gas = vec4(front.rgb + front.a * gas.rgb, front.a * gas.a);
    }
    // Compress bright filaments to white while preserving amber shadows.
    gas.rgb = 1.0 - exp(-1.95 * gas.rgb);
    return gas;
}
