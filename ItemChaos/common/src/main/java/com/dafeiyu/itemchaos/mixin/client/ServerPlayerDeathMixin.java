package com.dafeiyu.itemchaos.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.dafeiyu.itemchaos.ItemChaosConfig;

import net.minecraft.server.level.ServerPlayer;

/** Dying resets the red mushroom counter ("death makes you forget the hallucinations"). */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerDeathMixin {
    @Inject(method = "die", at = @At("HEAD"))
    private void itemchaos$resetMushroomCount(CallbackInfo ci) {
        com.dafeiyu.itemchaos.MushroomLogic.resetOnDeath((net.minecraft.server.level.ServerPlayer) (Object) this);
    }
}
