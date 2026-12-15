package io.github.mcchicken811.superhappyghast;

import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.form.GhastAttachments;
import io.github.mcchicken811.superhappyghast.shield.GhastShields;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

final class GhastFireballs {
    /** Longest distance, in blocks, that the rider's aim ray searches for a block. */
    static final double AIM_RANGE = 128.0;

    /** A shot released with no charge, such as a quick tap: small and barely harmful. */
    static final FireballStrength WEAKEST = new FireballStrength(0.5F, 1.0F, 0.0F);

    /** A fully charged shot: twice the vanilla size, double damage and a triple-radius explosion. */
    static final FireballStrength STRONGEST = new FireballStrength(2.0F, 12.0F, 3.0F);

    // Server thread only. Reject duplicate packets without retaining unloaded mounts.
    private static final Map<HappyGhast, Integer> LAST_SHOT_TICK = new WeakHashMap<>();

    private GhastFireballs() {}

    /**
     * Returns the strength of a shot released at a given charge.
     *
     * @param charge the released charge from 0 to 1
     * @return a strength between {@link #WEAKEST} and {@link #STRONGEST}
     */
    static FireballStrength strengthFor(float charge) {
        return WEAKEST.lerp(STRONGEST, charge);
    }

    static void fire(Player rider, float charge) {
        fire(rider, charge, null);
    }

    static void fire(Player rider, float charge, @Nullable Vec3 cursorAim) {
        fire(rider, charge, cursorAim, AIM_RANGE);
    }

    static void fire(Player rider, float charge, double aimRange) {
        fire(rider, charge, null, aimRange);
    }

    /**
     * Fires at the block the rider aims at, or straight ahead if there is none.
     *
     * @param cursorAim in fly mode, the direction from the rider's eyes to what their cursor covers. Without one, or
     *     while hovering, the aim follows the rider's look.
     * @param aimRange how far to look for a block. Game tests use a short range to stay inside their arena.
     */
    static void fire(Player rider, float charge, @Nullable Vec3 cursorAim, double aimRange) {
        HappyGhast ghast = ShootFireballPayload.frontSeatMount(rider);
        if (ghast == null || !(rider.level() instanceof ServerLevel level)) {
            return;
        }
        // A ghast holding its shields up can't shoot, as a player can't attack while blocking.
        if (GhastShields.guard(ghast).raised()) {
            return;
        }
        if (LAST_SHOT_TICK.getOrDefault(ghast, -1) == ghast.tickCount) {
            return;
        }

        // Mounted players send their rotation before this packet. Head animation can lag behind. In fly mode the
        // rider looks the way the ghast faces, and the cursor aims elsewhere on their screen.
        Vec3 look = rider.getLookAngle();
        boolean flyMode = GhastFlight.inFlyMode(ghast);
        Vec3 aimed = flyMode && cursorAim != null && usable(cursorAim) ? cursorAim.normalize() : look;
        Vec3 mouth = HappyGhastMouth.worldPosition(ghast);
        Vec3 direction = aim(mouth, look, aimPoint(level, GhastFlight.pilotEye(ghast, rider), aimed, aimRange));
        // Vanilla projectiles ignore their owner's passenger group until they clear it.
        // The ghast's form decides the projectile: a fireball, a soul fireball or a dragon fireball.
        AbstractHurtingProjectile fireball = GhastAttachments.form(ghast).form().shot()
                .create(level, ghast, direction, strengthFor(charge));
        // The constructor starts at the ghast's feet. Move the current and previous positions to the mouth.
        fireball.snapTo(mouth.x, mouth.y - fireball.getBbHeight() / 2.0, mouth.z,
                fireball.getYRot(), fireball.getXRot());
        if (flyMode) {
            fireball.setDeltaMovement(fireball.getDeltaMovement()
                    .add(direction.scale(carriedSpeed(ghast.getKnownMovement(), direction))));
        }
        if (level.addFreshEntity(fireball)) {
            LAST_SHOT_TICK.put(ghast, ghast.tickCount);
            ghast.playSound(SoundEvents.GHAST_SHOOT, 1.0F, 1.0F);
            showShootingFace(ghast);
        }
    }

    /**
     * Follows the rider's view ray to the first block that would stop a projectile.
     * The search ends at unloaded chunks rather than loading them.
     *
     * @return the hit point, or null when no loaded block lies within the range
     */
    static @Nullable Vec3 aimPoint(ServerLevel level, Vec3 eye, Vec3 look, double range) {
        Vec3 end = eye.add(look.scale(range));
        ClipContext context = new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                CollisionContext.empty());
        BlockHitResult hit = BlockGetter.traverseBlocks(eye, end, context, (clip, pos) -> {
            if (level.isOutsideBuildHeight(pos)) {
                return null;
            }
            if (!level.getChunkSource().hasChunk(SectionPos.blockToSectionCoord(pos.getX()),
                    SectionPos.blockToSectionCoord(pos.getZ()))) {
                return BlockHitResult.miss(end, Direction.UP, pos);
            }
            BlockState state = level.getBlockState(pos);
            return level.clipWithInteractionOverride(clip.getFrom(), clip.getTo(), pos,
                    clip.getBlockShape(state, level, pos), state);
        }, clip -> BlockHitResult.miss(end, Direction.UP, BlockPos.containing(end)));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : null;
    }

    /**
     * Returns the extra speed that keeps a shot ahead of the ghast that fired it. Fireballs start slowly, so a boosting
     * ghast would otherwise fly into its own.
     *
     * @param movement the ghast's movement per tick
     * @param direction the shot's direction
     * @return enough for the shot to keep pace along the ghast's path, or 0 if it leaves that path anyway
     */
    static double carriedSpeed(Vec3 movement, Vec3 direction) {
        double along = movement.dot(direction);
        // An angled shot makes less headway along the path, so it needs more speed. Limit that for wide angles.
        return along <= 0.0 ? 0.0 : Math.min(movement.lengthSqr() / along, 2.0 * movement.length());
    }

    // The client sends the cursor's aim, so it could be anything.
    private static boolean usable(Vec3 direction) {
        double length = direction.lengthSqr();
        return length > 0.5 && length < 2.0;
    }

    private static Vec3 aim(Vec3 origin, Vec3 look, @Nullable Vec3 target) {
        if (target != null) {
            Vec3 toTarget = target.subtract(origin);
            if (toTarget.lengthSqr() > 1.0E-8) {
                return toTarget.normalize();
            }
        }
        return look;
    }

    private static void showShootingFace(HappyGhast ghast) {
        var payload = new HappyGhastShotPayload(ghast.getId());
        for (ServerPlayer player : PlayerLookup.tracking(ghast)) {
            if (ServerPlayNetworking.canSend(player, HappyGhastShotPayload.TYPE)) {
                ServerPlayNetworking.send(player, payload);
            }
        }
    }
}
