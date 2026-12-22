package com.hlsave.logic;

import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;

/** Copies the advancement progress of a player from its JSON file and puts it back. */
public final class AdvancementSnapshot {

    private static final Logger LOGGER = LogUtils.getLogger();

    public static CompoundTag capture(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        try {
            player.getAdvancements().save();
            Path file = file(player);
            if (Files.isRegularFile(file)) {
                tag.putBoolean("Present", true);
                tag.putByteArray("Json", Files.readAllBytes(file));
            }
        } catch (Exception exception) {
            LOGGER.error("Could not copy the advancements into the save", exception);
        }
        return tag;
    }

    public static void apply(ServerPlayer player, CompoundTag tag) {
        if (!tag.getBoolean("Present")) {
            return;
        }
        try {
            Path file = file(player);
            Files.createDirectories(file.getParent());
            Files.write(file, tag.getByteArray("Json"));
            MinecraftServer server = player.getServer();
            if (server != null) {
                player.getAdvancements().reload(server.getAdvancements());
                player.getAdvancements().flushDirty(player);
            }
        } catch (Exception exception) {
            LOGGER.error("Could not restore the advancements", exception);
        }
    }

    private static Path file(ServerPlayer player) {
        return player.getServer().getWorldPath(LevelResource.PLAYER_ADVANCEMENTS_DIR)
                .resolve(player.getUUID() + ".json");
    }

    private AdvancementSnapshot() {
    }
}
