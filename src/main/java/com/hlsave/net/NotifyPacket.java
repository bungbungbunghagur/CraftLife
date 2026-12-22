package com.hlsave.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record NotifyPacket(String message, boolean error) {

    public static void encode(NotifyPacket message, FriendlyByteBuf buffer) {
        buffer.writeUtf(message.message(), 256);
        buffer.writeBoolean(message.error());
    }

    public static NotifyPacket decode(FriendlyByteBuf buffer) {
        return new NotifyPacket(buffer.readUtf(256), buffer.readBoolean());
    }

    public static void handle(NotifyPacket message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.hlsave.client.ClientPacketHandler.onNotify(message.message(), message.error())));
        context.get().setPacketHandled(true);
    }
}
