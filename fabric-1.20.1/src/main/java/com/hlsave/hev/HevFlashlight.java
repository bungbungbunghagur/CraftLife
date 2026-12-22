package com.hlsave.hev;

import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class HevFlashlight {
   private static final double MAX_DISTANCE = 32.0;
   private static final int DRAIN_TICKS_PER_UNIT = 24;
   private static final int CHARGE_TICKS_PER_UNIT = 4;
   private static final int LOW_BATTERY_THRESHOLD = 20;
   private static volatile boolean on = false;
   private static volatile BlockPos targetPos = null;
   private static volatile int battery = 100;
   private static int batteryTickCounter = 0;

   public static void resetBattery() {
      battery = 100;
      batteryTickCounter = 0;
      on = false;
      targetPos = null;
   }

   public static void tick(Minecraft client) {
      while (com.hlsave.client.HLKeys.FLASHLIGHT.consumeClick()) {
         if (on) {
            on = false;
            HevSounds.playUISound("flashlight");
         } else if (battery > 0) {
            on = true;
            HevSounds.playUISound("flashlight");
         }
      }

      updateBattery();
      if (on && client.player != null && client.level != null) {
         targetPos = raycastTarget(client.player);
      } else {
         targetPos = null;
      }
   }

   private static void updateBattery() {
      batteryTickCounter++;
      if (on) {
         if (batteryTickCounter >= 24) {
            batteryTickCounter = 0;
            if (battery > 0) {
               battery--;
            }

            if (battery <= 0) {
               battery = 0;
               on = false;
            }
         }
      } else if (battery < 100) {
         if (batteryTickCounter >= 4) {
            batteryTickCounter = 0;
            battery++;
         }
      } else {
         batteryTickCounter = 0;
      }
   }

   private static BlockPos raycastTarget(Player player) {
      HitResult hit = ProjectileUtil.getHitResultOnViewVector(player, entity -> entity != player && entity.isAlive() && !entity.isSpectator(), 32.0);
      if (hit instanceof EntityHitResult entityHit) {
         Entity target = entityHit.getEntity();
         return BlockPos.containing(target.getX(), target.getY() + target.getBbHeight() / 2.0, target.getZ());
      } else {
         return hit instanceof BlockHitResult blockHit && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
            ? blockHit.getBlockPos().relative(blockHit.getDirection())
            : null;
      }
   }

   public static boolean isOn() {
      return on;
   }

   public static int getBattery() {
      return battery;
   }

   public static boolean isLowBattery() {
      return battery < 20;
   }

   public static BlockPos getTargetPos() {
      return targetPos;
   }
}
