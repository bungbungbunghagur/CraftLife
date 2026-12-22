package com.hlsave.mixin;

import com.hlsave.movement.HL1Movement;
import net.minecraft.client.Camera;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Half-Life view roll on Fabric, where there is no camera event. */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    @Final
    private Quaternionf rotation;

    @Inject(method = "setRotation(FF)V", at = @At("TAIL"))
    private void hlsave$roll(float yaw, float pitch, CallbackInfo ci) {
        float roll = HL1Movement.getRoll();
        if (roll != 0.0F) {
            this.rotation.rotateZ((float) Math.toRadians(roll));
        }
    }
}
