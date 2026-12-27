package com.biem.woodswap;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.StructureTags;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Reads Woodworks' own config by reflection, so there is no compile dependency. */
public final class WoodworksSettings {
    public static boolean allows(String kind) {
        String option = option(kind);
        return option == null || read(option);
    }

    /** False only inside a village where Woodworks' "in Villages" option is off. */
    public static boolean allowsInVillage(WorldGenRegion region, BlockPos pos, String kind) {
        String option = option(kind);
        if (option == null || option.equals("woodenBeehives") || read(option + "InVillages")) return true;
        return !region.getLevel().structureManager().forWorldGenRegion(region)
                .getStructureWithPieceAt(pos, StructureTags.VILLAGE).isValid();
    }

    /** False if Woodworks' "in Villages" option is off for this kind. */
    public static boolean allowsInVillages(String kind) {
        String option = option(kind);
        return option == null || option.equals("woodenBeehives") || read(option + "InVillages");
    }

    private static String option(String kind) {
        return switch (kind) {
            case "CHEST", "TRAPPED_CHEST" -> "woodenChests";
            case "BOOKSHELF", "CHISELED_BOOKSHELF" -> "woodenBookshelves";
            case "LADDER" -> "woodenLadders";
            case "BEEHIVE" -> "woodenBeehives";
            default -> null;
        };
    }

    private static boolean read(String field) {
        if (!net.neoforged.fml.ModList.get().isLoaded("woodworks")) return true;
        try {
            Object common = Class.forName("com.teamabnormals.woodworks.core.WoodworksConfig")
                    .getField("COMMON").get(null);
            return ((ModConfigSpec.BooleanValue) common.getClass().getField(field).get(common)).get();
        } catch (ReflectiveOperationException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Could not read Woodworks option {}", field, e);
            return true;
        }
    }
}
