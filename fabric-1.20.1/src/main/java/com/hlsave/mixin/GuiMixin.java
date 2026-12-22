package com.hlsave.mixin;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides the vanilla health, armor and hunger bars, like the HEV Suit resource pack. */
@Mixin(Gui.class)
public abstract class GuiMixin {

    @Inject(method = "renderPlayerHealth(Lnet/minecraft/client/gui/GuiGraphics;)V",
            at = @At("HEAD"), cancellable = true)
    private void hlsave$hidePlayerHealth(GuiGraphics graphics, CallbackInfo ci) {
        ci.cancel();
    }


}
