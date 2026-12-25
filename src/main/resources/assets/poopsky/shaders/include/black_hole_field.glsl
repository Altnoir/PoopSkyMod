// The lens and the horizon must agree on which part of a foreground
// surface is close enough to bend away from the silhouette.
float fieldInfluence(vec3 center, vec3 direction, float depth) {
    float viewZ = ProjMat[3][2] / (2.0 * depth - 1.0 + ProjMat[2][2]);
    float closest = dot(center, direction);
    float distanceAlongRay = min(closest, viewZ / -direction.z);
    float separation = length(center - distanceAlongRay * direction);
    return 1.0 - smoothstep(LensRadius, LensRadius + 0.5, separation);
}

float fieldVisibility(float distanceToHole) {
    float nearFade = smoothstep(0.50, 0.98, distanceToHole);
    float farFade = 1.0 - smoothstep(20.0, 32.0, distanceToHole);
    float fog = smoothstep(FogRenderDistanceStart, max(FogRenderDistanceStart + 0.001, FogRenderDistanceEnd), distanceToHole);
    return nearFade * farFade * (1.0 - fog);
}
