package com.dafeiyu.itemchaos.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.entity.WalkAnimationState;

/** Lets the donor entity receive the real entity's walk animation. */
@Mixin(WalkAnimationState.class)
public interface WalkAnimationStateAccessor {
    @Accessor("position")
    void setPosition(float value);

    @Accessor("speedOld")
    void setSpeedOld(float value);
}
