package com.dafeiyu.itemchaos.mixin.client;

import com.dafeiyu.itemchaos.client.PlayerSoundChaos;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Single funnel for every sound the client actually plays: footsteps, block
 * breaking/placing, item use, attacks and server-sent sounds all end up in this
 * private method. Mapping here keeps every path covered with one hook.
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelPlaySoundMixin {
    @ModifyVariable(method = "playSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZJ)V",
            at = @At("HEAD"), argsOnly = true, index = 7)
    private SoundEvent itemchaos$randomisePlayedSound(SoundEvent sound) {
        return PlayerSoundChaos.random(sound);
    }
}
