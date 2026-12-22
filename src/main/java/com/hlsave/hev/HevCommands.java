package com.hlsave.hev;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * Client commands ported from the HEV Suit mod (/hev ...).
 * The adapter connects this command tree to the command source type of the loader.
 */
public final class HevCommands {
    private static final Pattern HEX_COLOR_PATTERN = Pattern.compile("^#?([0-9A-Fa-f]{6})$");

    public interface Adapter<S> {
        LiteralArgumentBuilder<S> literal(String name);

        RequiredArgumentBuilder<S, String> word(String name);

        RequiredArgumentBuilder<S, String> string(String name);

        void feedback(S source, Component message);

        void openConfigScreen();
    }

    private static <S> LiteralArgumentBuilder<S> buildConfig(Adapter<S> a) {
        return a.literal("config").executes(ctx -> {
            a.openConfigScreen();
            sendPrimary(a, ctx.getSource(), "Opening HEV Suit configuration UI.");
            return 1;
        });
    }

    private record Toggle<S>(String command, String label, BooleanSupplier getter, Consumer<Boolean> setter) {
    }

    private static <S> void addToggles(Adapter<S> a, LiteralArgumentBuilder<S> parent, List<Toggle<S>> toggles) {
        for (Toggle<S> t : toggles) {
            parent.then(a.literal(t.command()).executes(ctx -> toggleOption(a, ctx, t.label(), t.getter(), t.setter())));
        }
    }

    private static <S> LiteralArgumentBuilder<S> buildToggle(Adapter<S> a) {
        LiteralArgumentBuilder<S> toggle = a.literal("toggle");
        toggle.then(buildMainToggle(a));
        toggle.then(buildHudToggle(a));
        toggle.then(buildAudibleToggle(a));
        toggle.then(a.literal("all").executes(ctx -> toggleAllFeatures(a, ctx)));
        return toggle;
    }

    private static <S> LiteralArgumentBuilder<S> buildMainToggle(Adapter<S> a) {
        LiteralArgumentBuilder<S> main = a.literal("main");
        main.then(a.literal("enabled").executes(ctx -> toggleOption(a, ctx, "HEV Suit",
                () -> HevSettings.hevSuitEnabled, v -> HevSettings.hevSuitEnabled = v)));
        main.then(a.literal("pvp").executes(ctx -> togglePvpMode(a, ctx)));
        main.then(a.literal("captions").executes(ctx -> toggleCaptions(a, ctx)));
        return main;
    }

    private static <S> LiteralArgumentBuilder<S> buildHudToggle(Adapter<S> a) {
        LiteralArgumentBuilder<S> hud = a.literal("hud");
        hud.then(a.literal("enabled").executes(ctx -> toggleHudEnabled(a, ctx)));
        hud.then(a.literal("health").executes(ctx -> toggleOption(a, ctx, "HUD Health",
                () -> HevSettings.hudHealthEnabled, v -> HevSettings.hudHealthEnabled = v)));
        hud.then(a.literal("armor").executes(ctx -> toggleOption(a, ctx, "HUD Armor",
                () -> HevSettings.hudArmorEnabled, v -> HevSettings.hudArmorEnabled = v)));
        hud.then(a.literal("ammo").executes(ctx -> toggleOption(a, ctx, "HUD Ammo",
                () -> HevSettings.hudAmmoEnabled, v -> HevSettings.hudAmmoEnabled = v)));
        hud.then(a.literal("damage_indicators").executes(ctx -> toggleOption(a, ctx, "Damage indicators",
                () -> HevSettings.damageIndicatorsEnabled, v -> HevSettings.damageIndicatorsEnabled = v)));
        hud.then(a.literal("threat_indicators").executes(ctx -> toggleOption(a, ctx, "Threat indicators",
                () -> HevSettings.threatIndicatorsEnabled, v -> HevSettings.threatIndicatorsEnabled = v)));
        hud.then(a.literal("align").executes(ctx -> toggleOption(a, ctx, "HUD alignment mode",
                () -> HevSettings.hudAlignmentMode, v -> HevSettings.hudAlignmentMode = v)));
        return hud;
    }

    private static <S> LiteralArgumentBuilder<S> buildAudibleToggle(Adapter<S> a) {
        LiteralArgumentBuilder<S> audible = a.literal("audible");
        LiteralArgumentBuilder<S> general = a.literal("general");
        addToggles(a, general, List.of(
                new Toggle<>("fractures", "Fracture alerts", () -> HevSettings.fracturesEnabled, v -> HevSettings.fracturesEnabled = v),
                new Toggle<>("blood_loss", "Blood loss alerts", () -> HevSettings.bloodLossEnabled, v -> HevSettings.bloodLossEnabled = v),
                new Toggle<>("morphine", "Morphine announcements", () -> HevSettings.morphineEnabled, v -> HevSettings.morphineEnabled = v),
                new Toggle<>("armor_durability", "Armor durability alerts", () -> HevSettings.armorDurabilityEnabled, v -> HevSettings.armorDurabilityEnabled = v),
                new Toggle<>("heat_damage", "Heat damage alerts", () -> HevSettings.heatDamageEnabled, v -> HevSettings.heatDamageEnabled = v),
                new Toggle<>("shock_damage", "Shock damage alerts", () -> HevSettings.shockDamageEnabled, v -> HevSettings.shockDamageEnabled = v),
                new Toggle<>("chemical_damage", "Chemical damage alerts", () -> HevSettings.chemicalDamageEnabled, v -> HevSettings.chemicalDamageEnabled = v),
                new Toggle<>("hev_damage", "HEV damage alerts", () -> HevSettings.hevDamageEnabled, v -> HevSettings.hevDamageEnabled = v),
                new Toggle<>("power_overload", "Power armor overload alerts", () -> HevSettings.powerArmorOverloadEnabled, v -> HevSettings.powerArmorOverloadEnabled = v),
                new Toggle<>("hev_logon", "HEV logon sound", () -> HevSettings.hevLogonEnabled, v -> HevSettings.hevLogonEnabled = v),
                new Toggle<>("elytra_equip", "Elytra equip SFX", () -> HevSettings.elytraEquipSfxEnabled, v -> HevSettings.elytraEquipSfxEnabled = v),
                new Toggle<>("radiation", "Radiation alerts", () -> HevSettings.radiationSfxEnabled, v -> HevSettings.radiationSfxEnabled = v)
        ));
        audible.then(general);
        LiteralArgumentBuilder<S> health = a.literal("health");
        addToggles(a, health, List.of(
                new Toggle<>("alerts", "Health alerts", () -> HevSettings.healthAlertsEnabled, v -> HevSettings.healthAlertsEnabled = v),
                new Toggle<>("health_critical_2", "Health critical 2 alerts", () -> HevSettings.healthCritical2Enabled, v -> HevSettings.healthCritical2Enabled = v),
                new Toggle<>("seek_medical", "Seek medical alerts", () -> HevSettings.seekMedicalEnabled, v -> HevSettings.seekMedicalEnabled = v),
                new Toggle<>("health_critical", "Health critical alerts", () -> HevSettings.healthCriticalEnabled, v -> HevSettings.healthCriticalEnabled = v),
                new Toggle<>("near_death", "Near death alerts", () -> HevSettings.nearDeathEnabled, v -> HevSettings.nearDeathEnabled = v),
                new Toggle<>("insufficient_medical", "Insufficient medical warnings", () -> HevSettings.insufficientMedicalEnabled, v -> HevSettings.insufficientMedicalEnabled = v),
                new Toggle<>("administering_medical", "Administering medical alerts", () -> HevSettings.administeringMedicalEnabled, v -> HevSettings.administeringMedicalEnabled = v),
                new Toggle<>("death_sfx", "Death flatline SFX", () -> HevSettings.deathSfxEnabled, v -> HevSettings.deathSfxEnabled = v),
                new Toggle<>("internal_bleeding", "Internal bleeding alerts", () -> HevSettings.internalBleedingEnabled, v -> HevSettings.internalBleedingEnabled = v)
        ));
        audible.then(health);
        LiteralArgumentBuilder<S> weapons = a.literal("weapons");
        addToggles(a, weapons, List.of(
                new Toggle<>("acquisition", "Weapon acquisition alerts", () -> HevSettings.weaponPickupEnabled, v -> HevSettings.weaponPickupEnabled = v),
                new Toggle<>("ammunition", "Ammunition depletion alerts", () -> HevSettings.ammoDepletedEnabled, v -> HevSettings.ammoDepletedEnabled = v)
        ));
        audible.then(weapons);
        return audible;
    }

    private static <S> LiteralArgumentBuilder<S> buildEdit(Adapter<S> a) {
        LiteralArgumentBuilder<S> edit = a.literal("edit");
        LiteralArgumentBuilder<S> hud = a.literal("hud");
        LiteralArgumentBuilder<S> color = a.literal("color");
        color.then(a.word("hexcolor").executes(ctx -> setBothHudColors(a, ctx, StringArgumentType.getString(ctx, "hexcolor"))));
        color.then(a.literal("reset").executes(ctx -> resetHudColors(a, ctx)));
        color.then(a.literal("primary").then(a.word("hexcolor")
                .executes(ctx -> setPrimaryColor(a, ctx, StringArgumentType.getString(ctx, "hexcolor")))));
        color.then(a.literal("secondary").then(a.word("hexcolor")
                .executes(ctx -> setSecondaryColor(a, ctx, StringArgumentType.getString(ctx, "hexcolor")))));
        color.then(a.literal("setall").then(a.word("hexcolor")
                .executes(ctx -> setBothHudColors(a, ctx, StringArgumentType.getString(ctx, "hexcolor")))));
        hud.then(color);
        edit.then(hud);
        return edit;
    }

    private static <S> LiteralArgumentBuilder<S> buildListQueue(Adapter<S> a) {
        return a.literal("listqueue").executes(ctx -> {
            List<String> queued = HevSounds.getQueuedSounds();
            if (queued.isEmpty()) {
                sendPrimary(a, ctx.getSource(), "Sound queue is empty");
            } else {
                sendPrimary(a, ctx.getSource(), "Queued sounds:");
                for (String sound : queued) {
                    sendPrimary(a, ctx.getSource(), " \u2022 " + sound);
                }
            }
            return 1;
        });
    }

    private static <S> LiteralArgumentBuilder<S> buildClearQueue(Adapter<S> a) {
        return a.literal("clearqueue").executes(ctx -> {
            HevSounds.clearSoundQueue();
            sendPrimary(a, ctx.getSource(), "Queue cleared.");
            return 1;
        });
    }

    private static <S> LiteralArgumentBuilder<S> buildQueueSound(Adapter<S> a) {
        return a.literal("queuesound").then(a.string("sound").executes(ctx -> {
            String soundName = StringArgumentType.getString(ctx, "sound");
            if (HevSounds.SOUND_EVENTS.containsKey(soundName)) {
                HevSounds.queueSound(soundName);
                sendPrimary(a, ctx.getSource(), "Queuing sound: " + soundName);
            } else {
                sendPrimary(a, ctx.getSource(), "Sound not found: " + soundName);
            }
            return 1;
        }));
    }

    public static <S> LiteralArgumentBuilder<S> build(Adapter<S> a) {
        LiteralArgumentBuilder<S> root = a.literal("hev");
        root.then(buildConfig(a));
        root.then(buildToggle(a));
        root.then(buildEdit(a));
        root.then(buildListQueue(a));
        root.then(buildClearQueue(a));
        root.then(buildQueueSound(a));
        return root;
    }

    private static <S> int toggleHudEnabled(Adapter<S> a, CommandContext<S> ctx) {
        boolean newValue = !HevSettings.hudEnabled;
        HevSettings.hudEnabled = newValue;
        sendPrimary(a, ctx.getSource(), "HUD " + (newValue ? "enabled" : "disabled"));
        a.feedback(ctx.getSource(), Component.literal(newValue
                ? "Notice: Enable the resource pack that hides vanilla hearts/armor if desired."
                : "Notice: Disable the resource pack hiding vanilla hearts/armor.").withStyle(ChatFormatting.GRAY));
        HevSettings.saveSettings();
        return 1;
    }

    private static <S> int togglePvpMode(Adapter<S> a, CommandContext<S> ctx) {
        HevSettings.pvpModeEnabled = !HevSettings.pvpModeEnabled;
        if (HevSettings.pvpModeEnabled) {
            HevSettings.healthAlertsEnabled = true;
            HevSettings.hudEnabled = true;
            HevSettings.fracturesEnabled = false;
            HevSettings.heatDamageEnabled = false;
            HevSettings.bloodLossEnabled = false;
            HevSettings.shockDamageEnabled = false;
            HevSettings.chemicalDamageEnabled = false;
            HevSettings.morphineEnabled = false;
            HevSettings.hevSuitEnabled = false;
            HevSettings.healthCritical2Enabled = false;
            HevSettings.armorDurabilityEnabled = true;
            sendPrimary(a, ctx.getSource(), "PvP mode enabled: limited alerts remain active.");
        } else {
            HevSettings.healthAlertsEnabled = true;
            HevSettings.hudEnabled = true;
            HevSettings.fracturesEnabled = true;
            HevSettings.heatDamageEnabled = true;
            HevSettings.bloodLossEnabled = true;
            HevSettings.shockDamageEnabled = true;
            HevSettings.chemicalDamageEnabled = true;
            HevSettings.morphineEnabled = true;
            HevSettings.hevSuitEnabled = true;
            HevSettings.healthCritical2Enabled = true;
            sendPrimary(a, ctx.getSource(), "PvP mode disabled: all features restored.");
        }
        HevSettings.saveSettings();
        return 1;
    }

    private static <S> int toggleCaptions(Adapter<S> a, CommandContext<S> ctx) {
        HevSubtitles.toggleCaptions();
        HevSettings.captionsEnabled = HevSubtitles.areCaptionsEnabled();
        sendPrimary(a, ctx.getSource(), "Captions " + (HevSettings.captionsEnabled ? "enabled" : "disabled"));
        HevSettings.saveSettings();
        return 1;
    }

    private static <S> int toggleAllFeatures(Adapter<S> a, CommandContext<S> ctx) {
        boolean newState = !HevSettings.hudEnabled || !HevSettings.hevSuitEnabled;
        HevSettings.hudEnabled = newState;
        HevSettings.hudHealthEnabled = newState;
        HevSettings.hudArmorEnabled = newState;
        HevSettings.hudAmmoEnabled = newState;
        HevSettings.damageIndicatorsEnabled = newState;
        HevSettings.threatIndicatorsEnabled = newState;
        HevSettings.hevSuitEnabled = newState;
        HevSettings.morphineEnabled = newState;
        HevSettings.armorDurabilityEnabled = newState;
        HevSettings.fracturesEnabled = newState;
        HevSettings.heatDamageEnabled = newState;
        HevSettings.bloodLossEnabled = newState;
        HevSettings.shockDamageEnabled = newState;
        HevSettings.chemicalDamageEnabled = newState;
        HevSettings.healthCritical2Enabled = newState;
        HevSettings.seekMedicalEnabled = newState;
        HevSettings.healthCriticalEnabled = newState;
        HevSettings.nearDeathEnabled = newState;
        HevSettings.insufficientMedicalEnabled = newState;
        HevSettings.administeringMedicalEnabled = newState;
        HevSettings.deathSfxEnabled = newState;
        HevSettings.internalBleedingEnabled = newState;
        HevSettings.hevDamageEnabled = newState;
        HevSettings.powerArmorOverloadEnabled = newState;
        HevSettings.hevLogonEnabled = newState;
        HevSettings.elytraEquipSfxEnabled = newState;
        HevSettings.weaponPickupEnabled = newState;
        HevSettings.ammoDepletedEnabled = newState;
        HevSettings.radiationSfxEnabled = newState;
        sendPrimary(a, ctx.getSource(), "All features " + (newState ? "enabled" : "disabled"));
        HevSettings.saveSettings();
        return 1;
    }

    private static <S> int toggleOption(Adapter<S> a, CommandContext<S> ctx, String label,
                                        BooleanSupplier getter, Consumer<Boolean> setter) {
        boolean newValue = !getter.getAsBoolean();
        setter.accept(newValue);
        HevSettings.saveSettings();
        sendPrimary(a, ctx.getSource(), label + " " + (newValue ? "enabled" : "disabled"));
        return 1;
    }

    private static <S> int setPrimaryColor(Adapter<S> a, CommandContext<S> ctx, String hex) {
        Integer color = parseColor(hex);
        if (color == null) {
            sendInvalidColor(a, ctx.getSource());
            return 0;
        }
        HevSettings.hudPrimaryColor = color;
        HevSettings.saveSettings();
        sendPrimary(a, ctx.getSource(), "Primary HUD color updated.");
        return 1;
    }

    private static <S> int setSecondaryColor(Adapter<S> a, CommandContext<S> ctx, String hex) {
        Integer color = parseColor(hex);
        if (color == null) {
            sendInvalidColor(a, ctx.getSource());
            return 0;
        }
        HevSettings.hudSecondaryColor = color;
        HevSettings.saveSettings();
        sendPrimary(a, ctx.getSource(), "Secondary HUD color updated.");
        return 1;
    }

    private static <S> int setBothHudColors(Adapter<S> a, CommandContext<S> ctx, String hex) {
        Integer color = parseColor(hex);
        if (color == null) {
            sendInvalidColor(a, ctx.getSource());
            return 0;
        }
        int secondary = HevSettings.calculateDarkerShade(color);
        HevSettings.hudPrimaryColor = color;
        HevSettings.hudSecondaryColor = secondary;
        HevSettings.saveSettings();
        sendPrimary(a, ctx.getSource(), "HUD colors updated.");
        a.feedback(ctx.getSource(), colorPreview("Primary", color));
        a.feedback(ctx.getSource(), colorPreview("Secondary", secondary));
        return 1;
    }

    private static <S> int resetHudColors(Adapter<S> a, CommandContext<S> ctx) {
        HevSettings.hudPrimaryColor = -20992;
        HevSettings.hudSecondaryColor = -7643648;
        HevSettings.saveSettings();
        sendPrimary(a, ctx.getSource(), "HUD colors reset to default.");
        a.feedback(ctx.getSource(), colorPreview("Primary", HevSettings.hudPrimaryColor));
        a.feedback(ctx.getSource(), colorPreview("Secondary", HevSettings.hudSecondaryColor));
        return 1;
    }

    private static Integer parseColor(String hexColor) {
        if (!HEX_COLOR_PATTERN.matcher(hexColor).matches()) {
            return null;
        }
        String digits = hexColor.startsWith("#") ? hexColor.substring(1) : hexColor;
        try {
            return 0xFF000000 | Integer.parseInt(digits, 16);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static <S> void sendInvalidColor(Adapter<S> a, S source) {
        a.feedback(source, Component.literal("Invalid hex color. Use format: #RRGGBB or RRGGBB")
                .withStyle(ChatFormatting.GRAY));
    }

    private static MutableComponent colorPreview(String label, int color) {
        return Component.literal(label + ": ")
                .append(Component.literal("\u25A0\u25A0\u25A0").withStyle(Style.EMPTY.withColor(color & 0xFFFFFF)));
    }

    private static <S> void sendPrimary(Adapter<S> a, S source, String message) {
        a.feedback(source, Component.literal(message).withStyle(Style.EMPTY.withColor(HevSettings.hudPrimaryColor & 0xFFFFFF)));
    }

    /** Opens the HEV config screen on the client thread. */
    public static void openConfigScreen() {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            if (client.screen instanceof HevConfigScreen configScreen) {
                configScreen.onClose();
            } else {
                client.setScreen(new HevConfigScreen(client.screen));
            }
        });
    }

    private HevCommands() {
    }
}
