package com.example.nightvisionmod.mixin;

import com.example.nightvisionmod.client.ThermalState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CatCollarLayer;
import net.minecraft.client.renderer.entity.state.CatRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CatCollarLayer.class)
public abstract class CatCollarLayerMixin {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/CatRenderState;FF)V",
            at = @At("HEAD"), cancellable = true)
    private void nightvisionmod$skip(PoseStack poseStack, SubmitNodeCollector collector, int light, CatRenderState state,
            float yRot, float xRot, CallbackInfo ci) {
        if (ThermalState.hasNightVision()) {
            ci.cancel();
        }
    }
}
