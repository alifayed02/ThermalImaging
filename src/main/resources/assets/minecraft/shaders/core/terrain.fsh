#version 330

// Override of vanilla terrain.fsh. When night vision is active and the
// vertex carries an encoded heat tier (set by block_quad_tint.py during
// chunk meshing), add a per-tier warm RGB boost to the framebuffer
// pixel before fog. The post-effect colormap (night_vision.fsh) reads
// the resulting red-dominant pixel and maps it to a hot palette band.
//
// NV detection: lightmap.py pumps the night-vision color to white at
// the lightmap floor (block=0, sky=0 texel) when active, so reading
// that texel and comparing the channel sum tells us cleanly whether
// the player has the effect.
//
// Tier encoding lives in vertexColor.alpha:
//   0xFF -> 1.000 -> tier 0 (no signature)
//   0xF8 -> 0.973 -> tier 4 warm
//   0xF0 -> 0.941 -> tier 3 machines
//   0xE8 -> 0.910 -> tier 2 combustion
//   0xE0 -> 0.878 -> tier 1 saturating
// Decode: int(round((1 - alpha) * 32)).
// All values exceed any vanilla cutout threshold; alpha is normalized
// back to 1.0 before texture multiply so it never darkens the sample.
//
// Tier-only warmth: when NV is active we desaturate every terrain
// pixel to a dim cool gray BEFORE applying the heat boost. This
// removes the post-effect colormap's hue-driven "red textures read
// warm" behavior — non-tiered red blocks (red wool, redstone block
// sides, nether wart block, crimson planks) all read cool because
// their R/G/B are flattened to luminance. Only tier 1-4 blocks
// receive the additive warm boost, which dominates the dim base
// and pushes those pixels into the colormap's warm bands.

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:chunksection.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler2;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

vec4 sampleNearest(sampler2D source, vec2 uv, vec2 pixelSize, vec2 du, vec2 dv, vec2 texelScreenSize) {
    vec2 uvTexelCoords = uv / pixelSize;
    vec2 texelCenter = round(uvTexelCoords) - 0.5f;
    vec2 texelOffset = uvTexelCoords - texelCenter;
    texelOffset = (texelOffset - 0.5f) * pixelSize / texelScreenSize + 0.5f;
    texelOffset = clamp(texelOffset, 0.0f, 1.0f);
    uv = (texelCenter + texelOffset) * pixelSize;
    return textureGrad(source, uv, du, dv);
}

vec4 sampleNearest(sampler2D source, vec2 uv, vec2 pixelSize) {
    vec2 du = dFdx(uv);
    vec2 dv = dFdy(uv);
    vec2 texelScreenSize = sqrt(du * du + dv * dv);
    return sampleNearest(source, uv, pixelSize, du, dv, texelScreenSize);
}

vec4 sampleRGSS(sampler2D source, vec2 uv, vec2 pixelSize) {
    vec2 du = dFdx(uv);
    vec2 dv = dFdy(uv);

    vec2 texelScreenSize = sqrt(du * du + dv * dv);
    float maxTexelSize = max(texelScreenSize.x, texelScreenSize.y);

    float minPixelSize = min(pixelSize.x, pixelSize.y);

    float transitionStart = minPixelSize * 1.0;
    float transitionEnd = minPixelSize * 2.0;
    float blendFactor = smoothstep(transitionStart, transitionEnd, maxTexelSize);

    float duLength = length(du);
    float dvLength = length(dv);
    float minDerivative = min(duLength, dvLength);
    float maxDerivative = max(duLength, dvLength);

    float effectiveDerivative = sqrt(minDerivative * maxDerivative);

    float mipLevelExact = max(0.0, log2(effectiveDerivative / minPixelSize));

    float mipLevelLow = floor(mipLevelExact);
    float mipLevelHigh = mipLevelLow + 1.0;
    float mipBlend = fract(mipLevelExact);

    const vec2 offsets[4] = vec2[](
        vec2(0.125, 0.375),
        vec2(-0.125, -0.375),
        vec2(0.375, -0.125),
        vec2(-0.375, 0.125)
    );

    vec4 rgssColorLow = vec4(0.0);
    vec4 rgssColorHigh = vec4(0.0);
    for (int i = 0; i < 4; ++i) {
        vec2 sampleUV = uv + offsets[i] * pixelSize;
        rgssColorLow += textureLod(source, sampleUV, mipLevelLow);
        rgssColorHigh += textureLod(source, sampleUV, mipLevelHigh);
    }
    rgssColorLow *= 0.25;
    rgssColorHigh *= 0.25;

    vec4 rgssColor = mix(rgssColorLow, rgssColorHigh, mipBlend);

    vec4 nearestColor = sampleNearest(source, uv, pixelSize, du, dv, texelScreenSize);

    return mix(nearestColor, rgssColor, blendFactor);
}

void main() {
    // NV detection — lightmap floor texel reads ~white only when our
    // lightmap.py mixin is pumping NV. Vanilla ambient sums to <1 in
    // every dimension (Nether ~0.5, Overworld cave ~0.04, daylight ~0.7
    // through SkyLightColor — but the floor specifically is ambient, not
    // sky-mixed). 1.5 is a comfortable threshold.
    vec4 lmFloor = texelFetch(Sampler2, ivec2(0, 0), 0);
    bool nvActive = (lmFloor.r + lmFloor.g + lmFloor.b) > 1.5;

    // Decode tier from vertex Color alpha (block_quad_tint.py mixin
    // wrote this during chunk meshing). All four vertices of a quad
    // share the same alpha, so interpolation is a no-op. Lightmap.a
    // is 1.0 in vanilla lightmap.fsh, so terrain.vsh's
    //     vertexColor = Color * sample_lightmap(Sampler2, UV2)
    // preserves Color.a exactly into this fragment shader.
    //
    // rawTier 1..5  -> full-face heat (lava, torches, lamps, etc.)
    // rawTier 6..10 -> ORE variant of tier (rawTier - 5); the shader
    //                  applies a per-pixel luminance/saturation mask
    //                  so only the ore specks emit heat, not the
    //                  surrounding stone/deepslate matrix.
    int rawTier = int(round((1.0 - vertexColor.a) * 32.0));
    bool isOre = rawTier > 5;
    int tier = isOre ? rawTier - 5 : rawTier;

    vec3 heatBoost = vec3(0.0);
    if (nvActive && !isOre && tier >= 1 && tier <= 5) {
        // Magnitudes target specific bands of the post-effect colormap
        // (deep_blue@0.0 -> bright_blue@0.45 -> cyan@0.70 -> yellow@0.88
        // -> red@1.0). The colormap's `t` is dominated by red-channel
        // dominance (warmHue), so every tier keeps red > green to land
        // somewhere in the yellow-to-red half of the palette.
        //
        // tier 1: heavily red-dominant -> warmHue=1   -> t≈1.0  (red)
        // tier 2: strong red           -> warmHue~0.9 -> t≈0.97 (red/orange)
        // tier 3: red-leaning          -> warmHue~0.7 -> t≈0.90 (orange)
        // tier 4: mild red lean        -> warmHue~0.6 -> t≈0.80 (yellow-orange)
        // tier 5: faint red lean       -> warmHue~0.5 -> t≈0.76 (yellow)
        if      (tier == 1) heatBoost = vec3(1.50, 0.10, 0.05);  // saturating (lava)
        else if (tier == 2) heatBoost = vec3(1.10, 0.30, 0.05);  // combustion (torches)
        else if (tier == 3) heatBoost = vec3(1.05, 0.45, 0.08);  // machines (furnaces)
        else if (tier == 4) heatBoost = vec3(0.85, 0.45, 0.10);  // warm (lamps, amethyst, etc.)
        else                heatBoost = vec3(0.75, 0.40, 0.10);  // tier 5 barely-warm
    }

    // Normalize alpha to 1.0 for the texture multiply so tier alpha
    // doesn't darken the texture sample. SOLID/CUTOUT/TRANSLUCENT
    // pipelines all share core/terrain (TERRAIN_SNIPPET); the only
    // distinction is the ALPHA_CUTOUT define + blend function.
    vec4 effectiveColor = vec4(vertexColor.rgb, 1.0);

    // Sample the texture once — cached so the ore mask can read the
    // unmodulated texel (face shading is uniform across a face, but
    // we want absolute luminance/saturation thresholds, not values
    // scaled by the per-vertex shade).
    vec4 texSample = (UseRgss == 1
        ? sampleRGSS(Sampler0, texCoord0, 1.0f / TextureSize)
        : sampleNearest(Sampler0, texCoord0, 1.0f / TextureSize));

    // Per-pixel ore mask + natural-color rendering. Ore specks differ
    // from their stone/deepslate background in luminance OR saturation:
    //   - Iron / gold / nether_quartz / diamond / emerald / nether_gold:
    //     specks brighter than stone (lumMask catches them).
    //   - Lapis / redstone: specks darker than stone but heavily
    //     saturated (satMask catches them).
    // Stone (~0.5 lum, ~0 sat) and deepslate (~0.25 lum, ~0 sat) fail
    // both masks, so the surrounding matrix stays cool.
    //
    // Instead of the tier's red-dominant heatBoost, ore specks get
    // the texture's natural color, peak-normalized to keep ratios
    // intact under intensity scaling. The post-effect colormap is
    // taught (in night_vision.fsh) to bypass the warm-hue remap
    // for high-saturation/low-warmth pixels — so diamond reads cyan,
    // lapis blue, emerald green, gold yellow, etc.
    float oreMask = 0.0;
    vec3 oreColor = vec3(0.0);
    if (nvActive && isOre) {
        float texLum = dot(texSample.rgb, vec3(0.2126, 0.7152, 0.0722));
        float maxC = max(texSample.r, max(texSample.g, texSample.b));
        float minC = min(texSample.r, min(texSample.g, texSample.b));
        float sat = (maxC - minC) / max(maxC, 1e-5);
        // Three masks, OR'd into oreMask:
        //   lumMask  — specks brighter than stone (iron/gold/quartz/diamond)
        //   satMask  — specks colored vs gray stone (lapis/redstone/copper/emerald)
        //   darkMask — specks darker than deepslate (coal). Stone (~0.50)
        //              and deepslate (~0.25) sit above 0.18 so they're
        //              not picked up; coal specks (~0.05) trigger fully.
        float lumMask  = smoothstep(0.55, 0.75, texLum);
        float satMask  = smoothstep(0.20, 0.45, sat);
        float darkMask = smoothstep(0.18, 0.04, texLum);
        oreMask = max(max(lumMask, satMask), darkMask);

        // Peak-normalized natural color: divide by max channel so the
        // brightest channel hits exactly `intensity`, others scale
        // proportionally. Avoids per-channel clamping that would
        // desaturate the speck.
        vec3 normalized = texSample.rgb / max(maxC, 1e-5);

        float intensity;
        if      (tier == 2) intensity = 0.95;  // diamond/emerald
        else if (tier == 3) intensity = 0.90;  // gold/nether_gold
        else if (tier == 4) intensity = 0.85;  // redstone/nether_quartz
        else                intensity = 0.75;  // iron/lapis/copper/coal (tier 5)

        vec3 brightColor = normalized * intensity;
        // Coal-like dark specks have near-black natural color (invisible
        // when rendered). Substitute a dim warm amber so they read as a
        // warm signal through the colormap (warmHue ≈ 0.7 lands cyan-yellow).
        vec3 darkAmber = vec3(0.55, 0.30, 0.10);
        // Pick the synthetic color when darkMask is the dominant signal.
        float useDark = step(max(lumMask, satMask), darkMask * 0.99);
        oreColor = mix(brightColor, darkAmber, useDark);
    }

    vec4 color = texSample * effectiveColor;

    // Universal desaturation in NV mode — collapses every terrain pixel
    // to a dim luminance value so the post-effect colormap can no
    // longer infer warmth from texture hue. Block face shading + AO
    // still produce mild light/dark variation, preserving geometry
    // shape. The 0.4 multiplier dims the base so tier heat-boosts
    // dominate when added on top.
    if (nvActive) {
        bool tierBlock = !isOre && tier >= 1 && tier <= 5;
        if (tierBlock) {
            // Warm-tier blocks (lava, torches, lamps, amethyst, etc.):
            // black canvas so the additive heatBoost dominates. Without
            // this, desat polluted G/B and pushed warmHue below the
            // post-effect's colormap threshold for tier 2/5 — torches
            // and amethyst rendered salmon instead of red/orange.
            color.rgb = vec3(0.0);
        } else {
            float lum = dot(color.rgb, vec3(0.2126, 0.7152, 0.0722));
            vec3 desat = vec3(lum * 0.40);
            // At ore-mask pixels, replace desat with the texture's
            // natural color (peak-normalized, intensity-scaled) or the
            // synthetic darkAmber for coal-like dark specks. The
            // post-effect sees high-saturation low-warmHue pixels and
            // bypasses the warm-hue remap, preserving diamond cyan,
            // lapis blue, emerald green, gold yellow, copper orange,
            // and coal amber.
            color.rgb = mix(desat, oreColor, oreMask);
        }
    }

    // In NV mode, swap FogColor for its luminance equivalent so fog
    // doesn't inject hue into the desaturated terrain. Vanilla fog
    // hue makes physical sense for naked-eye vision (dust, haze,
    // Nether ash all carry color), but a thermal sensor sees no
    // signal in fog — it's transparent atmosphere, not a heat
    // source. Without this, Nether's warm orange FogColor pulls
    // distant tier-0 blocks into the colormap's warm bands and
    // makes ordinary nether bricks read as heat signatures from
    // ~15 blocks out. The luminance-grey fog still produces the
    // soft horizon fade for atmospheric depth without contaminating
    // the heat reading.
    vec4 effectiveFogColor = FogColor;
    if (nvActive) {
        float fogLum = dot(FogColor.rgb, vec3(0.2126, 0.7152, 0.0722));
        effectiveFogColor.rgb = vec3(fogLum);
    }

    color = mix(effectiveFogColor * vec4(1, 1, 1, color.a), color, ChunkVisibility);

    // Add heat boost BEFORE fog so distant warm blocks soften into fog
    // naturally — characteristic thermal-vision look.
    color.rgb += heatBoost;

#ifdef ALPHA_CUTOUT
    // Translucent pipeline has ALPHA_CUTOUT 0.01; cutout (foliage,
    // leaves, etc.) uses 0.5. The compare is a compile-time constant,
    // so the branch is folded away per-pipeline by the GLSL compiler.
    //
    // In NV mode, scaling translucent srcAlpha way down lets the
    // entity colors already in the framebuffer pass through nearly
    // unchanged. With BlendFunction.TRANSLUCENT (src*srcA + dst*(1-srcA))
    // and srcA scaled to ~0.12, dst (warm entity / heat-tier terrain)
    // contributes ~88% of the final pixel. Water/glass still register
    // as faint tint, so the player can see WHERE the surface is, but
    // submerged signatures bleed through visibly.
    if (nvActive && ALPHA_CUTOUT < 0.1) {
        color.a *= 0.12;
    }
    if (color.a < ALPHA_CUTOUT) {
        discard;
    }
#endif
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, effectiveFogColor);

    // Alpha-channel sentinel for the post-effect (night_vision.fsh).
    // Ore-mask pixels write alpha 0.94; everything else writes 1.0.
    // The bloom pass preserves alpha; night_vision.fsh reads it to
    // bypass the warm-hue colormap remap ONLY for ore terrain pixels,
    // not for entities (which all write alpha 1.0). This stops mob
    // bodies from triggering the cool-saturation natural-hue path.
    //
    // Solid pipeline (where ore blocks render) has no ALPHA_CUTOUT
    // discard, so 0.94 is safe. Cutout pipelines (foliage at 0.5,
    // translucent at 0.01) wouldn't be flagged isOre anyway, so they
    // keep alpha 1.0 here.
    if (nvActive && isOre && oreMask > 0.5) {
        fragColor.a = 0.94;
    }
}
