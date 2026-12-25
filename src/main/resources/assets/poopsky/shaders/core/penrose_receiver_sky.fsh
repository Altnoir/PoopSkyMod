#version 150

#moj_import <poopsky:void_space.glsl>

in vec2 texCoord0;
out vec4 fragColor;

void main() {
    // A fixed 70-degree view straight down. The sky stays behind the rotating construction preview.
    vec2 plane = (1.0 - 2.0 * texCoord0) * tan(radians(35.0));
    vec3 ray = normalize(vec3(plane.x, -1.0, plane.y));
    fragColor = vec4(deepSpace(voidSkyCoordinates(ray)), 1.0);
}
