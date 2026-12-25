const float SKY_DEPTH_NEAR = 1.0 - 1.0 / 32768.0;
const float SKY_DEPTH_FAR = 1.0 - 1.0 / 1048576.0;

float penroseDepth(float depth) {
    // Leave room for the full outer radius when the rings turn edge-on.
    return mix(SKY_DEPTH_NEAR, SKY_DEPTH_FAR, clamp(0.5 + depth / 1.6, 0.0, 1.0));
}
