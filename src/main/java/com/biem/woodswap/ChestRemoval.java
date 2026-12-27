package com.biem.woodswap;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.CreativeModeTab.TabVisibility;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import java.util.List;
import java.util.function.Predicate;

@EventBusSubscriber(modid = WoodSwap.ID)
public final class ChestRemoval {
    /** Vanilla chests become the dimension's chest, Quark wooden chests the Woodworks one. */
    @SubscribeEvent
    static void onItemDrop(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ItemEntity item)) return;
        ItemStack stack = item.getItem();
        var dimension = event.getLevel().dimension();
        var replacement = stack.is(Items.CHEST) ? Replacer.placedChestFor(dimension)
                : stack.is(Items.TRAPPED_CHEST) ? Replacer.trappedChestFor(dimension)
                : Replacer.woodworksFor(net.minecraft.world.level.block.Block.byItem(stack.getItem()));
        replacement.ifPresent(chest -> item.setItem(stack.transmuteCopy(chest, stack.getCount())));
    }

    @EventBusSubscriber(modid = WoodSwap.ID, bus = EventBusSubscriber.Bus.MOD)
    public static final class CreativeTabs {
        // Lowest priority, so Quark has already added its chests.
        @SubscribeEvent(priority = EventPriority.LOWEST)
        static void onBuildTab(BuildCreativeModeTabContentsEvent event) {
            Predicate<ItemStack> hide = s -> QuarkChests.isReplacedVanilla(s) || QuarkChests.isHidden(s);
            List.copyOf(event.getParentEntries()).stream().filter(hide)
                    .forEach(s -> event.remove(s, TabVisibility.PARENT_TAB_ONLY));
            List.copyOf(event.getSearchEntries()).stream().filter(hide)
                    .forEach(s -> event.remove(s, TabVisibility.SEARCH_TAB_ONLY));
        }
    }
}
