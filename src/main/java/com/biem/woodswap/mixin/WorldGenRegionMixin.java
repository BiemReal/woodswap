package com.biem.woodswap.mixin;

import com.biem.woodswap.Replacer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Every structure and feature places blocks through this method during world generation. */
@Mixin(WorldGenRegion.class)
public class WorldGenRegionMixin {
    @ModifyVariable(
            method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"), argsOnly = true)
    private BlockState woodswap$replace(BlockState state, BlockPos pos) {
        return Replacer.replace((WorldGenRegion) (Object) this, pos, state);
    }
}
