package com.hlsave.hev;

import dev.lambdaurora.lambdynlights.api.behavior.DynamicLightBehavior;
import dev.lambdaurora.lambdynlights.api.behavior.DynamicLightBehavior.BoundingBox;
import net.minecraft.core.BlockPos;

class FlashlightPointLight implements DynamicLightBehavior {
   private static final double PEAK_LUMINANCE = 15.0;
   private static final double RADIUS = 3.0;
   private double x;
   private double y;
   private double z;
   private double prevX = Double.NaN;
   private double prevY = Double.NaN;
   private double prevZ = Double.NaN;

   FlashlightPointLight(BlockPos pos) {
      this.setPosition(pos);
   }

   void setPosition(BlockPos pos) {
      this.x = pos.getX() + 0.5;
      this.y = pos.getY() + 0.5;
      this.z = pos.getZ() + 0.5;
   }

   public double lightAtPos(BlockPos pos, double falloffRatio) {
      double dx = pos.getX() + 0.5 - this.x;
      double dy = pos.getY() + 0.5 - this.y;
      double dz = pos.getZ() + 0.5 - this.z;
      double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
      return distance >= 3.0 ? 0.0 : 15.0 * (1.0 - distance / 3.0);
   }

   public BoundingBox getBoundingBox() {
      int bx = (int)Math.floor(this.x);
      int by = (int)Math.floor(this.y);
      int bz = (int)Math.floor(this.z);
      return new BoundingBox(bx, by, bz, bx + 1, by + 1, bz + 1);
   }

   public boolean hasChanged() {
      if (this.x == this.prevX && this.y == this.prevY && this.z == this.prevZ) {
         return false;
      } else {
         this.prevX = this.x;
         this.prevY = this.y;
         this.prevZ = this.z;
         return true;
      }
   }
}
