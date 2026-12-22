package com.hlsave.client;

import com.hlsave.HLConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class HLConfigScreen {

    public static Screen create(Screen parent) {
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.literal("CraftLife"));
        ConfigEntryBuilder entries = builder.entryBuilder();
        ConfigCategory movement = builder.getOrCreateCategory(Component.literal("Movement"));

        movement.addEntry(entries.startBooleanToggle(Component.literal("Half-Life 1 movement"),
                        HLConfig.HL1_MOVEMENT.get())
                .setDefaultValue(true)
                .setTooltip(Component.literal("Use Half-Life 1 player movement on the client."))
                .setSaveConsumer(HLConfig.HL1_MOVEMENT::set)
                .build());

        movement.addEntry(entries.startBooleanToggle(Component.literal("Auto jump"),
                        HLConfig.AUTO_JUMP.get())
                .setDefaultValue(true)
                .setTooltip(Component.literal("Jump again while the jump key is held."))
                .setSaveConsumer(HLConfig.AUTO_JUMP::set)
                .build());

        movement.addEntry(entries.startBooleanToggle(Component.literal("Show speedometer"),
                        HLConfig.SHOW_SPEEDOMETER.get())
                .setDefaultValue(false)
                .setTooltip(Component.literal("Show horizontal speed on the HUD in Half-Life units per second."))
                .setSaveConsumer(HLConfig.SHOW_SPEEDOMETER::set)
                .build());

        movement.addEntry(entries.startBooleanToggle(Component.literal("Half-Life 2 flashlight"),
                        HLConfig.FLASHLIGHT_HL2.get())
                .setDefaultValue(false)
                .setTooltip(Component.literal("Half-Life 2 flashlight mode. Battery drains the same as Half-Life 1: 2 minutes on, recharge while off."))
                .setSaveConsumer(v -> {
                    HLConfig.FLASHLIGHT_HL2.set(v);
                    com.hlsave.hev.HevSettings.hl2FlashlightEnabled = v;
                    com.hlsave.hev.HevSettings.saveSettings();
                })
                .build());

        builder.setSavingRunnable(HLConfig.SPEC::save);
        return builder.build();
    }

    private HLConfigScreen() {
    }
}
