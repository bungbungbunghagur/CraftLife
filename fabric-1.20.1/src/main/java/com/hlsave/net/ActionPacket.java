package com.hlsave.net;

import com.hlsave.HLSaveMod;
import com.hlsave.data.Action;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record ActionPacket(Action action, String arg) {

    public static final ResourceLocation ID = new ResourceLocation(HLSaveMod.MODID, "action");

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
}
