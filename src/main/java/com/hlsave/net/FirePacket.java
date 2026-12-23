package com.hlsave.net;

import com.hlsave.weapon.WeaponFire;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client asks the server to fire the held bow or crossbow. */
public record FirePacket(int mode) {

    public static void encode(FirePacket message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.mode());
    }

    public static FirePacket decode(FriendlyByteBuf buffer) {
        return new FirePacket(buffer.readVarInt());
    }

    public static void handle(FirePacket message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player != null) {
                WeaponFire.fire(player, message.mode());
            }
        });
        context.get().setPacketHandled(true);
    }
}
