package com.dafeiyu.itemchaos.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.dafeiyu.itemchaos.MushroomLogic;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.core.BlockPos;

/**
 * Lets the red mushroom start the eat animation (the unlock itself fires on use completion in
 * {@link MushroomLogic}) and lets drinking milk clear the chaos state, potion effects and all
 * randomization.
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void itemchaos$useItem(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir) {
        if (stack.is(Items.MILK_BUCKET)) {
            if (!player.isShiftKeyDown()) {
                // Plain right-click: vanilla drink (clears potion effects, drinks one bucket).
                return;
            }
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
                if (!player.getInventory().add(new ItemStack(Items.BUCKET))) {
                    player.drop(new ItemStack(Items.BUCKET), false);
                }
            }
            MushroomLogic.reset(player);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1.0F, 1.0F);
            cir.setReturnValue(InteractionResult.CONSUME);
            return;
        }
        if (!stack.is(Items.RED_MUSHROOM)) {
            return;
        }
        if (!com.dafeiyu.itemchaos.ItemChaosConfig.mushroomEnabled()) {
            // Dedicated switch: vanilla behaviour (right-click plants the mushroom, never eats it).
            return;
        }
        if (itemchaos$isPlanting(player)) {
            // Vanilla path: place the mushroom block on valid soil instead of eating it.
            return;
        }
        player.startUsingItem(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8F, 1.0F);
        cir.setReturnValue(InteractionResult.CONSUME);
    }

    private static boolean itemchaos$isPlanting(ServerPlayer player) {
        HitResult hit = player.pick(4.5D, 1.0F, false);
        if (!(hit instanceof BlockHitResult blockHit)) {
            return false;
        }
        BlockPos pos = blockHit.getBlockPos().relative(blockHit.getDirection());
        if (!player.level().getBlockState(pos).canBeReplaced()) {
            return false;
        }
        BlockState mushroom = ((BlockItem) Items.RED_MUSHROOM).getBlock().defaultBlockState();
        return mushroom.canSurvive(player.level(), pos);
    }
}
