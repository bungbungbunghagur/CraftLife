package com.hlsave.mixin;

import com.hlsave.weapon.ExplosionPhysics;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Explosions and exploding fireworks hurt the player less and launch the player farther. */
@Mixin(Player.class)
public abstract class PlayerExplosionMixin {

    private static final ThreadLocal<Boolean> HLAVE_PROCESSING = ThreadLocal.withInitial(() -> false);

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void hlsave$explosionPhysics(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        Player player = (Player) (Object) this;
        if (player.level().isClientSide || HLAVE_PROCESSING.get()) {
            return;
        }
        if (source == null || !source.is(DamageTypeTags.IS_EXPLOSION)) {
            return;
        }
        HLAVE_PROCESSING.set(true);
        try {
            ExplosionPhysics.applyLaunch(player, source);
            cir.setReturnValue(player.hurt(source, amount * ExplosionPhysics.DAMAGE_MULTIPLIER));
        } finally {
            HLAVE_PROCESSING.set(false);
        }
    }
}
