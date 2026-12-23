package com.hlsave.net;

import com.hlsave.HLSaveMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** Server sends the shared ammo pool counts to the client HUD. */
public record AmmoPacket(int arrows, int rockets) {

    public static final ResourceLocation ID = new ResourceLocation(HLSaveMod.MODID, "ammo");

    public static void encode(AmmoPacket message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.arrows());
        buffer.writeVarInt(message.rockets());
    }

    public static AmmoPacket decode(FriendlyByteBuf buffer) {
        return new AmmoPacket(buffer.readVarInt(), buffer.readVarInt());
    }
}
