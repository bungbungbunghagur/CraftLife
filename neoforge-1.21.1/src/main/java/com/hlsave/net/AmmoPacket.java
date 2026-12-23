package com.hlsave.net;

import com.hlsave.HLSaveMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server sends the shared ammo pool counts to the client HUD. */
public record AmmoPacket(int arrows, int rockets) implements CustomPacketPayload {

    public static final Type<AmmoPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(HLSaveMod.MODID, "ammo"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AmmoPacket> STREAM_CODEC = StreamCodec.of(
            (RegistryFriendlyByteBuf out, AmmoPacket message) -> {
                out.writeVarInt(message.arrows());
                out.writeVarInt(message.rockets());
            },
            (RegistryFriendlyByteBuf in) -> new AmmoPacket(in.readVarInt(), in.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(AmmoPacket message, IPayloadContext context) {
        context.enqueueWork(() -> com.hlsave.client.ClientPacketHandler.onAmmo(message.arrows(), message.rockets()));
    }
}
