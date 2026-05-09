package com.example.nightvisionmod.mixin;

import com.example.nightvisionmod.client.ThermalState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HorseMarkingLayer;
import net.minecraft.client.renderer.entity.state.HorseRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HorseMarkingLayer.class)
public abstract class HorseMarkingLayerMixin {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HorseRenderState;FF)V",
            at = @At("HEAD"), cancellable = true)
    private void nightvisionmod$skip(PoseStack poseStack, SubmitNodeCollector collector, int light, HorseRenderState state,
            float yRot, float xRot, CallbackInfo ci) {
        if (ThermalState.hasNightVision()) {
            ci.cancel();
        }
    }
}
