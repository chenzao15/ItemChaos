package com.dafeiyu.itemchaos.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.dafeiyu.itemchaos.EntityChaosState;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;

/**
 * Entity ambient/hurt/death/step sounds are played through {@link Entity#playSound},
 * which normally sends a positional sound. Swapping the sound here also covers the
 * integrated server side, so every client hears the donor's sound.
 */
@Mixin(Entity.class)
public class EntitySoundMixin {
    @ModifyVariable(method = "playSound(Lnet/minecraft/sounds/SoundEvent;FF)V", at = @At("HEAD"), argsOnly = true, index = 1)
    private SoundEvent itemchaos$randomEntitySound(SoundEvent sound) {
        return EntityChaosState.soundFor((Entity) (Object) this, sound);
    }
}
