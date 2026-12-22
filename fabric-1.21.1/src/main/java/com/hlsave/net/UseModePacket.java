package com.hlsave.net;

import com.hlsave.HLSaveMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record UseModePacket(int mode) implements CustomPacketPayload {

    public static final Type<UseModePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(HLSaveMod.MODID, "use_mode"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UseModePacket> STREAM_CODEC = StreamCodec.of(
            (RegistryFriendlyByteBuf out, UseModePacket message) -> out.writeVarInt(message.mode()),
            (RegistryFriendlyByteBuf in) -> new UseModePacket(in.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
