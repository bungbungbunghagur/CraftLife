package com.hlsave.mixin;

import com.hlsave.net.UseModes;
import com.hlsave.server.ServerHL1;
import com.hlsave.server.ServerUseModes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** On the server: the E interact key works while crouching, since placing is on right mouse. */
@Mixin(Player.class)
public abstract class PlayerInteractMixin {

    @Inject(method = "isSecondaryUseActive()Z", at = @At("HEAD"), cancellable = true)
    private void hlsave$interactIgnoresCrouch(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerPlayer player
                && ServerUseModes.get(player) == UseModes.INTERACT) {
            cir.setReturnValue(false);
        }
    }

    /** On the server: while HL1 movement is active, the client sends the Half-Life fall damage. */
    @Inject(method = "causeFallDamage(FFLnet/minecraft/world/damagesource/DamageSource;)Z", at = @At("HEAD"), cancellable = true)
    private void hlsave$hl1FallDamage(float fallDistance, float multiplier, DamageSource source,
                                      CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerPlayer player && ServerHL1.isActive(player)) {
            cir.setReturnValue(false);
        }
    }
}
