package com.dafeiyu.itemchaos.fabric;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** S2C bundle of the host's world-randomisation switches. */
public record SettingsPayload(String json) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SettingsPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("itemchaos", "settings"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SettingsPayload> CODEC =
            StreamCodec.of((buffer, payload) -> buffer.writeUtf(payload.json, 262144),
                    buffer -> new SettingsPayload(buffer.readUtf(262144)));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
