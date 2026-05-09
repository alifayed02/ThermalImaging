package com.example.nightvisionmod.client;

import java.util.Optional;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.Equippable;

public final class ThermalArmor {
    private static final Set<String> METAL_ASSETS = Set.of("iron", "gold", "diamond", "netherite", "chainmail");

    private ThermalArmor() {}

    public static boolean isMetalArmor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable == null) {
            return false;
        }
        Optional<ResourceKey<EquipmentAsset>> assetId = equippable.assetId();
        if (assetId.isEmpty()) {
            return false;
        }
        Identifier location = assetId.get().identifier();
        return "minecraft".equals(location.getNamespace()) && METAL_ASSETS.contains(location.getPath());
    }
}
