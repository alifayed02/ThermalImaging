#version 330

// Threshold-additive bloom — "NVG overload" pass.
//
// The reference one-pass shader is *subtractive* (high-pass edge filter)
// and was built for 2D scenes where the majority of pixels are dark, so
// `original - blur*intensity` only knocks out flat-bright regions and
// leaves edges. In our case the night-vision lightmap lift makes the
// entire framebuffer bright, so subtractive bloom wipes everything to
// zero and the tint pass paints uniform green over nothing.
//
// What we want for "harder to see in bright environments" is the
// opposite operation: pixels above a brightness threshold get smeared
// into their neighbors and *added* to the source. Sunlight and torches
// then bloom out and wash detail; caves stay readable.
//
// BloomParams.x  threshold   — only pixels with max(rgb) above this contribute
// BloomParams.y  spread      — kernel pixel step (radius = spread * 4)
// BloomParams.z  intensity   — how strongly the bloom adds to the source
// BloomParams.w  unused

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform BloomConfig {
    vec4 BloomParams;
};

#define bloom_threshold  BloomParams.x
#define bloom_spread     BloomParams.y
#define bloom_intensity  BloomParams.z

in vec2 texCoord;
out vec4 fragColor;

void main() {
    // Preserve the center pixel's alpha — terrain.fsh writes 0.94
    // for ore-mask pixels as a sentinel that the next post-effect
    // pass (night_vision.fsh) reads to bypass its warm colormap.
    vec4 sourceTex = texture(InSampler, texCoord);
    vec3 source = sourceTex.rgb;
    vec2 texel = bloom_spread / InSize;

    vec3 bloom = vec3(0.0);
    for (int j = -4; j <= 4; ++j) {
        for (int i = -4; i <= 4; ++i) {
            vec3 c = texture(InSampler, texCoord + vec2(i, j) * texel).rgb;
            vec3 bright = max(c - vec3(bloom_threshold), vec3(0.0));
            bloom += bright;
        }
    }
    bloom /= 81.0;

    fragColor = vec4(source + bloom * bloom_intensity, sourceTex.a);
}
