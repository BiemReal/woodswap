package com.biem.woodswap;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;

@Mod(WoodSwap.ID)
public class WoodSwap {
    public static final String ID = "woodswap";

    public WoodSwap(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        container.registerConfig(ModConfig.Type.COMMON, VehicleConfig.SPEC, "woodswap-vehicles.toml");
        bus.addListener(ModConfigEvent.Loading.class, e -> Config.invalidate());
        bus.addListener(ModConfigEvent.Reloading.class, e -> Config.invalidate());
    }
}
