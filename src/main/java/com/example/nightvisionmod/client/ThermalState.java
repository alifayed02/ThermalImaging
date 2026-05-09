package com.example.nightvisionmod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.effect.MobEffects;

public final class ThermalState {
    public static final String MOD_ID = NightvisionmodClient.MOD_ID;
    public static final Identifier NIGHT_VISION_POST_CHAIN_ID =
            Identifier.fromNamespaceAndPath(MOD_ID, "night_vision");
    public static final int THERMAL_MOB_TINT = ARGB.color(0xFF, 0xFF, 0x20, 0x10);

    private ThermalState() {}

    public static boolean hasNightVision() {
        Minecraft client = Minecraft.getInstance();
        return client.player != null && client.player.hasEffect(MobEffects.NIGHT_VISION);
    }
}
