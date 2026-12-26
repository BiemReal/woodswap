package com.biem.woodswap.mixin;

import com.biem.woodswap.VehicleChests;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenRegion.class)
public class WorldGenRegionEntityMixin {
    @Inject(method = "addFreshEntity", at = @At("HEAD"))
    private void woodswap$vehicleChest(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        VehicleChests.apply((WorldGenRegion) (Object) this, entity);
    }
}
