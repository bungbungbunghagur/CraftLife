package com.hlsave.weapon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Version-specific item data and projectile helpers for 1.20.1. */
public final class WeaponCompat {

    private static final String INIT_KEY = "hlsaveWeaponInit";

    public static boolean hasInit(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(INIT_KEY);
    }

    public static void markInit(ItemStack stack) {
        stack.getOrCreateTag().putBoolean(INIT_KEY, true);
    }

    public static int getCounter(ItemStack stack, String key) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(key);
    }

    public static void setCounter(ItemStack stack, String key, int value) {
        stack.getOrCreateTag().putInt(key, value);
    }

    public static boolean isExplodingFirework(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(Items.FIREWORK_ROCKET)) {
            return false;
        }
        CompoundTag fireworks = stack.getTagElement("Fireworks");
        if (fireworks == null) {
            return false;
        }
        ListTag explosions = fireworks.getList("Explosions", 10);
        return !explosions.isEmpty();
    }

    public static ItemStack createExplosiveFirework() {
        ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET);
        CompoundTag fireworks = new CompoundTag();
        fireworks.putByte("Flight", (byte) 1);
        CompoundTag explosion = new CompoundTag();
        explosion.putByte("Type", (byte) 1);
        explosion.putBoolean("Trail", true);
        explosion.putBoolean("Flicker", true);
        ListTag colors = new ListTag();
        colors.add(IntTag.valueOf(0xFFAA00));
        explosion.put("Colors", colors);
        ListTag explosions = new ListTag();
        explosions.add(explosion);
        fireworks.put("Explosions", explosions);
        stack.getOrCreateTag().put("Fireworks", fireworks);
        return stack;
    }

    public static Arrow createArrow(Level level, Player player, boolean crossbow) {
        Arrow arrow = new Arrow(level, player);
        if (crossbow) {
            arrow.setShotFromCrossbow(true);
            arrow.setCritArrow(false);
        } else {
            arrow.setCritArrow(true);
        }
        return arrow;
    }

    private WeaponCompat() {
    }
}
