package com.dafeiyu.itemchaos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * Stable seeded mapping from an entity type to a "donor" entity type, and from an
 * original entity sound to the donor's matching sound.
 *
 * <p>Only rendering is affected: the donor renderer is fed a throw-away copy of the
 * real entity, so the real entity keeps every attribute. Every non-player entity is
 * eligible, including minecarts, item frames and armor stands; dropped items are
 * excluded because their look is already covered by the item model randomization.
 * Donors are restricted to real mob categories because misc/technical entity
 * renderers read state that a default-constructed entity does not have (and a few
 * render nothing at all).
 */
public final class EntityChaosState {
    private static final Map<EntityType<?>, EntityType<?>> MODEL_DONORS = new IdentityHashMap<>();
    private static final Map<EntityType<?>, EntityType<?>> SOUND_DONORS = new IdentityHashMap<>();
    private static final Map<Long, SoundEvent> SOUND_CACHE = new HashMap<>();
    private static final Set<EntityType<?>> SOUND_LOGGED = Collections.newSetFromMap(new IdentityHashMap<>());
    private static List<EntityType<?>> donorPool;
    private static List<SoundEvent> soundPool;

    private EntityChaosState() {
    }

    public static boolean isRandomizable(EntityType<?> type) {
        return type != null
                && type != EntityType.PLAYER
                && type != EntityType.ITEM;
    }

    /** Donors must be real mobs; misc/technical renderers rely on state a stub lacks. */
    public static boolean isDonor(EntityType<?> type) {
        return isRandomizable(type)
                && type != EntityType.ENDER_DRAGON
                && type != EntityType.WITHER
                && type.getCategory() != MobCategory.MISC;
    }

    /** The donor whose renderer should draw this entity, or {@code null} when disabled. */
    public static EntityType<?> donorType(EntityType<?> type) {
        if (!ItemChaosConfig.get().entityModels() || !isRandomizable(type)) {
            return null;
        }
        return pickDonor(type, MODEL_DONORS);
    }

    /** The donor whose sounds this entity should use, or {@code null} when disabled. */
    private static EntityType<?> soundDonor(EntityType<?> type) {
        if (!ItemChaosConfig.get().entitySounds() || !isRandomizable(type)) {
            return null;
        }
        return pickDonor(type, SOUND_DONORS);
    }

    public static SoundEvent soundFor(Entity entity, SoundEvent original) {
        return entity == null ? original : soundFor(entity.getType(), original);
    }

    public static SoundEvent soundFor(EntityType<?> type, SoundEvent original) {
        if (original == null) {
            return null;
        }
        EntityType<?> donor = soundDonor(type);
        if (donor == null || donor == type) {
            return original;
        }
        long cacheKey = ((long) original.hashCode() << 32) ^ (donor.hashCode() & 0xFFFF_FFFFL);
        SoundEvent cached = SOUND_CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        SoundEvent resolved = lookupDonorSound(type, donor, original);
        if (resolved == null) {
            resolved = randomEntitySound(original, donor);
        }
        SoundEvent result = resolved == null ? original : resolved;
        if (SOUND_LOGGED.add(type)) {
            ItemChaos.LOGGER.info("EntityChaos sound type={} original={} mapped={}",
                    type, BuiltInRegistries.SOUND_EVENT.getKey(original), BuiltInRegistries.SOUND_EVENT.getKey(result));
        }
        SOUND_CACHE.put(cacheKey, result);
        return result;
    }

    private static SoundEvent lookupDonorSound(EntityType<?> type, EntityType<?> donor, SoundEvent original) {
        ResourceLocation soundId = BuiltInRegistries.SOUND_EVENT.getKey(original);
        ResourceLocation typeId = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        ResourceLocation donorId = BuiltInRegistries.ENTITY_TYPE.getKey(donor);
        if (soundId == null || typeId == null || donorId == null) {
            return null;
        }
        String prefix = "entity." + typeId.getPath() + ".";
        if (!soundId.getPath().startsWith(prefix)) {
            return null;
        }
        String suffix = soundId.getPath().substring(prefix.length());
        if (suffix.isEmpty()) {
            return null;
        }
        ResourceLocation candidate = ResourceLocation.fromNamespaceAndPath(
                donorId.getNamespace(), "entity." + donorId.getPath() + "." + suffix);
        return BuiltInRegistries.SOUND_EVENT.get(candidate);
    }

    private static SoundEvent randomEntitySound(SoundEvent original, EntityType<?> donor) {
        List<SoundEvent> pool = soundPool();
        if (pool.isEmpty()) {
            return null;
        }
        int index = Math.floorMod((int) (mix(ItemChaosConfig.get().seed, original.hashCode() * 31 + donor.hashCode()) >>> 32),
                pool.size());
        return pool.get(index);
    }

    /** Deterministic index for this entity type in an arbitrary pool (used by structure donors). */
    public static int indexFor(EntityType<?> type, int size) {
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        int hash = key != null ? key.hashCode() : type.hashCode();
        return Math.floorMod((int) (mix(ItemChaosConfig.get().seed, hash) >>> 32), Math.max(1, size));
    }

    public static int donorCount() {
        return donorPool().size();
    }

    public static int soundCount() {
        return soundPool().size();
    }

    public static String modelInfo(EntityType<?> type) {
        if (type == null) {
            return "none";
        }
        if (!ItemChaosConfig.get().entityModels()) {
            return "off (entity models disabled)";
        }
        EntityType<?> donor = donorType(type);
        return donor == null ? "off" : String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(donor));
    }

    public static String soundInfo(EntityType<?> type) {
        if (type == null) {
            return "none";
        }
        if (!ItemChaosConfig.get().entitySounds()) {
            return "off (entity sounds disabled)";
        }
        ResourceLocation typeId = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if (typeId == null) {
            return "off";
        }
        List<String> parts = new ArrayList<>();
        for (String suffix : List.of("ambient", "hurt", "death", "step")) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                    typeId.getNamespace(), "entity." + typeId.getPath() + "." + suffix);
            SoundEvent original = BuiltInRegistries.SOUND_EVENT.get(id);
            if (original != null) {
                parts.add(id + " -> " + BuiltInRegistries.SOUND_EVENT.getKey(soundFor(type, original)));
            }
            if (parts.size() >= 3) {
                break;
            }
        }
        return parts.isEmpty() ? "no vanilla entity sounds" : String.join("; ", parts);
    }

    public static void invalidate() {
        MODEL_DONORS.clear();
        SOUND_DONORS.clear();
        SOUND_CACHE.clear();
    }

    private static EntityType<?> pickDonor(EntityType<?> type, Map<EntityType<?>, EntityType<?>> cache) {
        List<EntityType<?>> pool = donorPool();
        if (pool.isEmpty()) {
            return null;
        }
        EntityType<?> cached = cache.get(type);
        if (cached != null && pool.contains(cached)) {
            return cached;
        }
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        int hash = key == null ? type.hashCode() : key.hashCode();
        EntityType<?> donor = pool.get(Math.floorMod((int) (mix(ItemChaosConfig.get().seed, hash) >>> 32), pool.size()));
        if (donor == type && pool.size() > 1) {
            donor = pool.get((pool.indexOf(donor) + 1) % pool.size());
        }
        cache.put(type, donor);
        return donor;
    }

    private static List<EntityType<?>> donorPool() {
        if (donorPool == null) {
            List<EntityType<?>> pool = new ArrayList<>();
            for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
                if (isDonor(type)) {
                    pool.add(type);
                }
            }
            donorPool = pool;
        }
        return donorPool;
    }

    private static List<SoundEvent> soundPool() {
        if (soundPool == null) {
            List<SoundEvent> pool = new ArrayList<>();
            for (SoundEvent sound : BuiltInRegistries.SOUND_EVENT) {
                ResourceLocation id = BuiltInRegistries.SOUND_EVENT.getKey(sound);
                if (id != null && id.getPath().startsWith("entity.")) {
                    pool.add(sound);
                }
            }
            soundPool = pool;
        }
        return soundPool;
    }

    private static long mix(long seed, int value) {
        long z = seed + 0x9E3779B97F4A7C15L * (value + 1L);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
