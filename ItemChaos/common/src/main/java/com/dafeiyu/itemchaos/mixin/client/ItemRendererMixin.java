package com.dafeiyu.itemchaos.mixin.client;

import com.dafeiyu.itemchaos.ItemChaosState;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every item render path (GUI, held, dropped, item frame) asks
 * {@link ItemRenderer#getModel} for the model it is about to draw, so this single
 * hook covers the whole visual side of the mod.
 */
@Mixin(ItemRenderer.class)
public class ItemRendererMixin {
    @Inject(method = "getModel", at = @At("RETURN"), cancellable = true)
    private void itemchaos$randomizeModel(ItemStack stack, Level level, LivingEntity entity, int seed,
            CallbackInfoReturnable<BakedModel> cir) {
        BakedModel replacement = ItemChaosState.randomModel(stack);
        if (replacement != null) {
            cir.setReturnValue(replacement);
        }
    }
}
