package com.hlsave.mixin;

import com.hlsave.client.HLControls;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @Inject(method = "startUseItem()V", at = @At("HEAD"))
    private void hlsave$beginPlace(CallbackInfo ci) {
        HLControls.beginPlace((Minecraft) (Object) this);
    }

    @Inject(method = "startUseItem()V", at = @At("RETURN"))
    private void hlsave$endPlace(CallbackInfo ci) {
        HLControls.endPlace();
    }

    @Redirect(method = "startUseItem()V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;interactAt(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/EntityHitResult;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult hlsave$placeSkipsEntityAt(MultiPlayerGameMode gameMode, Player player, Entity entity,
                                                        EntityHitResult hit, InteractionHand hand) {
        if (HLControls.isPlaceMode()) {
            return InteractionResult.PASS;
        }
        return gameMode.interactAt(player, entity, hit, hand);
    }

    @Redirect(method = "startUseItem()V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;interact(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult hlsave$placeSkipsEntity(MultiPlayerGameMode gameMode, Player player, Entity entity,
                                                      InteractionHand hand) {
        if (HLControls.isPlaceMode()) {
            return InteractionResult.PASS;
        }
        return gameMode.interact(player, entity, hand);
    }
}
