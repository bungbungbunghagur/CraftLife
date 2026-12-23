package com.hlsave.net;

import com.hlsave.HLSaveMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** Client asks the server to fire the held bow or crossbow. */
public record FirePacket(int mode) {

    public static final ResourceLocation ID = new ResourceLocation(HLSaveMod.MODID, "fire");

    public static void encode(FirePacket message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.mode());
    }

    public static FirePacket decode(FriendlyByteBuf buffer) {
        return new FirePacket(buffer.readVarInt());
    }
}
