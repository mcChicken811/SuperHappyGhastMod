package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.HappyGhastMouth;
import io.github.mcchicken811.superhappyghast.ShootFireballPayload;
import io.github.mcchicken811.superhappyghast.flight.AimSway;
import io.github.mcchicken811.superhappyghast.flight.FlightCursor;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import io.github.mcchicken811.superhappyghast.flight.ShotFlight;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.random.RandomGenerator;

/**
 * Finds what a shot aims at: in fly mode the hostile mob in the aiming circle, or else where the cursor points in the
 * world. While hovering in the pilot's third-person view, it is what the crosshair covers. Only the client can, because
 * they depend on the field of view and on where the camera is.
 *
 * <p>Locking is off unless the player turns on auto-aim in {@link ClientConfig}. A locked aim points ahead of a moving mob, to where the shot will meet it. It sways at first and steadies while the
 * lock holds. The cross on screen shows the aim, sway included, and the shot goes there. The server checks the mob again
 * before it accepts the lock.
 */
public final class FlightAim {
    // As far as the server looks for a block.
    private static final double RANGE = ShootFireballPayload.MAX_AIM_RANGE;
    // A locked mob stays locked until it is this many times the circle's radius away, so the lock doesn't flicker when
    // a mob moves along the edge.
    private static final double HOLD = 1.25;
    // Share of each tick's movement that counts toward a mob's estimated velocity. Low, to even out hops and turns.
    private static final double VELOCITY_UPDATE = 0.2;

    private static final AimSway SWAY = new AimSway(RandomGenerator.getDefault());

    // Client thread only. The pilot's eyes in the last frame, before third person moved the camera back from them.
    private static Vec3 lastEyes = Vec3.ZERO;
    private static @Nullable Mob locked;
    private static Vec3 lockedVelocity = Vec3.ZERO;
    // From the middle of the locked mob to the aim, now and a tick ago.
    private static Vec3 aimOffset = Vec3.ZERO;
    private static Vec3 lastAimOffset = Vec3.ZERO;
    private static boolean onTarget;

    private FlightAim() {}

    /**
     * Remembers where the pilot's eyes were in the frame being drawn.
     *
     * @param eyes the camera's position before third person moves it back
     */
    public static void seenFrom(Vec3 eyes) {
        lastEyes = eyes;
    }

    /**
     * Looks for a target again and steadies the aim. Called once every tick.
     *
     * @param client the game client
     */
    static void update(Minecraft client) {
        LocalPlayer player = client.player;
        FlightCursor cursor = FlightControls.cursor();
        Vec3 direction = direction(client);
        if (player == null || cursor == null || direction == null
                || !(player.getVehicle() instanceof HappyGhast ghast)) {
            locked = null;
            onTarget = false;
            return;
        }
        Vec3 eye = player.getEyePosition();
        Mob before = locked;
        Mob mob = findMob(client, player, ghast, cursor, eye);
        locked = mob;
        if (mob != null) {
            followMob(client.gameRenderer.mainCamera(), ghast, mob, mob != before);
        }
        onTarget = locked != null || clip(player, eye, eye.add(direction.scale(RANGE))) != null;
    }

    /**
     * Returns the mob a shot would go to.
     *
     * @return the locked mob, or null to aim through the cursor
     */
    public static @Nullable Mob lockedMob() {
        return locked;
    }

    /**
     * Returns how far a locked aim can sway now.
     *
     * @return a share of the circle's radius, 0 once steady or without a lock
     */
    public static double sway() {
        return locked != null ? SWAY.reach() : 0.0;
    }

    /**
     * Returns whether a shot has something to aim at.
     *
     * @return true with a locked mob, or a block under the cursor
     */
    public static boolean onTarget() {
        return onTarget;
    }

    /**
     * Returns where a locked aim points.
     *
     * @param partialTick the frame's partial tick
     * @return the point in the world, or null without a lock
     */
    public static @Nullable Vec3 lockedAim(float partialTick) {
        Mob mob = locked;
        return mob == null ? null : mob.getPosition(partialTick).add(0.0, mob.getBbHeight() / 2.0, 0.0)
                .add(lastAimOffset.lerp(aimOffset, partialTick));
    }

    /**
     * Builds the request for a shot at the current target.
     *
     * @param client the game client
     * @param charge the released charge from 0 to 1
     * @return the request
     */
    static ShootFireballPayload shot(Minecraft client, double charge) {
        Mob mob = locked;
        ShootFireballPayload.Lock lock = mob != null && mob.isAlive()
                ? new ShootFireballPayload.Lock(mob.getId(), aimOffset) : null;
        Vec3 aim = FlightControls.inFlyMode() ? direction(client) : throughCrosshair(client, 1.0F, false);
        return ShootFireballPayload.ofCharge(charge, aim, lock);
    }

    /**
     * Returns where a point in the world appears on screen.
     *
     * @param camera the camera
     * @param point the point
     * @return its offset from the centre, right and down, as shares of the screen's height, and the share that a block
     *     covers at its distance, or null behind the camera
     */
    static @Nullable OnScreen onScreen(Camera camera, Vec3 point) {
        Vec3 offset = point.subtract(camera.position());
        Vector3f view = new Vector3f((float) offset.x, (float) offset.y, (float) offset.z)
                .rotate(camera.rotation().conjugate(new Quaternionf()));
        double depth = -view.z;
        if (depth < 0.1) {
            return null;
        }
        // The screen's height spans the field of view.
        double perBlock = 1.0 / (2.0 * depth * Math.tan(Math.toRadians(camera.getFov()) / 2.0));
        return new OnScreen(view.x * perBlock, -view.y * perBlock, perBlock);
    }

    /**
     * Returns the direction from the pilot's eyes to what the cursor covers on screen.
     *
     * <p>The third-person camera looks from behind the eyes, so the same cursor covers a different point than it would
     * from them. This finds the covered point first. The front view faces the pilot, where the cursor covers nothing
     * ahead, so there it aims as in first person.
     *
     * @param client the game client
     * @return a unit vector in the world, or null while hovering
     */
    public static @Nullable Vec3 direction(Minecraft client) {
        return direction(client, 1.0F);
    }

    /**
     * Returns where the pilot looks in fly mode: from their eyes to the cross, for using items and reaching.
     *
     * @param client the game client
     * @return a unit vector in the world for the frame being drawn, or null while hovering
     */
    static @Nullable Vec3 pilotLook(Minecraft client) {
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Vec3 direction = direction(client, partialTick);
        Vec3 aim = lockedAim(partialTick);
        return direction == null || aim == null || client.player == null ? direction
                : aim.subtract(client.player.getEyePosition(partialTick)).normalize();
    }

    private static @Nullable Vec3 direction(Minecraft client, float partialTick) {
        FlightCursor cursor = FlightControls.cursor();
        LocalPlayer player = client.player;
        HappyGhast ghast = player != null ? GhastFlight.pilotedMount(player) : null;
        if (cursor == null || player == null || ghast == null) {
            return null;
        }
        Camera camera = client.gameRenderer.mainCamera();
        Vector3d body = cursor.direction(camera.getFov());
        Quaterniond attitude = GhastFlight.attitude(ghast).rotation(partialTick);
        Vector3d turned = attitude.transform(new Vector3d(body));
        Vec3 direction = new Vec3(turned.x, turned.y, turned.z);
        if (client.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
            return direction;
        }
        Vec3 eye = player.getEyePosition(partialTick);
        // The camera looks out of the ghast's face.
        Vec3 from = pastEyes(camera, eye, attitude.rotateY(Math.PI), direction);
        Vec3 to = from.add(direction.scale(RANGE));
        Vec3 hit = clip(player, from, to);
        return (hit != null ? hit : to).subtract(eye).normalize();
    }

    // Where a line of sight from the third-person camera passes the pilot's eyes. Aiming starts there, so nothing
    // between the camera and the ghast counts.
    private static Vec3 pastEyes(Camera camera, Vec3 eye, Quaterniondc view, Vec3 direction) {
        return line(camera, eye, view, direction).pastEyes();
    }

    // The camera was placed for the last frame, so this puts it where it stands for the given eyes and view.
    private static Line line(Camera camera, Vec3 eye, Quaterniondc view, Vec3 direction) {
        Vec3 moved = camera.position().subtract(lastEyes);
        Vector3d offset = new Quaterniond(camera.rotation()).transformInverse(new Vector3d(moved.x, moved.y, moved.z));
        double depth = offset.z;
        view.transform(offset);
        Vec3 from = eye.add(offset.x, offset.y, offset.z);
        Vector3d ahead = view.transform(new Vector3d(0.0, 0.0, -1.0));
        double along = direction.dot(new Vec3(ahead.x, ahead.y, ahead.z));
        return new Line(from, direction, from.add(direction.scale(depth / along)));
    }

    /**
     * Returns the line of sight through the crosshair or the flight cross in {@link PilotCamera}'s view.
     *
     * @param client the game client
     * @param partialTick the frame's partial tick
     * @return the line, or null in any other view, where vanilla aims from the pilot's eyes
     */
    static @Nullable Line line(Minecraft client, float partialTick) {
        LocalPlayer player = client.player;
        HappyGhast ghast = player != null ? GhastFlight.pilotedMount(player) : null;
        if (player == null || !PilotCamera.active(client)) {
            return null;
        }
        Vec3 eye = player.getEyePosition(partialTick);
        Camera camera = client.gameRenderer.mainCamera();
        FlightCursor cursor = FlightControls.cursor();
        if (cursor == null || ghast == null) {
            Quaterniond view = FlightCamera.view(player, partialTick);
            Vector3d ahead = view.transform(new Vector3d(0.0, 0.0, -1.0));
            return line(camera, eye, view, new Vec3(ahead.x, ahead.y, ahead.z));
        }
        Quaterniond attitude = GhastFlight.attitude(ghast).rotation(partialTick);
        Vector3d through = attitude.transform(cursor.direction(camera.getFov()));
        Vec3 aim = lockedAim(partialTick);
        return line(camera, eye, attitude.rotateY(Math.PI), aim != null ? aim.subtract(camera.position()).normalize()
                : new Vec3(through.x, through.y, through.z));
    }

    /**
     * Returns what a line of sight meets first beyond the pilot's eyes.
     *
     * @param player the pilot
     * @param line the line
     * @param reaching whether to look for what the pilot could click, entities included, rather than for a shot's target
     * @return the point, far away if there is nothing
     */
    static Vec3 covered(LocalPlayer player, Line line, boolean reaching) {
        Vec3 from = line.pastEyes();
        Vec3 to = from.add(line.direction().scale(RANGE));
        Vec3 block = player.level().clip(new ClipContext(from, to,
                reaching ? ClipContext.Block.OUTLINE : ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getLocation();
        EntityHitResult entity = reaching ? ProjectileUtil.getEntityHitResult(player, from, block,
                new AABB(from, block).inflate(1.0), EntitySelector.CAN_BE_PICKED, from.distanceToSqr(block)) : null;
        return entity != null ? entity.getLocation() : block;
    }

    /**
     * Returns the direction from a hovering pilot's eyes to what the crosshair covers in {@link PilotCamera}'s view,
     * whose camera stands away from them.
     *
     * @param client the game client
     * @param partialTick the frame's partial tick
     * @param reaching whether to look for what the pilot could click, as in {@link #covered}
     * @return a unit vector in the world, or null if the crosshair already follows the pilot's look
     */
    static @Nullable Vec3 throughCrosshair(Minecraft client, float partialTick, boolean reaching) {
        LocalPlayer player = client.player;
        Line line = FlightControls.inFlyMode() ? null : line(client, partialTick);
        return line == null || player == null ? null : covered(player, line, reaching)
                .subtract(player.getEyePosition(partialTick)).normalize();
    }

    // The mob already locked while it stays in or near the circle, or else the one nearest the circle's centre.
    private static @Nullable Mob findMob(Minecraft client, LocalPlayer player, HappyGhast ghast, FlightCursor cursor,
            Vec3 eye) {
        ClientLevel level = client.level;
        // The front view looks back at the pilot, so mobs on screen are behind the ghast.
        if (!ClientConfig.autoAim() || level == null || client.options.getCameraType().isMirrored()) {
            return null;
        }
        Camera camera = client.gameRenderer.mainCamera();
        double radius = FlightControls.circle().radius();
        Mob held = locked;
        if (held != null && held.level() == level && outside(camera, cursor, held) <= radius * HOLD
                && canLock(player, ghast, held, eye)) {
            return held;
        }
        Mob best = null;
        double nearest = radius;
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof Mob mob) {
                double outside = outside(camera, cursor, mob);
                if (outside <= nearest && canLock(player, ghast, mob, eye)) {
                    best = mob;
                    nearest = outside;
                }
            }
        }
        return best;
    }

    // Points the aim at where a shot would meet the mob, plus the sway. A new lock starts with the full sway.
    private static void followMob(Camera camera, HappyGhast ghast, Mob mob, boolean newLock) {
        Vec3 moved = new Vec3(mob.getX() - mob.xo, mob.getY() - mob.yo, mob.getZ() - mob.zo);
        if (newLock) {
            SWAY.restart();
            lockedVelocity = moved;
        } else {
            SWAY.tick();
            lockedVelocity = lockedVelocity.lerp(moved, VELOCITY_UPDATE);
        }
        Vec3 middle = mob.getBoundingBox().getCenter();
        Vec3 aim = ShotFlight.meetingPoint(HappyGhastMouth.worldPosition(ghast), middle, lockedVelocity,
                ghast.getDeltaMovement());
        OnScreen at = onScreen(camera, aim);
        if (at != null) {
            // The sway is a distance on screen, so it covers more blocks further away.
            double blocks = FlightControls.circle().radius() / at.perBlock;
            Vector3f sway = new Vector3f((float) (SWAY.x() * blocks), (float) (-SWAY.y() * blocks), 0.0F)
                    .rotate(camera.rotation());
            aim = aim.add(sway.x, sway.y, sway.z);
        }
        lastAimOffset = newLock ? aim.subtract(middle) : aimOffset;
        aimOffset = aim.subtract(middle);
    }

    // How far on screen a mob's near edge is from the circle's centre. 0 when the mob covers the centre.
    private static double outside(Camera camera, FlightCursor cursor, Mob mob) {
        OnScreen at = onScreen(camera, mob.getBoundingBox().getCenter());
        if (at == null) {
            return Double.MAX_VALUE;
        }
        double distance = Math.hypot(at.x - cursor.x() * FlightCursor.SCREEN_REACH,
                at.y - cursor.y() * FlightCursor.SCREEN_REACH);
        return Math.max(0.0, distance - Math.min(mob.getBbWidth(), mob.getBbHeight()) / 2.0 * at.perBlock);
    }

    private static boolean canLock(LocalPlayer player, HappyGhast ghast, Mob mob, Vec3 eye) {
        Vec3 centre = mob.getBoundingBox().getCenter();
        return ShootFireballPayload.isTarget(ghast, mob) && !mob.isInvisibleTo(player)
                && centre.distanceToSqr(eye) <= RANGE * RANGE && clip(player, eye, centre) == null;
    }

    private static @Nullable Vec3 clip(LocalPlayer player, Vec3 from, Vec3 to) {
        HitResult hit = player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : null;
    }

    /**
     * A line of sight from the pilot's third-person camera.
     *
     * @param camera where the camera is
     * @param direction a unit vector in the world
     * @param pastEyes where the line comes level with the pilot's eyes
     */
    record Line(Vec3 camera, Vec3 direction, Vec3 pastEyes) {}

    /**
     * A point on screen.
     *
     * @param x how far right of the centre, as a share of the screen's height
     * @param y how far below the centre
     * @param perBlock the share a block covers at that distance
     */
    record OnScreen(double x, double y, double perBlock) {}
}
