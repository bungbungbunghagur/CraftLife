package com.hlsave.mixin;

import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Removes hunger like in pre-Beta 1.8: the food bar stays full, food never drains,
 * starvation and natural regeneration are off. Peaceful slowly heals the player.
 */
@Mixin(FoodData.class)
public abstract class FoodDataMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void hlsave$alphaFoodTick(Player player, CallbackInfo ci) {
        FoodData self = (FoodData) (Object) this;
        self.setFoodLevel(20);
        self.setSaturation(0.0F);
        self.setExhaustion(0.0F);
        if (!player.level().isClientSide()
                && player.level().getDifficulty() == Difficulty.PEACEFUL
                && player.getHealth() < player.getMaxHealth()
                && player.tickCount % 20 == 0) {
            player.heal(1.0F);
        }
        ci.cancel();
    }

    @Inject(method = "addExhaustion", at = @At("HEAD"), cancellable = true)
    private void hlsave$noExhaustion(float amount, CallbackInfo ci) {
        ci.cancel();
    }
}
