const float VOID_GAS_HALF_HEIGHT = 0.155;
const float VOID_GAS_INNER_RADIUS = HORIZON_RADIUS - 0.048;

struct VoidGasRay {
    float planeRadius;
    float radialSlope;
    float pathScale;
    float azimuth;
    float diskProgress;
    float densityScale;
    float detail;
    float formationSpin;
    float filamentWarp;
    float cloudBank;
};

float voidGasHash(float p) {
    p = fract(p * 0.1031);
    return fract((p * (p + 33.33)) * (p + p));
}

float voidGasNoise(vec3 p) {
    vec3 fraction = fract(p);
    vec3 weight = fraction * fraction * (3.0 - 2.0 * fraction);
    float cell = dot(floor(p), vec3(1.0, 57.0, 113.0));
    vec4 lows = vec4(voidGasHash(cell), voidGasHash(cell + 57.0), voidGasHash(cell + 113.0), voidGasHash(cell + 170.0));
    vec4 highs = vec4(voidGasHash(cell + 1.0), voidGasHash(cell + 58.0), voidGasHash(cell + 114.0), voidGasHash(cell + 171.0));
    vec4 x = mix(lows, highs, weight.x);
    return mix(mix(x.x, x.y, weight.y), mix(x.z, x.w, weight.y), weight.z);
}

// RGB stores emitted radiance and alpha stores extinction per unit length.
vec4 voidGasMaterial(VoidGasRay ray, float radius, float height, bool detailed) {
    float band = clamp((radius - HORIZON_RADIUS) / (DISK_RADIUS - HORIZON_RADIUS), 0.0, 1.0);
    float envelope = (1.0 - smoothstep(DISK_RADIUS - 0.030, DISK_RADIUS, radius))
                   * smoothstep(VOID_GAS_INNER_RADIUS, HORIZON_RADIUS - 0.010, radius)
                   * (1.0 - smoothstep(0.56, 1.0, band))
                   * (1.0 - smoothstep(0.105, VOID_GAS_HALF_HEIGHT, abs(height)));
    if (envelope <= 0.0001) {
        return vec4(0.0);
    }

    // Periodic phases keep the orbital motion continuous when the game's time uniform wraps.
    float azimuth = ray.azimuth + ray.formationSpin * (1.0 - 0.32 * band);
    float spiral = azimuth + 2.65 * log(radius / HORIZON_RADIUS)
                 - TAU * fract(GameTime * 40.0);
    float cloudAngle = spiral + 3.2 * height;
    vec2 orbit = vec2(cos(cloudAngle), sin(cloudAngle));
    float cloud = voidGasNoise(vec3(orbit * 3.7 + vec2(9.0, -5.0) * radius, 22.0 * height + 4.0 * radius));
    float formed = formingDiskDensity(ray.diskProgress, band, spiral, cloud);
    if (formed <= 0.0001) {
        return vec4(0.0);
    }
    float folds = 0.5 + 0.5 * sin(7.0 * spiral + 26.0 * radius + 5.1 * cloud - 7.0 * height);
    // Filaments flare through the layer, keeping their radial detail coherent through its height.
    float filamentRadius = radius / (1.0 - 0.82 * height / DISK_PROJECTION_SCALE)
                         + 0.034 * ray.filamentWarp + 0.018 * (cloud - 0.5);
    float filamentAngle = spiral + 1.70 * height + 0.46 * ray.cloudBank;
    float wisps = 0.5 + 0.5 * sin(11.0 * filamentAngle + 92.0 * filamentRadius + 4.8 * cloud);
    float threads = 0.30 + 0.25 * ray.detail * wisps;
    if (detailed) {
        float filament = 0.5 + 0.5 * sin(13.0 * filamentAngle + 156.0 * filamentRadius + 3.5 * cloud);
        float strand = 0.5 + 0.5 * sin(19.0 * filamentAngle + 292.0 * filamentRadius + 2.0 * folds);
        threads = mix(threads, 0.08 + 0.55 * filament * filament + 0.16 * strand + 0.21 * wisps, ray.detail);
    }

    float ridgeHeight = 0.041 * (cloud - 0.5) + 0.019 * (folds - 0.5);
    float bodyHeight = (height - ridgeHeight) / mix(0.032, 0.052, band);
    float hazeHeight = (height + 0.6 * ridgeHeight) / mix(0.063, 0.102, band);
    float innerHeat = 1.0 - smoothstep(0.06, 0.22, band);
    float body = (11.0 + 8.4 * innerHeat) * exp2(-bodyHeight * bodyHeight)
               * (0.15 + 0.77 * cloud + 0.62 * folds + 0.70 * threads);
    float haze = 2.65 * exp2(-hazeHeight * hazeHeight) * (0.15 + 0.85 * cloud);

    vec3 gold = mix(vec3(1.0, 0.83, 0.41), vec3(0.74, 0.49, 0.19), smoothstep(0.57, 1.0, band));
    vec3 hot = mix(vec3(1.0, 0.92, 0.67), vec3(1.0, 0.98, 0.90), innerHeat);
    vec3 color = mix(gold, hot, 1.0 - smoothstep(0.03, 0.57, band));
    float heat = 0.54 + 0.33 * cloud + 0.18 * folds + 0.26 * threads + 0.19 * innerHeat + 0.24 * ray.cloudBank;
    float density = envelope * formed * ray.densityScale * (body + haze);
    vec3 radiance = mix(gold * (0.72 + 0.26 * folds), color * heat, body / max(body + haze, 0.0001));
    return vec4(radiance, density);
}

// A half interval concentrates samples toward the midplane while integrating actual path length.
vec4 integrateVoidGas(VoidGasRay ray, float nearHeight, float farHeight, bool detailed) {
    vec4 light = vec4(0.0, 0.0, 0.0, 1.0);
    if (nearHeight <= farHeight) {
        return light;
    }
    int steps = detailed ? 12 : 6;
    float height = nearHeight;
    bool foreground = nearHeight > 0.0;
    for (int i = 0; i < steps; i++) {
        float fraction = float(i + 1) / float(steps);
        float spacing = foreground ? 1.0 - (1.0 - fraction) * (1.0 - fraction) : fraction * fraction;
        float nextHeight = mix(nearHeight, farHeight, spacing);
        float sampleHeight = 0.5 * (height + nextHeight);
        vec4 material = voidGasMaterial(ray, ray.planeRadius - ray.radialSlope * sampleHeight, sampleHeight, detailed);
        float transmittance = exp(-material.a * (height - nextHeight) * ray.pathScale);
        light.rgb += light.a * (1.0 - transmittance) * material.rgb;
        light.a *= transmittance;
        if (light.a < 0.015) {
            break;
        }
        height = nextHeight;
    }
    return light;
}

void sampleVoidGas(vec3 direction, float planeRadius, float holeScale, float pixelWidth,
                   float diskProgress, float formationSpin, out vec4 foreground, out vec4 background) {
    foreground = vec4(0.0, 0.0, 0.0, 1.0);
    background = foreground;
    float pathScale = 1.0 / -direction.y;
    float radialSlope = length(direction.xz) * pathScale;
    // The camera sky ray moves toward smaller radii as it rises above the midplane.
    float firstHeight = min(VOID_GAS_HALF_HEIGHT, (planeRadius - VOID_GAS_INNER_RADIUS) / radialSlope);
    float lastHeight = max(-VOID_GAS_HALF_HEIGHT, (planeRadius - DISK_RADIUS) / radialSlope);
    if (firstHeight <= lastHeight) {
        return;
    }

    float densityScale = 1.0 - smoothstep(DISK_RADIUS - 0.052, DISK_RADIUS, planeRadius);
    float detail = 1.0 - smoothstep(0.005, 0.015, pixelWidth / holeScale);
    bool detailed = planeRadius < mix(HORIZON_RADIUS, DISK_RADIUS, 0.78);
    float azimuth = atan(direction.z, direction.x);
    float band = clamp((planeRadius - HORIZON_RADIUS) / (DISK_RADIUS - HORIZON_RADIUS), 0.0, 1.0);
    float orbitalPhase = azimuth + formationSpin * (1.0 - 0.32 * band)
                       + 2.65 * log(planeRadius / HORIZON_RADIUS) - TAU * fract(GameTime * 40.0);
    vec2 orbit = vec2(cos(orbitalPhase), sin(orbitalPhase));
    // Coherent disturbances through the column break up the filaments at two scales.
    float filamentWarp = noise(orbit * 12.0 + planeRadius * vec2(49.0, -16.0)) - 0.5;
    float cloudBank = noise(orbit * 4.5 + planeRadius * vec2(17.0, 6.0)) - 0.5;
    VoidGasRay ray = VoidGasRay(planeRadius, radialSlope, pathScale, azimuth, diskProgress,
                              densityScale, detail, formationSpin, filamentWarp, cloudBank);
    foreground = integrateVoidGas(ray, firstHeight, max(0.0, lastHeight), detailed);
    if (foreground.a >= 0.015) {
        background = integrateVoidGas(ray, min(0.0, firstHeight), lastHeight, detailed);
    }
}
