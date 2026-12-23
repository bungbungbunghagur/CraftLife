package com.hlsave.weapon;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Players take less explosion damage but are launched farther, and higher after a mid-air crouch. */
public final class ExplosionPhysics {

    public static final float DAMAGE_MULTIPLIER = 0.5F;
    private static final double HORIZONTAL_PUSH = 0.9D;
    private static final double UP_PUSH = 0.6D;
    private static final double CROUCH_AIR_UP_PUSH = 1.05D;
    private static final int CROUCH_AIR_WINDOW_TICKS = 10;
    private static final Map<UUID, Integer> LAST_CROUCH_AIR_TICK = new ConcurrentHashMap<>();

    /** Remembers the last tick the player was crouching in the air before the blast. */
    public static void tickPlayer(ServerPlayer player) {
        if (player != null && player.isCrouching() && !player.onGround()) {
            LAST_CROUCH_AIR_TICK.put(player.getUUID(), player.tickCount);
        }
    }

    public static void onLogout(ServerPlayer player) {
        if (player != null) {
            LAST_CROUCH_AIR_TICK.remove(player.getUUID());
        }
    }

    private static boolean crouchedInAirBeforeBlast(Player player) {
        if (player.isCrouching() && !player.onGround()) {
            return true;
        }
        Integer last = LAST_CROUCH_AIR_TICK.get(player.getUUID());
        return last != null && player.tickCount >= last && player.tickCount - last <= CROUCH_AIR_WINDOW_TICKS;
    }

    public static void applyLaunch(Player player, DamageSource source) {
        if (player == null || player.level().isClientSide) {
            return;
        }
        Vec3 center = source == null ? null : source.getSourcePosition();
        if (center == null && source != null && source.getDirectEntity() != null) {
            center = source.getDirectEntity().position();
        }
        double dx = 0.0D;
        double dz = 0.0D;
        if (center != null) {
            dx = player.getX() - center.x;
            dz = player.getZ() - center.z;
        }
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 0.01D) {
            double yaw = Math.toRadians(player.getYRot());
            dx = Math.sin(yaw);
            dz = -Math.cos(yaw);
        } else {
            dx /= length;
            dz /= length;
        }
        double up = crouchedInAirBeforeBlast(player) ? CROUCH_AIR_UP_PUSH : UP_PUSH;
        Vec3 velocity = player.getDeltaMovement();
        player.setDeltaMovement(velocity.x + dx * HORIZONTAL_PUSH, velocity.y + up, velocity.z + dz * HORIZONTAL_PUSH);
        player.hurtMarked = true;
    }

    private ExplosionPhysics() {
    }
}
