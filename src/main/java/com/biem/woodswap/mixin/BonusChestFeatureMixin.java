package com.biem.woodswap.mixin;

import com.biem.woodswap.Replacer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.BonusChestFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The bonus chest is placed straight into the ServerLevel, so WorldGenRegionMixin never sees it. */
@Mixin(BonusChestFeature.class)
public class BonusChestFeatureMixin {
    // ordinal 0 is the chest; the later setBlock places the torches.
    @ModifyArg(
            method = "place",
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Lnet/minecraft/world/level/WorldGenLevel;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"),
            index = 1)
    private BlockState woodswap$bonusChest(BlockState state) {
        return Replacer.bonusChest(state);
    }
}
