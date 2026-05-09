package com.example.nightvisionmod.mixin;

import com.example.nightvisionmod.client.ThermalState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.TropicalFishPatternLayer;
import net.minecraft.client.renderer.entity.state.TropicalFishRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TropicalFishPatternLayer.class)
public abstract class TropicalFishPatternLayerMixin {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/TropicalFishRenderState;FF)V",
            at = @At("HEAD"), cancellable = true)
    private void nightvisionmod$skip(PoseStack poseStack, SubmitNodeCollector collector, int light,
            TropicalFishRenderState state, float yRot, float xRot, CallbackInfo ci) {
        if (ThermalState.hasNightVision()) {
            ci.cancel();
        }
    }
}
