package com.example.nightvisionmod.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FluidRenderer.class)
public abstract class FluidRendererMixin {
    private static final ThreadLocal<Boolean> NV$LAVA = ThreadLocal.withInitial(() -> false);
    private static final int NV$TIER_1_ALPHA = 0xF8000000;

    @Inject(method = "tesselate", at = @At("HEAD"))
    private void nightvisionmod$markLava(BlockAndTintGetter level, BlockPos pos, FluidRenderer.Output output,
            BlockState blockState, FluidState fluidState, CallbackInfo ci) {
        Fluid fluid = fluidState.getType();
        NV$LAVA.set(fluid == Fluids.LAVA || fluid == Fluids.FLOWING_LAVA);
    }

    @Redirect(
            method = "vertex",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;addVertex(FFFIFFIIFFF)V")
    )
    private void nightvisionmod$tagLavaAlpha(VertexConsumer builder, float x, float y, float z, int color,
            float u, float v, int overlay, int light, float nx, float ny, float nz) {
        if (Boolean.TRUE.equals(NV$LAVA.get())) {
            color = (color & 0x00FFFFFF) | NV$TIER_1_ALPHA;
        }
        builder.addVertex(x, y, z, color, u, v, overlay, light, nx, ny, nz);
    }

    @Inject(method = "tesselate", at = @At("TAIL"))
    private void nightvisionmod$clearLava(BlockAndTintGetter level, BlockPos pos, FluidRenderer.Output output,
            BlockState blockState, FluidState fluidState, CallbackInfo ci) {
        NV$LAVA.remove();
    }
}
