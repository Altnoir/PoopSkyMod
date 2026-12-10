float integratedBlackHoleRim(float gap, float core, float outer) {
    // Integrate the solid core and its falloff so a subpixel rim keeps its geometric width.
    float feather = outer - core;
    float t = clamp((gap - core) / feather, 0.0, 1.0);
    return clamp(gap, 0.0, core) + feather * (t - t * t * t * (1.0 - 0.5 * t));
}

vec4 sampleBlackHoleRim(float gap, float pixelWidth, float rimWidth) {
    float profileScale = 0.028 / rimWidth;
    float low = (gap - 0.5 * pixelWidth) * profileScale;
    float high = (gap + 0.5 * pixelWidth) * profileScale;
    float profilePixelWidth = pixelWidth * profileScale;
    float coveredWidth = integratedBlackHoleRim(high, 0.006, 0.028)
                       - integratedBlackHoleRim(low, 0.006, 0.028);
    if (coveredWidth <= 0.0) {
        return vec4(0.0);
    }

    float hot = (integratedBlackHoleRim(high, 0.004, 0.020)
               - integratedBlackHoleRim(low, 0.004, 0.020)) / coveredWidth;
    vec3 gold = mix(vec3(1.0, 0.69, 0.32), vec3(1.0, 0.97, 0.85), clamp(hot, 0.0, 1.0));
    return vec4(gold, min(1.0, coveredWidth / profilePixelWidth));
}
