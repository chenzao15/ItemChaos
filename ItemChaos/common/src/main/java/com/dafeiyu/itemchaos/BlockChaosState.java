package com.dafeiyu.itemchaos;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stable per-block replacement models for the world.
 *
 * <p>Only the visual model is swapped. The block state itself (collision, hardness,
 * drops, block entity data, redstone behaviour) is untouched because the real state
 * keeps rendering through its own logic and only the baked model handed to
 * {@code BlockRenderDispatcher} changes.</p>
 */
public final class BlockChaosState {
    /** Guards the donor lookup, which itself asks the shaper for the donor's model. */
    private static final ThreadLocal<Boolean> RESOLVING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private static final Map<Block, Block> DONORS = new IdentityHashMap<>();
    private static final Map<BlockState, BakedModel> WRAPPED = new IdentityHashMap<>();
    private static List<Block> donorPool;
    private static List<Block> translucentPool;

    private BlockChaosState() {
    }

    public static boolean randomizing() {
        return ItemChaosConfig.get().blockModels();
    }

    public static boolean isCandidate(BlockState state) {
        if (state == null) {
            return false;
        }
        Block block = state.getBlock();
        return block != Blocks.AIR && state.getRenderShape() == RenderShape.MODEL;
    }

    public static int donorCount() {
        return pool(true).size() + pool(false).size();
    }

    /** @return the state whose model should be drawn, or {@code null} to keep the original. */
    public static BlockState donorState(BlockState state) {
        if (RESOLVING.get() || !randomizing() || !isCandidate(state)) {
            return null;
        }
        if (!ItemChaosConfig.get().allowsBlockCategory(BlockClassifier.categoryOf(state))) {
            return null;
        }
        if (state.getBlock() instanceof SignBlock) {
            return null;
        }
        boolean opaque = isOpaqueSolid(state);
        Block donor = donorFor(state.getBlock(), opaque);
        if (donor == null || donor == state.getBlock()) {
            return null;
        }
        BlockState donorState = donor.defaultBlockState();
        return donorState.getRenderShape() == RenderShape.MODEL ? donorState : null;
    }

    /** Called by the {@link BlockModelShaper} mixin after the vanilla lookup finished. */
    public static BakedModel donorModel(BlockModelShaper shaper, BlockState state) {
        if (RESOLVING.get() || !randomizing() || !isCandidate(state)) {
            return null;
        }
        BlockState donor = donorState(state);
        if (donor == null) {
            return null;
        }
        RESOLVING.set(true);
        try {
            BakedModel model = shaper.getBlockModel(donor);
            if (model == null || model == shaper.getModelManager().getMissingModel()) {
                return null;
            }
            return WRAPPED.computeIfAbsent(donor, s -> new FixedStateBakedModel(model, s));
        } catch (RuntimeException exception) {
            ItemChaos.LOGGER.debug("Could not resolve donor model for {}", donor, exception);
            return null;
        } finally {
            RESOLVING.set(false);
        }
    }

    /** Human readable status used by {@code /itemchaos inspect} and {@code status}. */
    public static String info(BlockState state) {
        if (state == null || !isCandidate(state)) {
            return "not model-rendered";
        }
        if (!randomizing()) {
            return "off";
        }
        if (!ItemChaosConfig.get().blockCategoryEnabled(BlockClassifier.categoryOf(state))) {
            return "off (block category disabled)";
        }
        BlockState donor = donorState(state);
        if (donor == null) {
            return "off (no donor)";
        }
        return BuiltInRegistries.BLOCK.getKey(donor.getBlock()).toString();
    }

    public static void invalidate() {
        DONORS.clear();
        WRAPPED.clear();
        donorPool = null;
        translucentPool = null;
        BlockClassifier.invalidate();
    }

    /** Donors must be opaque full-cube textures so glass/water/plants cannot leak into other blocks. */
    private static boolean isOpaqueSolid(BlockState state) {
        if (!state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
            return false;
        }
        return state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    private static Block donorFor(Block block, boolean opaque) {
        return DONORS.computeIfAbsent(block, b -> {
            List<Block> pool = pool(opaque);
            if (pool.isEmpty()) {
                return b;
            }
            int index = Math.floorMod((int) (mix(ItemChaosConfig.get().seed, Block.getId(b.defaultBlockState())) >>> 32), pool.size());
            Block donor = pool.get(index);
            if (donor == b) {
                donor = pool.get((index + 1) % pool.size());
            }
            return donor;
        });
    }

    private static synchronized List<Block> pool(boolean opaque) {
        List<Block> cached = opaque ? donorPool : translucentPool;
        if (cached != null) {
            return cached;
        }
        ItemChaosSettings settings = ItemChaosConfig.get();
        List<Block> pool = new ArrayList<>();
        try {
            BlockModelShaper shaper = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper();
            RESOLVING.set(true);
            try {
                for (Block block : BuiltInRegistries.BLOCK) {
                    if (block == Blocks.AIR || block instanceof SignBlock) {
                        continue;
                    }
                    BlockState state = block.defaultBlockState();
                    if (state.getRenderShape() != RenderShape.MODEL) {
                        continue;
                    }
                    if (isOpaqueSolid(state) != opaque) {
                        continue;
                    }
                    if (!settings.blockCategoryEnabled(BlockClassifier.categoryOf(state))) {
                        continue;
                    }
                    BakedModel model = shaper.getBlockModel(state);
                    if (model == null || model == shaper.getModelManager().getMissingModel()) {
                        continue;
                    }
                    pool.add(block);
                }
            } finally {
                RESOLVING.set(false);
            }
            if (opaque) {
                donorPool = pool;
            } else {
                translucentPool = pool;
            }
            ItemChaos.LOGGER.info("Item Chaos block donors: {} ({} blocks)", pool.size(),
                    opaque ? "opaque" : "translucent");
        } catch (RuntimeException exception) {
            ItemChaos.LOGGER.warn("Could not build the Item Chaos block donor pool yet", exception);
        }
        return pool;
    }

    private static long mix(long seed, int value) {
        long z = seed + 0x9E3779B97F4A7C15L * (value + 1L);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
