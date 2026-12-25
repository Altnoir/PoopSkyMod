layout(std140) uniform RingParameters {
    mat4 SkyProjection;
    vec4 LightAndRadius;
    vec3 ViewCoreCenter;
};
#define ViewLight LightAndRadius.xyz
#define InverseRadiusScale LightAndRadius.w
