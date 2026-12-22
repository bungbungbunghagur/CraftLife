package com.hlsave.hev;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

public class HevSubtitles {
   private static final Map<String, String> CAPTIONS = new HashMap<>();
   private static boolean captionsEnabled = false;

   public static void toggleCaptions() {
      captionsEnabled = !captionsEnabled;
      HevSettings.captionsEnabled = captionsEnabled;
      HevSettings.saveSettings();
   }

   public static boolean areCaptionsEnabled() {
      return HevSettings.captionsEnabled;
   }

   public static void displayCaption(String soundName) {
      if (HevSettings.captionsEnabled) {
         Minecraft client = Minecraft.getInstance();
         if (client.player != null) {
            if (!soundName.equals("power") && !soundName.equals("power_level_is")) {
               if (!isPowerNumber(soundName) && !soundName.contains("percent")) {
                  String caption = CAPTIONS.get(soundName);
                  if (caption != null) {
                     Component message = Component.literal("[HEV Suit] " + caption).setStyle(Style.EMPTY.withColor(HevSettings.hudPrimaryColor & 16777215));
                     client.player.displayClientMessage(message, false);
                  }
               }
            } else {
               String powerLevel = HevSounds.getPowerLevelFromQueue();
               if (powerLevel != null) {
                  Component message = Component.literal("[HEV Suit] Power: " + powerLevel + "%")
                     .setStyle(Style.EMPTY.withColor(HevSettings.hudPrimaryColor & 16777215));
                  client.player.displayClientMessage(message, false);
               }
            }
         }
      }
   }

   private static boolean isPowerNumber(String soundName) {
      try {
         Integer.parseInt(soundName);
         return true;
      } catch (NumberFormatException var2) {
         return false;
      }
   }

   static {
      CAPTIONS.put("major_laceration", "Major Lacerations Detected");
      CAPTIONS.put("minor_laceration", "Minor Lacerations Detected");
      CAPTIONS.put("major_fracture", "Major Fracture Detected");
      CAPTIONS.put("minor_fracture", "Minor Fracture Detected");
      CAPTIONS.put("blood_loss", "Blood Loss Detected");
      CAPTIONS.put("health_critical", "Warning: Vital Signs Critical");
      CAPTIONS.put("health_critical2", "Vital Signs are Dropping");
      CAPTIONS.put("morphine_administered", "Automatic Medical Systems Engaged. Morphine Administered.");
      CAPTIONS.put("seek_medical", "Seek Medical Attention");
      CAPTIONS.put("near_death", "Emergency! User Death Imminent");
      CAPTIONS.put("heat_damage", "Extreme Heat Damage Detected");
      CAPTIONS.put("shock_damage", "Electrical Damage Detected");
      CAPTIONS.put("chemical", "Warning: Hazardous Chemical Detected");
      CAPTIONS.put("ammunition_depleted", "Ammunition Depleted");
      CAPTIONS.put("armor_gone", "Armor Compromised");
      CAPTIONS.put("hev_damage", "HEV Damage Sustained");
      CAPTIONS.put("hev_general_fail", "HEV General Failure");
      CAPTIONS.put("hev_logon", "Welcome to the HEV Mark IV Protective System, for use in hazardous environment conditions.");
      CAPTIONS.put("weapon_pickup", "Weapon Acquired");
      CAPTIONS.put("ammo_pickup", "Ammunition Acquired");
      CAPTIONS.put("powermove_on", "Power assist movement activated");
      CAPTIONS.put("powermove_overload", "Warning: Power movement system overload");
      CAPTIONS.put("administering_medical", "Administering Medical Attention");
      CAPTIONS.put("insufficient_medical", "Insufficient Medical Supplies to repair damage");
      CAPTIONS.put("medical_repaired", "Medical Damage Repaired");
      CAPTIONS.put("radiation_detected", "Warning: Hazardous Radiation Levels Detected");
      CAPTIONS.put("geiger", "(Geiger Counter Clicking)");
      CAPTIONS.put("flatline", "User Fatality");
      CAPTIONS.put("power", "Power");
      CAPTIONS.put("power_level_is", "Power Level Is");
   }
}
