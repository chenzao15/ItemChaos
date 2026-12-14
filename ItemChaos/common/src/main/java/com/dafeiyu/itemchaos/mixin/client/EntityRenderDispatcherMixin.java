package com.dafeiyu.itemchaos.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.dafeiyu.itemchaos.client.EntityChaosRenderer;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;

/** Replaces the renderer call inside EntityRenderDispatcher.render with a donor renderer. */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void itemchaos$randomEntityModel(EntityRenderer<?> renderer, Entity entity, float yaw, float partialTick,
            PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        if (!EntityChaosRenderer.render(entity, yaw, partialTick, poseStack, buffers, packedLight)) {
            itemchaos$renderOriginal(renderer, entity, yaw, partialTick, poseStack, buffers, packedLight);
        }
    }

    @SuppressWarnings("unchecked")
    private static void itemchaos$renderOriginal(EntityRenderer<?> renderer, Entity entity, float yaw,
            float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        ((EntityRenderer<Entity>) renderer).render(entity, yaw, partialTick, poseStack, buffers, packedLight);
    }
}
