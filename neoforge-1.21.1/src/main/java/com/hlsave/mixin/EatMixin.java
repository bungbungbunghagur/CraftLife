package com.hlsave.mixin;

import com.hlsave.game.AlphaHealing;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Eating heals health directly, like in alpha and beta Minecraft. */
@Mixin(Player.class)
public abstract class EatMixin {

    @Inject(method = "eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"))
    private void hlsave$alphaEat(Level level, ItemStack stack, FoodProperties properties, CallbackInfoReturnable<ItemStack> cir) {
        if (!level.isClientSide()) {
            Player player = (Player) (Object) this;
            player.heal(AlphaHealing.healAmount(stack));
            FoodData food = player.getFoodData();
            food.setFoodLevel(20);
            food.setSaturation(0.0F);
            food.setExhaustion(0.0F);
        }
    }
}
