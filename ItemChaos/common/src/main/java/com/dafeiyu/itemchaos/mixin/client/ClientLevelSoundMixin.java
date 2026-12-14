package com.dafeiyu.itemchaos.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.dafeiyu.itemchaos.EntityChaosState;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/** Swaps every entity-bound sound for the matching sound of the entity's donor. */
@Mixin(ClientLevel.class)
public class ClientLevelSoundMixin {
    @Redirect(
            method = "playSeededSound(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V",
            at = @At(
                    value = "NEW",
                    target = "Lnet/minecraft/client/resources/sounds/EntityBoundSoundInstance;"))
    private EntityBoundSoundInstance itemchaos$entitySound(SoundEvent sound, SoundSource source, float volume,
            float pitch, Entity entity, long seed) {
        return new EntityBoundSoundInstance(EntityChaosState.soundFor(entity, sound), source, volume, pitch, entity, seed);
    }

    @Redirect(
            method = "playLocalSound(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V",
            at = @At(
                    value = "NEW",
                    target = "Lnet/minecraft/client/resources/sounds/EntityBoundSoundInstance;"))
    private EntityBoundSoundInstance itemchaos$localEntitySound(SoundEvent sound, SoundSource source, float volume,
            float pitch, Entity entity, long seed) {
        return new EntityBoundSoundInstance(EntityChaosState.soundFor(entity, sound), source, volume, pitch, entity, seed);
    }
}
