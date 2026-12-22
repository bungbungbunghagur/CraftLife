package com.hlsave.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Food can only be eaten when the player is hurt, like in alpha and beta Minecraft. */
@Mixin(Player.class)
public abstract class FoodMixin {

    @Inject(method = "canEat(Z)Z", at = @At("HEAD"), cancellable = true)
    private void hlsave$canEatOnlyWhenHurt(boolean ignoreHunger, CallbackInfoReturnable<Boolean> cir) {
        Player player = (Player) (Object) this;
        cir.setReturnValue(player.getHealth() < player.getMaxHealth());
    }
}
