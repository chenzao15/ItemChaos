package com.dafeiyu.itemchaos.client;

import java.util.ArrayList;
import java.util.List;

import com.dafeiyu.itemchaos.ItemChaosConfig;
import com.dafeiyu.itemchaos.ItemChaosState;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/**
 * Randomises the sounds the world plays on behalf of players: footsteps, block
 * breaking/placing, swimming, attacking and item use. Uses the same seed as the
 * other visuals so every client in a synced world agrees on the mapping.
 */
public final class PlayerSoundChaos {
    private static List<SoundEvent> pool;
    private static int logged;

    private PlayerSoundChaos() {
    }

    public static void invalidate() {
        pool = null;
        logged = 0;
    }

    public static SoundEvent random(SoundEvent original) {
        if (original == null || !ItemChaosConfig.get().itemSounds()) {
            return original;
        }
        ResourceLocation id = BuiltInRegistries.SOUND_EVENT.getKey(original);
        if (id == null) {
            return original;
        }
        String path = id.getPath();
        boolean eligible = path.startsWith("block.") || path.startsWith("item.")
                || path.startsWith("entity.player.");
        if (!eligible) {
            return original;
        }
        List<SoundEvent> donors = pool();
        if (donors.isEmpty()) {
            return original;
        }
        long random = ItemChaosState.mix(ItemChaosConfig.get().seed,
                id.toString().hashCode() ^ 0x5EED5EED) >>> 32;
        int index = (int) Math.floorMod(random, donors.size());
        SoundEvent donor = donors.get(index);
        if (donor == original) {
            donor = donors.get((index + 1) % donors.size());
        }
        if (logged < 6) {
            logged++;
            com.dafeiyu.itemchaos.ItemChaos.LOGGER.info("PlayerSound {} -> {}", id, BuiltInRegistries.SOUND_EVENT.getKey(donor));
        }
        return donor;
    }

    private static List<SoundEvent> pool() {
        if (pool == null) {
            List<SoundEvent> built = new ArrayList<>();
            for (SoundEvent sound : BuiltInRegistries.SOUND_EVENT) {
                ResourceLocation id = BuiltInRegistries.SOUND_EVENT.getKey(sound);
                if (id == null) {
                    continue;
                }
                String path = id.getPath();
                if (path.startsWith("block.") || path.startsWith("item.") || path.startsWith("entity.player.")) {
                    if (path.equals("block.stone.step") || path.startsWith("block.note_block")) {
                        continue;
                    }
                    built.add(sound);
                }
            }
            pool = built;
        }
        return pool;
    }
}
