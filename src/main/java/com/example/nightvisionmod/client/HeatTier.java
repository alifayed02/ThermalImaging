package com.example.nightvisionmod.client;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.vault.VaultState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.CreakingHeartState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.SculkSensorPhase;

public final class HeatTier {
    private record Entry(int tier, Predicate<BlockState> predicate) {}

    private static final Predicate<BlockState> ALWAYS = state -> true;
    private static final Map<Block, Entry> TABLE = new IdentityHashMap<>();
    private static final Set<Block> ORES = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Set<Block> PREDICATE_FAILURES =
            Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

    private static final String[] DYE_COLORS = {
            "WHITE", "ORANGE", "MAGENTA", "LIGHT_BLUE", "YELLOW", "LIME",
            "PINK", "GRAY", "LIGHT_GRAY", "CYAN", "PURPLE", "BLUE",
            "BROWN", "GREEN", "RED", "BLACK"
    };

    static {
        add(Blocks.LAVA, 1);
        add(Blocks.LAVA_CAULDRON, 1);
        add(Blocks.FIRE, 1);
        add(Blocks.SOUL_FIRE, 1);
        add(Blocks.MAGMA_BLOCK, 1);

        addOre(Blocks.DIAMOND_ORE, 2);
        addOre(Blocks.DEEPSLATE_DIAMOND_ORE, 2);
        addOre(Blocks.EMERALD_ORE, 2);
        addOre(Blocks.DEEPSLATE_EMERALD_ORE, 2);

        add(Blocks.CAMPFIRE, 2, HeatTier::lit);
        add(Blocks.SOUL_CAMPFIRE, 2, HeatTier::lit);
        add(Blocks.TORCH, 2);
        add(Blocks.WALL_TORCH, 2);
        add(Blocks.SOUL_TORCH, 2);
        add(Blocks.SOUL_WALL_TORCH, 2);
        add(Blocks.COPPER_TORCH, 2);
        add(Blocks.COPPER_WALL_TORCH, 2);
        add(Blocks.LANTERN, 2);
        add(Blocks.SOUL_LANTERN, 2);
        add(Blocks.JACK_O_LANTERN, 2);
        add(Blocks.CANDLE, 2, HeatTier::lit);
        add(Blocks.CANDLE_CAKE, 2, HeatTier::lit);
        for (String color : DYE_COLORS) {
            addByName(color + "_CANDLE", 2, HeatTier::lit);
            addByName(color + "_CANDLE_CAKE", 2, HeatTier::lit);
        }
        add(Blocks.BREWING_STAND, 2, HeatTier::hasAnyBottle);
        add(Blocks.SPAWNER, 2);
        add(Blocks.TRIAL_SPAWNER, 2);

        add(Blocks.FURNACE, 3, HeatTier::lit);
        add(Blocks.BLAST_FURNACE, 3, HeatTier::lit);
        add(Blocks.SMOKER, 3, HeatTier::lit);
        addOre(Blocks.GOLD_ORE, 3);
        addOre(Blocks.DEEPSLATE_GOLD_ORE, 3);
        addOre(Blocks.NETHER_GOLD_ORE, 3);

        add(Blocks.GLOWSTONE, 4);
        add(Blocks.SHROOMLIGHT, 4);
        add(Blocks.SEA_LANTERN, 4);
        add(Blocks.END_ROD, 4);
        add(Blocks.REDSTONE_LAMP, 4, HeatTier::lit);
        add(Blocks.COPPER_BULB, 4, HeatTier::lit);
        add(Blocks.EXPOSED_COPPER_BULB, 4, HeatTier::lit);
        add(Blocks.WEATHERED_COPPER_BULB, 4, HeatTier::lit);
        add(Blocks.OXIDIZED_COPPER_BULB, 4, HeatTier::lit);
        add(Blocks.WAXED_COPPER_BULB, 4, HeatTier::lit);
        add(Blocks.WAXED_EXPOSED_COPPER_BULB, 4, HeatTier::lit);
        add(Blocks.WAXED_WEATHERED_COPPER_BULB, 4, HeatTier::lit);
        add(Blocks.WAXED_OXIDIZED_COPPER_BULB, 4, HeatTier::lit);
        add(Blocks.OCHRE_FROGLIGHT, 4);
        add(Blocks.VERDANT_FROGLIGHT, 4);
        add(Blocks.PEARLESCENT_FROGLIGHT, 4);
        add(Blocks.LIGHT, 4);
        add(Blocks.GLOW_LICHEN, 4);
        add(Blocks.FIREFLY_BUSH, 4);
        add(Blocks.CAVE_VINES, 4, HeatTier::berries);
        add(Blocks.CAVE_VINES_PLANT, 4, HeatTier::berries);
        add(Blocks.OPEN_EYEBLOSSOM, 4);
        add(Blocks.CREAKING_HEART, 4, HeatTier::creakingAwake);
        add(Blocks.AMETHYST_CLUSTER, 4);
        add(Blocks.LARGE_AMETHYST_BUD, 4);
        add(Blocks.MEDIUM_AMETHYST_BUD, 5);
        add(Blocks.SMALL_AMETHYST_BUD, 5);

        addOre(Blocks.IRON_ORE, 5);
        addOre(Blocks.DEEPSLATE_IRON_ORE, 5);
        addOre(Blocks.LAPIS_ORE, 5);
        addOre(Blocks.DEEPSLATE_LAPIS_ORE, 5);
        addOre(Blocks.COPPER_ORE, 5);
        addOre(Blocks.DEEPSLATE_COPPER_ORE, 5);
        addOre(Blocks.COAL_ORE, 5);
        addOre(Blocks.DEEPSLATE_COAL_ORE, 5);

        add(Blocks.SCULK_CATALYST, 4);
        add(Blocks.SCULK_SENSOR, 4, HeatTier::sculkActive);
        add(Blocks.CALIBRATED_SCULK_SENSOR, 4, HeatTier::sculkActive);
        add(Blocks.SCULK_SHRIEKER, 4, HeatTier::shrieking);
        add(Blocks.REDSTONE_TORCH, 4, HeatTier::lit);
        add(Blocks.REDSTONE_WALL_TORCH, 4, HeatTier::lit);
        add(Blocks.REDSTONE_WIRE, 4, HeatTier::hasPower);
        add(Blocks.REDSTONE_BLOCK, 4);
        add(Blocks.POWERED_RAIL, 4, HeatTier::powered);
        addOre(Blocks.REDSTONE_ORE, 4);
        addOre(Blocks.DEEPSLATE_REDSTONE_ORE, 4);
        addOre(Blocks.NETHER_QUARTZ_ORE, 4);
        add(Blocks.BEACON, 4);
        add(Blocks.CONDUIT, 4);
        add(Blocks.NETHER_PORTAL, 4);
        add(Blocks.END_PORTAL, 4);
        add(Blocks.END_GATEWAY, 4);
        add(Blocks.END_PORTAL_FRAME, 4, HeatTier::eye);
        add(Blocks.RESPAWN_ANCHOR, 4, HeatTier::charged);
        add(Blocks.LIGHTNING_ROD, 4, HeatTier::powered);
        add(Blocks.BEEHIVE, 4);
        add(Blocks.BEE_NEST, 4);
        add(Blocks.CRYING_OBSIDIAN, 4);
        add(Blocks.ENDER_CHEST, 4);
        add(Blocks.ENCHANTING_TABLE, 4);
        add(Blocks.DRAGON_EGG, 4);
        add(Blocks.VAULT, 4, HeatTier::vaultActive);
    }

    private HeatTier() {}

    public static int computeTier(BlockState state) {
        Entry entry = TABLE.get(state.getBlock());
        if (entry == null) {
            return 0;
        }
        try {
            return entry.predicate.test(state) ? entry.tier : 0;
        } catch (RuntimeException exception) {
            Block block = state.getBlock();
            if (PREDICATE_FAILURES.add(block)) {
                NightvisionmodClient.LOGGER.warn("Heat tier predicate failed for block {}; using tier 0", block, exception);
            }
            return 0;
        }
    }

    public static boolean isOreBlock(BlockState state) {
        return ORES.contains(state.getBlock());
    }

    private static void add(Block block, int tier) {
        add(block, tier, ALWAYS);
    }

    private static void add(Block block, int tier, Predicate<BlockState> predicate) {
        TABLE.put(block, new Entry(tier, predicate));
    }

    private static void addOre(Block block, int tier) {
        add(block, tier);
        ORES.add(block);
    }

    private static void addByName(String field, int tier, Predicate<BlockState> predicate) {
        try {
            Object value = Blocks.class.getField(field).get(null);
            if (value instanceof Block block) {
                add(block, tier, predicate);
            }
        } catch (ReflectiveOperationException exception) {
            NightvisionmodClient.LOGGER.debug("Optional block field Blocks.{} is unavailable; skipping heat tier registration", field, exception);
        }
    }

    private static boolean bool(BlockState state, BooleanProperty property) {
        return state.hasProperty(property) && state.getValue(property);
    }

    private static int integer(BlockState state, IntegerProperty property) {
        return state.hasProperty(property) ? state.getValue(property) : 0;
    }

    private static boolean lit(BlockState state) { return bool(state, BlockStateProperties.LIT); }
    private static boolean powered(BlockState state) { return bool(state, BlockStateProperties.POWERED); }
    private static boolean berries(BlockState state) { return bool(state, BlockStateProperties.BERRIES); }
    private static boolean eye(BlockState state) { return bool(state, BlockStateProperties.EYE); }
    private static boolean shrieking(BlockState state) { return bool(state, BlockStateProperties.SHRIEKING); }
    private static boolean hasPower(BlockState state) { return integer(state, BlockStateProperties.POWER) > 0; }
    private static boolean charged(BlockState state) { return integer(state, BlockStateProperties.RESPAWN_ANCHOR_CHARGES) > 0; }

    private static boolean hasAnyBottle(BlockState state) {
        return bool(state, BlockStateProperties.HAS_BOTTLE_0)
                || bool(state, BlockStateProperties.HAS_BOTTLE_1)
                || bool(state, BlockStateProperties.HAS_BOTTLE_2);
    }

    private static boolean sculkActive(BlockState state) {
        return state.hasProperty(BlockStateProperties.SCULK_SENSOR_PHASE)
                && state.getValue(BlockStateProperties.SCULK_SENSOR_PHASE) == SculkSensorPhase.ACTIVE;
    }

    private static boolean vaultActive(BlockState state) {
        if (!state.hasProperty(BlockStateProperties.VAULT_STATE)) {
            return false;
        }
        VaultState vault = state.getValue(BlockStateProperties.VAULT_STATE);
        return vault == VaultState.ACTIVE || vault == VaultState.UNLOCKING || vault == VaultState.EJECTING;
    }

    private static boolean creakingAwake(BlockState state) {
        return state.hasProperty(BlockStateProperties.CREAKING_HEART_STATE)
                && state.getValue(BlockStateProperties.CREAKING_HEART_STATE) == CreakingHeartState.AWAKE;
    }
}
