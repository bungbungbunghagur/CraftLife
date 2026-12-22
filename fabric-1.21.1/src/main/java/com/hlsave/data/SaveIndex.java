package com.hlsave.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/**
 * The small list of save slots of one player. The big data of a slot is in its own file and is
 * only read when that slot is loaded.
 */
public final class SaveIndex {

    public final List<SlotInfo> slots = new ArrayList<>();
    public int nextManualId;
    public boolean saveOverwritten;

    public void put(SlotInfo info) {
        for (int i = 0; i < this.slots.size(); i++) {
            if (this.slots.get(i).id().equals(info.id())) {
                this.slots.set(i, info);
                return;
            }
        }
        this.slots.add(info);
    }

    public void remove(String id) {
        this.slots.removeIf(slot -> slot.id().equals(id));
    }

    public SlotInfo byId(String id) {
        for (SlotInfo slot : this.slots) {
            if (slot.id().equals(id)) {
                return slot;
            }
        }
        return null;
    }

    public int countManual() {
        int count = 0;
        for (SlotInfo slot : this.slots) {
            if (SlotInfo.KIND_MANUAL.equals(slot.kind())) {
                count++;
            }
        }
        return count;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Format", 1);
        tag.putInt("NextManual", this.nextManualId);
        tag.putBoolean("SaveOverwritten", this.saveOverwritten);
        ListTag list = new ListTag();
        for (SlotInfo slot : this.slots) {
            list.add(slot.toTag());
        }
        tag.put("Slots", list);
        return tag;
    }

    public static SaveIndex fromTag(CompoundTag tag) {
        SaveIndex index = new SaveIndex();
        index.nextManualId = tag.getInt("NextManual");
        index.saveOverwritten = tag.getBoolean("SaveOverwritten");
        ListTag list = tag.getList("Slots", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            index.slots.add(SlotInfo.fromTag(list.getCompound(i)));
        }
        return index;
    }
}
