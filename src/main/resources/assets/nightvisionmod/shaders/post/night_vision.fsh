#version 330

// Thermal-style colormap. Per-pixel luminance is gamma-warped and then
// mapped through a 4-stop palette: deep blue -> blue -> cyan -> yellow
// -> red. Runs after a lightmap mixin lifts NightVisionEffectIntensity
// to 1.0 and NightVisionColor to white, so unlit caves still arrive at
// this pass with non-zero luminance and read as deep blue (visible,
// thermally cold) rather than degenerate to black.
//
// The original linear ramp pushed mid-luminance straight to yellow,
// which made caves and shaded walls read warm. Gamma > 1 holds the low
// half of the input range in the blue band; only direct sources
// (torches, lava, sun) reach yellow / red.

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec4 pix = texture(InSampler, texCoord);
    vec3 pixcol = pix.rgb;
    // terrain.fsh writes alpha 0.94 at ore-mask pixels; everything
    // else (including entity pixels) writes 1.0. Bloom preserves
    // alpha. This sentinel is the ONLY signal that distinguishes
    // ore terrain from mob bodies, so we use it to gate the natural-
    // hue bypass below. An earlier saturation/warmHue heuristic
    // bypassed mob pixels too (zombies/creepers/bats), making them
    // render as their raw natural color instead of warm via the
    // colormap.
    bool isOrePixel = pix.a < 0.99;

    // "Heat score". Two terms, with warmHue dominant.
    //
    //   warmHue    — brightness-INVARIANT. Fraction of total RGB energy
    //                in the red channel, remapped so balanced=0 and
    //                red-dominant=1. A texel like (0.8, 0.1, 0.1)
    //                reads warmHue=1.0 whether it's the bright top
    //                face of a redstone block or the dim side face;
    //                the proportions are identical.
    //
    //   brightness — max(R, G). Provides shape/visibility for non-warm
    //                pixels. Critically gated by (1-warmHue) below so
    //                it cannot push a warm-hued pixel into a different
    //                palette band based on cardinal-shading darkening.
    //
    // This means the same-hue top and side faces of any warm block
    // (lava, redstone, fire, magma) map to the same `t`, eliminating
    // the orange-vs-red mismatch caused by per-face Color multipliers.
    float total = pixcol.r + pixcol.g + pixcol.b + 0.001;
    float redFraction = pixcol.r / total;                      // 0..1
    float warmHue = clamp((redFraction - 0.33) * 3.0, 0.0, 1.0);

    float brightness = max(pixcol.r, pixcol.g);
    float coolFill = brightness * 0.5 * (1.0 - warmHue);

    float t = clamp(warmHue + coolFill, 0.0, 1.0);

    // Ore-bypass: render the natural pixel color when terrain.fsh
    // tagged this pixel as an ore speck via the alpha sentinel.
    // Coal-synthetic-amber pixels are tagged too, but their warmHue
    // (~0.7) is high enough that we still want them on the colormap
    // path so they read as a warm signal. Re-gate on warmHue<0.6 to
    // keep cool ores natural while sending coal amber through the
    // colormap.
    bool naturalHue = isOrePixel && warmHue < 0.6;

    // 4-stop palette. Stops are unevenly spaced so most of the
    // luminance range maps to blue/cyan, and the warm stops occupy the
    // top ~30% only.
    vec3 c0 = vec3(0.02, 0.05, 0.35);  //  t=0.00  deep blue (cold floor)
    vec3 c1 = vec3(0.10, 0.40, 0.95);  //  t=0.45  bright blue
    vec3 c2 = vec3(0.20, 0.95, 0.95);  //  t=0.70  cyan
    vec3 c3 = vec3(1.00, 0.95, 0.10);  //  t=0.88  yellow
    vec3 c4 = vec3(1.00, 0.10, 0.05);  //  t=1.00  red (hot)

    vec3 tc;
    if (t < 0.45) {
        tc = mix(c0, c1, t / 0.45);
    } else if (t < 0.70) {
        tc = mix(c1, c2, (t - 0.45) / 0.25);
    } else if (t < 0.88) {
        tc = mix(c2, c3, (t - 0.70) / 0.18);
    } else {
        tc = mix(c3, c4, (t - 0.88) / 0.12);
    }

    fragColor = vec4(naturalHue ? pixcol : tc, 1.0);
}
