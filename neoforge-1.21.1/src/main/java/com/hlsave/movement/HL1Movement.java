package com.hlsave.movement;

import com.hlsave.HLConfig;
import com.hlsave.client.HLKeys;
import com.hlsave.net.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Half-Life 1 (GoldSrc) player movement, ported from the shared pmove code that the
 * client and the server use in Half-Life. The local player simulates it on the client
 * and sends the resulting position to the server, as Minecraft does for player input.
 * <p>
 * One Half-Life unit is one inch and one Minecraft block is one metre, so the player
 * hull and eye height match: 72 units tall and 64 units to the eyes.
 */
public final class HL1Movement {

    /** Half-Life units in one Minecraft block (1 metre = 39.37 inches). */
    private static final double UNITS_PER_BLOCK = 39.3701D;
    private static final double UNIT = 1.0D / UNITS_PER_BLOCK;

    /** One server tick is 0.05 s. Eight steps give smoother air steering. */
    private static final double TICK_DT = 0.05D;
    private static final int SUBSTEPS = 8;
    private static final double STEP_DT = TICK_DT / SUBSTEPS;

    // GoldSrc defaults (sv_gravity, sv_maxspeed, sv_accelerate, sv_airaccelerate, ...).
    private static final double GRAVITY = 800.0D * UNIT;
    private static final double MAX_SPEED = 320.0D * UNIT;
    private static final double MAX_VELOCITY = 2000.0D * UNIT;
    private static final double ACCELERATE = 10.0D;
    /** Air acceleration for bhop speed gain. Lower gives slower bhop gain. */
    private static final double AIR_ACCELERATE = 7.0D;
    private static final double FRICTION = 4.0D;
    private static final double EDGE_FRICTION = 2.0D;
    private static final double STOP_SPEED = 100.0D * UNIT;
    private static final double CL_FORWARD_SPEED = 400.0D * UNIT;
    private static final double DUCKING_MULTIPLIER = 0.333D;
    private static final double JUMP_IMPULSE = Math.sqrt(2.0D * 800.0D * 45.0D) * UNIT;
    private static final double AIR_ACCELERATE_CAP = 95.0D * UNIT;
    /** Sideways (strafe) key input multiplier for walking, water and ladders. */
    private static final double STRAFE_SPEED_MULTIPLIER = 1.0D;
    /** Sideways input multiplier for air movement with forward or back held. */
    private static final double AIR_STRAFE_SPEED_MULTIPLIER = 0.7D;
    /** Air acceleration for A/D strafing without forward or back. Sharper turns, but a fast 180 still loses speed. */
    private static final double AIR_STRAFE_ACCELERATE = 9.0D;
    /** Block step height used by HL1 movement. One full block, so walking up a block needs no jump. */
    private static final double BLOCK_STEP_HEIGHT = 1.0D;
    /** Upward speed while pushing into a wall in water, so the player climbs out of the water. */
    private static final double WATER_CLIMB_SPEED = 180.0D * UNIT;
    private static final double GROUND_MAX_VELOCITY = 180.0D * UNIT;
    private static final double GROUND_PROBE = 2.0D * UNIT;
    /** GoldSrc fall damage: safe below 580 u/s, fatal at 1024 u/s, 100 HL health points. */
    private static final double FALL_SAFE_SPEED = 580.0D;
    private static final double FALL_FATAL_SPEED = 1024.0D;
    private static final double STEP_SOUND_SPEED = 1.0D * UNIT;
    private static final double STOP_EPSILON = 0.1D * UNIT;
    private static final double WATER_JUMP_SPEED = 100.0D * UNIT;
    private static final double WATER_SINK_SPEED = 60.0D * UNIT;
    private static final double WATER_WISH_FACTOR = 0.8D;

    /** GoldSrc cl_rollangle and cl_rollspeed: view roll from sideways speed. */
    private static final double CL_ROLLANGLE = 2.0D;
    private static final double CL_ROLLSPEED = 200.0D;

    /** GoldSrc cl_movespeedkey: the slow walk key. */
    private static final double WALK_KEY_MULTIPLIER = 0.3D;

    /** GoldSrc PM_LadderMove: MAX_CLIMB_SPEED and the jump-off speed along the ladder normal. */
    private static final double MAX_CLIMB_SPEED = 200.0D * UNIT;
    private static final double LADDER_JUMP_SPEED = 270.0D * UNIT;

    /** Maximum gap between the player hull and the thin ladder face for a ladder to hold. */
    private static final double LADDER_TOUCH = 1.0D / 32.0D;

    /** Crouch pose: slightly taller than a slab, and lifted by one block when crouching. */
    public static final EntityDimensions CROUCH_DIMENSIONS = EntityDimensions.scalable(0.6F, 0.6F).withEyeHeight(0.5F);
    public static final float CROUCH_EYE_HEIGHT = 0.5F;
    public static final double CROUCH_LIFT = 1.0D;

    private static State state;
    private static boolean sentActive;
    private static Player sentActivePlayer;

    private HL1Movement() {
    }

    /**
     * True when the local player is in a state where Half-Life movement takes over from
     * vanilla travel. Water is handled by the Half-Life water move and ladders use the
     * GoldSrc ladder move. Lava, boats, horses, elytra, creative flight, spectator mode
     * and other Minecraft climbables such as vines and scaffolding stay on vanilla movement.
     */
    public static float getRoll() {
        return state != null && state.active ? state.roll : 0.0F;
    }

    public static boolean shouldApply(Player player) {
        if (!HLConfig.HL1_MOVEMENT.get() || !player.level().isClientSide() || !player.isLocalPlayer()) {
            return false;
        }
        return !player.isSpectator()
                && !player.isDeadOrDying()
                && !player.isPassenger()
                && !player.isSleeping()
                && !player.getAbilities().flying
                && !player.isFallFlying()
                && !player.isInLava()
                && (!player.onClimbable() || findLadder(player) != null);
    }

    /** True for the local player while HL1 movement controls it. Used by the pose and hitbox mixins. */
    public static boolean usesHL1(Player player) {
        return player instanceof LocalPlayer && shouldApply(player)
                && !player.isFallFlying()
                && !player.isPassenger()
                && !player.isSpectator()
                && !player.isSleeping()
                && !player.isSwimming();
    }

    /**
     * Keeps the pose valid for HL1 movement: crouch while the crouch key is held, keep the
     * crouch pose while a stand-up is pending, and undo the vanilla SWIMMING fallback when
     * the standing box is blocked on dry land. It never switches to standing while the
     * standing box does not fit, so the hitbox cannot clip into a roof.
     */
    public static void updatePlayerPose(LocalPlayer player) {
        if (!shouldApply(player) || player.isFallFlying() || player.isPassenger()
                || player.isSpectator() || player.isSleeping() || player.isInWater()) {
            return;
        }
        if (player.isShiftKeyDown()) {
            if (player.getPose() != Pose.CROUCHING && canCrouchAt(player, player.getY())) {
                player.setPose(Pose.CROUCHING);
            }
            return;
        }
        if (state != null && state.owner == player && state.wasDuck) {
            // A stand-up is pending. Keep the crouch pose until the movement tick has room to stand.
            if (player.getPose() != Pose.CROUCHING && canCrouchAt(player, player.getY())) {
                player.setPose(Pose.CROUCHING);
            }
        } else if (player.getPose() == Pose.CROUCHING) {
            // Vanilla falls back to CROUCHING when the player touches a wall. Stand up when there is room.
            if (canStandAt(player, player.getY())) {
                player.setPose(Pose.STANDING);
            }
        } else if (player.getPose() == Pose.SWIMMING) {
            if (canStandAt(player, player.getY())) {
                player.setPose(Pose.STANDING);
            } else if (canCrouchAt(player, player.getY())) {
                player.setPose(Pose.CROUCHING);
            }
        }
    }

    /**
     * Called at the head of LivingEntity.travel. Returns true when the move was done here
     * and vanilla travel must be skipped.
     */
    public static boolean onTravel(Player player, Vec3 input, boolean jumpHeld) {
        if (!player.level().isClientSide() || !player.isLocalPlayer()) {
            return false;
        }
        if (!shouldApply(player)) {
            deactivate();
            return false;
        }
        tick(player, input, jumpHeld);
        return true;
    }

    private static void tick(Player player, Vec3 input, boolean jumpHeld) {
        if (state == null || state.owner != player) {
            state = new State(player);
        }
        State s = state;
        double moved = Math.sqrt(sq(player.getX() - s.lastX) + sq(player.getY() - s.lastY) + sq(player.getZ() - s.lastZ));
        if (!s.active || moved > 4.0D) {
            // First tick, or a teleport / dimension change / respawn: take the game's velocity.
            Vec3 dm = player.getDeltaMovement();
            s.vx = finite(dm.x / TICK_DT);
            s.vy = finite(dm.y / TICK_DT);
            s.vz = finite(dm.z / TICK_DT);
            s.onGround = player.onGround();
            s.oldJump = false;
            s.active = true;
            s.crouchLifted = false;
            s.fallSpeed = 0.0D;
            s.midGround = false;
            s.roll = 0.0F;
            s.wasDuck = wantsCrouch(player);
            s.prevYaw = player.getYRot();
        }
        if (!sentActive || sentActivePlayer != player) {
            sentActive = true;
            sentActivePlayer = player;
            sendStatePacket(true, -1.0F);
        }

        boolean duck = wantsCrouch(player);
        boolean walkKey = isSlowKeyDown();
        boolean onLadder = findLadder(player) != null;

        // Force the crouch pose in mid-air too, and apply the one block crouch snap.
        if (usesHL1(player) && duck && player.getPose() != Pose.CROUCHING) {
            player.setPose(Pose.CROUCHING);
        }
        if (!onLadder) {
            if (!s.wasDuck && duck) {
                snapUpForCrouch(player, s);
            } else if (!duck && (s.wasDuck || player.getPose() == Pose.CROUCHING)) {
                // Only stand up when the standing hitbox fits. Otherwise stay crouched.
                snapDownAfterCrouch(player, s);
            }
        }
        // With no room to stand, the player stays crouched and keeps the crouch speed.
        boolean crouched = duck || player.getPose() == Pose.CROUCHING;
        s.wasDuck = crouched;

        boolean effectiveJump = jumpHeld;

        // Vanilla KeyboardInput already multiplies movement by the sneak factor when the
        // player is crouching. Undo that here because Half-Life applies its own 1/3 factor.
        double inLeft = input.x;
        double inForward = input.z;
        if (player.isCrouching()) {
            float slowFactor = Mth.clamp((float) player.getAttributeValue(Attributes.SNEAKING_SPEED), 0.0F, 1.0F);
            if (slowFactor > 1.0E-4F) {
                inLeft /= slowFactor;
                inForward /= slowFactor;
            }
        }

        // Mouse look changes once per tick, but the Half-Life move runs five 10 ms steps.
        // Spread the turn across the steps so air strafing gains speed like a 100 fps client.
        float yawNow = player.getYRot();
        float yawDelta = Mth.wrapDegrees(yawNow - s.prevYaw);
        for (int i = 0; i < SUBSTEPS; i++) {
            float yawStep = s.prevYaw + yawDelta * ((i + 1) / (float) SUBSTEPS);
            simulateStep(player, s, STEP_DT, inLeft, inForward, effectiveJump, crouched, walkKey, yawStep);
        }
        // GoldSrc V_CalcRoll: roll the view by the sideways speed, capped at cl_rollspeed.
        double yawRad = Math.toRadians(yawNow);
        double side = s.vx * (-Math.cos(yawRad)) + s.vz * (-Math.sin(yawRad));
        double sideUnits = side * UNITS_PER_BLOCK;
        double limited = Math.max(-CL_ROLLSPEED, Math.min(CL_ROLLSPEED, sideUnits));
        s.roll = (float) (limited / CL_ROLLSPEED * CL_ROLLANGLE);
        if (s.onGround) {
            s.crouchLifted = false;
        }

        // Other game code and the server packets expect delta movement in blocks per tick.
        player.setDeltaMovement(s.vx * TICK_DT, s.vy * TICK_DT, s.vz * TICK_DT);
        s.lastX = player.getX();
        s.lastY = player.getY();
        s.lastZ = player.getZ();
        s.prevYaw = yawNow;
    }

    private static boolean wantsCrouch(Player player) {
        return player.isShiftKeyDown();
    }

    /** True while the slow walk key or the interact key (E) is held. */
    private static boolean isSlowKeyDown() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft != null && minecraft.options != null
                && (minecraft.options.keySprint.isDown() || HLKeys.INTERACT.isDown());
    }

    private static void snapUpForCrouch(Player player, State s) {
        double targetY = player.getY() + CROUCH_LIFT;
        EntityDimensions dimensions = player.getDimensions(Pose.CROUCHING);
        AABB target = dimensions.makeBoundingBox(player.getX(), targetY, player.getZ());
        if (player.level().noCollision(player, target)) {
            player.setPos(player.getX(), targetY, player.getZ());
            s.crouchLifted = true;
            s.onGround = false;
            player.setOnGround(false);
        }
    }

    private static boolean snapDownAfterCrouch(Player player, State s) {
        double currentY = player.getY();
        double targetY = currentY - CROUCH_LIFT;
        boolean placed = false;
        if (canStandAt(player, targetY)) {
            player.setPos(player.getX(), targetY, player.getZ());
            placed = true;
        } else {
            // PM_UnDuck floor trace: stand on the highest floor inside the drop.
            double floorY = findFloorBelow(player, targetY, currentY);
            if (!Double.isNaN(floorY) && canStandAt(player, floorY)) {
                player.setPos(player.getX(), floorY, player.getZ());
                placed = true;
            }
        }
        if (!placed) {
            // No room to stand here: stay in the crouch pose so the hitbox cannot clip into the roof.
            player.setPose(Pose.CROUCHING);
            return false;
        }
        player.setPose(Pose.STANDING);
        // PM_CategorizePosition: feet on the ground and not moving up.
        if (s.vy <= 0.0D && hasNormalGround(player, s, GROUND_PROBE)) {
            s.midGround = true;
            s.onGround = true;
            s.vy = 0.0D;
            player.setOnGround(true);
        }
        s.crouchLifted = false;
        return true;
    }

    /** True when a hitbox of the given pose fits with the player's feet at the given height. */
    private static boolean fitsAt(Player player, Pose pose, double y) {
        EntityDimensions dimensions = player.getDimensions(pose);
        // Same small shrink as the vanilla canEnterPose test, so touching a wall still counts as room.
        AABB box = dimensions.makeBoundingBox(player.getX(), y, player.getZ()).deflate(1.0E-7D);
        return player.level().noCollision(player, box);
    }

    private static boolean canStandAt(Player player, double y) {
        return fitsAt(player, Pose.STANDING, y);
    }

    private static boolean canCrouchAt(Player player, double y) {
        return fitsAt(player, Pose.CROUCHING, y);
    }

    /** Highest block top under the player hull between minY and maxY, or NaN if none. */
    private static double findFloorBelow(Player player, double minY, double maxY) {
        Level level = player.level();
        AABB box = player.getBoundingBox();
        int minX = Mth.floor(box.minX);
        int maxX = Mth.floor(box.maxX);
        int minZ = Mth.floor(box.minZ);
        int maxZ = Mth.floor(box.maxZ);
        int lowY = Mth.floor(minY) - 1;
        int highY = Mth.floor(maxY) + 1;
        double best = Double.NaN;
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = lowY; y <= highY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    mutable.set(x, y, z);
                    BlockPos pos = mutable.immutable();
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    VoxelShape shape = state.getCollisionShape(level, pos, CollisionContext.of(player));
                    if (shape.isEmpty()) {
                        continue;
                    }
                    for (AABB part : shape.toAabbs()) {
                        AABB other = part.move(x, y, z);
                        if (overlapXZ(box, other) && other.maxY <= maxY + 1.0E-7D
                                && other.maxY >= minY - 1.0E-7D
                                && (Double.isNaN(best) || other.maxY > best)) {
                            best = other.maxY;
                        }
                    }
                }
            }
        }
        return best;
    }

    /** True when a block is right in front of the player hull in the given horizontal direction. */
    private static boolean isAgainstWall(Player player, double dirX, double dirZ) {
        double len = Math.sqrt(dirX * dirX + dirZ * dirZ);
        if (len < 1.0E-6D) {
            return false;
        }
        AABB probe = player.getBoundingBox().deflate(0.0D, 0.001D, 0.0D)
                .expandTowards(dirX / len * 0.15D, 0.0D, dirZ / len * 0.15D);
        return player.level().getBlockCollisions(player, probe).iterator().hasNext();
    }

    /** Normal block collision test. */
    private static boolean hasBlockCollision(Level level, Player player, AABB box, State s) {
        int minX = Mth.floor(box.minX);
        int maxX = Mth.floor(box.maxX);
        int minY = Mth.floor(box.minY);
        int maxY = Mth.floor(box.maxY);
        int minZ = Mth.floor(box.minZ);
        int maxZ = Mth.floor(box.maxZ);
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    mutable.set(x, y, z);
                    BlockPos pos = mutable.immutable();
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    VoxelShape shape = state.getCollisionShape(level, pos, CollisionContext.of(player));
                    if (shape.isEmpty()) {
                        continue;
                    }
                    for (AABB part : shape.toAabbs()) {
                        if (part.move(x, y, z).intersects(box)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    public static void deactivate() {
        if (state != null) {
            state.active = false;
            state.roll = 0.0F;
        }
        if (sentActive) {
            sentActive = false;
            sentActivePlayer = null;
            sendStatePacket(false, -1.0F);
        }
    }

    public static void reset() {
        state = null;
        sentActive = false;
        sentActivePlayer = null;
    }

    private static void sendStatePacket(boolean active, float fallDamage) {
        NetworkHandler.sendHL1State(active, fallDamage);
    }

    private static void simulateStep(Player player, State s, double dt,
                                     double inLeft, double inForward, boolean jumpHeld, boolean duck, boolean walkKey,
                                     float yaw) {
        boolean startedAirborne = !s.onGround;
        boolean midGroundFrame = s.midGround;
        s.midGround = false;
        // Only A/D strafing without forward or back gets the sharper air strafe. Holding W or S
        // keeps the old side speed and acceleration, so W strafing does not give the same turn.
        boolean pureStrafe = Math.abs(inForward) < 1.0E-4D;
        double airLeft = inLeft * (pureStrafe ? STRAFE_SPEED_MULTIPLIER : AIR_STRAFE_SPEED_MULTIPLIER);
        double airAccel = pureStrafe ? AIR_STRAFE_ACCELERATE : AIR_ACCELERATE;
        double airMag = Math.sqrt(airLeft * airLeft + inForward * inForward);
        double airRawSpeed = airMag * CL_FORWARD_SPEED;
        if (walkKey) {
            airRawSpeed *= WALK_KEY_MULTIPLIER;
        }
        double airInputSpeed = Math.min(airRawSpeed, MAX_SPEED);
        if (duck) {
            airInputSpeed *= DUCKING_MULTIPLIER;
        }
        inLeft *= STRAFE_SPEED_MULTIPLIER;
        double mag = Math.sqrt(inLeft * inLeft + inForward * inForward);
        double rawSpeed = mag * CL_FORWARD_SPEED;
        if (walkKey) {
            rawSpeed *= WALK_KEY_MULTIPLIER;
        }
        double inputSpeed = Math.min(rawSpeed, MAX_SPEED);
        if (duck) {
            inputSpeed *= DUCKING_MULTIPLIER;
        }
        if (mag > 1.0E-4D) {
            double[] dir = horizontalDirection(yaw, inLeft, inForward, mag);
            s.lastDirX = dir[0];
            s.lastDirZ = dir[1];
        }

        Ladder ladder = findLadder(player);
        boolean onLadder = ladder != null;
        boolean ladderJump = false;
        if (onLadder) {
            ladderMove(player, s, inLeft, inForward, jumpHeld, duck, yaw, ladder);
            if (!jumpHeld) {
                // PM_LadderMove sets gravity to zero and uses PM_FlyMove, without stair stepping.
                move(player, s, dt, false);
                boolean grounded = isGrounded(player, s);
                s.onGround = grounded;
                if (grounded) {
                    s.vy = 0.0D;
                }
                player.setOnGround(grounded);
                s.fallSpeed = 0.0D;
                player.resetFallDistance();
                s.pendingFall = false;
                return;
            }
            ladderJump = true;
            s.onGround = false;
            player.setOnGround(false);
        }

        int water = waterLevel(player);
        boolean inWater = water >= 2;

        // PM_AddCorrectGravity: first half of gravity before the move.
        if (!inWater) {
            s.vy -= GRAVITY * 0.5D * dt;
            clampVelocity(s);
        }

        // PM_Jump. With auto jump on, holding jump jumps again at once on landing.
        if (jumpHeld) {
            if (ladderJump) {
                // Ladder jump velocity comes from PM_LadderMove. PM_Jump does not run on a ladder.
                s.oldJump = true;
            } else if (inWater) {
                s.vy = WATER_JUMP_SPEED;
                s.onGround = false;
                player.setOnGround(false);
            } else if (!s.onGround) {
                s.oldJump = true;
            } else if (!s.oldJump || midGroundFrame || HLConfig.AUTO_JUMP.get()) {
                s.onGround = false;
                player.setOnGround(false);
                s.vy = JUMP_IMPULSE;
                // PM_FixupGravityVelocity is also called inside PM_Jump, right after the impulse.
                s.vy -= GRAVITY * 0.5D * dt;
                s.oldJump = true;
            }
        } else {
            s.oldJump = false;
        }

        if (inWater) {
            boolean waterWallClimb = false;
            if (mag > 1.0E-4D) {
                double[] waterDir = horizontalDirection(yaw, inLeft, inForward, mag);
                waterWallClimb = isAgainstWall(player, waterDir[0], waterDir[1]);
                if (waterWallClimb) {
                    s.vy = Math.max(s.vy, WATER_CLIMB_SPEED);
                }
            }
            waterMove(player, s, dt, inLeft, inForward, mag, inputSpeed, waterWallClimb);
            boolean grounded = isGrounded(player, s);
            s.onGround = grounded;
            player.setOnGround(grounded);
            s.fallSpeed = 0.0D;
            applyPendingFallDamage(player, s, grounded);
            return;
        }

        if (s.onGround) {
            // PM_Friction, then PM_WalkMove.
            s.vy = 0.0D;
            applyFriction(player, s, dt);
            clampVelocity(s);
            s.vy = 0.0D;
            if (mag > 1.0E-4D && inputSpeed > 0.0D) {
                double[] dir = horizontalDirection(yaw, inLeft, inForward, mag);
                accelerate(s, dir[0], dir[1], inputSpeed, ACCELERATE, dt);
            }
            s.vy = 0.0D;
            double speed = Math.sqrt(s.vx * s.vx + s.vz * s.vz);
            if (speed < STEP_SOUND_SPEED) {
                s.vx = 0.0D;
                s.vz = 0.0D;
            }
            player.setOnGround(true);
            move(player, s, dt);
        } else {
            // PM_AirAccelerate, then PM_FlyMove.
            boolean waterClimbOut = false;
            if (airMag > 1.0E-4D && airInputSpeed > 0.0D) {
                double[] dir = horizontalDirection(yaw, airLeft, inForward, airMag);
                airAccelerate(s, dir[0], dir[1], airInputSpeed, airAccel, dt);
                // At the water surface, keep rising and step onto the ledge when pushing into a wall.
                if (water >= 1 && isAgainstWall(player, dir[0], dir[1])) {
                    s.vy = Math.max(s.vy, WATER_CLIMB_SPEED);
                    waterClimbOut = true;
                }
            }
            clampVelocity(s);
            s.fallSpeed = Math.max(0.0D, -s.vy);
            move(player, s, dt, true, waterClimbOut);
        }

        // PM_CatagorizePosition runs before the remaining gravity is added.
        boolean grounded = isGrounded(player, s);

        // PM_FixupGravityVelocity, then PM_CheckVelocity and the ground velocity reset.
        boolean inWaterAfter = waterLevel(player) >= 2;
        if (!inWaterAfter) {
            s.vy -= GRAVITY * 0.5D * dt;
        }
        clampVelocity(s);

        s.onGround = grounded;
        player.setOnGround(grounded);
        applyPendingFallDamage(player, s, grounded);
        if (grounded) {
            s.vy = 0.0D;
            if (startedAirborne || midGroundFrame) {
                land(player, s);
            }
        } else if (midGroundFrame) {
            // Jumpbug: unduck on the ground and jump in the same tick, also with held jump.
            // Duckbug: unduck on the ground and leave it in the same tick.
            s.fallSpeed = 0.0D;
            player.resetFallDistance();
            sendStatePacket(true, 0.0F);
        }
    }

    /**
     * PM_LadderMove: movement relative to the ladder plane, with MAX_CLIMB_SPEED.
     * Jumping on a ladder sets velocity to the ladder normal * 270 and leaves the ladder.
     */
    private static void ladderMove(Player player, State s, double inLeft, double inForward,
                                   boolean jumpHeld, boolean duck, float yaw, Ladder ladder) {
        double nx = ladder.normalX();
        double nz = ladder.normalZ();
        if (jumpHeld) {
            s.vx = nx * LADDER_JUMP_SPEED;
            s.vy = 0.0D;
            s.vz = nz * LADDER_JUMP_SPEED;
            return;
        }

        double climbSpeed = MAX_CLIMB_SPEED;
        if (climbSpeed > MAX_SPEED) {
            climbSpeed = MAX_SPEED;
        }
        if (duck) {
            climbSpeed *= DUCKING_MULTIPLIER;
        }

        double forward = 0.0D;
        double right = 0.0D;
        if (inForward < -1.0E-4D) {
            forward -= climbSpeed;
        }
        if (inForward > 1.0E-4D) {
            forward += climbSpeed;
        }
        if (inLeft > 1.0E-4D) {
            right -= climbSpeed;
        }
        if (inLeft < -1.0E-4D) {
            right += climbSpeed;
        }

        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(player.getXRot());
        double cosPitch = Math.cos(pitchRad);
        double viewX = -Math.sin(yawRad) * cosPitch;
        double viewY = -Math.sin(pitchRad);
        double viewZ = Math.cos(yawRad) * cosPitch;
        double rightX = -Math.cos(yawRad);
        double rightZ = -Math.sin(yawRad);

        double vx = viewX * forward + rightX * right;
        double vy = viewY * forward;
        double vz = viewZ * forward + rightZ * right;

        // perp = normalize(cross(up, planeNormal)), with up = (0, 1, 0).
        double perpX = nz;
        double perpZ = -nx;
        double perpLen = Math.sqrt(perpX * perpX + perpZ * perpZ);
        if (perpLen > 1.0E-6D) {
            perpX /= perpLen;
            perpZ /= perpLen;
        }

        // Decompose velocity into the ladder plane, then turn the part into the ladder
        // face into velocity along the face. The result points up when moving into the ladder.
        double normal = vx * nx + vz * nz;
        double lateralX = vx - nx * normal;
        double lateralY = vy;
        double lateralZ = vz - nz * normal;
        double tmpY = nz * perpX - nx * perpZ;
        s.vx = lateralX;
        s.vy = lateralY - normal * tmpY;
        s.vz = lateralZ;

        // On the floor and moving away from the ladder: step off with MAX_CLIMB_SPEED.
        if (hasNormalGround(player, s, GROUND_PROBE) && normal > 0.0D) {
            s.vx += nx * MAX_CLIMB_SPEED;
            s.vz += nz * MAX_CLIMB_SPEED;
        }
    }

    /**
     * PM_Ladder: a ladder the player hull touches, with its outward normal. The test uses the
     * thin ladder shape, like the ladder trigger brush in GoldSrc, not the whole block cube.
     * This lets the player stand right against the ladder and climb through one block holes.
     */
    private static Ladder findLadder(Player player) {
        Level level = player.level();
        AABB box = player.getBoundingBox().inflate(LADDER_TOUCH);
        int minX = Mth.floor(box.minX);
        int maxX = Mth.floor(box.maxX);
        int minY = Mth.floor(box.minY);
        int maxY = Mth.floor(box.maxY);
        int minZ = Mth.floor(box.minZ);
        int maxZ = Mth.floor(box.maxZ);
        double cx = player.getX();
        double cy = player.getY() + player.getBbHeight() * 0.5D;
        double cz = player.getZ();
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        Ladder best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    mutable.set(x, y, z);
                    BlockState state = level.getBlockState(mutable);
                    if (!isLadder(state)) {
                        continue;
                    }
                    VoxelShape shape = state.getShape(level, mutable, CollisionContext.of(player));
                    if (shape.isEmpty()) {
                        shape = state.getCollisionShape(level, mutable, CollisionContext.of(player));
                    }
                    if (shape.isEmpty() || !touchesShape(shape, x, y, z, box)) {
                        continue;
                    }
                    double nx;
                    double nz;
                    Direction facing = ladderFacing(state);
                    if (facing != null) {
                        nx = facing.getStepX();
                        nz = facing.getStepZ();
                    } else {
                        double dx = cx - (x + 0.5D);
                        double dz = cz - (z + 0.5D);
                        double len = Math.sqrt(dx * dx + dz * dz);
                        if (len < 1.0E-4D) {
                            continue;
                        }
                        nx = dx / len;
                        nz = dz / len;
                    }
                    double dx = x + 0.5D - cx;
                    double dy = y + 0.5D - cy;
                    double dz = z + 0.5D - cz;
                    double distance = dx * dx + dy * dy + dz * dz;
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = new Ladder(nx, nz);
                    }
                }
            }
        }
        return best;
    }

    /** Vanilla ladders, ladder blocks from mods, and other climbables shaped like a ladder. */
    private static boolean isLadder(BlockState state) {
        if (state.getBlock() instanceof LadderBlock) {
            return true;
        }
        if (!state.is(BlockTags.CLIMBABLE)) {
            return false;
        }
        if (ladderFacing(state) != null) {
            return true;
        }
        return state.getBlock().getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT).contains("ladder");
    }

    private static Direction ladderFacing(BlockState state) {
        if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            Direction facing = state.getValue(HorizontalDirectionalBlock.FACING);
            if (facing.getAxis().isHorizontal()) {
                return facing;
            }
        }
        return null;
    }

    private static boolean touchesShape(VoxelShape shape, int x, int y, int z, AABB box) {
        for (AABB part : shape.toAabbs()) {
            if (part.move(x, y, z).intersects(box)) {
                return true;
            }
        }
        return false;
    }

    /** PM_Friction: ground friction, with the extra edge friction near a drop. */
    private static void applyFriction(Player player, State s, double dt) {
        double speed = Math.sqrt(s.vx * s.vx + s.vy * s.vy + s.vz * s.vz);
        if (speed < STOP_EPSILON) {
            return;
        }
        double drop = 0.0D;
        if (s.onGround) {
            double friction = FRICTION;
            if (isNearEdge(player, s)) {
                friction *= EDGE_FRICTION;
            }
            double control = speed < STOP_SPEED ? STOP_SPEED : speed;
            drop += control * friction * dt;
        }
        double newspeed = speed - drop;
        if (newspeed < 0.0D) {
            newspeed = 0.0D;
        }
        newspeed /= speed;
        s.vx *= newspeed;
        s.vy *= newspeed;
        s.vz *= newspeed;
    }

    /** PM_Accelerate: ground acceleration toward the wish direction, capped at max speed. */
    private static void accelerate(State s, double dirX, double dirZ, double wishSpeed, double accel, double dt) {
        double currentSpeed = s.vx * dirX + s.vz * dirZ;
        double addSpeed = wishSpeed - currentSpeed;
        if (addSpeed <= 0.0D) {
            return;
        }
        double accelSpeed = accel * dt * wishSpeed;
        if (accelSpeed > addSpeed) {
            accelSpeed = addSpeed;
        }
        s.vx += accelSpeed * dirX;
        s.vz += accelSpeed * dirZ;
    }

    /**
     * PM_AirAccelerate: A/D strafe alone gains speed without holding W. The wish speed cap
     * is above the GoldSrc 30 units/s for easy strafing, but below the full 320 units/s
     * so bhop speed builds up slower.
     */
    private static void airAccelerate(State s, double dirX, double dirZ, double wishSpeed, double accel, double dt) {
        double wishSpd = Math.min(wishSpeed, AIR_ACCELERATE_CAP);
        double currentSpeed = s.vx * dirX + s.vz * dirZ;
        double addSpeed = wishSpd - currentSpeed;
        if (addSpeed <= 0.0D) {
            return;
        }
        double accelSpeed = accel * wishSpeed * dt;
        if (accelSpeed > addSpeed) {
            accelSpeed = addSpeed;
        }
        s.vx += accelSpeed * dirX;
        s.vz += accelSpeed * dirZ;
    }

    /** PM_WaterMove: friction on all axes, view-directed swimming, sink when idle. */
    private static void waterMove(Player player, State s, double dt,
                                  double inLeft, double inForward, double mag, double inputSpeed, boolean wallClimb) {
        double wishX = 0.0D;
        double wishY = 0.0D;
        double wishZ = 0.0D;
        if (mag > 1.0E-4D) {
            double forward = inForward / mag;
            double left = inLeft / mag;
            Vec3 look = player.getViewVector(1.0F);
            double yaw = Math.toRadians(player.getYRot());
            double leftX = Math.cos(yaw);
            double leftZ = Math.sin(yaw);
            wishX = (look.x * forward + leftX * left) * inputSpeed;
            wishY = (look.y * forward) * inputSpeed;
            wishZ = (look.z * forward + leftZ * left) * inputSpeed;
        }
        if (mag <= 1.0E-4D) {
            wishY -= WATER_SINK_SPEED;
        }

        double wishSpeed = Math.sqrt(wishX * wishX + wishY * wishY + wishZ * wishZ);
        double dirX = 0.0D;
        double dirY = 0.0D;
        double dirZ = 0.0D;
        if (wishSpeed > 0.0D) {
            dirX = wishX / wishSpeed;
            dirY = wishY / wishSpeed;
            dirZ = wishZ / wishSpeed;
        }
        if (wishSpeed > MAX_SPEED) {
            wishSpeed = MAX_SPEED;
        }
        wishSpeed *= WATER_WISH_FACTOR;

        double speed = Math.sqrt(s.vx * s.vx + s.vy * s.vy + s.vz * s.vz);
        double newspeed = 0.0D;
        if (speed > 0.0D) {
            newspeed = speed - dt * speed * FRICTION;
            if (newspeed < 0.0D) {
                newspeed = 0.0D;
            }
            double scale = newspeed / speed;
            s.vx *= scale;
            s.vy *= scale;
            s.vz *= scale;
        }

        if (wishSpeed > STOP_EPSILON) {
            double addSpeed = wishSpeed - newspeed;
            if (addSpeed > 0.0D) {
                double accelSpeed = ACCELERATE * wishSpeed * dt;
                if (accelSpeed > addSpeed) {
                    accelSpeed = addSpeed;
                }
                s.vx += dirX * accelSpeed;
                s.vy += dirY * accelSpeed;
                s.vz += dirZ * accelSpeed;
            }
        }

        clampVelocity(s);
        move(player, s, dt, true, wallClimb);
    }

    /** Moves the player with normal block collision. */
    private static void move(Player player, State s, double dt) {
        move(player, s, dt, true);
    }

    /** Moves the player with normal block collision. Ladder movement disables stair stepping. */
    private static void move(Player player, State s, double dt, boolean allowStep) {
        move(player, s, dt, allowStep, false);
    }

    /** Moves the player. stepInAir also allows a step up while off the ground, for water climbing. */
    private static void move(Player player, State s, double dt, boolean allowStep, boolean stepInAir) {
        double dx = s.vx * dt;
        double dy = s.vy * dt;
        double dz = s.vz * dt;

        Level level = player.level();
        AABB box = player.getBoundingBox();
        double stepHeight = Math.max(player.maxUpStep(), BLOCK_STEP_HEIGHT);
        boolean canStep = allowStep && (s.onGround || stepInAir);
        AABB sweep = box.expandTowards(dx, dy, dz).inflate(0.01D);
        if (canStep) {
            // Include blocks above the head so a step up can never move the hitbox into a ceiling.
            sweep = sweep.expandTowards(0.0D, stepHeight, 0.0D);
        }

        int minX = Mth.floor(sweep.minX);
        int maxX = Mth.floor(sweep.maxX);
        int minY = Mth.floor(sweep.minY);
        int maxY = Mth.floor(sweep.maxY);
        int minZ = Mth.floor(sweep.minZ);
        int maxZ = Mth.floor(sweep.maxZ);

        List<AABB> boxes = new ArrayList<>();
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    mutable.set(x, y, z);
                    BlockPos pos = mutable.immutable();
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    VoxelShape shape = state.getCollisionShape(level, pos, CollisionContext.of(player));
                    if (shape.isEmpty()) {
                        continue;
                    }
                    for (AABB part : shape.toAabbs()) {
                        boxes.add(part.move(x, y, z));
                    }
                }
            }
        }

        MoveResult result = collideMove(box, dx, dy, dz, boxes, canStep, stepHeight);

        player.setPos(player.getX() + result.dx, player.getY() + result.dy, player.getZ() + result.dz);
        player.horizontalCollision = Math.abs(result.dx - dx) > 1.0E-7D || Math.abs(result.dz - dz) > 1.0E-7D;
        player.verticalCollision = Math.abs(result.dy - dy) > 1.0E-7D;
        player.verticalCollisionBelow = result.dy < dy - 1.0E-7D && dy < 0.0D;

        s.pendingFall = true;
        s.pendingFallY = result.dy;

        double newVy = result.dy / dt;
        if (result.dy > dy + 1.0E-7D) {
            // A step up is support, not upward speed. Keep only the requested upward speed,
            // so a step out of water with upward velocity cannot become a launch.
            newVy = Math.max(0.0D, dy / dt);
        }
        s.vx = clipSmall(finite(result.dx / dt));
        s.vy = clipSmall(finite(newVy));
        s.vz = clipSmall(finite(result.dz / dt));
    }

    private static MoveResult collideMove(AABB box, double dx, double dy, double dz,
                                          List<AABB> boxes, boolean grounded, double stepHeight) {
        MoveResult direct = resolveMove(box, dx, dy, dz, boxes);
        boolean blockedH = Math.abs(direct.dx - dx) > 1.0E-7D || Math.abs(direct.dz - dz) > 1.0E-7D;
        double requestedSqr = dx * dx + dz * dz;
        if (!grounded || stepHeight <= 0.0D || !blockedH || requestedSqr < 1.0E-12D) {
            return direct;
        }
        // Block step up with the HL1 step height (one full block).
        double up = clipY(box, stepHeight, boxes);
        if (up <= 1.0E-5D) {
            return direct;
        }
        AABB raised = box.move(0.0D, up, 0.0D);
        MoveResult horizontal = resolveMove(raised, dx, 0.0D, dz, boxes);
        AABB after = raised.move(horizontal.dx, horizontal.dy, horizontal.dz);
        double down = clipY(after, -(up + stepHeight), boxes);
        MoveResult stepped = new MoveResult(horizontal.dx, up + horizontal.dy + down, horizontal.dz);
        double directProgress = (direct.dx * dx + direct.dz * dz) / requestedSqr;
        double stepProgress = (stepped.dx * dx + stepped.dz * dz) / requestedSqr;
        return stepProgress > directProgress + 1.0E-4D ? stepped : direct;
    }

    private static MoveResult resolveMove(AABB box, double dx, double dy, double dz, List<AABB> boxes) {
        double ndy = clipY(box, dy, boxes);
        AABB afterY = box.move(0.0D, ndy, 0.0D);
        double ndx = clipX(afterY, dx, boxes);
        AABB afterX = afterY.move(ndx, 0.0D, 0.0D);
        double ndz = clipZ(afterX, dz, boxes);
        return new MoveResult(ndx, ndy, ndz);
    }

    private static double clipY(AABB box, double dy, List<AABB> boxes) {
        if (dy == 0.0D) {
            return 0.0D;
        }
        if (dy < 0.0D) {
            double limit = box.minY + dy;
            for (AABB other : boxes) {
                if (overlapXZ(box, other) && other.maxY <= box.minY + 1.0E-7D && other.maxY > limit) {
                    limit = other.maxY;
                }
            }
            return limit - box.minY;
        }
        double limit = box.maxY + dy;
        for (AABB other : boxes) {
            if (overlapXZ(box, other) && other.minY >= box.maxY - 1.0E-7D && other.minY < limit) {
                limit = other.minY;
            }
        }
        return limit - box.maxY;
    }

    private static double clipX(AABB box, double dx, List<AABB> boxes) {
        if (dx == 0.0D) {
            return 0.0D;
        }
        if (dx > 0.0D) {
            double limit = box.maxX + dx;
            for (AABB other : boxes) {
                if (overlapYZ(box, other) && other.minX >= box.maxX - 1.0E-7D && other.minX < limit) {
                    limit = other.minX;
                }
            }
            return limit - box.maxX;
        }
        double limit = box.minX + dx;
        for (AABB other : boxes) {
            if (overlapYZ(box, other) && other.maxX <= box.minX + 1.0E-7D && other.maxX > limit) {
                limit = other.maxX;
            }
        }
        return limit - box.minX;
    }

    private static double clipZ(AABB box, double dz, List<AABB> boxes) {
        if (dz == 0.0D) {
            return 0.0D;
        }
        if (dz > 0.0D) {
            double limit = box.maxZ + dz;
            for (AABB other : boxes) {
                if (overlapXY(box, other) && other.minZ >= box.maxZ - 1.0E-7D && other.minZ < limit) {
                    limit = other.minZ;
                }
            }
            return limit - box.maxZ;
        }
        double limit = box.minZ + dz;
        for (AABB other : boxes) {
            if (overlapXY(box, other) && other.maxZ <= box.minZ + 1.0E-7D && other.maxZ > limit) {
                limit = other.maxZ;
            }
        }
        return limit - box.minZ;
    }

    private static boolean overlapXZ(AABB a, AABB b) {
        return a.maxX > b.minX && a.minX < b.maxX && a.maxZ > b.minZ && a.minZ < b.maxZ;
    }

    private static boolean overlapYZ(AABB a, AABB b) {
        return a.maxY > b.minY && a.minY < b.maxY && a.maxZ > b.minZ && a.minZ < b.maxZ;
    }

    private static boolean overlapXY(AABB a, AABB b) {
        return a.maxX > b.minX && a.minX < b.maxX && a.maxY > b.minY && a.minY < b.maxY;
    }

    private static boolean isGrounded(Player player, State s) {
        return s.vy <= GROUND_MAX_VELOCITY && hasNormalGround(player, s, GROUND_PROBE);
    }

    private static boolean hasNormalGround(Player player, State s, double depth) {
        Level level = player.level();
        AABB box = player.getBoundingBox();
        double feet = box.minY;
        int minX = Mth.floor(box.minX);
        int maxX = Mth.floor(box.maxX);
        int minZ = Mth.floor(box.minZ);
        int maxZ = Mth.floor(box.maxZ);
        int minY = Mth.floor(feet - depth);
        int maxY = Mth.floor(feet + 0.1D);
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    mutable.set(x, y, z);
                    BlockPos pos = mutable.immutable();
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    VoxelShape shape = state.getCollisionShape(level, pos, CollisionContext.of(player));
                    if (shape.isEmpty()) {
                        continue;
                    }
                    for (AABB part : shape.toAabbs()) {
                        AABB other = part.move(x, y, z);
                        if (overlapXZ(box, other) && other.maxY <= feet + 0.01D && other.maxY >= feet - depth) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    /**
     * HL1 fall damage (GoldSrc): below 580 units/s is safe, 1024 units/s is fatal
     * (100 HL health points), scaled linearly between. 100 HL points = 20 MC HP.
     */
    private static void land(Player player, State s) {
        double fallUnits = s.fallSpeed * UNITS_PER_BLOCK;
        float damage = 0.0F;
        if (fallUnits > FALL_SAFE_SPEED) {
            int hlDamage = (int) ((fallUnits - FALL_SAFE_SPEED) * 100.0D / (FALL_FATAL_SPEED - FALL_SAFE_SPEED));
            if (hlDamage > 100) {
                hlDamage = 100;
            }
            damage = hlDamage / 5.0F;
        }
        s.fallSpeed = 0.0D;
        player.resetFallDistance();
        sendStatePacket(true, damage);
    }

    private static void applyPendingFallDamage(Player player, State s, boolean grounded) {
        if (!s.pendingFall) {
            return;
        }
        s.pendingFall = false;
        if (grounded) {
            player.resetFallDistance();
        } else if (s.pendingFallY < 0.0D) {
            player.fallDistance -= (float) s.pendingFallY;
        }
    }

    /** PM_CheckVelocity: zero NaN and clamp each axis to sv_maxvelocity. */
    private static void clampVelocity(State s) {
        s.vx = clamp(finite(s.vx));
        s.vy = clamp(finite(s.vy));
        s.vz = clamp(finite(s.vz));
    }

    private static double clamp(double value) {
        if (value > MAX_VELOCITY) {
            return MAX_VELOCITY;
        }
        if (value < -MAX_VELOCITY) {
            return -MAX_VELOCITY;
        }
        return value;
    }

    private static double clipSmall(double value) {
        return Math.abs(value) < STOP_EPSILON ? 0.0D : value;
    }

    private static double finite(double value) {
        return Double.isFinite(value) ? value : 0.0D;
    }

    /** Horizontal wish direction for walking and air movement, from the view yaw. */
    private static double[] horizontalDirection(Player player, double inLeft, double inForward, double mag) {
        return horizontalDirection(player.getYRot(), inLeft, inForward, mag);
    }

    private static double[] horizontalDirection(double yawDegrees, double inLeft, double inForward, double mag) {
        double forward = inForward / mag;
        double left = inLeft / mag;
        double yaw = Math.toRadians(yawDegrees);
        double forwardX = -Math.sin(yaw);
        double forwardZ = Math.cos(yaw);
        double leftX = Math.cos(yaw);
        double leftZ = Math.sin(yaw);
        return new double[]{
                forwardX * forward + leftX * left,
                forwardZ * forward + leftZ * left
        };
    }

    /** PM_Friction's edge test: 16 units ahead of the player, looking 34 units down. */
    private static boolean isNearEdge(Player player, State s) {
        double speed = Math.sqrt(s.vx * s.vx + s.vz * s.vz);
        if (speed < 1.0E-4D) {
            return false;
        }
        double ahead = 16.0D * UNIT;
        double x = player.getX() + s.vx / speed * ahead;
        double z = player.getZ() + s.vz / speed * ahead;
        double feet = player.getY();
        double half = 8.0D * UNIT;
        AABB probe = new AABB(
                x - half, feet - 34.0D * UNIT, z - half,
                x + half, feet + 0.05D, z + half
        );
        return !player.level().getBlockCollisions(player, probe).iterator().hasNext();
    }

    /** Water level as in PM_CheckWater: 0 dry, 1 feet, 2 waist, 3 eyes under water. */
    private static int waterLevel(Player player) {
        Level level = player.level();
        double x = player.getX();
        double z = player.getZ();
        double feet = player.getY();
        if (!isWater(level, x, feet + 1.0D * UNIT, z)) {
            return 0;
        }
        double bodyHeight = player.getBbHeight();
        if (!isWater(level, x, feet + bodyHeight * 0.5D, z)) {
            return 1;
        }
        return isWater(level, x, player.getEyeY(), z) ? 3 : 2;
    }

    private static boolean isWater(Level level, double x, double y, double z) {
        return level.getFluidState(BlockPos.containing(x, y, z)).is(FluidTags.WATER);
    }

    private static double sq(double value) {
        return value * value;
    }

    private static final class State {
        final Player owner;
        double vx;
        double vy;
        double vz;
        boolean onGround;
        boolean oldJump;
        boolean active;
        boolean wasDuck;
        boolean crouchLifted;
        double fallSpeed;
        boolean midGround;
        boolean pendingFall;
        double pendingFallY;
        double lastX;
        double lastY;
        double lastZ;
        double lastDirX;
        double lastDirZ;
        float prevYaw;
        float roll;

        State(Player owner) {
            this.owner = owner;
            this.lastX = owner.getX();
            this.lastY = owner.getY();
            this.lastZ = owner.getZ();
            this.prevYaw = owner.getYRot();
        }
    }

    private record Ladder(double normalX, double normalZ) {
    }

    private record MoveResult(double dx, double dy, double dz) {
    }
}
