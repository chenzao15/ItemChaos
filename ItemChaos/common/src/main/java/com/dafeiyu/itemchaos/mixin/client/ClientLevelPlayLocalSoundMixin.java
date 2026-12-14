package com.dafeiyu.itemchaos.mixin.client;

import com.dafeiyu.itemchaos.client.PlayerSoundChaos;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public class ClientLevelPlayLocalSoundMixin {
    @Inject(method = "playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V",
            at = @At("HEAD"), cancellable = true)
    private void itemchaos$randomiseLocalSound(double x, double y, double z, SoundEvent sound, SoundSource source,
            float volume, float pitch, boolean distanceDelay, CallbackInfo ci) {
        SoundEvent mapped = PlayerSoundChaos.random(sound);
        if (mapped == sound) {
            return;
        }
        ci.cancel();
        Minecraft.getInstance().getSoundManager().play(
                new SimpleSoundInstance(mapped, source, volume, pitch, SoundInstance.createUnseededRandom(), x, y, z));
    }
}