package com.dafeiyu.itemchaos.client;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import com.dafeiyu.itemchaos.BlockCategory;
import com.dafeiyu.itemchaos.ItemCategory;
import com.dafeiyu.itemchaos.ItemChaosConfig;
import com.dafeiyu.itemchaos.ItemChaosSettings;
import com.dafeiyu.itemchaos.ItemChaosTicker;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * In-game settings menu. Works without Mod Menu: open it with F9 (Fabric) or
 * {@code /itemchaos menu}.
 */
public class ItemChaosScreen extends Screen {
    private static final int BUTTON_WIDTH = 150;
    private static final int BUTTON_HEIGHT = 20;
    private static final int GAP = 2;

    public ItemChaosScreen() {
        super(Component.literal("Item Chaos 设置"));
    }

    private static boolean pending;

    /** Defers opening to the next client tick; chat commands close their screen afterwards. */
    public static void open() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        pending = true;
    }

    /** Called from the client tick. */
    public static void tick(Minecraft minecraft) {
        if (pending && minecraft != null && minecraft.screen == null && minecraft.level != null) {
            pending = false;
            minecraft.setScreen(new ItemChaosScreen());
        }
    }

    @Override
    protected void init() {
        ItemChaosSettings settings = ItemChaosConfig.get();
        int left = this.width / 2 - BUTTON_WIDTH - GAP;
        int right = this.width / 2 + GAP;
        int y = 40;

        this.addRenderableWidget(toggle("全局开关", ItemChaosConfig.allFeaturesOn(),
                () -> ItemChaosConfig.allFeaturesOn(), v -> ItemChaosConfig.setAllFeatures(!ItemChaosConfig.allFeaturesOn()), left, y));
        this.addRenderableWidget(toggle("物品图标", settings.itemModels(),
                () -> ItemChaosConfig.get().itemModels(), v -> ItemChaosConfig.update(s -> s.withModels(v)), right, y));
        y += BUTTON_HEIGHT;

        this.addRenderableWidget(toggle("物品音效", settings.itemSounds(),
                () -> ItemChaosConfig.get().itemSounds(), v -> ItemChaosConfig.update(s -> s.withSounds(v)), left, y));
        this.addRenderableWidget(toggle("实体模型", settings.entityModels(),
                () -> ItemChaosConfig.get().entityModels(), v -> ItemChaosConfig.update(s -> s.withEntityModels(v)), right, y));
        y += BUTTON_HEIGHT;

        this.addRenderableWidget(toggle("方块模型", settings.blockModels(),
                () -> ItemChaosConfig.get().blockModels(), v -> ItemChaosConfig.update(s -> s.withBlocks(v)), left, y));
        this.addRenderableWidget(toggle("实体音效", settings.entitySounds(),
                () -> ItemChaosConfig.get().entitySounds(), v -> ItemChaosConfig.update(s -> s.withEntitySounds(v)), right, y));
        y += BUTTON_HEIGHT;

        this.addRenderableWidget(toggle("粒子", settings.particles(),
                () -> ItemChaosConfig.get().particles(), v -> ItemChaosConfig.update(s -> s.withParticles(v)), left, y));
        this.addRenderableWidget(toggle("实体变成结构", ItemChaosConfig.entityStructures(),
                ItemChaosConfig::entityStructures, ItemChaosConfig::setEntityStructures, right, y));
        y += BUTTON_HEIGHT;

        this.addRenderableWidget(toggle("粒子用物品贴图", settings.particleItemTextures(),
                () -> ItemChaosConfig.get().particleItemTextures(),
                v -> ItemChaosConfig.update(s -> s.withParticleItemTextures(v)), left, y));
        this.addRenderableWidget(toggle("进世界重新抽", settings.startupRandomization,
                () -> ItemChaosConfig.get().startupRandomization,
                v -> ItemChaosConfig.update(s -> s.withStartupRandomization(v)), right, y));
        y += BUTTON_HEIGHT;
        this.addRenderableWidget(toggle("吃蘑菇生效", ItemChaosConfig.mushroomEnabled(),
                ItemChaosConfig::mushroomEnabled, ItemChaosConfig::setMushroomEnabled, left, y));
        y = 162;

        this.addRenderableWidget(new IntervalSlider(left, y, BUTTON_WIDTH * 2 + GAP, BUTTON_HEIGHT,
                settings.autoReshuffleSeconds));
        y = 184;

        this.addRenderableWidget(Button.builder(Component.literal("重新随机"), b -> {
            ItemChaosTicker.reshuffleNow(this.minecraft);
            this.minecraft.setScreen(new ItemChaosScreen());
        }).bounds(left, y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        this.addRenderableWidget(Button.builder(Component.literal("完成"), b -> this.onClose())
                .bounds(right, y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        y = 204;

        this.addRenderableWidget(Button.builder(Component.literal("物品分类…"),
                b -> this.minecraft.setScreen(new CategoryScreen(this))).bounds(left, y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        this.addRenderableWidget(Button.builder(Component.literal("方块分类…"),
                b -> this.minecraft.setScreen(new BlockCategoryScreen(this))).bounds(right, y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFD700);
        guiGraphics.drawCenteredString(this.font, Component.literal("F9 或 /itemchaos menu 打开"), this.width / 2,
                this.height - 12, 0xFFA0A0A0);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private Button toggle(String label, boolean current, BooleanSupplier getter, Consumer<Boolean> setter, int x, int y) {
        return Button.builder(Component.literal(label + ": " + (current ? "开" : "关")), button -> {
            setter.accept(!getter.getAsBoolean());
            this.minecraft.setScreen(new ItemChaosScreen());
        }).bounds(x, y, BUTTON_WIDTH, BUTTON_HEIGHT).build();
    }

    private static final class IntervalSlider extends AbstractSliderButton {
        private IntervalSlider(int x, int y, int width, int height, int seconds) {
            super(x, y, width, height, Component.empty(), seconds / 600.0);
            this.updateMessage();
        }

        private int seconds() {
            int rounded = (int) Math.round(this.value * 600.0 / 15.0) * 15;
            return Math.max(0, Math.min(600, rounded));
        }

        @Override
        protected void updateMessage() {
            int seconds = this.seconds();
            this.setMessage(Component.literal(seconds <= 0 ? "自动重随机: 关闭" : "自动重随机: " + seconds + " 秒"));
        }

        @Override
        protected void applyValue() {
            int seconds = this.seconds();
            ItemChaosConfig.update(current -> current.withAutoReshuffleSeconds(seconds));
        }
    }

    private static final class CategoryScreen extends Screen {
        private final Screen parent;

        private CategoryScreen(Screen parent) {
            super(Component.literal("物品分类开关"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            ItemChaosSettings settings = ItemChaosConfig.get();
            ItemCategory[] categories = ItemCategory.values();
            int y = 40;
            for (int i = 0; i < categories.length; i += 2) {
                int left = this.width / 2 - BUTTON_WIDTH - GAP;
                int right = this.width / 2 + GAP;
                ItemCategory first = categories[i];
                this.addRenderableWidget(toggle(first, settings.categoryEnabled(first), left, y));
                if (i + 1 < categories.length) {
                    ItemCategory second = categories[i + 1];
                    this.addRenderableWidget(toggle(second, settings.categoryEnabled(second), right, y));
                }
                y += BUTTON_HEIGHT;
            }
            this.addRenderableWidget(Button.builder(Component.literal("返回"),
                    b -> this.minecraft.setScreen(this.parent)).bounds(this.width / 2 - 50, y + 8, 100, BUTTON_HEIGHT)
                    .build());
        }

        @Override
        public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
            super.render(guiGraphics, mouseX, mouseY, partialTick);
            guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFD700);
            guiGraphics.drawCenteredString(this.font, Component.literal("关闭的分类不会再被随机"),
                    this.width / 2, 28, 0xFFA0A0A0);
        }

        @Override
        public void onClose() {
            this.minecraft.setScreen(this.parent);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        private Button toggle(ItemCategory category, boolean current, int x, int y) {
            return Button.builder(Component.literal(category.displayName() + ": " + (current ? "开" : "关")), button -> {
                ItemChaosConfig.update(s -> {
                    ItemChaosSettings next = s.withCategory(category, !s.categoryEnabled(category));
                    return next;
                });
                this.minecraft.setScreen(new CategoryScreen(this.parent));
            }).bounds(x, y, BUTTON_WIDTH, BUTTON_HEIGHT).build();
        }
    }

    private static final class BlockCategoryScreen extends Screen {
        private final Screen parent;

        private BlockCategoryScreen(Screen parent) {
            super(Component.literal("方块分类开关"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            ItemChaosSettings settings = ItemChaosConfig.get();
            BlockCategory[] categories = BlockCategory.values();
            int y = 40;
            for (int i = 0; i < categories.length; i += 2) {
                int left = this.width / 2 - BUTTON_WIDTH - GAP;
                int right = this.width / 2 + GAP;
                BlockCategory first = categories[i];
                this.addRenderableWidget(toggle(first, settings.blockCategoryEnabled(first), left, y));
                if (i + 1 < categories.length) {
                    BlockCategory second = categories[i + 1];
                    this.addRenderableWidget(toggle(second, settings.blockCategoryEnabled(second), right, y));
                }
                y += BUTTON_HEIGHT;
            }
            this.addRenderableWidget(Button.builder(Component.literal("返回"),
                    b -> this.minecraft.setScreen(this.parent)).bounds(this.width / 2 - 50, y + 8, 100, BUTTON_HEIGHT)
                    .build());
        }

        @Override
        public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
            super.render(guiGraphics, mouseX, mouseY, partialTick);
            guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFD700);
            guiGraphics.drawCenteredString(this.font, Component.literal("关闭的分类不参与方块随机"),
                    this.width / 2, 28, 0xFFA0A0A0);
        }

        @Override
        public void onClose() {
            this.minecraft.setScreen(this.parent);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        private Button toggle(BlockCategory category, boolean current, int x, int y) {
            return Button.builder(Component.literal(category.displayName() + ": " + (current ? "开" : "关")), button -> {
                ItemChaosConfig.update(s -> {
                    ItemChaosSettings next = s.withBlockCategory(category, !s.blockCategoryEnabled(category));
                    return next;
                });
                this.minecraft.setScreen(new BlockCategoryScreen(this.parent));
            }).bounds(x, y, BUTTON_WIDTH, BUTTON_HEIGHT).build();
        }
    }
}
