package com.hlsave.net;

import com.hlsave.HLSaveMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record UseModePacket(int mode) {

    public static final ResourceLocation ID = new ResourceLocation(HLSaveMod.MODID, "use_mode");

    public static void encode(UseModePacket message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.mode());
    }

    public static UseModePacket decode(FriendlyByteBuf buffer) {
        return new UseModePacket(buffer.readVarInt());
    }
}
