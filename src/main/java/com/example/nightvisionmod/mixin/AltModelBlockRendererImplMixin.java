package com.example.nightvisionmod.mixin;

import com.example.nightvisionmod.client.NvTierState;
import com.example.nightvisionmod.client.HeatTier;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Per-quad tier alpha write — the hot path during chunk meshing.
 *
 * Python (block_quad_tint.py) handles the per-block tier compute at
 * tesselateBlock HEAD, writing the tier into {@link NvTierState}.
 * This mixin reads it per quad and ORs the alpha bits into the four
 * vertex colors. Same encoding as terrain.fsh expects:
 *   tier 1 -> 0xF8 saturating
 *   tier 2 -> 0xF0 combustion
 *   tier 3 -> 0xE8 machines
 *   tier 4 -> 0xE0 warm
 *   tier 5 -> 0xD8 barely-warm
 *   tier 6..10 -> 0xD0..0xB0 ore variants (per-pixel ore mask in shader)
 *
 * Why this is Java rather than Python: the per-quad transform fires
 * tens of thousands of times per chunk-section build. Each Python
 * polyglot crossing pays microsecond-scale fixed cost regardless of
 * the body's work — and the body here is four bitwise ORs. Profiling
 * confirmed this as the dominant cost behind the rotation hitches in
 * dense biomes (lush caves). Pure-Java keeps the path JIT-friendly.
 */
@Mixin(targets = "net.fabricmc.fabric.impl.client.indigo.renderer.render.AltModelBlockRendererImpl", remap = false)
public abstract class AltModelBlockRendererImplMixin {

    private static final int[] NV$TIER_ALPHA = {
        0xFF000000, // 0 sentinel — unused
        0xF8000000, // 1 saturating
        0xF0000000, // 2 combustion
        0xE8000000, // 3 machines
        0xE0000000, // 4 warm
        0xD8000000, // 5 barely-warm
        0xD0000000, // 6 ore tier 1 (unused)
        0xC8000000, // 7 ore tier 2 (diamond/emerald)
        0xC0000000, // 8 ore tier 3 (gold)
        0xB8000000, // 9 ore tier 4 (redstone/quartz)
        0xB0000000, // 10 ore tier 5 (iron/lapis/copper/coal)
    };

    @Inject(method = "tesselateBlock", at = @At("HEAD"))
    private void nightvisionmod$recordTier(QuadEmitter emitter, float x, float y, float z, BlockAndTintGetter level,
            BlockPos pos, BlockState blockState, BlockStateModel model, long seed, CallbackInfo ci) {
        int tier = HeatTier.computeTier(blockState);
        if (tier > 0) {
            NvTierState.set(HeatTier.isOreBlock(blockState) ? tier + 5 : tier);
        } else {
            NvTierState.clear();
        }
    }

    @Inject(method = "tesselateBlock", at = @At("TAIL"))
    private void nightvisionmod$clearTier(QuadEmitter emitter, float x, float y, float z, BlockAndTintGetter level,
            BlockPos pos, BlockState blockState, BlockStateModel model, long seed, CallbackInfo ci) {
        NvTierState.clear();
    }

    @Inject(method = "transform", at = @At("TAIL"))
    private void nightvisionmod$writeTierAlpha(MutableQuadView quad, CallbackInfoReturnable<Boolean> cir) {
        Integer tier = NvTierState.get();
        if (tier == null) {
            return;
        }
        // Indigo's transform returns false to discard the quad; respect that.
        if (!cir.getReturnValueZ()) {
            return;
        }
        int alpha = NV$TIER_ALPHA[tier];
        quad.color(0, (quad.color(0) & 0x00FFFFFF) | alpha);
        quad.color(1, (quad.color(1) & 0x00FFFFFF) | alpha);
        quad.color(2, (quad.color(2) & 0x00FFFFFF) | alpha);
        quad.color(3, (quad.color(3) & 0x00FFFFFF) | alpha);
    }
}
