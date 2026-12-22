package com.hlsave.mixin;

import com.hlsave.movement.HL1Movement;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stops vanilla auto-jump from setting the jump key while HL1 movement runs. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {

    @Inject(method = "updateAutoJump(FF)V", at = @At("HEAD"), cancellable = true)
    private void hlsave$noVanillaAutoJump(float forward, float strafe, CallbackInfo ci) {
        if ((Object) this instanceof Player player && HL1Movement.shouldApply(player)) {
            ci.cancel();
        }
    }
}
