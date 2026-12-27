package com.biem.woodswap.mixin;

import com.biem.woodswap.Replacer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
    @Shadow
    public abstract Block getBlock();

    @Shadow
    protected abstract boolean canPlace(BlockPlaceContext context, BlockState state);

    @Inject(method = "getPlacementState", at = @At("HEAD"), cancellable = true)
    private void woodswap$placeVariant(BlockPlaceContext context, CallbackInfoReturnable<BlockState> cir) {
        Replacer.placedChest(getBlock(), context.getLevel().dimension()).ifPresent(replacement -> {
            // Ask the replacement for its own state so double chests connect correctly.
            BlockState state = replacement.getStateForPlacement(context);
            cir.setReturnValue(state != null && canPlace(context, state) ? state : null);
        });
    }
}
