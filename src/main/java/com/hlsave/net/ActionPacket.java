package com.hlsave.net;

import com.hlsave.data.Action;
import com.hlsave.logic.HLSaveService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ActionPacket(Action action, String arg) {

    public static void encode(ActionPacket message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.action().ordinal());
        buffer.writeUtf(message.arg(), 64);
    }

    public static ActionPacket decode(FriendlyByteBuf buffer) {
        int ordinal = buffer.readVarInt();
        Action[] values = Action.values();
        Action action = ordinal >= 0 && ordinal < values.length ? values[ordinal] : Action.LIST;
        return new ActionPacket(action, buffer.readUtf(64));
    }

    public static void handle(ActionPacket message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null) {
                return;
            }
            HLSaveService.Result result = HLSaveService.handleAction(player, message.action(), message.arg());
            if (result.message() != null) {
                NetworkHandler.notify(player, result.message(), !result.ok());
            }
        });
        context.get().setPacketHandled(true);
    }
}
