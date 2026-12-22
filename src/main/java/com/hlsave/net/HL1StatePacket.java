package com.hlsave.net;

import com.hlsave.server.ServerHL1;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Tells the server if HL1 movement is active and reports Half-Life fall damage. */
public record HL1StatePacket(boolean active, float fallDamage) {

    public static HL1StatePacket active(boolean active) {
        return new HL1StatePacket(active, -1.0F);
    }

    public static HL1StatePacket landing(float fallDamage) {
        float safe = Float.isFinite(fallDamage) ? Math.max(0.0F, fallDamage) : 0.0F;
        return new HL1StatePacket(true, safe);
    }

    public static void encode(HL1StatePacket message, FriendlyByteBuf buffer) {
        buffer.writeBoolean(message.active());
        buffer.writeFloat(message.fallDamage());
    }

    public static HL1StatePacket decode(FriendlyByteBuf buffer) {
        return new HL1StatePacket(buffer.readBoolean(), buffer.readFloat());
    }

    public static void handle(HL1StatePacket message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player != null) {
                ServerHL1.handle(player, message.active(), message.fallDamage());
            }
        });
        context.get().setPacketHandled(true);
    }
}
