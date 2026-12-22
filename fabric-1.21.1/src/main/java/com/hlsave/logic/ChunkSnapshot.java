package com.hlsave.logic;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * A copy of one chunk: the blocks of every section and the block entities with their data.
 * Blocks are kept as a small palette per section, so a save stays small.
 */
public final class ChunkSnapshot {

    private static final int SECTION_VOLUME = 4096;
    private static final int MAX_PALETTE = 256;
    private static final int SET_FLAGS =
            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    public static CompoundTag capture(ServerLevel level, LevelChunk chunk) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("X", chunk.getPos().x);
        tag.putInt("Z", chunk.getPos().z);

        ListTag sections = new ListTag();
        LevelChunkSection[] all = chunk.getSections();
        int minSection = level.getMinSection();
        for (int i = 0; i < all.length; i++) {
            CompoundTag section = captureSection(all[i]);
            if (section != null) {
                section.putInt("Y", minSection + i);
                sections.add(section);
            }
        }
        tag.put("Sections", sections);

        ListTag blockEntities = new ListTag();
        for (Map.Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
            CompoundTag data;
            try {
                data = entry.getValue().saveWithFullMetadata(level.registryAccess());
            } catch (Exception exception) {
                continue;
            }
            BlockPos pos = entry.getKey();
            CompoundTag record = new CompoundTag();
            record.putInt("X", pos.getX());
            record.putInt("Y", pos.getY());
            record.putInt("Z", pos.getZ());
            record.put("Data", data);
            blockEntities.add(record);
        }
        tag.put("BlockEntities", blockEntities);
        return tag;
    }

    public static void restore(ServerLevel level, CompoundTag tag) {
        LevelChunk chunk = level.getChunk(tag.getInt("X"), tag.getInt("Z"));
        ListTag sections = tag.getList("Sections", Tag.TAG_COMPOUND);
        for (int i = 0; i < sections.size(); i++) {
            restoreSection(level, chunk, sections.getCompound(i));
        }
        ListTag blockEntities = tag.getList("BlockEntities", Tag.TAG_COMPOUND);
        for (int i = 0; i < blockEntities.size(); i++) {
            restoreBlockEntity(level, blockEntities.getCompound(i));
        }
        chunk.setUnsaved(true);
    }

    private static CompoundTag captureSection(LevelChunkSection section) {
        if (section.hasOnlyAir()) {
            CompoundTag empty = new CompoundTag();
            empty.putInt("Single", Block.getId(Blocks.AIR.defaultBlockState()));
            return empty;
        }
        int[] ids = new int[SECTION_VOLUME];
        Map<Integer, Integer> paletteIndexes = new HashMap<>();
        int[] palette = new int[64];
        int paletteSize = 0;
        int cursor = 0;
        int first = -1;
        boolean same = true;

        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    int id = Block.getId(section.getBlockState(x, y, z));
                    if (same) {
                        if (first < 0) {
                            first = id;
                        } else if (first != id) {
                            same = false;
                        }
                    }
                    ids[cursor++] = id;
                    if (!paletteIndexes.containsKey(id)) {
                        if (paletteSize == palette.length) {
                            palette = Arrays.copyOf(palette, paletteSize * 2);
                        }
                        palette[paletteSize] = id;
                        paletteIndexes.put(id, paletteSize);
                        paletteSize++;
                    }
                }
            }
        }

        if (paletteSize == 0) {
            return null;
        }
        CompoundTag tag = new CompoundTag();
        if (same) {
            tag.putInt("Single", first);
            return tag;
        }
        if (paletteSize > MAX_PALETTE) {
            tag.putIntArray("Ids", ids);
            return tag;
        }
        byte[] data = new byte[SECTION_VOLUME];
        for (int i = 0; i < SECTION_VOLUME; i++) {
            data[i] = (byte) (int) paletteIndexes.get(ids[i]);
        }
        tag.putIntArray("Palette", Arrays.copyOf(palette, paletteSize));
        tag.putByteArray("Data", data);
        return tag;
    }

    private static void restoreSection(ServerLevel level, LevelChunk chunk, CompoundTag tag) {
        int sectionY = tag.getInt("Y");
        int baseY = sectionY << 4;
        int sectionIndex = sectionY - level.getMinSection();
        LevelChunkSection[] sections = chunk.getSections();
        if (sectionIndex < 0 || sectionIndex >= sections.length) {
            return;
        }
        LevelChunkSection section = sections[sectionIndex];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();

        if (tag.contains("Single")) {
            BlockState state = Block.stateById(tag.getInt("Single"));
            if (state == null) {
                return;
            }
            // Keep the whole section when every block in it already has the saved state.
            if (!section.maybeHas(other -> other != state)) {
                return;
            }
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        place(level, section, pos, minX + x, baseY + y, minZ + z, x, y, z, state);
                    }
                }
            }
            return;
        }

        if (tag.contains("Ids")) {
            int[] ids = tag.getIntArray("Ids");
            for (int i = 0; i < SECTION_VOLUME && i < ids.length; i++) {
                int y = i >> 8;
                int z = (i >> 4) & 15;
                int x = i & 15;
                place(level, section, pos, minX + x, baseY + y, minZ + z, x, y, z, Block.stateById(ids[i]));
            }
            return;
        }

        int[] palette = tag.getIntArray("Palette");
        byte[] data = tag.getByteArray("Data");
        if (palette.length == 0 || data.length == 0) {
            return;
        }
        BlockState[] states = new BlockState[palette.length];
        for (int i = 0; i < palette.length; i++) {
            states[i] = Block.stateById(palette[i]);
        }
        for (int i = 0; i < SECTION_VOLUME && i < data.length; i++) {
            int entry = data[i] & 0xFF;
            if (entry >= palette.length) {
                continue;
            }
            int y = i >> 8;
            int z = (i >> 4) & 15;
            int x = i & 15;
            place(level, section, pos, minX + x, baseY + y, minZ + z, x, y, z, states[entry]);
        }
    }

    private static void place(ServerLevel level, LevelChunkSection section, BlockPos.MutableBlockPos pos,
                              int x, int y, int z, int localX, int localY, int localZ, BlockState state) {
        if (state == null || y < level.getMinBuildHeight() || y >= level.getMaxBuildHeight()) {
            return;
        }
        if (section.getBlockState(localX, localY, localZ) == state) {
            return;
        }
        pos.set(x, y, z);
        level.setBlock(pos, state, SET_FLAGS);
    }

    private static void restoreBlockEntity(ServerLevel level, CompoundTag tag) {
        BlockPos pos = new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z"));
        if (!level.isLoaded(pos)) {
            return;
        }
        CompoundTag data = tag.getCompound("Data");
        try {
            BlockEntity existing = level.getBlockEntity(pos);
            if (existing != null) {
                existing.loadWithComponents(data, level.registryAccess());
                existing.setChanged();
                return;
            }
            BlockEntity created = BlockEntity.loadStatic(pos, level.getBlockState(pos), data, level.registryAccess());
            if (created != null) {
                level.setBlockEntity(created);
                created.setChanged();
            }
        } catch (Exception ignored) {
            // a block entity that cannot read its own data must not stop the load
        }
    }

    private ChunkSnapshot() {
    }
}
