package com.dafeiyu.itemchaos;

import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Drives the optional periodic reshuffle on the client tick. */
public final class ItemChaosTicker {
    private static int counter;
    private static int lastTotalSeconds = -1;

    private ItemChaosTicker() {
    }

    public static void tick(Minecraft minecraft) {
        com.dafeiyu.itemchaos.client.ItemChaosScreen.tick(minecraft);
        if (minecraft == null || minecraft.level == null) {
            counter = 0;
            return;
        }
        ItemChaosSettings settings = ItemChaosConfig.get();
        int seconds = settings.autoReshuffleSeconds;
        if (seconds <= 0 || !(settings.anyFeatureOn() || ItemChaosConfig.entityStructures())) {
            counter = 0;
            lastTotalSeconds = -1;
            return;
        }
        if (lastTotalSeconds != seconds) {
            lastTotalSeconds = seconds;
            counter = 0;
        }
        if (minecraft.isPaused()) {
            return;
        }
        counter++;
        if (counter < seconds * 20) {
            return;
        }
        counter = 0;
        reshuffleNow(minecraft);
    }

    /** Re-rolls the seed immediately (menu button and debug command). */
    public static void reshuffleNow(Minecraft minecraft) {
        long generated = ThreadLocalRandom.current().nextLong();
        final long seed = generated == 0L ? 1L : generated;
        ItemChaosConfig.update(current -> current.withSeed(seed));
        if (minecraft != null && minecraft.gui != null) {
            minecraft.gui.setOverlayMessage(Component.literal("Item Chaos reshuffled (seed " + seed + ")"), false);
        }
        ItemChaos.LOGGER.info("Item Chaos reshuffle, seed {}", seed);
    }

    /** Seconds until the next automatic reshuffle, or -1 when it is off. */
    public static int secondsRemaining() {
        ItemChaosSettings settings = ItemChaosConfig.get();
        int seconds = settings.autoReshuffleSeconds;
        if (seconds <= 0 || !(settings.anyFeatureOn() || ItemChaosConfig.entityStructures())) {
            return -1;
        }
        int left = seconds - counter / 20;
        return Math.max(0, left);
    }
}
