package com.example.nightvisionmod.mixin;

import com.example.nightvisionmod.client.ThermalRenderState;
import com.example.nightvisionmod.client.ThermalState;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.entity.TropicalFishRenderer;
import net.minecraft.client.renderer.entity.state.TropicalFishRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TropicalFishRenderer.class)
public abstract class TropicalFishRendererMixin {
    @Inject(method = "getModelTint(Lnet/minecraft/client/renderer/entity/state/TropicalFishRenderState;)I", at = @At("HEAD"))
    private void nightvisionmod$captureState(TropicalFishRenderState state, CallbackInfoReturnable<Integer> cir) {
        ThermalRenderState.set(state);
    }

    @Inject(method = "getModelTint(Lnet/minecraft/client/renderer/entity/state/TropicalFishRenderState;)I", at = @At("TAIL"))
    private void nightvisionmod$releaseState(TropicalFishRenderState state, CallbackInfoReturnable<Integer> cir) {
        ThermalRenderState.clear();
    }

    @ModifyReturnValue(method = "getModelTint(Lnet/minecraft/client/renderer/entity/state/TropicalFishRenderState;)I", at = @At("RETURN"))
    private int nightvisionmod$thermalTint(int original) {
        return ThermalState.hasNightVision() ? ThermalState.THERMAL_MOB_TINT : original;
    }
}
