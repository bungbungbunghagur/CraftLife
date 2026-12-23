package com.hlsave.weapon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Half-Life style ammo container. Arrows are shared by bows and crossbows.
 * Rockets are exploding firework rockets only. Ammo lives on the player, not in item stacks.
 */
public final class WeaponAmmo {

    public static final int MAX_ARROWS = 10000;

    private static final Map<UUID, int[]> AMMO = new ConcurrentHashMap<>();
    private static final Map<UUID, int[]> LAST_SENT = new ConcurrentHashMap<>();

    public static boolean isBow(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof BowItem;
    }

    public static boolean isCrossbow(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof CrossbowItem;
    }

    public static int getArrows(Player player) {
        int[] data = player == null ? null : AMMO.get(player.getUUID());
        return data == null ? 0 : data[0];
    }

    public static int getRockets(Player player) {
        int[] data = player == null ? null : AMMO.get(player.getUUID());
        return data == null ? 0 : data[1];
    }

    public static void setArrows(Player player, int arrows) {
        data(player)[0] = clampArrows(arrows);
    }

    public static void setRockets(Player player, int rockets) {
        data(player)[1] = Math.max(0, rockets);
    }

    public static void addArrows(Player player, int arrows) {
        addArrowCount(data(player), arrows);
    }

    private static void addArrowCount(int[] data, int arrows) {
        data[0] = clampArrows((long) data[0] + arrows);
    }

    private static int clampArrows(int arrows) {
        return clampArrows((long) arrows);
    }

    private static int clampArrows(long arrows) {
        if (arrows < 0L) {
            return 0;
        }
        return arrows > MAX_ARROWS ? MAX_ARROWS : (int) arrows;
    }

    public static void addRockets(Player player, int rockets) {
        int[] data = data(player);
        data[1] = Math.max(0, data[1] + rockets);
    }

    private static int[] data(Player player) {
        return AMMO.computeIfAbsent(player.getUUID(), id -> new int[2]);
    }

    public static void save(Player player, CompoundTag tag) {
        int[] data = AMMO.get(player.getUUID());
        if (data != null) {
            tag.putInt("HLSaveArrows", data[0]);
            tag.putInt("HLSaveRockets", data[1]);
        }
    }

    public static void load(Player player, CompoundTag tag) {
        int[] data = data(player);
        data[0] = clampArrows(tag.getInt("HLSaveArrows"));
        data[1] = Math.max(0, tag.getInt("HLSaveRockets"));
    }

    public static void onLogout(ServerPlayer player) {
        if (player != null) {
            LAST_SENT.remove(player.getUUID());
        }
    }

    public static void sync(ServerPlayer player, boolean force) {
        if (player == null) {
            return;
        }
        int[] data = data(player);
        int[] last = LAST_SENT.get(player.getUUID());
        if (force || last == null || last[0] != data[0] || last[1] != data[1]) {
            LAST_SENT.put(player.getUUID(), data.clone());
            WeaponNet.sendAmmo(player, data[0], data[1]);
        }
    }

    /** Takes picked up arrows and exploding fireworks into the pool, and converts extra bows and crossbows. */
    public static void tickPlayer(ServerPlayer player) {
        if (player == null) {
            return;
        }
        Inventory inventory = player.getInventory();
        int size = inventory.getContainerSize();
        boolean hasBow = false;
        boolean hasCrossbow = false;
        for (int i = 0; i < size; i++) {
            ItemStack stack = inventory.getItem(i);
            if (WeaponCompat.hasInit(stack)) {
                if (isBow(stack)) {
                    hasBow = true;
                } else if (isCrossbow(stack)) {
                    hasCrossbow = true;
                }
            }
        }
        boolean changed = false;
        int[] data = data(player);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < size; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            if (isBow(stack) || isCrossbow(stack)) {
                if (WeaponCompat.hasInit(stack)) {
                    continue;
                }
                if (isBow(stack) && !hasBow) {
                    WeaponCompat.markInit(stack);
                    addArrowCount(data, 1 + random.nextInt(10));
                    hasBow = true;
                    changed = true;
                } else if (isCrossbow(stack) && !hasCrossbow) {
                    WeaponCompat.markInit(stack);
                    addArrowCount(data, 1 + random.nextInt(15));
                    if (random.nextFloat() < 0.3F) {
                        data[1] += 1 + random.nextInt(4);
                    }
                    hasCrossbow = true;
                    changed = true;
                } else {
                    int count = Math.max(1, stack.getCount());
                    for (int k = 0; k < count; k++) {
                        if (isBow(stack)) {
                            addArrowCount(data, 1 + random.nextInt(10));
                        } else {
                            addArrowCount(data, 1 + random.nextInt(15));
                            if (random.nextFloat() < 0.3F) {
                                data[1] += 1 + random.nextInt(4);
                            }
                        }
                    }
                    inventory.setItem(i, ItemStack.EMPTY);
                    changed = true;
                }
            } else if (stack.is(ItemTags.ARROWS)) {
                addArrowCount(data, stack.getCount());
                inventory.setItem(i, ItemStack.EMPTY);
                changed = true;
            } else if (WeaponCompat.isExplodingFirework(stack)) {
                data[1] += stack.getCount();
                inventory.setItem(i, ItemStack.EMPTY);
                changed = true;
            }
        }
        if (changed) {
            inventory.setChanged();
        }
        sync(player, false);
    }

    private WeaponAmmo() {
    }
}
