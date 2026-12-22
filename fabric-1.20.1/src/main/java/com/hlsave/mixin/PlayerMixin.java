package com.hlsave.mixin;

import com.hlsave.HLConfig;
import com.hlsave.client.HLControls;
import com.hlsave.movement.HL1Movement;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {

    @Inject(method = "jumpFromGround()V", at = @At("HEAD"), cancellable = true)
    private void hlsave$hl1Jump(CallbackInfo ci) {
        if ((Object) this instanceof Player player && HL1Movement.shouldApply(player)) {
            ci.cancel();
        }
    }

    @Inject(method = "maybeBackOffFromEdge(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/entity/MoverType;)Lnet/minecraft/world/phys/Vec3;",
            at = @At("HEAD"), cancellable = true)
    private void hlsave$hl1Edge(Vec3 delta, MoverType type, CallbackInfoReturnable<Vec3> cir) {
        if ((Object) this instanceof Player player && HLConfig.HL1_MOVEMENT.get() && !player.isSpectator()) {
            // No ledge stopping while crouched, on the client and on the server.
            cir.setReturnValue(delta);
        }
    }

    @Inject(method = "getDimensions(Lnet/minecraft/world/entity/Pose;)Lnet/minecraft/world/entity/EntityDimensions;",
            at = @At("HEAD"), cancellable = true)
    private void hlsave$hl1Dimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if (pose == Pose.CROUCHING && (Object) this instanceof Player player
                && HLConfig.HL1_MOVEMENT.get() && !player.isSpectator()) {
            // The new low height is the normal height for both the client and the server.
            cir.setReturnValue(HL1Movement.CROUCH_DIMENSIONS);
        }
    }

    @Inject(method = "getStandingEyeHeight(Lnet/minecraft/world/entity/Pose;Lnet/minecraft/world/entity/EntityDimensions;)F",
            at = @At("HEAD"), cancellable = true)
    private void hlsave$hl1EyeHeight(Pose pose, EntityDimensions dimensions, CallbackInfoReturnable<Float> cir) {
        if (pose == Pose.CROUCHING && (Object) this instanceof Player player
                && HLConfig.HL1_MOVEMENT.get() && !player.isSpectator()) {
            cir.setReturnValue(HL1Movement.CROUCH_EYE_HEIGHT);
        }
    }

    /** Crouching does not stop the interact key: interact mode ignores the sneak bypass. */
    @Inject(method = "isSecondaryUseActive()Z", at = @At("HEAD"), cancellable = true)
    private void hlsave$interactIgnoresCrouch(CallbackInfoReturnable<Boolean> cir) {
        if (HLControls.isInteractMode()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "updatePlayerPose()V", at = @At("TAIL"))
    private void hlsave$hl1CrouchPose(CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer player) {
            HL1Movement.updatePlayerPose(player);
        }
    }
}
