package com.hlsave.data;

import net.minecraft.nbt.CompoundTag;

/**
 * A small summary of a save slot. It is kept in the index and sent to the client for the save menu.
 */
public record SlotInfo(String id, String name, String kind, long timestamp, String dimension,
                       float health, float maxHealth, int foodLevel, int xpLevel, int x, int z) {

    public static final String KIND_QUICK = "quick";
    public static final String KIND_AUTO = "auto";
    public static final String KIND_MANUAL = "manual";

    public static SlotInfo of(String id, String kind, String name, CompoundTag tag) {
        if (tag == null) {
            return null;
        }
        return new SlotInfo(
                id,
                name,
                kind,
                tag.getLong("Timestamp"),
                tag.getString("Dimension"),
                tag.getFloat("Health"),
                tag.getFloat("MaxHealth"),
                tag.getInt("FoodLevel"),
                tag.getInt("XpLevel"),
                (int) Math.round(tag.getDouble("X")),
                (int) Math.round(tag.getDouble("Z")));
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Id", this.id);
        tag.putString("Name", this.name);
        tag.putString("Kind", this.kind);
        tag.putLong("Timestamp", this.timestamp);
        tag.putString("Dimension", this.dimension);
        tag.putFloat("Health", this.health);
        tag.putFloat("MaxHealth", this.maxHealth);
        tag.putInt("FoodLevel", this.foodLevel);
        tag.putInt("XpLevel", this.xpLevel);
        tag.putInt("X", this.x);
        tag.putInt("Z", this.z);
        return tag;
    }

    public static SlotInfo fromTag(CompoundTag tag) {
        return new SlotInfo(
                tag.getString("Id"),
                tag.getString("Name"),
                tag.getString("Kind"),
                tag.getLong("Timestamp"),
                tag.getString("Dimension"),
                tag.getFloat("Health"),
                tag.getFloat("MaxHealth"),
                tag.getInt("FoodLevel"),
                tag.getInt("XpLevel"),
                tag.getInt("X"),
                tag.getInt("Z"));
    }

    public String shortDimension() {
        int colon = this.dimension.indexOf(':');
        return colon >= 0 ? this.dimension.substring(colon + 1) : this.dimension;
    }
}
