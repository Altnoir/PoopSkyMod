const float INFLOW_SOURCE_ANGLE = 0.358771;
const float INFLOW_ATTACHMENT_START = INFLOW_SOURCE_ANGLE + 1.75;
const float INFLOW_TANGENT_ANGLE = INFLOW_SOURCE_ANGLE + 5.02;
const float INFLOW_ARC_END = INFLOW_TANGENT_ANGLE + 0.55;
const float INFLOW_MOUTH_START = INFLOW_SOURCE_ANGLE - 0.20;
const float INFLOW_PROJECTION_LIMIT = 0.24;
const float INFLOW_TRAVEL_SECONDS = HORIZON_START - STREAM_START;
// A quarter turn changes the golden spiral's radius by the golden ratio.
const float GOLDEN_INFLOW_RATE = 0.306348963;
const float INFLOW_SOURCE_RADIUS = 5.60 * HORIZON_RADIUS;
const float INFLOW_INNER_HALF_WIDTH = 0.05 * HORIZON_RADIUS;

vec2 inflowCenterline(float angle, float horizonRadius) {
    if (angle >= INFLOW_TANGENT_ANGLE) {
        return vec2(horizonRadius, 0.0);
    }

    float spiralRadius = INFLOW_SOURCE_RADIUS * exp(-GOLDEN_INFLOW_RATE * (angle - INFLOW_SOURCE_ANGLE));
    // Spread the adjustment to the growing horizon across the inner turn, with continuous curvature at both ends.
    float span = INFLOW_TANGENT_ANGLE - INFLOW_ATTACHMENT_START;
    float remaining = min((INFLOW_TANGENT_ANGLE - angle) / span, 1.0);
    float spiralWeight = remaining * remaining * remaining * (10.0 + remaining * (6.0 * remaining - 15.0));
    float t = 1.0 - remaining;
    float weightSlope = -30.0 * t * t * remaining * remaining / span;
    return vec2(mix(horizonRadius, spiralRadius, spiralWeight),
                weightSlope * (spiralRadius - horizonRadius) - GOLDEN_INFLOW_RATE * spiralRadius * spiralWeight);
}

vec3 sampleVoidInflow(float azimuth, float radius, float horizonRadius, float pixelWidth, float elapsed, float seed) {
    // Wide fans can overlap the angular ends of the centerline before the tangent projection.
    float firstAngle = INFLOW_MOUTH_START - INFLOW_PROJECTION_LIMIT;
    float angle = firstAngle + mod(azimuth - firstAngle, TAU);
    if (angle >= INFLOW_ARC_END + INFLOW_PROJECTION_LIMIT) {
        return vec3(0.0);
    }

    vec2 centerline = inflowCenterline(angle, horizonRadius);
    float radialGap = radius - centerline.x;
    float slope = centerline.y / centerline.x;
    if (abs(radialGap) * inversesqrt(1.0 + slope * slope) > 2.16 * HORIZON_RADIUS + pixelWidth) {
        return vec3(0.0);
    }

    // Project onto the local tangent, then measure to the curve to keep tight bends from smearing radially.
    float offsetAngle = clamp(radialGap * centerline.y / dot(centerline, centerline), -INFLOW_PROJECTION_LIMIT, INFLOW_PROJECTION_LIMIT);
    float nearestAngle = clamp(angle + offsetAngle, INFLOW_MOUTH_START, INFLOW_ARC_END);
    centerline = inflowCenterline(nearestAngle, horizonRadius);
    float angularGap = 2.0 * sqrt(radius * centerline.x) * sin(0.5 * (angle - nearestAngle));
    float across = sign(radialGap) * length(vec2(radius - centerline.x, angularGap));
    float distanceToEnd = (INFLOW_ARC_END - max(angle, nearestAngle)) * centerline.x;
    angle = nearestAngle;
    float radiusInHorizons = centerline.x / HORIZON_RADIUS;
    float outer = smoothstep(2.78, 5.13, radiusInHorizons);
    float middle = smoothstep(1.03, 2.78, radiusInHorizons);
    float halfWidth = mix(mix(INFLOW_INNER_HALF_WIDTH, 0.45 * HORIZON_RADIUS, middle), 1.60 * HORIZON_RADIUS, outer);
    // The contact arc is initially smaller than the incoming ribbon. Taper the ribbon in
    // both directions so the lit cross-section can fit against the growing horizon.
    float tipBlend = smoothstep(INFLOW_TANGENT_ANGLE - 0.98, INFLOW_TANGENT_ANGLE, angle);
    float tipWidth = min(0.55 * INFLOW_INNER_HALF_WIDTH, 0.27 * horizonRadius);
    float tipDensity = smoothstep(0.0, max(2.2 * tipWidth, 1.4 * pixelWidth), distanceToEnd);
    halfWidth = mix(halfWidth, tipWidth * mix(0.24, 1.0, tipDensity), tipBlend);
    float sampleWidth = max(halfWidth, 0.65 * pixelWidth * tipBlend);
    if (tipDensity <= 0.0 || abs(across) > 1.35 * sampleWidth + pixelWidth) {
        return vec3(0.0);
    }

    float travel = clamp((angle - INFLOW_SOURCE_ANGLE) / (INFLOW_ARC_END - INFLOW_SOURCE_ANGLE), 0.0, 1.0);
    float emittedAt = elapsed - INFLOW_TRAVEL_SECONDS * travel;
    float secondsLeft = OPENING_SECONDS - elapsed;
    float closing = max(0.0, 1.0 - secondsLeft / INFLOW_TRAVEL_SECONDS);
    // Ease in the closing motion so the curved tails remain readable during disk growth.
    float tailProgress = closing * closing;
    float tailScale = 1.0 - tailProgress;
    float tailDistance = max(0.0, secondsLeft - INFLOW_TRAVEL_SECONDS)
                       + INFLOW_TRAVEL_SECONDS * (travel - tailProgress);
    float cross = across / sampleWidth;
    float detailWidth = min(0.23, pixelWidth / sampleWidth);
    float fan = max(outer, 0.65 * middle);
    float density = 0.0;
    float mist = 0.0;
    for (int strand = 0; strand < 5; strand++) {
        float lane = float(strand);
        float identity = seed + 19.1 * lane;
        float pulse = noise(vec2(7.7 * emittedAt, identity));
        float fray = noise(vec2(13.1 * emittedAt + 0.9 * cross, identity + 4.2));
        float launch = STREAM_START + 0.055 * hash(vec2(identity, 3.0));
        // Keep the frayed ends as they retract, converging at the rim when the disk finishes.
        float strandTail = tailDistance - tailScale * 0.20 * hash(vec2(identity, 7.0));
        float feather = tailScale * (0.075 + 0.12 * fray);
        float supply = smoothstep(launch, launch + 0.10, emittedAt) * smoothstep(0.0, feather, strandTail);
        float mouth = smoothstep(INFLOW_MOUTH_START, INFLOW_SOURCE_ANGLE + 0.09 * pulse, angle);
        float offset = (lane - 2.0) * mix(0.08, 0.34, fan) + (pulse - 0.5) * (0.06 + 0.13 * fan);
        float width = mix(0.57, 0.13 + 0.10 * fray, fan);
        float distance = abs(cross - offset);
        float body = 1.0 - smoothstep(width * 0.24, width + detailWidth, distance);
        float halo = 1.0 - smoothstep(width * 0.56, 1.8 * width + detailWidth, distance);
        float threads = noise(vec2(28.0 * emittedAt + 5.7 * (cross - offset), identity + 3.0 * cross));
        density += body * supply * mouth * (0.10 + 0.41 * pulse + 0.26 * fray + 0.27 * threads);
        mist += halo * supply * mouth * (0.27 + 0.36 * pulse);
    }

    vec3 whiteGold = vec3(1.0, 0.94, 0.76);
#ifdef VOID_BLACK_HOLE_LEGACY
    vec3 warmGas = vec3(1.0, 0.49, 0.12);
    vec3 redMist = vec3(0.62, 0.073, 0.037);
#else
    vec3 warmGas = vec3(1.0, 0.72, 0.28);
    vec3 redMist = vec3(0.54, 0.085, 0.046);
#endif
    vec3 bodyColor = mix(whiteGold, warmGas, middle);
    bodyColor = mix(bodyColor, redMist, 0.82 * outer);
    vec3 mistColor = mix(bodyColor, redMist, outer);
    float tipCoverage = tipDensity * halfWidth / sampleWidth;
    return tipCoverage * (bodyColor * (1.0 - exp(-density * mix(0.60, 0.94, fan))) + mistColor * 0.14 * mist);
}
