package io.github.mcchicken811.superhappyghast.flight;

import io.github.mcchicken811.superhappyghast.inertia.Handling;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;

/**
 * The flight of a ghast in fly mode, as a rigid body steered like a spaceship.
 *
 * <p>The attitude is a quaternion from the body frame (x to the ghast's left, y up, z out of its face) to the world.
 * Turns apply about the body's own axes, so the ghast can loop and roll without gimbal lock. The controls ask for a turn
 * rate and a velocity. {@link Handling} says how hard the ghast works to get there and what its mass and inertia tensor make
 * of that, so a loaded ghast answers more slowly.
 */
public final class FlightModel {
    /** Fastest pitch, in degrees per tick. */
    public static final double MAX_PITCH = 3.0;

    /** Fastest yaw, in degrees per tick. */
    public static final double MAX_YAW = 3.0;

    /** Fastest roll, in degrees per tick. */
    public static final double MAX_ROLL = 4.5;

    /** Forward speed with no throttle, in blocks per tick. */
    public static final double CRUISE_SPEED = 0.15;

    /** Forward speed with the forward key held, in blocks per tick. */
    public static final double THRUST_SPEED = 0.5;

    /** Backward speed with the back key held, in blocks per tick. */
    public static final double REVERSE_SPEED = 0.25;

    /** How many times faster the ghast rises and sinks than in hover mode. */
    public static final double RISE_OVER_HOVER = 1.2;

    /** How many times faster thrust and reverse are with the boost held. */
    public static final double BOOST = 2.4;

    // As SPEED_RESPONSE, but with rockets burning, for a kick at the start.
    private static final double ROCKET_RESPONSE = 0.25;

    // Share of the gap to the wanted turn rate and velocity closed each tick by a ghast without blocks.
    private static final double TURN_RESPONSE = 0.25;
    private static final double SPEED_RESPONSE = 0.12;

    private final Quaterniond attitude;
    // Before the last turn.
    private final Quaterniond attitudeBefore;
    // Radians per tick about the body's x, y and z axes.
    private final Vector3d turnRate = new Vector3d();
    private Handling handling = Handling.BARE;

    /**
     * Starts a flight.
     *
     * @param attitude the ghast's current attitude
     */
    public FlightModel(Quaterniondc attitude) {
        this.attitude = new Quaterniond(attitude).normalize();
        attitudeBefore = new Quaterniond(this.attitude);
    }

    /**
     * Returns the current attitude.
     *
     * @return the rotation from the body frame to the world
     */
    public Quaterniondc attitude() {
        return attitude;
    }

    /**
     * Changes the mass that the ghast flies with, from a block placed or broken on it. Its body goes on as before. The
     * centre of mass is somewhere else then, and in a turn that moves at another speed.
     *
     * @param load how it handles now
     * @return what to add to its velocity, which is that of the centre of mass
     */
    public Vec3 carry(Handling load) {
        Vector3d moved = load.body().centre().sub(handling.body().centre());
        handling = load;
        Vector3d change = attitude.transform(turnRate.cross(moved, moved));
        return new Vec3(change.x, change.y, change.z);
    }

    /**
     * Returns how far the last turn moves the middle of the ghast's body, because it turns about its centre of mass.
     *
     * @return the movement in the world, to add to this tick's velocity
     */
    public Vec3 swing() {
        Vector3d swing = handling.swing(attitudeBefore, attitude);
        return new Vec3(swing.x, swing.y, swing.z);
    }

    /**
     * Turns the ghast for one tick.
     *
     * @param input the controls
     * @return how far it turned, in degrees
     */
    public double turn(FlightInput input) {
        // About x (left) a positive turn is nose down, about y (up) it is nose left, about z (forward) right side down.
        Vector3d wanted = new Vector3d(input.pitch() * MAX_PITCH, -input.yaw() * MAX_YAW, input.roll() * MAX_ROLL)
                .mul(Math.toRadians(1.0));
        Vector3d torque = handling.torque(wanted, turnRate, TURN_RESPONSE);
        turnRate.add(handling.turnAcceleration(torque, turnRate));
        attitudeBefore.set(attitude);
        double angle = turnRate.length();
        if (angle > 1.0E-8) {
            attitude.rotateAxis(angle, turnRate.x / angle, turnRate.y / angle, turnRate.z / angle).normalize();
        }
        return Math.toDegrees(angle);
    }

    /**
     * Returns the speed the controls ask for.
     *
     * @param throttle 1 forward, -1 backward, 0 to cruise
     * @param boost whether the boost is held. It boosts forward unless flying backward.
     * @return blocks per tick along the ghast's face, negative for backward
     */
    public static double speed(int throttle, boolean boost) {
        if (throttle < 0) {
            return -REVERSE_SPEED * (boost ? BOOST : 1.0);
        }
        return boost ? THRUST_SPEED * BOOST : throttle > 0 ? THRUST_SPEED : CRUISE_SPEED;
    }

    /**
     * Returns how fast a ghast rises or sinks in fly mode: {@link #RISE_OVER_HOVER} times the speed it settles at in
     * hover mode with the ascend key held.
     *
     * @param flyingSpeed the ghast's flying speed attribute
     * @return blocks per tick
     */
    public static double riseSpeed(double flyingSpeed) {
        // Vanilla's HappyGhast turns a held jump into this input, gains this much speed from it each tick, and then
        // keeps 91% of its speed.
        double input = 0.5 * 3.9 * flyingSpeed;
        double gain = input * flyingSpeed * 5.0 / 3.0;
        return RISE_OVER_HOVER * gain / (1.0 - 0.91);
    }

    /**
     * Pushes the ghast toward the velocity that the controls ask for: speed along the ghast's face, and rising or sinking along its
     * own up direction, which points down when it is upside down.
     *
     * @param current the current velocity of the centre of mass
     * @param input the controls
     * @param scale multiplies the forward speed, for ghasts with a changed flying speed
     * @param riseSpeed the speed of rising and sinking from {@link #riseSpeed}, which nothing else changes
     * @param rockets speed added by burning rockets, in the ghast's frame: left, up and forward
     * @return its velocity for this tick
     */
    public Vec3 velocity(Vec3 current, FlightInput input, double scale, double riseSpeed, Vec3 rockets) {
        Vector3d forward = attitude.transform(new Vector3d(rockets.x,
                input.rise() * riseSpeed + rockets.y,
                speed(input.throttle(), input.boost()) * scale + rockets.z));
        Vector3d velocity = new Vector3d(current.x, current.y, current.z);
        Vector3d force = handling.force(forward, velocity, rockets.lengthSqr() > 0.0 ? ROCKET_RESPONSE : SPEED_RESPONSE);
        velocity.add(handling.acceleration(force));
        return new Vec3(velocity.x, velocity.y, velocity.z);
    }
}
