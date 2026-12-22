package com.hlsave.net;

import com.hlsave.HLSaveMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** Tells the server if HL1 movement is active and reports Half-Life fall damage. */
public record HL1StatePacket(boolean active, float fallDamage) {

    public static final ResourceLocation ID = new ResourceLocation(HLSaveMod.MODID, "hl1_state");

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
}
