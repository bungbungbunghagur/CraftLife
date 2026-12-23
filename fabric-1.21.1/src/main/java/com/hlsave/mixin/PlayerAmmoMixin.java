package com.hlsave.mixin;

import com.hlsave.weapon.WeaponAmmo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Saves and loads the shared arrow and rocket ammo pool with the player. */
@Mixin(Player.class)
public abstract class PlayerAmmoMixin {

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void hlsave$saveAmmo(CompoundTag tag, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player) {
            WeaponAmmo.save(player, tag);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void hlsave$loadAmmo(CompoundTag tag, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player) {
            WeaponAmmo.load(player, tag);
        }
    }
}
