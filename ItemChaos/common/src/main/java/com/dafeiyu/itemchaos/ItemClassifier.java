package com.dafeiyu.itemchaos;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.AnimalArmorItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CompassItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.InstrumentItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LeadItem;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.item.NameTagItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.SpyglassItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;

/**
 * Maps every item to exactly one {@link ItemCategory}. Classification is cached
 * per item because it is queried on the render thread for every visible stack.
 */
public final class ItemClassifier {
    private static final Map<Item, ItemCategory> CACHE = new IdentityHashMap<>();

    private static final Set<String> MATERIAL_NAMES = Set.of(
            "stick", "string", "feather", "leather", "paper", "book", "clay_ball",
            "brick", "nether_brick", "flint", "charcoal", "coal", "diamond", "emerald",
            "quartz", "amethyst_shard", "redstone", "gunpowder", "glowstone_dust",
            "blaze_rod", "blaze_powder", "slime_ball", "sugar", "wheat", "bone",
            "bone_meal", "ink_sac", "glow_ink_sac", "nautilus_shell", "heart_of_the_sea",
            "echo_shard", "disc_fragment_5", "honeycomb", "netherite_scrap"
    );

    private ItemClassifier() {
    }

    public static ItemCategory categoryOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return ItemCategory.MISC;
        }
        return categoryOf(stack.getItem());
    }

    public static ItemCategory categoryOf(Item item) {
        if (item == null || item == Items.AIR) {
            return ItemCategory.MISC;
        }
        ItemCategory cached = CACHE.get(item);
        if (cached != null) {
            return cached;
        }
        ItemCategory computed = compute(item);
        CACHE.put(item, computed);
        return computed;
    }

    private static ItemCategory compute(Item item) {
        if (item instanceof SpawnEggItem) {
            return ItemCategory.SPAWN_EGGS;
        }
        if (item instanceof PotionItem) {
            return ItemCategory.POTIONS;
        }
        if (item instanceof ArmorItem || item instanceof ElytraItem) {
            return ItemCategory.ARMOR;
        }
        if (item instanceof SwordItem
                || item instanceof BowItem
                || item instanceof CrossbowItem
                || item instanceof TridentItem
                || item instanceof MaceItem
                || item instanceof ShieldItem
                || item instanceof ArrowItem) {
            return ItemCategory.WEAPONS;
        }
        if (item instanceof DiggerItem
                || item instanceof ShearsItem
                || item instanceof FishingRodItem
                || item instanceof FlintAndSteelItem
                || item instanceof CompassItem
                || item == Items.CLOCK
                || item instanceof BrushItem
                || item instanceof LeadItem
                || item instanceof NameTagItem
                || item instanceof SpyglassItem
                || item instanceof InstrumentItem) {
            return ItemCategory.TOOLS;
        }
        // SolidBucketItem is a BlockItem and MilkBucketItem is a plain Item, so the
        // bucket check has to run before the block/food checks.
        if (item instanceof BucketItem || item instanceof SolidBucketItem || item instanceof MilkBucketItem) {
            return ItemCategory.BUCKETS;
        }
        // Food before blocks: potatoes/carrots are plantable block items but still food.
        if (item.getDefaultInstance().has(DataComponents.FOOD)) {
            return ItemCategory.FOOD;
        }
        if (item instanceof BlockItem) {
            return ItemCategory.BLOCKS;
        }
        if (isMaterial(item)) {
            return ItemCategory.MATERIALS;
        }
        return ItemCategory.MISC;
    }

    private static boolean isMaterial(Item item) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
        if (key == null) {
            return false;
        }
        String path = key.getPath();
        if (MATERIAL_NAMES.contains(path)) {
            return true;
        }
        return path.endsWith("_ingot")
                || path.endsWith("_nugget")
                || path.endsWith("_dust")
                || path.endsWith("_gem")
                || path.endsWith("_shard")
                || path.endsWith("_scrap")
                || path.endsWith("_dye")
                || path.endsWith("_template")
                || path.endsWith("_pattern")
                || path.startsWith("raw_")
                || path.startsWith("disc_fragment");
    }

    /** Only used by tests and status output. */
    public static void clearCache() {
        CACHE.clear();
    }

    /** Total number of registered items, handy for status output. */
    public static int totalItems() {
        int count = 0;
        for (Item ignored : BuiltInRegistries.ITEM) {
            count++;
        }
        return count;
    }
}
