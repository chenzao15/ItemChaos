package com.dafeiyu.itemchaos.client;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.dafeiyu.itemchaos.EntityChaosState;
import com.dafeiyu.itemchaos.ItemChaos;
import com.dafeiyu.itemchaos.ItemChaosConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws a real entity as a small vanilla structure instead of its own model.
 *
 * <p>Structure templates are read from the client data pack and flattened into a
 * list of block states. Rendering reuses the block renderer for every block, which
 * keeps the look identical to the placed structure while the entity keeps moving,
 * colliding and sounding exactly like before.
 */
public final class StructureEntityRenderer {
    private static final int MAX_BLOCKS = 200;
    private static final int MIN_BLOCKS = 16;
    private static final int MAX_DIMENSION = 16;
    private static final double MAX_DISTANCE_SQ = 48.0 * 48.0;

    private static volatile List<Structure> structures;
    private static final Set<EntityType<?>> LOGGED = Collections.newSetFromMap(new IdentityHashMap<>());

    private StructureEntityRenderer() {
    }

    public static void invalidate() {
        LOGGED.clear();
    }

    /** Number of structure templates available for entity replacement. */
    public static int count() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? 0 : structures(minecraft).size();
    }

    /**
     * @return true when the entity was drawn as a structure and the caller must skip
     *         the entity's own renderer
     */
    /** Human readable descriptor for the command output. */
    public static String info(EntityType<?> type) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return "no structure templates (singleplayer only)";
        }
        List<Structure> pool = structures(minecraft);
        if (pool.isEmpty()) {
            return "no structure templates (singleplayer only)";
        }
        if (!ItemChaosConfig.entityStructures()) {
            return "entities as structures OFF";
        }
        Structure structure = pool.get(EntityChaosState.indexFor(type, pool.size()));
        return structure.name + " (" + structure.blocks.size() + " blocks)";
    }
    public static boolean render(Entity entity, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        if (!ItemChaosConfig.entityStructures() || !EntityChaosState.isRandomizable(entity.getType())) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return false;
        }
        if (entity.distanceToSqr(minecraft.player) > MAX_DISTANCE_SQ) {
            return false;
        }
        List<Structure> pool = structures(minecraft);
        if (pool.isEmpty()) {
            return false;
        }
        Structure structure = pool.get(EntityChaosState.indexFor(entity.getType(), pool.size()));
        if (LOGGED.add(entity.getType())) {
            ItemChaos.LOGGER.info("EntityChaos structure type={} donor={} blocks={}",
                    entity.getType(), structure.name, structure.blocks.size());
        }

        BlockRenderDispatcher blockRenderer = minecraft.getBlockRenderer();
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        poseStack.translate(-structure.sizeX / 2.0, 0.0, -structure.sizeZ / 2.0);
        for (BlockEntry block : structure.blocks) {
            poseStack.pushPose();
            poseStack.translate(block.x, block.y, block.z);
            blockRenderer.renderSingleBlock(block.state, poseStack, buffers, packedLight,
                    OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
        poseStack.popPose();
        return true;
    }

    private static List<Structure> structures(Minecraft minecraft) {
        List<Structure> current = structures;
        if (current == null) {
            current = load(minecraft);
            structures = current;
        }
        return current;
    }

    private static List<Structure> load(Minecraft minecraft) {
        if (minecraft.level == null) {
            return List.of();
        }
        var server = minecraft.getSingleplayerServer();
        if (server == null) {
            return List.of();
        }
        HolderGetter<Block> blocks = minecraft.level.holderLookup(Registries.BLOCK);
        List<Structure> loaded = new ArrayList<>();
        Map<ResourceLocation, Resource> found = server.getResourceManager()
                .listResources("structure", id -> id.getPath().endsWith(".nbt"));
        for (ResourceLocation id : found.keySet()) {
            Structure structure = loadOne(minecraft, blocks, id);
            if (structure != null) {
                loaded.add(structure);
            }
        }
        // Stable order so the same seed always maps an entity type to the same structure.
        loaded.sort((a, b) -> a.name.compareTo(b.name));
        ItemChaos.LOGGER.info("EntityChaos structure templates loaded: {}", loaded.size());
        return loaded;
    }

    private static Structure loadOne(Minecraft minecraft, HolderGetter<Block> blocks, ResourceLocation id) {
        var server = minecraft.getSingleplayerServer();
        if (server == null) {
            return null;
        }
        Optional<Resource> resource = server.getResourceManager().getResource(id);
        if (resource.isEmpty()) {
            return null;
        }
        String path = id.getPath();
        if (path.startsWith("structure/")) {
            path = path.substring("structure/".length());
        }
        if (path.endsWith(".nbt")) {
            path = path.substring(0, path.length() - 4);
        }
        try (InputStream raw = resource.get().open()) {
            CompoundTag tag = readTag(raw);
            ListTag paletteTag = tag.getList("palette", 10);
            ListTag blockTag = tag.getList("blocks", 10);
            if (paletteTag.isEmpty() || blockTag.isEmpty() || blockTag.size() < MIN_BLOCKS) {
                return null;
            }
            if (blockTag.size() > MAX_BLOCKS) {
                return null;
            }
            BlockState[] palette = new BlockState[paletteTag.size()];
            for (int i = 0; i < palette.length; i++) {
                palette[i] = NbtUtils.readBlockState(blocks, paletteTag.getCompound(i));
            }
            List<BlockEntry> entries = new ArrayList<>();
            for (int i = 0; i < blockTag.size(); i++) {
                CompoundTag entryTag = blockTag.getCompound(i);
                int stateIndex = entryTag.getInt("state");
                if (stateIndex < 0 || stateIndex >= palette.length) {
                    continue;
                }
                BlockState state = palette[stateIndex];
                if (state.isAir()) {
                    continue;
                }
                ListTag posTag = entryTag.getList("pos", 3);
                entries.add(new BlockEntry(posTag.getInt(0), posTag.getInt(1), posTag.getInt(2), state));
            }
            if (entries.size() < 16 || entries.size() > MAX_BLOCKS) {
                return null;
            }
            ListTag sizeTag = tag.getList("size", 3);
            int sizeX = Math.max(1, sizeTag.getInt(0));
            int sizeY = Math.max(1, sizeTag.getInt(1));
            int sizeZ = Math.max(1, sizeTag.getInt(2));
            if (Math.max(sizeX, Math.max(sizeY, sizeZ)) > MAX_DIMENSION) {
                return null;
            }
            return new Structure(path, sizeX, sizeZ, entries);
        } catch (Exception exception) {
            ItemChaos.LOGGER.warn("Could not load structure {}: {}", path, exception.toString());
            return null;
        }
    }

    private static CompoundTag readTag(InputStream raw) throws Exception {
        BufferedInputStream buffered = new BufferedInputStream(raw);
        buffered.mark(2);
        int b0 = buffered.read();
        int b1 = buffered.read();
        buffered.reset();
        if (b0 == 0x1F && b1 == 0x8B) {
            return NbtIo.readCompressed(buffered, NbtAccounter.unlimitedHeap());
        }
        DataInputStream data = new DataInputStream(buffered);
        return NbtIo.read(data);
    }

    private record BlockEntry(int x, int y, int z, BlockState state) {
    }

    private record Structure(String name, int sizeX, int sizeZ, List<BlockEntry> blocks) {
    }
}
