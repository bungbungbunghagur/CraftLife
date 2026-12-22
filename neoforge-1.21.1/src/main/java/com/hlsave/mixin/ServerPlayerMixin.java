package com.hlsave.mixin;

import com.hlsave.server.ServerEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Watches system chat messages for the scripted events that overwrite the save function. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {

    @Inject(method = "sendSystemMessage(Lnet/minecraft/network/chat/Component;Z)V", at = @At("HEAD"))
    private void hlsave$systemMessage(Component message, boolean actionBar, CallbackInfo ci) {
        if (!actionBar) {
            ServerEvents.onSystemMessage((ServerPlayer) (Object) this, message);
        }
    }
}
