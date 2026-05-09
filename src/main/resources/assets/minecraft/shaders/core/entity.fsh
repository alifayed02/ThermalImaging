#version 330

// Override of vanilla core/entity.fsh. Identical pixel pipeline EXCEPT
// when night vision is active, fog is bypassed entirely on entities so
// a mob's thermal signature stays at uniform warmth regardless of
// distance.
//
// Why bypass instead of just neutralising fog hue: even a hue-grey
// fog substitute drops the mob's RGB toward grey at distance, which
// reduces red-channel dominance and the post-effect colormap then
// reads the pixel as cooler. Magma cubes especially demonstrate this
// because their texture × HEAT_BODY tint is heavily red-saturated up
// close; any mix toward grey visibly desaturates them. For terrain we
// keep the grey fog (preserves the soft horizon fade); for entities
// we drop it (a body's heat signature shouldn't dim with view
// distance — that's the thermal-vision interpretation).
//
// NV detection mirrors terrain.fsh — the lightmap.py mixin pumps the
// floor texel (0,0) of Sampler2 to white only when our effect is
// active. Vanilla ambient floor never sums above ~1.0; 1.5 is a
// comfortable threshold.

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

#ifdef DISSOLVE
uniform sampler2D DissolveMaskSampler;
#endif

// Sampler2 is bound only by ENTITY_SNIPPET (non-emissive). The
// EMISSIVE pipeline doesn't bind it, so referencing it under that
// branch would fail at link / draw time.
#ifndef EMISSIVE
uniform sampler2D Sampler2;
#endif

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
#ifdef PER_FACE_LIGHTING
in vec4 vertexPerFaceColorBack;
in vec4 vertexPerFaceColorFront;
#else
in vec4 vertexColor;
#endif

#ifndef EMISSIVE
in vec4 lightMapColor;
#endif

#ifndef NO_OVERLAY
in vec4 overlayColor;
#endif

in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0);
#ifdef ALPHA_CUTOUT
    if (color.a < ALPHA_CUTOUT) {
        discard;
    }
#endif

#ifdef PER_FACE_LIGHTING
    vec4 faceVertexColor = gl_FrontFacing ? vertexPerFaceColorFront : vertexPerFaceColorBack;
#else
    vec4 faceVertexColor = vertexColor;
#endif

#ifdef DISSOLVE
    if (faceVertexColor.a < texture(DissolveMaskSampler, texCoord0).a) {
        discard;
    }
    // The dissolve effect entirely replaces translucency
    faceVertexColor.a = 1.0;
#endif

    color *= faceVertexColor * ColorModulator;
#ifndef NO_OVERLAY
    color.rgb = mix(overlayColor.rgb, color.rgb, overlayColor.a);
#endif

    // NV detection — Sampler2 is bound only by the non-emissive
    // entity pipeline, so we can only probe NV outside the EMISSIVE
    // branch. Emissive entities aren't thermal targets anyway — they
    // render at full brightness regardless of fog by design.
    //
    // When NV is active we bypass BOTH apply_fog AND lightMapColor.
    //
    //   - apply_fog: even a hue-neutral grey fog substitute would
    //     drop a mob's RGB toward grey at distance, which the
    //     post-effect colormap reads as "cooler" because grey has
    //     lower red-channel dominance than the saturated thermal
    //     tint. Heat signatures shouldn't dim with atmosphere.
    //
    //   - lightMapColor: a mob in a dark cave gets multiplied by a
    //     dim ambient color, which proportionally drops the warm
    //     tint's red channel. With our colormap reading red-channel
    //     dominance, a dimmed warm color reads as cool/blue — the
    //     skeleton-in-cave bug. Heat signatures shouldn't dim with
    //     ambient light either; thermal cameras don't care.
    //
    // Both bypasses are applied unconditionally to all non-emissive
    // entities in NV mode, not just thermal-tinted mobs. Equipment /
    // armor layers go through the same shader; without the lightmap
    // multiply they'd render at full vanilla brightness in NV mode.
    // That's actually consistent with the thermal-vision interpretation:
    // a non-thermal object reflects whatever ambient temperature it
    // sits in, which we approximate as "render at unattenuated tint."
#ifdef EMISSIVE
    bool nvActive = false;
#else
    vec4 lmFloor = texelFetch(Sampler2, ivec2(0, 0), 0);
    bool nvActive = (lmFloor.r + lmFloor.g + lmFloor.b) > 1.5;
#endif

#ifndef EMISSIVE
    if (!nvActive) {
        color *= lightMapColor;
    }
#endif

    if (nvActive) {
        fragColor = color;
    } else {
        fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
    }
}
