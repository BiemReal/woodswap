package com.biem.woodswap;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

public final class QuarkChests {
    /** A Quark or No Man's Land block that Woodworks replaces, so it must be unobtainable. */
    public static boolean isHidden(ItemStack stack) {
        return Replacer.woodworksFor(Block.byItem(stack.getItem())).isPresent();
    }

    /** True for minecraft:chest or trapped_chest when a wooden one replaces it. */
    public static boolean isReplacedVanilla(ItemStack stack) {
        if (stack.is(Items.CHEST)) return vanillaChestReplaced();
        return stack.is(Items.TRAPPED_CHEST)
                && Replacer.trappedChestFor(Level.OVERWORLD).isPresent();
    }

    /** True when a wooden chest exists to use instead of minecraft:chest. */
    public static boolean vanillaChestReplaced() {
        return Replacer.chestFor(Config.DEFAULT_WOOD.get()).isPresent();
    }

    public static void removeRecipes(RecipeManager manager, HolderLookup.Provider registries) {
        List<RecipeHolder<?>> kept = manager.getRecipes().stream().filter(holder -> {
            ItemStack result = holder.value().getResultItem(registries);
            return !isReplacedVanilla(result) && !isHidden(result);
        }).toList();
        manager.replaceRecipes(kept);
    }
}
