package com.dafeiyu.itemchaos.mixin.client;

import com.dafeiyu.itemchaos.BlockChaosState;

import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockModelShaper.class)
public abstract class BlockModelShaperMixin {
    @Inject(method = "getBlockModel", at = @At("RETURN"), cancellable = true)
    private void itemchaos$randomBlockModel(BlockState state, CallbackInfoReturnable<BakedModel> cir) {
        BakedModel replacement = BlockChaosState.donorModel((BlockModelShaper) (Object) this, state);
        if (replacement != null) {
            cir.setReturnValue(replacement);
        }
    }

    @Inject(method = "replaceCache", at = @At("HEAD"))
    private void itemchaos$clearBlockDonors(CallbackInfo ci) {
        BlockChaosState.invalidate();
    }
}
