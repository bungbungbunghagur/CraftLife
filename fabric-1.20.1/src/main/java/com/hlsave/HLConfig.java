package com.hlsave;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class HLConfig {

    public static final class BoolValue {
        private final String key;
        private final boolean fallback;
        private boolean value;

        private BoolValue(String key, boolean fallback) {
            this.key = key;
            this.fallback = fallback;
            this.value = fallback;
        }

        public boolean get() {
            return value;
        }

        public void set(boolean newValue) {
            value = newValue;
        }
    }

    public static final class IntValue {
        private final String key;
        private final int fallback;
        private final int min;
        private final int max;
        private int value;

        private IntValue(String key, int fallback, int min, int max) {
            this.key = key;
            this.fallback = fallback;
            this.min = min;
            this.max = max;
            this.value = fallback;
        }

        public int get() {
            return value;
        }

        public void set(int newValue) {
            value = Math.max(min, Math.min(max, newValue));
        }
    }

    public static final class ConfigSpec {
        public void save() {
            HLConfig.save();
        }
    }

    public static final ConfigSpec SPEC = new ConfigSpec();

    public static final IntValue MAX_MANUAL_SAVES = new IntValue("maxManualSaves", 20, 1, 200);
    public static final BoolValue AUTOSAVE_ON_DIMENSION_CHANGE = new BoolValue("autosaveOnDimensionChange", true);
    public static final BoolValue RESTORE_WORLD = new BoolValue("restoreWorld", true);
    public static final BoolValue RESTORE_INVENTORY = new BoolValue("restoreInventory", true);
    public static final BoolValue RESTORE_ADVANCEMENTS = new BoolValue("restoreAdvancements", true);
    public static final BoolValue RESTORE_EFFECTS = new BoolValue("restoreEffects", true);
    public static final BoolValue RESTORE_GAME_MODE = new BoolValue("restoreGameMode", false);
    public static final BoolValue SHOW_MESSAGES = new BoolValue("showMessages", true);
    public static final IntValue AUTOSAVE_COOLDOWN_TICKS = new IntValue("autosaveCooldownTicks", 40, 0, 72000);

    public static final BoolValue SNAPSHOT_WORLD = new BoolValue("snapshotWorld", true);
    public static final IntValue MAX_SNAPSHOT_CHUNKS = new IntValue("maxSnapshotChunks", 8192, 1, 100000);
    public static final BoolValue SNAPSHOT_ENTITIES = new BoolValue("snapshotEntities", true);
    public static final IntValue MAX_SNAPSHOT_ENTITIES = new IntValue("maxSnapshotEntities", 4096, 0, 50000);

    public static final BoolValue HL1_MOVEMENT = new BoolValue("hl1Movement", true);
    public static final BoolValue AUTO_JUMP = new BoolValue("autoJump", true);
    public static final BoolValue SHOW_SPEEDOMETER = new BoolValue("showSpeedometer", false);
    public static final BoolValue FLASHLIGHT_HL2 = new BoolValue("hl2Flashlight", false);

    public static void load() {
        Path path = file();
        if (!Files.isRegularFile(path)) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            properties.load(in);
        } catch (IOException exception) {
            return;
        }
        MAX_MANUAL_SAVES.set(readInt(properties, "maxManualSaves", MAX_MANUAL_SAVES.fallback));
        AUTOSAVE_ON_DIMENSION_CHANGE.set(readBool(properties, "autosaveOnDimensionChange", AUTOSAVE_ON_DIMENSION_CHANGE.fallback));
        RESTORE_WORLD.set(readBool(properties, "restoreWorld", RESTORE_WORLD.fallback));
        RESTORE_INVENTORY.set(readBool(properties, "restoreInventory", RESTORE_INVENTORY.fallback));
        RESTORE_ADVANCEMENTS.set(readBool(properties, "restoreAdvancements", RESTORE_ADVANCEMENTS.fallback));
        RESTORE_EFFECTS.set(readBool(properties, "restoreEffects", RESTORE_EFFECTS.fallback));
        RESTORE_GAME_MODE.set(readBool(properties, "restoreGameMode", RESTORE_GAME_MODE.fallback));
        SHOW_MESSAGES.set(readBool(properties, "showMessages", SHOW_MESSAGES.fallback));
        AUTOSAVE_COOLDOWN_TICKS.set(readInt(properties, "autosaveCooldownTicks", AUTOSAVE_COOLDOWN_TICKS.fallback));
        SNAPSHOT_WORLD.set(readBool(properties, "snapshotWorld", SNAPSHOT_WORLD.fallback));
        MAX_SNAPSHOT_CHUNKS.set(readInt(properties, "maxSnapshotChunks", MAX_SNAPSHOT_CHUNKS.fallback));
        SNAPSHOT_ENTITIES.set(readBool(properties, "snapshotEntities", SNAPSHOT_ENTITIES.fallback));
        MAX_SNAPSHOT_ENTITIES.set(readInt(properties, "maxSnapshotEntities", MAX_SNAPSHOT_ENTITIES.fallback));
        HL1_MOVEMENT.set(readBool(properties, "hl1Movement", HL1_MOVEMENT.fallback));
        AUTO_JUMP.set(readBool(properties, "autoJump", AUTO_JUMP.fallback));
        SHOW_SPEEDOMETER.set(readBool(properties, "showSpeedometer", SHOW_SPEEDOMETER.fallback));
        FLASHLIGHT_HL2.set(readBool(properties, "hl2Flashlight", FLASHLIGHT_HL2.fallback));
    }

    public static void save() {
        Path path = file();
        Properties properties = new Properties();
        properties.setProperty("maxManualSaves", Integer.toString(MAX_MANUAL_SAVES.get()));
        properties.setProperty("autosaveOnDimensionChange", Boolean.toString(AUTOSAVE_ON_DIMENSION_CHANGE.get()));
        properties.setProperty("restoreWorld", Boolean.toString(RESTORE_WORLD.get()));
        properties.setProperty("restoreInventory", Boolean.toString(RESTORE_INVENTORY.get()));
        properties.setProperty("restoreAdvancements", Boolean.toString(RESTORE_ADVANCEMENTS.get()));
        properties.setProperty("restoreEffects", Boolean.toString(RESTORE_EFFECTS.get()));
        properties.setProperty("restoreGameMode", Boolean.toString(RESTORE_GAME_MODE.get()));
        properties.setProperty("showMessages", Boolean.toString(SHOW_MESSAGES.get()));
        properties.setProperty("autosaveCooldownTicks", Integer.toString(AUTOSAVE_COOLDOWN_TICKS.get()));
        properties.setProperty("snapshotWorld", Boolean.toString(SNAPSHOT_WORLD.get()));
        properties.setProperty("maxSnapshotChunks", Integer.toString(MAX_SNAPSHOT_CHUNKS.get()));
        properties.setProperty("snapshotEntities", Boolean.toString(SNAPSHOT_ENTITIES.get()));
        properties.setProperty("maxSnapshotEntities", Integer.toString(MAX_SNAPSHOT_ENTITIES.get()));
        properties.setProperty("hl1Movement", Boolean.toString(HL1_MOVEMENT.get()));
        properties.setProperty("autoJump", Boolean.toString(AUTO_JUMP.get()));
        properties.setProperty("showSpeedometer", Boolean.toString(SHOW_SPEEDOMETER.get()));
        properties.setProperty("hl2Flashlight", Boolean.toString(FLASHLIGHT_HL2.get()));
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream out = Files.newOutputStream(path)) {
                properties.store(out, "CraftLife settings");
            }
        } catch (IOException ignored) {
            // a config file that cannot be written must not stop the game
        }
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("hlsave.properties");
    }

    private static boolean readBool(Properties properties, String key, boolean fallback) {
        String value = properties.getProperty(key);
        return value == null ? fallback : Boolean.parseBoolean(value.trim());
    }

    private static int readInt(Properties properties, String key, int fallback) {
        String value = properties.getProperty(key);
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private HLConfig() {
    }
}
