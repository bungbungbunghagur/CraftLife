package com.hlsave.net;

import com.hlsave.data.Action;
import com.hlsave.data.SlotInfo;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.List;

public final class NetworkHandler {

    private static final String PROTOCOL = "1";

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL);
        registrar.playToServer(ActionPacket.TYPE, ActionPacket.STREAM_CODEC, ActionPacket::handle);
        registrar.playToClient(SlotsPacket.TYPE, SlotsPacket.STREAM_CODEC, SlotsPacket::handle);
        registrar.playToClient(NotifyPacket.TYPE, NotifyPacket.STREAM_CODEC, NotifyPacket::handle);
        registrar.playToServer(UseModePacket.TYPE, UseModePacket.STREAM_CODEC, UseModePacket::handle);
        registrar.playToServer(HL1StatePacket.TYPE, HL1StatePacket.STREAM_CODEC, HL1StatePacket::handle);
        registrar.playToServer(FirePacket.TYPE, FirePacket.STREAM_CODEC, FirePacket::handle);
        registrar.playToClient(AmmoPacket.TYPE, AmmoPacket.STREAM_CODEC, AmmoPacket::handle);
    }

    public static void sendFire(int mode) {
        PacketDistributor.sendToServer(new FirePacket(mode));
    }

    public static void sendAmmo(ServerPlayer player, int arrows, int rockets) {
        PacketDistributor.sendToPlayer(player, new AmmoPacket(arrows, rockets));
    }

    public static void sendUseMode(int mode) {
        PacketDistributor.sendToServer(new UseModePacket(mode));
    }

    public static void sendHL1State(boolean active, float fallDamage) {
        PacketDistributor.sendToServer(new HL1StatePacket(active, fallDamage));
    }

    public static void sendAction(Action action, String arg) {
        PacketDistributor.sendToServer(new ActionPacket(action, arg == null ? "" : arg));
    }

    public static void sendSlots(ServerPlayer player, List<SlotInfo> slots) {
        sendSlots(player, slots, false);
    }

    public static void sendSlots(ServerPlayer player, List<SlotInfo> slots, boolean openMenu) {
        PacketDistributor.sendToPlayer(player, new SlotsPacket(slots, openMenu));
    }

    public static void notify(ServerPlayer player, String message, boolean error) {
        PacketDistributor.sendToPlayer(player, new NotifyPacket(message, error));
    }

    private NetworkHandler() {
    }
}
