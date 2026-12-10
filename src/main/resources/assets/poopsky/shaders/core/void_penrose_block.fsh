#version 150

uniform sampler2D Sampler0;

in float faceLight;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec4 texel = texture(Sampler0, texCoord);
    if (texel.a < 0.5) {
        discard;
    }
    fragColor = vec4(texel.rgb * mix(0.68, 1.0, faceLight), texel.a);
}
