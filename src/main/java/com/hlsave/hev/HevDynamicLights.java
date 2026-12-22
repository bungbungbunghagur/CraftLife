package com.hlsave.hev;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.thinkingstudio.ryoamiclights.DynamicLightSource;
import org.thinkingstudio.ryoamiclights.DynamicLightsMode;
import org.thinkingstudio.ryoamiclights.RyoamicLights;

/**
 * Flashlight light for RyoamicLights on Forge 1.20.1.
 * The light is a point light at the block the player looks at while the flashlight is on.
 */
public class HevDynamicLights {
    private static FlashlightLight light;

    public static void tick(Minecraft client) {
        Level level = client.level;
        RyoamicLights manager = RyoamicLights.get();
        if (manager == null) {
            return;
        }
        BlockPos target = HevFlashlight.isOn() && client.player != null ? HevFlashlight.getTargetPos() : null;
        if (level == null || target == null) {
            reset();
            return;
        }
        if (light == null || light.level != level) {
            if (light != null) {
                manager.removeLightSource(light);
            }
            light = new FlashlightLight(level);
        }
        light.setPosition(target);
        if (!manager.containsLightSource(light)) {
            manager.addLightSource(light);
        }
        RyoamicLights.updateTracking(light);
    }

    public static void reset() {
        if (light != null) {
            RyoamicLights manager = RyoamicLights.get();
            if (manager != null) {
                manager.removeLightSource(light);
            }
            light = null;
        }
    }

    private static class FlashlightLight implements DynamicLightSource {
        final Level level;
        private double x;
        private double y;
        private double z;
        private double prevX;
        private double prevY;
        private double prevZ;
        private int lastLuminance = 0;
        private long lastUpdate = 0L;
        private LongOpenHashSet trackedLitChunkPos = new LongOpenHashSet();

        FlashlightLight(Level level) {
            this.level = level;
        }

        void setPosition(BlockPos pos) {
            this.x = pos.getX() + 0.5;
            this.y = pos.getY() + 0.5;
            this.z = pos.getZ() + 0.5;
        }

        @Override
        public double ryoamicLights$getDynamicLightX() {
            return this.x;
        }

        @Override
        public double ryoamicLights$getDynamicLightY() {
            return this.y;
        }

        @Override
        public double ryoamicLights$getDynamicLightZ() {
            return this.z;
        }

        @Override
        public Level ryoamicLights$getDynamicLightWorld() {
            return this.level;
        }

        @Override
        public void ryoamicLights$resetDynamicLight() {
            this.lastLuminance = 0;
        }

        @Override
        public int ryoamicLights$getLuminance() {
            RyoamicLights manager = RyoamicLights.get();
            if (manager == null || !manager.containsLightSource(this)) {
                return 0;
            }
            return HevFlashlight.isOn() ? 15 : 0;
        }

        @Override
        public void ryoamicLights$dynamicLightTick() {
        }

        @Override
        public boolean ryoamicLights$shouldUpdateDynamicLight() {
            RyoamicLights manager = RyoamicLights.get();
            if (manager == null) {
                return false;
            }
            DynamicLightsMode mode = manager.config.getDynamicLightsMode();
            if (!mode.isEnabled()) {
                return false;
            }
            if (mode.hasDelay()) {
                long currentTime = System.currentTimeMillis();
                if (currentTime < this.lastUpdate + mode.getDelay()) {
                    return false;
                }
                this.lastUpdate = currentTime;
            }
            return true;
        }

        @Override
        public boolean ryoamiclights$updateDynamicLight(LevelRenderer renderer) {
            if (!this.ryoamicLights$shouldUpdateDynamicLight()) {
                return false;
            }
            double deltaX = this.x - this.prevX;
            double deltaY = this.y - this.prevY;
            double deltaZ = this.z - this.prevZ;
            int luminance = this.ryoamicLights$getLuminance();
            if (Math.abs(deltaX) > 0.1 || Math.abs(deltaY) > 0.1 || Math.abs(deltaZ) > 0.1 || luminance != this.lastLuminance) {
                this.prevX = this.x;
                this.prevY = this.y;
                this.prevZ = this.z;
                this.lastLuminance = luminance;
                LongOpenHashSet newPos = new LongOpenHashSet();
                if (luminance > 0) {
                    int blockX = (int) Math.floor(this.x);
                    int blockY = (int) Math.floor(this.y);
                    int blockZ = (int) Math.floor(this.z);
                    BlockPos.MutableBlockPos chunkPos = new BlockPos.MutableBlockPos(
                            blockX >> 4, SectionPos.blockToSectionCoord(blockY), blockZ >> 4);
                    RyoamicLights.scheduleChunkRebuild(renderer, chunkPos);
                    RyoamicLights.updateTrackedChunks(chunkPos, this.trackedLitChunkPos, newPos);
                    Direction directionX = (blockX & 15) >= 8 ? Direction.EAST : Direction.WEST;
                    Direction directionY = (blockY & 15) >= 8 ? Direction.UP : Direction.DOWN;
                    Direction directionZ = (blockZ & 15) >= 8 ? Direction.SOUTH : Direction.NORTH;
                    for (int i = 0; i < 7; i++) {
                        if (i % 4 == 0) {
                            chunkPos.move(directionX);
                        } else if (i % 4 == 1) {
                            chunkPos.move(directionZ);
                        } else if (i % 4 == 2) {
                            chunkPos.move(directionX.getOpposite());
                        } else {
                            chunkPos.move(directionZ.getOpposite());
                            chunkPos.move(directionY);
                        }
                        RyoamicLights.scheduleChunkRebuild(renderer, chunkPos);
                        RyoamicLights.updateTrackedChunks(chunkPos, this.trackedLitChunkPos, newPos);
                    }
                }
                this.ryoamiclights$scheduleTrackedChunksRebuild(renderer);
                this.trackedLitChunkPos = newPos;
                return true;
            }
            return false;
        }

        @Override
        public void ryoamiclights$scheduleTrackedChunksRebuild(LevelRenderer renderer) {
            if (Minecraft.getInstance().level == this.level) {
                for (long pos : this.trackedLitChunkPos) {
                    RyoamicLights.scheduleChunkRebuild(renderer, pos);
                }
            }
        }
    }
}
