package com.hlsave.weapon;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;

import java.util.List;

/** Version-specific item data and projectile helpers for 1.21.1. */
public final class WeaponCompat {

    private static final String INIT_KEY = "hlsaveWeaponInit";

    public static boolean hasInit(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBoolean(INIT_KEY);
    }

    public static void markInit(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(INIT_KEY, true));
    }

    public static int getCounter(ItemStack stack, String key) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : data.copyTag().getInt(key);
    }

    public static void setCounter(ItemStack stack, String key, int value) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(key, value));
    }

    public static boolean isExplodingFirework(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(Items.FIREWORK_ROCKET)) {
            return false;
        }
        Fireworks fireworks = stack.get(DataComponents.FIREWORKS);
        return fireworks != null && !fireworks.explosions().isEmpty();
    }

    public static ItemStack createExplosiveFirework() {
        ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET);
        FireworkExplosion explosion = new FireworkExplosion(
                FireworkExplosion.Shape.LARGE_BALL,
                IntList.of(0xFFAA00),
                IntList.of(),
                true,
                true);
        stack.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(explosion)));
        return stack;
    }

    public static Arrow createArrow(Level level, Player player, boolean crossbow) {
        ItemStack weapon = new ItemStack(crossbow ? Items.CROSSBOW : Items.BOW);
        Arrow arrow = new Arrow(level, player, new ItemStack(Items.ARROW), weapon);
        arrow.setCritArrow(!crossbow);
        return arrow;
    }

    private WeaponCompat() {
    }
}
