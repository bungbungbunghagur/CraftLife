package com.hlsave.client;

import com.hlsave.data.Action;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Half-Life style death screen: red screen, press any key to respawn at the last save. */
public class HLDeathScreen extends Screen {

    private static final long RESEND_MS = 1000L;
    private long lastSent;

    public HLDeathScreen() {
        super(Component.empty());
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xFFFF0000);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        trigger();
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        trigger();
        return true;
    }

    private void trigger() {
        long now = System.currentTimeMillis();
        if (lastSent == 0L || now - lastSent >= RESEND_MS) {
            lastSent = now;
            HLActions.send(Action.RESPAWN_LAST, "");
        }
    }
}
