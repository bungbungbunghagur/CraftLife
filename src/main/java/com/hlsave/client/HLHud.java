package com.hlsave.client;

import com.hlsave.HLConfig;
import com.hlsave.hev.HevHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;

/** Half-Life HUD, ported from the HEV Suit mod 1.20.1 (MIT licence, Valve art). */
public final class HLHud {

    public static void render(GuiGraphics graphics, Minecraft minecraft) {
        HevHud.render(graphics);
        if (HLConfig.SHOW_SPEEDOMETER.get()) {
            Player player = minecraft.player;
            if (player != null) {
                drawSpeedometer(graphics, player, minecraft);
            }
        }
    }

    private static void drawSpeedometer(GuiGraphics graphics, Player player, Minecraft minecraft) {
        double speed = Math.sqrt(player.getDeltaMovement().x * player.getDeltaMovement().x
                + player.getDeltaMovement().z * player.getDeltaMovement().z) * 20.0D;
        long units = Math.round(speed * 39.3701D);
        String text = "Speed: " + units + " u/s";
        int x = 5;
        int y = 5;
        graphics.fill(x - 2, y - 2, x + minecraft.font.width(text) + 2, y + 9, 0x66000000);
        graphics.drawString(minecraft.font, text, x, y, 0xFFFFFFFF, true);
    }

    private HLHud() {
    }
}
