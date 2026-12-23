package com.hlsave.net;

import com.hlsave.data.SlotInfo;
import com.hlsave.logic.HLSaveService;
import com.hlsave.server.ServerHL1;
import com.hlsave.server.ServerUseModes;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public final class NetworkHandler {

    public static void registerPayloads() {
        PayloadTypeRegistry.playC2S().register(ActionPacket.TYPE, ActionPacket.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(UseModePacket.TYPE, UseModePacket.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(HL1StatePacket.TYPE, HL1StatePacket.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(FirePacket.TYPE, FirePacket.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SlotsPacket.TYPE, SlotsPacket.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(NotifyPacket.TYPE, NotifyPacket.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(AmmoPacket.TYPE, AmmoPacket.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ActionPacket.TYPE, (message, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> {
                HLSaveService.Result result = HLSaveService.handleAction(player, message.action(), message.arg());
                if (result.message() != null) {
                    notify(player, result.message(), !result.ok());
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(UseModePacket.TYPE, (message, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> ServerUseModes.set(player, message.mode()));
        });

        ServerPlayNetworking.registerGlobalReceiver(HL1StatePacket.TYPE, (message, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> ServerHL1.handle(player, message.active(), message.fallDamage()));
        });

        ServerPlayNetworking.registerGlobalReceiver(FirePacket.TYPE, (message, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> com.hlsave.weapon.WeaponFire.fire(player, message.mode()));
        });
    }

    public static void sendAmmo(ServerPlayer player, int arrows, int rockets) {
        ServerPlayNetworking.send(player, new AmmoPacket(arrows, rockets));
    }

    public static void sendSlots(ServerPlayer player, List<SlotInfo> slots) {
        sendSlots(player, slots, false);
    }

    public static void sendSlots(ServerPlayer player, List<SlotInfo> slots, boolean openMenu) {
        ServerPlayNetworking.send(player, new SlotsPacket(slots, openMenu));
    }

    public static void notify(ServerPlayer player, String message, boolean error) {
        ServerPlayNetworking.send(player, new NotifyPacket(message, error));
    }

    private NetworkHandler() {
    }
}
