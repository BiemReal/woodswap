package com.biem.woodswap;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

public final class VehicleConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue MINECARTS, CHEST_BOATS, DETECT_TREES;
    public static final ModConfigSpec.ConfigValue<String> DEFAULT_WOOD;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> BIOMES;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        MINECARTS = b.define("replaceChestMinecarts", true);
        CHEST_BOATS = b.comment("Only affects chest boats placed by world generation").define("replaceChestBoats", true);
        DEFAULT_WOOD = b.comment("Used by biomes without trees").define("defaultWood", "oak");
        DETECT_TREES = b.comment("For biomes not listed below, use the wood of the biome's trees").define("detectTrees", true);
        BIOMES = b.comment("biome=wood. Modded woods (needs Every Compat) are written modid:wood")
            .defineListAllowEmpty("biomeWoods", List.of(
                "minecraft:plains=oak",
                "minecraft:sunflower_plains=oak",
                "minecraft:forest=oak",
                "minecraft:flower_forest=oak",
                "minecraft:swamp=oak",
                "minecraft:meadow=oak",
                "minecraft:wooded_badlands=oak",
                "minecraft:birch_forest=birch",
                "minecraft:old_growth_birch_forest=birch",
                "minecraft:dark_forest=dark_oak",
                "minecraft:taiga=spruce",
                "minecraft:snowy_taiga=spruce",
                "minecraft:old_growth_pine_taiga=spruce",
                "minecraft:old_growth_spruce_taiga=spruce",
                "minecraft:grove=spruce",
                "minecraft:windswept_forest=spruce",
                "minecraft:jungle=jungle",
                "minecraft:sparse_jungle=jungle",
                "minecraft:bamboo_jungle=jungle",
                "minecraft:savanna=acacia",
                "minecraft:savanna_plateau=acacia",
                "minecraft:windswept_savanna=acacia",
                "minecraft:mangrove_swamp=mangrove",
                "minecraft:cherry_grove=cherry"
            ), () -> "minecraft:example=oak", o -> o instanceof String s && s.split("=").length == 2);
        SPEC = b.build();
    }
}
