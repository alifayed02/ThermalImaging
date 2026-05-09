package com.example.nightvisionmod.mixin;

import com.example.nightvisionmod.client.ThermalState;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void nightvisionmod$desaturateClearColor(GraphicsResourceAllocator allocator, DeltaTracker delta,
            boolean renderBlockOutline, CameraRenderState camera, Matrix4fc frustumMatrix, GpuBufferSlice fogBuffer,
            Vector4f fogColor, boolean isShadowActive, ChunkSectionsToRender chunks, CallbackInfo ci) {
        if (!ThermalState.hasNightVision()) {
            return;
        }
        float lum = 0.2126f * fogColor.x + 0.7152f * fogColor.y + 0.0722f * fogColor.z;
        fogColor.x = lum;
        fogColor.y = lum;
        fogColor.z = lum;
    }

    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void nightvisionmod$applyPostEffect(GraphicsResourceAllocator allocator, DeltaTracker delta,
            boolean renderBlockOutline, CameraRenderState camera, Matrix4fc frustumMatrix, GpuBufferSlice fogBuffer,
            Vector4f fogColor, boolean isShadowActive, ChunkSectionsToRender chunks, CallbackInfo ci) {
        if (!ThermalState.hasNightVision()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        PostChain chain = client.getShaderManager().getPostChain(ThermalState.NIGHT_VISION_POST_CHAIN_ID, LevelTargetBundle.MAIN_TARGETS);
        if (chain != null) {
            chain.process(client.getMainRenderTarget(), allocator);
        }
    }
}
