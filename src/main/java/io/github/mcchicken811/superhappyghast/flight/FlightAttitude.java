package io.github.mcchicken811.superhappyghast.flight;

import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/**
 * How a Happy Ghast's body is turned during and just after fly mode.
 *
 * <p>Normally it is inactive and the body turns only by its yaw. In fly mode it follows the pilot's attitude. When
 * flying ends it keeps the tilt relative to the yaw, and eases that tilt back to level along the shortest arc over
 * {@value #RECOVERY_TICKS} ticks, or longer with a load, while the ghast already steers normally.
 *
 * <p>Each side keeps its own copy per ghast and calls {@link #tick} once per game tick. Attitudes are quaternions from
 * the body frame (x left, y up, z forward) to the world. The class has no game dependencies.
 */
public final class FlightAttitude {
    /** Ticks to return to level after flying, without a load. */
    public static final int RECOVERY_TICKS = 20;

    private final Quaterniond previous = new Quaterniond();
    private final Quaterniond current = new Quaterniond();
    private final Quaterniond releasedTilt = new Quaterniond();
    private boolean active;
    private boolean flying;
    private int recoveryTicks;
    private int recoveryLength = RECOVERY_TICKS;
    private boolean pilotedHere;
    private @Nullable Quaterniondc pilotAttitude;

    /** Creates an inactive attitude. */
    public FlightAttitude() {}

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
     * @param attitude the pilot's flight attitude, or null when not flying
     */
    public void pilot(boolean here, @Nullable Quaterniondc attitude) {
        pilotedHere = here;
        pilotAttitude = here ? attitude : null;
    }

    /**
     * Returns whether this client's player is flying on this ghast, before the server has confirmed it.
     *
     * @return true while the local pilot flies
     */
    public boolean pilotFlies() {
        return pilotAttitude != null;
    }

    /**
     * Advances by one tick, after the ghast has turned.
     *
     * @param synced the attitude the server gives, or null when the ghast isn't flying
     * @param bodyYaw the body's yaw in degrees
     * @param follow the share of the way to move toward the flying attitude, below 1 to smooth network updates
     * @param levelling how many ticks levelling out takes, if it starts now
     */
    public void tick(@Nullable Quaterniondc synced, double bodyYaw, double follow, int levelling) {
        previous.set(current);
        Quaterniondc target = pilotedHere ? pilotAttitude : synced;
        if (target != null) {
            if (!active) {
                previous.set(upright(bodyYaw));
                current.set(previous);
            }
            active = true;
            flying = true;
            current.slerp(target, pilotedHere ? 1.0 : follow).normalize();
            return;
        }
        if (flying) {
            flying = false;
            recoveryTicks = 0;
            recoveryLength = levelling;
            upright(bodyYaw).conjugate().mul(current, releasedTilt);
        }
        if (active) {
            if (recoveryTicks >= recoveryLength) {
                active = false;
                return;
            }
            recoveryTicks++;
            current.set(levelling(releasedTilt, (double) recoveryTicks / recoveryLength, bodyYaw));
        }
    }

    private static Quaterniond levelling(Quaterniondc tilt, double progress, double bodyYaw) {
        return upright(bodyYaw).mul(tilt.slerp(new Quaterniond(), ease(progress), new Quaterniond())).normalize();
    }

    /**
     * Returns the rotation that the next {@link #tick} will give a ghast that isn't flying, or won't be then. The ghast
     * moves before that, and needs to know how it turns to swing round its centre of mass.
     *
     * @param bodyYaw the body's yaw in degrees
     * @param levelling how many ticks levelling out takes, if it starts now
     * @return the rotation from the body frame to the world
     */
    public Quaterniond upcoming(double bodyYaw, int levelling) {
        if (!active || !flying && recoveryTicks >= recoveryLength) {
            return upright(bodyYaw);
        }
        return flying ? levelling(upright(bodyYaw).conjugate().mul(current), 1.0 / levelling, bodyYaw)
                : levelling(releasedTilt, (recoveryTicks + 1.0) / recoveryLength, bodyYaw);
    }

    /**
     * Returns whether the body is tilted by flying or still levelling out. When false, only its yaw turns it.
     *
     * @return true while the attitude applies
     */
    public boolean active() {
        return active;
    }

    /**
     * Returns whether the ghast is flying, not levelling out.
     *
     * @return true in fly mode
     */
    public boolean flying() {
        return active && flying;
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
