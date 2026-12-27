package com.biem.woodswap;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class VehicleConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue MINECARTS, CHEST_BOATS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        MINECARTS = b.comment("Only affects chest minecarts placed by world generation").define("replaceChestMinecarts", true);
        CHEST_BOATS = b.comment("Only affects chest boats placed by world generation").define("replaceChestBoats", true);
        SPEC = b.build();
    }
}
