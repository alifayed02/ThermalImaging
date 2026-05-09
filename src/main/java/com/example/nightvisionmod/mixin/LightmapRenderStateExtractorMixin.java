package com.example.nightvisionmod.mixin;

import com.example.nightvisionmod.client.ThermalState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapRenderStateExtractorMixin {
    private static final Vector3fc NV$WHITE = new Vector3f(1.0f, 1.0f, 1.0f);
    private static final Vector3fc NV$NETHER = new Vector3f(1.0f, 0.78f, 0.55f);

    @Inject(method = "extract", at = @At("TAIL"))
    private void nightvisionmod$forceMaxNightVisionLift(LightmapRenderState state, float partialTick, CallbackInfo ci) {
        if (!ThermalState.hasNightVision()) {
            return;
        }
        state.nightVisionEffectIntensity = 1.0f;
        Minecraft client = Minecraft.getInstance();
        state.nightVisionColor = client.level != null && client.level.dimension() == Level.NETHER ? NV$NETHER : NV$WHITE;
        state.needsUpdate = true;
    }
}
