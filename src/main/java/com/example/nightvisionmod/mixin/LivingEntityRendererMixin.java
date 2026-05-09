package com.example.nightvisionmod.mixin;

import com.example.nightvisionmod.client.ThermalRenderState;
import com.example.nightvisionmod.client.ThermalState;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "getModelTint", at = @At("HEAD"))
    private void nightvisionmod$captureState(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
        ThermalRenderState.set(state);
    }

    @Inject(method = "getModelTint", at = @At("TAIL"))
    private void nightvisionmod$releaseState(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
        ThermalRenderState.clear();
    }

    @ModifyReturnValue(method = "getModelTint", at = @At("RETURN"))
    private int nightvisionmod$thermalTint(int original) {
        return ThermalState.hasNightVision() ? ThermalState.THERMAL_MOB_TINT : original;
    }
}
