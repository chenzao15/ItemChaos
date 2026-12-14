package com.dafeiyu.itemchaos.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;

import com.dafeiyu.itemchaos.client.Hallucination;

@Mixin(Gui.class)
public abstract class GuiMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void itemchaos$renderHallucination(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        Hallucination.tick(Minecraft.getInstance());
        Hallucination.renderOverlay(guiGraphics);
    }
}
