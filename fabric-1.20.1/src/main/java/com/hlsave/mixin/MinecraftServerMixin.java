package com.hlsave.mixin;

import com.hlsave.server.ServerEvents;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes every normal Minecraft world save also update the Half-Life autosave. */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {

    @Inject(method = "saveEverything(ZZZ)Z", at = @At("HEAD"))
    private void hlsave$vanillaSave(boolean flush, boolean save, boolean clear, CallbackInfoReturnable<Boolean> cir) {
        // Vanilla autosave and /save-all pass flush = true. A pause save passes false.
        if (flush) {
            ServerEvents.queueVanillaAutosave((MinecraftServer) (Object) this);
        }
    }
}
