package com.hlsave.game;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Pre-Beta 1.8 healing: food gives health directly and there is no hunger bar. */
public final class AlphaHealing {

    /** Health points healed by one item, in Minecraft health points (20 = full). */
    public static float healAmount(ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        switch (id) {
            case "golden_apple":
            case "enchanted_golden_apple":
                return 20.0F;
            case "mushroom_stew":
            case "rabbit_stew":
            case "suspicious_stew":
                return 10.0F;
            case "cooked_porkchop":
            case "cooked_beef":
            case "cooked_mutton":
            case "cooked_chicken":
            case "cooked_rabbit":
            case "pumpkin_pie":
                return 8.0F;
            case "bread":
            case "cooked_cod":
            case "cooked_salmon":
            case "baked_potato":
                return 5.0F;
            case "apple":
            case "carrot":
                return 4.0F;
            case "cake":
                return 3.0F;
            case "porkchop":
            case "beef":
            case "mutton":
            case "chicken":
            case "rabbit":
                return 3.0F;
            case "cod":
            case "salmon":
            case "tropical_fish":
            case "melon_slice":
            case "sweet_berries":
            case "glow_berries":
            case "rotten_flesh":
                return 2.0F;
            case "cookie":
            case "dried_kelp":
            case "spider_eye":
                return 1.0F;
            default:
                return 2.0F;
        }
    }

    private AlphaHealing() {
    }
}
