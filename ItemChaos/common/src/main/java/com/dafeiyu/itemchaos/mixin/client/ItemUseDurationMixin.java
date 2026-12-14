package com.dafeiyu.itemchaos.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Gives the red mushroom a non-zero use duration so the server-side eat animation and the
 * first-person "using item" pose actually play when it is right-clicked.
 */
@Mixin(Item.class)
public abstract class ItemUseDurationMixin {
    @Inject(method = "getUseDuration", at = @At("RETURN"), cancellable = true)
    private void itemchaos$mushroomDuration(ItemStack stack, LivingEntity entity,
            CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValue() == 0 && stack.is(Items.RED_MUSHROOM)) {
            cir.setReturnValue(32);
        }
    }
}
