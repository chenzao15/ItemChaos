package com.dafeiyu.itemchaos.mixin.client;

import com.dafeiyu.itemchaos.ParticleChaosState;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Swaps every client particle before it is created, covering weather, potion and block effects. */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
    @ModifyVariable(method = "createParticle", at = @At("HEAD"), argsOnly = true, index = 1)
    private ParticleOptions itemchaos$randomizeParticle(ParticleOptions options) {
        return ParticleChaosState.replace(options);
    }
}
