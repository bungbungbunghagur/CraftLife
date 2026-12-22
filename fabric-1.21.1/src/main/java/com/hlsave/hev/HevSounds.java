package com.hlsave.hev;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class HevSounds {
   private static final Logger LOGGER = LogManager.getLogger("HevSounds");
   static final Map<String, SoundEvent> SOUND_EVENTS = new HashMap<>();
   private static final Random RANDOM = new Random();
   private static final float MIN_PITCH = 0.98F;
   private static final float MAX_PITCH = 1.05F;
   private static final Set<String> PRIORITY_ALERT_SOUNDS = Set.of(
      "minor_fracture", "major_fracture", "minor_laceration", "major_laceration", "blood_loss", "internal_bleeding"
   );
   private static final Set<String> HEALTH_ALERT_SOUNDS = Set.of("health_critical2", "seek_medical", "health_critical", "near_death");
   private static final HevSounds.QueueChannel GENERAL_CHANNEL = new HevSounds.QueueChannel("general", "");
   private static final HevSounds.QueueChannel PRIORITY_CHANNEL = new HevSounds.QueueChannel("priority", "[priority] ");
   private static final HevSounds.QueueChannel HEALTH_CHANNEL = new HevSounds.QueueChannel("health", "[health] ");
   private static SoundInstance geigerSoundInstance;
   private static boolean geigerLoopRequested = false;
   private static SoundInstance flatlineSoundInstance;
   private static final Method SOUND_MANAGER_PLAY_METHOD;
   private static final boolean SOUND_MANAGER_PLAY_WITH_SEED;
   private static final int SOUND_STARTUP_GRACE_TICKS = 3;
   private static long alertsSuppressedUntil = 0L;

   public static void registerSounds() {
      String[] soundNames = new String[]{
         "major_laceration",
         "minor_laceration",
         "major_fracture",
         "minor_fracture",
         "blood_loss",
         "health_critical",
         "health_critical2",
         "morphine_administered",
         "seek_medical",
         "near_death",
         "heat_damage",
         "shock_damage",
         "chemical",
         "armor_gone",
         "hev_damage",
         "ammunition_depleted",
         "hev_general_fail",
         "hev_logon",
         "weapon_pickup",
         "ammo_pickup",
         "powermove_on",
         "powermove_overload",
         "internal_bleeding",
         "power",
         "power_level_is",
         "percent",
         "5",
         "10",
         "15",
         "20",
         "25",
         "30",
         "40",
         "50",
         "60",
         "70",
         "80",
         "90",
         "100",
         "administering_medical",
         "insufficient_medical",
         "medical_repaired",
         "armor_compromised",
         "radiation_detected",
         "geiger",
         "flatline",
         "flashlight"
      };

      for (String soundName : soundNames) {
         registerSound(soundName);
      }
   }

   private static void registerSound(String name) {
      try {
         ResourceLocation soundId = ResourceLocation.tryBuild("hev_suit", name);
         SoundEvent sound = SoundEvent.createVariableRangeEvent(soundId);
         SOUND_EVENTS.put(name, sound);
      } catch (Exception var3) {
         LOGGER.error("Failed to register sound: {}", name, var3);
      }
   }

   public static void processSoundQueue(Minecraft client) {
      maintainLoopingSounds(client);
      if (!alertsSuppressed()) {
         if (client != null && client.getSoundManager() != null) {
            processQueueChannel(client, PRIORITY_CHANNEL);
            processQueueChannel(client, HEALTH_CHANNEL);
            processQueueChannel(client, GENERAL_CHANNEL);
         }
      }
   }

   private static void maintainLoopingSounds(Minecraft client) {
      if (client != null && client.getSoundManager() != null) {
         if (geigerLoopRequested) {
            ensureGeigerLoop(client);
         }
      }
   }

   private static void processQueueChannel(Minecraft client, HevSounds.QueueChannel channel) {
      if (channel.currentSound != null) {
         if (channel.startupCooldown > 0) {
            channel.startupCooldown--;
         }

         if (isChannelActive(client, channel)) {
            return;
         }

         channel.currentSound = null;
         channel.currentSoundName = null;
      }

      if (channel == GENERAL_CHANNEL) {
         if (isChannelActive(client, PRIORITY_CHANNEL) || isChannelActive(client, HEALTH_CHANNEL)) {
            return;
         }
      } else if (channel == HEALTH_CHANNEL && isChannelActive(client, PRIORITY_CHANNEL)) {
         return;
      }

      if (!channel.pending.isEmpty()) {
         playNextSound(client, channel);
      }
   }

   private static void playNextSound(Minecraft client, HevSounds.QueueChannel channel) {
      if (alertsSuppressed()) {
         channel.pending.clear();
      } else {
         String soundName = channel.pending.poll();
         if (soundName != null) {
            SoundEvent sound = SOUND_EVENTS.get(soundName);
            if (sound == null) {
               LOGGER.warn("Sound not found: {}", soundName);
            } else {
               if (channel == PRIORITY_CHANNEL) {
                  interruptChannel(client, HEALTH_CHANNEL);
                  interruptChannel(client, GENERAL_CHANNEL);
               } else if (channel == HEALTH_CHANNEL) {
                  interruptChannel(client, GENERAL_CHANNEL);
               }

               try {
                  LOGGER.debug("Playing {} queue sound: {}", channel.name, soundName);
                  SoundInstance instance = createSoundInstance(sound, 0.98F + RANDOM.nextFloat() * 0.06999993F);
                  channel.currentSound = instance;
                  channel.currentSoundName = soundName;
                  if (playSoundInstance(client, instance)) {
                     channel.startupCooldown = 3;
                     LOGGER.debug("Displaying caption for: {} (captions enabled: {})", soundName, HevSettings.captionsEnabled);
                     HevSubtitles.displayCaption(soundName);
                  } else {
                     LOGGER.warn("Failed to play sound '{}' in {} queue, re-queuing.", soundName, channel.name);
                     channel.currentSound = null;
                     channel.currentSoundName = null;
                     channel.startupCooldown = 0;
                     channel.addUniqueToFront(soundName);
                  }
               } catch (Exception var5) {
                  LOGGER.error("Error playing sound: {}", soundName, var5);
                  channel.currentSound = null;
                  channel.currentSoundName = null;
                  channel.startupCooldown = 0;
               }
            }
         }
      }
   }

   public static void queueSound(String soundName) {
      if (soundName != null && !soundName.isEmpty()) {
         if (!alertsSuppressed()) {
            HevSounds.QueueChannel target = GENERAL_CHANNEL;
            if (PRIORITY_ALERT_SOUNDS.contains(soundName)) {
               target = PRIORITY_CHANNEL;
            } else if (HEALTH_ALERT_SOUNDS.contains(soundName)) {
               target = HEALTH_CHANNEL;
            }

            target.addUniqueToTail(soundName);
         }
      }
   }

   public static void clearSoundQueue() {
      resetChannel(GENERAL_CHANNEL);
      resetChannel(HEALTH_CHANNEL);
      resetChannel(PRIORITY_CHANNEL);
   }

   public static void clearQueue() {
      clearSoundQueue();
   }

   public static List<String> peekNextSounds(int count) {
      return GENERAL_CHANNEL.pending.stream().limit(count).toList();
   }

   public static String getPowerLevelFromQueue() {
      List<String> upcoming = peekNextSounds(5);
      int totalPercent = 0;

      for (String sound : upcoming) {
         if (sound.contains("percent")) {
            break;
         }

         try {
            totalPercent += Integer.parseInt(sound);
         } catch (NumberFormatException var5) {
         }
      }

      return totalPercent > 0 ? String.valueOf(totalPercent) : null;
   }

   public static List<String> getQueuedSounds() {
      List<String> queued = new ArrayList<>(PRIORITY_CHANNEL.pending.size() + HEALTH_CHANNEL.pending.size() + GENERAL_CHANNEL.pending.size());
      appendQueuedSounds(queued, PRIORITY_CHANNEL);
      appendQueuedSounds(queued, HEALTH_CHANNEL);
      appendQueuedSounds(queued, GENERAL_CHANNEL);
      return queued;
   }

   public static void playImmediateSound(String soundName) {
      if (!alertsSuppressed()) {
         Minecraft client = Minecraft.getInstance();
         if (client != null && client.getSoundManager() != null) {
            SoundEvent sound = SOUND_EVENTS.get(soundName);
            if (sound == null) {
               LOGGER.warn("Immediate sound not found: {}", soundName);
            } else {
               try {
                  SoundInstance instance = createSoundInstance(sound, 1.0F);
                  if (playSoundInstance(client, instance)) {
                     HevSubtitles.displayCaption(soundName);
                  }
               } catch (Exception var4) {
                  LOGGER.error("Error playing immediate sound: {}", soundName, var4);
               }
            }
         }
      }
   }

   /** Plays a sound at once and ignores the alert suppression, for sounds like the flashlight click. */
   public static void playUISound(String soundName) {
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.getSoundManager() != null) {
         SoundEvent sound = SOUND_EVENTS.get(soundName);
         if (sound != null) {
            try {
               SoundInstance instance = createSoundInstance(sound, 1.0F);
               playSoundInstance(client, instance);
            } catch (Exception var4) {
               LOGGER.error("Error playing UI sound: {}", soundName, var4);
            }
         }
      }
   }

   public static void startGeigerLoop() {
      geigerLoopRequested = true;
      HevHud.setRadiationActive(true);
      Minecraft client = Minecraft.getInstance();
      if (client != null) {
         ensureGeigerLoop(client);
      }
   }

   public static void stopGeigerLoop() {
      geigerLoopRequested = false;
      HevHud.setRadiationActive(false);
      Minecraft client = Minecraft.getInstance();
      if (client != null && geigerSoundInstance != null) {
         client.getSoundManager().stop(geigerSoundInstance);
      }

      geigerSoundInstance = null;
   }

   private static void ensureGeigerLoop(Minecraft client) {
      if (geigerLoopRequested && !alertsSuppressed()) {
         if (geigerSoundInstance == null || !client.getSoundManager().isActive(geigerSoundInstance)) {
            boolean firstStart = geigerSoundInstance == null;
            SoundEvent sound = SOUND_EVENTS.get("geiger");
            if (sound == null) {
               LOGGER.warn("Geiger sound not registered");
            } else {
               geigerSoundInstance = createSoundInstance(sound, 1.0F);
               if (playSoundInstance(client, geigerSoundInstance) && firstStart) {
                  HevSubtitles.displayCaption("geiger");
               }
            }
         }
      }
   }

   public static void playFlatline() {
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.getSoundManager() != null) {
         if (flatlineSoundInstance == null || !client.getSoundManager().isActive(flatlineSoundInstance)) {
            SoundEvent sound = SOUND_EVENTS.get("flatline");
            if (sound == null) {
               LOGGER.warn("Flatline sound not registered");
            } else {
               flatlineSoundInstance = createSoundInstance(sound, 1.0F);
               if (playSoundInstance(client, flatlineSoundInstance)) {
                  HevSubtitles.displayCaption("flatline");
               }
            }
         }
      }
   }

   public static void stopFlatline() {
      Minecraft client = Minecraft.getInstance();
      if (client != null && flatlineSoundInstance != null) {
         client.getSoundManager().stop(flatlineSoundInstance);
      }

      flatlineSoundInstance = null;
   }

   private static boolean playSoundInstance(Minecraft client, SoundInstance instance) {
      if (client != null && client.getSoundManager() != null && instance != null) {
         boolean succeeded = false;
         if (SOUND_MANAGER_PLAY_METHOD != null) {
            try {
               if (SOUND_MANAGER_PLAY_WITH_SEED) {
                  SOUND_MANAGER_PLAY_METHOD.invoke(client.getSoundManager(), instance, 0);
               } else {
                  SOUND_MANAGER_PLAY_METHOD.invoke(client.getSoundManager(), instance);
               }

               succeeded = true;
            } catch (IllegalAccessException | IllegalArgumentException | NoSuchMethodError var6) {
               LOGGER.warn("Preferred HevSounds#play signature unavailable, attempting runtime fallback.", var6);
            } catch (InvocationTargetException var7) {
               LOGGER.error("HevSounds#play invocation failed.", var7.getCause());
               succeeded = false;
            } catch (Throwable var8) {
               LOGGER.error("Failed to invoke HevSounds#play reflectively", var8);
            }
         }

         if (!succeeded) {
            try {
               client.getSoundManager().playDelayed(instance, 0);
               succeeded = true;
            } catch (NoSuchMethodError var4) {
            } catch (Throwable var5) {
               LOGGER.error("Failed to invoke HevSounds#play(instance, seed)", var5);
            }
         }

         return succeeded;
      } else {
         return false;
      }
   }

   private static SoundInstance createSoundInstance(SoundEvent sound, float pitch) {
      return new HevSounds.ImmediateSoundInstance(sound, pitch);
   }

   private static boolean isChannelActive(Minecraft client, HevSounds.QueueChannel channel) {
      if (channel.currentSound == null) {
         return false;
      } else if (channel.startupCooldown > 0) {
         return true;
      } else {
         return client != null && client.getSoundManager() != null ? client.getSoundManager().isActive(channel.currentSound) : false;
      }
   }

   private static void interruptChannel(Minecraft client, HevSounds.QueueChannel channel) {
      if (channel.currentSound != null && client != null && client.getSoundManager() != null) {
         if (channel.currentSoundName != null) {
            channel.addUniqueToFront(channel.currentSoundName);
         }

         client.getSoundManager().stop(channel.currentSound);
         channel.currentSound = null;
         channel.currentSoundName = null;
         channel.startupCooldown = 0;
      }
   }

   private static void resetChannel(HevSounds.QueueChannel channel) {
      channel.pending.clear();
      channel.currentSound = null;
      channel.currentSoundName = null;
      channel.startupCooldown = 0;
   }

   private static void appendQueuedSounds(List<String> target, HevSounds.QueueChannel channel) {
      if (!channel.pending.isEmpty()) {
         for (String sound : channel.pending) {
            target.add(channel.listPrefix.isEmpty() ? sound : channel.listPrefix + sound);
         }
      }
   }

   private static Method resolvePlayMethod(boolean requireSeed) {
      Class<?> soundManagerClass = net.minecraft.client.sounds.SoundManager.class;
      Class<?>[] signature = requireSeed ? new Class[]{SoundInstance.class, int.class} : new Class[]{SoundInstance.class};
      Method method = findMethod(soundManagerClass, signature);
      if (method != null) {
         return method;
      } else {
         for (Class<?> current = soundManagerClass.getSuperclass(); current != null && method == null; current = current.getSuperclass()) {
            method = findMethod(current, signature);
         }

         return method;
      }
   }

   private static Method findMethod(Class<?> clazz, Class<?>[] signature) {
      if (clazz == null) {
         return null;
      } else {
         for (Method method : clazz.getDeclaredMethods()) {
            if (isPlaySignature(method, signature)) {
               makeAccessible(method);
               return method;
            }
         }

         for (Method methodx : clazz.getMethods()) {
            if (isPlaySignature(methodx, signature)) {
               makeAccessible(methodx);
               return methodx;
            }
         }

         return null;
      }
   }

   private static boolean isPlaySignature(Method method, Class<?>[] signature) {
      if (!method.getName().equals("play")) {
         return false;
      } else if (method.getReturnType() != void.class) {
         return false;
      } else {
         Class<?>[] params = method.getParameterTypes();
         if (params.length != signature.length) {
            return false;
         } else {
            for (int i = 0; i < params.length; i++) {
               Class<?> expected = signature[i];
               Class<?> actual = params[i];
               if (!actual.isAssignableFrom(expected) && !expected.isAssignableFrom(actual)) {
                  return false;
               }
            }

            return true;
         }
      }
   }

   private static void makeAccessible(Method method) {
      try {
         method.setAccessible(true);
      } catch (Throwable var2) {
      }
   }

   public static void suppressAlertsFor(long millis) {
      long target = System.currentTimeMillis() + Math.max(0L, millis);
      if (target > alertsSuppressedUntil) {
         alertsSuppressedUntil = target;
      }
   }

   private static boolean alertsSuppressed() {
      return System.currentTimeMillis() < alertsSuppressedUntil;
   }

   static {
      Method basic = resolvePlayMethod(false);
      Method seeded = resolvePlayMethod(true);
      SOUND_MANAGER_PLAY_METHOD = basic != null ? basic : seeded;
      SOUND_MANAGER_PLAY_WITH_SEED = basic == null && seeded != null;
      if (SOUND_MANAGER_PLAY_METHOD == null) {
         LOGGER.warn("Unable to locate HevSounds play method; sounds may fail on some versions.");
      }
   }

   private static class ImmediateSoundInstance extends AbstractSoundInstance {
      ImmediateSoundInstance(SoundEvent sound, float pitch) {
         super(sound, SoundSource.MASTER, SoundInstance.createUnseededRandom());
         this.volume = Math.max(0.0F, Math.min(1.0F, HevSettings.hevVolumeMul));
         this.pitch = pitch;
         this.looping = false;
         this.delay = 0;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
         this.x = 0.0;
         this.y = 0.0;
         this.z = 0.0;
      }

      public boolean canStartSilent() {
         return true;
      }

      public boolean canPlaySound() {
         return true;
      }
   }

   private static class QueueChannel {
      final String name;
      final String listPrefix;
      final LinkedList<String> pending = new LinkedList<>();
      SoundInstance currentSound;
      String currentSoundName;
      int startupCooldown;

      QueueChannel(String name, String listPrefix) {
         this.name = name;
         this.listPrefix = listPrefix;
      }

      void addUniqueToTail(String soundName) {
         if (soundName != null) {
            ListIterator<String> iterator = this.pending.listIterator(this.pending.size());

            while (iterator.hasPrevious() && soundName.equals(iterator.previous())) {
               iterator.remove();
            }

            this.pending.addLast(soundName);
         }
      }

      void addUniqueToFront(String soundName) {
         if (soundName != null) {
            while (!this.pending.isEmpty() && soundName.equals(this.pending.peekFirst())) {
               this.pending.removeFirst();
            }

            this.pending.addFirst(soundName);
         }
      }
   }
}
