layout(std140) uniform VoidSkyParameters {
    mat4 InverseSkyMatrix;
    vec4 CoreAndOpening;
    vec4 RadiusAndEdge;
};
#define CoreDirection CoreAndOpening.xyz
#define OpeningProgress CoreAndOpening.w
#define InverseRadiusScale RadiusAndEdge.x
#define DiskEdge RadiusAndEdge.y
