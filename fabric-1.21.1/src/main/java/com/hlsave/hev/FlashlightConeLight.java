package com.hlsave.hev;

import com.mojang.math.Axis;
import dev.lambdaurora.lambdynlights.api.behavior.DynamicLightBehavior;
import dev.lambdaurora.lambdynlights.api.behavior.DynamicLightBehavior.BoundingBox;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix3d;
import org.joml.Vector3d;

class FlashlightConeLight implements DynamicLightBehavior {
   private static final double RADIUS = 2.2;
   private static final double DEPTH = 7.5;
   private static final double DISTANCE_DELTA = 1.2;
   private final Entity entity;
   private double prevX;
   private double prevY;
   private double prevZ;
   private float prevYaw;
   private float prevPitch;
   private Matrix3d rotationMatrix;
   private Matrix3d inverseRotationMatrix;

   FlashlightConeLight(Entity entity) {
      this.entity = entity;
      this.computeMatrices();
   }

   public double lightAtPos(BlockPos pos, double falloffRatio) {
      Vector3d coord = this.worldToEntitySpace(new Vector3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
      double sdf = Math.min(2.2 * (0.5 - coord.y() / 7.5) - Math.sqrt(coord.x() * coord.x() + coord.z() * coord.z()), 3.75 - Math.abs(coord.y()));
      double distance = 3.75 - coord.y() - 1.2;
      if (distance <= 0.0) {
         return 0.0;
      } else {
         double intensity = 7.5 / Math.pow(distance, 1.5);
         double light = intensity * 15.0;
         return smoothstep(sdf) * light;
      }
   }

   public BoundingBox getBoundingBox() {
      double[] horizontal = new double[]{-2.2, 2.2};
      double[] vertical = new double[]{-Math.ceil(3.75), Math.floor(3.75)};
      double minX = Double.MAX_VALUE;
      double minY = Double.MAX_VALUE;
      double minZ = Double.MAX_VALUE;
      double maxX = -Double.MAX_VALUE;
      double maxY = -Double.MAX_VALUE;
      double maxZ = -Double.MAX_VALUE;

      for (double x : horizontal) {
         for (double y : vertical) {
            for (double z : horizontal) {
               Vector3d world = this.entityToWorldSpace(new Vector3d(x, y, z));
               minX = Math.min(minX, world.x());
               maxX = Math.max(maxX, world.x());
               minY = Math.min(minY, world.y());
               maxY = Math.max(maxY, world.y());
               minZ = Math.min(minZ, world.z());
               maxZ = Math.max(maxZ, world.z());
            }
         }
      }

      return new BoundingBox(
         (int)Math.floor(minX), (int)Math.floor(minY), (int)Math.floor(minZ), (int)Math.ceil(maxX), (int)Math.ceil(maxY), (int)Math.ceil(maxZ)
      );
   }

   public boolean hasChanged() {
      if (!(Math.abs(this.entity.getX() - this.prevX) >= 0.1)
         && !(Math.abs(this.entity.getY() - this.prevY) >= 0.1)
         && !(Math.abs(this.entity.getZ() - this.prevZ) >= 0.1)
         && !(Math.abs(this.entity.getYRot() - this.prevYaw) >= 0.1)
         && !(Math.abs(this.entity.getXRot() - this.prevPitch) >= 0.1)) {
         return false;
      } else {
         this.prevX = this.entity.getX();
         this.prevY = this.entity.getY();
         this.prevZ = this.entity.getZ();
         this.prevYaw = this.entity.getYRot();
         this.prevPitch = this.entity.getXRot();
         this.computeMatrices();
         return true;
      }
   }

   private void computeMatrices() {
      Matrix3d matrix = new Matrix3d();
      matrix.rotate(Axis.ZP.rotationDegrees(this.entity.getXRot()));
      matrix.rotate(Axis.ZN.rotation((float) (Math.PI / 2)));
      matrix.rotate(Axis.YP.rotationDegrees(this.entity.getYRot()));
      matrix.rotate(Axis.YP.rotation((float) (Math.PI / 2)));
      this.rotationMatrix = matrix;
      this.inverseRotationMatrix = matrix.invert(new Matrix3d());
   }

   private Vector3d worldToEntitySpace(Vector3d in) {
      in.sub(this.entity.getX(), this.entity.getEyeY(), this.entity.getZ());
      in.mul(this.rotationMatrix);
      in.y += 2.55;
      return in;
   }

   private Vector3d entityToWorldSpace(Vector3d in) {
      in.y -= 2.55;
      in.mul(this.inverseRotationMatrix);
      in.add(this.entity.getX(), this.entity.getEyeY(), this.entity.getZ());
      return in;
   }

   private static double smoothstep(double x) {
      double t = Math.max(0.0, Math.min(1.0, x));
      return t * t * (3.0 - 2.0 * t);
   }
}
