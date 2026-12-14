package com.dafeiyu.itemchaos;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.client.Minecraft;

/**
 * Networking description of the world-visual switches. In a LAN world the host is the authority:
 * whenever the host changes a switch it broadcasts the whole settings bundle, and every modded
 * client applies it. Mushroom bookkeeping travels along so the eater (and only the eater) sees the
 * hallucinations, but the world randomisation itself is forced to every player.
 */
public final class ItemChaosSync {
    public static final String CHANNEL = "settings";
    private static final Gson GSON = new Gson();

    private ItemChaosSync() {
    }

    public static String toJson(ItemChaosSettings settings, boolean entityStructures) {
        JsonObject object = new JsonObject();
        object.addProperty("v", 1);
        object.addProperty("enabled", settings.enabled);
        object.addProperty("models", settings.itemModels());
        object.addProperty("sounds", settings.itemSounds());
        object.addProperty("entityModels", settings.entityModels());
        object.addProperty("entitySounds", settings.entitySounds());
        object.addProperty("blocks", settings.blockModels());
        object.addProperty("particles", settings.particles());
        object.addProperty("particleItems", settings.particleItemTextures());
        object.addProperty("entityStructures", entityStructures);
        object.addProperty("mushroom", ItemChaosConfig.mushroomEnabled());
        object.addProperty("auto", settings.autoReshuffleSeconds);
        object.addProperty("seed", settings.seed);
        object.addProperty("mushroomEats", settings.mushroomEats());
        object.addProperty("lastEater", settings.lastEater());
        object.add("disabledCategories", toArray(settings.disabledCategories()));
        object.add("disabledBlockCategories", toArray(settings.disabledBlockCategories()));
        return GSON.toJson(object);
    }

    public static void applyJson(String json) {
        try {
            JsonObject object = GSON.fromJson(json, JsonObject.class);
            if (object == null) {
                return;
            }
            ItemChaosSettings current = ItemChaosConfig.get();
            ItemChaosSettings synced = new ItemChaosSettings(
                    bool(object, "enabled", current.enabled),
                    bool(object, "models", current.itemModels()),
                    bool(object, "sounds", current.itemSounds()),
                    bool(object, "entityModels", current.entityModels()),
                    bool(object, "entitySounds", current.entitySounds()),
                    bool(object, "blocks", current.blockModels()),
                    bool(object, "particles", current.particles()),
                    bool(object, "particleItems", current.particleItemTextures()),
                    current.startupRandomization,
                    intValue(object, "auto", current.autoReshuffleSeconds),
                    longValue(object, "seed", current.seed),
                    strings(object, "disabledCategories", current.disabledCategories()),
                    strings(object, "disabledBlockCategories", current.disabledBlockCategories()),
                    intValue(object, "mushroomEats", current.mushroomEats()),
                    stringValue(object, "lastEater", current.lastEater()));
            ItemChaosConfig.applySynced(synced, bool(object, "entityStructures", ItemChaosConfig.entityStructures()),
                    bool(object, "mushroom", ItemChaosConfig.mushroomEnabled()));
        } catch (Exception exception) {
            ItemChaos.LOGGER.warn("Could not apply synced Item Chaos settings", exception);
        }
    }

    private static JsonArray toArray(Iterable<String> values) {
        JsonArray array = new JsonArray();
        for (String value : values) {
            array.add(value);
        }
        return array;
    }

    private static List<String> strings(JsonObject object, String key, Iterable<String> fallback) {
        List<String> result = new ArrayList<>();
        if (object.has(key) && object.get(key).isJsonArray()) {
            object.getAsJsonArray(key).forEach(element -> result.add(element.getAsString()));
            return result;
        }
        fallback.forEach(result::add);
        return result;
    }

    private static boolean bool(JsonObject object, String key, boolean fallback) {
        return object.has(key) ? object.get(key).getAsBoolean() : fallback;
    }

    private static int intValue(JsonObject object, String key, int fallback) {
        return object.has(key) ? object.get(key).getAsInt() : fallback;
    }

    private static long longValue(JsonObject object, String key, long fallback) {
        return object.has(key) ? object.get(key).getAsLong() : fallback;
    }

    private static String stringValue(JsonObject object, String key, String fallback) {
        return object.has(key) ? object.get(key).getAsString() : fallback;
    }

    /** Sends the current settings to every player of the given server. */
    public static void broadcast(net.minecraft.server.MinecraftServer server, java.util.function.BiConsumer<net.minecraft.server.level.ServerPlayer, String> sender) {
        String json = toJson(ItemChaosConfig.get(), ItemChaosConfig.entityStructures());
        server.execute(() -> {
            for (net.minecraft.server.level.ServerPlayer player : server.getPlayerList().getPlayers()) {
                sender.accept(player, json);
            }
        });
    }

    public static boolean onClientThread() {
        return Minecraft.getInstance().isSameThread();
    }
}
