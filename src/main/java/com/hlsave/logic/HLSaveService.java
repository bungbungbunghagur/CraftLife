package com.hlsave.logic;

import com.hlsave.HLConfig;
import com.hlsave.data.Action;
import com.hlsave.data.SaveIndex;
import com.hlsave.data.SlotInfo;
import com.hlsave.net.NetworkHandler;
import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The save system itself: quick save, quick load, autosave and named slots.
 */
public final class HLSaveService {

    public static final String ID_QUICK = "quick";
    public static final String ID_AUTO = "auto";

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<UUID, SaveIndex> CACHE = new HashMap<>();
    private static final Set<UUID> LOADING = new HashSet<>();
    private static final Set<UUID> SKIP_DIMENSION_AUTOSAVE = new HashSet<>();
    private static final Map<UUID, PendingRespawnLoad> PENDING_RESPAWN_LOAD = new HashMap<>();

    public record Result(boolean ok, String message) {
        public static Result ok(String message) {
            return new Result(true, message);
        }

        public static Result fail(String message) {
            return new Result(false, message);
        }
    }

    private record PendingRespawnLoad(String id, String label, int readyTick) {
    }

    public static Result handleAction(ServerPlayer player, Action action, String arg) {
        switch (action) {
            case QUICKSAVE:
                return quicksave(player);
            case QUICKLOAD:
                return quickload(player);
            case LIST:
                NetworkHandler.sendSlots(player, list(player), true);
                return new Result(true, null);
            case SAVE:
                return saveSlot(player, arg);
            case LOAD:
                return loadSlot(player, arg);
            case DELETE:
                return deleteSlot(player, arg);
            case RESPAWN_LAST:
                return respawnAtLatestSave(player);
            default:
                return Result.fail("Unknown action");
        }
    }

    /**
     * Half-Life death: the client asks for the newest save and does the normal respawn.
     * This queues the newest save; it is loaded on a later tick, after the respawn.
     * A quick save is used when it is newer than the last autosave, otherwise the autosave is loaded.
     */
    public static Result respawnAtLatestSave(ServerPlayer player) {
        SaveIndex index = index(player);
        SlotInfo quick = index.byId(ID_QUICK);
        SlotInfo auto = index.byId(ID_AUTO);
        SlotInfo chosen = newest(quick, auto);
        if (chosen != null && chosen.health() <= 0.0F) {
            // A save made while the player was dead must not be used to respawn when there
            // is an older save with the player alive.
            SlotInfo alive = newest(isAlive(quick) ? quick : null, isAlive(auto) ? auto : null);
            if (alive != null) {
                chosen = alive;
            }
        }
        String id = null;
        String label = null;
        if (chosen != null) {
            id = chosen.id();
            label = SlotInfo.KIND_QUICK.equals(chosen.kind()) ? "Quick save" : "Autosave";
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return Result.fail("No server");
        }
        if (id != null) {
            // The client does the normal respawn. On 1.20.1 wait two ticks so the respawn
            // packet and its teleport are done before this load teleports the player.
            PENDING_RESPAWN_LOAD.put(player.getUUID(), new PendingRespawnLoad(id, label, server.getTickCount() + 2));
        }
        return Result.ok(null);
    }

    private static boolean isAlive(SlotInfo slot) {
        return slot != null && slot.health() > 0.0F;
    }

    private static SlotInfo newest(SlotInfo a, SlotInfo b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return a.timestamp() >= b.timestamp() ? a : b;
    }

    /** True when the player has a save load that waits for the respawn to finish. */
    public static boolean hasPendingRespawnLoad(UUID playerId) {
        return PENDING_RESPAWN_LOAD.containsKey(playerId);
    }

    /**
     * Loads the newest save after the player respawned. This runs on the server tick after
     * the respawn, so the respawn has finished before the save is loaded.
     * Returns the players whose save was loaded on this tick.
     */
    public static Set<UUID> tickPendingRespawnLoads(MinecraftServer server) {
        if (PENDING_RESPAWN_LOAD.isEmpty()) {
            return Set.of();
        }
        Set<UUID> loaded = new HashSet<>();
        int tick = server.getTickCount();
        for (UUID playerId : new ArrayList<>(PENDING_RESPAWN_LOAD.keySet())) {
            PendingRespawnLoad pending = PENDING_RESPAWN_LOAD.get(playerId);
            if (pending == null || tick < pending.readyTick()) {
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null) {
                PENDING_RESPAWN_LOAD.remove(playerId);
                continue;
            }
            if (player.isDeadOrDying() || player.isRemoved() || !player.isAlive()) {
                // The normal respawn can take a tick or two. Drop an old request that never respawned.
                if (tick > pending.readyTick() + 20) {
                    PENDING_RESPAWN_LOAD.remove(playerId);
                }
                continue;
            }
            // 1.20.1: a player swap can leave the connection on the old dead player, which
            // makes the player a ghost (cannot mine, no chunks, still dead). Point the
            // connection at the live player before the save is loaded.
            if (player.connection != null && player.connection.player != player) {
                player.connection.player = player;
            }
            PENDING_RESPAWN_LOAD.remove(playerId);
            Result result;
            try {
                result = load(player, pending.id(), pending.label());
            } catch (RuntimeException exception) {
                LOGGER.error("Could not load the save after respawn", exception);
                continue;
            }
            if (result.ok()) {
                loaded.add(playerId);
            } else if (result.message() != null) {
                LOGGER.warn("Could not load the save after respawn: {}", result.message());
            }
        }
        return loaded;
    }

    public static SaveIndex index(ServerPlayer player) {
        return CACHE.computeIfAbsent(player.getUUID(), id -> SaveStorage.loadIndex(player.server, id));
    }

    public static boolean isLoading(Player player) {
        return LOADING.contains(player.getUUID());
    }

    /**
     * A load moves the player to another dimension. That must not count as a level transition,
     * so the next detected dimension change of this player is ignored.
     */
    public static boolean consumeDimensionAutosaveSkip(UUID playerId) {
        return SKIP_DIMENSION_AUTOSAVE.remove(playerId);
    }

    /**
     * Copies the player and, when enabled, the whole loaded world into one save tag.
     */
    public static CompoundTag capture(ServerPlayer player) {
        CompoundTag tag = PlayerSnapshot.capture(player);
        if (HLConfig.SNAPSHOT_WORLD.get() && player.level() instanceof ServerLevel level) {
            try {
                tag.put("World", WorldSnapshot.capture(level, player));
            } catch (Exception exception) {
                LOGGER.error("Could not copy the world into the save", exception);
            }
        }
        return tag;
    }

    /** True on a multiplayer server. Half-Life autosaves and quicksaves are off there. */
    public static boolean isServer(MinecraftServer server) {
        return server != null && !server.isSingleplayer();
    }

    /** Removes the Half-Life autosave and quicksave of a player on a server. */
    public static void removeServerSaves(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (!isServer(server)) {
            return;
        }
        SaveIndex index = index(player);
        boolean had = index.byId(ID_QUICK) != null || index.byId(ID_AUTO) != null;
        index.remove(ID_QUICK);
        index.remove(ID_AUTO);
        SaveStorage.deleteSlot(server, player.getUUID(), ID_QUICK);
        SaveStorage.deleteSlot(server, player.getUUID(), ID_AUTO);
        if (had) {
            SaveStorage.saveIndex(server, player.getUUID(), index);
        }
    }

    /** True when a scripted event (Null or CROWNED) has overwritten the save function. */
    public static boolean isSaveOverwritten(ServerPlayer player) {
        return index(player).saveOverwritten;
    }

    /** Stops Half-Life autosaves and quicksaves for this player and removes the old ones. */
    public static void markSaveOverwritten(ServerPlayer player) {
        SaveIndex index = index(player);
        if (index.saveOverwritten) {
            return;
        }
        index.saveOverwritten = true;
        index.remove(ID_QUICK);
        index.remove(ID_AUTO);
        MinecraftServer server = player.getServer();
        if (server != null) {
            SaveStorage.deleteSlot(server, player.getUUID(), ID_QUICK);
            SaveStorage.deleteSlot(server, player.getUUID(), ID_AUTO);
            SaveStorage.saveIndex(server, player.getUUID(), index);
            NetworkHandler.sendSlots(player, list(player));
        }
    }

    public static Result quicksave(ServerPlayer player) {
        if (isLoading(player)) {
            return Result.fail("A load is in progress");
        }
        if (isServer(player.getServer())) {
            return Result.fail("Half-Life saves are off on servers");
        }
        if (isSaveOverwritten(player)) {
            return Result.fail("ERROR: save function overwritten");
        }
        if (player.isDeadOrDying() || player.getHealth() <= 0.0F) {
            return Result.fail("You cannot save while you are dead");
        }
        store(player, ID_QUICK, "Quick Save", SlotInfo.KIND_QUICK, "Quick saved");
        return Result.ok(null);
    }

    public static Result quickload(ServerPlayer player) {
        if (index(player).byId(ID_QUICK) == null) {
            return Result.fail("There is no quick save yet");
        }
        return load(player, ID_QUICK, "Quick save");
    }

    /** True when this player has no autosave yet, so a new world gets one on first join. */
    public static boolean needsInitialAutosave(ServerPlayer player) {
        return !isServer(player.getServer()) && !isSaveOverwritten(player)
                && index(player).byId(ID_AUTO) == null;
    }

    public static void autosave(ServerPlayer player) {
        if (isServer(player.getServer()) || isSaveOverwritten(player)) {
            return;
        }
        if (isLoading(player) || player.isDeadOrDying() || player.getHealth() <= 0.0F) {
            // A save of a dead player would bring the player back dead on load.
            return;
        }
        store(player, ID_AUTO, "Autosave", SlotInfo.KIND_AUTO, "Autosaved");
    }

    public static Result saveSlot(ServerPlayer player, String name) {
        if (isLoading(player)) {
            return Result.fail("A load is in progress");
        }
        if (player.isDeadOrDying() || player.getHealth() <= 0.0F) {
            return Result.fail("You cannot save while you are dead");
        }
        SaveIndex index = index(player);
        int max = HLConfig.MAX_MANUAL_SAVES.get();
        if (index.countManual() >= max) {
            return Result.fail("All " + max + " save slots are full");
        }
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty()) {
            clean = "Save " + (index.countManual() + 1);
        }
        if (clean.length() > 32) {
            clean = clean.substring(0, 32);
        }
        String id = "m" + index.nextManualId++;
        store(player, id, clean, SlotInfo.KIND_MANUAL, null);
        return Result.ok("Saved: " + clean);
    }

    private static void store(ServerPlayer player, String id, String name, String kind, String notice) {
        CompoundTag data = capture(player);
        UUID playerId = player.getUUID();
        SaveStorage.saveSlot(player.server, playerId, id, data);

        SaveIndex index = index(player);
        index.put(SlotInfo.of(id, kind, name, data));
        SaveStorage.saveIndex(player.server, playerId, index);

        if (notice != null && HLConfig.SHOW_MESSAGES.get()) {
            NetworkHandler.notify(player, notice, false);
        }
        NetworkHandler.sendSlots(player, list(player));
    }

    public static Result loadSlot(ServerPlayer player, String arg) {
        SlotInfo slot = find(player, arg);
        if (slot == null) {
            return Result.fail("There is no save called '" + arg + "'");
        }
        return load(player, slot.id(), slot.name());
    }

    private static SlotInfo find(ServerPlayer player, String arg) {
        if (arg == null || arg.isEmpty()) {
            return null;
        }
        SaveIndex index = index(player);
        for (SlotInfo slot : index.slots) {
            if (slot.id().equalsIgnoreCase(arg)) {
                return slot;
            }
        }
        for (SlotInfo slot : index.slots) {
            if (slot.name().equalsIgnoreCase(arg)) {
                return slot;
            }
        }
        return null;
    }

    public static Result deleteSlot(ServerPlayer player, String id) {
        SaveIndex index = index(player);
        SlotInfo slot = find(player, id);
        if (slot == null || !SlotInfo.KIND_MANUAL.equals(slot.kind())) {
            return Result.fail("Only named saves can be deleted");
        }
        index.remove(slot.id());
        SaveStorage.deleteSlot(player.server, player.getUUID(), slot.id());
        SaveStorage.saveIndex(player.server, player.getUUID(), index);
        NetworkHandler.sendSlots(player, list(player));
        return Result.ok("Deleted: " + slot.name());
    }

    public static Result load(ServerPlayer player, String id, String label) {
        if (player.isDeadOrDying()) {
            return Result.fail("You cannot load while you are dead");
        }
        CompoundTag tag = SaveStorage.loadSlot(player.server, player.getUUID(), id);
        if (tag == null) {
            return Result.fail("The save file is missing");
        }
        LOADING.add(player.getUUID());
        boolean skipAuto = !player.level().dimension().location().toString().equals(tag.getString("Dimension"));
        if (skipAuto) {
            // A load that moves the player to another dimension is not a level transition.
            SKIP_DIMENSION_AUTOSAVE.add(player.getUUID());
        }
        try {
            if (HLConfig.RESTORE_WORLD.get() && !WorldSnapshot.apply(player.server, tag)) {
                if (skipAuto) {
                    SKIP_DIMENSION_AUTOSAVE.remove(player.getUUID());
                }
                return Result.fail("Cannot load: the saved dimension does not exist");
            }
            if (!PlayerSnapshot.apply(player, tag)) {
                if (skipAuto) {
                    SKIP_DIMENSION_AUTOSAVE.remove(player.getUUID());
                }
                return Result.fail("Cannot load: the saved dimension does not exist");
            }
            if (HLConfig.SHOW_MESSAGES.get()) {
                NetworkHandler.notify(player, "Loaded " + label.toLowerCase(Locale.ROOT), false);
            }
            return Result.ok(null);
        } catch (RuntimeException exception) {
            if (skipAuto) {
                SKIP_DIMENSION_AUTOSAVE.remove(player.getUUID());
            }
            throw exception;
        } finally {
            LOADING.remove(player.getUUID());
        }
    }

    public static List<SlotInfo> list(ServerPlayer player) {
        return new ArrayList<>(index(player).slots);
    }

    public static void onLogout(ServerPlayer player) {
        UUID playerId = player.getUUID();
        CACHE.remove(playerId);
        LOADING.remove(playerId);
        SKIP_DIMENSION_AUTOSAVE.remove(playerId);
        PENDING_RESPAWN_LOAD.remove(playerId);
    }

    public static void flushAll(MinecraftServer server) {
        CACHE.clear();
        LOADING.clear();
        SKIP_DIMENSION_AUTOSAVE.clear();
        PENDING_RESPAWN_LOAD.clear();
        WorldSnapshot.clearPending();
    }

    private HLSaveService() {
    }
}
