package com.dafeiyu.itemchaos.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.dafeiyu.itemchaos.MushroomLogic;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Fires the mushroom effect only when the eating animation actually completes, not on the first
 * right-click. Runs on the logical server; the client-side completion is ignored.
 */
@Mixin(LivingEntity.class)
public abstract class MushroomCompletionMixin {
    @Inject(method = "completeUsingItem", at = @At("HEAD"))
    private void itemchaos$finishEating(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = player.getUseItem();
        if (!stack.is(Items.RED_MUSHROOM)) {
            return;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        MushroomLogic.eat(player);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
