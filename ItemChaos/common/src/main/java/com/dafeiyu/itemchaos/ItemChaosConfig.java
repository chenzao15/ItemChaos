package com.dafeiyu.itemchaos;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import com.dafeiyu.itemchaos.client.EntityChaosRenderer;
import com.dafeiyu.itemchaos.client.StructureEntityRenderer;
import com.dafeiyu.itemchaos.client.PlayerSoundChaos;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/**
 * Reads/writes {@code config/itemchaos.json}. The effective settings object is
 * immutable and swapped atomically so the render thread never sees a half-updated
 * configuration.
 */
public final class ItemChaosConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static volatile ItemChaosSettings settings = ItemChaosSettings.defaults();
    private static volatile boolean entityStructures = true;
    private static volatile boolean mushroomEnabled = true;
    private static volatile Runnable changeListener = () -> {};
    private static Path file;

    private ItemChaosConfig() {
    }

    public static ItemChaosSettings get() {
        return settings;
    }

    /** Entities drawn as small moving structures instead of their own model. */
    public static boolean entityStructures() {
        return entityStructures;
    }

    public static boolean mushroomEnabled() {
        return mushroomEnabled;
    }

    public static void setMushroomEnabled(boolean value) {
        mushroomEnabled = value;
        save();
    }

    /** True when every visual switch is currently enabled. */
    public static boolean allFeaturesOn() {
        ItemChaosSettings s = settings;
        return s.itemModels() && s.itemSounds() && s.entityModels() && s.entitySounds()
                && s.blockModels() && s.particles() && entityStructures;
    }

    /** One click for the menu master button: turn every visual switch on or off. */
    public static void setAllFeatures(boolean enabled) {
        update(s -> s.withEnabled(enabled).withModels(enabled).withSounds(enabled)
                .withEntityModels(enabled).withEntitySounds(enabled).withBlocks(enabled)
                .withParticles(enabled));
        setEntityStructures(enabled);
    }
    public static void setEntityStructures(boolean value) {
        entityStructures = value;
        save();
        EntityChaosRenderer.invalidate();
        changeListener.run();
    }

    public static Path file() {
        return file;
    }

    public static void init(Path configDir) {
        if (configDir == null) {
            return;
        }
        file = configDir.resolve(ItemChaos.MOD_ID + ".json");
        load();
        applyStartupMode();
    }

    /**
     * When the user disabled the startup randomization the mod still loads its
     * settings, but starts this session switched off. Enabling it in game lasts
     * until the next launch and is written to the config as an explicit choice.
     */
    public static void applyStartupMode() {
        ItemChaosSettings current = settings;
        if (!current.startupRandomization && current.enabled) {
            settings = current.withEnabled(false).withModels(false).withSounds(false)
                    .withEntityModels(false).withEntitySounds(false).withBlocks(false).withParticles(false);
            entityStructures = false;
            ItemChaos.LOGGER.info("Item Chaos starts disabled (startupRandomization=false)");
        }
    }

    private static void load() {
        if (file == null) {
            return;
        }
        if (!Files.isRegularFile(file)) {
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Data data = GSON.fromJson(reader, Data.class);
            if (data == null) {
                data = new Data();
            }
            settings = data.toSettings();
            entityStructures = data.randomizeEntityStructures;
            mushroomEnabled = data.mushroomEnabled;
            // Rewrite once so missing fields and bad category names are normalized.
            save();
        } catch (Exception exception) {
            ItemChaos.LOGGER.warn("Could not read {}; keeping default Item Chaos settings", file, exception);
        }
    }

    public static ItemChaosSettings update(UnaryOperator<ItemChaosSettings> operation) {
        return set(operation.apply(settings));
    }

    public static ItemChaosSettings set(ItemChaosSettings next) {
        settings = next;
        save();
        Runnable apply = () -> {
            ItemChaosState.invalidate();
            EntityChaosState.invalidate();
            BlockChaosState.invalidate();
            ParticleChaosState.invalidate();
            EntityChaosRenderer.invalidate();
            StructureEntityRenderer.invalidate();
            PlayerSoundChaos.invalidate();
            ItemChaos.refreshRenderers();
        };
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        if (minecraft.isSameThread()) {
            apply.run();
        } else {
            minecraft.execute(apply);
        }
        changeListener.run();
        return next;
    }

    /** Registers the loader hook that broadcasts settings to other players (singleplayer host). */
    public static void setChangeListener(Runnable listener) {
        changeListener = listener == null ? () -> {} : listener;
    }

    /**
     * Replaces this client's settings with the host's broadcast. Keeps the local startup switch,
     * because "start disabled" is a per-client launch preference.
     */
    public static void applySynced(ItemChaosSettings next, boolean structures, boolean mushroom) {
        settings = next;
        entityStructures = structures;
        mushroomEnabled = mushroom;
        save();
        Runnable apply = () -> {
            ItemChaosState.invalidate();
            EntityChaosState.invalidate();
            BlockChaosState.invalidate();
            ParticleChaosState.invalidate();
            EntityChaosRenderer.invalidate();
            StructureEntityRenderer.invalidate();
            PlayerSoundChaos.invalidate();
            ItemChaos.refreshRenderers();
        };
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        if (minecraft.isSameThread()) {
            apply.run();
        } else {
            minecraft.execute(apply);
        }
        ItemChaos.LOGGER.info("Item Chaos applied synced host settings (seed {}, enabled {})", next.seed, next.enabled);
    }

    public static void save() {
        if (file == null) {
            return;
        }
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                Data data = Data.from(settings);
                data.randomizeEntityStructures = entityStructures;
                data.mushroomEnabled = mushroomEnabled;
                GSON.toJson(data, writer);
            }
        } catch (IOException exception) {
            ItemChaos.LOGGER.warn("Could not write {}", file, exception);
        }
    }

    private static final class Data {
        boolean enabled = true;
        boolean randomizeModels = true;
        boolean randomizeSounds = true;
        boolean randomizeEntityModels = true;
        boolean randomizeEntitySounds = true;
        boolean randomizeBlocks = true;
        boolean randomizeEntityStructures = true;
        boolean mushroomEnabled = true;
        boolean randomizeParticles = true;
        boolean particleItemTextures = false;
        boolean startupRandomization = true;
        int autoReshuffleSeconds = ItemChaosSettings.DEFAULT_RESHUFFLE_SECONDS;
        long seed = ItemChaosSettings.DEFAULT_SEED;
        List<String> disabledCategories = new ArrayList<>();
        List<String> disabledBlockCategories = new ArrayList<>();
        int mushroomEats;
        String lastEater;

        ItemChaosSettings toSettings() {
            List<String> valid = new ArrayList<>();
            if (this.disabledCategories != null) {
                for (String raw : this.disabledCategories) {
                    ItemCategory category = ItemCategory.byId(raw);
                    if (category != null && !valid.contains(category.id())) {
                        valid.add(category.id());
                    }
                }
            }
            List<String> validBlocks = new ArrayList<>();
            if (this.disabledBlockCategories != null) {
                for (String raw : this.disabledBlockCategories) {
                    BlockCategory category = BlockCategory.byId(raw);
                    if (category != null && !validBlocks.contains(category.id())) {
                        validBlocks.add(category.id());
                    }
                }
            }
            long effectiveSeed = this.seed == 0L ? ItemChaosSettings.DEFAULT_SEED : this.seed;
            return new ItemChaosSettings(this.enabled, this.randomizeModels, this.randomizeSounds,
                    this.randomizeEntityModels, this.randomizeEntitySounds, this.randomizeBlocks,
                    this.randomizeParticles, this.particleItemTextures,
                    this.startupRandomization, this.autoReshuffleSeconds, effectiveSeed, valid, validBlocks, Math.max(0, this.mushroomEats), this.lastEater == null ? "" : this.lastEater);
        }

        static Data from(ItemChaosSettings settings) {
            Data data = new Data();
            data.enabled = settings.enabled;
            data.randomizeModels = settings.randomizeModels;
            data.randomizeSounds = settings.randomizeSounds;
            data.randomizeEntityModels = settings.randomizeEntityModels;
            data.randomizeEntitySounds = settings.randomizeEntitySounds;
            data.randomizeBlocks = settings.randomizeBlocks;
            data.randomizeParticles = settings.randomizeParticles;
            data.particleItemTextures = settings.particleItemTextures;
            data.startupRandomization = settings.startupRandomization;
            data.autoReshuffleSeconds = settings.autoReshuffleSeconds;
            data.seed = settings.seed;
            data.disabledCategories = new ArrayList<>(settings.disabledCategories());
            data.disabledBlockCategories = new ArrayList<>(settings.disabledBlockCategories());
            data.mushroomEats = settings.mushroomEats();
            data.lastEater = settings.lastEater();
            return data;
        }
    }
}
