package com.hlsave.net;

import com.hlsave.data.SlotInfo;
import com.hlsave.logic.HLSaveService;
import com.hlsave.server.ServerHL1;
import com.hlsave.server.ServerUseModes;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public final class NetworkHandler {

    public static void registerPayloads() {
        ServerPlayNetworking.registerGlobalReceiver(ActionPacket.ID, (server, player, handler, buf, responseSender) -> {
            ActionPacket message = ActionPacket.decode(buf);
            server.execute(() -> {
                HLSaveService.Result result = HLSaveService.handleAction(player, message.action(), message.arg());
                if (result.message() != null) {
                    notify(player, result.message(), !result.ok());
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(UseModePacket.ID, (server, player, handler, buf, responseSender) -> {
            UseModePacket message = UseModePacket.decode(buf);
            server.execute(() -> ServerUseModes.set(player, message.mode()));
        });

        ServerPlayNetworking.registerGlobalReceiver(HL1StatePacket.ID, (server, player, handler, buf, responseSender) -> {
            HL1StatePacket message = HL1StatePacket.decode(buf);
            server.execute(() -> ServerHL1.handle(player, message.active(), message.fallDamage()));
        });

        ServerPlayNetworking.registerGlobalReceiver(FirePacket.ID, (server, player, handler, buf, responseSender) -> {
            FirePacket message = FirePacket.decode(buf);
            server.execute(() -> com.hlsave.weapon.WeaponFire.fire(player, message.mode()));
        });
    }

    public static void sendAmmo(ServerPlayer player, int arrows, int rockets) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        AmmoPacket.encode(new AmmoPacket(arrows, rockets), buf);
        ServerPlayNetworking.send(player, AmmoPacket.ID, buf);
    }

    public static void sendSlots(ServerPlayer player, List<SlotInfo> slots) {
        sendSlots(player, slots, false);
    }

    public static void sendSlots(ServerPlayer player, List<SlotInfo> slots, boolean openMenu) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        SlotsPacket.encode(new SlotsPacket(slots, openMenu), buf);
        ServerPlayNetworking.send(player, SlotsPacket.ID, buf);
    }

    public static void notify(ServerPlayer player, String message, boolean error) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        NotifyPacket.encode(new NotifyPacket(message, error), buf);
        ServerPlayNetworking.send(player, NotifyPacket.ID, buf);
    }

    private NetworkHandler() {
    }
}
