package com.dafeiyu.itemchaos;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import com.dafeiyu.itemchaos.client.StructureEntityRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Loader independent command handling. Both the Fabric and the NeoForge client
 * command trees funnel into these methods, so the two loaders always behave
 * identically.
 */
public final class ItemChaosCommandLogic {
    private ItemChaosCommandLogic() {
    }

    public static List<String> status() {
        ItemChaosSettings settings = ItemChaosConfig.get();
        Map<ItemCategory, Integer> counts = new EnumMap<>(ItemCategory.class);
        for (ItemCategory category : ItemCategory.values()) {
            counts.put(category, 0);
        }
        int total = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) {
                continue;
            }
            counts.merge(ItemClassifier.categoryOf(item), 1, Integer::sum);
            total++;
        }

        int remaining = ItemChaosTicker.secondsRemaining();
        List<String> lines = new ArrayList<>();
        lines.add("ItemChaos " + ItemChaos.VERSION + "  (client-side, seed " + settings.seed + ")");
        lines.add("  all=" + onOff(settings.enabled)
                + "  item models=" + onOff(settings.randomizeModels)
                + "  item sounds=" + onOff(settings.randomizeSounds));
        lines.add("  entity models=" + onOff(settings.entityModels())
                + "  entity sounds=" + onOff(settings.entitySounds())
                + "  block models=" + onOff(settings.randomizeBlocks));
        lines.add("  particles=" + onOff(settings.particles())
                + "  particle item textures=" + onOff(settings.particleItemTextures())
                + "  entity structures=" + onOff(ItemChaosConfig.entityStructures()));
        lines.add("  mushroom trigger=" + onOff(ItemChaosConfig.mushroomEnabled()));
        lines.add("  auto reshuffle=" + (settings.autoReshuffleSeconds <= 0 ? "OFF"
                : (settings.autoReshuffleSeconds + "s, next in " + remaining + "s"))
                + "  startup=" + onOff(settings.startupRandomization));
        lines.add("Categories:");
        for (ItemCategory category : ItemCategory.values()) {
            lines.add(String.format(Locale.ROOT, "  %-11s %-4s %-8s %d items",
                    category.id(), onOff(settings.categoryEnabled(category)),
                    category.displayName(), counts.get(category)));
        }
        lines.add("Block categories off: " + (settings.disabledBlockCategories().isEmpty() ? "none"
                : String.join(", ", settings.disabledBlockCategories())));
        lines.add(MushroomLogic.describeProgress(settings));
        lines.add("Warning: block look-alikes keep their class: opaque solid blocks swap with opaque solid, translucent/non-solid blocks swap with translucent/non-solid; signs are never replaced.");
        lines.add("Donors: " + ItemChaosState.donorCount() + " item models, "
                + ItemChaosState.soundCount() + " item sounds, "
                + EntityChaosState.donorCount() + " entity types, "
                + EntityChaosState.soundCount() + " entity sounds, "
                + BlockChaosState.donorCount() + " block models, "
                + ParticleChaosState.donorCount() + " particle types  (registry: " + total + " items)");
        lines.add("Structure templates: " + StructureEntityRenderer.count() + " small structures");
        lines.add("Config: " + (ItemChaosConfig.file() == null ? "not initialised" : ItemChaosConfig.file()));
        return lines;
    }

    public static List<String> help() {
        return List.of(
                "/itemchaos status",
                "/itemchaos models [on|off]",
                "/itemchaos sounds [on|off]",
                "/itemchaos entitymodels [on|off]",
                "/itemchaos entitysounds [on|off]",
                "/itemchaos entities [on|off]",
                "/itemchaos blocks [on|off]",
                "/itemchaos particles [on|off]",
                "/itemchaos particleitems [on|off]   (particles borrow random item textures)",
                "/itemchaos structures [on|off]   (entities drawn as small moving structures)",
                "/itemchaos mushroom [on|off]   (eat red mushrooms to unlock features; off = plantable vanilla)",
                "/itemchaos startup [on|off]",
                "/itemchaos auto [seconds]",
                "/itemchaos all [on|off]",
                "/itemchaos category <id> [on|off]   (item categories)",
                "/itemchaos blockcategory <id> [on|off]   (block categories: building, natural, ores, plants, functional, light, decoration, misc)",
                "/itemchaos reshuffle [seed]",
                "/itemchaos inspect   (held item, entity and block under the crosshair)",
                "Eat a red mushroom: unlocks one random switch, then shortens the auto reshuffle interval",
                "Categories: " + String.join(", ", ItemCategory.ids()));
    }

    public static List<String> setFeature(String feature, Boolean value) {
        ItemChaosSettings settings = ItemChaosConfig.get();
        String name = feature.toLowerCase(Locale.ROOT);
        ItemChaosSettings next;
        String label;
        switch (name) {
            case "models" -> {
                boolean enabled = value != null ? value : !settings.randomizeModels;
                next = settings.withModels(enabled);
                label = "Item model randomization " + onOff(enabled);
            }
            case "sounds" -> {
                boolean enabled = value != null ? value : !settings.randomizeSounds;
                next = settings.withSounds(enabled);
                label = "Item sound randomization " + onOff(enabled);
            }
            case "entitymodels" -> {
                boolean enabled = value != null ? value : !settings.randomizeEntityModels;
                next = settings.withEntityModels(enabled);
                label = "Entity model randomization " + onOff(enabled);
            }
            case "entitysounds" -> {
                boolean enabled = value != null ? value : !settings.randomizeEntitySounds;
                next = settings.withEntitySounds(enabled);
                label = "Entity sound randomization " + onOff(enabled);
            }
            case "entities" -> {
                boolean enabled = value != null ? value
                        : !(settings.randomizeEntityModels && settings.randomizeEntitySounds);
                next = settings.withEntityModels(enabled).withEntitySounds(enabled);
                label = "Entity randomization " + onOff(enabled) + " (models + sounds)";
            }
            case "blocks" -> {
                boolean enabled = value != null ? value : !settings.randomizeBlocks;
                next = settings.withBlocks(enabled);
                label = "Block model randomization " + onOff(enabled);
            }
            case "particles" -> {
                boolean enabled = value != null ? value : !settings.randomizeParticles;
                next = settings.withParticles(enabled);
                label = "Particle randomization " + onOff(enabled);
            }
            case "particleitems" -> {
                boolean enabled = value != null ? value : !settings.particleItemTextures;
                next = settings.withParticleItemTextures(enabled);
                label = "Particle item textures " + onOff(enabled);
            }
            case "startup" -> {
                boolean enabled = value != null ? value : !settings.startupRandomization;
                next = settings.withStartupRandomization(enabled);
                label = "Startup randomization " + onOff(enabled)
                        + (enabled ? "" : " (next launch starts disabled)");
            }
            case "mushroom" -> {
                boolean enabled = value != null ? value : !ItemChaosConfig.mushroomEnabled();
                ItemChaosConfig.setMushroomEnabled(enabled);
                return List.of("Mushroom trigger " + onOff(enabled)
                        + (enabled ? " (right-click eats, no planting)" : " (vanilla: plantable, no eating)"));
            }
            case "structures" -> {
                boolean enabled = value != null ? value : !ItemChaosConfig.entityStructures();
                ItemChaosConfig.setEntityStructures(enabled);
                return List.of("Entity structure randomization " + onOff(enabled));
            }
            case "all", "enabled" -> {
                boolean enabled = value != null ? value : !settings.enabled;
                next = settings.withEnabled(enabled).withModels(enabled).withSounds(enabled)
                        .withEntityModels(enabled).withEntitySounds(enabled).withBlocks(enabled)
                        .withParticles(enabled);
                label = "Item Chaos " + onOff(enabled) + " (all features)";
            }
            default -> {
                return List.of("Unknown switch: " + feature
                        + "  (valid: all, models, sounds, entitymodels, entitysounds, entities, blocks, particles, particleitems, structures, startup, mushroom)");
            }
        }
        ItemChaosConfig.set(next);
        if (name.equals("all") || name.equals("enabled")) {
            ItemChaosConfig.setEntityStructures(next.enabled);
        }
        return List.of(label);
    }

    public static List<String> setAuto(Integer seconds) {
        ItemChaosSettings settings = ItemChaosConfig.get();
        if (seconds == null) {
            return List.of("Auto reshuffle: " + (settings.autoReshuffleSeconds <= 0 ? "OFF"
                    : settings.autoReshuffleSeconds + "s (next in " + ItemChaosTicker.secondsRemaining() + "s)"));
        }
        ItemChaosConfig.set(settings.withAutoReshuffleSeconds(seconds));
        return List.of(seconds <= 0 ? "Auto reshuffle OFF"
                : "Auto reshuffle every " + seconds + "s");
    }

    public static List<String> setCategory(String rawId, Boolean value) {
        ItemCategory category = ItemCategory.byId(rawId);
        if (category == null) {
            return List.of("Unknown category: " + rawId + "  (valid: " + String.join(", ", ItemCategory.ids()) + ")");
        }
        ItemChaosSettings settings = ItemChaosConfig.get();
        boolean enabled = value != null ? value : !settings.categoryEnabled(category);
        ItemChaosSettings next = settings.withCategory(category, enabled);
        ItemChaosConfig.set(next);
        return List.of("Category " + category.id() + " (" + category.displayName() + ") -> " + onOff(enabled));
    }

    public static List<String> setBlockCategory(String rawId, Boolean value) {
        BlockCategory category = BlockCategory.byId(rawId);
        if (category == null) {
            List<String> ids = new ArrayList<>();
            for (BlockCategory entry : BlockCategory.values()) {
                ids.add(entry.id());
            }
            return List.of("Unknown block category: " + rawId + "  (valid: " + String.join(", ", ids) + ")");
        }
        ItemChaosSettings settings = ItemChaosConfig.get();
        boolean enabled = value != null ? value : !settings.blockCategoryEnabled(category);
        ItemChaosConfig.set(settings.withBlockCategory(category, enabled));
        return List.of("Block category " + category.id() + " (" + category.displayName() + ") -> " + onOff(enabled));
    }

    public static List<String> entityInfo(String rawId) {
        String idText = rawId.contains(":") ? rawId : "minecraft:" + rawId;
        ResourceLocation id = ResourceLocation.tryParse(idText);
        if (id == null) {
            return List.of("Invalid entity id: " + rawId);
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
        if (type == null) {
            return List.of("Unknown entity: " + id);
        }
        return List.of(
                "Entity: " + id,
                "  model -> " + EntityChaosState.modelInfo(type),
                "  sound -> " + EntityChaosState.soundInfo(type),
                "  structure -> " + StructureEntityRenderer.info(type));
    }

    public static List<String> reshuffle(Long seed) {
        long nextSeed = seed != null ? seed : ThreadLocalRandom.current().nextLong();
        ItemChaosConfig.set(ItemChaosConfig.get().withSeed(nextSeed));
        return List.of("Reshuffled Item Chaos with seed " + nextSeed);
    }

    public static List<String> inspect(ItemStack stack) {
        List<String> lines = new ArrayList<>();
        boolean hasItem = stack != null && !stack.isEmpty();
        Entity target = Minecraft.getInstance().crosshairPickEntity;
        HitResult hit = Minecraft.getInstance().hitResult;
        BlockPos blockPos = hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                ? blockHit.getBlockPos() : null;
        if (!hasItem && target == null && blockPos == null) {
            return List.of("Hold an item or aim at an entity or block, then run /itemchaos inspect");
        }
        if (hasItem) {
            Item item = stack.getItem();
            ItemCategory category = ItemClassifier.categoryOf(item);
            ItemChaosSettings settings = ItemChaosConfig.get();
            lines.add("Held: " + BuiltInRegistries.ITEM.getKey(item) + "  [" + category.id() + "]  category="
                    + onOff(settings.categoryEnabled(category)));
            lines.add("  model -> " + ItemChaosState.modelInfo(item));
            lines.add("  sound -> " + ItemChaosState.soundInfo(item));
        }
        if (target != null) {
            EntityType<?> type = target.getType();
            lines.add("Entity: " + BuiltInRegistries.ENTITY_TYPE.getKey(type));
            lines.add("  model -> " + EntityChaosState.modelInfo(type));
            lines.add("  sound -> " + EntityChaosState.soundInfo(type));
            lines.add("  structure -> " + StructureEntityRenderer.info(type));
        }
        if (blockPos != null && Minecraft.getInstance().level != null) {
            BlockState state = Minecraft.getInstance().level.getBlockState(blockPos);
            lines.add("Block: " + BuiltInRegistries.BLOCK.getKey(state.getBlock()) + "  ["
                    + BlockClassifier.categoryOf(state).id() + "]  at " + blockPos.toShortString());
            lines.add("  model -> " + BlockChaosState.info(state));
        }
        return lines;
    }

    private static String onOff(boolean enabled) {
        return enabled ? "ON" : "OFF";
    }
}
