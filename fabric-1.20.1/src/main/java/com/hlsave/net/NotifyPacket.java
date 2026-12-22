package com.hlsave.net;

import com.hlsave.HLSaveMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record NotifyPacket(String message, boolean error) {

    public static final ResourceLocation ID = new ResourceLocation(HLSaveMod.MODID, "notify");

    public static void encode(NotifyPacket message, FriendlyByteBuf buffer) {
        buffer.writeUtf(message.message(), 256);
        buffer.writeBoolean(message.error());
    }

    public static NotifyPacket decode(FriendlyByteBuf buffer) {
        return new NotifyPacket(buffer.readUtf(256), buffer.readBoolean());
    }
}
