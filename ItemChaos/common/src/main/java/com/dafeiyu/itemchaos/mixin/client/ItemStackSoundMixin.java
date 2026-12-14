package com.dafeiyu.itemchaos.mixin.client;

import com.dafeiyu.itemchaos.ItemChaosState;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Eating, drinking and breaking sounds are selected on the stack. Swapping the
 * returned event keeps the original sound category, volume and pitch - only the
 * heard sample changes.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackSoundMixin {
    @Inject(method = "getEatingSound", at = @At("RETURN"), cancellable = true)
    private void itemchaos$randomizeEatingSound(CallbackInfoReturnable<SoundEvent> cir) {
        SoundEvent original = cir.getReturnValue();
        SoundEvent replacement = ItemChaosState.randomSound((ItemStack) (Object) this, original);
        if (replacement != null && replacement != original) {
            cir.setReturnValue(replacement);
        }
    }

    @Inject(method = "getDrinkingSound", at = @At("RETURN"), cancellable = true)
    private void itemchaos$randomizeDrinkingSound(CallbackInfoReturnable<SoundEvent> cir) {
        SoundEvent original = cir.getReturnValue();
        SoundEvent replacement = ItemChaosState.randomSound((ItemStack) (Object) this, original);
        if (replacement != null && replacement != original) {
            cir.setReturnValue(replacement);
        }
    }

    @Inject(method = "getBreakingSound", at = @At("RETURN"), cancellable = true)
    private void itemchaos$randomizeBreakingSound(CallbackInfoReturnable<SoundEvent> cir) {
        SoundEvent original = cir.getReturnValue();
        SoundEvent replacement = ItemChaosState.randomSound((ItemStack) (Object) this, original);
        if (replacement != null && replacement != original) {
            cir.setReturnValue(replacement);
        }
    }
}
