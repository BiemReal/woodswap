package com.biem.woodswap;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Config {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.ConfigValue<String> DEFAULT_WOOD, BONUS_CHEST_WOOD;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DIMENSION_WOODS;
    public static final ModConfigSpec.BooleanValue DETECT_TREES;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> BIOMES;
    public static final ModConfigSpec.BooleanValue CHESTS, BOOKSHELVES, LADDERS, BEEHIVES, PLAYER_CHESTS, QUARK_STONE_CHESTS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> STRUCTURES;
    private static volatile Map<String, String> cache;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        DEFAULT_WOOD = b.comment("Wood used outside any listed structure").define("defaultWood", "oak");
        DIMENSION_WOODS = b.comment("dimension=wood. Unlisted dimensions use defaultWood.")
                .defineListAllowEmpty("dimensionWoods",
                        List.of("minecraft:the_nether=crimson", "minecraft:the_end=purpur"),
                        () -> "modid:dimension=oak",
                        o -> o instanceof String s && s.split("=").length == 2);
        DETECT_TREES = b.comment("For unlisted structures and biomes, use the wood of the biome's trees")
                .define("detectTrees", true);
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
        BONUS_CHEST_WOOD = b.comment("Wood of the spawn bonus chest").define("bonusChestWood", "oak");
        CHESTS = b.define("replaceChests", true);
        BOOKSHELVES = b.define("replaceBookshelves", true);
        LADDERS = b.define("replaceLadders", true);
        BEEHIVES = b.define("replaceBeehives", true);
        PLAYER_CHESTS = b.comment("Placing a vanilla chest places the default wood chest").define("replacePlacedChests", true);
        QUARK_STONE_CHESTS = b.comment("Use Quark's nether brick / purpur chests when listed below").define("quarkStoneChests", true);
        STRUCTURES = b.comment(
                "structure=wood  (or #structure_tag=wood). Add modded structures here.",
                "Woods: oak spruce birch jungle acacia dark_oak mangrove cherry bamboo crimson warped",
                "With Quark also: nether_brick purpur prismarine (chests only)",
                "With Every Compat also: modid:wood, e.g. biomesoplenty:fir")
            .defineListAllowEmpty("structureWoods", List.of(
                    "minecraft:mansion=dark_oak",
                    "minecraft:pillager_outpost=dark_oak",
                    "minecraft:ancient_city=dark_oak",
                    "minecraft:mineshaft_mesa=dark_oak",
                    "minecraft:village_plains=oak",
                    "minecraft:village_desert=jungle",
                    "minecraft:village_savanna=acacia",
                    "minecraft:village_taiga=spruce",
                    "minecraft:village_snowy=spruce",
                    "minecraft:igloo=spruce",
                    "minecraft:jungle_pyramid=jungle",
                    "minecraft:fortress=nether_brick",
                    "minecraft:end_city=purpur",
                    "#minecraft:ruined_portal=crimson",
                    "#quark:oak_chest_structures=oak",
                    "#quark:spruce_chest_structures=spruce",
                    "#quark:birch_chest_structures=birch",
                    "#quark:jungle_chest_structures=jungle",
                    "#quark:acacia_chest_structures=acacia",
                    "#quark:dark_oak_chest_structures=dark_oak",
                    "#quark:mangrove_chest_structures=mangrove",
                    "#quark:cherry_chest_structures=cherry",
                    "#quark:bamboo_chest_structures=bamboo",
                    "#quark:crimson_chest_structures=crimson",
                    "#quark:warped_chest_structures=warped",
                    "#quark:prismarine_chest_structures=prismarine",
                    "#quark:nether_brick_chest_structures=nether_brick",
                    "#quark:purpur_chest_structures=purpur"
            ), () -> "minecraft:example=oak", o -> o instanceof String s && s.split("=").length == 2);
        SPEC = b.build();
    }

    public static Map<String, String> structureWoods() {
        Map<String, String> map = cache;
        if (map == null) {
            map = new LinkedHashMap<>();
            for (String entry : STRUCTURES.get()) {
                String[] parts = entry.split("=");
                map.put(parts[0].trim(), parts[1].trim());
            }
            cache = map;
        }
        return map;
    }

    static void invalidate() {
        cache = null;
    }
}
