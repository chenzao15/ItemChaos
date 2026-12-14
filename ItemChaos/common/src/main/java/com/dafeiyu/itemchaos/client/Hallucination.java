package com.dafeiyu.itemchaos.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import com.dafeiyu.itemchaos.ItemChaosConfig;

/**
 * Visual-only madness that builds up while the player keeps eating red mushrooms:
 * stronger saturated tint, old-TV scanlines and static, a rapidly spinning day/night sky,
 * and a pile of fake "god tier" buffs. It is reset by drinking milk (the counter drops to 0).
 */
public final class Hallucination {
    private static final RandomSource RANDOM = RandomSource.create();
    private static final List<Holder<MobEffect>> FAKE_EFFECTS = new ArrayList<>();
    private static boolean active;

    private Hallucination() {
    }

    /** The hallucination is local: only the player who actually ate the mushroom sees it. */
    private static boolean isOwner(Minecraft minecraft) {
        String owner = ItemChaosConfig.get().lastEater();
        return !owner.isEmpty() && minecraft.player != null && owner.equals(minecraft.player.getStringUUID());
    }

    /** How many mushrooms the player ate; toggles opened from the menu do not count. */
    public static boolean fastSky() {
        Minecraft minecraft = Minecraft.getInstance();
        return isOwner(minecraft) && ItemChaosConfig.get().mushroomEats() >= 7;
    }

    public static void tick(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        if (!isOwner(minecraft)) {
            if (active) {
                active = false;
                clearFakeBuffs(minecraft);
            }
            return;
        }
        int eats = ItemChaosConfig.get().mushroomEats();
        if (eats >= 7 && !active) {
            active = true;
            grantFakeBuffs(minecraft);
        }
        if (eats <= 0 && active) {
            active = false;
            clearFakeBuffs(minecraft);
        }
        if (fastSky()) {
            // Spinning the client day time makes the sun and moon chase each other around the sky.
            minecraft.level.setDayTime(6000L + (System.currentTimeMillis() % 12000L) * 2L);
        }
    }

    private static void grantFakeBuffs(Minecraft minecraft) {
        FAKE_EFFECTS.clear();
        add(minecraft, MobEffects.MOVEMENT_SPEED, 6);
        add(minecraft, MobEffects.DIG_SPEED, 4);
        add(minecraft, MobEffects.DAMAGE_BOOST, 7);
        add(minecraft, MobEffects.JUMP, 5);
        add(minecraft, MobEffects.REGENERATION, 5);
        add(minecraft, MobEffects.DAMAGE_RESISTANCE, 5);
        add(minecraft, MobEffects.FIRE_RESISTANCE, 0);
        add(minecraft, MobEffects.WATER_BREATHING, 0);
        add(minecraft, MobEffects.NIGHT_VISION, 0);
        add(minecraft, MobEffects.LUCK, 8);
    }

    private static void add(Minecraft minecraft, Holder<MobEffect> effect, int amplifier) {
        minecraft.player.addEffect(new MobEffectInstance(effect, 20 * 600, amplifier, true, false, true));
        FAKE_EFFECTS.add(effect);
    }

    private static void clearFakeBuffs(Minecraft minecraft) {
        for (Holder<MobEffect> effect : FAKE_EFFECTS) {
            minecraft.player.removeEffect(effect);
        }
        FAKE_EFFECTS.clear();
    }

    public static void renderOverlay(GuiGraphics guiGraphics) {
        if (!isOwner(Minecraft.getInstance())) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        int eats = ItemChaosConfig.get().mushroomEats();
        if (eats <= 0 || minecraft.options.hideGui) {
            return;
        }
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();
        float strength = Math.min(1.0F, eats / 44.0F);

        // Saturated, slowly cycling colour wash.
        int rgb = Mth.hsvToRgb((System.currentTimeMillis() % 8000L) / 8000.0F, 0.9F, 1.0F);
        int tintAlpha = (int) (18 + 70 * strength);
        guiGraphics.fill(0, 0, width, height, (tintAlpha << 24) | rgb);

        // Old TV scanlines.
        int lineAlpha = (int) (14 + 46 * strength);
        for (int y = 0; y < height; y += 4) {
            guiGraphics.fill(0, y, width, y + 1, lineAlpha << 24);
        }

        // Static noise.
        int noise = (int) (40 + 190 * strength);
        for (int i = 0; i < noise; i++) {
            int x = RANDOM.nextInt(width);
            int y = RANDOM.nextInt(height);
            int length = 2 + RANDOM.nextInt(8);
            int alpha = 40 + RANDOM.nextInt(120);
            guiGraphics.fill(x, y, Math.min(width, x + length), y + 1, (alpha << 24) | 0xFFFFFF);
        }

        // Red/cyan fringing at the screen edges.
        int bandAlpha = (int) (10 + 34 * strength);
        guiGraphics.fill(0, 0, 3, height, (bandAlpha << 24) | 0xFF0000);
        guiGraphics.fill(width - 3, 0, width, height, (bandAlpha << 24) | 0x00FFFF);
    }
}
