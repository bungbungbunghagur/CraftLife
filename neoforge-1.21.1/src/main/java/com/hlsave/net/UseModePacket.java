package com.hlsave.net;

import com.hlsave.HLSaveMod;
import com.hlsave.server.ServerUseModes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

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

    public static void handle(UseModePacket message, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ServerUseModes.set(player, message.mode());
            }
        });
    }
}
