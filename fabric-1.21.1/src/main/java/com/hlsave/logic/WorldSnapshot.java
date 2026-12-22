package com.hlsave.logic;

import com.hlsave.HLConfig;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.boss.EnderDragonPart;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * A copy of the whole loaded world in one dimension: every chunk that is loaded around the players,
 * the spawn area and the chunks kept loaded on purpose, with their blocks, block entities and
 * entities. A load puts all of it back, so no part of the world stays changed after the save.
 * <p>
 * A saved chunk that is not loaded at the time of a load is put back the moment the game loads that
 * chunk, so a long load never freezes the game and no area is left changed.
 */
public final class WorldSnapshot {

    public static final int FORMAT = 3;
    private static final String TAG_WORLD = "World";
    private static final int SPAWN_CHUNKS = 12;
    private static final int SPAWN_BUDGET = 16;

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Saved chunks that wait for the game to load them, per dimension. */
    private static final Map<ResourceLocation, Map<Long, CompoundTag>> WAITING = new HashMap<>();

    /** Chunks whose entities go back one tick after the chunk, because the game indexes them late. */
    private static final Deque<PendingEntities> ENTITIES = new ArrayDeque<>();

    private record PendingEntities(ServerLevel level, CompoundTag chunk) {
    }

    public static CompoundTag capture(ServerLevel level, ServerPlayer player) {
        Set<Long> keys = collectChunks(level);
        boolean captureEntities = HLConfig.SNAPSHOT_ENTITIES.get();
        Map<Long, ListTag> entities = collectEntities(level, keys);

        CompoundTag tag = new CompoundTag();
        tag.putInt("Format", FORMAT);
        tag.putString("Dimension", level.dimension().location().toString());
        tag.putBoolean("CaptureEntities", captureEntities);

        ListTag chunks = new ListTag();
        for (long key : keys) {
            int chunkX = ChunkPos.getX(key);
            int chunkZ = ChunkPos.getZ(key);
            LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
            if (chunk == null) {
                continue;
            }
            try {
                CompoundTag chunkTag = ChunkSnapshot.capture(level, chunk);
                if (captureEntities) {
                    // Always write the list, even when it is empty. A load then knows that this chunk
                    // had no entities at the save, and removes whatever was left there since.
                    ListTag list = entities.get(key);
                    chunkTag.put("Entities", list == null ? new ListTag() : list);
                }
                chunks.add(chunkTag);
            } catch (Exception exception) {
                LOGGER.error("Could not copy the chunk {} {} into the save", chunkX, chunkZ, exception);
            }
        }
        tag.put("Chunks", chunks);
        tag.putInt("ChunkCount", chunks.size());
        return tag;
    }

    /**
     * Puts the saved world back. Loaded chunks go back at once. The other chunks go back when the
     * game loads them. Returns false when the saved dimension no longer exists.
     */
    public static boolean apply(MinecraftServer server, CompoundTag playerTag) {
        clearPending();
        if (!playerTag.contains(TAG_WORLD, Tag.TAG_COMPOUND)) {
            return true;
        }
        CompoundTag tag = playerTag.getCompound(TAG_WORLD);
        ResourceLocation dimensionId;
        try {
            dimensionId = ResourceLocation.parse(tag.getString("Dimension"));
        } catch (Exception exception) {
            return false;
        }
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, dimensionId));
        if (level == null) {
            return false;
        }

        ListTag chunks = tag.getList("Chunks", Tag.TAG_COMPOUND);
        int waiting = 0;
        for (int i = 0; i < chunks.size(); i++) {
            CompoundTag chunkTag = chunks.getCompound(i);
            int chunkX = chunkTag.getInt("X");
            int chunkZ = chunkTag.getInt("Z");
            if (level.getChunkSource().getChunkNow(chunkX, chunkZ) != null) {
                try {
                    restoreChunk(level, chunkTag);
                } catch (Exception exception) {
                    LOGGER.error("Could not restore the chunk {} {} of {}", chunkX, chunkZ, dimensionId, exception);
                }
            } else {
                WAITING.computeIfAbsent(dimensionId, key -> new HashMap<>())
                        .put(ChunkPos.asLong(chunkX, chunkZ), chunkTag.copy());
                waiting++;
            }
        }
        if (waiting > 0) {
            LOGGER.info("{} chunks of the saved world in {} will be restored when the game loads them",
                    waiting, dimensionId);
        }
        return true;
    }

    /**
     * Puts back the chunks that the game has loaded since the last tick, and puts the entities of
     * the chunks restored one tick ago. Entities wait one tick because the game indexes them after
     * the entity section of their chunk loads.
     */
    public static void tick(MinecraftServer server) {
        int spawnBudget = SPAWN_BUDGET;
        while (spawnBudget > 0 && !ENTITIES.isEmpty()) {
            PendingEntities pending = ENTITIES.poll();
            spawnBudget--;
            if (pending.level().getServer() != server) {
                continue;
            }
            try {
                restoreEntities(pending.level(), pending.chunk());
            } catch (Exception exception) {
                LOGGER.error("Could not bring back the saved entities of a chunk", exception);
            }
        }
        restoreWaiting(server);
    }

    private static void restoreWaiting(MinecraftServer server) {
        if (WAITING.isEmpty()) {
            return;
        }
        int budget = SPAWN_BUDGET * 8;
        for (Map.Entry<ResourceLocation, Map<Long, CompoundTag>> dimension : WAITING.entrySet()) {
            ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension.getKey()));
            if (level == null) {
                dimension.getValue().clear();
                continue;
            }
            Iterator<Map.Entry<Long, CompoundTag>> chunks = dimension.getValue().entrySet().iterator();
            while (chunks.hasNext() && budget > 0) {
                Map.Entry<Long, CompoundTag> entry = chunks.next();
                budget--;
                long key = entry.getKey();
                int chunkX = ChunkPos.getX(key);
                int chunkZ = ChunkPos.getZ(key);
                if (level.getChunkSource().getChunkNow(chunkX, chunkZ) == null) {
                    continue;
                }
                chunks.remove();
                try {
                    restoreChunk(level, entry.getValue());
                } catch (Exception exception) {
                    LOGGER.error("Could not restore the saved chunk {} {}", chunkX, chunkZ, exception);
                }
            }
        }
        WAITING.entrySet().removeIf(dimension -> dimension.getValue().isEmpty());
    }

    public static void clearPending() {
        WAITING.clear();
        ENTITIES.clear();
    }

    private static Set<Long> collectChunks(ServerLevel level) {
        Set<Long> keys = new LinkedHashSet<>();
        int cap = HLConfig.MAX_SNAPSHOT_CHUNKS.get();
        int radius = Math.max(1, level.getServer().getPlayerList().getViewDistance()) + 1;

        for (ServerPlayer other : level.players()) {
            ChunkPos pos = other.chunkPosition();
            addSquare(keys, pos.x, pos.z, radius, cap);
        }

        ChunkPos spawn = new ChunkPos(level.getSharedSpawnPos());
        addSquare(keys, spawn.x, spawn.z, SPAWN_CHUNKS, cap);

        for (long forced : level.getForcedChunks()) {
            if (keys.size() >= cap) {
                break;
            }
            keys.add(forced);
        }
        return keys;
    }

    private static void addSquare(Set<Long> keys, int centerX, int centerZ, int radius, int cap) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (keys.size() >= cap) {
                    return;
                }
                keys.add(ChunkPos.asLong(centerX + dx, centerZ + dz));
            }
        }
    }

    private static Map<Long, ListTag> collectEntities(ServerLevel level, Set<Long> keys) {
        Map<Long, ListTag> map = new HashMap<>();
        if (!HLConfig.SNAPSHOT_ENTITIES.get()) {
            return map;
        }
        int max = HLConfig.MAX_SNAPSHOT_ENTITIES.get();
        int total = 0;
        for (Entity entity : level.getAllEntities()) {
            if (total >= max) {
                break;
            }
            if (entity instanceof Player || entity instanceof EnderDragonPart) {
                continue;
            }
            if (entity.isPassenger() || entity.isRemoved()) {
                continue;
            }
            ChunkPos pos = entity.chunkPosition();
            long key = ChunkPos.asLong(pos.x, pos.z);
            if (!keys.contains(key)) {
                continue;
            }
            try {
                CompoundTag data = new CompoundTag();
                entity.saveWithoutId(data);
                data.putString("id", EntityType.getKey(entity.getType()).toString());
                data.putUUID("UUID", entity.getUUID());
                map.computeIfAbsent(key, k -> new ListTag()).add(data);
                total++;
            } catch (Exception exception) {
                LOGGER.warn("Skipped an entity while saving the world", exception);
            }
        }
        return map;
    }

    private static void restoreChunk(ServerLevel level, CompoundTag chunkTag) {
        ChunkSnapshot.restore(level, chunkTag);
        if (!chunkTag.contains("Entities", Tag.TAG_LIST)) {
            return;
        }
        // Take away the entities that are there now at once, so a dropped item or a new mob cannot
        // stay next to the restored ones. The saved entities come back one tick later.
        discardEntities(level, chunkTag);
        ENTITIES.add(new PendingEntities(level, chunkTag));
    }

    private static void discardEntities(ServerLevel level, CompoundTag chunkTag) {
        int minX = chunkTag.getInt("X") << 4;
        int minZ = chunkTag.getInt("Z") << 4;
        AABB box = new AABB(minX, level.getMinBuildHeight(), minZ,
                minX + 16.0, level.getMaxBuildHeight(), minZ + 16.0);

        for (Entity entity : new ArrayList<>(level.getEntitiesOfClass(Entity.class, box))) {
            if (entity instanceof Player || entity instanceof EnderDragonPart) {
                continue;
            }
            entity.discard();
        }
    }

    private static void restoreEntities(ServerLevel level, CompoundTag chunkTag) {
        ListTag entities = chunkTag.getList("Entities", Tag.TAG_COMPOUND);
        for (int i = 0; i < entities.size(); i++) {
            CompoundTag data = entities.getCompound(i);
            try {
                Entity entity = EntityType.loadEntityRecursive(data, level, spawned -> spawned);
                if (entity != null) {
                    level.addFreshEntityWithPassengers(entity);
                }
            } catch (Exception exception) {
                LOGGER.warn("Could not bring back a saved entity", exception);
            }
        }
    }

    private WorldSnapshot() {
    }
}
