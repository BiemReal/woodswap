package com.biem.woodswap;

import com.electronwill.nightconfig.core.file.FileConfig;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Reads Quark's own config file, so there is no compile dependency. */
public final class QuarkSettings {
    private static Boolean ancientWood;

    /** True unless "Ancient Wood" (Ashen trees) is turned off in quark-common.toml. */
    public static synchronized boolean ancientWoodEnabled() {
        if (ancientWood == null) ancientWood = read();
        return ancientWood;
    }

    private static boolean read() {
        Path path = FMLPaths.CONFIGDIR.get().resolve("quark-common.toml");
        if (!Files.exists(path)) return true;
        try (FileConfig config = FileConfig.of(path)) {
            config.load();
            Object value = config.get(List.of("world", "Ancient Wood"));
            return !Boolean.FALSE.equals(value);
        } catch (RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Could not read Quark's config", e);
            return true;
        }
    }
}
