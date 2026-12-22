package com.hlsave.server;

import com.hlsave.net.UseModes;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The client tells the server if the next block use is a place action or an interact
 * action. The mode stays for a short time so both hands of one key press use it.
 */
public final class ServerUseModes {

    private static final int TTL_TICKS = 10;
    private static final Map<UUID, Entry> MODES = new ConcurrentHashMap<>();

    public static void set(ServerPlayer player, int mode) {
        if (player == null) {
            return;
        }
        if (mode == UseModes.NONE) {
            MODES.remove(player.getUUID());
            return;
        }
        int now = player.getServer() != null ? player.getServer().getTickCount() : 0;
        MODES.put(player.getUUID(), new Entry(mode, now));
    }

    public static int get(ServerPlayer player) {
        if (player == null) {
            return UseModes.NONE;
        }
        Entry entry = MODES.get(player.getUUID());
        if (entry == null) {
            return UseModes.NONE;
        }
        int now = player.getServer() != null ? player.getServer().getTickCount() : 0;
        if (now - entry.tick > TTL_TICKS) {
            MODES.remove(player.getUUID());
            return UseModes.NONE;
        }
        return entry.mode;
    }

    public static void clear(ServerPlayer player) {
        if (player != null) {
            MODES.remove(player.getUUID());
        }
    }

    public static void clearAll() {
        MODES.clear();
    }

    private record Entry(int mode, int tick) {
    }

    private ServerUseModes() {
    }
}
