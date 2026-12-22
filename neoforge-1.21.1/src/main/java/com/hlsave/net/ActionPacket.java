package com.hlsave.net;

import com.hlsave.HLSaveMod;
import com.hlsave.data.Action;
import com.hlsave.logic.HLSaveService;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ActionPacket(Action action, String arg) implements CustomPacketPayload {

    public static final Type<ActionPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(HLSaveMod.MODID, "action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ActionPacket> STREAM_CODEC = StreamCodec.of(
            (RegistryFriendlyByteBuf out, ActionPacket message) -> {
                out.writeVarInt(message.action().ordinal());
                out.writeUtf(message.arg(), 64);
            },
            (RegistryFriendlyByteBuf in) -> {
                int ordinal = in.readVarInt();
                Action[] values = Action.values();
                Action action = ordinal >= 0 && ordinal < values.length ? values[ordinal] : Action.LIST;
                return new ActionPacket(action, in.readUtf(64));
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ActionPacket message, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                HLSaveService.Result result = HLSaveService.handleAction(player, message.action(), message.arg());
                if (result.message() != null) {
                    NetworkHandler.notify(player, result.message(), !result.ok());
                }
            }
        });
    }
}
