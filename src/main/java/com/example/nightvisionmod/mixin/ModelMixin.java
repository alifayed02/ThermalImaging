package com.example.nightvisionmod.mixin;

import com.example.nightvisionmod.client.ThermalModelRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Model.class)
public abstract class ModelMixin {
    @Inject(method = "renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V",
            at = @At("HEAD"), cancellable = true)
    private void nightvisionmod$thermalPerPart(PoseStack poseStack, VertexConsumer buffer, int light, int overlay,
            int color, CallbackInfo ci) {
        if (ThermalModelRenderer.render((Model<?>) (Object) this, poseStack, buffer, light, overlay, color)) {
            ci.cancel();
        }
    }
}
