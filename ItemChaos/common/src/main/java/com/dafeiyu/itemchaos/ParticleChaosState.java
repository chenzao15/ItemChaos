package com.dafeiyu.itemchaos;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Stable per-particle-type replacement for client particles.
 *
 * <p>Every particle that the client asks {@code ParticleEngine} to create is swapped for a
 * donor: either another vanilla particle type, or - when {@code particleItemTextures} is on -
 * an item particle carrying a random item so the particle visually borrows that item's
 * texture. Spawn position, count and velocity are left untouched, so rain, snow, potion
 * splash and block break effects keep their original emission pattern.</p>
 */
public final class ParticleChaosState {
    private static final Map<ParticleType<?>, ParticleType<?>> DONORS = new IdentityHashMap<>();
    private static final List<ParticleType<?>> LOGGED = new ArrayList<>();

    private static List<SimpleParticleType> pool;
    private static List<Item> itemPool;

    private ParticleChaosState() {
    }

    public static boolean randomizing() {
        return ItemChaosConfig.get().particles();
    }

    public static int donorCount() {
        return pool().size();
    }

    /** @return the options to spawn instead, or the original options when nothing applies. */
    public static ParticleOptions replace(ParticleOptions original) {
        if (original == null || !randomizing()) {
            return original;
        }
        try {
            if (ItemChaosConfig.get().particleItemTextures()) {
                Item item = itemDonor(original.getType());
                if (item == null || item == Items.AIR) {
                    return original;
                }
                logOnce(original.getType(), BuiltInRegistries.ITEM.getKey(item));
                return new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(item));
            }
            ParticleType<?> donor = simpleDonor(original.getType());
            if (donor == null || donor == original.getType() || !(donor instanceof ParticleOptions options)) {
                return original;
            }
            logOnce(original.getType(), BuiltInRegistries.PARTICLE_TYPE.getKey(donor));
            return options;
        } catch (RuntimeException exception) {
            ItemChaos.LOGGER.debug("Could not randomize particle {}", original, exception);
            return original;
        }
    }

    public static void invalidate() {
        DONORS.clear();
        LOGGED.clear();
        pool = null;
        itemPool = null;
    }

    private static void logOnce(ParticleType<?> source, Object donor) {
        synchronized (LOGGED) {
            if (LOGGED.size() >= 8 || LOGGED.contains(source)) {
                return;
            }
            LOGGED.add(source);
        }
        ItemChaos.LOGGER.info("Item Chaos particle {} -> {}",
                BuiltInRegistries.PARTICLE_TYPE.getKey(source), donor);
    }

    private static ParticleType<?> simpleDonor(ParticleType<?> source) {
        return DONORS.computeIfAbsent(source, type -> {
            List<SimpleParticleType> candidates = pool();
            if (candidates.isEmpty()) {
                return type;
            }
            int sourceId = id(type);
            int index = Math.floorMod((int) (mix(ItemChaosConfig.get().seed, sourceId) >>> 32), candidates.size());
            SimpleParticleType donor = candidates.get(index);
            if (donor == type) {
                donor = candidates.get((index + 1) % candidates.size());
            }
            return donor;
        });
    }

    private static Item itemDonor(ParticleType<?> source) {
        List<Item> items = itemPool();
        if (items.isEmpty()) {
            return null;
        }
        int index = Math.floorMod((int) (mix(ItemChaosConfig.get().seed ^ 0x5DEECE66DL, id(source)) >>> 32), items.size());
        return items.get(index);
    }

    private static List<SimpleParticleType> pool() {
        if (pool != null) {
            return pool;
        }
        List<SimpleParticleType> candidates = new ArrayList<>();
        for (ParticleType<?> type : BuiltInRegistries.PARTICLE_TYPE) {
            // FISHING renders as WakeParticle, which indexes its sprite with (60 - lifetime) % 4.
            // Mods such as TACZ call setLifetime() on the particle returned by createParticle(),
            // so a long lifetime would drive that index negative and crash the game.
            if (type instanceof SimpleParticleType simple && type != ParticleTypes.FISHING) {
                candidates.add(simple);
            }
        }
        pool = candidates;
        ItemChaos.LOGGER.info("Item Chaos particle donors: {}", candidates.size());
        return candidates;
    }

    private static List<Item> itemPool() {
        if (itemPool != null) {
            return itemPool;
        }
        List<Item> items = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item != Items.AIR) {
                items.add(item);
            }
        }
        itemPool = items;
        return items;
    }

    private static int id(ParticleType<?> type) {
        var key = BuiltInRegistries.PARTICLE_TYPE.getKey(type);
        return key == null ? 0 : key.hashCode();
    }

    private static long mix(long seed, int value) {
        long z = seed + 0x9E3779B97F4A7C15L * (value + 1L);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
