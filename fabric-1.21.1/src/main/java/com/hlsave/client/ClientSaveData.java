package com.hlsave.client;

import com.hlsave.data.SlotInfo;

import java.util.List;

public final class ClientSaveData {

    private static List<SlotInfo> slots = List.of();

    public static List<SlotInfo> slots() {
        return slots;
    }

    public static void set(List<SlotInfo> newSlots) {
        slots = List.copyOf(newSlots);
    }

    private ClientSaveData() {
    }
}
