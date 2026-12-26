package com.biem.woodswap;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.fml.ModList;

import java.util.List;
import java.util.Set;

public final class QuarkChests {
    // Only woods Woodworks also has. Quark's own woods and stone chests are kept.
    private static final Set<String> SHARED = Set.of("oak", "spruce", "birch", "jungle", "acacia",
            "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped");

    /** A Quark wooden chest that must be unobtainable because Woodworks is installed. */
    public static boolean isHidden(ItemStack stack) {
        if (!ModList.get().isLoaded("woodworks")) return false;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String path = id.getPath();
        if (!id.getNamespace().equals("quark") || !path.endsWith("_chest")) return false;
        int start = path.startsWith("trapped_") ? 8 : 0;
        return SHARED.contains(path.substring(start, path.length() - 6));
    }

    /** True when a wooden chest exists to use instead of minecraft:chest. */
    public static boolean vanillaChestReplaced() {
        return Replacer.chestFor(Config.DEFAULT_WOOD.get()).isPresent();
    }

    public static void removeRecipes(RecipeManager manager, HolderLookup.Provider registries) {
        boolean noVanilla = vanillaChestReplaced();
        List<RecipeHolder<?>> kept = manager.getRecipes().stream().filter(holder -> {
            ItemStack result = holder.value().getResultItem(registries);
            return !(noVanilla && result.is(Items.CHEST)) && !isHidden(result);
        }).toList();
        manager.replaceRecipes(kept);
    }
}
