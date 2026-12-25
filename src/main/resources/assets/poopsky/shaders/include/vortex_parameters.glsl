layout(std140) uniform VortexParameters {
    mat4 SkyProjection;
    mat4 RingTransform;
    vec2 RingScale;
    float Phase;
    float DiskEdge;
};
