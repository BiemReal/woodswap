package com.biem.woodswap.mixin;

import com.biem.woodswap.Replacer;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.commands.PlaceCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlaceCommand.class)
public class PlaceCommandMixin {
    @Inject(method = "placeStructure", at = @At("RETURN"))
    private static void woodswap$replacePlaced(CallbackInfoReturnable<Integer> cir,
                                               @Local ServerLevel level, @Local StructureStart start) {
        Replacer.replacePlaced(level, start);
    }
}
