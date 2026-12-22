package com.hlsave.client;

import com.hlsave.data.Action;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Half-Life style death screen: press any key to respawn at the last save. */
public class HLDeathScreen extends Screen {

    private boolean sent;

    public HLDeathScreen() {
        super(Component.literal("You have died"));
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
        graphics.fill(0, 0, this.width, this.height, 0xB8000000);
        graphics.drawCenteredString(this.font, Component.literal("You have died"), this.width / 2, this.height / 2 - 24, 0xFFFFB000);
        graphics.drawCenteredString(this.font, Component.literal("Press any key to respawn"), this.width / 2, this.height / 2 + 4, 0xFFFFFFFF);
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
        if (!sent) {
            sent = true;
            HLActions.send(Action.RESPAWN_LAST, "");
        }
    }
}
