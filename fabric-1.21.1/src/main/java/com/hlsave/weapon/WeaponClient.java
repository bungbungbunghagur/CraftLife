package com.hlsave.weapon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

/** Client side input and synced ammo counts for the bow and crossbow. */
public final class WeaponClient {

    public static final int MAX_ARROWS = WeaponAmmo.MAX_ARROWS;

    private static volatile int arrows;
    private static volatile int rockets;
    private static int autoCooldown;
    private static boolean lastUseDown;

    public static void setAmmo(int arrowCount, int rocketCount) {
        arrows = Math.max(0, Math.min(MAX_ARROWS, arrowCount));
        rockets = Math.max(0, rocketCount);
    }

    public static int getArrows() {
        return arrows;
    }

    public static int getRockets() {
        return rockets;
    }

    public static void reset() {
        arrows = 0;
        rockets = 0;
        autoCooldown = 0;
        lastUseDown = false;
    }

    public static boolean isBow(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof BowItem;
    }

    public static boolean isCrossbow(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof CrossbowItem;
    }

    public static boolean holdingWeapon(Minecraft minecraft) {
        return minecraft != null && minecraft.player != null
                && (isBow(minecraft.player.getMainHandItem()) || isCrossbow(minecraft.player.getMainHandItem()));
    }

    public static void primary(Minecraft minecraft) {
        if (holdingWeapon(minecraft)) {
            WeaponNet.sendFire(0);
            minecraft.player.swing(InteractionHand.MAIN_HAND);
        }
    }

    /** Right click fires at once. Holding it on a bow keeps firing automatically. */
    public static void tick(Minecraft minecraft) {
        if (minecraft == null || minecraft.player == null) {
            reset();
            return;
        }
        LocalPlayer player = minecraft.player;
        ItemStack stack = player.getMainHandItem();
        boolean bow = isBow(stack);
        boolean crossbow = isCrossbow(stack);
        boolean useDown = minecraft.screen == null && !player.isDeadOrDying() && minecraft.options.keyUse.isDown();
        if (bow || crossbow) {
            boolean pressed = useDown && !lastUseDown;
            if (bow && useDown) {
                if (pressed || autoCooldown <= 0) {
                    WeaponNet.sendFire(1);
                    player.swing(InteractionHand.MAIN_HAND);
                    autoCooldown = 3;
                } else {
                    autoCooldown--;
                }
            } else if (crossbow && pressed) {
                WeaponNet.sendFire(1);
                player.swing(InteractionHand.MAIN_HAND);
                autoCooldown = 0;
            } else {
                autoCooldown = 0;
            }
        } else {
            autoCooldown = 0;
        }
        lastUseDown = useDown;
    }

    private WeaponClient() {
    }
}
