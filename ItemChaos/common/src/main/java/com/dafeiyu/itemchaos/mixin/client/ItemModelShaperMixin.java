package com.dafeiyu.itemchaos.mixin.client;

import com.dafeiyu.itemchaos.ItemChaosState;
import net.minecraft.client.renderer.ItemModelShaper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A resource reload replaces every baked model, so cached donor models must be
 * dropped before the shaper rebuilds its cache.
 */
@Mixin(ItemModelShaper.class)
public class ItemModelShaperMixin {
    @Inject(method = "rebuildCache", at = @At("HEAD"))
    private void itemchaos$invalidateDonors(CallbackInfo ci) {
        ItemChaosState.invalidate();
    }
}
