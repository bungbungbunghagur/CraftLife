package com.hlsave;

import net.minecraftforge.common.ForgeConfigSpec;

public final class HLConfig {

    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue MAX_MANUAL_SAVES;
    public static final ForgeConfigSpec.BooleanValue AUTOSAVE_ON_DIMENSION_CHANGE;
    public static final ForgeConfigSpec.BooleanValue RESTORE_WORLD;
    public static final ForgeConfigSpec.BooleanValue RESTORE_INVENTORY;
    public static final ForgeConfigSpec.BooleanValue RESTORE_ADVANCEMENTS;
    public static final ForgeConfigSpec.BooleanValue RESTORE_EFFECTS;
    public static final ForgeConfigSpec.BooleanValue RESTORE_GAME_MODE;
    public static final ForgeConfigSpec.BooleanValue SHOW_MESSAGES;
    public static final ForgeConfigSpec.IntValue AUTOSAVE_COOLDOWN_TICKS;

    public static final ForgeConfigSpec.BooleanValue SNAPSHOT_WORLD;
    public static final ForgeConfigSpec.IntValue MAX_SNAPSHOT_CHUNKS;
    public static final ForgeConfigSpec.BooleanValue SNAPSHOT_ENTITIES;
    public static final ForgeConfigSpec.IntValue MAX_SNAPSHOT_ENTITIES;

    public static final ForgeConfigSpec.BooleanValue HL1_MOVEMENT;
    public static final ForgeConfigSpec.BooleanValue AUTO_JUMP;
    public static final ForgeConfigSpec.BooleanValue SHOW_SPEEDOMETER;
    public static final ForgeConfigSpec.BooleanValue FLASHLIGHT_HL2;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.comment("Half-Life style save system settings").push("saves");
        MAX_MANUAL_SAVES = builder
                .comment("Number of named save slots a player can keep.")
                .defineInRange("maxManualSaves", 20, 1, 200);
        AUTOSAVE_ON_DIMENSION_CHANGE = builder
                .comment("Autosave when the player enters another dimension, like a Half-Life level transition.",
                        "Every normal Minecraft autosave also updates the Half-Life autosave slot.")
                .define("autosaveOnDimensionChange", true);
        AUTOSAVE_COOLDOWN_TICKS = builder
                .comment("Shortest time in ticks between two autosaves of the same player.",
                        "This stops a portal that loops from filling the autosave.")
                .defineInRange("autosaveCooldownTicks", 40, 0, 72000);
        builder.pop();

        builder.comment("What a save keeps of the world itself, not only of the player.").push("world");
        SNAPSHOT_WORLD = builder
                .comment("Save the whole loaded world: blocks, block entities and entities.",
                        "A save keeps every chunk that is loaded when you save: around all players, the",
                        "spawn area and the chunks kept loaded by /forceload. A load rolls all of it back",
                        "to the state of the save, like Half-Life.")
                .define("snapshotWorld", true);
        MAX_SNAPSHOT_CHUNKS = builder
                .comment("Most chunks one save may keep. This stops a save from growing without limit",
                        "when many players or forceloaded chunks are in one dimension.")
                .defineInRange("maxSnapshotChunks", 8192, 1, 100000);
        SNAPSHOT_ENTITIES = builder
                .comment("Save mobs, animals, dropped items and other entities in the saved chunks, and",
                        "bring them back on load. A load first takes away every entity that is in a saved",
                        "chunk, so items dropped after the save cannot stay next to the restored ones.",
                        "Vehicles keep their passengers.")
                .define("snapshotEntities", true);
        MAX_SNAPSHOT_ENTITIES = builder
                .comment("Most entities one save may keep. A mob farm can have many entities.")
                .defineInRange("maxSnapshotEntities", 4096, 0, 50000);
        builder.pop();

        builder.comment("Half-Life 1 player movement for the local player.",
                        "Uses the GoldSrc defaults: sv_gravity 800, sv_maxspeed 320, sv_accelerate 10,",
                        "sv_airaccelerate 10, sv_friction 4, sv_stopspeed 100, sv_edgefriction 2 and the",
                        "45 unit jump. One Half-Life unit is one inch and one block is one metre.",
                        "Crouch slows to one third. Bunny hopping, air strafing and GoldSrc ladder climbing work as in Half-Life 1.")
                .push("movement");
        HL1_MOVEMENT = builder
                .comment("Use Half-Life 1 movement for the local player on the client.",
                        "Minecraft ladders use the GoldSrc ladder move. Lava, vehicles, elytra,",
                        "creative flight, spectator mode and non-ladder climbables stay vanilla.")
                .define("hl1Movement", true);
        AUTO_JUMP = builder
                .comment("Jump again as soon as the player lands while the jump key is held, and",
                        "automatically jump at small obstacles.")
                .define("autoJump", true);
        SHOW_SPEEDOMETER = builder
                .comment("Show the horizontal speed on the HUD in Half-Life units per second.")
                .define("showSpeedometer", false);
        builder.pop();

        builder.comment("Half-Life flashlight settings.").push("flashlight");
        FLASHLIGHT_HL2 = builder
                .comment("Use the Half-Life 2 flashlight mode.",
                        "Both modes use the same battery as the Half-Life 1 flashlight:",
                        "it drains in 2 minutes and recharges while off.")
                .define("hl2Flashlight", false);
        builder.pop();

        builder.push("restore");
        RESTORE_WORLD = builder
                .comment("Put the saved blocks, block entities and entities back on load.")
                .define("restoreWorld", true);
        RESTORE_INVENTORY = builder
                .comment("Restore the inventory, armour, off hand and selected slot on load.")
                .define("restoreInventory", true);
        RESTORE_ADVANCEMENTS = builder
                .comment("Restore advancement progress on load.")
                .define("restoreAdvancements", true);
        RESTORE_EFFECTS = builder
                .comment("Restore potion effects on load.")
                .define("restoreEffects", true);
        RESTORE_GAME_MODE = builder
                .comment("Restore the game mode on load.")
                .define("restoreGameMode", false);
        builder.pop();

        SHOW_MESSAGES = builder
                .comment("Show an action bar message on save, autosave and load.")
                .define("showMessages", true);

        SPEC = builder.build();
    }

    private HLConfig() {
    }
}
