package com.hlsave.mixin;

import com.hlsave.movement.HL1Movement;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Inject(method = "setSprinting(Z)V", at = @At("HEAD"), cancellable = true)
    private void hlsave$noSprint(boolean sprinting, CallbackInfo ci) {
        if (sprinting && (Object) this instanceof Player player && HL1Movement.shouldApply(player)) {
            ci.cancel();
        }
    }
}
