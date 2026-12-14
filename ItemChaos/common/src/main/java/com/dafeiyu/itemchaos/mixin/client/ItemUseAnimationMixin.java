package com.dafeiyu.itemchaos.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;

/**
 * Makes the red mushroom use the eating animation (arm raise + chew bob) so right-clicking it
 * looks like the player is actually munching on it.
 */
@Mixin(Item.class)
public abstract class ItemUseAnimationMixin {
    @Inject(method = "getUseAnimation", at = @At("RETURN"), cancellable = true)
    private void itemchaos$mushroomAnimation(ItemStack stack, CallbackInfoReturnable<UseAnim> cir) {
        if (stack.is(Items.RED_MUSHROOM)) {
            cir.setReturnValue(UseAnim.EAT);
        }
    }
}
