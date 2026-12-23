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
import net.minecraft.client.Minecraft;

public final class ClientNet {

    public static void registerReceivers() {
        ClientPlayNetworking.registerGlobalReceiver(SlotsPacket.TYPE, (message, context) -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.execute(() -> ClientPacketHandler.onSlots(message.slots(), message.openMenu()));
        });
        ClientPlayNetworking.registerGlobalReceiver(NotifyPacket.TYPE, (message, context) -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.execute(() -> ClientPacketHandler.onNotify(message.message(), message.error()));
        });
        ClientPlayNetworking.registerGlobalReceiver(AmmoPacket.TYPE, (message, context) -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.execute(() -> com.hlsave.weapon.WeaponClient.setAmmo(message.arrows(), message.rockets()));
        });
    }

    public static void sendFire(int mode) {
        ClientPlayNetworking.send(new FirePacket(mode));
    }

    public static void sendUseMode(int mode) {
        ClientPlayNetworking.send(new UseModePacket(mode));
    }

    public static void sendHL1State(boolean active, float fallDamage) {
        ClientPlayNetworking.send(new HL1StatePacket(active, fallDamage));
    }

    public static void sendAction(Action action, String arg) {
        ClientPlayNetworking.send(new ActionPacket(action, arg == null ? "" : arg));
    }

    private ClientNet() {
    }
}
