#version 150

in vec3 Position;

#moj_import <poopsky:void_sky_parameters.glsl>

out vec3 skyDirection;

void main() {
    gl_Position = vec4(Position, 1.0);
    skyDirection = (InverseSkyMatrix * vec4(Position.xy, 0.0, 1.0)).xyz;
}
