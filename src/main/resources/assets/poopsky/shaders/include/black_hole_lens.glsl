struct BlackHoleRay {
    vec3 direction;
    vec3 impact;
    float closest;
    float entry;
    float exit;
    float softenedImpact;
    float gain;
    float entryRoot;
    float entrySlope;
};

// Integrate the softened central field along rays through the disk and near the horizon.
bool traceBlackHoleRay(vec3 eye, vec3 direction, float radius, float strength, out BlackHoleRay ray) {
    float closest = -dot(eye, direction);
    vec3 impact = eye + direction * closest;
    float impactSquared = dot(impact, impact);
    float radiusSquared = radius * radius;
    float extentSquared = radiusSquared - impactSquared;
    if (extentSquared <= 0.0) {
        return false;
    }

    float extent = sqrt(extentSquared);
    float exit = closest + extent;
    if (exit <= 0.0) {
        return false;
    }

    float entry = max(0.0, closest - extent);
    float entryOffset = entry - closest;
    float softenedImpact = impactSquared + 0.01;
    float entryRoot = sqrt(softenedImpact + entryOffset * entryOffset);
    float falloff = extentSquared / radiusSquared;
    // Turn the weaker outer rays gradually, while preserving the inner rays that shape the bright arc.
    float outer = smoothstep(0.36, 0.73, sqrt(impactSquared) / radius);
    float gain = strength * mix(0.24, 0.058, outer) * falloff * falloff * falloff / softenedImpact;
    ray = BlackHoleRay(direction, impact, closest, entry, exit, softenedImpact, gain, entryRoot, entryOffset / entryRoot);
    return true;
}

vec3 blackHolePoint(BlackHoleRay ray, float distance) {
    float offset = distance - ray.closest;
    float integrated = sqrt(ray.softenedImpact + offset * offset) - ray.entryRoot
                     - (distance - ray.entry) * ray.entrySlope;
    return ray.direction * offset + ray.impact * (1.0 - ray.gain * integrated);
}

vec3 blackHoleTangent(BlackHoleRay ray, float distance) {
    float offset = distance - ray.closest;
    float integrated = offset * inversesqrt(ray.softenedImpact + offset * offset) - ray.entrySlope;
    return ray.direction - ray.impact * (ray.gain * integrated);
}

float blackHoleStrength(float distance) {
    return clamp((32.0 - distance) / 8.0, 0.0, 1.0);
}
