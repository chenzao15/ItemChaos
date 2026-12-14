package com.dafeiyu.itemchaos.fabric;

import java.util.List;

import com.dafeiyu.itemchaos.BlockCategory;
import com.dafeiyu.itemchaos.ItemCategory;
import com.dafeiyu.itemchaos.ItemChaos;
import com.dafeiyu.itemchaos.ItemChaosCommandLogic;
import com.dafeiyu.itemchaos.ItemChaosConfig;
import com.dafeiyu.itemchaos.ItemChaosSync;
import com.dafeiyu.itemchaos.ItemChaosTicker;
import com.dafeiyu.itemchaos.client.ItemChaosScreen;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.lwjgl.glfw.GLFW;
import net.minecraft.world.item.ItemStack;

public class ItemChaosFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ItemChaos.init(FabricLoader.getInstance().getConfigDir());
        PayloadTypeRegistry.playS2C().register(SettingsPayload.TYPE, SettingsPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(SettingsPayload.TYPE, (payload, context) ->
                context.client().execute(() -> ItemChaosSync.applyJson(payload.json())));
        ItemChaosConfig.setChangeListener(() -> {
            Minecraft minecraft = Minecraft.getInstance();
            MinecraftServer server = minecraft.getSingleplayerServer();
            if (server == null) {
                return;
            }
            ItemChaosSync.broadcast(server, (ServerPlayer player, String json) -> {
                if (ServerPlayNetworking.canSend(player, SettingsPayload.TYPE)) {
                    ServerPlayNetworking.send(player, new SettingsPayload(json));
                }
            });
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!ServerPlayNetworking.canSend(handler.player, SettingsPayload.TYPE)) {
                return;
            }
            String json = ItemChaosSync.toJson(ItemChaosConfig.get(), ItemChaosConfig.entityStructures());
            ServerPlayNetworking.send(handler.player, new SettingsPayload(json));
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(build()));
        ClientTickEvents.END_CLIENT_TICK.register(ItemChaosTicker::tick);
        KeyMapping menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.itemchaos.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F9, "key.categories.itemchaos"));
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            while (menuKey.consumeClick()) {
                ItemChaosScreen.open();
            }
        });
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> build() {
        LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommandManager.literal("itemchaos")
                .executes(context -> feedback(context, ItemChaosCommandLogic.status()));
        root.then(ClientCommandManager.literal("status")
                .executes(context -> feedback(context, ItemChaosCommandLogic.status())));
        root.then(ClientCommandManager.literal("help")
                .executes(context -> feedback(context, ItemChaosCommandLogic.help())));
        root.then(ClientCommandManager.literal("menu").executes(context -> {
            ItemChaosScreen.open();
            return feedback(context, List.of("Opening Item Chaos settings"));
        }));

        for (String feature : List.of("models", "sounds", "entitymodels", "entitysounds", "entities", "blocks",
                "particles", "particleitems", "structures", "mushroom", "startup", "all")) {
            root.then(ClientCommandManager.literal(feature)
                    .executes(context -> feedback(context, ItemChaosCommandLogic.setFeature(feature, null)))
                    .then(ClientCommandManager.literal("on")
                            .executes(context -> feedback(context, ItemChaosCommandLogic.setFeature(feature, true))))
                    .then(ClientCommandManager.literal("off")
                            .executes(context -> feedback(context, ItemChaosCommandLogic.setFeature(feature, false)))));
        }

        LiteralArgumentBuilder<FabricClientCommandSource> category = ClientCommandManager.literal("category");
        for (ItemCategory itemCategory : ItemCategory.values()) {
            String id = itemCategory.id();
            category.then(ClientCommandManager.literal(id)
                    .executes(context -> feedback(context, ItemChaosCommandLogic.setCategory(id, null)))
                    .then(ClientCommandManager.literal("on")
                            .executes(context -> feedback(context, ItemChaosCommandLogic.setCategory(id, true))))
                    .then(ClientCommandManager.literal("off")
                            .executes(context -> feedback(context, ItemChaosCommandLogic.setCategory(id, false)))));
        }
        root.then(category);
        LiteralArgumentBuilder<FabricClientCommandSource> blockCategory = ClientCommandManager.literal("blockcategory");
        for (BlockCategory block : BlockCategory.values()) {
            String id = block.id();
            blockCategory.then(ClientCommandManager.literal(id)
                    .executes(context -> feedback(context, ItemChaosCommandLogic.setBlockCategory(id, null)))
                    .then(ClientCommandManager.literal("on")
                            .executes(context -> feedback(context, ItemChaosCommandLogic.setBlockCategory(id, true))))
                    .then(ClientCommandManager.literal("off")
                            .executes(context -> feedback(context, ItemChaosCommandLogic.setBlockCategory(id, false)))));
        }
        root.then(blockCategory);

        root.then(ClientCommandManager.literal("inspect").executes(context -> {
            ItemStack held = context.getSource().getPlayer() == null ? ItemStack.EMPTY
                    : context.getSource().getPlayer().getMainHandItem();
            return feedback(context, ItemChaosCommandLogic.inspect(held));
        }));

        root.then(ClientCommandManager.literal("entityinfo")
                .then(ClientCommandManager.argument("type", StringArgumentType.greedyString())
                        .executes(context -> feedback(context,
                                ItemChaosCommandLogic.entityInfo(StringArgumentType.getString(context, "type"))))));

        root.then(ClientCommandManager.literal("reshuffle")
                .executes(context -> feedback(context, ItemChaosCommandLogic.reshuffle(null)))
                .then(ClientCommandManager.argument("seed", LongArgumentType.longArg())
                        .executes(context -> feedback(context,
                                ItemChaosCommandLogic.reshuffle(LongArgumentType.getLong(context, "seed"))))));

        root.then(ClientCommandManager.literal("auto")
                .executes(context -> feedback(context, ItemChaosCommandLogic.setAuto(null)))
                .then(ClientCommandManager.argument("seconds", IntegerArgumentType.integer(0, 86400))
                        .executes(context -> feedback(context,
                                ItemChaosCommandLogic.setAuto(IntegerArgumentType.getInteger(context, "seconds"))))));
        return root;
    }

    private static int feedback(CommandContext<FabricClientCommandSource> context, List<String> lines) {
        for (String line : lines) {
            context.getSource().sendFeedback(Component.literal(line));
        }
        return 1;
    }
}
