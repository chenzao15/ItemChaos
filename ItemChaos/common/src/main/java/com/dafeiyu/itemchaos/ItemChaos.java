package com.dafeiyu.itemchaos;

import java.nio.file.Path;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared entry point for Item Chaos.
 *
 * <p>This mod is client side only: it changes how items are drawn and which sound
 * events the client plays. Gameplay logic, item data and server state are never
 * touched, so installing it on a server is neither required nor useful.</p>
 */
public final class ItemChaos {
    public static final String MOD_ID = "itemchaos";
    public static final String VERSION = "beta0.9.14";
    public static final Logger LOGGER = LoggerFactory.getLogger("ItemChaos");

    private ItemChaos() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    /** Loads the shared config file. Safe to call more than once. */
    public static void init(Path configDir) {
        ItemChaosConfig.init(configDir);
        ItemChaosState.invalidate();
        BlockChaosState.invalidate();
        ItemChaos.LOGGER.info("Item Chaos {} loaded (seed {}, auto reshuffle {} s)",
                VERSION, ItemChaosConfig.get().seed, ItemChaosConfig.get().autoReshuffleSeconds);
    }

    /**
     * Rebuilds the loaded chunks so a changed block mapping is visible immediately.
     * Must run on the client thread.
     */
    /**
     * Rebuilds only the 3x3 chunks around the player so a changed block mapping shows up
     * immediately without flashing the whole map. Must run on the client thread.
     */
    public static void refreshRenderers() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || minecraft.levelRenderer == null) {
            return;
        }
        int centerX = minecraft.player.chunkPosition().x;
        int centerZ = minecraft.player.chunkPosition().z;
        int minSection = minecraft.level.getMinSection();
        int maxSection = minecraft.level.getMaxSection();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int sectionY = minSection; sectionY < maxSection; sectionY++) {
                    minecraft.levelRenderer.setSectionDirty(centerX + dx, sectionY, centerZ + dz);
                }
            }
        }
    }
}
