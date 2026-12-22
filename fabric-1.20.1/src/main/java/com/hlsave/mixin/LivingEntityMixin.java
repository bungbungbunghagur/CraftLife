package com.hlsave.mixin;

import com.hlsave.movement.HL1Movement;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "travel(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"), cancellable = true)
    private void hlsave$hl1Travel(Vec3 input, CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer player && player.input != null
                && HL1Movement.onTravel(player, input, player.input.jumping)) {
            ci.cancel();
        }
    }
}
