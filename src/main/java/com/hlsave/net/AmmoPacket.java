package com.hlsave.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server sends the shared ammo pool counts to the client HUD. */
public record AmmoPacket(int arrows, int rockets) {

    public static void encode(AmmoPacket message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.arrows());
        buffer.writeVarInt(message.rockets());
    }

    public static AmmoPacket decode(FriendlyByteBuf buffer) {
        return new AmmoPacket(buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(AmmoPacket message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.hlsave.client.ClientPacketHandler.onAmmo(message.arrows(), message.rockets())));
        context.get().setPacketHandled(true);
    }
}
