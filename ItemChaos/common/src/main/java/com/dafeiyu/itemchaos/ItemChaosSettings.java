package com.dafeiyu.itemchaos;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** Immutable snapshot of the user configuration. Replaced as a whole on change. */
public final class ItemChaosSettings {
    public static final long DEFAULT_SEED = 20241212L;
    public static final int DEFAULT_RESHUFFLE_SECONDS = 180;
    public static final int MAX_RESHUFFLE_SECONDS = 86_400;

    public final boolean enabled;
    public final boolean randomizeModels;
    public final boolean randomizeSounds;
    public final boolean randomizeEntityModels;
    public final boolean randomizeEntitySounds;
    public final boolean randomizeBlocks;
    public final boolean randomizeParticles;
    /** When true every particle is drawn with a random item's texture instead of a particle type. */
    public final boolean particleItemTextures;
    /** When false the mod always starts disabled; enabling it lasts for the session. */
    public final boolean startupRandomization;
    /** 0 disables the periodic reshuffle. */
    public final int autoReshuffleSeconds;
    public final long seed;
    private final Set<String> disabledCategories;
    private final Set<String> disabledBlockCategories;
    private final int mushroomEats;
    private final String lastEater;

    public ItemChaosSettings(boolean enabled, boolean randomizeModels, boolean randomizeSounds,
            boolean randomizeEntityModels, boolean randomizeEntitySounds, boolean randomizeBlocks,
            boolean randomizeParticles, boolean particleItemTextures, boolean startupRandomization,
            int autoReshuffleSeconds, long seed, Collection<String> disabledCategories,
            Collection<String> disabledBlockCategories, int mushroomEats, String lastEater) {
        this.enabled = enabled;
        this.randomizeModels = randomizeModels;
        this.randomizeSounds = randomizeSounds;
        this.randomizeEntityModels = randomizeEntityModels;
        this.randomizeEntitySounds = randomizeEntitySounds;
        this.randomizeBlocks = randomizeBlocks;
        this.randomizeParticles = randomizeParticles;
        this.particleItemTextures = particleItemTextures;
        this.startupRandomization = startupRandomization;
        this.autoReshuffleSeconds = Math.max(0, Math.min(MAX_RESHUFFLE_SECONDS, autoReshuffleSeconds));
        this.seed = seed;
        this.disabledCategories = Collections.unmodifiableSet(new LinkedHashSet<>(disabledCategories));
        this.disabledBlockCategories = Collections.unmodifiableSet(new LinkedHashSet<>(disabledBlockCategories));
        this.mushroomEats = Math.max(0, mushroomEats);
        this.lastEater = lastEater == null ? "" : lastEater;
    }

    public static ItemChaosSettings defaults() {
        return new ItemChaosSettings(true, true, true, true, true, true, true, false, true,
                DEFAULT_RESHUFFLE_SECONDS, DEFAULT_SEED, Set.of(), Set.of(), 0, "");
    }

    public boolean categoryEnabled(ItemCategory category) {
        return !this.disabledCategories.contains(category.id());
    }

    /** True when both the master switch and the category switch allow this category. */
    public boolean allows(ItemCategory category) {
        return categoryEnabled(category);
    }

    /** Effective switch for item models. */
    /** True when at least one visual/audio feature is active. */
    public boolean anyFeatureOn() {
        return enabled || itemModels() || itemSounds() || entityModels() || entitySounds()
                || blockModels() || particles();
    }

    public boolean itemModels() {
        return this.randomizeModels;
    }

    /** Effective switch for item sounds. */
    public boolean itemSounds() {
        return this.randomizeSounds;
    }

    /** Effective switch for entity models. */
    public boolean entityModels() {
        return this.randomizeEntityModels;
    }

    /** Effective switch for entity sounds. */
    public boolean entitySounds() {
        return this.randomizeEntitySounds;
    }

    /** Effective switch for world block models. */
    public boolean blockModels() {
        return this.randomizeBlocks;
    }

    /** Effective switch for particle effects. */
    public boolean particles() {
        return this.randomizeParticles;
    }

    /** True when particles should borrow random item (or block) textures. */
    public boolean particleItemTextures() {
        return particles() && this.particleItemTextures;
    }

    public Set<String> disabledCategories() {
        return this.disabledCategories;
    }

    public ItemChaosSettings withEnabled(boolean value) {
        return new ItemChaosSettings(value, this.randomizeModels, this.randomizeSounds,
                this.randomizeEntityModels, this.randomizeEntitySounds, this.randomizeBlocks,
                this.randomizeParticles, this.particleItemTextures, this.startupRandomization,
                this.autoReshuffleSeconds, this.seed, this.disabledCategories, this.disabledBlockCategories, this.mushroomEats, this.lastEater);
    }

    public ItemChaosSettings withModels(boolean value) {
        return new ItemChaosSettings(this.enabled, value, this.randomizeSounds,
                this.randomizeEntityModels, this.randomizeEntitySounds, this.randomizeBlocks,
                this.randomizeParticles, this.particleItemTextures, this.startupRandomization,
                this.autoReshuffleSeconds, this.seed, this.disabledCategories, this.disabledBlockCategories, this.mushroomEats, this.lastEater);
    }

    public ItemChaosSettings withSounds(boolean value) {
        return new ItemChaosSettings(this.enabled, this.randomizeModels, value,
                this.randomizeEntityModels, this.randomizeEntitySounds, this.randomizeBlocks,
                this.randomizeParticles, this.particleItemTextures, this.startupRandomization,
                this.autoReshuffleSeconds, this.seed, this.disabledCategories, this.disabledBlockCategories, this.mushroomEats, this.lastEater);
    }

    public ItemChaosSettings withEntityModels(boolean value) {
        return new ItemChaosSettings(this.enabled, this.randomizeModels, this.randomizeSounds,
                value, this.randomizeEntitySounds, this.randomizeBlocks,
                this.randomizeParticles, this.particleItemTextures, this.startupRandomization,
                this.autoReshuffleSeconds, this.seed, this.disabledCategories, this.disabledBlockCategories, this.mushroomEats, this.lastEater);
    }

    public ItemChaosSettings withEntitySounds(boolean value) {
        return new ItemChaosSettings(this.enabled, this.randomizeModels, this.randomizeSounds,
                this.randomizeEntityModels, value, this.randomizeBlocks,
                this.randomizeParticles, this.particleItemTextures, this.startupRandomization,
                this.autoReshuffleSeconds, this.seed, this.disabledCategories, this.disabledBlockCategories, this.mushroomEats, this.lastEater);
    }

    public ItemChaosSettings withBlocks(boolean value) {
        return new ItemChaosSettings(this.enabled, this.randomizeModels, this.randomizeSounds,
                this.randomizeEntityModels, this.randomizeEntitySounds, value,
                this.randomizeParticles, this.particleItemTextures, this.startupRandomization,
                this.autoReshuffleSeconds, this.seed, this.disabledCategories, this.disabledBlockCategories, this.mushroomEats, this.lastEater);
    }

    public ItemChaosSettings withParticles(boolean value) {
        return new ItemChaosSettings(this.enabled, this.randomizeModels, this.randomizeSounds,
                this.randomizeEntityModels, this.randomizeEntitySounds, this.randomizeBlocks,
                value, this.particleItemTextures, this.startupRandomization,
                this.autoReshuffleSeconds, this.seed, this.disabledCategories, this.disabledBlockCategories, this.mushroomEats, this.lastEater);
    }

    public ItemChaosSettings withParticleItemTextures(boolean value) {
        return new ItemChaosSettings(this.enabled, this.randomizeModels, this.randomizeSounds,
                this.randomizeEntityModels, this.randomizeEntitySounds, this.randomizeBlocks,
                this.randomizeParticles, value, this.startupRandomization,
                this.autoReshuffleSeconds, this.seed, this.disabledCategories, this.disabledBlockCategories, this.mushroomEats, this.lastEater);
    }

    public ItemChaosSettings withStartupRandomization(boolean value) {
        return new ItemChaosSettings(this.enabled, this.randomizeModels, this.randomizeSounds,
                this.randomizeEntityModels, this.randomizeEntitySounds, this.randomizeBlocks,
                this.randomizeParticles, this.particleItemTextures, value,
                this.autoReshuffleSeconds, this.seed, this.disabledCategories, this.disabledBlockCategories, this.mushroomEats, this.lastEater);
    }

    public ItemChaosSettings withAutoReshuffleSeconds(int value) {
        return new ItemChaosSettings(this.enabled, this.randomizeModels, this.randomizeSounds,
                this.randomizeEntityModels, this.randomizeEntitySounds, this.randomizeBlocks,
                this.randomizeParticles, this.particleItemTextures, this.startupRandomization,
                value, this.seed, this.disabledCategories, this.disabledBlockCategories, this.mushroomEats, this.lastEater);
    }

    public ItemChaosSettings withSeed(long value) {
        return new ItemChaosSettings(this.enabled, this.randomizeModels, this.randomizeSounds,
                this.randomizeEntityModels, this.randomizeEntitySounds, this.randomizeBlocks,
                this.randomizeParticles, this.particleItemTextures, this.startupRandomization,
                this.autoReshuffleSeconds, value, this.disabledCategories, this.disabledBlockCategories, this.mushroomEats, this.lastEater);
    }

    public ItemChaosSettings withCategory(ItemCategory category, boolean enabled) {
        Set<String> disabled = new LinkedHashSet<>(this.disabledCategories);
        if (enabled) {
            disabled.remove(category.id());
        } else {
            disabled.add(category.id());
        }
        return new ItemChaosSettings(this.enabled, this.randomizeModels, this.randomizeSounds,
                this.randomizeEntityModels, this.randomizeEntitySounds, this.randomizeBlocks,
                this.randomizeParticles, this.particleItemTextures, this.startupRandomization,
                this.autoReshuffleSeconds, this.seed, disabled, this.disabledBlockCategories, this.mushroomEats, this.lastEater);
    }

    public boolean blockCategoryEnabled(BlockCategory category) {
        return !this.disabledBlockCategories.contains(category.id());
    }

    /** True when block randomization and this block category are both allowed. */
    public boolean allowsBlockCategory(BlockCategory category) {
        return this.randomizeBlocks && blockCategoryEnabled(category);
    }

    public Set<String> disabledBlockCategories() {
        return this.disabledBlockCategories;
    }

    public int mushroomEats() {
        return this.mushroomEats;
    }

    public ItemChaosSettings withMushroomEats(int value) {
        return new ItemChaosSettings(this.enabled, this.randomizeModels, this.randomizeSounds,
                this.randomizeEntityModels, this.randomizeEntitySounds, this.randomizeBlocks,
                this.randomizeParticles, this.particleItemTextures, this.startupRandomization,
                this.autoReshuffleSeconds, this.seed, this.disabledCategories, this.disabledBlockCategories,
                Math.max(0, value), this.lastEater);
    }

    public String lastEater() {
        return this.lastEater;
    }

    public ItemChaosSettings withLastEater(String value) {
        return new ItemChaosSettings(this.enabled, this.randomizeModels, this.randomizeSounds,
                this.randomizeEntityModels, this.randomizeEntitySounds, this.randomizeBlocks,
                this.randomizeParticles, this.particleItemTextures, this.startupRandomization,
                this.autoReshuffleSeconds, this.seed, this.disabledCategories, this.disabledBlockCategories,
                this.mushroomEats, value == null ? "" : value);
    }

    public ItemChaosSettings withBlockCategory(BlockCategory category, boolean enabled) {
        Set<String> disabled = new LinkedHashSet<>(this.disabledBlockCategories);
        if (enabled) {
            disabled.remove(category.id());
        } else {
            disabled.add(category.id());
        }
        return new ItemChaosSettings(this.enabled, this.randomizeModels, this.randomizeSounds,
                this.randomizeEntityModels, this.randomizeEntitySounds, this.randomizeBlocks,
                this.randomizeParticles, this.particleItemTextures, this.startupRandomization,
                this.autoReshuffleSeconds, this.seed, this.disabledCategories, disabled, this.mushroomEats, this.lastEater);
    }
}
