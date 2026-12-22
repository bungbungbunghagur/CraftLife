package com.hlsave.hev;

import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class HevEvents {
   private static final Logger LOGGER = LogManager.getLogger("HevEvents");
   private static final List<Double> DURABILITY_THRESHOLDS = Arrays.asList(0.5, 0.35, 0.25, 0.1, 0.05);
   private static final Map<Integer, Double> lastArmorThresholds = new HashMap<>();
   private static final Set<Integer> equippedArmorSlots = new HashSet<>();
   private static final Set<Integer> brokenArmor = new HashSet<>();
   private static final Map<Integer, Double> lastKnownDurability = new HashMap<>();
   private static final Map<Integer, Integer> lastRecordedItemDamage = new HashMap<>();
   private static final Map<Integer, ItemStack> lastEquippedArmorStacks = new HashMap<>();
   private static final Set<Integer> equipDamageAlertedSlots = new HashSet<>();
   private static final Map<Integer, Set<Double>> triggeredArmorThresholds = new HashMap<>();
   private static String lastChestName = "";
   private static String lastChestItemId = "";
   private static int lastArmorValue = -1;
   private static float lastHealth = 20.0F;
   private static boolean wasPoisoned = false;
   private static DamageSource cachedDamageSource = null;
   private static long cachedDamageSourceAt = 0L;
   private static final long DAMAGE_SOURCE_CACHE_GRACE_MS = 750L;
   private static long lastMorphineTime = 0L;
   private static long lastBloodLossTime = 0L;
   private static long lastFractureTime = 0L;
   private static long lastGeneralAlertTime = 0L;
   private static long lastHeatDamageTime = 0L;
   private static long lastShockDamageTime = 0L;
   private static long lastMajorLacerationTime = 0L;
   private static long lastMinorLacerationTime = 0L;
   private static long lastHealthCritical2Time = 0L;
   private static final long HEALTH_CRITICAL2_COOLDOWN_ACCURATE = 600000L;
   private static final long HEALTH_CRITICAL2_COOLDOWN_CLASSIC = 5000L;
   private static long lastNearDeathTime = 0L;
   private static final long NEAR_DEATH_COOLDOWN_ACCURATE = 600000L;
   private static final long NEAR_DEATH_COOLDOWN_CLASSIC = 0L;
   private static long lastHealthCriticalTime = 0L;
   private static final long HEALTH_CRITICAL_COOLDOWN_ACCURATE = 600000L;
   private static final long HEALTH_CRITICAL_COOLDOWN_CLASSIC = 0L;
   private static boolean lastChestHadElytra = false;
   private static final long HEAT_DAMAGE_COOLDOWN = 8000L;
   private static final long GENERAL_COOLDOWN_ACCURATE = 60000L;
   private static final long GENERAL_COOLDOWN_CLASSIC = 5000L;
   private static final long BLOOD_LOSS_COOLDOWN_ACCURATE = 30000L;
   private static final long BLOOD_LOSS_COOLDOWN_CLASSIC = 8000L;
   private static final long FRACTURE_COOLDOWN_ACCURATE = 30000L;
   private static final long FRACTURE_COOLDOWN_CLASSIC = 5000L;
   private static final long LACERATION_COOLDOWN_ACCURATE = 30000L;
   private static final long LACERATION_COOLDOWN_CLASSIC = 7000L;
   private static final long MORPHINE_COOLDOWN = 1800000L;
   private static final long RADIATION_ALERT_COOLDOWN = 10000L;
   private static final long INSUFFICIENT_MEDICAL_COOLDOWN = 30000L;
   private static boolean wasInBasalt = false;
   private static long lastRadiationDetectedTime = 0L;
   private static long lastInsufficientMedicalTime = 0L;
   private static long lastSeekMedicalTime = 0L;
   private static final long SEEK_MEDICAL_COOLDOWN_ACCURATE = 300000L;
   private static final long SEEK_MEDICAL_COOLDOWN_CLASSIC = 5000L;
   private static boolean totemEffectsActive = false;
   private static long lastTotemActivationTime = 0L;
   private static final long TOTEM_ACTIVATION_COOLDOWN = 1000L;
   private static boolean awaitingMedicalRepair = false;
   private static boolean wasPlayerDead = false;
   private static int lastWeaponCount = -1;
   private static long lastWeaponPickupTime = 0L;
   private static final long WEAPON_PICKUP_COOLDOWN = 1000L;
   private static long lastInternalBleedingTime = 0L;
   private static final long INTERNAL_BLEEDING_COOLDOWN_ACCURATE = 60000L;
   private static final long INTERNAL_BLEEDING_COOLDOWN_CLASSIC = 10000L;
   private static long lastArmorBreakTime = 0L;
   private static final long ARMOR_BREAK_COOLDOWN = 3000L;
   private static long lastAmmoAlertTime = 0L;
   private static final long AMMO_DEPLETED_COOLDOWN = 2000L;
   private static final long INITIAL_ALERT_SUPPRESSION_MS = 4000L;
   private static final Set<Item> WEAPON_ITEMS = initWeaponItems();
   private static final Set<Item> ADDITIONAL_AMMO_ITEMS = Set.of(
      Items.SNOWBALL, Items.EGG, Items.ENDER_PEARL, Items.FIREWORK_ROCKET, Items.FIRE_CHARGE, Items.EXPERIENCE_BOTTLE
   );
   private static Item lastHeldAmmoItem = null;
   private static int lastHeldAmmoCount = -1;
   private static int lastHeldAmmoSlot = -2;
   private static boolean lastHeldAmmoFromOffhand = false;

   public static void resetTracking() {
      lastHealth = 20.0F;
      lastArmorValue = -1;
      lastMorphineTime = 0L;
      lastBloodLossTime = 0L;
      lastFractureTime = 0L;
      lastGeneralAlertTime = 0L;
      lastHeatDamageTime = 0L;
      lastShockDamageTime = 0L;
      lastMajorLacerationTime = 0L;
      lastMinorLacerationTime = 0L;
      lastArmorThresholds.clear();
      equippedArmorSlots.clear();
      brokenArmor.clear();
      lastKnownDurability.clear();
      lastRecordedItemDamage.clear();
      awaitingMedicalRepair = false;
      lastInternalBleedingTime = 0L;
      lastArmorBreakTime = 0L;
      lastAmmoAlertTime = 0L;
      lastHeldAmmoItem = null;
      lastHeldAmmoCount = -1;
      lastHeldAmmoSlot = -2;
      lastHeldAmmoFromOffhand = false;
      lastEquippedArmorStacks.clear();
      equipDamageAlertedSlots.clear();
      triggeredArmorThresholds.clear();
      wasInBasalt = false;
      lastRadiationDetectedTime = 0L;
      lastInsufficientMedicalTime = 0L;
      lastSeekMedicalTime = 0L;
      lastHealthCritical2Time = 0L;
      lastNearDeathTime = 0L;
      lastHealthCriticalTime = 0L;
      totemEffectsActive = false;
      lastTotemActivationTime = 0L;
      wasPlayerDead = false;
      lastWeaponCount = -1;
      lastWeaponPickupTime = 0L;
      HevSounds.stopGeigerLoop();
      HevSounds.stopFlatline();
      HevHud.setColdActive(false);
      HevHud.setBiohazardActive(false);
      HevHud.clearElectricalAlert();
      HevHud.setRadiationActive(false);
      HevSounds.suppressAlertsFor(4000L);
   }

   public static void tick(Minecraft client) {
      try {
         if (client == null) {
            return;
         }

         while (com.hlsave.client.HLKeys.OPEN_CONFIG.consumeClick()) {
            if (client.screen instanceof HevConfigScreen configScreen) {
               configScreen.onClose();
            } else {
               client.setScreen(new HevConfigScreen(client.screen));
            }
         }

         if (!HevSettings.hevSuitEnabled && !HevSettings.pvpModeEnabled) {
            return;
         }

         Player player = client.player;
         if (player == null) {
            return;
         }

         resolveDamageSource(player);
         boolean inPowderSnow = player.getTicksFrozen() > 0
            || client.level != null
               && (
                  client.level.getBlockState(player.blockPosition()).is(Blocks.POWDER_SNOW)
                     || client.level.getBlockState(player.blockPosition().below()).is(Blocks.POWDER_SNOW)
               );
         HevHud.setColdActive(inPowderSnow);
         boolean hasChemicalEffect = player.hasEffect(MobEffects.POISON) || player.hasEffect(MobEffects.WITHER);
         HevHud.setBiohazardActive(hasChemicalEffect);
         handleDeathState(player);
         handleBasaltExposure(client, player);
         checkTotemEffects(player);
         trackWeaponPickups(player);
         trackAmmunition(player);
         ItemStack currentChest = player.getItemBySlot(EquipmentSlot.CHEST);
         boolean currentChestIsElytra = !currentChest.isEmpty() && currentChest.getItem().getDescriptionId().toLowerCase().contains("elytra");
         String currentChestName = currentChest.isEmpty() ? "" : currentChest.getHoverName().getString();
         String currentChestId = currentChest.isEmpty() ? "" : currentChest.getItem().getDescriptionId();
         boolean chestNameChanged = !currentChestName.equals(lastChestName) || !currentChestId.equals(lastChestItemId);
         if (chestNameChanged) {
            if (currentChestIsElytra && !lastChestHadElytra && HevSettings.elytraEquipSfxEnabled) {
               HevSounds.queueSound("powermove_on");
            }

            if (!currentChest.isEmpty() && currentChestName.toUpperCase().startsWith("HEV") && HevSettings.hevLogonEnabled) {
               HevSounds.queueSound("hev_logon");
            }

            lastChestName = currentChestName;
            lastChestItemId = currentChestId;
         }

         lastChestHadElytra = currentChestIsElytra;
         checkArmorDurability(player);
         int currentArmor = player.getArmorValue();
         if (currentArmor != lastArmorValue) {
            if (currentArmor > lastArmorValue) {
               int adjustedPercent = HevHud.getScaledArmorValue(player);
               if (adjustedPercent > 0 && adjustedPercent <= 100) {
                  List<String> components = new ArrayList<>();
                  if (adjustedPercent == 100) {
                     components.add("power_level_is");
                     components.add("100");
                  } else {
                     components.add("power");

                     for (int part : getArmorAnnouncement(adjustedPercent)) {
                        components.add(String.valueOf(part));
                     }
                  }

                  components.add("percent");
                  components.forEach(HevSounds::queueSound);
               } else if (adjustedPercent > 100) {
                  HevSounds.queueSound("hev_general_fail");
               }
            }

            lastArmorValue = currentArmor;
         }

         handleHealthSystem(client, player);
         HevSounds.processSoundQueue(client);
      } catch (Exception var14) {
         LOGGER.error("Error in HEV suit client tick", var14);
      }
   }

   private static List<Integer> getArmorAnnouncement(int value) {
      if (value == 100) {
         return Collections.singletonList(100);
      } else {
         int remainder = value % 5;
         int rounded = remainder >= 3 ? value + (5 - remainder) : value - remainder;
         switch (rounded) {
            case 35:
               return Arrays.asList(30, 5);
            case 45:
               return Arrays.asList(40, 5);
            case 55:
               return Arrays.asList(50, 5);
            case 65:
               return Arrays.asList(60, 5);
            case 75:
               return Arrays.asList(70, 5);
            case 85:
               return Arrays.asList(80, 5);
            case 95:
               return Arrays.asList(90, 5);
            default:
               return Collections.singletonList(rounded);
         }
      }
   }

   private static void handleHealthSystem(Minecraft client, Player player) {
      float currentHealth = player.getHealth();
      long currentTime = System.currentTimeMillis();
      if (currentHealth <= 0.0F) {
         HevSounds.clearSoundQueue();
         wasPoisoned = false;
         awaitingMedicalRepair = false;
      } else {
         if (currentHealth < lastHealth) {
            float damage = lastHealth - currentHealth;
            handleDamage(client, damage, resolveDamageSource(player));
         }

         boolean chatty = HevSettings.chattySuitEnabled;
         if (HevSettings.healthAlertsEnabled && currentHealth < lastHealth) {
            if (currentHealth <= 3.0
               && HevSettings.nearDeathEnabled
               && (!chatty || lastHealth > 3.0)
               && currentTime - lastNearDeathTime >= cooldownFor(600000L, 0L)) {
               HevSounds.queueSound("near_death");
               lastNearDeathTime = currentTime;
            } else if (currentHealth <= 5.0
               && HevSettings.healthCriticalEnabled
               && (!chatty || lastHealth > 5.0)
               && currentTime - lastHealthCriticalTime >= cooldownFor(600000L, 0L)) {
               HevSounds.queueSound("health_critical");
               lastHealthCriticalTime = currentTime;
            } else if (currentHealth <= 10.0
               && HevSettings.seekMedicalEnabled
               && (!chatty || lastHealth > 10.0)
               && currentTime - lastSeekMedicalTime >= cooldownFor(300000L, 5000L)) {
               HevSounds.queueSound("seek_medical");
               lastSeekMedicalTime = currentTime;
            } else if (currentHealth <= 15.0
               && HevSettings.healthCritical2Enabled
               && (!chatty || lastHealth > 15.0)
               && currentTime - lastHealthCritical2Time >= cooldownFor(600000L, 5000L)) {
               HevSounds.queueSound("health_critical2");
               lastHealthCritical2Time = currentTime;
            }
         }

         if (HevSettings.healthAlertsEnabled
            && HevSettings.insufficientMedicalEnabled
            && currentHealth <= 10.0F
            && currentHealth < lastHealth
            && currentTime - lastInsufficientMedicalTime >= 30000L
            && !hasHealingSupplies(player)) {
            HevSounds.queueSound("insufficient_medical");
            lastInsufficientMedicalTime = currentTime;
            awaitingMedicalRepair = true;
         }

         if (HevSettings.morphineEnabled && currentTime - lastMorphineTime >= 1800000L && currentHealth < 20.0F) {
            float damage = lastHealth - currentHealth;
            if (damage >= 6.0F) {
               HevSounds.queueSound("morphine_administered");
               lastMorphineTime = currentTime;
            }
         }

         if (awaitingMedicalRepair && currentHealth >= player.getMaxHealth() && !player.isDeadOrDying()) {
            HevSounds.queueSound("medical_repaired");
            awaitingMedicalRepair = false;
         }

         lastHealth = currentHealth;
      }
   }

   private static long cooldownFor(long accurate, long classic) {
      return HevSettings.chattySuitEnabled ? classic : accurate;
   }

   private static DamageSource resolveDamageSource(Player player) {
      DamageSource live = player.getLastDamageSource();
      long now = System.currentTimeMillis();
      if (live != null) {
         cachedDamageSource = live;
         cachedDamageSourceAt = now;
         return live;
      } else {
         return cachedDamageSource != null && now - cachedDamageSourceAt <= 750L ? cachedDamageSource : null;
      }
   }

   private static void handleDamage(Minecraft client, float damage, DamageSource damageSource) {
      if (damageSource != null) {
         long currentTime = System.currentTimeMillis();
         if (HevSettings.damageIndicatorsEnabled && client.player != null) {
            Vec3 damagePos = null;
            Entity attacker = damageSource.getEntity();
            if (attacker != null) {
               damagePos = attacker.position();
               LOGGER.debug("Damage from attacker: " + attacker);
            } else {
               LOGGER.debug("Damage source has no attacker.");
            }

            if (damagePos != null) {
               Vec3 playerPos = client.player.position();
               float playerYaw = client.player.getYRot();
               float playerPitch = client.player.getXRot();
               HevHud.addDamageIndicator(damagePos, playerPos, playerYaw, playerPitch);
            }
         }

         if (damageSource.is(DamageTypes.FALL) && HevSettings.fracturesEnabled && currentTime - lastFractureTime >= cooldownFor(30000L, 5000L)) {
            if (damage >= 6.0F) {
               HevSounds.queueSound("major_fracture");
               lastFractureTime = currentTime;
            } else if (damage >= 3.0F) {
               HevSounds.queueSound("minor_fracture");
               lastFractureTime = currentTime;
            }
         }

         if (HevSettings.heatDamageEnabled && damage >= 4.0F && isHeatDamage(damageSource) && currentTime - lastHeatDamageTime >= 8000L) {
            HevSounds.queueSound("heat_damage");
            lastHeatDamageTime = currentTime;
         }

         if (HevSettings.chemicalDamageEnabled && currentTime - lastGeneralAlertTime >= cooldownFor(60000L, 5000L)) {
            if ((client.player.hasEffect(MobEffects.POISON) || client.player.hasEffect(MobEffects.WITHER)) && !wasPoisoned) {
               HevSounds.queueSound("chemical");
               wasPoisoned = true;
               lastGeneralAlertTime = currentTime;
            } else if (!client.player.hasEffect(MobEffects.POISON) && !client.player.hasEffect(MobEffects.WITHER)) {
               wasPoisoned = false;
            }
         }

         if (damageSource.is(DamageTypes.LIGHTNING_BOLT)) {
            HevHud.triggerElectricalAlert();
            if (HevSettings.shockDamageEnabled && currentTime - lastShockDamageTime >= cooldownFor(60000L, 5000L)) {
               HevSounds.queueSound("shock_damage");
               lastShockDamageTime = currentTime;
            }
         }

         Entity damageEntity = damageSource.getDirectEntity();
         if (HevSettings.bloodLossEnabled
            && damage >= 4.0F
            && currentTime - lastBloodLossTime >= cooldownFor(30000L, 8000L)
            && (damageSource.is(DamageTypeTags.IS_PROJECTILE) || damageEntity instanceof Arrow || damageEntity instanceof LargeFireball)) {
            HevSounds.queueSound("blood_loss");
            lastBloodLossTime = currentTime;
         }

         if (HevSettings.internalBleedingEnabled
            && damage > 2.0F
            && damageSource.is(DamageTypeTags.IS_EXPLOSION)
            && currentTime - lastInternalBleedingTime >= cooldownFor(60000L, 10000L)) {
            HevSounds.queueSound("internal_bleeding");
            lastInternalBleedingTime = currentTime;
         }

         if (damageEntity instanceof Monster && !(damageEntity instanceof Creeper) && HevSettings.fracturesEnabled) {
            if (damage >= 4.0F && currentTime - lastMajorLacerationTime >= cooldownFor(30000L, 7000L)) {
               HevSounds.queueSound("major_laceration");
               lastMajorLacerationTime = currentTime;
            } else if (damage < 3.0F && currentTime - lastMinorLacerationTime >= cooldownFor(30000L, 7000L)) {
               HevSounds.queueSound("minor_laceration");
               lastMinorLacerationTime = currentTime;
            }
         }
      }
   }

   private static boolean hasHealingSupplies(Player player) {
      if (player == null) {
         return false;
      } else {
         for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (isHealingItem(stack)) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean isHealingItem(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      } else if (stack.has(DataComponents.FOOD)) {
         return true;
      } else {
         return stack.getItem() instanceof PotionItem
            ? true
            : stack.is(Items.HONEY_BOTTLE)
               || stack.is(Items.MILK_BUCKET)
               || stack.is(Items.SUSPICIOUS_STEW)
               || stack.is(Items.MUSHROOM_STEW)
               || stack.is(Items.RABBIT_STEW)
               || stack.is(Items.BEETROOT_SOUP);
      }
   }

   private static void handleDeathState(Player player) {
      boolean isDead = player.isDeadOrDying() || player.getHealth() <= 0.0F;
      if (isDead) {
         if (!wasPlayerDead && HevSettings.deathSfxEnabled) {
            HevSounds.playFlatline();
         }

         awaitingMedicalRepair = false;
         wasPlayerDead = true;
      } else if (wasPlayerDead) {
         HevSounds.stopFlatline();
         wasPlayerDead = false;
         resetAlertCooldowns();
      }
   }

   private static void resetAlertCooldowns() {
      lastMorphineTime = 0L;
      lastBloodLossTime = 0L;
      lastFractureTime = 0L;
      lastGeneralAlertTime = 0L;
      lastHeatDamageTime = 0L;
      lastShockDamageTime = 0L;
      lastMajorLacerationTime = 0L;
      lastMinorLacerationTime = 0L;
      lastHealthCritical2Time = 0L;
      lastNearDeathTime = 0L;
      lastHealthCriticalTime = 0L;
      lastRadiationDetectedTime = 0L;
      lastInsufficientMedicalTime = 0L;
      lastSeekMedicalTime = 0L;
      lastInternalBleedingTime = 0L;
      lastArmorBreakTime = 0L;
      lastAmmoAlertTime = 0L;
   }

   private static void handleBasaltExposure(Minecraft client, Player player) {
      if (client.level == null) {
         if (wasInBasalt) {
            HevSounds.stopGeigerLoop();
            wasInBasalt = false;
         }
      } else if (!HevSettings.radiationSfxEnabled) {
         if (wasInBasalt) {
            HevSounds.stopGeigerLoop();
            wasInBasalt = false;
         }
      } else {
         boolean inBasalt = isInBasaltBiome(client, player);
         if (inBasalt) {
            HevSounds.startGeigerLoop();
            long now = System.currentTimeMillis();
            if (!wasInBasalt && now - lastRadiationDetectedTime >= 10000L) {
               HevSounds.playImmediateSound("radiation_detected");
               lastRadiationDetectedTime = now;
            }
         } else {
            HevSounds.stopGeigerLoop();
         }

         wasInBasalt = inBasalt;
      }
   }

   private static boolean isInBasaltBiome(Minecraft client, Player player) {
      Holder<Biome> biomeEntry = client.level.getBiome(player.blockPosition());
      return biomeEntry != null && biomeEntry.is(Biomes.BASALT_DELTAS);
   }

   private static void checkTotemEffects(Player player) {
      MobEffectInstance regen = player.getEffect(MobEffects.REGENERATION);
      MobEffectInstance absorption = player.getEffect(MobEffects.ABSORPTION);
      MobEffectInstance fireRes = player.getEffect(MobEffects.FIRE_RESISTANCE);
      boolean hasTotemRegen = regen != null && regen.getAmplifier() >= 1 && regen.getDuration() > 0;
      boolean hasTotemAbsorption = absorption != null && absorption.getAmplifier() >= 1 && absorption.getDuration() > 0;
      boolean hasTotemFireRes = fireRes != null && fireRes.getDuration() >= 200;
      boolean hasTotemEffects = hasTotemRegen && hasTotemAbsorption && hasTotemFireRes;
      if (hasTotemEffects && !totemEffectsActive) {
         long now = System.currentTimeMillis();
         if (now - lastTotemActivationTime >= 1000L) {
            onTotemActivated();
            lastTotemActivationTime = now;
         }
      }

      totemEffectsActive = hasTotemEffects;
   }

   private static void onTotemActivated() {
      if (HevSettings.administeringMedicalEnabled) {
         HevSounds.playImmediateSound("administering_medical");
         HevSounds.queueSound("morphine_administered");
      }

      awaitingMedicalRepair = true;
   }

   private static void trackWeaponPickups(Player player) {
      if (!HevSettings.weaponPickupEnabled) {
         lastWeaponCount = countWeaponStacks(player);
      } else {
         int weaponCount = countWeaponStacks(player);
         if (lastWeaponCount == -1) {
            lastWeaponCount = weaponCount;
         } else {
            if (weaponCount > lastWeaponCount) {
               long now = System.currentTimeMillis();
               if (now - lastWeaponPickupTime >= 1000L) {
                  HevSounds.queueSound("weapon_pickup");
                  lastWeaponPickupTime = now;
               }
            }

            lastWeaponCount = weaponCount;
         }
      }
   }

   private static int countWeaponStacks(Player player) {
      int total = 0;

      for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
         ItemStack stack = player.getInventory().getItem(i);
         if (isWeaponItem(stack)) {
            total += stack.getCount();
         }
      }

      if (player instanceof LocalPlayer clientPlayer) {
         ItemStack cursorStack = clientPlayer.containerMenu != null ? clientPlayer.containerMenu.getCarried() : ItemStack.EMPTY;
         if (isWeaponItem(cursorStack)) {
            total += cursorStack.getCount();
         }
      }

      return total;
   }

   private static boolean isWeaponItem(ItemStack stack) {
      return stack != null && !stack.isEmpty() ? WEAPON_ITEMS.contains(stack.getItem()) : false;
   }

   private static void trackAmmunition(Player player) {
      if (player != null) {
         HevEvents.AmmoSnapshot current = findHeldAmmo(player);
         if (current.isEmpty()) {
            if (lastHeldAmmoItem != null && lastHeldAmmoCount > 0) {
               int remaining = countAmmoInInventory(player, lastHeldAmmoItem);
               if (remaining <= 0) {
                  long now = System.currentTimeMillis();
                  if (HevSettings.ammoDepletedEnabled && now - lastAmmoAlertTime >= 2000L) {
                     HevSounds.queueSound("ammunition_depleted");
                     lastAmmoAlertTime = now;
                  }
               }
            }

            lastHeldAmmoItem = null;
            lastHeldAmmoCount = -1;
            lastHeldAmmoSlot = -2;
            lastHeldAmmoFromOffhand = false;
         } else {
            if (lastHeldAmmoItem != null && lastHeldAmmoItem == current.item && lastHeldAmmoSlot == current.slot && lastHeldAmmoFromOffhand == current.offhand) {
               lastHeldAmmoCount = current.count;
            } else {
               lastHeldAmmoItem = current.item;
               lastHeldAmmoCount = current.count;
               lastHeldAmmoSlot = current.slot;
               lastHeldAmmoFromOffhand = current.offhand;
            }
         }
      }
   }

   private static boolean isAmmoItem(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      } else if (stack.is(ItemTags.ARROWS)) {
         return true;
      } else {
         Item item = stack.getItem();
         return ADDITIONAL_AMMO_ITEMS.contains(item) || item instanceof SplashPotionItem || item instanceof LingeringPotionItem;
      }
   }

   private static HevEvents.AmmoSnapshot findHeldAmmo(Player player) {
      ItemStack main = player.getMainHandItem();
      if (!isAmmoItem(main)) {
         ItemStack off = player.getOffhandItem();
         return isAmmoItem(off) ? new HevEvents.AmmoSnapshot(off.getItem(), off.getCount(), -1, true) : HevEvents.AmmoSnapshot.EMPTY;
      } else {
         int slot = -1;

         for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i) == main) {
               slot = i;
               break;
            }
         }

         if (slot < 0) {
            slot = player.getInventory().findSlotMatchingItem(main);
         }

         return new HevEvents.AmmoSnapshot(main.getItem(), main.getCount(), slot, false);
      }
   }

   private static int countAmmoInInventory(Player player, Item item) {
      int total = 0;

      for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
         ItemStack stack = player.getInventory().getItem(i);
         if (!stack.isEmpty() && stack.getItem() == item) {
            total += stack.getCount();
         }
      }

      return total;
   }

   private static boolean isElytra(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.getItem().getDescriptionId().toLowerCase().contains("elytra");
   }

   private static boolean isHeatDamage(DamageSource damageSource) {
      return damageSource.is(DamageTypeTags.IS_FIRE) || damageSource.is(DamageTypes.HOT_FLOOR);
   }

   private static Set<Item> initWeaponItems() {
      Set<Item> items = new HashSet<>();
      addIfPresent(items, ResourceLocation.tryBuild("minecraft", "trident"));
      addIfPresent(items, ResourceLocation.tryBuild("minecraft", "bow"));
      addIfPresent(items, ResourceLocation.tryBuild("minecraft", "crossbow"));
      addIfPresent(items, ResourceLocation.tryBuild("minecraft", "mace"));

      for (String material : List.of("copper", "iron", "diamond", "netherite")) {
         addIfPresent(items, ResourceLocation.tryBuild("minecraft", material + "_sword"));
      }

      return items;
   }

   private static void addIfPresent(Set<Item> items, ResourceLocation id) {
      if (BuiltInRegistries.ITEM.containsKey(id)) {
         items.add((Item)BuiltInRegistries.ITEM.get(id));
      }
   }

   private static void checkArmorDurability(Player player) {
      if (HevSettings.armorDurabilityEnabled) {
         boolean playedThresholdSound = false;
         Set<Integer> currentEquipped = new HashSet<>();
         EquipmentSlot[] armorSlots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

         for (EquipmentSlot armorSlot : armorSlots) {
            int slotIndex = armorSlot.getIndex();
            ItemStack stack = player.getItemBySlot(armorSlot);
            if (!stack.isEmpty()) {
               currentEquipped.add(slotIndex);
               ItemStack previousTracked = lastEquippedArmorStacks.get(slotIndex);
               boolean newStack = previousTracked != stack;
               lastEquippedArmorStacks.put(slotIndex, stack);
               if (!equippedArmorSlots.contains(slotIndex)) {
                  equippedArmorSlots.add(slotIndex);
               }

               if (newStack) {
                  equipDamageAlertedSlots.remove(slotIndex);
                  triggeredArmorThresholds.remove(slotIndex);
               }

               Set<Double> triggeredThresholds = triggeredArmorThresholds.computeIfAbsent(slotIndex, key -> new HashSet<>());
               brokenArmor.remove(slotIndex);
               int maxDurability = stack.getMaxDamage();
               int currentDamage = stack.getDamageValue();
               if (maxDurability > 0) {
                  double durabilityPercent = (double)(maxDurability - currentDamage) / maxDurability;
                  lastKnownDurability.put(slotIndex, durabilityPercent);
                  int previousDamage = lastRecordedItemDamage.getOrDefault(slotIndex, currentDamage);
                  int damageDelta = currentDamage - previousDamage;
                  lastRecordedItemDamage.put(slotIndex, currentDamage);
                  if (damageDelta > 0) {
                     double breakThreshold = Math.max(0.01, 1.0 / maxDurability);
                     if (durabilityPercent <= breakThreshold) {
                        brokenArmor.add(slotIndex);
                     } else if (durabilityPercent > breakThreshold * 2.0) {
                        brokenArmor.remove(slotIndex);
                     }
                  }

                  if (!playedThresholdSound) {
                     double lastThreshold = lastArmorThresholds.getOrDefault(slotIndex, 1.0);

                     for (double threshold : DURABILITY_THRESHOLDS) {
                        if (durabilityPercent <= threshold && lastThreshold > threshold) {
                           if (armorSlot == EquipmentSlot.CHEST && isElytra(stack)) {
                              if (HevSettings.powerArmorOverloadEnabled) {
                                 HevSounds.queueSound("powermove_overload");
                              }
                           } else if (HevSettings.hevDamageEnabled
                              && (!newStack || !equipDamageAlertedSlots.contains(slotIndex))
                              && !triggeredThresholds.contains(threshold)) {
                              HevSounds.queueSound("hev_damage");
                              triggeredThresholds.add(threshold);
                              if (newStack) {
                                 equipDamageAlertedSlots.add(slotIndex);
                              }
                           }

                           playedThresholdSound = true;
                           break;
                        }
                     }
                  }

                  lastArmorThresholds.put(slotIndex, durabilityPercent);
               }
            } else {
               lastEquippedArmorStacks.remove(slotIndex);
               equipDamageAlertedSlots.remove(slotIndex);
               triggeredArmorThresholds.remove(slotIndex);
            }
         }

         Set<Integer> damageSlots = new HashSet<>(lastRecordedItemDamage.keySet());
         damageSlots.removeAll(currentEquipped);

         for (Integer index : damageSlots) {
            lastRecordedItemDamage.remove(index);
            lastEquippedArmorStacks.remove(index);
            equipDamageAlertedSlots.remove(index);
            triggeredArmorThresholds.remove(index);
         }
      }
   }

   private static class AmmoSnapshot {
      static final HevEvents.AmmoSnapshot EMPTY = new HevEvents.AmmoSnapshot(null, 0, -2, false);
      final Item item;
      final int count;
      final int slot;
      final boolean offhand;

      AmmoSnapshot(Item item, int count, int slot, boolean offhand) {
         this.item = item;
         this.count = count;
         this.slot = slot;
         this.offhand = offhand;
      }

      boolean isEmpty() {
         return this.item == null || this.count <= 0;
      }
   }
}
