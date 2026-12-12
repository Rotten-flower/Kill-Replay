#version 150

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 scene = texture(DiffuseSampler, texCoord).rgb;
    float luminance = dot(scene, vec3(0.2126, 0.7152, 0.0722));
    vec3 color = mix(vec3(luminance), scene, 0.70);
    color = color * vec3(0.94, 0.99, 1.025) + (1.0 - luminance) * vec3(0.007, 0.012, 0.018);
    vec2 centered = (texCoord - 0.5) * 2.0;
    float edge = smoothstep(0.24, 1.72, dot(centered, centered));
    fragColor = vec4(clamp(color * (1.0 - 0.36 * edge), 0.0, 1.0), 1.0);
}
