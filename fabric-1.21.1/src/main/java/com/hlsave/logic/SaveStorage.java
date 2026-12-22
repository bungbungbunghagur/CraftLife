package com.hlsave.logic;

import com.hlsave.data.SaveIndex;
import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Stores the saves of a player in {@code <world>/hlsave/<uuid>/}. One small file holds the index
 * of the slots. Every slot has its own file, because a whole-world save is too big to rewrite all
 * of them on each save.
 */
public final class SaveStorage {

    private static final String INDEX_FILE = "index.dat";
    private static final Logger LOGGER = LogUtils.getLogger();

    public static Path root(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("hlsave");
    }

    public static Path folder(MinecraftServer server, UUID playerId) {
        return root(server).resolve(playerId.toString());
    }

    public static Path slotFile(MinecraftServer server, UUID playerId, String slot) {
        return folder(server, playerId).resolve(slot + ".dat");
    }

    public static SaveIndex loadIndex(MinecraftServer server, UUID playerId) {
        CompoundTag tag = read(folder(server, playerId).resolve(INDEX_FILE));
        if (tag == null) {
            return new SaveIndex();
        }
        return SaveIndex.fromTag(tag);
    }

    public static void saveIndex(MinecraftServer server, UUID playerId, SaveIndex index) {
        write(folder(server, playerId).resolve(INDEX_FILE), index.toTag());
    }

    public static CompoundTag loadSlot(MinecraftServer server, UUID playerId, String slot) {
        return read(slotFile(server, playerId, slot));
    }

    public static void saveSlot(MinecraftServer server, UUID playerId, String slot, CompoundTag data) {
        write(slotFile(server, playerId, slot), data);
    }

    public static void deleteSlot(MinecraftServer server, UUID playerId, String slot) {
        try {
            Files.deleteIfExists(slotFile(server, playerId, slot));
        } catch (IOException exception) {
            LOGGER.error("Could not delete the save {} of {}", slot, playerId, exception);
        }
    }

    private static CompoundTag read(Path path) {
        if (!Files.isRegularFile(path)) {
            return null;
        }
        try (InputStream raw = Files.newInputStream(path);
             InputStream in = new GZIPInputStream(raw)) {
            return NbtIo.read(new DataInputStream(in));
        } catch (Exception exception) {
            LOGGER.error("Could not read the save file {}", path, exception);
            return null;
        }
    }

    private static void write(Path path, CompoundTag tag) {
        try {
            Files.createDirectories(path.getParent());
            Path temp = path.resolveSibling(path.getFileName() + ".tmp");
            try (OutputStream raw = Files.newOutputStream(temp);
                 OutputStream out = new GZIPOutputStream(raw)) {
                NbtIo.write(tag, new DataOutputStream(out));
            }
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            LOGGER.error("Could not write the save file {}", path, exception);
        }
    }

    private SaveStorage() {
    }
}
