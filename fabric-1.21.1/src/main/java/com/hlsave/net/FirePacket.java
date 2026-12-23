package com.hlsave.net;

import com.hlsave.HLSaveMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client asks the server to fire the held bow or crossbow. */
public record FirePacket(int mode) implements CustomPacketPayload {

    public static final Type<FirePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(HLSaveMod.MODID, "fire"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FirePacket> STREAM_CODEC = StreamCodec.of(
            (RegistryFriendlyByteBuf out, FirePacket message) -> out.writeVarInt(message.mode()),
            (RegistryFriendlyByteBuf in) -> new FirePacket(in.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
