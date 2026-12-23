package com.hlsave.client;

import com.hlsave.data.Action;
import com.hlsave.hev.HevEvents;
import com.hlsave.hev.HevHud;
import com.hlsave.movement.HL1Movement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class ClientEvents {

    public static void onClientTick(Minecraft minecraft) {
        HLControls.applyDefaultsOnce(minecraft);
        if (minecraft.player == null) {
            HL1Movement.reset();
            HLFlashlight.reset();
            com.hlsave.weapon.WeaponClient.reset();
            return;
        }
        HevEvents.tick(minecraft);
        HevHud.tick(minecraft);
        if (minecraft.player.isDeadOrDying()) {
            HL1Movement.reset();
            if (!(minecraft.screen instanceof HLDeathScreen)) {
                minecraft.setScreen(new HLDeathScreen());
            }
            return;
        }
        if (minecraft.screen instanceof HLDeathScreen) {
            minecraft.setScreen(null);
        }
        HLFlashlight.tick(minecraft);
        com.hlsave.weapon.WeaponClient.tick(minecraft);
        while (HLKeys.QUICKSAVE.consumeClick()) {
            ClientNet.sendAction(Action.QUICKSAVE, "");
        }
        while (HLKeys.QUICKLOAD.consumeClick()) {
            ClientNet.sendAction(Action.QUICKLOAD, "");
        }
        while (HLKeys.MENU.consumeClick()) {
            if (minecraft.screen == null) {
                ClientNet.sendAction(Action.LIST, "");
            }
        }
        while (HLKeys.INTERACT.consumeClick()) {
            if (minecraft.screen == null) {
                HLControls.startInteract(minecraft);
            }
        }
    }

    public static void onRenderGui(GuiGraphics graphics) {
        HLHud.render(graphics, Minecraft.getInstance());
    }

    private ClientEvents() {
    }
}
