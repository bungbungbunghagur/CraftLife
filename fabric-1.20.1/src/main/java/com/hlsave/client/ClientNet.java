package com.hlsave.client;

import com.hlsave.data.Action;
import com.hlsave.net.ActionPacket;
import com.hlsave.net.AmmoPacket;
import com.hlsave.net.FirePacket;
import com.hlsave.net.HL1StatePacket;
import com.hlsave.net.NotifyPacket;
import com.hlsave.net.SlotsPacket;
import com.hlsave.net.UseModePacket;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;

public final class ClientNet {

    public static void registerReceivers() {
        ClientPlayNetworking.registerGlobalReceiver(SlotsPacket.ID, (client, handler, buf, responseSender) -> {
            SlotsPacket message = SlotsPacket.decode(buf);
            client.execute(() -> ClientPacketHandler.onSlots(message.slots(), message.openMenu()));
        });
        ClientPlayNetworking.registerGlobalReceiver(NotifyPacket.ID, (client, handler, buf, responseSender) -> {
            NotifyPacket message = NotifyPacket.decode(buf);
            client.execute(() -> ClientPacketHandler.onNotify(message.message(), message.error()));
        });
        ClientPlayNetworking.registerGlobalReceiver(AmmoPacket.ID, (client, handler, buf, responseSender) -> {
            AmmoPacket message = AmmoPacket.decode(buf);
            client.execute(() -> com.hlsave.weapon.WeaponClient.setAmmo(message.arrows(), message.rockets()));
        });
    }

    public static void sendFire(int mode) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        FirePacket.encode(new FirePacket(mode), buf);
        ClientPlayNetworking.send(FirePacket.ID, buf);
    }

    public static void sendUseMode(int mode) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        UseModePacket.encode(new UseModePacket(mode), buf);
        ClientPlayNetworking.send(UseModePacket.ID, buf);
    }

    public static void sendHL1State(boolean active, float fallDamage) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        HL1StatePacket.encode(new HL1StatePacket(active, fallDamage), buf);
        ClientPlayNetworking.send(HL1StatePacket.ID, buf);
    }

    public static void sendAction(Action action, String arg) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        ActionPacket.encode(new ActionPacket(action, arg == null ? "" : arg), buf);
        ClientPlayNetworking.send(ActionPacket.ID, buf);
    }

    private ClientNet() {
    }
}
