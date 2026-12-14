package com.dafeiyu.itemchaos.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.core.BlockPos;

/**
 * Starts the local "using item" state for the red mushroom so the first-person eating pose and
 * chew bob are visible immediately on right-click (the server also flags it for other players).
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "startUseItem", at = @At("HEAD"))
    private void itemchaos$startMushroomEat(CallbackInfo ci) {
        Minecraft minecraft = (Minecraft) (Object) this;
        if (minecraft.player != null && minecraft.player.getMainHandItem().is(Items.RED_MUSHROOM)
                && com.dafeiyu.itemchaos.ItemChaosConfig.mushroomEnabled()
                && !minecraft.player.isUsingItem() && !itemchaos$isPlanting(minecraft)) {
            minecraft.player.startUsingItem(InteractionHand.MAIN_HAND);
        }
    }

    private static boolean itemchaos$isPlanting(Minecraft minecraft) {
        HitResult hit = minecraft.player.pick(4.5D, 1.0F, false);
        if (!(hit instanceof BlockHitResult blockHit)) {
            return false;
        }
        BlockPos pos = blockHit.getBlockPos().relative(blockHit.getDirection());
        if (!minecraft.level.getBlockState(pos).canBeReplaced()) {
            return false;
        }
        BlockState mushroom = ((BlockItem) Items.RED_MUSHROOM).getBlock().defaultBlockState();
        return mushroom.canSurvive(minecraft.level, pos);
    }
}
