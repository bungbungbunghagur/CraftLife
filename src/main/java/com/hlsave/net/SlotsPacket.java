package com.hlsave.net;

import com.hlsave.data.SlotInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public record SlotsPacket(List<SlotInfo> slots, boolean openMenu) {

    public static void encode(SlotsPacket message, FriendlyByteBuf buffer) {
        buffer.writeBoolean(message.openMenu());
        buffer.writeVarInt(message.slots().size());
        for (SlotInfo slot : message.slots()) {
            buffer.writeUtf(slot.id(), 32);
            buffer.writeUtf(slot.name(), 64);
            buffer.writeUtf(slot.kind(), 16);
            buffer.writeLong(slot.timestamp());
            buffer.writeUtf(slot.dimension(), 128);
            buffer.writeFloat(slot.health());
            buffer.writeFloat(slot.maxHealth());
            buffer.writeInt(slot.foodLevel());
            buffer.writeInt(slot.xpLevel());
            buffer.writeInt(slot.x());
            buffer.writeInt(slot.z());
        }
    }

    public static SlotsPacket decode(FriendlyByteBuf buffer) {
        boolean openMenu = buffer.readBoolean();
        int size = buffer.readVarInt();
        List<SlotInfo> slots = new ArrayList<>(Math.min(size, 256));
        for (int i = 0; i < size; i++) {
            slots.add(new SlotInfo(
                    buffer.readUtf(32),
                    buffer.readUtf(64),
                    buffer.readUtf(16),
                    buffer.readLong(),
                    buffer.readUtf(128),
                    buffer.readFloat(),
                    buffer.readFloat(),
                    buffer.readInt(),
                    buffer.readInt(),
                    buffer.readInt(),
                    buffer.readInt()));
        }
        return new SlotsPacket(slots, openMenu);
    }

    public static void handle(SlotsPacket message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.hlsave.client.ClientPacketHandler.onSlots(message.slots(), message.openMenu())));
        context.get().setPacketHandled(true);
    }
}
