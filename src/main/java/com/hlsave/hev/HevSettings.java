package com.hlsave.hev;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class HevSettings {
   private static final Logger LOGGER = LogManager.getLogger("HevSettings");
   private static final File CONFIG_FILE = new File("config/hev_suit_settings.json");
   private static final Gson GSON = new Gson();
   private static final List<String> DEFAULT_WEAPON_KEYWORDS = List.of("sword", "bow", "crossbow", "trident", "mace");
   private static final boolean DEFAULT_HEV_SUIT_ENABLED = true;
   private static final boolean DEFAULT_ARMOR_DURABILITY_ENABLED = true;
   private static final boolean DEFAULT_HEALTH_ALERTS_ENABLED = true;
   private static final boolean DEFAULT_HUD_ENABLED = true;
   private static final boolean DEFAULT_FRACTURES_ENABLED = true;
   private static final boolean DEFAULT_HEAT_DAMAGE_ENABLED = true;
   private static final boolean DEFAULT_BLOOD_LOSS_ENABLED = true;
   private static final boolean DEFAULT_SHOCK_DAMAGE_ENABLED = true;
   private static final boolean DEFAULT_CHEMICAL_DAMAGE_ENABLED = true;
   private static final boolean DEFAULT_PVP_MODE_ENABLED = false;
   private static final boolean DEFAULT_MORPHINE_ENABLED = true;
   private static final boolean DEFAULT_HEALTH_CRITICAL_2_ENABLED = true;
   private static final boolean DEFAULT_SEEK_MEDICAL_ENABLED = true;
   private static final boolean DEFAULT_HEALTH_CRITICAL_ENABLED = true;
   private static final boolean DEFAULT_NEAR_DEATH_ENABLED = true;
   private static final boolean DEFAULT_CAPTIONS_ENABLED = false;
   private static final boolean DEFAULT_DAMAGE_INDICATORS_ENABLED = true;
   private static final boolean DEFAULT_HUD_HEALTH_ENABLED = true;
   private static final boolean DEFAULT_HUD_ARMOR_ENABLED = true;
   private static final boolean DEFAULT_HUD_AMMO_ENABLED = true;
   private static final boolean DEFAULT_HUD_FLASHLIGHT_ENABLED = true;
   private static final boolean DEFAULT_THREAT_INDICATORS_ENABLED = false;
   private static final boolean DEFAULT_HUD_ALIGNMENT_MODE = false;
   private static final boolean DEFAULT_INSUFFICIENT_MEDICAL_ENABLED = false;
   private static final boolean DEFAULT_HEV_DAMAGE_ENABLED = false;
   private static final boolean DEFAULT_POWER_ARMOR_OVERLOAD_ENABLED = false;
   private static final boolean DEFAULT_ADMINISTERING_MEDICAL_ENABLED = false;
   private static final boolean DEFAULT_DEATH_SFX_ENABLED = true;
   private static final boolean DEFAULT_WEAPON_PICKUP_ENABLED = false;
   private static final boolean DEFAULT_AMMO_DEPLETED_ENABLED = true;
   private static final boolean DEFAULT_HEV_LOGON_ENABLED = true;
   private static final boolean DEFAULT_ELYTRA_EQUIP_SFX_ENABLED = false;
   private static final boolean DEFAULT_INTERNAL_BLEEDING_ENABLED = true;
   private static final boolean DEFAULT_RADIATION_SFX_ENABLED = true;
   private static final int DEFAULT_HUD_PRIMARY_COLOR = -20992;
   private static final int DEFAULT_HUD_SECONDARY_COLOR = -7643648;
   private static final float DEFAULT_HEV_VOLUME_MUL = 1.0F;
   private static final boolean DEFAULT_HL2_FLASHLIGHT_ENABLED = false;
   private static final boolean DEFAULT_CHATTY_SUIT_ENABLED = false;
   public static boolean hevSuitEnabled = true;
   public static boolean armorDurabilityEnabled = true;
   public static boolean healthAlertsEnabled = true;
   public static boolean hudEnabled = true;
   public static boolean fracturesEnabled = true;
   public static boolean heatDamageEnabled = true;
   public static boolean bloodLossEnabled = true;
   public static boolean shockDamageEnabled = true;
   public static boolean chemicalDamageEnabled = true;
   public static boolean pvpModeEnabled = false;
   public static boolean morphineEnabled = true;
   public static boolean healthCritical2Enabled = true;
   public static boolean seekMedicalEnabled = true;
   public static boolean healthCriticalEnabled = true;
   public static boolean nearDeathEnabled = true;
   public static boolean captionsEnabled = false;
   public static boolean damageIndicatorsEnabled = true;
   public static boolean hudHealthEnabled = true;
   public static boolean hudArmorEnabled = true;
   public static boolean hudAmmoEnabled = true;
   public static boolean hudFlashlightEnabled = true;
   public static boolean threatIndicatorsEnabled = false;
   public static boolean hudAlignmentMode = false;
   public static boolean insufficientMedicalEnabled = false;
   public static boolean hevDamageEnabled = false;
   public static boolean powerArmorOverloadEnabled = false;
   public static boolean administeringMedicalEnabled = false;
   public static boolean deathSfxEnabled = true;
   public static boolean weaponPickupEnabled = false;
   public static boolean ammoDepletedEnabled = true;
   public static boolean hevLogonEnabled = true;
   public static boolean elytraEquipSfxEnabled = false;
   public static boolean internalBleedingEnabled = true;
   public static boolean radiationSfxEnabled = true;
   public static boolean hl2FlashlightEnabled = false;
   public static boolean chattySuitEnabled = false;
   public static int hudPrimaryColor = -20992;
   public static int hudSecondaryColor = -7643648;
   public static float hevVolumeMul = 1.0F;
   public static List<String> weaponKeywords = new ArrayList<>(DEFAULT_WEAPON_KEYWORDS);

   public static void loadSettings() {
      if (CONFIG_FILE.exists()) {
         try (FileReader reader = new FileReader(CONFIG_FILE)) {
            JsonObject json = (JsonObject)GSON.fromJson(reader, JsonObject.class);
            hevSuitEnabled = getOrDefault(json, "hevSuitEnabled", true);
            armorDurabilityEnabled = getOrDefault(json, "armorDurabilityEnabled", true);
            healthAlertsEnabled = getOrDefault(json, "healthAlertsEnabled", true);
            hudEnabled = getOrDefault(json, "hudEnabled", true);
            fracturesEnabled = getOrDefault(json, "fracturesEnabled", true);
            heatDamageEnabled = getOrDefault(json, "heatDamageEnabled", true);
            bloodLossEnabled = getOrDefault(json, "bloodLossEnabled", true);
            shockDamageEnabled = getOrDefault(json, "shockDamageEnabled", true);
            chemicalDamageEnabled = getOrDefault(json, "chemicalDamageEnabled", true);
            pvpModeEnabled = getOrDefault(json, "pvpModeEnabled", false);
            morphineEnabled = getOrDefault(json, "morphineEnabled", true);
            healthCritical2Enabled = getOrDefault(json, "healthCritical2Enabled", true);
            seekMedicalEnabled = getOrDefault(json, "seekMedicalEnabled", true);
            healthCriticalEnabled = getOrDefault(json, "healthCriticalEnabled", true);
            nearDeathEnabled = getOrDefault(json, "nearDeathEnabled", true);
            captionsEnabled = getOrDefault(json, "captionsEnabled", false);
            damageIndicatorsEnabled = getOrDefault(json, "damageIndicatorsEnabled", true);
            hudHealthEnabled = getOrDefault(json, "hudHealthEnabled", true);
            hudArmorEnabled = getOrDefault(json, "hudArmorEnabled", true);
            hudAmmoEnabled = getOrDefault(json, "hudAmmoEnabled", true);
            hudFlashlightEnabled = getOrDefault(json, "hudFlashlightEnabled", true);
            threatIndicatorsEnabled = getOrDefault(json, "threatIndicatorsEnabled", false);
            hudAlignmentMode = getOrDefault(json, "hudAlignmentMode", false);
            insufficientMedicalEnabled = getOrDefault(json, "insufficientMedicalEnabled", false);
            hevDamageEnabled = getOrDefault(json, "hevDamageEnabled", false);
            powerArmorOverloadEnabled = getOrDefault(json, "powerArmorOverloadEnabled", false);
            administeringMedicalEnabled = getOrDefault(json, "administeringMedicalEnabled", false);
            deathSfxEnabled = getOrDefault(json, "deathSfxEnabled", true);
            weaponPickupEnabled = getOrDefault(json, "weaponPickupEnabled", false);
            ammoDepletedEnabled = getOrDefault(json, "ammoDepletedEnabled", true);
            hevLogonEnabled = getOrDefault(json, "hevLogonEnabled", true);
            elytraEquipSfxEnabled = getOrDefault(json, "elytraEquipSfxEnabled", false);
            internalBleedingEnabled = getOrDefault(json, "internalBleedingEnabled", true);
            radiationSfxEnabled = getOrDefault(json, "radiationSfxEnabled", true);
            hl2FlashlightEnabled = getOrDefault(json, "hl2FlashlightEnabled", false);
            chattySuitEnabled = getOrDefault(json, "chattySuitEnabled", false);
            hudPrimaryColor = getOrDefaultInt(json, "hudPrimaryColor", -20992);
            hudSecondaryColor = getOrDefaultInt(json, "hudSecondaryColor", -7643648);
            hevVolumeMul = getOrDefaultFloat(json, "hevVolumeMul", 1.0F);
            weaponKeywords = getStringList(json, "weaponKeywords", DEFAULT_WEAPON_KEYWORDS);
         } catch (IOException var5) {
            LOGGER.error("Failed to load settings", var5);
         }
      }
   }

   private static boolean getOrDefault(JsonObject json, String key, boolean defaultValue) {
      return json.has(key) ? json.get(key).getAsBoolean() : defaultValue;
   }

   private static int getOrDefaultInt(JsonObject json, String key, int defaultValue) {
      return json.has(key) ? json.get(key).getAsInt() : defaultValue;
   }

   private static float getOrDefaultFloat(JsonObject json, String key, float defaultValue) {
      return !json.has(key) ? defaultValue : Math.max(0.0F, Math.min(1.0F, json.get(key).getAsFloat()));
   }

   private static List<String> getStringList(JsonObject json, String key, List<String> defaultValue) {
      if (!json.has(key)) {
         return new ArrayList<>(defaultValue);
      } else {
         JsonElement element = json.get(key);
         List<String> result = new ArrayList<>();
         if (element.isJsonArray()) {
            for (JsonElement entry : element.getAsJsonArray()) {
               if (entry.isJsonPrimitive()) {
                  String value = entry.getAsString().trim().toLowerCase();
                  if (!value.isEmpty()) {
                     result.add(value);
                  }
               }
            }
         } else if (element.isJsonPrimitive()) {
            String[] parts = element.getAsString().split(",");

            for (String part : parts) {
               String value = part.trim().toLowerCase();
               if (!value.isEmpty()) {
                  result.add(value);
               }
            }
         }

         if (result.isEmpty()) {
            result.addAll(defaultValue);
         }

         return result;
      }
   }

   public static void saveSettings() {
      JsonObject json = new JsonObject();
      json.addProperty("hevSuitEnabled", hevSuitEnabled);
      json.addProperty("armorDurabilityEnabled", armorDurabilityEnabled);
      json.addProperty("healthAlertsEnabled", healthAlertsEnabled);
      json.addProperty("hudEnabled", hudEnabled);
      json.addProperty("fracturesEnabled", fracturesEnabled);
      json.addProperty("heatDamageEnabled", heatDamageEnabled);
      json.addProperty("bloodLossEnabled", bloodLossEnabled);
      json.addProperty("shockDamageEnabled", shockDamageEnabled);
      json.addProperty("chemicalDamageEnabled", chemicalDamageEnabled);
      json.addProperty("pvpModeEnabled", pvpModeEnabled);
      json.addProperty("morphineEnabled", morphineEnabled);
      json.addProperty("healthCritical2Enabled", healthCritical2Enabled);
      json.addProperty("seekMedicalEnabled", seekMedicalEnabled);
      json.addProperty("healthCriticalEnabled", healthCriticalEnabled);
      json.addProperty("nearDeathEnabled", nearDeathEnabled);
      json.addProperty("captionsEnabled", captionsEnabled);
      json.addProperty("damageIndicatorsEnabled", damageIndicatorsEnabled);
      json.addProperty("hudHealthEnabled", hudHealthEnabled);
      json.addProperty("hudArmorEnabled", hudArmorEnabled);
      json.addProperty("hudAmmoEnabled", hudAmmoEnabled);
      json.addProperty("hudFlashlightEnabled", hudFlashlightEnabled);
      json.addProperty("threatIndicatorsEnabled", threatIndicatorsEnabled);
      json.addProperty("hudAlignmentMode", hudAlignmentMode);
      json.addProperty("insufficientMedicalEnabled", insufficientMedicalEnabled);
      json.addProperty("hevDamageEnabled", hevDamageEnabled);
      json.addProperty("powerArmorOverloadEnabled", powerArmorOverloadEnabled);
      json.addProperty("administeringMedicalEnabled", administeringMedicalEnabled);
      json.addProperty("deathSfxEnabled", deathSfxEnabled);
      json.addProperty("weaponPickupEnabled", weaponPickupEnabled);
      json.addProperty("ammoDepletedEnabled", ammoDepletedEnabled);
      json.addProperty("hevLogonEnabled", hevLogonEnabled);
      json.addProperty("elytraEquipSfxEnabled", elytraEquipSfxEnabled);
      json.addProperty("internalBleedingEnabled", internalBleedingEnabled);
      json.addProperty("radiationSfxEnabled", radiationSfxEnabled);
      json.addProperty("hl2FlashlightEnabled", hl2FlashlightEnabled);
      json.addProperty("chattySuitEnabled", chattySuitEnabled);
      json.addProperty("hudPrimaryColor", hudPrimaryColor);
      json.addProperty("hudSecondaryColor", hudSecondaryColor);
      json.addProperty("hevVolumeMul", hevVolumeMul);
      JsonArray keywordArray = new JsonArray();

      for (String keyword : weaponKeywords) {
         keywordArray.add(keyword);
      }

      json.add("weaponKeywords", keywordArray);

      try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
         GSON.toJson(json, writer);
      } catch (IOException var7) {
         LOGGER.error("Failed to save settings", var7);
      }
   }

   public static void resetMainToggles() {
      hevSuitEnabled = true;
      pvpModeEnabled = false;
      captionsEnabled = false;
      hl2FlashlightEnabled = false;
      chattySuitEnabled = false;
   }

   public static void resetHudToggles() {
      hudEnabled = true;
      hudHealthEnabled = true;
      hudArmorEnabled = true;
      hudAmmoEnabled = true;
      hudFlashlightEnabled = true;
      damageIndicatorsEnabled = true;
      threatIndicatorsEnabled = false;
   }

   public static void resetHudColors() {
      hudPrimaryColor = -20992;
      hudSecondaryColor = -7643648;
   }

   public static void resetAudibleAlerts() {
      hevVolumeMul = 1.0F;
      fracturesEnabled = true;
      bloodLossEnabled = true;
      morphineEnabled = true;
      armorDurabilityEnabled = true;
      heatDamageEnabled = true;
      shockDamageEnabled = true;
      chemicalDamageEnabled = true;
      hevDamageEnabled = false;
      powerArmorOverloadEnabled = false;
      hevLogonEnabled = true;
      elytraEquipSfxEnabled = false;
      radiationSfxEnabled = true;
   }

   public static void resetHealthAlerts() {
      healthAlertsEnabled = true;
      healthCritical2Enabled = true;
      seekMedicalEnabled = true;
      healthCriticalEnabled = true;
      nearDeathEnabled = true;
      insufficientMedicalEnabled = false;
      administeringMedicalEnabled = false;
      deathSfxEnabled = true;
      internalBleedingEnabled = true;
   }

   public static void resetWeaponAlerts() {
      weaponPickupEnabled = false;
      ammoDepletedEnabled = true;
      weaponKeywords = new ArrayList<>(DEFAULT_WEAPON_KEYWORDS);
   }

   public static int calculateDarkerShade(int color) {
      float darkenFactor = 0.65F;
      int a = color >> 24 & 0xFF;
      int r = color >> 16 & 0xFF;
      int g = color >> 8 & 0xFF;
      int b = color & 0xFF;
      r = Math.max(0, Math.round(r * darkenFactor));
      g = Math.max(0, Math.round(g * darkenFactor));
      b = Math.max(0, Math.round(b * darkenFactor));
      return a << 24 | r << 16 | g << 8 | b;
   }
}
