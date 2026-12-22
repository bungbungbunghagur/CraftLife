package com.hlsave.logic;

import com.hlsave.HLConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * Copies the state of a player into NBT and puts it back. Like a Half-Life save, this keeps
 * position, view, health, armour (items in the inventory), weapons, ammo, effects and experience.
 */
public final class PlayerSnapshot {

    public static final int FORMAT = 1;

    public static CompoundTag capture(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Format", FORMAT);
        tag.putLong("Timestamp", System.currentTimeMillis());
        tag.putString("Dimension", player.level().dimension().location().toString());
        tag.putDouble("X", player.getX());
        tag.putDouble("Y", player.getY());
        tag.putDouble("Z", player.getZ());
        tag.putLong("DayTime", player.level().getDayTime());
        tag.putFloat("Yaw", player.getYRot());
        tag.putFloat("Pitch", player.getXRot());
        tag.putFloat("Health", player.getHealth());
        tag.putFloat("MaxHealth", player.getMaxHealth());
        tag.putFloat("Absorption", player.getAbsorptionAmount());

        FoodData food = player.getFoodData();
        tag.putInt("FoodLevel", food.getFoodLevel());
        tag.putFloat("Saturation", food.getSaturationLevel());
        tag.putFloat("Exhaustion", food.getExhaustionLevel());

        tag.putInt("XpLevel", player.experienceLevel);
        tag.putFloat("XpProgress", player.experienceProgress);
        tag.putInt("XpTotal", player.totalExperience);
        tag.putInt("FireTicks", player.getRemainingFireTicks());
        tag.putInt("Air", player.getAirSupply());
        tag.putString("GameMode", player.gameMode.getGameModeForPlayer().getName());

        tag.put("Inventory", player.getInventory().save(new ListTag()));
        tag.putInt("SelectedSlot", player.getInventory().selected);

        ListTag effects = new ListTag();
        for (MobEffectInstance effect : player.getActiveEffects()) {
            effects.add(effect.save());
        }
        tag.put("Effects", effects);
        tag.put("Advancements", AdvancementSnapshot.capture(player));
        return tag;
    }

    public static boolean apply(ServerPlayer player, CompoundTag tag) {
        MinecraftServer server = player.getServer();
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

        player.stopRiding();
        player.teleportTo(level,
                tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"),
                tag.getFloat("Yaw"), tag.getFloat("Pitch"));

        if (tag.contains("DayTime", Tag.TAG_LONG)) {
            level.setDayTime(tag.getLong("DayTime"));
            server.forceTimeSynchronization();
        }

        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        float health = tag.getFloat("Health");
        if (!(health > 0.0F) || !Float.isFinite(health)) {
            // A save made while the player was dead must never keep the player dead after a load.
            health = player.getMaxHealth();
        }
        player.setHealth(Math.min(health, player.getMaxHealth()));
        player.setAbsorptionAmount(tag.getFloat("Absorption"));

        FoodData food = player.getFoodData();
        food.setFoodLevel(tag.getInt("FoodLevel"));
        food.setSaturation(tag.getFloat("Saturation"));
        food.setExhaustion(tag.getFloat("Exhaustion"));

        player.experienceLevel = Math.max(0, tag.getInt("XpLevel"));
        player.experienceProgress = Math.min(1.0F, Math.max(0.0F, tag.getFloat("XpProgress")));
        player.totalExperience = Math.max(0, tag.getInt("XpTotal"));
        player.setRemainingFireTicks(tag.getInt("FireTicks"));
        player.setAirSupply(tag.getInt("Air"));

        if (HLConfig.RESTORE_EFFECTS.get()) {
            player.removeAllEffects();
            ListTag effects = tag.getList("Effects", Tag.TAG_COMPOUND);
            for (int i = 0; i < effects.size(); i++) {
                MobEffectInstance effect = MobEffectInstance.load(effects.getCompound(i));
                if (effect != null) {
                    player.addEffect(effect);
                }
            }
        }

        if (HLConfig.RESTORE_INVENTORY.get()) {
            player.getInventory().clearContent();
            player.getInventory().load(tag.getList("Inventory", Tag.TAG_COMPOUND));
            int selected = Math.max(0, Math.min(8, tag.getInt("SelectedSlot")));
            player.getInventory().selected = selected;
            if (player.connection != null) {
                player.connection.send(new ClientboundSetCarriedItemPacket(selected));
            }
        }

        if (HLConfig.RESTORE_GAME_MODE.get()) {
            GameType type = GameType.byName(tag.getString("GameMode"));
            if (type != null) {
                player.setGameMode(type);
            }
        }

        if (HLConfig.RESTORE_ADVANCEMENTS.get() && tag.contains("Advancements", Tag.TAG_COMPOUND)) {
            AdvancementSnapshot.apply(player, tag.getCompound("Advancements"));
        }

        player.inventoryMenu.broadcastChanges();
        player.containerMenu.broadcastChanges();
        return true;
    }

    private PlayerSnapshot() {
    }
}
