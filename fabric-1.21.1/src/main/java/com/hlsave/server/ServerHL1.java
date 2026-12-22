package com.hlsave.server;

import net.minecraft.server.level.ServerPlayer;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks players whose client is using Half-Life 1 movement. While active, the
 * vanilla fall damage is off and the client sends the Half-Life fall damage on landing.
 */
public final class ServerHL1 {

    private static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();

    public static void handle(ServerPlayer player, boolean active, float fallDamage) {
        if (player == null) {
            return;
        }
        UUID id = player.getUUID();
        if (!active) {
            ACTIVE.remove(id);
            player.resetFallDistance();
            return;
        }
        ACTIVE.add(id);
        if (fallDamage >= 0.0F) {
            player.resetFallDistance();
            if (fallDamage > 0.0F && !player.isDeadOrDying() && !player.isSpectator()) {
                player.hurt(player.damageSources().fall(), fallDamage);
            }
        }
    }

    public static boolean isActive(ServerPlayer player) {
        return player != null && ACTIVE.contains(player.getUUID());
    }

    public static void clear(ServerPlayer player) {
        if (player != null) {
            ACTIVE.remove(player.getUUID());
        }
    }

    public static void clearAll() {
        ACTIVE.clear();
    }

    private ServerHL1() {
    }
}
