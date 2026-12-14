package com.dafeiyu.itemchaos.neoforge;

import java.util.List;

import com.dafeiyu.itemchaos.BlockCategory;
import com.dafeiyu.itemchaos.ItemCategory;
import com.dafeiyu.itemchaos.ItemChaosCommandLogic;
import com.dafeiyu.itemchaos.ItemChaosTicker;
import com.dafeiyu.itemchaos.client.ItemChaosScreen;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class ItemChaosNeoForgeClient {
    private ItemChaosNeoForgeClient() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ItemChaosNeoForgeClient::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ItemChaosTicker.tick(Minecraft.getInstance()));
    }

    private static void onRegisterCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(build());
    }

    private static LiteralArgumentBuilder<CommandSourceStack> build() {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("itemchaos")
                .executes(context -> feedback(context, ItemChaosCommandLogic.status()));
        root.then(Commands.literal("status")
                .executes(context -> feedback(context, ItemChaosCommandLogic.status())));
        root.then(Commands.literal("help")
                .executes(context -> feedback(context, ItemChaosCommandLogic.help())));
        root.then(Commands.literal("menu").executes(context -> {
            ItemChaosScreen.open();
            return feedback(context, List.of("Opening Item Chaos settings"));
        }));

        for (String feature : List.of("models", "sounds", "entitymodels", "entitysounds", "entities", "blocks",
                "particles", "particleitems", "structures", "mushroom", "startup", "all")) {
            root.then(Commands.literal(feature)
                    .executes(context -> feedback(context, ItemChaosCommandLogic.setFeature(feature, null)))
                    .then(Commands.literal("on")
                            .executes(context -> feedback(context, ItemChaosCommandLogic.setFeature(feature, true))))
                    .then(Commands.literal("off")
                            .executes(context -> feedback(context, ItemChaosCommandLogic.setFeature(feature, false)))));
        }

        LiteralArgumentBuilder<CommandSourceStack> category = Commands.literal("category");
        for (ItemCategory itemCategory : ItemCategory.values()) {
            String id = itemCategory.id();
            category.then(Commands.literal(id)
                    .executes(context -> feedback(context, ItemChaosCommandLogic.setCategory(id, null)))
                    .then(Commands.literal("on")
                            .executes(context -> feedback(context, ItemChaosCommandLogic.setCategory(id, true))))
                    .then(Commands.literal("off")
                            .executes(context -> feedback(context, ItemChaosCommandLogic.setCategory(id, false)))));
        }
        root.then(category);
        LiteralArgumentBuilder<CommandSourceStack> blockCategory = Commands.literal("blockcategory");
        for (BlockCategory block : BlockCategory.values()) {
            String id = block.id();
            blockCategory.then(Commands.literal(id)
                    .executes(context -> feedback(context, ItemChaosCommandLogic.setBlockCategory(id, null)))
                    .then(Commands.literal("on")
                            .executes(context -> feedback(context, ItemChaosCommandLogic.setBlockCategory(id, true))))
                    .then(Commands.literal("off")
                            .executes(context -> feedback(context, ItemChaosCommandLogic.setBlockCategory(id, false)))));
        }
        root.then(blockCategory);

        root.then(Commands.literal("inspect").executes(context -> {
            ItemStack held = context.getSource().getEntity() instanceof Player player ? player.getMainHandItem()
                    : ItemStack.EMPTY;
            return feedback(context, ItemChaosCommandLogic.inspect(held));
        }));

        root.then(Commands.literal("entityinfo")
                .then(Commands.argument("type", StringArgumentType.greedyString())
                        .executes(context -> feedback(context,
                                ItemChaosCommandLogic.entityInfo(StringArgumentType.getString(context, "type"))))));

        root.then(Commands.literal("reshuffle")
                .executes(context -> feedback(context, ItemChaosCommandLogic.reshuffle(null)))
                .then(Commands.argument("seed", LongArgumentType.longArg())
                        .executes(context -> feedback(context,
                                ItemChaosCommandLogic.reshuffle(LongArgumentType.getLong(context, "seed"))))));

        root.then(Commands.literal("auto")
                .executes(context -> feedback(context, ItemChaosCommandLogic.setAuto(null)))
                .then(Commands.argument("seconds", IntegerArgumentType.integer(0, 86400))
                        .executes(context -> feedback(context,
                                ItemChaosCommandLogic.setAuto(IntegerArgumentType.getInteger(context, "seconds"))))));
        return root;
    }

    private static int feedback(CommandContext<CommandSourceStack> context, List<String> lines) {
        for (String line : lines) {
            context.getSource().sendSuccess(() -> Component.literal(line), false);
        }
        return 1;
    }
}
