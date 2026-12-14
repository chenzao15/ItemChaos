package com.dafeiyu.itemchaos;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Maps each block to a coarse {@link BlockCategory}.
 *
 * <p>Vanilla tags are used where they exist (leaves, saplings, flowers, crops,
 * logs). Everything else is classified by registry name so datapack/modded
 * blocks get a stable, predictable group. Unknown blocks fall back to
 * {@link BlockCategory#MISC}.</p>
 */
public final class BlockClassifier {
    private static final Map<Block, BlockCategory> CACHE = new IdentityHashMap<>();

    private static final Set<String> NATURAL = Set.of(
            "stone", "granite", "diorite", "andesite", "deepslate", "tuff", "calcite", "dripstone_block",
            "dirt", "coarse_dirt", "rooted_dirt", "grass_block", "podzol", "mycelium", "crimson_nylium",
            "warped_nylium", "sand", "red_sand", "gravel", "clay", "mud", "packed_mud", "moss_block",
            "snow", "snow_block", "ice", "packed_ice", "blue_ice", "netherrack", "soul_sand", "soul_soil",
            "basalt", "smooth_basalt", "blackstone", "gilded_blackstone", "end_stone", "obsidian",
            "magma_block", "sculk", "sculk_catalyst", "sculk_vein", "sculk_shrieker");

    private static final Set<String> ORE_STORAGE = Set.of(
            "coal_block", "iron_block", "copper_block", "gold_block", "redstone_block", "lapis_block",
            "diamond_block", "emerald_block", "netherite_block", "ancient_debris");

    private BlockClassifier() {
    }

    public static synchronized BlockCategory categoryOf(BlockState state) {
        return CACHE.computeIfAbsent(state.getBlock(), block -> classify(block.defaultBlockState()));
    }

    public static synchronized void invalidate() {
        CACHE.clear();
    }

    private static BlockCategory classify(BlockState state) {
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();

        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.SAPLINGS) || state.is(BlockTags.FLOWERS)
                || state.is(BlockTags.CROPS)) {
            return BlockCategory.PLANTS;
        }
        if (path.contains("_ore") || path.startsWith("raw_") || ORE_STORAGE.contains(path)) {
            return BlockCategory.ORES;
        }
        if (state.is(BlockTags.LOGS) || NATURAL.contains(path)
                || path.endsWith("_wood") || path.endsWith("_log") || path.endsWith("_stem")
                || path.endsWith("_hyphae")) {
            return BlockCategory.NATURAL;
        }
        if (matches(path, "vine", "mushroom", "cactus", "bamboo", "sugar_cane", "kelp", "seagrass",
                "lily_pad", "fern", "grass", "moss_carpet", "azalea", "dripleaf", "lichen", "wart",
                "coral", "roots", "sprouts", "petals", "bush", "chorus", "flower")) {
            return BlockCategory.PLANTS;
        }
        if (matches(path, "torch", "lantern", "glowstone", "shroomlight", "froglight", "candle",
                "redstone_lamp", "jack_o_lantern", "campfire", "beacon")) {
            return BlockCategory.LIGHT;
        }
        if (matches(path, "crafting_table", "furnace", "smoker", "anvil", "enchanting_table", "bookshelf",
                "hopper", "dispenser", "dropper", "observer", "piston", "rail", "door", "trapdoor",
                "fence", "ladder", "scaffolding", "bell", "cauldron", "composter", "stonecutter",
                "cartography", "fletching", "smithing", "loom", "grindstone", "brewing", "note_block",
                "jukebox", "target", "lever", "button", "pressure_plate", "tripwire", "daylight_detector",
                "repeater", "comparator", "tnt", "spawner", "vault", "beehive", "bee_nest", "lectern",
                "trial_spawner")) {
            return BlockCategory.FUNCTIONAL;
        }
        if (matches(path, "banner", "carpet", "flower_pot", "sign", "skull", "head", "painting", "candle_cake")) {
            return BlockCategory.DECORATION;
        }
        if (matches(path, "planks", "brick", "wool", "concrete", "terracotta", "glass", "copper", "quartz",
                "prismarine", "purpur", "sandstone", "cobblestone", "crying_obsidian", "amethyst",
                "bed", "cake", "chain", "iron_bars", "bars", "slab", "stairs", "wall")) {
            return BlockCategory.BUILDING;
        }
        return BlockCategory.MISC;
    }

    private static boolean matches(String path, String... needles) {
        for (String needle : needles) {
            if (path.contains(needle)) {
                return true;
            }
        }
        return false;
    }
}
