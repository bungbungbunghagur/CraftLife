package com.hlsave.net;

import com.hlsave.HLSaveMod;
import com.hlsave.data.SlotInfo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record SlotsPacket(List<SlotInfo> slots, boolean openMenu) implements CustomPacketPayload {

    public static final Type<SlotsPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(HLSaveMod.MODID, "slots"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SlotsPacket> STREAM_CODEC = StreamCodec.of(
            (RegistryFriendlyByteBuf out, SlotsPacket message) -> {
                out.writeBoolean(message.openMenu());
                out.writeVarInt(message.slots().size());
                for (SlotInfo slot : message.slots()) {
                    out.writeUtf(slot.id(), 32);
                    out.writeUtf(slot.name(), 64);
                    out.writeUtf(slot.kind(), 16);
                    out.writeLong(slot.timestamp());
                    out.writeUtf(slot.dimension(), 128);
                    out.writeFloat(slot.health());
                    out.writeFloat(slot.maxHealth());
                    out.writeInt(slot.foodLevel());
                    out.writeInt(slot.xpLevel());
                    out.writeInt(slot.x());
                    out.writeInt(slot.z());
                }
            },
            (RegistryFriendlyByteBuf in) -> {
                boolean openMenu = in.readBoolean();
                int size = in.readVarInt();
                List<SlotInfo> slots = new ArrayList<>(Math.min(size, 256));
                for (int i = 0; i < size; i++) {
                    slots.add(new SlotInfo(
                            in.readUtf(32),
                            in.readUtf(64),
                            in.readUtf(16),
                            in.readLong(),
                            in.readUtf(128),
                            in.readFloat(),
                            in.readFloat(),
                            in.readInt(),
                            in.readInt(),
                            in.readInt(),
                            in.readInt()));
                }
                return new SlotsPacket(slots, openMenu);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SlotsPacket message, IPayloadContext context) {
        context.enqueueWork(() -> com.hlsave.client.ClientPacketHandler.onSlots(message.slots(), message.openMenu()));
    }
}
