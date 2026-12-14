package com.dafeiyu.itemchaos.client;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import com.dafeiyu.itemchaos.EntityChaosState;
import com.dafeiyu.itemchaos.ItemChaos;
import com.dafeiyu.itemchaos.ItemChaosConfig;
import com.dafeiyu.itemchaos.mixin.client.WalkAnimationStateAccessor;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/**
 * Draws an entity with a random donor renderer while the real entity keeps all of
 * its server-side state.
 *
 * <p>Instead of touching the real entity (which would corrupt it), a throw-away
 * donor entity is cached per real entity, its render state is copied every frame,
 * and the donor's renderer is invoked directly. EntityRenderDispatcher's own call
 * to the original renderer is redirected into this class.
 */
public final class EntityChaosRenderer {
    private static final Map<Entity, Entity> FAKES = new WeakHashMap<>();
    private static final Set<Entity> FAKE_SET = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<EntityType<?>> LOGGED = Collections.newSetFromMap(new IdentityHashMap<>());

    private EntityChaosRenderer() {
    }

    /** Drops cached donor entities so a new seed or switch takes effect immediately. */
    public static void invalidate() {
        FAKES.clear();
        FAKE_SET.clear();
        LOGGED.clear();
    }

    /**
     * Renders the original entity through a donor renderer.
     *
     * @return true when the caller must not render the entity itself
     */
    public static boolean render(Entity original, float yaw, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int packedLight) {
        if (original == null || FAKE_SET.contains(original)) {
            return false;
        }
        if (StructureEntityRenderer.render(original, poseStack, buffers, packedLight)) {
            return true;
        }
        if (!ItemChaosConfig.get().entityModels()) {
            return false;
        }
        EntityType<?> donorType = EntityChaosState.donorType(original.getType());
        if (LOGGED.add(original.getType())) {
            ItemChaos.LOGGER.info("EntityChaos render type={} donor={} entityModels={}",
                    original.getType(), donorType, ItemChaosConfig.get().entityModels());
        }
        if (donorType == null) {
            return false;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return false;
        }
        Entity fake = FAKES.get(original);
        if (fake == null || fake.getType() != donorType) {
            fake = donorType.create(level);
            if (fake == null) {
                return false;
            }
            if (FAKES.size() > 1024) {
                // Weak keys normally take care of this; keep the maps bounded anyway.
                FAKES.clear();
                FAKE_SET.clear();
            }
            FAKES.put(original, fake);
            FAKE_SET.add(fake);
        }
        copyState(original, fake, partialTick);
        renderWithDonor(fake, yaw, partialTick, poseStack, buffers, packedLight);
        return true;
    }

    @SuppressWarnings("unchecked")
    private static void renderWithDonor(Entity fake, float yaw, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int packedLight) {
        EntityRenderer<Entity> renderer = (EntityRenderer<Entity>) Minecraft.getInstance()
                .getEntityRenderDispatcher().getRenderer(fake);
        renderer.render(fake, yaw, partialTick, poseStack, buffers, packedLight);
    }

    private static void copyState(Entity from, Entity to, float partialTick) {
        to.setPosRaw(from.getX(), from.getY(), from.getZ());
        to.xo = from.xo;
        to.yo = from.yo;
        to.zo = from.zo;
        to.setYRot(from.getYRot());
        to.setXRot(from.getXRot());
        to.yRotO = from.yRotO;
        to.xRotO = from.xRotO;
        to.tickCount = from.tickCount;
        to.setDeltaMovement(from.getDeltaMovement());
        to.setShiftKeyDown(from.isShiftKeyDown());
        to.setSprinting(from.isSprinting());
        to.setInvisible(from.isInvisible());
        to.setPose(from.getPose());
        to.setCustomName(from.getCustomName());
        to.setCustomNameVisible(from.isCustomNameVisible());

        if (!(to instanceof LivingEntity living)) {
            return;
        }
        LivingEntity source = from instanceof LivingEntity sourceLiving ? sourceLiving : null;
        if (source == null) {
            living.yBodyRot = from.getYRot();
            living.yBodyRotO = from.yRotO;
            living.yHeadRot = from.getYRot();
            living.yHeadRotO = from.yRotO;
            return;
        }
        living.yBodyRot = source.yBodyRot;
        living.yBodyRotO = source.yBodyRotO;
        living.yHeadRot = source.yHeadRot;
        living.yHeadRotO = source.yHeadRotO;
        living.hurtTime = source.hurtTime;
        living.deathTime = source.deathTime;
        living.swinging = source.swinging;
        living.oAttackAnim = source.oAttackAnim;
        living.attackAnim = source.attackAnim;
        living.walkAnimation.setSpeed(source.walkAnimation.speed());
        WalkAnimationStateAccessor accessor = (WalkAnimationStateAccessor) (Object) living.walkAnimation;
        accessor.setPosition(source.walkAnimation.position(partialTick));
        accessor.setSpeedOld(source.walkAnimation.speed(partialTick));
        if (living instanceof AgeableMob ageable && source instanceof AgeableMob sourceAgeable) {
            ageable.setBaby(sourceAgeable.isBaby());
        }
    }
}
