#version 150

#moj_import <fog.glsl>
#moj_import <poopsky:black_hole_lens.glsl>

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float GameTime;
uniform float VisualScale;
uniform float LensRadius;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in vec3 surfacePosition;
flat in vec3 eyePosition;

out vec4 fragColor;

const float EMISSION_RADIUS = 0.50;
const float HORIZON_RADIUS = 0.112;
const float DISK_INNER_RADIUS = 0.138;
const float DISK_OUTER_RADIUS = 0.48;
const float TAU = 6.2831853;
const int MAX_STEPS = 64;

vec3 diskColor(vec3 position, vec3 direction, float radius, float spiral, float orbitPhase) {
    float flow = sin(4.0 * spiral - 4.0 * orbitPhase + radius * 24.0);
    float ribbons = sin(9.0 * spiral - 13.0 * orbitPhase + radius * 97.0 + 1.7 * flow);
    float filaments = 0.67 + 0.13 * flow + 0.20 * ribbons;
    vec3 tangent = vec3(-position.z, 0.0, position.x) / radius;
    float approaching = dot(tangent, -direction);
    float heat = 1.0 - smoothstep(0.16, 0.41, radius);
    float temperature = clamp(0.12 + heat * 0.94 + approaching * 0.22, 0.0, 1.0);
    vec3 copper = vec3(0.87, 0.20, 0.035);
    vec3 gold = vec3(1.0, 0.96, 0.75);
    return mix(copper, gold, temperature) * filaments * (0.89 + 0.22 * approaching);
}

float nearestHorizonPoint(BlackHoleRay ray, float low, float high) {
    // Distance along the original ray bounds the grazing region even after the transverse deflection.
    for (int i = 0; i < 10; i++) {
        float middle = 0.5 * (low + high);
        if (dot(blackHolePoint(ray, middle), blackHoleTangent(ray, middle)) < 0.0) {
            low = middle;
        } else {
            high = middle;
        }
    }
    return 0.5 * (low + high);
}

float firstHorizonHit(BlackHoleRay ray, float high) {
    float low = max(ray.entry, ray.closest - HORIZON_RADIUS);
    for (int i = 0; i < 8; i++) {
        float middle = 0.5 * (low + high);
        vec3 point = blackHolePoint(ray, middle);
        if (dot(point, point) > HORIZON_RADIUS * HORIZON_RADIUS) {
            low = middle;
        } else {
            high = middle;
        }
    }
    return high;
}

void main() {
    vec3 direction = normalize(surfacePosition - eyePosition);
    BlackHoleRay ray;
    if (!traceBlackHoleRay(eyePosition, direction, LensRadius / VisualScale,
                          blackHoleStrength(length(eyePosition) * VisualScale), ray)) {
        discard;
    }

    float distanceAlongRay = max(ray.entry, ray.closest - EMISSION_RADIUS);
    float end = min(ray.exit, ray.closest + EMISSION_RADIUS);
    float rimDistance = 0.0;
    float rimOpacity = 0.0;
    vec3 rimColor = vec3(1.0, 0.94, 0.78);
    bool captured = false;
    const float RIM_OUTER = HORIZON_RADIUS + 0.016;
    float nearStart = max(ray.entry, ray.closest - RIM_OUTER);
    float nearEnd = min(ray.exit, ray.closest + RIM_OUTER);
    if (nearStart <= nearEnd && dot(ray.impact, ray.impact) < 0.34 * 0.34) {
        rimDistance = nearestHorizonPoint(ray, nearStart, nearEnd);
        vec3 rimPoint = blackHolePoint(ray, rimDistance);
        float rimGap = length(rimPoint) - HORIZON_RADIUS;
        if (rimGap <= 0.0) {
            captured = true;
            end = firstHorizonHit(ray, rimDistance);
        } else {
            float observerSide = clamp(eyePosition.y / 0.06, -1.0, 1.0);
            float exposedRim = smoothstep(-0.080, 0.010, rimPoint.y * observerSide);
            rimOpacity = mix(0.12, 0.99, exposedRim) * (1.0 - smoothstep(0.003, 0.016, rimGap));
            float hot = 1.0 - smoothstep(0.002, 0.011, rimGap);
            rimColor = mix(vec3(1.0, 0.69, 0.32), vec3(1.0, 0.97, 0.85), hot);
        }
    }

    vec3 accumulated = vec3(0.0);
    vec3 firstHitPosition = vec3(0.0);
    float opacity = 0.0;
    float firstHit = -1.0;
    float orbitPhase = GameTime * 144.0 * TAU;

    for (int stepIndex = 0; stepIndex < MAX_STEPS; stepIndex++) {
        if (distanceAlongRay >= end || opacity > 0.995) {
            break;
        }

        if (rimOpacity > 0.0 && distanceAlongRay >= rimDistance - 0.00001) {
            // Insert the rim at its grazing point so foreground plasma can cover it naturally.
            float contribution = (1.0 - opacity) * rimOpacity;
            accumulated += contribution * rimColor;
            opacity += contribution;
            if (firstHit < 0.0 && opacity > 0.034) {
                firstHit = rimDistance;
                firstHitPosition = blackHolePoint(ray, rimDistance);
            }
            rimOpacity = 0.0;
        }

        float stepLength = min(end - distanceAlongRay,
                               clamp(length(blackHolePoint(ray, distanceAlongRay)) * 0.17, 0.011, 0.029));
        if (rimOpacity > 0.0) {
            stepLength = min(stepLength, rimDistance - distanceAlongRay);
        }
        float sampleDistance = distanceAlongRay + 0.5 * stepLength;
        vec3 samplePos = blackHolePoint(ray, sampleDistance);
        float height = abs(samplePos.y);
        if (height < 0.10) {
            float diskRadiusSquared = dot(samplePos.xz, samplePos.xz);
            if (diskRadiusSquared > DISK_INNER_RADIUS * DISK_INNER_RADIUS
                    && diskRadiusSquared < DISK_OUTER_RADIUS * DISK_OUTER_RADIUS) {
                float diskRadius = sqrt(diskRadiusSquared);
                float innerEdge = smoothstep(DISK_INNER_RADIUS, 0.187, diskRadius);
                float outerEdge = 1.0 - smoothstep(0.29, DISK_OUTER_RADIUS, diskRadius);
                float angle = atan(samplePos.z, samplePos.x);
                float spiral = angle + 2.6 * log(diskRadius / DISK_INNER_RADIUS);
                float arm = 0.5 + 0.5 * sin(2.0 * (spiral - orbitPhase) + 0.65 * sin(angle));
                // The spiral thickens the disk locally while keeping its midplane horizontal.
                float coreHeight = height / (0.009 + diskRadius * (0.042 + 0.033 * arm));
                float haloHeight = height / (0.026 + diskRadius * 0.064);
                float core = (0.65 + 0.62 * arm) * exp(-coreHeight * coreHeight);
                float halo = 0.10 * exp(-haloHeight * haloHeight);
                float verticalEdge = 1.0 - smoothstep(0.065, 0.10, height);
                float density = 75.0 * innerEdge * outerEdge * verticalEdge * (core + halo);
                float contribution = (1.0 - opacity) * (1.0 - exp(-density * stepLength));
                vec3 sampleDirection = normalize(blackHoleTangent(ray, sampleDistance));
                accumulated += contribution * diskColor(samplePos, sampleDirection, diskRadius, spiral, orbitPhase);
                opacity += contribution;
                if (firstHit < 0.0 && opacity > 0.034) {
                    firstHit = sampleDistance;
                    firstHitPosition = samplePos;
                }
            }
        }

        distanceAlongRay += stepLength;
    }

    if (captured) {
        if (firstHit < 0.0) {
            firstHit = end;
            firstHitPosition = blackHolePoint(ray, end);
        }
        opacity = 1.0;
    }

    if (firstHit < 0.0) {
        discard;
    }

    // The bent ray can travel farther than the volume is deep, so project its actual first visible sample.
    float hitDistance = firstHit * VisualScale;
    vec4 view = ModelViewMat * vec4((firstHitPosition - eyePosition) * VisualScale, 1.0);
    view.z = min(view.z, -0.05);
    vec4 clip = ProjMat * view;
    gl_FragDepth = clamp(0.5 * (clip.z / clip.w) + 0.5, 0.0, 1.0);
    fragColor = linear_fog(vec4(accumulated / opacity, opacity), hitDistance, FogStart, FogEnd, FogColor);
}
