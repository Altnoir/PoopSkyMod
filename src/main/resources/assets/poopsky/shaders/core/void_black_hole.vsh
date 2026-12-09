#version 150

in vec3 Position;

uniform mat4 InverseSkyMatrix;

out vec3 skyDirection;

void main() {
    gl_Position = vec4(Position, 1.0);
    skyDirection = (InverseSkyMatrix * gl_Position).xyz;
}
