package com.example.nightvisionmod.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class ThermalRenderState {
    private static final ThreadLocal<LivingEntityRenderState> CURRENT = new ThreadLocal<>();

    private ThermalRenderState() {}

    public static void set(LivingEntityRenderState state) {
        CURRENT.set(state);
    }

    public static LivingEntityRenderState get() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }
}
