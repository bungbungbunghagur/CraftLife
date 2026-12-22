package com.hlsave.net;

import com.hlsave.server.ServerUseModes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record UseModePacket(int mode) {

    public static void encode(UseModePacket message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.mode());
    }

    public static UseModePacket decode(FriendlyByteBuf buffer) {
        return new UseModePacket(buffer.readVarInt());
    }

    public static void handle(UseModePacket message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player != null) {
                ServerUseModes.set(player, message.mode());
            }
        });
        context.get().setPacketHandled(true);
    }
}
