package io.github.mcchicken811.superhappyghast.flee;

import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * How a Happy Ghast's body is turned during and just after flee mode.
 *
 * <p>Normally it is inactive and the body turns only by its yaw. While fleeing it follows the pilot's attitude. When
 * fleeing ends it keeps the tilt relative to the yaw, and eases that tilt back to level along the shortest arc over
 * {@value #RECOVERY_TICKS} ticks, while the ghast already steers normally.
 *
 * <p>Each side keeps its own copy per ghast and calls {@link #tick} once per game tick. Attitudes are quaternions from
 * the body frame (x left, y up, z forward) to the world. The class has no game dependencies.
 */
public final class FleeAttitude {
    /** Ticks to return to level after fleeing. */
    public static final int RECOVERY_TICKS = 20;

    private final Quaterniond previous = new Quaterniond();
    private final Quaterniond current = new Quaterniond();
    private final Quaterniond releasedTilt = new Quaterniond();
    private boolean active;
    private boolean fleeing;
    private int recoveryTicks;
    private boolean pilotedHere;
    private @Nullable Quaterniondc pilotAttitude;

    /** Creates an inactive attitude. */
    public FleeAttitude() {}

    /**
     * Returns the rotation of an upright body.
     *
     * @param yawDegrees the body's yaw
     * @return the rotation from the body frame to the world
     */
    public static Quaterniond upright(double yawDegrees) {
        return new Quaterniond().rotationY(Math.toRadians(-yawDegrees));
    }

    /**
     * Returns the yaw a body should have once level: the compass direction it faces, or close to vertical, the one it
     * would face after levelling out.
     *
     * @param attitude the body's attitude
     * @return the yaw in degrees
     */
    public static double heading(Quaterniondc attitude) {
        Vector3d direction = attitude.transform(new Vector3d(0.0, 0.0, 1.0));
        if (Math.abs(direction.y) > 0.999) {
            double sign = -Math.signum(direction.y);
            attitude.transform(direction.set(0.0, sign, 0.0));
        }
        return Math.toDegrees(Math.atan2(-direction.x, direction.z));
    }

    /**
     * Returns the pitch of a body's face.
     *
     * @param attitude the body's attitude
     * @return degrees from -90 (straight up) to 90 (straight down)
     */
    public static double pitch(Quaterniondc attitude) {
        return -Math.toDegrees(Math.asin(Math.clamp(attitude.transform(new Vector3d(0.0, 0.0, 1.0)).y, -1.0, 1.0)));
    }

    /**
     * Eases a transition in and out.
     *
     * @param progress 0 to 1, clamped
     * @return the eased progress, with no sudden start or stop
     */
    public static double ease(double progress) {
        double t = Math.clamp(progress, 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    /**
     * Makes this side follow its own pilot instead of the synced attitude, so the pilot sees no network delay.
     *
     * @param here whether this client's player pilots the ghast
     * @param attitude the pilot's flee attitude, or null when not fleeing
     */
    public void pilot(boolean here, @Nullable Quaterniondc attitude) {
        pilotedHere = here;
        pilotAttitude = here ? attitude : null;
    }

    /**
     * Returns whether this client's player is fleeing on this ghast, before the server has confirmed it.
     *
     * @return true while the local pilot flees
     */
    public boolean pilotFlees() {
        return pilotAttitude != null;
    }

    /**
     * Advances by one tick, after the ghast has turned.
     *
     * @param synced the attitude the server gives, or null when the ghast isn't fleeing
     * @param bodyYaw the body's yaw in degrees
     * @param follow the share of the way to move toward the fleeing attitude, below 1 to smooth network updates
     */
    public void tick(@Nullable Quaterniondc synced, double bodyYaw, double follow) {
        previous.set(current);
        Quaterniondc target = pilotedHere ? pilotAttitude : synced;
        if (target != null) {
            if (!active) {
                previous.set(upright(bodyYaw));
                current.set(previous);
            }
            active = true;
            fleeing = true;
            current.slerp(target, pilotedHere ? 1.0 : follow).normalize();
            return;
        }
        if (fleeing) {
            fleeing = false;
            recoveryTicks = 0;
            upright(bodyYaw).conjugate().mul(current, releasedTilt);
        }
        if (active) {
            if (recoveryTicks >= RECOVERY_TICKS) {
                active = false;
                return;
            }
            recoveryTicks++;
            Quaterniond tilt = releasedTilt.slerp(new Quaterniond(), ease((double) recoveryTicks / RECOVERY_TICKS),
                    new Quaterniond());
            upright(bodyYaw).mul(tilt, current).normalize();
        }
    }

    /**
     * Returns whether the body is tilted by fleeing or still levelling out. When false, only its yaw turns it.
     *
     * @return true while the attitude applies
     */
    public boolean active() {
        return active;
    }

    /**
     * Returns whether the ghast is fleeing, not levelling out.
     *
     * @return true while fleeing
     */
    public boolean fleeing() {
        return active && fleeing;
    }

    /**
     * Returns the attitude this tick.
     *
     * @return the rotation from the body frame to the world
     */
    public Quaterniondc rotation() {
        return current;
    }

    /**
     * Returns the attitude between the last tick and this one, for drawing.
     *
     * @param partialTick the fraction of the current tick
     * @return the rotation from the body frame to the world
     */
    public Quaterniond rotation(double partialTick) {
        return previous.slerp(current, partialTick, new Quaterniond());
    }
}
