package com.hlsave.client;

import com.hlsave.data.SlotInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.List;

public final class ClientPacketHandler {

    public static void onSlots(List<SlotInfo> slots, boolean openMenu) {
        ClientSaveData.set(slots);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof SaveMenuScreen screen) {
            screen.updateSlots(slots);
        } else if (openMenu && minecraft.player != null) {
            minecraft.setScreen(new SaveMenuScreen());
        }
    }

    public static void onNotify(String message, boolean error) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        minecraft.player.displayClientMessage(
                Component.literal(message).withStyle(error ? ChatFormatting.RED : ChatFormatting.GRAY), true);
        minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, error ? 0.6F : 1.4F);
    }

    public static void onAmmo(int arrows, int rockets) {
        com.hlsave.weapon.WeaponClient.setAmmo(arrows, rockets);
    }

    private ClientPacketHandler() {
    }
}
