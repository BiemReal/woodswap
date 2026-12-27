package com.biem.woodswap;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = WoodSwap.ID, dist = Dist.CLIENT)
public class WoodSwapClient {
    public WoodSwapClient(ModContainer container) {
        if (!ModList.get().isLoaded("configured")) {
            container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        }
    }
}