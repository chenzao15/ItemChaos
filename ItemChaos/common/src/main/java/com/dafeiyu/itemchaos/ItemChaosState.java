package com.dafeiyu.itemchaos;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemModelShaper;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Stable, seed driven mapping from an item to a donor item / donor sound.
 *
 * <p>Everything here runs on the client thread. The mapping is deliberately
 * independent of the render pass: an iron sword keeps the same "wrong" model
 * for the whole session until the seed changes or the config is edited.</p>
 */
public final class ItemChaosState {
    private static final Map<Item, Item> MODEL_DONORS = new IdentityHashMap<>();
    private static final Map<Item, SoundEvent> SOUND_DONORS = new IdentityHashMap<>();

    private static List<Item> donorPool;
    private static List<SoundEvent> soundPool;

    private ItemChaosState() {
    }

    /** Drops all derived mappings. Called after config edits and resource reloads. */
    public static void invalidate() {
        com.dafeiyu.itemchaos.client.PlayerSoundChaos.invalidate();
        MODEL_DONORS.clear();
        SOUND_DONORS.clear();
        donorPool = null;
        soundPool = null;
    }

    /**
     * Returns the replacement model for the stack, or {@code null} when the stack
     * should keep its vanilla model.
     */
    public static BakedModel randomModel(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        ItemChaosSettings settings = ItemChaosConfig.get();
        if (!settings.randomizeModels) {
            return null;
        }
        Item item = stack.getItem();
        if (item == Items.AIR || !settings.allows(ItemClassifier.categoryOf(item))) {
            return null;
        }

        Item donor = donorFor(item);
        if (donor == null || donor == item) {
            return null;
        }

        ItemModelShaper shaper = shaper();
        if (shaper == null) {
            return null;
        }
        BakedModel model = shaper.getItemModel(donor);
        // A custom-renderer donor would fall through to the *original* stack's
        // block-entity renderer and draw nothing, so fall back to the vanilla model.
        if (model == null || model == shaper.getModelManager().getMissingModel() || model.isCustomRenderer()) {
            return null;
        }
        return model;
    }

    /**
     * Returns a replacement sound for the stack, or the original sound when the
     * stack is not being randomized.
     */
    public static SoundEvent randomSound(ItemStack stack, SoundEvent original) {
        if (stack == null || stack.isEmpty() || original == null) {
            return original;
        }
        ItemChaosSettings settings = ItemChaosConfig.get();
        if (!settings.randomizeSounds) {
            return original;
        }
        Item item = stack.getItem();
        if (item == Items.AIR || !settings.allows(ItemClassifier.categoryOf(item))) {
            return original;
        }
        SoundEvent mapped = SOUND_DONORS.get(item);
        if (mapped == null) {
            mapped = computeSound(item, settings);
            if (mapped != null) {
                SOUND_DONORS.put(item, mapped);
            }
        }
        return mapped != null ? mapped : original;
    }

    private static Item donorFor(Item item) {
        Item cached = MODEL_DONORS.get(item);
        if (cached != null) {
            return cached;
        }
        List<Item> pool = donorPool();
        if (pool.isEmpty()) {
            return null;
        }
        // The donor pool only contains items from enabled categories, so the
        // mapping automatically avoids donors the player switched off.
        int index = Math.floorMod((int) (mix(ItemChaosConfig.get().seed, Item.getId(item)) >>> 32), pool.size());
        Item candidate = pool.get(index);
        if (candidate == item && pool.size() > 1) {
            candidate = pool.get((index + 1) % pool.size());
        }
        MODEL_DONORS.put(item, candidate);
        return candidate;
    }

    private static SoundEvent computeSound(Item item, ItemChaosSettings settings) {
        List<SoundEvent> pool = soundPool();
        if (pool.isEmpty()) {
            return null;
        }
        long seed = mix(settings.seed ^ 0x5DEECE66DL, Item.getId(item));
        int index = Math.floorMod((int) (seed ^ (seed >>> 32)), pool.size());
        return pool.get(index);
    }

    private static List<Item> donorPool() {
        if (donorPool != null) {
            return donorPool;
        }
        ItemModelShaper shaper = shaper();
        if (shaper == null) {
            return List.of();
        }
        ModelManager modelManager = shaper.getModelManager();
        if (modelManager == null) {
            return List.of();
        }
        List<Item> items = new ArrayList<>();
        ItemChaosSettings settings = ItemChaosConfig.get();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) {
                continue;
            }
            if (!settings.allows(ItemClassifier.categoryOf(item))) {
                continue;
            }
            BakedModel model = shaper.getItemModel(item);
            if (model == null || model == modelManager.getMissingModel() || model.isCustomRenderer()) {
                continue;
            }
            items.add(item);
        }
        if (!items.isEmpty()) {
            donorPool = List.copyOf(items);
        }
        return donorPool == null ? List.of() : donorPool;
    }

    private static List<SoundEvent> soundPool() {
        if (soundPool != null) {
            return soundPool;
        }
        List<SoundEvent> sounds = new ArrayList<>();
        for (SoundEvent sound : BuiltInRegistries.SOUND_EVENT) {
            ResourceLocation key = BuiltInRegistries.SOUND_EVENT.getKey(sound);
            if (key == null) {
                continue;
            }
            String path = key.getPath();
            if (path.equals("intentionally_empty")
                    || path.startsWith("music")
                    || path.startsWith("ambient")
                    || path.startsWith("weather")
                    || path.startsWith("ui")) {
                continue;
            }
            sounds.add(sound);
        }
        if (!sounds.isEmpty()) {
            soundPool = List.copyOf(sounds);
        }
        return soundPool == null ? List.of() : soundPool;
    }

    private static ItemModelShaper shaper() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return null;
        }
        ItemRenderer renderer = minecraft.getItemRenderer();
        return renderer == null ? null : renderer.getItemModelShaper();
    }

    /** Human readable donor used for {@code /itemchaos inspect}. */
    public static String modelInfo(Item item) {
        ItemChaosSettings settings = ItemChaosConfig.get();
        if (!settings.randomizeModels) {
            return "off";
        }
        if (!settings.allows(ItemClassifier.categoryOf(item))) {
            return "off (category disabled)";
        }
        Item donor = donorFor(item);
        if (donor == null || donor == item) {
            return "none";
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(donor);
        return key == null ? donor.toString() : key.toString();
    }

    /** Human readable sound donor used for {@code /itemchaos inspect}. */
    public static String soundInfo(Item item) {
        ItemChaosSettings settings = ItemChaosConfig.get();
        if (!settings.randomizeSounds) {
            return "off";
        }
        if (!settings.allows(ItemClassifier.categoryOf(item))) {
            return "off (category disabled)";
        }
        SoundEvent mapped = SOUND_DONORS.get(item);
        if (mapped == null) {
            mapped = computeSound(item, settings);
            if (mapped != null) {
                SOUND_DONORS.put(item, mapped);
            }
        }
        if (mapped == null) {
            return "none";
        }
        ResourceLocation key = BuiltInRegistries.SOUND_EVENT.getKey(mapped);
        return key == null ? mapped.toString() : key.toString();
    }

    public static long mix(long seed, int itemId) {
        long value = seed + 0x9E3779B97F4A7C15L * (itemId + 1L);
        value ^= value >>> 33;
        value *= 0xFF51AFD7ED558CCDL;
        value ^= value >>> 33;
        value *= 0xC4CEB9FE1A85EC53L;
        value ^= value >>> 33;
        return value;
    }

    public static int donorCount() {
        return donorPool().size();
    }

    public static int soundCount() {
        return soundPool().size();
    }
}
