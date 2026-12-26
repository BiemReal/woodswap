package com.biem.woodswap.mixin;

import net.neoforged.fml.loading.LoadingModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps Quark's chest module on beside Woodworks, so its stone chests stay available. */
@Pseudo
@Mixin(targets = "org.violetmoon.zeta.module.ZetaModule", remap = false)
public abstract class ZetaModuleMixin {
    @Shadow(remap = false)
    public abstract void setIgnoreAntiOverlap(boolean ignore);

    @Inject(method = "setEnabled", at = @At("HEAD"), remap = false)
    private void woodswap$keepStoneChests(CallbackInfo ci) {
        if (getClass().getName().startsWith("org.violetmoon.quark.content.building.module.VariantChestsModule")
                && LoadingModList.get().getModFileById("woodworks") != null) {
            setIgnoreAntiOverlap(true);
        }
    }
}
