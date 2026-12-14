package com.dafeiyu.itemchaos;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;

/**
 * Red-mushroom trigger: eating one unlocks a random feature switch; once every switch is on,
 * each further mushroom shortens the auto-reshuffle interval (down to 15 seconds).
 */
public final class MushroomLogic {
    /** The randomization switches a mushroom can unlock, in a fixed order. */
    public enum Feature {
        ITEM_MODELS("物品图标"),
        ITEM_SOUNDS("物品音效"),
        ENTITY_MODELS("实体模型"),
        ENTITY_SOUNDS("实体音效"),
        PARTICLES("粒子"),
        STRUCTURES("实体变成结构");

        public final String displayName;

        Feature(String displayName) {
            this.displayName = displayName;
        }
    }

    private MushroomLogic() {
    }

    public static boolean isOn(ItemChaosSettings settings, Feature feature) {
        return switch (feature) {
            case ITEM_MODELS -> settings.itemModels();
            case ITEM_SOUNDS -> settings.itemSounds();
            case ENTITY_MODELS -> settings.entityModels();
            case ENTITY_SOUNDS -> settings.entitySounds();
            case PARTICLES -> settings.particles();
            case STRUCTURES -> ItemChaosConfig.entityStructures();
        };
    }

    public static List<Feature> locked(ItemChaosSettings settings) {
        List<Feature> locked = new ArrayList<>();
        for (Feature feature : Feature.values()) {
            if (!isOn(settings, feature)) {
                locked.add(feature);
            }
        }
        return locked;
    }

    private static ItemChaosSettings enable(ItemChaosSettings settings, Feature feature) {
        return switch (feature) {
            case ITEM_MODELS -> settings.withModels(true);
            case ITEM_SOUNDS -> settings.withSounds(true);
            case ENTITY_MODELS -> settings.withEntityModels(true);
            case ENTITY_SOUNDS -> settings.withEntitySounds(true);
            case PARTICLES -> settings.withParticles(true);
            case STRUCTURES -> {
                ItemChaosConfig.setEntityStructures(true);
                yield settings;
            }
        };
    }

    /** Purely flavour feedback: hallucinations only, no functional hints (use /itemchaos status). */
    private static final String[] HALLUCINATIONS = {
            "你盯着手里的红蘑菇，它好像也在盯着你……世界悄悄换了张脸。",
            "耳边有个声音说：'这一切都是真的。' 你决定相信它。",
            "你看到方块在呼吸，苦力怕在对你微笑，而红蘑菇嚼起来像棉花糖。",
            "你眨了眨眼，眼前的世界换了一套皮肤。",
            "天空裂开一道缝，里面还有一层天空，还有一层，还有一层……",
            "你确定刚才那棵树不在那里，但它对你点了点头。",
            "红蘑菇在舌尖化开，世界开始像旧电视一样闪烁。",
            "视野角落有个小人在招手，你回过头，他不见了。",
            "你听见自己的脚步声从背后传来。",
            "世界重抽了一次。你假装没看见。",
            "你突然分不清哪边是现实，哪边是物品栏。",
            "有只鸡从你眼角走过，但它有三只眼睛。",
    };

    private static void hallucinate(ServerPlayer player) {
        player.displayClientMessage(Component.literal(
                HALLUCINATIONS[player.getRandom().nextInt(HALLUCINATIONS.length)]), false);
    }

    /** Runs on the logical server (singleplayer integrated server or a server that has the mod). */
    public static void eat(ServerPlayer player) {
        ItemChaosSettings settings = ItemChaosConfig.get();
        List<Feature> locked = locked(settings);
        if (!locked.isEmpty()) {
            Feature feature = locked.get(player.getRandom().nextInt(locked.size()));
            ItemChaosConfig.update(current -> enable(current, feature)
                    .withMushroomEats(current.mushroomEats() + 1)
                    .withLastEater(player.getStringUUID()));
        } else {
            int base = settings.autoReshuffleSeconds <= 0 ? 180 : settings.autoReshuffleSeconds;
            int next = Math.max(15, base - 15);
            ItemChaosConfig.update(current -> current
                    .withAutoReshuffleSeconds(next)
                    .withMushroomEats(current.mushroomEats() + 1)
                    .withLastEater(player.getStringUUID()));
        }
        hallucinate(player);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (ItemChaosConfig.get().mushroomEats() > 44) {
            dieOfHallucinations(player);
        }
    }

    /** More than 44 mushrooms: the trip takes a lethal turn. Milk resets the count. */
    private static void dieOfHallucinations(ServerPlayer player) {
        player.stopUsingItem();
        // Our own fake "god buffs" would otherwise soak the killing blow entirely.
        player.removeEffect(MobEffects.DAMAGE_RESISTANCE);
        player.removeEffect(MobEffects.ABSORPTION);
        player.removeEffect(MobEffects.HEALTH_BOOST);
        player.setInvulnerable(false);
        Holder<DamageType> holder = player.level().registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE,
                        ResourceLocation.fromNamespaceAndPath(ItemChaos.MOD_ID, "hallucination")));
        player.hurt(new DamageSource(holder), Float.MAX_VALUE);
        if (player.isAlive()) {
            player.setHealth(0.0F);
        }
    }

    private static void wipe() {
        ItemChaosConfig.set(ItemChaosConfig.get()
                .withEnabled(false)
                .withModels(false)
                .withSounds(false)
                .withEntityModels(false)
                .withEntitySounds(false)
                .withBlocks(false)
                .withParticles(false)
                .withParticleItemTextures(false)
                .withStartupRandomization(false)
                .withAutoReshuffleSeconds(180)
                .withMushroomEats(0)
                .withLastEater(""));
        ItemChaosConfig.setEntityStructures(false);
    }

    /** Death wipes the hallucination: counter, fake buffs and all randomization are cleared. */
    public static void resetOnDeath(ServerPlayer player) {
        player.removeAllEffects();
        wipe();
    }

    /** Drinking milk clears the whole chaos state, all potion effects and puts the timer back. */
    public static void reset(ServerPlayer player) {
        player.removeAllEffects();
        wipe();
        player.displayClientMessage(Component.literal(
                "你猛灌牛奶，打了个惊天动地的嗝：视野边缘的小人消失了，世界暂时不闪了——暂时。"), false);
    }

    public static String describeProgress(ItemChaosSettings settings) {
        return "Red mushrooms eaten: " + settings.mushroomEats()
                + ", locked features: " + locked(settings).size()
                + ", auto reshuffle: " + settings.autoReshuffleSeconds + "s";
    }
}
