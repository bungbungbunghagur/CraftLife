package com.hlsave.net;

import com.hlsave.HLSaveMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record NotifyPacket(String message, boolean error) implements CustomPacketPayload {

    public static final Type<NotifyPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(HLSaveMod.MODID, "notify"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NotifyPacket> STREAM_CODEC = StreamCodec.of(
            (RegistryFriendlyByteBuf out, NotifyPacket message) -> {
                out.writeUtf(message.message(), 256);
                out.writeBoolean(message.error());
            },
            (RegistryFriendlyByteBuf in) -> new NotifyPacket(in.readUtf(256), in.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(NotifyPacket message, IPayloadContext context) {
        context.enqueueWork(() -> com.hlsave.client.ClientPacketHandler.onNotify(message.message(), message.error()));
    }
}
