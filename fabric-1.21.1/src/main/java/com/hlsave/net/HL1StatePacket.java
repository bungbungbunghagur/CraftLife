package com.hlsave.net;

import com.hlsave.HLSaveMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Tells the server if HL1 movement is active and reports Half-Life fall damage. */
public record HL1StatePacket(boolean active, float fallDamage) implements CustomPacketPayload {

    public static final Type<HL1StatePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(HLSaveMod.MODID, "hl1_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HL1StatePacket> STREAM_CODEC = StreamCodec.of(
            (RegistryFriendlyByteBuf out, HL1StatePacket message) -> {
                out.writeBoolean(message.active());
                out.writeFloat(message.fallDamage());
            },
            (RegistryFriendlyByteBuf in) -> new HL1StatePacket(in.readBoolean(), in.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static HL1StatePacket active(boolean active) {
        return new HL1StatePacket(active, -1.0F);
    }

    public static HL1StatePacket landing(float fallDamage) {
        float safe = Float.isFinite(fallDamage) ? Math.max(0.0F, fallDamage) : 0.0F;
        return new HL1StatePacket(true, safe);
    }
}
