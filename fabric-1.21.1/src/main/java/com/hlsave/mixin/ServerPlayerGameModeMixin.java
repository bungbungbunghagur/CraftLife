package com.hlsave.mixin;

import com.hlsave.net.UseModes;
import com.hlsave.server.ServerUseModes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** On the server: right mouse never opens blocks, and E interact never places blocks. */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {

    @Redirect(method = "useItemOn",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockState;useItemOn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/ItemInteractionResult;"))
    private ItemInteractionResult hlsave$placeSkipsBlock(BlockState state, ItemStack stack, Level level, Player player,
                                                         InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer && ServerUseModes.get(serverPlayer) == UseModes.PLACE) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        return state.useItemOn(stack, level, player, hand, hit);
    }

    @Redirect(method = "useItemOn",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockState;useWithoutItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult hlsave$placeSkipsDefault(BlockState state, Level level, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer && ServerUseModes.get(serverPlayer) == UseModes.PLACE) {
            return InteractionResult.PASS;
        }
        return state.useWithoutItem(level, player, hit);
    }

    @Redirect(method = "useItemOn",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult hlsave$interactSkipsItem(ItemStack stack, UseOnContext context) {
        if (context.getPlayer() instanceof ServerPlayer serverPlayer
                && ServerUseModes.get(serverPlayer) == UseModes.INTERACT) {
            return InteractionResult.PASS;
        }
        return stack.useOn(context);
    }
}
