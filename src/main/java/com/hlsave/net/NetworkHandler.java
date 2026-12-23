package com.hlsave.net;

import com.hlsave.HLSaveMod;
import com.hlsave.data.Action;
import com.hlsave.data.SlotInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.List;

public final class NetworkHandler {

    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(HLSaveMod.MODID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals);

    public static void register() {
        CHANNEL.messageBuilder(ActionPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ActionPacket::encode)
                .decoder(ActionPacket::decode)
                .consumerMainThread(ActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(SlotsPacket.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SlotsPacket::encode)
                .decoder(SlotsPacket::decode)
                .consumerMainThread(SlotsPacket::handle)
                .add();

        CHANNEL.messageBuilder(NotifyPacket.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(NotifyPacket::encode)
                .decoder(NotifyPacket::decode)
                .consumerMainThread(NotifyPacket::handle)
                .add();

        CHANNEL.messageBuilder(UseModePacket.class, 3, NetworkDirection.PLAY_TO_SERVER)
                .encoder(UseModePacket::encode)
                .decoder(UseModePacket::decode)
                .consumerMainThread(UseModePacket::handle)
                .add();

        CHANNEL.messageBuilder(HL1StatePacket.class, 4, NetworkDirection.PLAY_TO_SERVER)
                .encoder(HL1StatePacket::encode)
                .decoder(HL1StatePacket::decode)
                .consumerMainThread(HL1StatePacket::handle)
                .add();

        CHANNEL.messageBuilder(FirePacket.class, 5, NetworkDirection.PLAY_TO_SERVER)
                .encoder(FirePacket::encode)
                .decoder(FirePacket::decode)
                .consumerMainThread(FirePacket::handle)
                .add();

        CHANNEL.messageBuilder(AmmoPacket.class, 6, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AmmoPacket::encode)
                .decoder(AmmoPacket::decode)
                .consumerMainThread(AmmoPacket::handle)
                .add();
    }

    public static void sendFire(int mode) {
        CHANNEL.sendToServer(new FirePacket(mode));
    }

    public static void sendAmmo(ServerPlayer player, int arrows, int rockets) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new AmmoPacket(arrows, rockets));
    }

    public static void sendUseMode(int mode) {
        CHANNEL.sendToServer(new UseModePacket(mode));
    }

    public static void sendHL1State(boolean active, float fallDamage) {
        CHANNEL.sendToServer(new HL1StatePacket(active, fallDamage));
    }

    public static void sendAction(Action action, String arg) {
        CHANNEL.sendToServer(new ActionPacket(action, arg == null ? "" : arg));
    }

    public static void sendSlots(ServerPlayer player, List<SlotInfo> slots) {
        sendSlots(player, slots, false);
    }

    public static void sendSlots(ServerPlayer player, List<SlotInfo> slots, boolean openMenu) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SlotsPacket(slots, openMenu));
    }

    public static void notify(ServerPlayer player, String message, boolean error) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new NotifyPacket(message, error));
    }

    private NetworkHandler() {
    }
}
