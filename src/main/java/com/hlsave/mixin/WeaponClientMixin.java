package com.hlsave.mixin;

import com.hlsave.weapon.WeaponClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Left click fires the bow or crossbow; right click uses the alt fire. Vanilla bow charging is off. */
@Mixin(Minecraft.class)
public abstract class WeaponClientMixin {

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void hlsave$weaponUse(CallbackInfo ci) {
        if (WeaponClient.holdingWeapon((Minecraft) (Object) this)) {
            ci.cancel();
        }
    }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void hlsave$weaponAttack(CallbackInfoReturnable<Boolean> cir) {
        Minecraft minecraft = (Minecraft) (Object) this;
        if (WeaponClient.holdingWeapon(minecraft)) {
            WeaponClient.primary(minecraft);
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void hlsave$weaponContinueAttack(boolean leftClick, CallbackInfo ci) {
        if (leftClick && WeaponClient.holdingWeapon((Minecraft) (Object) this)) {
            ci.cancel();
        }
    }
}
