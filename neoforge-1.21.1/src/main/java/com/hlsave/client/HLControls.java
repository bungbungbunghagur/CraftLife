package com.hlsave.client;

import com.hlsave.net.NetworkHandler;
import com.hlsave.net.UseModes;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;

/**
 * GoldSrc default controls and the split between interact (E) and place block (right mouse).
 */
public final class HLControls {

    private static int mode = UseModes.NONE;
    private static boolean defaultsApplied;

    public static int getMode() {
        return mode;
    }

    public static boolean isPlaceMode() {
        return mode == UseModes.PLACE;
    }

    public static boolean isInteractMode() {
        return mode == UseModes.INTERACT;
    }

    /** Forces the Half-Life 1 default keys once, after the options file is loaded. */
    public static void applyDefaultsOnce(Minecraft minecraft) {
        if (defaultsApplied || minecraft == null || minecraft.options == null) {
            return;
        }
        defaultsApplied = true;
        Options options = minecraft.options;
        set(options.keyUp, key(GLFW.GLFW_KEY_W));
        set(options.keyDown, key(GLFW.GLFW_KEY_S));
        set(options.keyLeft, key(GLFW.GLFW_KEY_A));
        set(options.keyRight, key(GLFW.GLFW_KEY_D));
        set(options.keyJump, key(GLFW.GLFW_KEY_SPACE));
        set(options.keyShift, key(GLFW.GLFW_KEY_LEFT_CONTROL));
        set(options.keySprint, key(GLFW.GLFW_KEY_LEFT_SHIFT));
        set(options.keyUse, mouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
        set(options.keyAttack, mouse(GLFW.GLFW_MOUSE_BUTTON_LEFT));
        set(options.keyPickItem, mouse(GLFW.GLFW_MOUSE_BUTTON_MIDDLE));
        set(options.keyInventory, key(GLFW.GLFW_KEY_I));
        set(options.keyDrop, key(GLFW.GLFW_KEY_G));
        set(HLKeys.INTERACT, key(GLFW.GLFW_KEY_E));
        set(HLKeys.FLASHLIGHT, key(GLFW.GLFW_KEY_F));
        options.save();
    }

    private static InputConstants.Key key(int code) {
        return InputConstants.Type.KEYSYM.getOrCreate(code);
    }

    private static InputConstants.Key mouse(int button) {
        return InputConstants.Type.MOUSE.getOrCreate(button);
    }

    private static void set(KeyMapping mapping, InputConstants.Key key) {
        mapping.setKeyModifierAndCode(KeyModifier.NONE, key);
    }

    /** Called from Minecraft.startUseItem: the right mouse button places blocks and uses items. */
    public static void beginPlace(Minecraft minecraft) {
        mode = UseModes.PLACE;
        if (minecraft != null && minecraft.gameMode != null && minecraft.player != null
                && minecraft.hitResult instanceof BlockHitResult
                && !minecraft.gameMode.isDestroying() && !minecraft.player.isHandsBusy()) {
            NetworkHandler.sendUseMode(UseModes.PLACE);
        }
    }

    public static void endPlace() {
        if (mode == UseModes.PLACE) {
            mode = UseModes.NONE;
        }
    }

    /** Called by the interact key: interacts with blocks and entities, but never places a block. */
    public static void startInteract(Minecraft minecraft) {
        if (minecraft == null || minecraft.gameMode == null || minecraft.player == null
                || minecraft.level == null || minecraft.hitResult == null) {
            return;
        }
        if (minecraft.gameMode.isDestroying() || minecraft.player.isHandsBusy()) {
            return;
        }
        if (minecraft.hitResult.getType() == HitResult.Type.ENTITY) {
            mode = UseModes.INTERACT;
            NetworkHandler.sendUseMode(UseModes.INTERACT);
            try {
                interactEntity(minecraft);
            } finally {
                if (mode == UseModes.INTERACT) {
                    mode = UseModes.NONE;
                }
            }
        } else if (minecraft.hitResult.getType() == HitResult.Type.BLOCK) {
            interactBlock(minecraft);
        }
    }

    private static void interactEntity(Minecraft minecraft) {
        EntityHitResult hit = (EntityHitResult) minecraft.hitResult;
        Entity entity = hit.getEntity();
        if (!minecraft.level.getWorldBorder().isWithinBounds(entity.blockPosition())) {
            return;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = minecraft.player.getItemInHand(hand);
            if (!stack.isItemEnabled(minecraft.level.enabledFeatures())) {
                return;
            }
            InteractionResult result = minecraft.gameMode.interactAt(minecraft.player, entity, hit, hand);
            if (!result.consumesAction()) {
                result = minecraft.gameMode.interact(minecraft.player, entity, hand);
            }
            if (result.consumesAction()) {
                if (result.shouldSwing()) {
                    minecraft.player.swing(hand);
                }
                return;
            }
        }
    }

    private static void interactBlock(Minecraft minecraft) {
        BlockHitResult hit = (BlockHitResult) minecraft.hitResult;
        NetworkHandler.sendUseMode(UseModes.INTERACT);
        mode = UseModes.INTERACT;
        try {
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack stack = minecraft.player.getItemInHand(hand);
                if (!stack.isItemEnabled(minecraft.level.enabledFeatures())) {
                    return;
                }
                int count = stack.getCount();
                InteractionResult result = minecraft.gameMode.useItemOn(minecraft.player, hand, hit);
                if (result.consumesAction()) {
                    if (result.shouldSwing()) {
                        minecraft.player.swing(hand);
                        if (!stack.isEmpty() && stack.getCount() != count) {
                            minecraft.gameRenderer.itemInHandRenderer.itemUsed(hand);
                        }
                    }
                    return;
                }
                if (result == InteractionResult.FAIL) {
                    return;
                }
            }
        } finally {
            if (mode == UseModes.INTERACT) {
                mode = UseModes.NONE;
            }
        }
    }

    private HLControls() {
    }
}
