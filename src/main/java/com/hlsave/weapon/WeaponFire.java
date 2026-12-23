package com.hlsave.weapon;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/** Server side instant bow and crossbow fire, like the Half-Life 1 weapons. */
public final class WeaponFire {

    private static final Map<UUID, Integer> LAST_SHOT_TICK = new ConcurrentHashMap<>();
    private static final int BOW_COOLDOWN_TICKS = 3;
    private static final int CROSSBOW_COOLDOWN_TICKS = 6;
    private static final int BOW_DAMAGE_SHOTS = 15;
    private static final int CROSSBOW_DAMAGE_ARROWS = 45;
    private static final int CROSSBOW_DAMAGE_ROCKETS = 3;

    /** mode 0 is the left click primary fire, mode 1 is the right click alt fire. */
    public static void fire(ServerPlayer player, int mode) {
        if (player == null || player.isDeadOrDying() || player.isSpectator()) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        boolean bow = WeaponAmmo.isBow(stack);
        boolean crossbow = WeaponAmmo.isCrossbow(stack);
        if (!bow && !crossbow) {
            return;
        }
        int tick = player.tickCount;
        Integer last = LAST_SHOT_TICK.get(player.getUUID());
        int cooldown = bow ? BOW_COOLDOWN_TICKS : CROSSBOW_COOLDOWN_TICKS;
        if (last != null && tick >= last && tick - last < cooldown) {
            return;
        }
        boolean alt = mode == 1;
        if (bow) {
            if (WeaponAmmo.getArrows(player) <= 0) {
                return;
            }
            WeaponAmmo.setArrows(player, WeaponAmmo.getArrows(player) - 1);
            shootArrow(player, 3.0F, false);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F,
                    0.9F + ThreadLocalRandom.current().nextFloat() * 0.2F);
            bumpDurability(stack, "hlsaveBowShots", BOW_DAMAGE_SHOTS);
        } else if (!alt) {
            if (WeaponAmmo.getArrows(player) <= 0) {
                return;
            }
            WeaponAmmo.setArrows(player, WeaponAmmo.getArrows(player) - 1);
            shootArrow(player, 3.15F, true);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.1F);
            bumpDurability(stack, "hlsaveCrossbowArrows", CROSSBOW_DAMAGE_ARROWS);
        } else {
            if (WeaponAmmo.getRockets(player) <= 0) {
                return;
            }
            WeaponAmmo.setRockets(player, WeaponAmmo.getRockets(player) - 1);
            shootRocket(player);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0F, 0.9F);
            bumpDurability(stack, "hlsaveCrossbowRockets", CROSSBOW_DAMAGE_ROCKETS);
        }
        LAST_SHOT_TICK.put(player.getUUID(), tick);
        player.swing(InteractionHand.MAIN_HAND);
        WeaponAmmo.sync(player, false);
    }

    public static void onLogout(ServerPlayer player) {
        if (player != null) {
            LAST_SHOT_TICK.remove(player.getUUID());
        }
    }

    private static void shootArrow(ServerPlayer player, float speed, boolean crossbow) {
        Level level = player.level();
        Arrow arrow = WeaponCompat.createArrow(level, player, crossbow);
        arrow.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
        arrow.setOwner(player);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setBaseDamage(crossbow ? 2.5 : 2.0);
        arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, speed, 0.5F);
        level.addFreshEntity(arrow);
    }

    private static void shootRocket(ServerPlayer player) {
        Level level = player.level();
        ItemStack rocketStack = WeaponCompat.createExplosiveFirework();
        FireworkRocketEntity rocket = new FireworkRocketEntity(level, rocketStack, player,
                player.getX(), player.getEyeY() - 0.15, player.getZ(), true);
        rocket.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.6F, 0.5F);
        level.addFreshEntity(rocket);
    }

    private static void bumpDurability(ItemStack stack, String key, int shotsPerDamage) {
        int count = WeaponCompat.getCounter(stack, key) + 1;
        if (count >= shotsPerDamage) {
            count = 0;
            int max = stack.getMaxDamage();
            if (max > 0) {
                int next = stack.getDamageValue() + 1;
                if (next >= max) {
                    stack.shrink(1);
                } else {
                    stack.setDamageValue(next);
                }
            }
        }
        WeaponCompat.setCounter(stack, key, count);
    }

    private WeaponFire() {
    }
}
