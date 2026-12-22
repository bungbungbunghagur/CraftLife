package com.hlsave.hev;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class HevConfigScreen extends Screen {
   private static final Pattern HEX_COLOR_PATTERN = Pattern.compile("^#?([0-9A-Fa-f]{6})$");
   private final Screen parent;
   private final List<HevConfigScreen.ConfigSection> sections;
   private final Map<AbstractWidget, Component> tooltips = new HashMap<>();
   private final Deque<HevConfigScreen.ConfigSection> sectionStack = new ArrayDeque<>();
   private HevConfigScreen.ConfigSection currentSection;
   private EditBox primaryColorField;
   private EditBox secondaryColorField;
   private AbstractSliderButton hevVolumeSlider;
   private Component statusMessage;
   private int statusMessageColor = -1;
   private int statusMessageTicks;

   public HevConfigScreen(Screen parent) {
      super(Component.translatable("hev_suit.config.title"));
      this.parent = parent;
      HevConfigScreen.ConfigSection healthAlertsSubmenu = new HevConfigScreen.ConfigSection(
         Component.literal("Health Alerts"),
         Component.literal("Control which health-related voice lines play."),
         List.of(
            new HevConfigScreen.ConfigToggle(
               Component.literal("Health Alerts"),
               Component.literal("Enable general health warning lines."),
               () -> HevSettings.healthAlertsEnabled,
               value -> HevSettings.healthAlertsEnabled = value
            ),
            new HevConfigScreen.ConfigToggle(
               Component.literal("Health Critical 2 Lines"),
               Component.literal("Play the alternate critical health voice lines."),
               () -> HevSettings.healthCritical2Enabled,
               value -> HevSettings.healthCritical2Enabled = value
            ),
            new HevConfigScreen.ConfigToggle(
               Component.literal("Seek Medical Lines"),
               Component.literal("Remind the player to seek medical attention when needed."),
               () -> HevSettings.seekMedicalEnabled,
               value -> HevSettings.seekMedicalEnabled = value
            ),
            new HevConfigScreen.ConfigToggle(
               Component.literal("Health Critical Lines"),
               Component.literal("Use the primary critical health announcements."),
               () -> HevSettings.healthCriticalEnabled,
               value -> HevSettings.healthCriticalEnabled = value
            ),
            new HevConfigScreen.ConfigToggle(
               Component.literal("Near Death Lines"),
               Component.literal("Play near-death warnings when health is almost gone."),
               () -> HevSettings.nearDeathEnabled,
               value -> HevSettings.nearDeathEnabled = value
            ),
            new HevConfigScreen.ConfigToggle(
               Component.literal("Insufficient Medical Supplies"),
               Component.literal("Warn when health is critical and no healing items are available."),
               () -> HevSettings.insufficientMedicalEnabled,
               value -> HevSettings.insufficientMedicalEnabled = value
            ),
            new HevConfigScreen.ConfigToggle(
               Component.literal("Administering Medical Attention"),
               Component.literal("Play totem-triggered administering medical lines."),
               () -> HevSettings.administeringMedicalEnabled,
               value -> HevSettings.administeringMedicalEnabled = value
            ),
            new HevConfigScreen.ConfigToggle(
               Component.literal("Death SFX"),
               Component.literal("Play the flatline when you die."),
               () -> HevSettings.deathSfxEnabled,
               value -> HevSettings.deathSfxEnabled = value
            ),
            new HevConfigScreen.ConfigToggle(
               Component.literal("Internal Bleeding Alerts"),
               Component.literal("Play internal bleeding warnings after severe explosive damage."),
               () -> HevSettings.internalBleedingEnabled,
               value -> HevSettings.internalBleedingEnabled = value
            )
         ),
         HevConfigScreen.SectionContent.NONE,
         List.of(),
         HevSettings::resetHealthAlerts
      );
      HevConfigScreen.ConfigSection weaponAlertsSubmenu = new HevConfigScreen.ConfigSection(
         Component.literal("Weapon Alerts"),
         Component.literal("Configure weapon pickup alerts."),
         List.of(
            new HevConfigScreen.ConfigToggle(
               Component.literal("Weapon Acquisition Alerts"),
               Component.literal("Play a notification when picking up a configured weapon."),
               () -> HevSettings.weaponPickupEnabled,
               value -> HevSettings.weaponPickupEnabled = value
            ),
            new HevConfigScreen.ConfigToggle(
               Component.literal("Ammunition Depletion Alerts"),
               Component.literal("Warn when your held ammo stack is consumed."),
               () -> HevSettings.ammoDepletedEnabled,
               value -> HevSettings.ammoDepletedEnabled = value
            )
         ),
         HevConfigScreen.SectionContent.NONE,
         List.of(),
         HevSettings::resetWeaponAlerts
      );
      this.sections = List.of(
         new HevConfigScreen.ConfigSection(
            Component.literal("Main Toggles"),
            Component.literal("Core HEV functionality and accessibility toggles."),
            List.of(
               new HevConfigScreen.ConfigToggle(
                  Component.literal("Enabled"),
                  Component.literal("Turn every single feature on or off."),
                  () -> HevSettings.hevSuitEnabled,
                  value -> HevSettings.hevSuitEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("PVP Mode"),
                  Component.literal("Minimize non essential alerts."),
                  () -> HevSettings.pvpModeEnabled,
                  value -> HevSettings.pvpModeEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("Captions"),
                  Component.literal("Display subtitles."),
                  () -> HevSettings.captionsEnabled,
                  value -> HevSettings.captionsEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("HL2-Style Flashlight"),
                  Component.literal("Off: HL1 point light on whatever you aim at. On: HL2 cone floodlight following your view."),
                  () -> HevSettings.hl2FlashlightEnabled,
                  value -> HevSettings.hl2FlashlightEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("Chatty Suit"),
                  Component.literal("Use the original shorter voice line cooldowns instead of the accurate HL1 timings."),
                  () -> HevSettings.chattySuitEnabled,
                  value -> HevSettings.chattySuitEnabled = value
               )
            ),
            HevConfigScreen.SectionContent.NONE,
            List.of(),
            HevSettings::resetMainToggles
         ),
         new HevConfigScreen.ConfigSection(
            Component.literal("HUD"),
            Component.literal("Enable or disable in-world overlays and debug helpers."),
            List.of(
               new HevConfigScreen.ConfigToggle(
                  Component.literal("Enabled"),
                  Component.literal("Toggle every HEV HUD element on screen."),
                  () -> HevSettings.hudEnabled,
                  value -> HevSettings.hudEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("HUD Health"),
                  Component.literal("Show your health converted to 100 to 0 on screen"),
                  () -> HevSettings.hudHealthEnabled,
                  value -> HevSettings.hudHealthEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("HUD Armor"),
                  Component.literal("Show your armor durability and protective value on screen."),
                  () -> HevSettings.hudArmorEnabled,
                  value -> HevSettings.hudArmorEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("HUD Ammo"),
                  Component.literal("Show the amount of blocks you are holding and how much is in your inventory."),
                  () -> HevSettings.hudAmmoEnabled,
                  value -> HevSettings.hudAmmoEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("HUD Flashlight"),
                  Component.literal("Show the flashlight battery gauge in the top-right corner."),
                  () -> HevSettings.hudFlashlightEnabled,
                  value -> HevSettings.hudFlashlightEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("Damage Indicators"),
                  Component.literal("Show directional hit indicators when you take damage."),
                  () -> HevSettings.damageIndicatorsEnabled,
                  value -> HevSettings.damageIndicatorsEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("Threat Indicators"),
                  Component.literal("Show directional indicators pointing to where hostile entitys are."),
                  () -> HevSettings.threatIndicatorsEnabled,
                  value -> HevSettings.threatIndicatorsEnabled = value
               )
            ),
            HevConfigScreen.SectionContent.NONE,
            List.of(),
            HevSettings::resetHudToggles
         ),
         new HevConfigScreen.ConfigSection(
            Component.literal("HUD Colors"),
            Component.literal("Adjust HUD colors using hex values (e.g. #FFAA00)."),
            List.of(),
            HevConfigScreen.SectionContent.HUD_COLORS,
            List.of(),
            HevSettings::resetHudColors
         ),
         new HevConfigScreen.ConfigSection(
            Component.literal("Audible Alerts"),
            Component.literal("Choose which suit voice alerts are allowed to play."),
            List.of(
               new HevConfigScreen.ConfigToggle(
                  Component.literal("Fracture Alerts"),
                  Component.literal("Play fracture detection voice lines."),
                  () -> HevSettings.fracturesEnabled,
                  value -> HevSettings.fracturesEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("Blood Loss Alerts"),
                  Component.literal("Trigger blood-loss specific warnings."),
                  () -> HevSettings.bloodLossEnabled,
                  value -> HevSettings.bloodLossEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("Morphine Lines"),
                  Component.literal("Allow morphine administration announcements."),
                  () -> HevSettings.morphineEnabled,
                  value -> HevSettings.morphineEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("Armor Durability Alerts"),
                  Component.literal("Warn when armor pieces are close to breaking."),
                  () -> HevSettings.armorDurabilityEnabled,
                  value -> HevSettings.armorDurabilityEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("Heat Damage Alerts"),
                  Component.literal("Announce when the suit detects fire or lava damage."),
                  () -> HevSettings.heatDamageEnabled,
                  value -> HevSettings.heatDamageEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("Shock Damage Alerts"),
                  Component.literal("Play electrical hazard warnings."),
                  () -> HevSettings.shockDamageEnabled,
                  value -> HevSettings.shockDamageEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("Chemical Damage Alerts"),
                  Component.literal("Enable chemical exposure notifications."),
                  () -> HevSettings.chemicalDamageEnabled,
                  value -> HevSettings.chemicalDamageEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("HEV Damage Alerts"),
                  Component.literal("Play damage callouts as your armor degrades."),
                  () -> HevSettings.hevDamageEnabled,
                  value -> HevSettings.hevDamageEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("Power Armor Overload"),
                  Component.literal("Alert when elytra armor overloads."),
                  () -> HevSettings.powerArmorOverloadEnabled,
                  value -> HevSettings.powerArmorOverloadEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("HEV Logon"),
                  Component.literal("Play the HEV logon when equipping HEV chestplates."),
                  () -> HevSettings.hevLogonEnabled,
                  value -> HevSettings.hevLogonEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("Elytra Equip SFX"),
                  Component.literal("Play the power-move sound when equipping elytra."),
                  () -> HevSettings.elytraEquipSfxEnabled,
                  value -> HevSettings.elytraEquipSfxEnabled = value
               ),
               new HevConfigScreen.ConfigToggle(
                  Component.literal("Radiation Alerts"),
                  Component.literal("Enable Geiger counter effects inside basalt deltas."),
                  () -> HevSettings.radiationSfxEnabled,
                  value -> HevSettings.radiationSfxEnabled = value
               )
            ),
            HevConfigScreen.SectionContent.VOLUME,
            List.of(healthAlertsSubmenu, weaponAlertsSubmenu),
            HevSettings::resetAudibleAlerts
         )
      );
   }

   protected void init() {
      super.init();
      this.clearWidgets();
      this.tooltips.clear();
      this.primaryColorField = null;
      this.secondaryColorField = null;
      this.hevVolumeSlider = null;
      this.clearStatus();
      if (this.currentSection == null) {
         this.sectionStack.clear();
         this.initSectionSelection();
      } else {
         this.initToggleView(this.currentSection);
      }
   }

   private void initSectionSelection() {
      int buttonWidth = 200;
      int buttonHeight = 20;
      int verticalSpacing = 26;
      int startY = 70;
      int startX = (this.width - buttonWidth) / 2;

      for (int index = 0; index < this.sections.size(); index++) {
         HevConfigScreen.ConfigSection section = this.sections.get(index);
         int y = startY + index * verticalSpacing;
         Button button = Button.builder(section.title(), press -> this.openRootSection(section)).bounds(startX, y, buttonWidth, buttonHeight).build();
         this.addRenderableWidget(button);
         this.registerTooltip(button, section.description());
      }

      Button doneButton = Button.builder(Component.translatable("gui.done"), buttonx -> this.onClose())
         .bounds(this.width / 2 - 80, this.height - 32, 160, 20)
         .build();
      this.addRenderableWidget(doneButton);
   }

   private void initToggleView(HevConfigScreen.ConfigSection section) {
      int columns = 2;
      int buttonWidth = 160;
      int buttonHeight = 20;
      int verticalSpacing = 24;
      int horizontalSpacing = 12;
      int totalGridWidth = columns * buttonWidth + (columns - 1) * horizontalSpacing;
      int startX = (this.width - totalGridWidth) / 2;
      int startY = 70;
      int contentBottom = startY;
      int slotIndex = 0;
      List<HevConfigScreen.ConfigToggle> toggles = section.toggles();

      for (HevConfigScreen.ConfigToggle toggle : toggles) {
         int column = slotIndex % columns;
         int row = slotIndex / columns;
         int x = startX + column * (buttonWidth + horizontalSpacing);
         int y = startY + row * verticalSpacing;
         CycleButton<Boolean> button = CycleButton.onOffBuilder(toggle.get()).create(x, y, buttonWidth, buttonHeight, toggle.label(), (widget, value) -> {
            toggle.set(value);
            HevSettings.saveSettings();
         });
         this.addRenderableWidget(button);
         this.registerTooltip(button, toggle.tooltip());
         contentBottom = Math.max(contentBottom, y + buttonHeight);
         slotIndex++;
      }

      List<HevConfigScreen.ConfigSection> childSections = section.children();
      if (!childSections.isEmpty()) {
         int childY = contentBottom;
         if (!toggles.isEmpty()) {
            childY = contentBottom + 16;
         }

         for (HevConfigScreen.ConfigSection child : childSections) {
            Button submenuButton = Button.builder(child.title(), buttonx -> this.openChildSection(section, child))
               .bounds(startX, childY, totalGridWidth, buttonHeight)
               .build();
            this.addRenderableWidget(submenuButton);
            this.registerTooltip(submenuButton, child.description());
            childY += buttonHeight + 6;
            contentBottom = Math.max(contentBottom, childY);
         }
      }

      if (section.content() == HevConfigScreen.SectionContent.HUD_COLORS) {
         int var23;
         if (!toggles.isEmpty()) {
            var23 = contentBottom + 24;
         } else {
            var23 = contentBottom + 8;
         }

         int colorsBottom = this.initColorControls(var23);
         contentBottom = Math.max(contentBottom, colorsBottom);
      }

      if (section.content() == HevConfigScreen.SectionContent.VOLUME) {
         int var24;
         if (!toggles.isEmpty()) {
            var24 = contentBottom + 24;
         } else {
            var24 = contentBottom + 8;
         }

         int volumeBottom = this.initVolumeControl(var24);
         contentBottom = Math.max(contentBottom, volumeBottom);
      }

      if (section.resetAction() != null) {
         int resetWidth = Math.min(200, totalGridWidth);
         int resetX = (this.width - resetWidth) / 2;
         int resetY = Math.min(this.height - 64, contentBottom + 24);
         Button resetButton = Button.builder(Component.literal("Reset Section"), buttonx -> {
            section.resetAction().run();
            HevSettings.saveSettings();
            Component message = Component.literal(section.title().getString() + " reset to defaults.");
            this.init();
            this.showStatus(message, HevSettings.hudPrimaryColor);
         }).bounds(resetX, resetY, resetWidth, 20).build();
         this.addRenderableWidget(resetButton);
         this.registerTooltip(resetButton, Component.literal("Restore the default values for this section."));
         contentBottom = Math.max(contentBottom, resetY + 20);
      }

      int navigationY = this.height - 32;
      Button backButton = Button.builder(Component.translatable("gui.back"), buttonx -> {
         if (!this.sectionStack.isEmpty()) {
            this.currentSection = this.sectionStack.pop();
         } else {
            this.currentSection = null;
         }

         this.init();
      }).bounds(this.width / 2 - 160, navigationY, 120, 20).build();
      this.addRenderableWidget(backButton);
      Button doneButton = Button.builder(Component.translatable("gui.done"), buttonx -> this.onClose())
         .bounds(this.width / 2 + 40, navigationY, 120, 20)
         .build();
      this.addRenderableWidget(doneButton);
   }

   private int initColorControls(int startY) {
      int fieldWidth = 120;
      int buttonWidth = 90;
      int spacing = 8;
      int rowSpacing = 28;
      int totalWidth = fieldWidth + spacing + buttonWidth;
      int startX = (this.width - totalWidth) / 2;
      this.primaryColorField = new EditBox(this.font, startX, startY, fieldWidth, 20, Component.literal("Primary Color"));
      this.primaryColorField.setMaxLength(7);
      this.primaryColorField.setFilter(this::isColorInput);
      this.primaryColorField.setHint(Component.literal("#RRGGBB"));
      this.primaryColorField.setValue(this.formatColor(HevSettings.hudPrimaryColor));
      this.primaryColorField.setResponder(value -> this.clearStatus());
      this.primaryColorField.setTextColor(-1);
      this.addRenderableWidget(this.primaryColorField);
      this.registerTooltip(this.primaryColorField, Component.literal("Enter a hex color like #FFAA00 to update the HUD's primary accent."));
      Button applyPrimary = Button.builder(Component.literal("Apply"), button -> this.applyPrimaryColor())
         .bounds(startX + fieldWidth + spacing, startY, buttonWidth, 20)
         .build();
      this.addRenderableWidget(applyPrimary);
      this.registerTooltip(applyPrimary, Component.literal("Apply the entered primary accent color."));
      int y = startY + rowSpacing;
      this.secondaryColorField = new EditBox(this.font, startX, y, fieldWidth, 20, Component.literal("Secondary Color"));
      this.secondaryColorField.setMaxLength(7);
      this.secondaryColorField.setFilter(this::isColorInput);
      this.secondaryColorField.setHint(Component.literal("#RRGGBB"));
      this.secondaryColorField.setValue(this.formatColor(HevSettings.hudSecondaryColor));
      this.secondaryColorField.setResponder(value -> this.clearStatus());
      this.secondaryColorField.setTextColor(-1);
      this.addRenderableWidget(this.secondaryColorField);
      this.registerTooltip(this.secondaryColorField, Component.literal("Enter a hex color like #D97F00 for the HUD's secondary accent."));
      Button applySecondary = Button.builder(Component.literal("Apply"), button -> this.applySecondaryColor())
         .bounds(startX + fieldWidth + spacing, y, buttonWidth, 20)
         .build();
      this.addRenderableWidget(applySecondary);
      this.registerTooltip(applySecondary, Component.literal("Apply the entered secondary accent color."));
      y += rowSpacing;
      Button syncButton = Button.builder(Component.literal("Sync Secondary to Primary"), button -> this.syncColorsFromPrimary())
         .bounds(startX, y, totalWidth, 20)
         .build();
      this.addRenderableWidget(syncButton);
      this.registerTooltip(syncButton, Component.literal("Set both colors using the primary value and auto-calculate a darker secondary."));
      return y + 20;
   }

   private int initVolumeControl(int startY) {
      int sliderWidth = 200;
      int sliderHeight = 20;
      int x = (this.width - sliderWidth) / 2;
      double initialValue = Math.max(0.0, Math.min(1.0, (double)HevSettings.hevVolumeMul));
      this.hevVolumeSlider = new AbstractSliderButton(x, startY, sliderWidth, sliderHeight, volumeSliderText(initialValue), initialValue) {
         protected void updateMessage() {
            this.setMessage(HevConfigScreen.volumeSliderText(this.value));
         }

         protected void applyValue() {
            HevSettings.hevVolumeMul = (float)this.value;
            HevSettings.saveSettings();
         }
      };
      this.addRenderableWidget(this.hevVolumeSlider);
      this.registerTooltip(this.hevVolumeSlider, Component.literal("Adjust Voice Volume"));
      return startY + sliderHeight;
   }

   private static Component volumeSliderText(double value) {
      return Component.literal("HEV Volume: " + Math.round(value * 100.0) + "%");
   }

   private void openSection(HevConfigScreen.ConfigSection section) {
      this.currentSection = section;
      this.init();
   }

   private void openRootSection(HevConfigScreen.ConfigSection section) {
      this.sectionStack.clear();
      this.openSection(section);
   }

   private void openChildSection(HevConfigScreen.ConfigSection parent, HevConfigScreen.ConfigSection child) {
      this.sectionStack.push(parent);
      this.openSection(child);
   }

   private void registerTooltip(AbstractWidget widget, Component tooltip) {
      if (tooltip != null && widget != null) {
         this.tooltips.put(widget, tooltip);
      }
   }

   private void applyPrimaryColor() {
      if (this.primaryColorField != null) {
         Integer color = this.parseHexColor(this.primaryColorField.getValue());
         if (color == null) {
            this.primaryColorField.setTextColor(-43691);
            this.showStatus(Component.literal("Invalid primary hex color. Use #RRGGBB."), 16733525);
         } else {
            this.primaryColorField.setTextColor(-1);
            HevSettings.hudPrimaryColor = color;
            HevSettings.saveSettings();
            this.primaryColorField.setValue(this.formatColor(color));
            this.showStatus(Component.literal("Primary HUD color updated."), color);
         }
      }
   }

   private void applySecondaryColor() {
      if (this.secondaryColorField != null) {
         Integer color = this.parseHexColor(this.secondaryColorField.getValue());
         if (color == null) {
            this.secondaryColorField.setTextColor(-43691);
            this.showStatus(Component.literal("Invalid secondary hex color. Use #RRGGBB."), 16733525);
         } else {
            this.secondaryColorField.setTextColor(-1);
            HevSettings.hudSecondaryColor = color;
            HevSettings.saveSettings();
            this.secondaryColorField.setValue(this.formatColor(color));
            this.showStatus(Component.literal("Secondary HUD color updated."), color);
         }
      }
   }

   private void syncColorsFromPrimary() {
      if (this.primaryColorField != null && this.secondaryColorField != null) {
         Integer color = this.parseHexColor(this.primaryColorField.getValue());
         if (color == null) {
            this.primaryColorField.setTextColor(-43691);
            this.showStatus(Component.literal("Enter a valid primary hex color before syncing."), 16733525);
         } else {
            this.primaryColorField.setTextColor(-1);
            int primary = color;
            int secondary = HevSettings.calculateDarkerShade(primary);
            HevSettings.hudPrimaryColor = primary;
            HevSettings.hudSecondaryColor = secondary;
            HevSettings.saveSettings();
            this.primaryColorField.setValue(this.formatColor(primary));
            this.secondaryColorField.setValue(this.formatColor(secondary));
            this.secondaryColorField.setTextColor(-1);
            this.showStatus(Component.literal("HUD colors synced from primary."), primary);
         }
      }
   }

   private boolean isColorInput(String value) {
      if (value != null && !value.isEmpty()) {
         String trimmed = value.startsWith("#") ? value.substring(1) : value;
         if (trimmed.length() > 6) {
            return false;
         } else {
            for (int i = 0; i < trimmed.length(); i++) {
               char c = trimmed.charAt(i);
               boolean hex = c >= '0' && c <= '9' || c >= 'a' && c <= 'f' || c >= 'A' && c <= 'F';
               if (!hex) {
                  return false;
               }
            }

            return true;
         }
      } else {
         return true;
      }
   }

   private Integer parseHexColor(String raw) {
      if (raw == null) {
         return null;
      } else {
         String trimmed = raw.trim();
         if (trimmed.isEmpty()) {
            return null;
         } else if (!HEX_COLOR_PATTERN.matcher(trimmed).matches()) {
            return null;
         } else {
            if (trimmed.startsWith("#")) {
               trimmed = trimmed.substring(1);
            }

            try {
               return 0xFF000000 | Integer.parseInt(trimmed, 16);
            } catch (NumberFormatException var4) {
               return null;
            }
         }
      }
   }

   private String formatColor(int color) {
      return String.format("#%06X", color & 16777215);
   }

   private void showStatus(Component message, int rgbColor) {
      this.statusMessage = message;
      this.statusMessageColor = 0xFF000000 | rgbColor & 16777215;
      this.statusMessageTicks = 100;
   }

   private void drawColorPreview(GuiGraphics context, EditBox field, int color) {
      int size = 10;
      int x = field.getX() - size - 6;
      int y = field.getY() + (field.getHeight() - size) / 2;
      int argb = 0xFF000000 | color & 16777215;
      context.fill(x - 1, y - 1, x + size + 1, y + size + 1, -16777216);
      context.fill(x, y, x + size, y + size, argb);
   }

   private void clearStatus() {
      this.statusMessage = null;
      this.statusMessageTicks = 0;
      if (this.primaryColorField != null) {
         this.primaryColorField.setTextColor(-1);
      }

      if (this.secondaryColorField != null) {
         this.secondaryColorField.setTextColor(-1);
      }
   }

   public void onClose() {
      HevSettings.saveSettings();
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
      super.render(context, mouseX, mouseY, delta);
      context.drawCenteredString(this.font, this.title, this.width / 2, 25, HevSettings.hudPrimaryColor);
      if (this.currentSection == null) {
         context.drawCenteredString(this.font, Component.translatable("hev_suit.config.subtitle"), this.width / 2, 44, 16777215);
      } else {
         context.drawCenteredString(this.font, this.currentSection.title(), this.width / 2, 44, 16777215);
         Component description = this.currentSection.description();
         if (description != null) {
            context.drawCenteredString(this.font, description, this.width / 2, 58, 10526880);
         }
      }

      if (this.currentSection != null && this.currentSection.content() == HevConfigScreen.SectionContent.HUD_COLORS) {
         if (this.primaryColorField != null) {
            this.drawColorPreview(context, this.primaryColorField, HevSettings.hudPrimaryColor);
         }

         if (this.secondaryColorField != null) {
            this.drawColorPreview(context, this.secondaryColorField, HevSettings.hudSecondaryColor);
         }
      }

      for (Entry<AbstractWidget, Component> entry : this.tooltips.entrySet()) {
         AbstractWidget widget = entry.getKey();
         if (widget.isMouseOver(mouseX, mouseY)) {
            context.renderTooltip(this.font, entry.getValue(), mouseX, mouseY);
            break;
         }
      }

      if (this.statusMessage != null && this.statusMessageTicks > 0) {
         context.drawCenteredString(this.font, this.statusMessage, this.width / 2, this.height - 52, this.statusMessageColor);
         this.statusMessageTicks--;
         if (this.statusMessageTicks <= 0) {
            this.statusMessage = null;
         }
      }
   }

   private record ConfigSection(
      Component title,
      Component description,
      List<HevConfigScreen.ConfigToggle> toggles,
      HevConfigScreen.SectionContent content,
      List<HevConfigScreen.ConfigSection> children,
      Runnable resetAction
   ) {
   }

   private record ConfigToggle(Component label, Component tooltip, BooleanSupplier getter, Consumer<Boolean> setter) {
      boolean get() {
         return this.getter.getAsBoolean();
      }

      void set(boolean value) {
         this.setter.accept(value);
      }
   }

   private static enum SectionContent {
      NONE,
      HUD_COLORS,
      VOLUME;
   }
}
